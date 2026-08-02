package com.example.voicecontrolledandroidapplication.services;

import android.app.AlertDialog;
import android.media.AudioManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.PixelFormat;
import android.net.Uri;
import com.example.voicecontrolledandroidapplication
        .ai.GrokVisionHelper;
import com.example.voicecontrolledandroidapplication
        .activities.ShortcutSettingsActivity;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageView;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;

import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.ai.GeminiHelper;
import com.example.voicecontrolledandroidapplication.commands.CommandRegistry;
import com.example.voicecontrolledandroidapplication.commands.TaskManager;
import com.example.voicecontrolledandroidapplication.database.CommandLogDB;
import com.example.voicecontrolledandroidapplication.commands.TaskScheduler;
import android.media.AudioManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FloatingUIService extends Service {

    private static final String TAG        = "FloatingUI";
    private static final String CHANNEL_ID = "VoiceControlChannel";
    private static final int    NOTIF_ID   = 1;
    public static FloatingUIService instance;
    private boolean isSleeping = false;
    private android.speech.tts.TextToSpeech tts = null;
    private static final String[] WAKE_VARIANTS = {
            "hey riya", "hi riya", "hello riya",
            "ok riya", "okay riya", "riya"
    };
    private WindowManager    wm;
    private View             circleView, topBarView;
    private View             statusDotView;
    private View             vStateDot;
    private TextView         tvCircle, tvTopCommand,
            tvTopAction, tvTopSuggestion;
    private CommandLogDB     db;
    private SpeechRecognizer speechRecognizer;
    private Handler          mainHandler;

    private boolean isListening      = false;
    private boolean isPaused         = false;
    private boolean serviceActive    = false;
    private boolean gridVisible      = false;
    private int     selectedMainCell = -1;

    // Screen on/off auto control (like Voice Access)
    private boolean screenOn          = true;
    private boolean pausedByScreenOff = false;
    private android.content.BroadcastReceiver screenReceiver;

    // Show Labels state (numbered overlay like Voice Access)
    private boolean labelsShowing = false;
    private View    labelOverlayView;
    private java.util.List<android.graphics.Rect> currentLabelBounds =
            new ArrayList<>();

    // Beep suppression: the SpeechRecognizer start/stop earcon plays on
    // STREAM_MUSIC on stock Android, so muting that stream for the brief
    // listening burst hides it, same trick every app doing this uses.
    private int     savedMusicVolume = -1;
    private boolean beepMuted        = false;

    // Spoken confirmation for every action + read screen / where am I
    private SharedPreferences vcPrefs;
    private float ttsRate  = 1.0f;
    private float ttsPitch = 1.0f;

    // Undo / repeat last command
    private String lastSpokenCommand = null;
    private String lastActionExecuted = null;

    // Custom command aliases: spoken alias phrase → real command phrase
    private final java.util.Map<String, String> commandAliases =
            new java.util.HashMap<>();

    // Continuous dictation mode
    private boolean continuousDictation = false;

    // "Did you mean X?" low-confidence confirmation
    private String pendingConfirmAction = null;
    private String pendingConfirmLabel  = null;


    private final Runnable restartRunnable =
            this::startListeningBackground;

    // ── LIFECYCLE ─────────────────────────────────────────

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        // Reschedule all saved tasks on service start
        TaskScheduler.rescheduleAll(this);
        createNotificationChannel();
        startForeground(NOTIF_ID, buildNotification());

        mainHandler   = new Handler(Looper.getMainLooper());
        wm            = (WindowManager) getSystemService(WINDOW_SERVICE);

        db            = new CommandLogDB(this);
        serviceActive = true;

        vcPrefs = getSharedPreferences(
                ShortcutSettingsActivity.PREFS, MODE_PRIVATE);
        ttsRate  = vcPrefs.getFloat("tts_rate", 1.0f);
        ttsPitch = vcPrefs.getFloat("tts_pitch", 1.0f);
        loadAliases();
        tts = new android.speech.tts.TextToSpeech(
                getApplicationContext(), status -> {
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                tts.setSpeechRate(ttsRate);
                tts.setPitch(ttsPitch);
            }
        });

        // Start task scheduler
        // Reschedule all saved alarms on service start
        TaskScheduler.rescheduleAll(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Log.e(TAG, "NO OVERLAY PERMISSION!");
                stopSelf();
                return;
            }
        }

        mainHandler.postDelayed(() -> {
            try {
                setupTopBar();
                setupFloatingCircle();
                setupStatusIndicator();
                setupSpeechRecognizer();
                Log.d(TAG, "UI ready ✅");
                mainHandler.postDelayed(restartRunnable, 1500);
            } catch (Exception e) {
                Log.e(TAG, "UI Error: " + e.getMessage());
                e.printStackTrace();
            }
        }, 800);

        registerScreenReceiver();
    }

    // ── SCREEN ON/OFF (like Voice Access: listens only while screen on) ──

    private void registerScreenReceiver() {
        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        screenReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context ctx, Intent intent) {
                if (intent.getAction() == null) return;
                if (intent.getAction().equals(Intent.ACTION_SCREEN_OFF)) {
                    screenOn = false;
                    if (!isPaused) {
                        pausedByScreenOff = true;
                        stopListeningInternal();
                    }
                    updateStatusIndicator();
                } else if (intent.getAction().equals(Intent.ACTION_SCREEN_ON)) {
                    screenOn = true;
                    if (pausedByScreenOff && !isPaused) {
                        pausedByScreenOff = false;
                        mainHandler.postDelayed(restartRunnable, 300);
                    }
                    updateStatusIndicator();
                }
            }
        };
        registerReceiver(screenReceiver, filter);
    }

    // Stops the recognizer without touching the user's manual pause state
    private void stopListeningInternal() {
        try {
            if (speechRecognizer != null) speechRecognizer.stopListening();
        } catch (Exception e) { e.printStackTrace(); }
        isListening = false;
        unmuteBeepStream();
        mainHandler.removeCallbacks(restartRunnable);
    }

    // Small persistent dot near the status bar/time area — green while
    // actively listening, red while paused/stopped/screen-off. Mirrors
    // Voice Access's blue mic indicator, non-touchable overlay.
    private void setupStatusIndicator() {
        statusDotView = new View(this);
        int sizePx = (int) (10 * getResources().getDisplayMetrics().density);
        statusDotView.setBackground(getResources().getDrawable(R.drawable.circle_bg));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                sizePx, sizePx,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = (int) (60 * getResources().getDisplayMetrics().density);
        p.y = (int) (6 * getResources().getDisplayMetrics().density);
        try {
            wm.addView(statusDotView, p);
        } catch (Exception e) { e.printStackTrace(); }
        updateStatusIndicator();
    }

    private void updateStatusIndicator() {
        if (statusDotView == null) return;
        boolean active = serviceActive && !isPaused && screenOn;
        int color = active ? 0xFF34C759 /*green*/ : 0xFFFF3B30 /*red*/;
        android.graphics.drawable.GradientDrawable d =
                new android.graphics.drawable.GradientDrawable();
        d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        d.setColor(color);
        statusDotView.setBackground(d);
        if (vStateDot != null) vStateDot.setBackground(d.getConstantState()
                .newDrawable().mutate());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public void onDestroy() {
        instance = null;
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        serviceActive = false;
        isPaused      = true;
        mainHandler.removeCallbacks(restartRunnable);
        try {
            if (speechRecognizer != null) {
                speechRecognizer.stopListening();
                speechRecognizer.cancel();
                speechRecognizer.destroy();
                speechRecognizer = null;
            }
        } catch (Exception e) { e.printStackTrace(); }
        try {
            if (circleView != null) wm.removeView(circleView);
        } catch (Exception e) { e.printStackTrace(); }
        try {
            if (topBarView != null) wm.removeView(topBarView);
        } catch (Exception e) { e.printStackTrace(); }
        try {
            if (statusDotView != null) wm.removeView(statusDotView);
        } catch (Exception e) { e.printStackTrace(); }
        try {
            removeLabelOverlay();
        } catch (Exception e) { e.printStackTrace(); }
        try {
            unmuteBeepStream();
        } catch (Exception e) { e.printStackTrace(); }
        try {
            if (screenReceiver != null) unregisterReceiver(screenReceiver);
        } catch (Exception e) { e.printStackTrace(); }
        try {
            stopService(new Intent(this, GridOverlayService.class));
        } catch (Exception e) { e.printStackTrace(); }
        super.onDestroy();
        TaskScheduler.stop();
    }

    // ── TOP BAR ───────────────────────────────────────────

    private void setupTopBar() {
        topBarView = LayoutInflater.from(this)
                .inflate(R.layout.floating_topbar, null);
        tvTopCommand    = topBarView.findViewById(R.id.tvTopCommand);
        tvTopAction     = topBarView.findViewById(R.id.tvTopAction);
        tvTopSuggestion = topBarView.findViewById(R.id.tvTopSuggestion);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP;
        wm.addView(topBarView, p);
        topBarView.setVisibility(View.GONE);
    }

    // ── FLOATING CIRCLE ───────────────────────────────────

    private void setupFloatingCircle() {
        circleView = LayoutInflater.from(this)
                .inflate(R.layout.floating_circle, null);
        tvCircle = circleView.findViewById(R.id.tvCircle);
        vStateDot = circleView.findViewById(R.id.vStateDot);

        DisplayMetrics dm = new DisplayMetrics();
        ((WindowManager) getSystemService(WINDOW_SERVICE))
                .getDefaultDisplay().getRealMetrics(dm);
        int sizePx = (int)(56 * dm.density);

        final WindowManager.LayoutParams params =
                new WindowManager.LayoutParams(
                        sizePx, sizePx,
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                                : WindowManager.LayoutParams.TYPE_PHONE,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                        PixelFormat.TRANSLUCENT);

        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 16;
        params.y = dm.heightPixels / 2;

        wm.addView(circleView, params);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            ImageView iv = circleView.findViewById(
                    R.id.ivCircleLogo);
            if (iv != null) {
                iv.setClipToOutline(true);
                iv.setOutlineProvider(
                        android.view.ViewOutlineProvider.BOUNDS);
            }
        }
        Log.d(TAG, "Circle added ✅");

        final long LONG_PRESS_MS = 500;
        circleView.setOnTouchListener(new View.OnTouchListener() {
            float sX, sY;
            int   sPX, sPY;
            boolean moved = false;
            boolean longPressFired = false;
            long    down  = 0;
            final Runnable longPressRunnable = () -> {
                longPressFired = true;
                showCircleMenu();
            };

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sX = e.getRawX(); sY = e.getRawY();
                        sPX = params.x; sPY = params.y;
                        moved = false;
                        longPressFired = false;
                        down = System.currentTimeMillis();
                        mainHandler.postDelayed(longPressRunnable, LONG_PRESS_MS);
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - sX;
                        float dy = e.getRawY() - sY;
                        if (Math.abs(dx) > 8 || Math.abs(dy) > 8) {
                            if (!moved) mainHandler.removeCallbacks(longPressRunnable);
                            moved = true;
                        }
                        params.x = (int)(sPX - dx);
                        params.y = (int)(sPY + dy);
                        try {
                            wm.updateViewLayout(circleView, params);
                        } catch (Exception ex) { ex.printStackTrace(); }
                        break;
                    case MotionEvent.ACTION_UP:
                        mainHandler.removeCallbacks(longPressRunnable);
                        // Short tap, no drag, no long-press already fired →
                        // toggle activate/deactivate (Voice Access shortcut style)
                        if (!moved && !longPressFired
                                && System.currentTimeMillis() - down < LONG_PRESS_MS) {
                            toggleServiceActive();
                        }
                        break;
                }
                return true;
            }
        });
    }

    // Single tap on the floating icon: on → off → on, like the Voice
    // Access accessibility-button shortcut. Long-press still opens the
    // pause / type-command / stop menu.
    private void toggleServiceActive() {
        togglePause();
    }

    private void showCircleMenu() {
        mainHandler.post(() -> {
            try {
                android.app.AlertDialog.Builder builder =
                        new android.app.AlertDialog.Builder(
                                getApplicationContext(),
                                android.R.style
                                        .Theme_DeviceDefault_Dialog);
                builder.setTitle("🎙️ Voice Control");
                String pauseLabel = isPaused
                        ? "▶️  Resume Listening"
                        : "⏸️  Pause Listening";
                builder.setItems(
                        new String[]{
                                pauseLabel,
                                "⌨️  Type a Command",
                                "■  Stop & Exit"},
                        (dialog, which) -> {
                            if (which == 0) {
                                togglePause();
                            } else if (which == 1) {
                                // Show type command input
                                showTypeCommandDialog();
                            } else {
                                stopService(new Intent(
                                        FloatingUIService.this,
                                        GridOverlayService.class));
                                stopSelf();
                            }
                        });
                builder.setNegativeButton("Cancel", null);
                android.app.AlertDialog d = builder.create();
                if (d.getWindow() != null) {
                    d.getWindow().setType(
                            Build.VERSION.SDK_INT
                                    >= Build.VERSION_CODES.O
                                    ? WindowManager.LayoutParams
                                    .TYPE_APPLICATION_OVERLAY
                                    : WindowManager.LayoutParams
                                    .TYPE_PHONE);
                }
                d.show();
            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    // Type command manually
    private void showTypeCommandDialog() {
        mainHandler.post(() -> {
            try {
                android.app.AlertDialog.Builder builder =
                        new android.app.AlertDialog.Builder(
                                getApplicationContext(),
                                android.R.style
                                        .Theme_DeviceDefault_Dialog);
                builder.setTitle("⌨️ Type Command");

                final android.widget.EditText input =
                        new android.widget.EditText(
                                getApplicationContext());
                // After creating the EditText, add:
                input.setTextColor(android.graphics.Color.WHITE);
                input.setHintTextColor(0xFF888888);
                input.setBackgroundColor(0xFF222244);
                input.setPadding(20, 20, 20, 20);
                input.setHint("e.g. scroll down");
                input.setSingleLine(true);
                builder.setView(input);

                builder.setPositiveButton("Execute",
                        (d, w) -> {
                            String cmd = input.getText()
                                    .toString().trim();
                            if (!cmd.isEmpty()) {
                                showTopBar("⌨️ " + cmd,
                                        "⏳ Processing...", "");
                                processSpoken(cmd);
                            }
                        });
                builder.setNegativeButton("Cancel", null);

                android.app.AlertDialog d = builder.create();
                if (d.getWindow() != null) {
                    d.getWindow().setType(
                            Build.VERSION.SDK_INT
                                    >= Build.VERSION_CODES.O
                                    ? WindowManager.LayoutParams
                                    .TYPE_APPLICATION_OVERLAY
                                    : WindowManager.LayoutParams
                                    .TYPE_PHONE);
                    d.getWindow().setSoftInputMode(
                            android.view.WindowManager
                                    .LayoutParams
                                    .SOFT_INPUT_STATE_VISIBLE);
                }
                d.show();
            } catch (Exception e) { e.printStackTrace(); }
        });
    }



    public void runTaskByName(String taskName) {
        String command = TaskManager.getTask(
                getApplicationContext(), taskName);
        if (command != null) {
            mainHandler.post(() ->
                    handleChainedCommand(command));
        }
    }

    private void togglePause() {
        if (isPaused) {
            isPaused = false;
            pausedByScreenOff = false;
            setCircleEmoji("🎙️");
            showTopBar("Activated", "Listening...", "");
            hideTopBarAfterDelay(1500);
            mainHandler.postDelayed(restartRunnable, 300);
        } else {
            isPaused = true;
            stopListeningInternal();
            setCircleEmoji("⏸️");
            showTopBar("Deactivated", "Tap circle to activate", "");
            hideTopBarAfterDelay(2000);
        }
        updateStatusIndicator();
    }

    // ── TUTORIAL / HELP ─────────────────────────────────────

    // ── DID-YOU-MEAN HELPERS ────────────────────────────────
    // getSuggestions() returns display strings like:
    // "\"click Settings\" — Tap element by name". Pull the quoted
    // example back out and resolve it to a real action code.
    private String firstSuggestionLabel(String suggestion) {
        int start = suggestion.indexOf('"');
        int end = suggestion.indexOf('"', start + 1);
        if (start < 0 || end < 0) return suggestion;
        return suggestion.substring(start + 1, end);
    }

    private String firstSuggestionAction(String suggestion) {
        String example = firstSuggestionLabel(suggestion);
        String action = CommandRegistry.matchCommand(example);
        return action.startsWith("UNKNOWN") ? null : action;
    }

    // ── CUSTOM COMMAND ALIASES (persisted) ──────────────────

    private void loadAliases() {
        commandAliases.clear();
        String raw = vcPrefs.getString("command_aliases", "");
        if (raw.isEmpty()) return;
        for (String pair : raw.split("\\|\\|")) {
            String[] kv = pair.split("::", 2);
            if (kv.length == 2) commandAliases.put(kv[0], kv[1]);
        }
    }

    private void saveAliases() {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, String> e :
                commandAliases.entrySet()) {
            if (sb.length() > 0) sb.append("||");
            sb.append(e.getKey()).append("::").append(e.getValue());
        }
        vcPrefs.edit().putString("command_aliases", sb.toString()).apply();
    }

    // ── READ SCREEN / WHERE AM I ────────────────────────────

    private void readScreenAloud() {
        VoiceControlAccessibility svc = VoiceControlAccessibility.instance;
        if (svc == null) {
            speak("Accessibility service isn't on, so I can't read "
                    + "the screen.");
            scheduleRestart(300);
            return;
        }
        String text = svc.collectScreenText();
        if (text == null || text.trim().isEmpty()) {
            speak("I don't see any readable text on this screen.");
        } else {
            if (text.length() > 600)
                text = text.substring(0, 600) + "... and more";
            speak(text);
        }
        showTopBar("🔊 Reading screen", "", "");
        hideTopBarAfterDelay(1500);
        scheduleRestart(300);
    }

    private void announceContext() {
        VoiceControlAccessibility svc = VoiceControlAccessibility.instance;
        String appLabel = "an unknown app";
        if (svc != null) {
            String pkg = svc.getCurrentPackageName();
            if (pkg != null) {
                try {
                    android.content.pm.PackageManager pm = getPackageManager();
                    appLabel = pm.getApplicationLabel(
                            pm.getApplicationInfo(pkg, 0)).toString();
                } catch (Exception e) { appLabel = pkg; }
            }
        }
        String msg = "You're in " + appLabel;
        speak(msg);
        showTopBar("📍 " + msg, "", "");
        hideTopBarAfterDelay(2000);
        scheduleRestart(300);
    }

    // ── REMINDERS ────────────────────────────────────────────
    // "remind me to check the oven in 10 minutes"
    private boolean scheduleReminder(String lower) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                    "remind me to (.+?) in (\\d+)\\s*(minute|minutes"
                            + "|min|hour|hours|hr)").matcher(lower);
            if (!m.find()) return false;
            String what = m.group(1).trim();
            int amount = Integer.parseInt(m.group(2));
            String unit = m.group(3);
            long millis = unit.startsWith("hour") || unit.equals("hr")
                    ? amount * 3_600_000L : amount * 60_000L;

            android.app.AlarmManager am = (android.app.AlarmManager)
                    getSystemService(ALARM_SERVICE);
            if (am == null) return false;

            Intent i = new Intent(this,
                    com.example.voicecontrolledandroidapplication
                            .services.ReminderReceiver.class);
            i.putExtra("reminder_text", what);
            android.app.PendingIntent pi = android.app.PendingIntent
                    .getBroadcast(this,
                            (int) System.currentTimeMillis(), i,
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT
                                    | android.app.PendingIntent.FLAG_IMMUTABLE);

            long triggerAt = System.currentTimeMillis() + millis;
            am.set(android.app.AlarmManager.RTC_WAKEUP, triggerAt, pi);

            speak("Okay, I'll remind you to " + what + " in "
                    + amount + " " + (unit.startsWith("hour")
                    || unit.equals("hr") ? "hours" : "minutes"));
            showTopBar("⏰ Reminder set", what, "");
            hideTopBarAfterDelay(2000);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ── COMMAND HISTORY VOICE SEARCH ────────────────────────

    private void searchHistory(String query) {
        new Thread(() -> {
            List<CommandLogDB.LogEntry> recent = db.getRecent(200);
            List<CommandLogDB.LogEntry> matches = new ArrayList<>();
            for (CommandLogDB.LogEntry e : recent) {
                if (e.command != null
                        && e.command.toLowerCase().contains(query)) {
                    matches.add(e);
                    if (matches.size() >= 3) break;
                }
            }
            mainHandler.post(() -> {
                if (matches.isEmpty()) {
                    speak("I couldn't find anything in your history "
                            + "matching " + query);
                } else {
                    StringBuilder sb = new StringBuilder(
                            "Found " + matches.size() + " matches. ");
                    for (CommandLogDB.LogEntry e : matches)
                        sb.append("You said ").append(e.command)
                                .append(". ");
                    speak(sb.toString());
                }
                showTopBar("🔎 History search", query, "");
                hideTopBarAfterDelay(2000);
                scheduleRestart(300);
            });
        }).start();
    }

    // ── EMERGENCY CONTACT ────────────────────────────────────
    // Number is set from the Shortcut settings screen. Calls it
    // directly and, if SMS permission is granted, also sends a short
    // "need help" text — silently skips the SMS if that permission
    // isn't there rather than failing the whole command.
    private void triggerEmergency() {
        String number = vcPrefs.getString("emergency_number", "");
        if (number.isEmpty()) {
            speak("No emergency contact is set. Add one in Shortcut "
                    + "settings.");
            showTopBar("⚠️ No emergency contact set",
                    "Add one in Shortcut settings", "");
            hideTopBarAfterDelay(2500);
            scheduleRestart(300);
            return;
        }
        try {
            Intent call = new Intent(Intent.ACTION_CALL,
                    android.net.Uri.parse("tel:" + number));
            call.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(call);
            speak("Calling your emergency contact");
            showTopBar("🚨 Calling emergency contact", number, "");
            hideTopBarAfterDelay(2000);
        } catch (Exception e) {
            e.printStackTrace();
            speak("Couldn't start the call. Check call permission.");
        }
        try {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    this, android.Manifest.permission.SEND_SMS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                android.telephony.SmsManager.getDefault().sendTextMessage(
                        number, null,
                        "I need help. Sent from Voice Control.",
                        null, null);
            }
        } catch (Exception e) { e.printStackTrace(); }
        scheduleRestart(500);
    }

    private void openTutorial() {
        try {
            Intent i = new Intent(this,
                    com.example.voicecontrolledandroidapplication
                            .activities.TutorialActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            showTopBar("📘 Opening tutorial", "", "");
            hideTopBarAfterDelay(1000);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void openChatbot() {
        try {
            Intent i = new Intent(this,
                    com.example.voicecontrolledandroidapplication
                            .activities.ChatbotActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            showTopBar("🤖 Opening AI chatbot", "", "");
            hideTopBarAfterDelay(1000);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── SHOW LABELS ─────────────────────────────────────────

    private void doShowLabels() {
        VoiceControlAccessibility svc = VoiceControlAccessibility.instance;
        if (svc == null) {
            showTopBar("⚠️ Labels unavailable",
                    "Turn on Accessibility Service first", "");
            hideTopBarAfterDelay(2000);
            scheduleRestart(300);
            return;
        }
        java.util.List<android.graphics.Rect> bounds = svc.showLabels();
        if (bounds.isEmpty()) {
            showTopBar("No labels found",
                    "Nothing tappable detected on this screen", "");
            hideTopBarAfterDelay(1800);
            scheduleRestart(300);
            return;
        }
        currentLabelBounds = bounds;
        drawLabelOverlay(bounds);
        labelsShowing = true;
        showTopBar("🔢 " + bounds.size() + " labels shown",
                "Say a number to click it, or \"hide labels\"", "");
        hideTopBarAfterDelay(3000);
        scheduleRestart(300);
    }

    private void doHideLabels() {
        labelsShowing = false;
        currentLabelBounds = new ArrayList<>();
        removeLabelOverlay();
        VoiceControlAccessibility svc = VoiceControlAccessibility.instance;
        if (svc != null) svc.hideLabels();
        showTopBar("Labels hidden", "", "");
        hideTopBarAfterDelay(1000);
        scheduleRestart(300);
    }

    private void clickLabelNumber(int n) {
        VoiceControlAccessibility svc = VoiceControlAccessibility.instance;
        boolean ok = svc != null && svc.clickLabel(n);
        doHideLabels();
        if (ok) showTopBar("✅ Clicked " + n, "", "");
        else showTopBar("⚠️ No label " + n, "", "");
        hideTopBarAfterDelay(1200);
    }

    // Non-touchable numbered badges drawn over every clickable element
    private void drawLabelOverlay(java.util.List<android.graphics.Rect> bounds) {
        removeLabelOverlay();
        labelOverlayView = new View(this) {
            @Override
            protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                android.graphics.Paint bg = new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG);
                bg.setColor(0xFF1565C0);
                android.graphics.Paint border = new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG);
                border.setColor(0xFFFFFFFF);
                border.setStyle(android.graphics.Paint.Style.STROKE);
                border.setStrokeWidth(2f);
                android.graphics.Paint txt = new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG);
                txt.setColor(0xFFFFFFFF);
                txt.setTextSize(26f);
                txt.setTextAlign(android.graphics.Paint.Align.CENTER);
                txt.setFakeBoldText(true);
                for (int i = 0; i < bounds.size(); i++) {
                    android.graphics.Rect r = bounds.get(i);
                    float cx = r.left + 22f;
                    float cy = r.top + 22f;
                    canvas.drawCircle(cx, cy, 20f, bg);
                    canvas.drawCircle(cx, cy, 20f, border);
                    canvas.drawText(String.valueOf(i + 1),
                            cx, cy + 9f, txt);
                }
            }
        };
        labelOverlayView.setWillNotDraw(false);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        try {
            wm.addView(labelOverlayView, p);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void removeLabelOverlay() {
        if (labelOverlayView != null) {
            try { wm.removeView(labelOverlayView); }
            catch (Exception e) { e.printStackTrace(); }
            labelOverlayView = null;
        }
    }

    private static final String[] NUMBER_WORDS = {
            "zero", "one", "two", "three", "four", "five", "six",
            "seven", "eight", "nine", "ten", "eleven", "twelve",
            "thirteen", "fourteen", "fifteen", "sixteen", "seventeen",
            "eighteen", "nineteen", "twenty"
    };

    // Accepts "2" or "two" (up to twenty). Returns null if not a number.
    private Integer parseSpokenNumber(String s) {
        s = s.trim();
        try {
            return Integer.parseInt(s);
        } catch (Exception ignored) { }
        for (int i = 0; i < NUMBER_WORDS.length; i++)
            if (NUMBER_WORDS[i].equals(s)) return i;
        return null;
    }

    // ── SPEECH ────────────────────────────────────────────

    private void setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.e(TAG, "Speech not available!");
            return;
        }
        buildRecognizer();
    }

    private void buildRecognizer() {
        try {
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
                speechRecognizer = null;
            }
            speechRecognizer =
                    SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(
                    makeListener());
            // Release audio focus immediately after building
            // so background audio can continue
            AudioManager am = (AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null) {
                am.abandonAudioFocus(null);
            }
        } catch (Exception e) {
            Log.e(TAG, "Build error: " + e.getMessage());
        }
    }

    // Mutes STREAM_MUSIC (where the recognizer's earcon plays) right
    // before we start listening. Restored in unmuteBeepStream(), called
    // as soon as the listening burst ends (results/error) or is
    // cancelled (manual pause, screen off). Only mutes for the few
    // seconds a burst actually takes, not the whole time the app runs.
    private void muteBeepStream() {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am == null) return;
            savedMusicVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            if (savedMusicVolume > 0) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
                beepMuted = true;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void unmuteBeepStream() {
        try {
            if (!beepMuted) return;
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null && savedMusicVolume >= 0) {
                am.setStreamVolume(
                        AudioManager.STREAM_MUSIC, savedMusicVolume, 0);
            }
            beepMuted = false;
        } catch (Exception e) { e.printStackTrace(); }
    }

    private RecognitionListener makeListener() {
        return new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle b) {
                isListening = true;
                setCircleEmoji("🔴");
            }

            @Override
            public void onResults(Bundle results) {
                isListening = false;
                unmuteBeepStream();
                setCircleEmoji("🎙️");
                ArrayList<String> matches =
                        results.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String spoken = matches.get(0);
                    Log.d(TAG, "Heard: " + spoken);
                    showTopBar("🗣️ " + spoken, "⏳ Processing...", "");
                    processSpoken(spoken);
                } else {
                    scheduleRestart(500);
                }
            }

            @Override
            public void onError(int error) {
                isListening = false;
                unmuteBeepStream();
                setCircleEmoji("🎙️");
                if (!serviceActive || isPaused) return;
                long delay;
                switch (error) {
                    case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                        mainHandler.postDelayed(() -> {
                            buildRecognizer();
                            scheduleRestart(2000);
                        }, 3000);
                        return;
                    case SpeechRecognizer.ERROR_NO_MATCH:
                    case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                        delay = 500; break;
                    case SpeechRecognizer.ERROR_AUDIO:
                        delay = 3000; break;
                    case SpeechRecognizer.ERROR_SERVER:
                    case SpeechRecognizer.ERROR_NETWORK:
                        delay = 5000; break;
                    default:
                        delay = 1500; break;
                }
                scheduleRestart(delay);
            }

            @Override public void onBeginningOfSpeech() { setCircleEmoji("🔴"); }
            @Override public void onEndOfSpeech() { setCircleEmoji("⏳"); }
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int i, Bundle b) {}
        };
    }

    private void startListeningBackground() {
        if (!serviceActive || isPaused || isListening || !screenOn) return;
        if (speechRecognizer == null) buildRecognizer();
        try {
            Intent intent = new Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    Locale.getDefault());
            intent.putExtra(
                    RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(
                    RecognizerIntent.EXTRA_CALLING_PACKAGE,
                    getPackageName());
            // CRITICAL: prefer offline = no audio interruption
            intent.putExtra(
                    RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
            // Reduce silence timeouts for faster response
            intent.putExtra(
                    RecognizerIntent
                            .EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                    500L);
            intent.putExtra(
                    RecognizerIntent
                            .EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    800L);
            intent.putExtra(
                    RecognizerIntent
                            .EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                    500L);
            muteBeepStream();
            speechRecognizer.startListening(intent);
        } catch (Exception e) {
            Log.e(TAG, "Listen error: " + e.getMessage());
            isListening = false;
            unmuteBeepStream();
            scheduleRestart(2000);
        }
    }



    private void scheduleRestart(long ms) {
        mainHandler.removeCallbacks(restartRunnable);
        mainHandler.postDelayed(restartRunnable, ms);
    }

    // ── PROCESS ───────────────────────────────────────────
    private void greetUser() {
        String[] greetings = {
                "Hey! I'm Riya, listening!",
                "Hi there! Riya here, what can I do?",
                "Hello! Ready to help!",
                "Riya here! Say your command!"
        };
        String msg = greetings[
                (int)(Math.random() * greetings.length)];
        showTopBar("👋 Hey Riya!", msg, "");
        hideTopBarAfterDelay(3000);
        speak(msg);
    }

    // ── SHARED TTS HELPER (used by confirmations, read screen,
    // where-am-I, reminders, aliases, everything voiced) ──────
    private void speak(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            if (vcPrefs != null) {
                ttsRate  = vcPrefs.getFloat("tts_rate", 1.0f);
                ttsPitch = vcPrefs.getFloat("tts_pitch", 1.0f);
            }
            if (tts == null) {
                tts = new android.speech.tts.TextToSpeech(
                        getApplicationContext(), status -> {
                    if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                        tts.setSpeechRate(ttsRate);
                        tts.setPitch(ttsPitch);
                        tts.speak(text,
                                android.speech.tts.TextToSpeech.QUEUE_FLUSH,
                                null, null);
                    }
                });
            } else {
                tts.setSpeechRate(ttsRate);
                tts.setPitch(ttsPitch);
                tts.speak(text,
                        android.speech.tts.TextToSpeech.QUEUE_FLUSH,
                        null, null);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
    // Timeout to clear stuck "processing" state
    private static final long CMD_TIMEOUT = 3000; // 5 seconds


    private void launchKnownApp(String packageName) {
        try {
            PackageManager pm = getPackageManager();
            Intent i = pm.getLaunchIntentForPackage(
                    packageName);
            if (i != null) {
                i.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
                showTopBar("🚀 Opening...", packageName, "");
                hideTopBarAfterDelay(1000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final Handler timeoutHandler = new Handler(Looper.getMainLooper());

    private void processSpoken(String spoken) {

        String lower = spoken.toLowerCase().trim();
        // ── SLEEP MODE CHECK ─────────────────────────
        if (isSleeping) {
            // Only allow "resume" while sleeping
            if (lower.equals("resume")
                    || lower.equals("wake up")
                    || lower.equals("wake")
                    || lower.contains("resume")) {
                isSleeping = false;
                setCircleEmoji("🎙️");
                showTopBar("✅ Resumed", "Listening again!", "");
                hideTopBarAfterDelay(2000);
                scheduleRestart(300);
            } else {
                // Ignore everything else — restart silently
                scheduleRestart(300);
            }
            return; // ← stop all other processing
        }

        // ── SLEEP COMMAND ────────────────────────────
        // "go to sleep" / "sleep mode" / "go to sleep for 10 seconds"
        if (lower.contains("sleep")) {

            // Check for timed sleep: "sleep for 10 seconds"
            int seconds = extractSleepSeconds(lower);

            if (seconds > 0) {
                // Timed sleep
                isSleeping = true;
                setCircleEmoji("😴");
                showTopBar("😴 Sleeping for " + seconds + "s",
                        "Will resume automatically...", "");
                hideTopBarAfterDelay(2000);
                scheduleRestart(300);

                // Auto wake after X seconds
                mainHandler.postDelayed(() -> {
                    isSleeping = false;
                    setCircleEmoji("🎙️");
                    showTopBar("✅ Awake!", "Listening again!", "");
                    hideTopBarAfterDelay(2000);
                    scheduleRestart(300);
                }, seconds * 1000L);

            } else {
                // Indefinite sleep
                isSleeping = true;
                setCircleEmoji("😴");
                showTopBar("😴 Sleep Mode",
                        "Say 'resume' to wake up", "");
                hideTopBarAfterDelay(3000);
                scheduleRestart(300);
            }
            return;
        }

        // ── DID-YOU-MEAN CONFIRMATION (yes/no) ────────
        if (pendingConfirmAction != null) {
            if (lower.equals("yes") || lower.equals("yeah")
                    || lower.equals("yep") || lower.equals("correct")
                    || lower.equals("right")) {
                String action = pendingConfirmAction;
                String label  = pendingConfirmLabel;
                pendingConfirmAction = null;
                pendingConfirmLabel  = null;
                executeAndShow(label != null ? label : lower, action);
                return;
            }
            if (lower.equals("no") || lower.equals("nope")
                    || lower.equals("cancel")) {
                pendingConfirmAction = null;
                pendingConfirmLabel  = null;
                showTopBar("Cancelled", "", "");
                hideTopBarAfterDelay(1000);
                scheduleRestart(300);
                return;
            }
            // Anything else: drop the pending confirmation and
            // keep processing this utterance normally.
            pendingConfirmAction = null;
            pendingConfirmLabel  = null;
        }

        // ── CUSTOM COMMAND ALIASES ───────────────────
        // "when I say 'my banking app', open [specific app]" style,
        // spoken as: create alias my banking app for open sbi bank
        if (lower.startsWith("create alias ")
                && lower.contains(" for ")) {
            int forIdx = lower.indexOf(" for ", 13);
            String aliasName = lower.substring(13, forIdx).trim();
            String target = lower.substring(forIdx + 5).trim();
            if (!aliasName.isEmpty() && !target.isEmpty()) {
                commandAliases.put(aliasName, target);
                saveAliases();
                showTopBar("✅ Alias saved",
                        "\"" + aliasName + "\" → \"" + target + "\"", "");
                speak("Saved. Now saying " + aliasName
                        + " will do " + target);
                hideTopBarAfterDelay(2500);
                scheduleRestart(300);
                return;
            }
        }
        if (lower.startsWith("remove alias ")) {
            String aliasName = lower.substring(13).trim();
            if (commandAliases.remove(aliasName) != null) {
                saveAliases();
                showTopBar("Alias removed", aliasName, "");
                speak("Removed alias " + aliasName);
            } else {
                showTopBar("No such alias", aliasName, "");
                speak("I don't have an alias called " + aliasName);
            }
            hideTopBarAfterDelay(2000);
            scheduleRestart(300);
            return;
        }
        // Exact-match alias substitution — swaps the spoken phrase
        // for its saved target and keeps processing normally.
        if (commandAliases.containsKey(lower)) {
            String target = commandAliases.get(lower);
            spoken = target;
            lower = target.toLowerCase().trim();
        }

        // ── CONTINUOUS DICTATION MODE ─────────────────
        if (lower.equals("start dictation")
                || lower.equals("begin dictation")
                || lower.equals("start typing mode")) {
            continuousDictation = true;
            showTopBar("⌨️ Dictation mode on",
                    "Say \"stop typing\" to end", "");
            speak("Dictation mode on. Say stop typing when done.");
            hideTopBarAfterDelay(2000);
            scheduleRestart(300);
            return;
        }
        if (continuousDictation) {
            if (lower.equals("stop typing")
                    || lower.equals("stop dictation")
                    || lower.equals("end dictation")) {
                continuousDictation = false;
                showTopBar("⌨️ Dictation mode off", "", "");
                speak("Dictation mode off.");
                hideTopBarAfterDelay(1500);
                scheduleRestart(300);
                return;
            }
            // Everything else while dictating goes straight into
            // the currently focused text field.
            executeAndShow(spoken, "APPEND:" + spoken);
            return;
        }

        // ── REPEAT LAST COMMAND ───────────────────────
        if (lower.equals("repeat") || lower.equals("repeat that")
                || lower.equals("do that again")
                || lower.equals("say that again")) {
            if (lastSpokenCommand != null) {
                String toRepeat = lastSpokenCommand;
                showTopBar("🔁 Repeating", toRepeat, "");
                handleChainedCommand(toRepeat);
            } else {
                speak("Nothing to repeat yet.");
                showTopBar("Nothing to repeat", "", "");
                hideTopBarAfterDelay(1500);
                scheduleRestart(300);
            }
            return;
        }

        // ── UNDO ───────────────────────────────────────
        // Best-effort: presses system Back, which reverses most
        // navigation-style actions (opening a screen, a menu).
        // It can't reverse things like a sent message or a typed
        // character — being upfront about that in the spoken reply.
        if (lower.equals("undo") || lower.equals("undo that")
                || lower.equals("go back to before that")) {
            VoiceControlAccessibility svc =
                    VoiceControlAccessibility.instance;
            boolean ok = svc != null && svc.performGlobalAction(
                    android.accessibilityservice.AccessibilityService
                            .GLOBAL_ACTION_BACK);
            speak(ok ? "Undone" : "I couldn't undo that");
            showTopBar(ok ? "↩️ Undone" : "⚠️ Can't undo",
                    "Undo goes back a screen — it can't reverse "
                            + "everything, like a message you sent", "");
            hideTopBarAfterDelay(2500);
            scheduleRestart(300);
            return;
        }

        // ── READ SCREEN ────────────────────────────────
        if (lower.equals("read screen")
                || lower.equals("read this screen")
                || lower.equals("read the screen")) {
            readScreenAloud();
            return;
        }

        // ── WHERE AM I ─────────────────────────────────
        if (lower.equals("where am i")
                || lower.equals("what screen is this")
                || lower.equals("what app is this")) {
            announceContext();
            return;
        }

        // ── REMINDERS ──────────────────────────────────
        // "remind me to check the oven in 10 minutes"
        if (lower.startsWith("remind me to ")) {
            boolean ok = scheduleReminder(lower);
            if (!ok) {
                speak("Sorry, I couldn't understand that reminder "
                        + "time. Try: remind me to check the oven "
                        + "in 10 minutes.");
                showTopBar("⚠️ Couldn't set reminder",
                        "Say: remind me to ___ in N minutes", "");
                hideTopBarAfterDelay(2500);
            }
            scheduleRestart(300);
            return;
        }

        // ── COMMAND HISTORY VOICE SEARCH ──────────────
        if (lower.startsWith("search history for ")) {
            searchHistory(lower.substring(20).trim());
            return;
        }

        // ── EMERGENCY CONTACT ──────────────────────────
        if (lower.equals("call emergency contact")
                || lower.equals("emergency")
                || lower.equals("help me")
                || lower.equals("call for help")) {
            triggerEmergency();
            return;
        }

        // ── AI CHATBOT ─────────────────────────────────
        if (lower.equals("ask ai") || lower.equals("chat with ai")
                || lower.equals("open chatbot")
                || lower.equals("ai chat")
                || lower.equals("talk to ai")
                || lower.equals("open assistant")) {
            openChatbot();
            scheduleRestart(300);
            return;
        }

        // ── TUTORIAL / HELP ───────────────────────────
        if (lower.equals("tutorial") || lower.equals("show tutorial")
                || lower.equals("open tutorial")
                || lower.equals("start tutorial")
                || lower.equals("teach me")
                || lower.equals("help") || lower.equals("i need help")
                || lower.equals("how do i use this")
                || lower.equals("what can i say")
                || lower.equals("show help")) {
            openTutorial();
            scheduleRestart(300);
            return;
        }

        // ── SHOW / HIDE LABELS ───────────────────────
        if (lower.equals("show labels") || lower.equals("show label")
                || lower.equals("labels on")) {
            doShowLabels();
            return;
        }
        if (lower.equals("hide labels") || lower.equals("hide label")
                || lower.equals("clear labels")
                || lower.equals("labels off")) {
            doHideLabels();
            return;
        }
        // While labels are on screen: a bare number, or
        // "click <number>" / "tap <number>", taps that label directly
        if (labelsShowing) {
            Integer n = parseSpokenNumber(lower);
            if (n == null && (lower.startsWith("click ")
                    || lower.startsWith("tap ")
                    || lower.startsWith("click on ")
                    || lower.startsWith("tap on "))) {
                String rest = lower.replaceFirst(
                        "^(click|tap)( on)? ", "").trim();
                n = parseSpokenNumber(rest);
            }
            if (n != null) {
                clickLabelNumber(n);
                return;
            }
        }

        // ... rest of your existing processSpoken() code
        // Check wake word
        // REPLACE the wake word block with this:
        final String spokenFinal = spoken;
        // ── Start timeout ────────────────────────────────────
        startCommandTimeout();

        // ── Fix spaced single letters: "H E L L O" → "hello"
        lower = fixSpacedLetters(lower);
        spoken = lower;

        // ── "okay" → "ok" fix ────────────────────────────────
        lower = lower.replace("okay", "ok")
                .replace("o k", "ok");

        // ── Number words fix for typing ──────────────────────
        // "click four" → "click 4"
        lower = replaceNumberWords(lower);
        // Fix "back space" → "backspace"
        lower = lower
                .replace("back space", "backspace")
                .replace("back word", "backword");
        spoken = lower;

        // Add this BEFORE the media intercept block in processSpoken():
// ── FAST PATH for common open commands ──────────────────────
        if (lower.startsWith("open ") && !lower.contains(" and ")) {
            String appName = lower.substring(5).trim();
            if (!appName.isEmpty() && !isQuickSettingsWord(appName)) {
                cancelTimeout();
                openApp(appName);
                showTopBar("🗣️ " + spoken, "✅ OPEN:" + appName, "");
                db_logAsync(spoken, "OPEN:" + appName, "SUCCESS");
                hideTopBarAfterDelay(1000);
                scheduleRestart(50);
                return;
            }
        }


        for (String wake : WAKE_VARIANTS) {
            if (lower.contains(wake)) {
                // Check if there's a command AFTER the wake word
                String afterWake = lower
                        .substring(lower.indexOf(wake)
                                + wake.length())
                        .trim();

                if (afterWake.isEmpty()) {
                    // Just greeting — no command
                    cancelTimeout();
                    greetUser();
                    scheduleRestart(2000);
                    return;
                } else {
                    // Has command after wake word — run it!
                    // Remove the wake word, keep command only
                    spoken = afterWake;
                    lower  = afterWake;
                    // Continue processing as normal command
                    break; // exit the for loop
                }
            }
        }


        // Add this BEFORE local match section:
// Direct known app opens — zero delay
        if (lower.equals("open whatsapp")
                || lower.equals("whatsapp")) {
            cancelTimeout();
            launchKnownApp("com.whatsapp");
            scheduleRestart(300);
            return;
        }
        if (lower.equals("open youtube")
                || lower.equals("youtube")) {
            cancelTimeout();
            launchKnownApp(
                    "com.google.android.youtube");
            scheduleRestart(300);
            return;
        }
        if (lower.equals("open instagram")
                || lower.equals("instagram")) {
            cancelTimeout();
            launchKnownApp("com.instagram.android");
            scheduleRestart(300);
            return;
        }
        if (lower.equals("open chrome")
                || lower.equals("chrome")) {
            cancelTimeout();
            launchKnownApp("com.android.chrome");
            scheduleRestart(300);
            return;
        }



        // ── Media commands — intercept before AI ─────────────
        if (lower.contains("play song")
                || lower.contains("play music")
                || lower.contains("play video")

                || lower.contains("pause song")
                || lower.contains("pause music")
                || lower.contains("pause video")
                || lower.contains("next song")
                || lower.contains("next video")
                || lower.contains("previous song")
                || lower.contains("previous video")
                || lower.contains("stop song")
                || lower.contains("stop video")) {
            cancelTimeout();
            if (lower.contains("next"))
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, "MEDIA_NEXT"));
            else if (lower.contains("previous")
                    || lower.contains("prev"))
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, "MEDIA_PREV"));
            else if (lower.contains("pause")
                    || lower.contains("stop"))
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, "MEDIA_PAUSE"));
            else
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, "MEDIA_PLAY"));
            return;
        }

        // ── Three dots ───────────────────────────────────────
        if (lower.contains("three dots")
                || lower.contains("3 dots")
                || lower.contains("more options")) {
            cancelTimeout();
            mainHandler.post(() ->
                    executeAndShow(spokenFinal, "THREE_DOTS"));
            return;
        }

        // ── Color click ──────────────────────────────────────
        if (lower.startsWith("click red")
                || lower.startsWith("tap red")
                || lower.startsWith("click green")
                || lower.startsWith("tap green")
                || lower.startsWith("click blue")
                || lower.startsWith("tap blue")) {
            cancelTimeout();
            String color = lower.replaceAll(
                            ".*(click|tap)\\s+", "")
                    .replaceAll("\\s+button.*", "").trim();
            mainHandler.post(() ->
                    executeAndShow(spokenFinal, "CLICK_COLOR:" + color));
            return;
        }

        // ── Chained commands ─────────────────────────────────
        if (lower.contains(" and ")) {
            handleChainedCommand(spoken);
            return;
        }

        // ── WhatsApp direct ──────────────────────────────────
        if (lower.startsWith("send message to ")) {
            String rest = lower.substring(16).trim();
            int idx = rest.indexOf(" ");
            if (idx > 0) {
                cancelTimeout();
                sendWhatsAppMessage(rest.substring(0, idx),
                        rest.substring(idx + 1));
                scheduleRestart(100);
                return;
            }
        }
        if (lower.startsWith("whatsapp call ")) {
            cancelTimeout();
            whatsappCall(lower.substring(14).trim());
            scheduleRestart(100);
            return;
        }
        if (lower.startsWith("whatsapp ")) {
            cancelTimeout();
            openWhatsAppChat(lower.substring(9).trim());
            scheduleRestart(100);
            return;
        }

        // ── Call ─────────────────────────────────────────────
        if (lower.startsWith("call ")) {
            String person = lower.substring(5).trim();
            if (!person.isEmpty()) {
                cancelTimeout();
                final String sp = spoken;
                mainHandler.post(() ->
                        executeAndShow(sp, "CALL:" + person));
                return;
            }
        }

        // ── Open + search ────────────────────────────────────
        if (lower.startsWith("open ")
                && lower.contains(" and search")) {
            int si = lower.indexOf(" and search");
            String appName = lower.substring(5, si).trim();
            String query = lower.substring(si + 11).trim()
                    .replace("for ", "").trim();
            cancelTimeout();
            openAppAndSearch(appName, query);
            return;
        }

        // ── Custom tasks ─────────────────────────────────────
        // Check if spoken word matches a saved task name
        String taskCommand = TaskManager.getTask(
                getApplicationContext(), lower.trim());
        if (taskCommand != null) {
            cancelTimeout();
            final String tc = taskCommand;
            final String lowerFinal = lower;
            mainHandler.post(() -> {
                showTopBar("📋 Task: " + lowerFinal,
                        "▶ Running...", "");
                handleChainedCommand(tc);
            });
            return;
        }

        if (lower.startsWith("long press ")) {
            String target = lower.substring(11).trim();
            cancelTimeout();
            mainHandler.post(() ->
                    executeAndShow(spokenFinal, "LONG_PRESS:" + target));
            return;
        }

        if (lower.equals("open settings")
                || lower.equals("settings")
                || lower.equals("go to settings")) {
            cancelTimeout();
            try {
                Intent si = new Intent(Settings.ACTION_SETTINGS);
                si.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(si);
                showTopBar("⚙️ Settings", "Opening...", "");
                hideTopBarAfterDelay(2000);
                scheduleRestart(100);
            } catch (Exception e) { e.printStackTrace(); }
            return;
        }


        // Arrow symbols treated as enter
        if (lower.equals("arrow")
                || lower.equals("up arrow")
                || lower.equals("right arrow")
                || lower.equals("send arrow")
                || lower.equals("go arrow")) {
            cancelTimeout();
            mainHandler.post(() ->
                    executeAndShow(spokenFinal, "PRESS_ENTER"));
            return;
        }


        // Arrow/enter words
        if (lower.equals("enter")
                || lower.equals("go")
                || lower.equals("done")
                || lower.equals("search now")
                || lower.contains("press enter")
                || lower.contains("click enter")
                || lower.contains("arrow")) {
            cancelTimeout();
            mainHandler.post(() ->
                    executeAndShow(spokenFinal, "PRESS_ENTER"));
            return;
        }

// Append command
        if (lower.startsWith("append ")
                || lower.startsWith("add ")
                || lower.startsWith("continue ")) {
            String text = lower.contains(" ")
                    ? lower.substring(lower.indexOf(" ") + 1)
                    .trim()
                    : "";
            if (!text.isEmpty()) {
                cancelTimeout();
                final String t = text;
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, "APPEND:" + t));
                return;
            }
        }
        // ── Local match ──────────────────────────────────────
        String localAction =
                CommandRegistry.matchCommand(spoken);
        Log.d(TAG, "Local: " + localAction);

        if (!localAction.startsWith("UNKNOWN")) {
            cancelTimeout();
            executeAndShow(spokenFinal, localAction);
            return;
        }

        // ── AI fallback ──────────────────────────────────────
        GeminiHelper.getIntent(spoken, aiAction -> {
            cancelTimeout();
            if (aiAction == null
                    || aiAction.equals("UNKNOWN")
                    || aiAction.equals("AI_ERROR")) {
                List<String> sugg =
                        CommandRegistry.getSuggestions(spokenFinal);
                String tip;
                if (sugg.isEmpty())
                    tip = "Try: open YouTube, scroll down";
                else if (sugg.size() == 1)
                    tip = "Did you mean: " + sugg.get(0);
                else
                    tip = "Did you mean: " + sugg.get(0)
                            + " OR " + sugg.get(1);
                String confirmAction = sugg.isEmpty() ? null
                        : firstSuggestionAction(sugg.get(0));
                String confirmLabel = sugg.isEmpty() ? null
                        : firstSuggestionLabel(sugg.get(0));
                mainHandler.post(() -> {
                    showTopBar("❓ \"" + spokenFinal + "\"",
                            "Not recognized", tip);
                    db.log(spokenFinal, "UNKNOWN", "FAILED");
                    if (confirmAction != null) {
                        pendingConfirmAction = confirmAction;
                        pendingConfirmLabel  = confirmLabel;
                        speak("Did you mean " + confirmLabel
                                + "? Say yes or no.");
                    }
                    hideTopBarAfterDelay(3000);
                    scheduleRestart(100);
                });
            } else {
                mainHandler.post(() ->
                        executeAndShow(spokenFinal, aiAction));
            }
        });
    }

    // Fix "H E L L O" → "hello"
    private String fixSpacedLetters(String text) {
        // Match sequences of single letters separated by spaces
        return text.replaceAll(
                "(?<![a-z])([a-z]) ([a-z])(?= [a-z]|$)",
                "$1$2");
    }

    // Replace number words with digits
    private String replaceNumberWords(String text) {
        return text
                .replace("number one", "1")
                .replace("number two", "2")
                .replace("number three", "3")
                .replace("number four", "4")
                .replace("number five", "5")
                .replace("number six", "6")
                .replace("number seven", "7")
                .replace("number eight", "8")
                .replace("number nine", "9")
                .replace("number zero", "0")
                .replace("digit one", "1")
                .replace("digit two", "2")
                .replace("digit three", "3")
                .replace("digit four", "4")
                .replace("digit five", "5")
                .replace("digit six", "6")
                .replace("digit seven", "7")
                .replace("digit eight", "8")
                .replace("digit nine", "9")
                .replace("digit zero", "0");
    }

    // Auto-clear if stuck processing
    private void startCommandTimeout() {

        timeoutHandler.removeCallbacksAndMessages(null);
        timeoutHandler.postDelayed(() -> {
            // If still showing processing after 5s, clear it
            mainHandler.post(() -> {
                if (topBarView != null)
                    topBarView.setVisibility(View.GONE);
                setCircleEmoji("🎙️");
                scheduleRestart(200);
            });
            Log.w(TAG, "Command timeout — restarting");
        }, CMD_TIMEOUT);
    }

    private void cancelTimeout() {
        if (timeoutHandler != null)
            timeoutHandler.removeCallbacksAndMessages(null);
    }

    // Handle chained commands: "open youtube and scroll down"
    private void handleChainedCommand(String spoken) {
        String[] parts = spoken.toLowerCase().split(" and ");
        executeChainStep(parts, 0);
    }

    private void executeChainStep(
            String[] parts, int index) {
        if (index >= parts.length) {
            scheduleRestart(100);
            return;
        }

        final String part = parts[index].trim();
        final int nextIndex = index + 1;
        // ── SLEEP/WAIT as a chain step — pure delay, no action lookup ──
        if (part.startsWith("sleep") || part.startsWith("wait")) {
            int secs = extractSleepSeconds(part);
            if (secs <= 0) secs = 2; // default if no number was said
            showTopBar("😴 Waiting " + secs + "s",
                    "Step " + (index + 1) + "/" + parts.length, "");
            mainHandler.postDelayed(
                    () -> executeChainStep(parts, nextIndex),
                    secs * 1000L);
            return;
        }
        // Pipe handling
        if (part.contains("|")) {
            String[] conds = part.split("\\|");
            String primary = conds[0].trim();
            String fallback = conds.length > 1
                    ? conds[1].trim() : null;
            String act = CommandRegistry.matchCommand(primary);
            if (!act.startsWith("UNKNOWN")) {
                execute(act);
            } else if (fallback != null) {
                String fb = CommandRegistry.matchCommand(
                        fallback);
                if (!fb.startsWith("UNKNOWN")) execute(fb);
            }
            mainHandler.postDelayed(
                    () -> executeChainStep(parts, nextIndex),
                    1200);
            return;
        }

        String action = CommandRegistry.matchCommand(part);
        boolean isOpen = part.startsWith("open ")
                || part.startsWith("launch ")
                || action.startsWith("OPEN:");

        if (!action.startsWith("UNKNOWN")) {
            // Execute and schedule next step
            execute(action);
            showTopBar("🗣️ " + part,
                    "✅ " + (index+1) + "/" + parts.length, "");

            if (isOpen) {
                waitForWindowChange(
                        () -> executeChainStep(parts, nextIndex));
            } else {
                long delay = 1000;
                if (part.startsWith("type")
                        || part.startsWith("search"))
                    delay = 800;
                else if (part.equals("send")
                        || part.equals("enter")
                        || part.startsWith("press enter"))
                    delay = 500;
                mainHandler.postDelayed(
                        () -> executeChainStep(parts, nextIndex),
                        delay);
            }
        } else {
            // AI fallback — next step scheduled INSIDE callback
            GeminiHelper.getIntent(part, ai -> {
                mainHandler.post(() -> {
                    if (ai != null
                            && !ai.equals("UNKNOWN")
                            && !ai.equals("AI_ERROR")) {
                        execute(ai);
                        showTopBar("🗣️ " + part,
                                "🤖 " + (index+1)
                                        + "/" + parts.length, "");
                    }
                    // Always proceed to next step
                    mainHandler.postDelayed(
                            () -> executeChainStep(
                                    parts, nextIndex),
                            1000);
                });
            });
            // NOTHING after this — next step is in callback
        }
    }

    // Wait for screen to change (app loaded)
// then call next command
    private void waitForWindowChange(Runnable next) {
        VoiceControlAccessibility svc =
                VoiceControlAccessibility.instance;

        // Get current package
        String currentPkg = getCurrentPackage();

        // Poll every 300ms for up to 5s
        final int[] attempts = {0};
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                attempts[0]++;
                String newPkg = getCurrentPackage();
                boolean changed = newPkg != null
                        && !newPkg.equals(currentPkg);
                boolean timeout = attempts[0] > 16; // 5s

                if (changed || timeout) {
                    // Extra 400ms for UI to settle
                    mainHandler.postDelayed(next, 400);
                } else {
                    mainHandler.postDelayed(this, 300);
                }
            }
        });
    }

    private String getCurrentPackage() {
        VoiceControlAccessibility svc =
                VoiceControlAccessibility.instance;
        if (svc == null) return null;
        try {
            android.view.accessibility.AccessibilityNodeInfo
                    root = svc.getRootInActiveWindow();
            if (root != null && root.getPackageName() != null)
                return root.getPackageName().toString();
        } catch (Exception e) { e.printStackTrace(); }
        return null;
    }


    private boolean isQuickSettingsWord(String s) {
        return s.equals("settings") || s.equals("wifi")
                || s.equals("bluetooth") || s.equals("notifications");
    }

    private void db_logAsync(String cmd, String action, String status) {
        new Thread(() -> db.log(cmd, action, status)).start();
    }

    private void executeAndShow(String spoken, String action) {
        showTopBar("🗣️ " + spoken, "✅ " + action, "");
        execute(action);
        lastSpokenCommand  = spoken;
        lastActionExecuted = action;
        speak(humanizeAction(action));
        // Move DB log to background — was blocking main thread
        new Thread(() -> db.log(spoken, action, "SUCCESS")).start();
        hideTopBarAfterDelay(1000);
        scheduleRestart(50);
    }

    // Turns an action code into a short spoken confirmation, e.g.
    // "SCROLL_DOWN" → "scrolled down", "CLICK:Settings" → "clicked Settings"
    private String humanizeAction(String action) {
        if (action == null || action.isEmpty()) return "";
        String verb = action;
        String arg = "";
        int colon = action.indexOf(':');
        if (colon > 0) {
            verb = action.substring(0, colon);
            arg = action.substring(colon + 1).trim();
        }
        String friendly = verb.toLowerCase().replace('_', ' ');
        // A few make more sense in past tense
        switch (verb) {
            case "CLICK": return "Clicked " + arg;
            case "TYPE": return "Typed";
            case "APPEND": return "";  // stay quiet during dictation bursts
            case "OPEN": return "Opening " + arg;
            case "CALL": return "Calling " + arg;
            case "SEARCH": return "Searching " + arg;
            case "SCROLL_DOWN": return "Scrolled down";
            case "SCROLL_UP": return "Scrolled up";
            case "BACK": return "Went back";
            case "HOME": return "Went home";
            default: return friendly;
        }
    }
    // ── EXECUTE ───────────────────────────────────────────
    private boolean isCallerTrusted() {
        // Only allow commands from our own service
        return true; // Already safe —
        // commands only come from our SpeechRecognizer
    }



    private int extractSleepSeconds(String text) {
        // Match patterns like:
        // "sleep for 10 seconds"
        // "sleep 10 seconds"
        // "go to sleep for 30 seconds"
        // "sleep for 2 minutes"
        try {
            String[] words = text.split("\\s+");
            for (int i = 0; i < words.length; i++) {
                int num = -1;
                try {
                    num = Integer.parseInt(words[i]);
                } catch (NumberFormatException e) {
                    // try word number
                    num = wordToNumber(words[i]);
                }

                if (num > 0 && i + 1 < words.length) {
                    String unit = words[i + 1];
                    if (unit.contains("second")
                            || unit.contains("sec")) {
                        return num;
                    }
                    if (unit.contains("minute")
                            || unit.contains("min")) {
                        return num * 60;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0; // no time found = indefinite sleep
    }

    private int wordToNumber(String word) {
        switch (word.toLowerCase()) {
            case "one":      return 1;
            case "two":      return 2;
            case "three":    return 3;
            case "four":     return 4;
            case "five":     return 5;
            case "ten":      return 10;
            case "fifteen":  return 15;
            case "twenty":   return 20;
            case "thirty":   return 30;
            case "sixty":    return 60;
            default:         return -1;
        }
    }


    private void clickWithAIFallback(
            String whatToClick,
            VoiceControlAccessibility svc) {

        // Step 1: Try normal click first
        boolean found = svc.findAndTap(whatToClick);
        if (found) return;
        found = svc.clickByAnalysis(whatToClick);
        if (found) return;

        // Step 2: Normal click failed
        // Ask Grok AI with screen description
        showTopBar("🔍 Looking for: " + whatToClick,
                "🤖 Asking AI...", "");

        String screenDesc = svc.getScreenDescription();

        android.util.DisplayMetrics dm =
                getResources().getDisplayMetrics();

        GrokVisionHelper.findElementToClick(
                whatToClick,
                screenDesc,
                dm.widthPixels,
                dm.heightPixels,
                result -> {
                    mainHandler.post(() -> {
                        if (result == null
                                || result.equals("NOT_FOUND")) {
                            showTopBar(
                                    "❌ \"" + whatToClick
                                            + "\" not found",
                                    "Element not visible on screen",
                                    "Try: scroll down and retry");
                            hideTopBarAfterDelay(3000);
                            scheduleRestart(100);
                            return;
                        }

                        if (result.startsWith("TAP:")) {
                            // TAP:x:y format
                            try {
                                String[] parts =
                                        result.split(":");
                                float x = Float.parseFloat(
                                        parts[1].trim());
                                float y = Float.parseFloat(
                                        parts[2].trim());
                                svc.tapAtPosition(x, y);
                                showTopBar(
                                        "🤖 AI clicked: "
                                                + whatToClick,
                                        "✅ Tapped at "
                                                + (int)x + "," + (int)y,
                                        "");
                                hideTopBarAfterDelay(1500);
                                db.log(whatToClick,
                                        "AI_TAP:" + x + ":" + y,
                                        "SUCCESS");
                                scheduleRestart(50);
                            } catch (Exception e) {
                                e.printStackTrace();
                                showTopBar(
                                        "❌ AI click failed",
                                        "", "");
                                hideTopBarAfterDelay(2000);
                                scheduleRestart(100);
                            }

                        } else if (result
                                .startsWith("CLICK:")) {
                            // CLICK:text format
                            String target = result
                                    .substring(6).trim();
                            boolean clicked =
                                    svc.findAndTap(target);
                            if (!clicked)
                                clicked = svc
                                        .clickByAnalysis(target);

                            if (clicked) {
                                showTopBar(
                                        "🤖 AI found: " + target,
                                        "✅ Clicked!", "");
                                db.log(whatToClick,
                                        "AI_CLICK:" + target,
                                        "SUCCESS");
                            } else {
                                showTopBar(
                                        "❌ Still not found: "
                                                + whatToClick, "", "");
                                db.log(whatToClick,
                                        "AI_CLICK_FAILED",
                                        "FAILED");
                            }
                            hideTopBarAfterDelay(1500);
                            scheduleRestart(100);
                        }
                    });
                });
    }
    private void execute(String action) {
        // At start of execute(), add:

        VoiceControlAccessibility svc =
                VoiceControlAccessibility.instance;
        if (svc == null) {
            showTopBar("⚠️ Enable Accessibility",
                    "Settings → Accessibility → Voice Control → ON", "");
            hideTopBarAfterDelay(4000);
            return;
        }
        try {
            String a = action.trim();

            // ── NAVIGATION ───────────────────────────────
            if (a.equals("BACK")) svc.goBack();
            else if (a.equals("HOME")) svc.goHome();
            else if (a.equals("RECENTS")) svc.openRecents();
            else if (a.equals("NOTIFICATIONS")) svc.openNotifications();
            else if (a.equals("VOLUME_UP")) svc.volumeUp();
            else if (a.equals("VOLUME_DOWN")) svc.volumeDown();
            else if (a.equals("SCREENSHOT")) svc.takeScreenshot();
            else if (a.equals("LOCK")) svc.lockScreen();
            else if (a.equals("POWER_MENU")) svc.openPowerMenu();

                // ── WIFI / BT / DATA ─────────────────────────
            else if (a.equals("WIFI_ON")
                    || a.equals("WIFI_OFF"))
                svc.smartToggle("wifi");
            else if (a.equals("OPEN_WIFI"))
                svc.openWifiSettings();
            else if (a.startsWith("LONG_PRESS:")) {
                String target = a.substring(11).trim();
                svc.longPressByName(target);
            }
            else if (a.startsWith("LONG_PRESS_CELL:")) {
                try {
                    int cell = Integer.parseInt(
                            a.substring(16).trim());
                    DisplayMetrics dm =
                            getResources().getDisplayMetrics();
                    float[] pos = GridOverlayService.getCellCenter(
                            cell, dm.widthPixels, dm.heightPixels);
                    svc.longPress(pos[0], pos[1]);
                } catch (Exception e) { e.printStackTrace(); }
            }
            else if (a.equals("BLUETOOTH_ON")
                    || a.equals("BLUETOOTH_OFF"))
                svc.smartToggle("bluetooth");
            else if (a.equals("OPEN_BLUETOOTH"))
                svc.openBluetoothSettings();
            else if (a.equals("DATA_ON")
                    || a.equals("DATA_OFF"))
                svc.smartToggle("data");
            else if (a.equals("FLASHLIGHT_ON")
                    || a.equals("FLASHLIGHT_OFF"))
                svc.smartToggle("flashlight");
            else if (a.equals("CLOSE_AD")
                    || a.equals("CLOSE"))
                svc.closeAd();
            else if (a.equals("DND_ON"))
                svc.smartToggle("dnd");

                // ── BRIGHTNESS ───────────────────────────────
            else if (a.equals("BRIGHTNESS_UP"))
                svc.increaseBrightness();
            else if (a.equals("BRIGHTNESS_DOWN"))
                svc.decreaseBrightness();
                // ── SWIPE LEFT/RIGHT ─────────────────────────────────
            else if (a.equals("SWIPE_LEFT"))
                svc.swipeLeft();
            else if (a.equals("SWIPE_RIGHT"))
                svc.swipeRight();
            else if (a.equals("SCROLL_DOWN")) {
                String pkg = getCurrentPackage();
                if (pkg != null && pkg.contains("instagram"))
                    svc.instagramNextReel(); // scroll down = next reel (swipe left)
                else if (pkg != null && pkg.contains("youtube"))
                    svc.youtubeScrollDown();
                else
                    svc.scrollDown();
            }
            else if (a.equals("SCROLL_UP")) {
                String pkg = getCurrentPackage();
                if (pkg != null && pkg.contains("instagram"))
                    svc.instagramPrevReel(); // scroll up = prev reel (swipe right)
                else if (pkg != null && pkg.contains("youtube"))
                    svc.youtubeScrollUp();
                else
                    svc.scrollUp();
            }
            else if (a.equals("SWIPE_UP"))
                svc.swipeUp();
            else if (a.equals("SWIPE_DOWN"))
                svc.swipeDown();

// ── THREE DOTS ───────────────────────────────────────
            else if (a.equals("THREE_DOTS"))
                svc.clickThreeDots();

// ── COLOR CLICK ──────────────────────────────────────
            else if (a.startsWith("CLICK_COLOR:"))
                svc.clickByColor(a.substring(12).trim());

// ── EMOJI/SYMBOL CLICK ───────────────────────────────

            else if (a.startsWith("GRID_SUB_TAP:"))
                handleGridSubTap(a, svc);
// ── INSTAGRAM ────────────────────────────────────────
            else if (a.equals("INSTA_NEXT_REEL")
                    || a.equals("NEXT_REEL"))
                svc.instagramNextReel();
            else if (a.equals("INSTA_PREV_REEL")
                    || a.equals("PREV_REEL"))
                svc.instagramPrevReel();
            else if (a.equals("INSTA_LIKE"))
                svc.instagramLikeReel();
            else if (a.equals("INSTA_COMMENT"))
                svc.instagramOpenComments();
            else if (a.equals("INSTA_HOME"))
                svc.instagramClickHome();
            else if (a.equals("INSTA_REELS"))
                svc.instagramClickReels();
            else if (a.equals("INSTA_MESSAGES"))
                svc.instagramClickMessages();
            else if (a.equals("INSTA_PROFILE"))
                svc.instagramClickProfile();
            else if (a.equals("INSTA_AUTO_SCROLL")
                    || a.equals("AUTO_SCROLL"))
                svc.startAutoScroll();
            else if (a.equals("STOP_AUTO_SCROLL"))
                svc.stopAutoScroll();

// ── HOTSPOT ──────────────────────────────────────────
            else if (a.equals("HOTSPOT_ON")
                    || a.equals("HOTSPOT_OFF"))
                svc.smartToggle("hotspot");

// ── SCREEN RECORDING ─────────────────────────────────
            else if (a.equals("START_RECORDING"))
                svc.startScreenRecording();
            else if (a.equals("STOP_RECORDING"))
                svc.stopScreenRecording();
            else if (a.equals("PAUSE_RECORDING"))
                svc.pauseScreenRecording();

                // ── TEXT INPUT ───────────────────────────────
            else if (a.equals("BACKSPACE"))
                svc.pressBackspace();
            else if (a.equals("BACKWORD"))
                svc.pressBackword();
            else if (a.equals("SELECT_ALL"))
                svc.selectAll();
            else if (a.startsWith("APPEND:"))
                svc.appendText(a.substring(7).trim());
            else if (a.startsWith("TYPE:"))
                svc.typeText(a.substring(5).trim());
            else if (a.startsWith("SEARCH:"))
                svc.findSearchBarAndType(
                        a.substring(7).trim());
            else if (a.equals("ENTER")
                    || a.equals("PRESS_ENTER")
                    || a.equals("PRESS_SEND"))
                svc.pressKeyboardEnter();

                // ── SEND / VOICE MESSAGE ─────────────────────
            else if (a.equals("SEND_MESSAGE")
                    || a.equals("SEND")) {
                if (!svc.findAndTap("Send"))
                    if (!svc.findAndTap("send"))
                        svc.findAndTap("SEND");
            }
            else if (a.equals("VOICE_MESSAGE")
                    || a.equals("WA_VOICE_START"))
                svc.whatsappStartVoiceMessage();
            else if (a.equals("SEND_VOICE")
                    || a.equals("WA_VOICE_SEND"))
                svc.whatsappSendVoiceMessage();

                // ── CALLS ────────────────────────────────────
            else if (a.startsWith("CALL:"))
                callContact(a.substring(5).trim());
            else if (a.equals("CALL")) {
                Intent di = new Intent(Intent.ACTION_DIAL);
                di.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(di);
            }
            else if (a.equals("ANSWER_CALL"))
                svc.answerCall();
            else if (a.equals("DECLINE_CALL"))
                svc.declineCall();

                // ── MEDIA ────────────────────────────────────
            else if (a.equals("PLAY_PAUSE"))
                svc.mediaPlayPause();
            else if (a.equals("MEDIA_PLAY")
                    || a.equals("PLAY_SONG")
                    || a.equals("PLAY_VIDEO"))
                svc.mediaPlay();
            else if (a.equals("MEDIA_PAUSE")
                    || a.equals("PAUSE_SONG")
                    || a.equals("PAUSE_VIDEO"))
                svc.mediaPause();
            else if (a.equals("MEDIA_NEXT")
                    || a.equals("NEXT_SONG")
                    || a.equals("NEXT_VIDEO"))
                svc.mediaNext();
            else if (a.equals("MEDIA_PREV")
                    || a.equals("PREV_SONG")
                    || a.equals("PREV_VIDEO"))
                svc.mediaPrevious();

                // ── CAMERA ───────────────────────────────────
            else if (a.equals("TAKE_PHOTO"))
                svc.takePhoto();
            else if (a.equals("SWITCH_VIDEO_MODE"))
                svc.switchToVideoMode();
            else if (a.equals("START_VIDEO")
                    || a.equals("RECORD_VIDEO"))
                svc.startVideoRecording();
            else if (a.equals("STOP_VIDEO"))
                svc.stopVideoRecording();

                // ── YOUTUBE VIDEOS ───────────────────────────
            else if (a.equals("PLAY_FIRST")
                    || a.equals("PLAY_FIRST_VIDEO"))
                svc.playVideoAtPosition(1);
            else if (a.equals("PLAY_SECOND")
                    || a.equals("PLAY_SECOND_VIDEO"))
                svc.playVideoAtPosition(2);
            else if (a.equals("PLAY_THIRD")
                    || a.equals("PLAY_THIRD_VIDEO"))
                svc.playVideoAtPosition(3);

                // ── SCREEN ANALYZE ───────────────────────────
            else if (a.equals("ANALYZE_SCREEN")
                    || a.equals("SCREEN_READ"))
                analyzeScreen(svc);

                // ── CLICK ────────────────────────────────────
            else if (a.startsWith("CLICK:")) {
                String what = a.substring(6).trim();
                // Try normal click first,
                // fallback to AI vision if fails
                boolean found = svc.findAndTap(what);
                if (!found) found =
                        svc.clickByAnalysis(what);
                if (!found) {
                    // AI fallback
                    clickWithAIFallback(what, svc);
                    return; // AI handles restart
                }
            }


            // Add this inside execute() after CLICK: handler
            else if (a.startsWith("CLICK_EMOJI:")
                    || a.startsWith("CLICK_SYMBOL:")) {
                String what = a.contains("EMOJI:")
                        ? a.substring(12).trim()
                        : a.substring(13).trim();
                boolean found = svc.clickByEmojiOrSymbol(what);
                if (!found) {
                    showTopBar("❌ Symbol not found: " + what,
                            "Try: click play button", "");
                    hideTopBarAfterDelay(2000);
                }
            }

            // ── GRID EXPAND (shows sub-grid) ─────────────────────────
// "open 22", "expand 22" commands
            else if (a.startsWith("GRID_EXPAND:"))
                handleGridExpand(a.substring(12).trim(), svc);

// ── WHATSAPP click after search ──────────────────────────
            else if (a.startsWith("CLICK_RESULT:")) {
                String name = a.substring(13).trim();
                boolean found = svc.clickSearchResult(name);
                if (!found) {
                    // Fallback to normal click
                    svc.findAndTap(name);
                }
            }
            // ── INSTAGRAM ────────────────────────────────


            else if (a.equals("INSTA_SHARE"))
                svc.findAndTap("Share");


                // ── WHATSAPP ─────────────────────────────────
            else if (a.startsWith("WHATSAPP_OPEN:"))
                openWhatsAppChat(a.substring(14).trim());
            else if (a.startsWith("WHATSAPP_SEARCH:")) {
                String q = a.substring(16).trim();
                if (!svc.findSearchBarAndType(q)) {
                    svc.findAndTap("Search");
                    mainHandler.postDelayed(() ->
                            svc.findSearchBarAndType(q), 600);
                }
            }
            else if (a.equals("WA_STATUS")) {
                openApp("whatsapp");
                mainHandler.postDelayed(() ->
                        svc.whatsappOpenStatus(), 2000);
            }
            else if (a.equals("WA_STATUS_PLAY"))
                svc.whatsappPlayAllStatus();

                // ── GRID ─────────────────────────────────────
            else if (a.equals("GRID_ON")) {
                Intent gi = new Intent(this,
                        GridOverlayService.class);
                if (Build.VERSION.SDK_INT
                        >= Build.VERSION_CODES.O)
                    startForegroundService(gi);
                else startService(gi);
                gridVisible = true;
            }
            else if (a.equals("GRID_OFF")) {
                stopService(new Intent(this,
                        GridOverlayService.class));
                gridVisible = false;
                selectedMainCell = -1;
            }
            else if (a.startsWith("GRID_TAP:"))
                handleGridTap(a, svc);

                // ── OPEN APP ─────────────────────────────────
            else if (a.startsWith("OPEN:")) {
                // Launch immediately without delay
                String appName = a.substring(5).trim();
                openApp(appName);
                // Don't wait — restart listening immediately
                scheduleRestart(300);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    // ── CALL ──────────────────────────────────────────────

    private void callContact(String name) {
        try {
            Cursor cursor = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                            + " LIKE ?",
                    new String[]{"%" + name + "%"}, null);

            if (cursor != null && cursor.moveToFirst()) {
                String number = cursor.getString(0);
                String cName  = cursor.getString(1);
                cursor.close();
                // ACTION_CALL actually calls immediately!
                Intent callIntent = new Intent(
                        Intent.ACTION_CALL,
                        Uri.parse("tel:" + number));
                callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(callIntent);
                showTopBar("📞 Calling " + cName, number, "");
                hideTopBarAfterDelay(3000);
            } else {
                if (cursor != null) cursor.close();
                showTopBar("❌ Contact: " + name + " not found",
                        "Opening dialer...", "");
                hideTopBarAfterDelay(2000);
                Intent di = new Intent(Intent.ACTION_DIAL);
                di.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(di);
            }
        } catch (SecurityException se) {
            showTopBar("⚠️ Call permission needed",
                    "Grant CALL_PHONE permission in settings", "");
            hideTopBarAfterDelay(3000);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── WHATSAPP ──────────────────────────────────────────

    private void openWhatsAppChat(String name) {
        try {
            Cursor cursor = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                            + " LIKE ?",
                    new String[]{"%" + name + "%"}, null);
            if (cursor != null && cursor.moveToFirst()) {
                String number = cursor.getString(0)
                        .replace("+", "").replace(" ", "")
                        .replace("-", "");
                String cName = cursor.getString(1);
                cursor.close();
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://wa.me/" + number));
                i.setPackage("com.whatsapp");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                showTopBar("💬 Opening chat: " + cName, "", "");
                hideTopBarAfterDelay(2000);
            } else {
                if (cursor != null) cursor.close();
                showTopBar("❌ Contact: " + name + " not found", "", "");
                hideTopBarAfterDelay(2000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendWhatsAppMessage(String name, String message) {
        try {
            Cursor cursor = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                            + " LIKE ?",
                    new String[]{"%" + name + "%"}, null);
            if (cursor != null && cursor.moveToFirst()) {
                String number = cursor.getString(0)
                        .replace("+", "").replace(" ", "")
                        .replace("-", "");
                String cName = cursor.getString(1);
                cursor.close();
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://wa.me/" + number
                                + "?text=" + Uri.encode(message)));
                i.setPackage("com.whatsapp");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                showTopBar("💬 WhatsApp → " + cName, message, "");
                hideTopBarAfterDelay(2000);
            } else {
                if (cursor != null) cursor.close();
                showTopBar("❌ Contact: " + name + " not found", "", "");
                hideTopBarAfterDelay(2000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void whatsappCall(String name) {
        openWhatsAppChat(name);
    }

    // ── SCREEN ANALYZE ────────────────────────────────────

    private void analyzeScreen(VoiceControlAccessibility svc) {
        showTopBar("👁️ Analyzing screen...", "", "");
        new Thread(() -> {
            try {
                List<VoiceControlAccessibility.ScreenElement>
                        elements = svc.getScreenElements();
                StringBuilder desc = new StringBuilder();
                int clickCount = 0;
                for (VoiceControlAccessibility.ScreenElement el
                        : elements) {
                    if (el.text != null && el.text.length() > 1)
                        desc.append(el.text).append(", ");
                    if (el.clickable) clickCount++;
                }
                String screenText = desc.length() > 500
                        ? desc.toString().substring(0, 500)
                        : desc.toString();

                GeminiHelper.getIntent(
                        "Screen shows: " + screenText
                                + ". " + clickCount
                                + " clickable items. Describe in 1-2 sentences.",
                        response -> mainHandler.post(() -> {
                            showTopBar("👁️ Screen:", response, "");
                            hideTopBarAfterDelay(8000);
                        }));
            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> {
                    showTopBar("❌ Analysis failed", "", "");
                    hideTopBarAfterDelay(2000);
                });
            }
        }).start();
    }

    // ── PLAY ITEM ─────────────────────────────────────────

    private void playItemAtPosition(
            VoiceControlAccessibility svc, int position) {
        try {
            AccessibilityNodeInfo root =
                    svc.getRootInActiveWindow();
            if (root == null) return;
            List<AccessibilityNodeInfo> clickables =
                    new ArrayList<>();
            collectClickable(root, clickables);
            if (clickables.size() >= position) {
                clickables.get(position - 1).performAction(
                        AccessibilityNodeInfo.ACTION_CLICK);
                showTopBar("▶️ Playing item " + position, "", "");
                hideTopBarAfterDelay(2000);
            } else {
                showTopBar("❌ Item " + position + " not found",
                        "Only " + clickables.size() + " items visible", "");
                hideTopBarAfterDelay(2000);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void collectClickable(AccessibilityNodeInfo node,
                                  List<AccessibilityNodeInfo> list) {
        if (node == null) return;
        if (node.isClickable() && node.isVisibleToUser()
                && node.getChildCount() == 0)
            list.add(node);
        for (int i = 0; i < node.getChildCount(); i++)
            collectClickable(node.getChild(i), list);
    }

    // ── GRID HANDLERS ─────────────────────────────────────

    private void handleGridSubTap(String a,
                                  VoiceControlAccessibility svc) {
        try {
            String[] parts = a.substring(13).split(":");
            int mainCell = Integer.parseInt(parts[0].trim());
            int subCell  = Integer.parseInt(parts[1].trim());
            DisplayMetrics dm = new DisplayMetrics();
            ((WindowManager) getSystemService(WINDOW_SERVICE))
                    .getDefaultDisplay().getRealMetrics(dm);
            Intent si = new Intent(this, GridOverlayService.class);
            si.putExtra("select_cell", mainCell);
            startService(si);
            mainHandler.postDelayed(() -> {
                float[] pos = GridOverlayService.getSubCellCenter(
                        mainCell, subCell,
                        dm.widthPixels, dm.heightPixels);
                svc.tapAtPosition(pos[0], pos[1]);
                mainHandler.postDelayed(() -> {
                    Intent ci = new Intent(this,
                            GridOverlayService.class);
                    ci.putExtra("clear_sub", true);
                    startService(ci);
                    selectedMainCell = -1;
                }, 700);
            }, 600);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleGridTap(String a,
                               VoiceControlAccessibility svc) {
        try {
            String numStr = a.substring(9).trim();
            DisplayMetrics dm = new DisplayMetrics();
            ((WindowManager) getSystemService(WINDOW_SERVICE))
                    .getDefaultDisplay().getRealMetrics(dm);

            // Check for dot notation: "22.3"
            // Find:
            int[] dotParts = GridOverlayService.parseDotNotation(numStr);

// The parseDotNotation checks:
// main <= COLS * ROWS (150 or 160)
// This should work for all cells.
// The real fix — make COLS and ROWS public static:
            if (dotParts != null) {
                // Direct sub-cell tap: click 22.3
                float[] pos = GridOverlayService
                        .getSubCellCenter(dotParts[0],
                                dotParts[1],
                                dm.widthPixels, dm.heightPixels);
                svc.tapAtPosition(pos[0], pos[1]);
                Log.d(TAG, "Dot tap: " + dotParts[0]
                        + "." + dotParts[1]);
                // Clear sub-grid
                mainHandler.postDelayed(() -> {
                    Intent ci = new Intent(this,
                            GridOverlayService.class);
                    ci.putExtra("clear_sub", true);
                    startService(ci);
                    selectedMainCell = -1;
                }, 700);
                return;
            }

            int num = Integer.parseInt(numStr);

            if (gridVisible && selectedMainCell > 0
                    && selectedMainCell <= GridOverlayService.COLS
                    * GridOverlayService.ROWS) {
                // Sub-grid open — tap sub-cell
                float[] pos = GridOverlayService
                        .getSubCellCenter(selectedMainCell,
                                num, dm.widthPixels,
                                dm.heightPixels);
                svc.tapAtPosition(pos[0], pos[1]);
                mainHandler.postDelayed(() -> {
                    Intent ci = new Intent(this,
                            GridOverlayService.class);
                    ci.putExtra("clear_sub", true);
                    startService(ci);
                    selectedMainCell = -1;
                }, 700);
            } else {
                // DIRECT tap on main cell — no sub grid
                float[] pos = GridOverlayService.getCellCenter(
                        num, dm.widthPixels, dm.heightPixels);
                svc.tapAtPosition(pos[0], pos[1]);
                Log.d(TAG, "Direct tap cell: " + num);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // "open 22" or "expand 22" → shows sub-grid
    private void handleGridExpand(String numStr,
                                  VoiceControlAccessibility svc) {
        try {
            int num = Integer.parseInt(numStr.trim());
            selectedMainCell = num;
            Intent si = new Intent(this,
                    GridOverlayService.class);
            si.putExtra("select_cell", num);
            startService(si);
            showTopBar("📍 Cell " + num + " expanded",
                    "Say " + num + ".1 to " + num
                            + ".9 to tap inside", "");
            hideTopBarAfterDelay(3000);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── OPEN APP ──────────────────────────────────────────

    private void openApp(String name) {
        try {
            String n = name.toLowerCase().trim()
                    .replace("app", "")
                    .replace("application", "")
                    .replace("please", "")
                    .replace("the", "").trim();

            // ── Then scan installed apps ──────────────
            PackageManager pm = getPackageManager();
            List<ApplicationInfo> apps =
                    pm.getInstalledApplications(
                            PackageManager.GET_META_DATA);

            // Exact match
            for (ApplicationInfo app : apps) {
                if (pm.getLaunchIntentForPackage(
                        app.packageName) == null) continue;
                String label = pm.getApplicationLabel(app)
                        .toString().toLowerCase().trim();
                if (label.equals(n)) {
                    launchApp(pm, app.packageName);
                    return;
                }
            }
            // Contains match
            for (ApplicationInfo app : apps) {
                if (pm.getLaunchIntentForPackage(
                        app.packageName) == null) continue;
                String label = pm.getApplicationLabel(app)
                        .toString().toLowerCase().trim();
                if (label.contains(n)
                        || n.contains(label)) {
                    launchApp(pm, app.packageName);
                    return;
                }
            }

            showTopBar("❌ App not found: " + name,
                    "Say exact app name", "");
            hideTopBarAfterDelay(3000);
        } catch (Exception e) {
            Log.e(TAG, "openApp: " + e.getMessage());
        }
    }

    private void launchApp(PackageManager pm, String pkg) {
        try {
            Intent i = pm.getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void openAppAndSearch(String appName, String query) {
        openApp(appName);
        mainHandler.postDelayed(() -> {
            VoiceControlAccessibility svc =
                    VoiceControlAccessibility.instance;
            if (svc != null) {
                boolean found = svc.findSearchBarAndType(query);
                if (!found) {
                    svc.findAndTap("Search");
                    mainHandler.postDelayed(() ->
                            svc.findSearchBarAndType(query), 800);
                }
            }
        }, 2000);
    }

    private String getKnownPackage(String n) {
        if (n.contains("whatsapp")) return "com.whatsapp";
        if (n.contains("youtube")) return "com.google.android.youtube";
        if (n.contains("instagram")) return "com.instagram.android";
        if (n.contains("facebook")) return "com.facebook.katana";
        if (n.contains("twitter") || n.contains(" x "))
            return "com.twitter.android";
        if (n.contains("chrome")) return "com.android.chrome";
        if (n.contains("settings")) return "com.android.settings";
        if (n.contains("maps")) return "com.google.android.apps.maps";
        if (n.contains("gmail")) return "com.google.android.gm";
        if (n.contains("spotify")) return "com.spotify.music";
        if (n.contains("netflix")) return "com.netflix.mediaclient";
        if (n.contains("telegram")) return "org.telegram.messenger";
        if (n.contains("snapchat")) return "com.snapchat.android";
        if (n.contains("phone") || n.contains("dialer") || n.contains("call"))
            return "com.android.dialer";
        if (n.contains("calculator")) return "com.android.calculator2";
        // Find getKnownPackage and add/fix:
        if (n.contains("setting") || n.equals("settings"))
            return "com.android.settings";
        if (n.contains("calendar")) return "com.android.calendar";
        if (n.contains("clock")) return "com.android.deskclock";
        if (n.contains("gallery") || n.contains("photos"))
            return "com.google.android.apps.photos";
        if (n.contains("play store") || n.contains("playstore"))
            return "com.android.vending";
        if (n.contains("camera")) return "com.android.camera2";
        if (n.contains("music")) return "com.android.music";
        if (n.contains("files") || n.contains("file manager"))
            return "com.android.documentsui";
        if (n.contains("contacts")) return "com.android.contacts";
        if (n.contains("messages") || n.contains("sms"))
            return "com.android.mms";
        if (n.contains("amazon"))
            return "com.amazon.mShop.android.shopping";
        if (n.contains("flipkart")) return "com.flipkart.android";
        if (n.contains("swiggy")) return "in.swiggy.android";
        if (n.contains("zomato")) return "com.application.zomato";
        if (n.contains("paytm")) return "net.one97.paytm";
        if (n.contains("gpay") || n.contains("google pay"))
            return "com.google.android.apps.nbu.paisa.user";
        if (n.contains("phonepe")) return "com.phonepe.app";
        if (n.contains("hotstar") || n.contains("disney"))
            return "in.startv.hotstar";
        if (n.contains("prime")) return "com.amazon.avod.thirdpartyclient";
        if (n.contains("uber")) return "com.ubercab";
        if (n.contains("ola")) return "com.olacabs.customer";
        if (n.contains("linkedin")) return "com.linkedin.android";
        if (n.contains("zoom")) return "us.zoom.videomeetings";
        if (n.contains("teams")) return "com.microsoft.teams";
        if (n.contains("meet")) return "com.google.android.apps.meetings";
        if (n.contains("drive")) return "com.google.android.apps.docs";
        if (n.contains("docs"))
            return "com.google.android.apps.docs.editors.docs";
        if (n.contains("sheets"))
            return "com.google.android.apps.docs.editors.sheets";
        if (n.contains("browser")) return "com.android.browser";
        return null;
    }

    // ── UI HELPERS ────────────────────────────────────────

    private void setCircleEmoji(String emoji) {
        mainHandler.post(() -> {
            if (tvCircle != null) tvCircle.setText(emoji);
        });
    }

    private void showTopBar(String cmd, String action,
                            String suggestion) {
        mainHandler.post(() -> {
            if (topBarView == null) return;
            topBarView.setVisibility(View.VISIBLE);
            tvTopCommand.setText(cmd);
            tvTopAction.setText(action);
            tvTopSuggestion.setText(suggestion);
        });
    }

    private void hideTopBarAfterDelay(long ms) {
        mainHandler.postDelayed(() -> {
            if (topBarView != null)
                topBarView.setVisibility(View.GONE);
        }, ms);
    }

    // ── NOTIFICATION ──────────────────────────────────────

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Voice Control Service",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("🎙️ Voice Control Active")
                .setContentText("Listening for commands...")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }
}
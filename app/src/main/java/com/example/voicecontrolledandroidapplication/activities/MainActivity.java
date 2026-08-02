package com.example.voicecontrolledandroidapplication.activities;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.Toast;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.database.CommandLogDB;
import com.example.voicecontrolledandroidapplication.services.FloatingUIService;
import com.example.voicecontrolledandroidapplication.services.GridOverlayService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.example.voicecontrolledandroidapplication.commands.TaskManager;
import com.example.voicecontrolledandroidapplication.commands.CommandRegistry;
import java.util.Map;
import com.example.voicecontrolledandroidapplication
        .commands.TaskScheduler;

public class MainActivity extends AppCompatActivity {

    // ── ALL COMMANDS DATA ─────────────────────────────────
    // Each entry: {action, example, description, synonyms...}
    private static final String[][] COMMANDS = {



            {"Most Useful commands", null, null},
            {"CLICK:", "click Settings",
                    "Tap element by name on screen",
                    "click [name], tap [name], press [name], touch [name]"},
            {"CLICK_EMOJI:", "click play button",
                    "Click emoji/symbol button on screen",
                    "click [emoji], click play emoji, click heart, click mic symbol"},
            {"SLEEP", "sleep",
                    "Pause listening — say resume to wake up",
                    "sleep, go to sleep, sleep mode"},
            {"SLEEP", "sleep for 5 seconds",
                    "Pause listening for N seconds",
                    "sleep for 5 seconds, sleep for 10 seconds"},
            {"RESUME", "resume",
                    "Wake up from sleep mode",
                    "resume, wake up"},
            {"PRESS_ENTER", "press enter",
                    "Press Enter/Send/Search button",
                    "enter, press enter, send, submit, go, done, press send"},

            // 🧭 NAVIGATION
            {"🧭 Navigation", null, null},
            {"BACK", "go back",
                    "Go to previous screen",
                    "go back, back, previous, return, backward"},
            {"HOME", "go home",
                    "Go to home screen",
                    "go home, home, home screen, main screen"},
            {"RECENTS", "show recent apps",
                    "Show recent apps switcher",
                    "recent apps, recents, app switcher, switch apps, recent"},
            {"NOTIFICATIONS", "open notifications",
                    "Pull down notification bar",
                    "notifications, open notifications, pull down, notification bar, alerts"},
            {"LOCK", "lock phone",
                    "Lock the phone screen",
                    "lock, lock phone, lock screen, sleep, screen off"},
            {"SCREENSHOT", "take screenshot",
                    "Capture current screen",
                    "screenshot, take screenshot, capture, snap, screen shot"},
            {"POWER_MENU", "open power menu",
                    "Show power/shutdown options",
                    "power menu, power off menu, shutdown menu, power options"},

            // 📜 SCROLL
            {"📜 Scroll", null, null},
            // Under 📜 Scroll section, add:
            {"SWIPE_LEFT", "swipe left",
                    "Swipe screen to the left",
                    "swipe left, slide left, go left, left"},
            {"SWIPE_RIGHT", "swipe right",
                    "Swipe screen to the right",
                    "swipe right, slide right, go right, right"},
            {"SWIPE_UP", "swipe up",
                    "Swipe screen upward",
                    "swipe up, slide up, flick up"},
            {"SWIPE_DOWN", "swipe down",
                    "Swipe screen downward",
                    "swipe down, slide down, flick down"},


            // 📲 Open Apps
            {"📲 Open Apps", null, null},
            {"OPEN", "open YouTube",
                    "Open any installed app",
                    "open [app], launch [app], start [app], go to [app], kholo"},
            {"OPEN_AND_SEARCH", "open Google and search hello",
                    "Open app and search inside it",
                    "open [app] and search [query], open [app] search [query]"},


            // 🔊 Volume & Media
            {"🔊 Volume & Media", null, null},
            {"VOLUME_UP", "volume up",
                    "Increase the volume",
                    "volume up, louder, increase volume, sound up"},
            {"VOLUME_DOWN", "volume down",
                    "Decrease the volume",
                    "volume down, quieter, decrease volume, sound down"},
            {"PLAY_FIRST_VIDEO", "play first video",
                    "Play first item on screen",
                    "play first video, first video, first, pehla video, play first"},
            {"PLAY_SECOND_VIDEO", "play second video",
                    "Play second item on screen",
                    "play second video, second video, doosra video"},
            {"PLAY_THIRD_VIDEO", "play third video",
                    "Play third item on screen",
                    "play third video, third video, teesra video"},

            // ⚙️ Device Settings
            {"⚙️ Device Settings", null, null},
            {"BRIGHTNESS_UP", "increase brightness",
                    "Increase screen brightness",
                    "brightness up, brighter, increase brightness, chamak badhao"},
            {"BRIGHTNESS_DOWN", "decrease brightness",
                    "Decrease screen brightness",
                    "brightness down, dimmer, decrease brightness, dim screen"},
            {"WIFI_ON", "turn on wifi",
                    "Turn on WiFi",
                    "turn on wifi, wifi on, enable wifi"},
            {"WIFI_OFF", "turn off wifi",
                    "Turn off WiFi",
                    "turn off wifi, wifi off, disable wifi, wifi band, wifi thappu"},
            {"BLUETOOTH_ON", "turn on bluetooth",
                    "Turn on Bluetooth",
                    "turn on bluetooth, bluetooth on, enable bluetooth, bt on"},
            {"BLUETOOTH_OFF", "turn off bluetooth",
                    "Turn off Bluetooth",
                    "turn off bluetooth, bluetooth off, disable bluetooth, bt off"},
            {"DATA_ON", "turn on data",
                    "Turn on mobile data",
                    "turn on data, data on, enable data, mobile data on, net on"},
            {"DATA_OFF", "turn off data",
                    "Turn off mobile data",
                    "turn off data, data off, disable data, mobile data off, net off"},
            {"FLASHLIGHT_ON", "turn on flashlight",
                    "Turn on flashlight/torch",
                    "flashlight on, torch on, turn on torch, light on, flash on"},
            {"FLASHLIGHT_OFF", "turn off flashlight",
                    "Turn off flashlight/torch",
                    "flashlight off, torch off, turn off torch, light off"},
            {"DND_ON", "do not disturb",
                    "Turn on Do Not Disturb",
                    "do not disturb, dnd on, silent mode, dnd, quiet mode"},
            {"OPEN_WIFI", "open wifi settings",
                    "Open WiFi settings page",
                    "open wifi settings, wifi settings, go to wifi"},
            {"OPEN_BLUETOOTH", "open bluetooth settings",
                    "Open Bluetooth settings",
                    "open bluetooth settings, bluetooth settings"},

            // 🎙️ Screen Recording
            {"🎙️ Screen Recording", null, null},
            {"START_RECORDING", "start recording",
                    "Start screen recording",
                    "start recording, screen record, recording start, record screen"},
            {"PAUSE_RECORDING", "pause recording",
                    "Pause screen recording",
                    "pause recording, recording pause"},
            {"STOP_RECORDING", "stop recording",
                    "Stop screen recording",
                    "stop recording, recording stop, end recording"},

            // 📷 Camera
            {"📷 Camera", null, null},
            {"TAKE_PHOTO", "click photo",
                    "Take a photo",
                    "click photo, take photo, capture, snap, photo lo, photo teeyyi"},


            // ⌨️ Text & Input
            {"⌨️ Text & Input", null, null},
            {"TYPE:", "type hello world",
                    "Type text in focused field (replaces)",
                    "type [text], write [text], likho [text]"},
            {"APPEND:", "continue type good morning",
                    "Add text without replacing existing",
                    "continue type [text], add [text], append [text], aur likho"},
            {"SEARCH:", "search cricket score",
                    "Type in search bar and search",
                    "search [query], find [query], search for [query]"},
            {"REMOVE_WORD", "remove word",
                    "Delete the last typed word",
                    "remove word, delete word, erase word"},
            {"BACKSPACE", "backspace",
                    "Delete one character",
                    "backspace, delete, erase, ek letter delete"},
            {"BACKWORD", "back word",
                    "Delete one whole word",
                    "back word, delete word, remove word, word delete"},
            {"SELECT_ALL", "select all",
                    "Select all text in field",
                    "select all, select everything, highlight all"},


            // 📞 Calls
            {"📞 Calls", null, null},
            {"CALL:", "call mom",
                    "Call a contact by name",
                    "call [name], phone [name], dial [name], piyu [name]"},
            {"ANSWER_CALL", "answer call",
                    "Answer incoming call",
                    "answer, answer call, pick up, receive call, uthao"},
            {"DECLINE_CALL", "decline call",
                    "Decline incoming call",
                    "decline, reject, decline call, reject call, mat uthao"},

            // 💬 WhatsApp
            {"💬 WhatsApp", null, null},
            {"WHATSAPP_OPEN:", "whatsapp john",
                    "Open WhatsApp chat with contact",
                    "whatsapp [name], open whatsapp chat with [name]"},
            {"SEND_MESSAGE:", "send message to john hello",
                    "Send WhatsApp message to contact",
                    "send message to [name] [text], message [name] [text]"},
            {"WHATSAPP_SEARCH:", "whatsapp search john",
                    "Search in WhatsApp",
                    "whatsapp search [name], search in whatsapp [name]"},
            {"WA_VOICE_START", "voice message",
                    "Start recording WhatsApp voice message",
                    "voice message, record voice, voice note, mic hold"},
            {"SEND_MESSAGE", "send",
                    "Send the typed message",
                    "send, send message, send it"},

            // 📸 Instagram
            {"📸 Instagram", null, null},
            {"INSTA_NEXT_REEL", "next reel",
                    "Go to next Instagram reel",
                    "next reel, next, skip reel, next video, agle reel"},
            {"INSTA_PREV_REEL", "previous reel",
                    "Go to previous Instagram reel",
                    "previous reel, prev reel, back reel, pichla reel"},
            {"INSTA_LIKE", "like this",
                    "Like Instagram post/reel (double tap)",
                    "like, like this, like the reel, heart, double tap, like cheyu"},
            {"INSTA_SHARE", "share this",
                    "Share Instagram post",
                    "share, share this, share post, share video"},
            {"INSTA_AUTO_SCROLL", "auto scroll",
                    "Auto-scroll Instagram reels (15s each)",
                    "auto scroll, auto play reels, automatic scroll"},
            {"STOP_AUTO_SCROLL", "stop auto scroll",
                    "Stop auto-scrolling reels",
                    "stop auto scroll, stop automatic, manual scroll"},

            // 📱 Grid & Touch
            {"📱 Grid & Touch", null, null},
            {"GRID_ON", "show grid",
                    "Show number grid overlay (300 cells)",
                    "show grid, grid on, open grid, enable grid, show numbers"},
            {"GRID_OFF", "hide grid",
                    "Hide number grid overlay",
                    "hide grid, grid off, close grid, disable grid"},
            {"GRID_TAP:", "tap 65",
                    "Tap a grid cell by number",
                    "tap [number], click [number], [number], cell [number]"},
            {"GRID_EXPAND", "expand 65",
                    "Expand a cell to show 9 sub-cells",
                    "expand 65, open 65, zoom 65"},
            {"GRID_SUBCELL", "tap 65.1",
                    "Tap a sub-cell inside expanded cell",
                    "65.1, tap 65.1, click 65.3 (1–9)"},

            // 🔗 Chained Commands
            {"🔗 Chained Commands", null, null},
            {"CHAIN", "open whatsapp and search john and type hello and send",
                    "Execute multiple commands in sequence",
                    "open [app] and [action] and [action]..."},
    };

    private LinearLayout llCommands, llHistory;
    private EditText etSearch;
    private TextView tvHistoryCount, tvTotalCommands;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        llCommands = findViewById(R.id.llCommands);
        llHistory = findViewById(R.id.llHistory);
        etSearch = findViewById(R.id.etSearch);
        tvHistoryCount = findViewById(R.id.tvHistoryCount);
        tvTotalCommands = findViewById(R.id.tvTotalCommands);

        Button btnStop = findViewById(R.id.btnStop);
        if (btnStop != null)
            btnStop.setOnClickListener(v -> stopEverything());

        View btnShortcutSettings = findViewById(R.id.btnShortcutSettings);
        if (btnShortcutSettings != null)
            btnShortcutSettings.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this,
                            ShortcutSettingsActivity.class)));

        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int a) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                    filterCommands(s.toString().trim());
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }

        getOnBackPressedDispatcher().addCallback(this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("Voice Control")
                                .setMessage("Keep running in background?")
                                .setPositiveButton("Keep Running", (d, w) -> finish())
                                .setNegativeButton("Stop Everything", (d, w) -> stopEverything())
                                .setNeutralButton("Cancel", null)
                                .show();
                    }
                });

        loadCommands("");
        loadHistory();
        setupTasks();
    }

    // ── FILTER ────────────────────────────────────────────

    private void filterCommands(String query) {
        loadCommands(query);
    }

    // ── LOAD COMMANDS ─────────────────────────────────────

    private void loadCommands(String query) {
        if (llCommands == null) return;
        llCommands.removeAllViews();

        String q = query.toLowerCase().trim();
        int totalShown = 0;
        String currentCategory = null;
        LinearLayout categoryContainer = null;

        for (String[] cmd : COMMANDS) {
            // Category header row
            if (cmd[1] == null) {
                currentCategory = cmd[0];
                categoryContainer = null; // will be created when first item added
                continue;
            }

            String action = cmd[0];
            String example = cmd[1];
            String description = cmd[2];
            String synonyms = cmd.length > 3 ? cmd[3] : "";

            // Filter
            if (!q.isEmpty()) {
                boolean match =
                        action.toLowerCase().contains(q)
                                || example.toLowerCase().contains(q)
                                || description.toLowerCase().contains(q)
                                || synonyms.toLowerCase().contains(q);
                if (!match) continue;
            }

            // Create category section if not yet created
            if (categoryContainer == null
                    && currentCategory != null) {
                categoryContainer =
                        addCategorySection(currentCategory);
            }

            // Add command card
            if (categoryContainer != null)
                addCommandCard(categoryContainer,
                        action, example, description, synonyms);
            totalShown++;
        }

        // ── AUTO-MERGE: anything registered in CommandRegistry that
        // isn't already in the hand-written COMMANDS list above shows
        // up here automatically. This is what keeps this screen (and
        // the tutorial, which also reads CommandRegistry) up to date
        // without having to remember to duplicate every new command.
        java.util.Set<String> covered = new java.util.HashSet<>();
        for (String[] cmd : COMMANDS) {
            if (cmd[1] == null) continue;
            covered.add(cmd[0].toUpperCase()
                    .replace(":", "").trim());
        }
        LinearLayout moreContainer = null;
        for (CommandRegistry.CommandInfo c :
                CommandRegistry.getAllCommands()) {
            String key = c.action == null ? "" :
                    c.action.toUpperCase().replace(":", "").trim();
            if (covered.contains(key)) continue;

            String synonymsStr = c.synonyms == null ? "" :
                    String.join(", ", c.synonyms);
            if (!q.isEmpty()) {
                boolean match =
                        c.action.toLowerCase().contains(q)
                                || (c.example != null
                                && c.example.toLowerCase().contains(q))
                                || (c.description != null
                                && c.description.toLowerCase().contains(q))
                                || synonymsStr.toLowerCase().contains(q);
                if (!match) continue;
            }
            if (moreContainer == null)
                moreContainer = addCategorySection("More Commands");
            addCommandCard(moreContainer, c.action,
                    c.example, c.description, synonymsStr);
            totalShown++;
        }

        if (totalShown == 0 && !q.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No commands match \"" + query + "\"");
            tv.setTextColor(0xFF7777AA);
            tv.setTextSize(13);
            tv.setPadding(dp(8), dp(24), dp(8), dp(24));
            llCommands.addView(tv);
        }

        if (tvTotalCommands != null) {
            // Count non-category rows from the static list, plus
            // anything only present in CommandRegistry (merged above)
            int total = 0;
            for (String[] c : COMMANDS)
                if (c[1] != null) total++;
            for (CommandRegistry.CommandInfo c :
                    CommandRegistry.getAllCommands()) {
                String key = c.action == null ? "" :
                        c.action.toUpperCase().replace(":", "").trim();
                if (!covered.contains(key)) total++;
            }
            tvTotalCommands.setText(total + "+");
        }
    }

    private LinearLayout addCategorySection(String title) {
        // Spacer
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(20)));
        llCommands.addView(spacer);

        // Category title
        TextView tvCat = new TextView(this);
        tvCat.setText(title);
        tvCat.setTextColor(0xFF6C7AFF);
        tvCat.setTextSize(13);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8));
        tvCat.setLayoutParams(lp);
        tvCat.setTypeface(null, android.graphics.Typeface.BOLD);
        llCommands.addView(tvCat);

        // Card container
        CardView card = new CardView(this);
        LinearLayout.LayoutParams cardLp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(0, 0, 0, dp(4));
        card.setLayoutParams(cardLp);
        card.setCardBackgroundColor(0xFF0D0D1F);
        card.setRadius(dp(12));
        card.setCardElevation(0);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(4), dp(4), dp(4), dp(4));
        card.addView(inner);
        llCommands.addView(card);
        return inner;
    }

    private void addCommandCard(LinearLayout parent,
                                String action, String example,
                                String description, String synonyms) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));

        // Example command — white, prominent
        TextView tvEx = new TextView(this);
        tvEx.setText("▶  " + example.toUpperCase());
        tvEx.setTextColor(0xFFFFFFFF);
        tvEx.setTextSize(13);
        tvEx.setTypeface(null, android.graphics.Typeface.BOLD);

        // Description — visible gray
        TextView tvDesc = new TextView(this);
        tvDesc.setText(description);
        tvDesc.setTextColor(0xFFAAAAAA);
        tvDesc.setTextSize(11);
        LinearLayout.LayoutParams descLp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        descLp.setMargins(0, dp(3), 0, dp(4));
        tvDesc.setLayoutParams(descLp);

        // Synonyms — blue-gray, smaller
        TextView tvSyn = new TextView(this);
        tvSyn.setText("Also: " + synonyms);
        tvSyn.setTextColor(0xFF7799CC);
        tvSyn.setTextSize(10);

        // Divider
        View div = new View(this);
        LinearLayout.LayoutParams divLp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
        divLp.setMargins(0, dp(10), 0, 0);
        div.setLayoutParams(divLp);
        div.setBackgroundColor(0x1AFFFFFF);

        row.addView(tvEx);
        row.addView(tvDesc);
        row.addView(tvSyn);
        row.addView(div);
        parent.addView(row);
    }

    private int dp(int val) {
        return (int) (val * getResources()
                .getDisplayMetrics().density);
    }

    // ── HISTORY ───────────────────────────────────────────

    private void loadHistory() {
        if (llHistory == null) return;
        llHistory.removeAllViews();

        CommandLogDB db = new CommandLogDB(this);
        List<CommandLogDB.LogEntry> entries = db.getRecent(50);
        db.close();

        if (tvHistoryCount != null)
            tvHistoryCount.setText(String.valueOf(entries.size()));

        if (entries.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No commands yet\nSay a command to start!");
            tv.setTextColor(0xFF9999BB);
            tv.setTextSize(13);
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setPadding(0, dp(24), 0, dp(24));
            llHistory.addView(tv);
            return;
        }

        for (CommandLogDB.LogEntry e : entries) {
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.setMargins(0, 0, 0, dp(6));
            card.setLayoutParams(cp);
            boolean ok = "SUCCESS".equals(e.status);
            card.setCardBackgroundColor(
                    ok ? 0xFF0A1A0A : 0xFF1A0A0A);
            card.setRadius(dp(10));
            card.setCardElevation(0);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));

            // Status icon
            TextView icon = new TextView(this);
            icon.setText(ok ? "✓" : "✗");
            icon.setTextColor(ok ? 0xFF00FF88 : 0xFFFF4444);
            icon.setTextSize(16);
            icon.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams ip =
                    new LinearLayout.LayoutParams(dp(28),
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            icon.setLayoutParams(ip);

            // Text
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvCmd = new TextView(this);
            tvCmd.setText("\"" + e.command + "\"");
            tvCmd.setTextColor(0xFFDDDDDD);
            tvCmd.setTextSize(13);

            TextView tvAct = new TextView(this);
            tvAct.setText(e.cmd_action);
            tvAct.setTextColor(0xFF555577);
            tvAct.setTextSize(11);

            col.addView(tvCmd);
            col.addView(tvAct);

            // Time
            TextView tvTime = new TextView(this);
            tvTime.setText(e.timestamp);
            tvTime.setTextColor(0xFF444466);
            tvTime.setTextSize(10);

            row.addView(icon);
            row.addView(col);
            row.addView(tvTime);
            card.addView(row);
            llHistory.addView(card);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (llHistory != null) {
            llHistory.removeAllViews();
            loadHistory();
        }
    }

    private void stopEverything() {
        stopService(new Intent(this, FloatingUIService.class));
        stopService(new Intent(this, GridOverlayService.class));
        startActivity(new Intent(this, SplashActivity.class));
        finish();
    }

    private void setupTasks() {

        // Store selected time
        final String[] selectedTime = {""}; // HH:mm format

        Button btnPickTime = findViewById(R.id.btnPickTime);
        if (btnPickTime != null) {
            btnPickTime.setOnClickListener(v -> {
                // Get current time as default
                java.util.Calendar cal =
                        java.util.Calendar.getInstance(
                                java.util.TimeZone.getTimeZone(
                                        "Asia/Kolkata"));
                int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
                int min  = cal.get(java.util.Calendar.MINUTE);

                android.app.TimePickerDialog tpd =
                        new android.app.TimePickerDialog(
                                this,
                                (view, h, m) -> {
                                    // Format as HH:mm
                                    selectedTime[0] = String.format(
                                            java.util.Locale.getDefault(),
                                            "%02d:%02d", h, m);
                                    btnPickTime.setText(
                                            "⏰ " + selectedTime[0]);
                                },
                                hour, min,
                                true); // true = 24-hour format
                tpd.setTitle("Select Task Time (IST)");
                tpd.show();
            });
        }

        android.widget.EditText etName =
                findViewById(R.id.etTaskName);
        android.widget.EditText etCmd =
                findViewById(R.id.etTaskCommand);
        android.widget.Button btnAdd =
                findViewById(R.id.btnAddTask);
        android.widget.Spinner spSchedule =
                findViewById(R.id.spSchedule);


        TextView tvAmPm = findViewById(R.id.tvAmPm);
        if (tvAmPm != null) {
            tvAmPm.setOnClickListener(v -> {
                String current = tvAmPm.getText().toString();
                tvAmPm.setText(current.equals("AM")
                        ? "PM" : "AM");
            });
        }


        if (btnAdd == null) return;

        btnAdd.setOnClickListener(v -> {
            String name = etName != null
                    ? etName.getText().toString().trim() : "";
            String cmd = etCmd != null
                    ? etCmd.getText().toString().trim() : "";

            if (name.isEmpty() || cmd.isEmpty()) {
                Toast.makeText(this,
                        "Enter task name and command",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            TaskManager.saveTask(this, name, cmd);

            String schedType = spSchedule != null
                    ? spSchedule.getSelectedItem()
                    .toString().toLowerCase() : "off";
            String timeVal = selectedTime[0]; // from time picker

            if (!schedType.equals("off")
                    && !timeVal.isEmpty()) {
                TaskManager.saveTaskWithSchedule(
                        this, name, cmd, schedType, timeVal);
                TaskScheduler.scheduleTask(
                        this, name, timeVal, schedType);
                Toast.makeText(this,
                        "Task '" + name + "' scheduled at "
                                + timeVal,
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Task '" + name + "' saved!",
                        Toast.LENGTH_SHORT).show();
            }

            if (etName != null) etName.setText("");
            if (etCmd  != null) etCmd.setText("");
            selectedTime[0] = "";
            if (btnPickTime != null)
                btnPickTime.setText("⏰ Set Time (tap to pick)");
            loadTasks();
        });

        loadTasks();
    }

    private void loadTasks() {
        LinearLayout llTasksList =
                findViewById(R.id.llTasks);
        if (llTasksList == null) return;
        llTasksList.removeAllViews();

        java.util.Map<String, String> tasks =
                TaskManager.getAllTasks(this);

        if (tasks.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No tasks yet.\nSay the task name to run it.");
            tv.setTextColor(0xFF666688);
            tv.setTextSize(12);
            tv.setPadding(0, dp(8), 0, dp(8));
            llTasksList.addView(tv);
            return;
        }

        for (java.util.Map.Entry<String, String> entry
                : tasks.entrySet()) {

            final String tName = entry.getKey();
            final String tCmd = entry.getValue();

            // Card
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            cp.setMargins(0, 0, 0, dp(6));
            card.setLayoutParams(cp);
            card.setCardBackgroundColor(0xFF0A1A0A);
            card.setRadius(dp(8));
            card.setCardElevation(0);

            LinearLayout cardInner = new LinearLayout(this);
            cardInner.setOrientation(LinearLayout.VERTICAL);
            cardInner.setPadding(dp(12), dp(10), dp(12), dp(10));

            // Task name label
            TextView tvName = new TextView(this);
            tvName.setText("Say: \"" + tName + "\"");
            tvName.setTextColor(0xFF00FF88);
            tvName.setTextSize(13);
            tvName.setTypeface(null,
                    android.graphics.Typeface.BOLD);

            // Task command preview
            TextView tvCmd = new TextView(this);
            String preview = tCmd.length() > 60
                    ? tCmd.substring(0, 60) + "..." : tCmd;
            tvCmd.setText(preview);
            tvCmd.setTextColor(0xFF888899);
            tvCmd.setTextSize(11);
            LinearLayout.LayoutParams cmdLp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            cmdLp.setMargins(0, dp(3), 0, dp(6));
            tvCmd.setLayoutParams(cmdLp);

            // Buttons row
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);

            // Edit button
            android.widget.Button btnEdit =
                    new android.widget.Button(this);
            btnEdit.setText("Edit");
            btnEdit.setTextSize(10);
            btnEdit.setTextColor(0xFF6699FF);
            btnEdit.setBackgroundTintList(
                    android.content.res.ColorStateList
                            .valueOf(0xFF0A0A2A));
            btnEdit.setOnClickListener(v -> {
                android.widget.EditText en =
                        findViewById(R.id.etTaskName);
                android.widget.EditText ec =
                        findViewById(R.id.etTaskCommand);
                if (en != null) en.setText(tName);
                if (ec != null) ec.setText(tCmd);
                TaskManager.deleteTask(this, tName);
                loadTasks();
            });

            // Delete button
            android.widget.Button btnDel =
                    new android.widget.Button(this);
            btnDel.setText("Delete");
            btnDel.setTextSize(10);
            btnDel.setTextColor(0xFFFF6666);
            btnDel.setBackgroundTintList(
                    android.content.res.ColorStateList
                            .valueOf(0xFF1A0A0A));
            LinearLayout.LayoutParams delLp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            delLp.setMargins(dp(8), 0, 0, 0);
            btnDel.setLayoutParams(delLp);
            btnDel.setOnClickListener(v -> {
                TaskManager.deleteTask(this, tName);
                loadTasks();
            });

            btnRow.addView(btnEdit);
            btnRow.addView(btnDel);

            cardInner.addView(tvName);
            cardInner.addView(tvCmd);
            cardInner.addView(btnRow);
            card.addView(cardInner);
            llTasksList.addView(card);
        }
    }
}
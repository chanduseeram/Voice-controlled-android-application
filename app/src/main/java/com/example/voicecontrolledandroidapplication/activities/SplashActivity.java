package com.example.voicecontrolledandroidapplication.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.services.FloatingUIService;
import com.example.voicecontrolledandroidapplication.services.GridOverlayService;

public class SplashActivity extends AppCompatActivity {

    private Button btnStart;
    private static final int REQ_MIC   = 1;
    private static final int REQ_NOTIF = 2;
    private static final int REQ_CALL  = 3;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Stop any running services
        stopService(new Intent(this, FloatingUIService.class));
        stopService(new Intent(this, GridOverlayService.class));

        setContentView(R.layout.activity_splash);

        btnStart = findViewById(R.id.btnStart);

        // Ask all permissions on startup
        askAllPermissions();

        // Card clicks
        setupCardClicks();

        if (btnStart != null)
            btnStart.setOnClickListener(v -> startVoiceControl());
    }

    // ── ASK ALL PERMISSIONS ───────────────────────────────

    private int permissionStep = 0;

    private void askAllPermissions() {
        // Step 1: Mic first
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQ_MIC);
            return; // wait for result
        }
        // Step 2: Contacts + Call
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.READ_CONTACTS,
                            Manifest.permission.CALL_PHONE},
                    REQ_CALL);
            return;
        }
        // Step 3: Notifications
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS},
                        REQ_NOTIF);
                return;
            }
        }
        // Step 4: Overlay
        if (!Settings.canDrawOverlays(this)) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Permission: Display Over Apps")
                    .setMessage(
                            "Voice Control needs to show the floating "
                                    + "mic button over other apps.\n\n"
                                    + "Next screen → Find 'Voice Control' "
                                    + "→ Turn ON toggle")
                    .setPositiveButton("Grant Permission",
                            (d, w) -> startActivity(new Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName()))))
                    .setCancelable(false)
                    .show();
            return;
        }
        // Step 5: Battery optimization
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager)
                    getSystemService(POWER_SERVICE);
            if (pm != null
                    && !pm.isIgnoringBatteryOptimizations(
                    getPackageName())) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Permission: Battery Optimization")
                        .setMessage(
                                "Disable battery optimization so Voice "
                                        + "Control keeps running.\n\n"
                                        + "Next screen → Find 'Voice Control' "
                                        + "→ Select 'Don't optimize'")
                        .setPositiveButton("Open Settings",
                                (d, w) -> {
                                    try {
                                        Intent i = new Intent(
                                                Settings
                                                        .ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                Uri.parse("package:"
                                                        + getPackageName()));
                                        startActivityForResult(i, 99);
                                    } catch (Exception ex) {
                                        startActivity(new Intent(
                                                Settings
                                                        .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                                    }
                                })
                        .setNegativeButton("Skip", null)
                        .show();
            }
        }


        // Check SCHEDULE_EXACT_ALARM permission (Android 12+)
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager am =
                    (android.app.AlarmManager)
                            getSystemService(ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                new androidx.appcompat.app.AlertDialog
                        .Builder(this)
                        .setTitle("Permission: Exact Alarm")
                        .setMessage(
                                "Allow Voice Control to run "
                                        + "scheduled tasks at exact times.\n\n"
                                        + "Next screen → Find 'Voice Control'"
                                        + " → Turn ON")
                        .setPositiveButton("Open Settings",
                                (d, w) -> startActivity(new Intent(
                                        android.provider.Settings
                                                .ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        android.net.Uri.parse(
                                                "package:" + getPackageName()))))
                        .setNegativeButton("Skip", null)
                        .show();
            }
        }


        // Step 6: Write Settings (for brightness control)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.System.canWrite(this)) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Permission: Brightness Control")
                        .setMessage(
                                "Allow Voice Control to change brightness.\n"
                                        + "Next screen → Find 'Voice Control' "
                                        + "→ Turn ON toggle")
                        .setPositiveButton("Open Settings",
                                (d, w) -> startActivity(new Intent(
                                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                        Uri.parse("package:" + getPackageName()))))
                        .setNegativeButton("Skip", null)
                        .show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode,
                                    int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // After battery optimization settings closes
        if (requestCode == 99) {
            checkPermissions(); // refresh UI
        }
    }

    @Override
    public void onRequestPermissionsResult(int req,
                                           String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        checkPermissions();
        // Ask next permission in sequence
        mainHandler.postDelayed(this::askAllPermissions, 500);
    }

    // ── CARD CLICKS ───────────────────────────────────────

    private void setupCardClicks() {
        CardView cardMic = findViewById(R.id.cardMic);
        if (cardMic != null) {
            cardMic.setOnClickListener(v ->
                    ActivityCompat.requestPermissions(this,
                            new String[]{Manifest.permission.RECORD_AUDIO},
                            REQ_MIC));
        }

        CardView cardContacts = findViewById(R.id.cardContacts);
        if (cardContacts != null) {
            cardContacts.setOnClickListener(v ->
                    ActivityCompat.requestPermissions(this,
                            new String[]{
                                    Manifest.permission.READ_CONTACTS,
                                    Manifest.permission.CALL_PHONE},
                            REQ_CALL));
        }


        CardView cardOverlay = findViewById(R.id.cardOverlay);
        if (cardOverlay != null) {
            cardOverlay.setOnClickListener(v -> {
                if (!Settings.canDrawOverlays(this)) {
                    startActivity(new Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                } else {
                    Toast.makeText(this, "Already granted!",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }

        CardView cardAcc = findViewById(R.id.cardAccessibility);
        if (cardAcc != null) {
            cardAcc.setOnClickListener(v -> {
                // Show disclosure FIRST before going to settings
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Accessibility Service — How It Works")
                        .setMessage(getString(R.string.accessibility_disclosure))
                        .setPositiveButton("I Understand — Enable Now", (d, w) -> {
                            Toast.makeText(this,
                                    "Find 'Voice Control' in the list → Turn ON",
                                    Toast.LENGTH_LONG).show();
                            startActivity(new Intent(
                                    Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        })
                        .setNegativeButton("Cancel", null)
                        .setCancelable(true)
                        .show();
            });
        }

        CardView cardNotif = findViewById(R.id.cardNotification);
        if (cardNotif != null) {
            cardNotif.setOnClickListener(v -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    ActivityCompat.requestPermissions(this,
                            new String[]{
                                    Manifest.permission.POST_NOTIFICATIONS},
                            REQ_NOTIF);
                } else {
                    Toast.makeText(this,
                            "Not needed for this Android version",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }

        CardView cardBattery = findViewById(R.id.cardBattery);
        if (cardBattery != null) {
            cardBattery.setOnClickListener(v -> {
                try {
                    // This is the CORRECT way that actually works
                    Intent intent = new Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse(
                            "package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception e) {
                    // Fallback
                    try {
                        startActivity(new Intent(
                                Settings
                                        .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                }
            });
        }
    }

    private void startVoiceControl() {
        if (btnStart != null) {
            btnStart.setEnabled(false);
            btnStart.setText("Starting...");
        }
        try {
            Intent si = new Intent(this, FloatingUIService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(si);
            else startService(si);

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }, 1500);
        } catch (Exception e) {
            e.printStackTrace();
            if (btnStart != null) {
                btnStart.setEnabled(true);
                btnStart.setText("ACTIVATE VOICE CONTROL");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissions();
    }

    private void checkPermissions() {
        boolean mic = ContextCompat.checkSelfPermission(this,
                Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        boolean overlay = Settings.canDrawOverlays(this);
        boolean acc     = isAccessibilityEnabled();

        updateStatus(R.id.tvMicStatus, mic);
        updateStatus(R.id.tvOverlayStatus, overlay);
        updateStatus(R.id.tvAccessibilityStatus, acc);

        boolean notif = true;
        if (Build.VERSION.SDK_INT >= 33) {
            notif = ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        updateStatus(R.id.tvNotifStatus, notif);


        boolean contacts =
                ContextCompat.checkSelfPermission(this,
                        Manifest.permission.READ_CONTACTS)
                        == PackageManager.PERMISSION_GRANTED
                        && ContextCompat.checkSelfPermission(this,
                        Manifest.permission.CALL_PHONE)
                        == PackageManager.PERMISSION_GRANTED;
        updateStatus(R.id.tvContactsStatus, contacts);

// Fix battery check — use correct method:
        // Replace battery check with this:
        boolean battery = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager)
                    getSystemService(POWER_SERVICE);
            battery = pm != null
                    && pm.isIgnoringBatteryOptimizations(
                    getPackageName());
        }
        updateStatus(R.id.tvBatteryStatus, battery);

        boolean canStart = mic && overlay && acc;
        if (btnStart != null) {
            btnStart.setEnabled(canStart);
            btnStart.setAlpha(canStart ? 1.0f : 0.4f);
        }
    }

    private void updateStatus(int viewId, boolean granted) {
        TextView tv = findViewById(viewId);
        if (tv == null) return;
        tv.setText(granted ? "✓" : "→");
        tv.setTextColor(granted ? 0xFF00FF88 : 0xFF6C7AFF);
    }

    private boolean isAccessibilityEnabled() {
        try {
            int e = Settings.Secure.getInt(
                    getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED);
            if (e != 1) return false;
            String s = Settings.Secure.getString(
                    getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.toLowerCase()
                    .contains(getPackageName().toLowerCase());
        } catch (Exception e) { return false; }
    }


}
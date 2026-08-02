package com.example.voicecontrolledandroidapplication.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.services.FloatingUIService;

/**
 * Voice-Access-style "Shortcut" screen.
 * Single switch: Off/On.
 *  - Turning ON, first time (accessibility not yet enabled): shows the
 *    "Turn on Voice Control" confirmation (same wording pattern as
 *    Google's own dialog) → OK sends the user to system Accessibility
 *    Settings to flip our service on there (Android does not allow an
 *    app to enable its own accessibility service programmatically).
 *  - Turning ON when accessibility is already enabled: starts
 *    FloatingUIService directly → small floating mic button appears.
 *  - Turning OFF: stops FloatingUIService → floating button disappears.
 * State is persisted so the switch reflects reality even if the user
 * killed the service or revoked accessibility from outside the app.
 */
public class ShortcutSettingsActivity extends AppCompatActivity {

    public static final String PREFS               = "vc_prefs";
    public static final String KEY_SHORTCUT_ON      = "shortcut_on";

    private Switch   switchShortcut;
    private TextView tvShortcutState;
    private TextView tvAccessibilityNote;
    private SharedPreferences prefs;
    private boolean  settingSwitchProgrammatically = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shortcut_settings);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        switchShortcut       = findViewById(R.id.switchShortcut);
        tvShortcutState       = findViewById(R.id.tvShortcutState);
        tvAccessibilityNote   = findViewById(R.id.tvAccessibilityNote);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        switchShortcut.setOnCheckedChangeListener(
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView,
                                                 boolean isChecked) {
                        if (settingSwitchProgrammatically) return;
                        if (isChecked) turnShortcutOn();
                        else turnShortcutOff();
                    }
                });

        // ── Spoken feedback speed/pitch (0-20 maps to 0.0x-2.0x) ──
        SeekBar seekRate  = findViewById(R.id.seekTtsRate);
        SeekBar seekPitch = findViewById(R.id.seekTtsPitch);
        seekRate.setProgress(Math.round(
                prefs.getFloat("tts_rate", 1.0f) * 10));
        seekPitch.setProgress(Math.round(
                prefs.getFloat("tts_pitch", 1.0f) * 10));
        seekRate.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar sb, int p, boolean u) {
                        prefs.edit().putFloat("tts_rate",
                                Math.max(0.1f, p / 10f)).apply();
                    }
                    @Override public void onStartTrackingTouch(SeekBar sb) {}
                    @Override public void onStopTrackingTouch(SeekBar sb) {}
                });
        seekPitch.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar sb, int p, boolean u) {
                        prefs.edit().putFloat("tts_pitch",
                                Math.max(0.1f, p / 10f)).apply();
                    }
                    @Override public void onStartTrackingTouch(SeekBar sb) {}
                    @Override public void onStopTrackingTouch(SeekBar sb) {}
                });

        // ── Emergency contact number ──────────────────────────
        EditText etEmergency = findViewById(R.id.etEmergencyNumber);
        etEmergency.setText(prefs.getString("emergency_number", ""));
        findViewById(R.id.btnSaveEmergency).setOnClickListener(v -> {
            String number = etEmergency.getText().toString().trim();
            prefs.edit().putString("emergency_number", number).apply();
            Toast.makeText(this, number.isEmpty()
                    ? "Emergency contact cleared"
                    : "Emergency contact saved", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    private void refreshState() {
        boolean accessibilityOn = isAccessibilityEnabled();
        boolean wantsOn = prefs.getBoolean(KEY_SHORTCUT_ON, false);
        boolean effectivelyOn = wantsOn && accessibilityOn;

        setSwitch(effectivelyOn);

        if (!accessibilityOn) {
            tvAccessibilityNote.setVisibility(android.view.View.VISIBLE);
            tvAccessibilityNote.setText(
                    "Accessibility permission isn't on yet, so the " +
                            "shortcut can't turn the floating button on. " +
                            "Turn the switch on to grant it.");
        } else {
            tvAccessibilityNote.setVisibility(android.view.View.GONE);
        }

        // If accessibility got revoked from outside while we thought it
        // was on, make sure the floating service isn't left dangling.
        if (wantsOn && !accessibilityOn) {
            stopService(new Intent(this, FloatingUIService.class));
        }
    }

    private void setSwitch(boolean on) {
        settingSwitchProgrammatically = true;
        switchShortcut.setChecked(on);
        tvShortcutState.setText(on ? "On" : "Off");
        tvShortcutState.setTextColor(on ? 0xFF00FF88 : 0xFF6C7AFF);
        settingSwitchProgrammatically = false;
    }

    private void turnShortcutOn() {
        if (!isAccessibilityEnabled()) {
            // Same pattern as Voice Access's own "Turn on Voice Access" dialog
            new AlertDialog.Builder(this)
                    .setTitle("Turn on Voice Control")
                    .setMessage("Select OK to go to Accessibility Settings, " +
                            "then enable Voice Control")
                    .setNegativeButton("Cancel", (d, w) -> setSwitch(false))
                    .setPositiveButton("OK", (d, w) -> {
                        startActivity(new Intent(
                                Settings.ACTION_ACCESSIBILITY_SETTINGS));
                        // Switch state will be re-checked in onResume once
                        // the user comes back from Settings.
                    })
                    .setCancelable(false)
                    .show();
            return;
        }
        prefs.edit().putBoolean(KEY_SHORTCUT_ON, true).apply();
        try {
            Intent si = new Intent(this, FloatingUIService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(si);
            else startService(si);
        } catch (Exception e) {
            e.printStackTrace();
        }
        setSwitch(true);
        Toast.makeText(this, "Voice Control shortcut on — floating " +
                "button showing", Toast.LENGTH_SHORT).show();
    }

    private void turnShortcutOff() {
        prefs.edit().putBoolean(KEY_SHORTCUT_ON, false).apply();
        stopService(new Intent(this, FloatingUIService.class));
        setSwitch(false);
        Toast.makeText(this, "Voice Control shortcut off — floating " +
                "button hidden", Toast.LENGTH_SHORT).show();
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
        } catch (Exception ex) { return false; }
    }
}
package com.example.voicecontrolledandroidapplication.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import com.example.voicecontrolledandroidapplication.R;

/**
 * "Basic instructions before starting app" screen. Runs once, right after
 * AgreementActivity, before the permission flow (SplashActivity). The full,
 * per-command tutorial (with skip/brief options) is a separate, later
 * addition reachable any time — this is just the quick orientation.
 *
 * Also where we first tell the user about the built-in AI chatbot and
 * let them pick Offline (no internet) or Online (smarter, needs
 * internet) — same choice they can change any time from the chat
 * screen itself.
 */
public class InstructionsActivity extends AppCompatActivity {

    private String aiMode = "online"; // recommended default

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_instructions);

        Button btnAiOffline = findViewById(R.id.btnAiOffline);
        Button btnAiOnline  = findViewById(R.id.btnAiOnline);

        btnAiOffline.setOnClickListener(v -> {
            aiMode = "offline";
            btnAiOffline.setBackgroundResource(R.drawable.btn_gradient);
            btnAiOffline.setTextColor(0xFFFFFFFF);
            btnAiOnline.setBackgroundResource(R.drawable.perm_card_bg);
            btnAiOnline.setTextColor(0xFF8A8AA0);
        });
        btnAiOnline.setOnClickListener(v -> {
            aiMode = "online";
            btnAiOnline.setBackgroundResource(R.drawable.btn_gradient);
            btnAiOnline.setTextColor(0xFFFFFFFF);
            btnAiOffline.setBackgroundResource(R.drawable.perm_card_bg);
            btnAiOffline.setTextColor(0xFF8A8AA0);
        });

        Button btnContinue = findViewById(R.id.btnContinue);
        btnContinue.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences(
                    ShortcutSettingsActivity.PREFS, MODE_PRIVATE);
            prefs.edit().putString("ai_mode", aiMode).apply();
            startActivity(new Intent(this, TutorialActivity.class)
                    .putExtra("fromOnboarding", true));
            finish();
        });
    }
}
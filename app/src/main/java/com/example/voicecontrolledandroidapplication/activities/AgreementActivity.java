package com.example.voicecontrolledandroidapplication.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import androidx.appcompat.app.AppCompatActivity;
import com.example.voicecontrolledandroidapplication.R;

/**
 * First screen the app shows, ever. Mirrors the "agree page while starting
 * app that tells about security" requirement. Shown once — after the user
 * agrees, we never show it again (unless they clear app data). Declining
 * closes the app since Voice Control cannot function without accessibility
 * + overlay + mic, which this screen discloses.
 */
public class AgreementActivity extends AppCompatActivity {

    public static final String PREFS       = "vc_prefs";
    public static final String KEY_AGREED  = "onboarding_agreed";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_AGREED, false)) {
            // Already agreed on a previous run — skip straight ahead.
            goNext();
            return;
        }

        setContentView(R.layout.activity_agreement);

        CheckBox cbAgree   = findViewById(R.id.cbAgree);
        Button   btnAgree  = findViewById(R.id.btnAgree);
        Button   btnDecline = findViewById(R.id.btnDecline);

        cbAgree.setOnCheckedChangeListener((btn, checked) ->
                btnAgree.setEnabled(checked));

        btnAgree.setOnClickListener(v -> {
            prefs.edit().putBoolean(KEY_AGREED, true).apply();
            goNext();
        });

        btnDecline.setOnClickListener(v -> finishAffinity());
    }

    private void goNext() {
        startActivity(new Intent(this, InstructionsActivity.class));
        finish();
    }
}
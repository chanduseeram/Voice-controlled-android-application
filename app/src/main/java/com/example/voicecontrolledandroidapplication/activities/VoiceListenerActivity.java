package com.example.voicecontrolledandroidapplication.activities;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import java.util.ArrayList;
import java.util.Locale;

public class VoiceListenerActivity extends Activity {

    public static final String ACTION_VOICE_RESULT =
            "com.example.voicecontrolledandroidapplication.VOICE_RESULT";
    public static final String EXTRA_RESULT = "voice_result";
    private static final int REQ_SPEECH = 100;

    // Direct callback — no broadcast needed
    public static VoiceCallback callback;

    public interface VoiceCallback {
        void onVoiceResult(String result);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = new Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                Locale.getDefault());
        intent.putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "🎙️ Say your command...");
        intent.putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        try {
            startActivityForResult(intent, REQ_SPEECH);
        } catch (Exception e) {
            Log.e("VoiceActivity",
                    "Error: " + e.getMessage());
            deliverResult("ERROR");
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode,
                                    int resultCode, Intent data) {
        super.onActivityResult(
                requestCode, resultCode, data);

        if (requestCode == REQ_SPEECH) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> results =
                        data.getStringArrayListExtra(
                                RecognizerIntent.EXTRA_RESULTS);
                if (results != null && !results.isEmpty()) {
                    Log.d("VoiceActivity",
                            "Got: " + results.get(0));
                    deliverResult(results.get(0));
                } else {
                    deliverResult("ERROR");
                }
            } else {
                deliverResult("ERROR");
            }
        }
        finish();
    }

    private void deliverResult(String text) {
        if (callback != null) {
            callback.onVoiceResult(text);
        }
    }
}
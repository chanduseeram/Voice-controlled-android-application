package com.example.voicecontrolledandroidapplication.ai;

import android.util.Log;
import com.example.voicecontrolledandroidapplication.BuildConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class GrokVisionHelper {

    private static final String TAG = "GrokVision";

    // Same key GeminiHelper uses, sourced from local.properties via
    // BuildConfig — no longer duplicated as a literal here.
    private static final String GROK_API_KEY = BuildConfig.GROK_API_KEY;
    private static final String GROK_URL =
            "https://api.x.ai/v1/chat/completions";

    public interface VisionCallback {
        // Returns "TAP:x:y" or "CLICK:elementName"
        // or "NOT_FOUND"
        void onResult(String action);
    }

    // Ask Grok where to click based on
    // screen content description
    public static void findElementToClick(
            String whatToClick,
            String screenDescription,
            int screenWidth,
            int screenHeight,
            VisionCallback callback) {

        new Thread(() -> {
            try {
                String prompt =
                        "You are helping an Android voice "
                                + "control app. The user said: "
                                + "\"click " + whatToClick + "\"\n\n"
                                + "The current screen has these "
                                + "elements:\n"
                                + screenDescription + "\n\n"
                                + "Screen size: "
                                + screenWidth + "x" + screenHeight
                                + "\n\n"
                                + "Find the element the user wants "
                                + "to click. Reply in EXACTLY one "
                                + "of these formats:\n"
                                + "TAP:x:y  (if you know coordinates)\n"
                                + "CLICK:exact_text  "
                                + "(if you see the text on screen)\n"
                                + "NOT_FOUND  (if not on screen)\n\n"
                                + "Reply with ONLY the format above, "
                                + "nothing else.";

                JSONObject message = new JSONObject();
                message.put("role", "user");
                message.put("content", prompt);

                JSONObject sys = new JSONObject();
                sys.put("role", "system");
                sys.put("content",
                        "You help Android accessibility. "
                                + "Reply ONLY with TAP:x:y or "
                                + "CLICK:text or NOT_FOUND. "
                                + "No explanation.");

                JSONArray messages = new JSONArray();
                messages.put(sys);
                messages.put(message);

                JSONObject body = new JSONObject();
                body.put("model", "grok-beta");
                body.put("messages", messages);
                body.put("max_tokens", 50);
                body.put("temperature", 0);

                URL url = new URL(GROK_URL);
                HttpURLConnection conn =
                        (HttpURLConnection)
                                url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty(
                        "Content-Type",
                        "application/json");
                conn.setRequestProperty(
                        "Authorization",
                        "Bearer " + GROK_API_KEY);
                conn.setDoOutput(true);
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.getOutputStream().write(
                        body.toString().getBytes());

                int code = conn.getResponseCode();
                if (code != 200) {
                    callback.onResult("NOT_FOUND");
                    return;
                }

                BufferedReader br =
                        new BufferedReader(
                                new InputStreamReader(
                                        conn.getInputStream()));
                StringBuilder sb =
                        new StringBuilder();
                String line;
                while ((line = br.readLine()) != null)
                    sb.append(line);
                br.close();

                JSONObject resp =
                        new JSONObject(sb.toString());
                String result = resp
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim();

                Log.d(TAG, "Grok says: " + result);
                callback.onResult(result);

            } catch (Exception e) {
                Log.e(TAG, "Error: " + e.getMessage());
                callback.onResult("NOT_FOUND");
            }
        }).start();
    }
}
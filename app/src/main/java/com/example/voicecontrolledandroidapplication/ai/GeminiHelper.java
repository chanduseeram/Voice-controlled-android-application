package com.example.voicecontrolledandroidapplication.ai;

import android.util.Log;
import com.example.voicecontrolledandroidapplication.BuildConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class GeminiHelper {

    private static final String TAG = "GeminiHelper";

    // ── Use Grok AI (xAI) ────────────────────────────────
    // Keys come from local.properties → BuildConfig, never hardcoded
    // here. See build.gradle.kts.
    private static final String GROK_API_KEY = BuildConfig.GROK_API_KEY;
    private static final String GROK_URL =
            "https://api.x.ai/v1/chat/completions";

    // Fallback Gemini
    private static final String GEMINI_KEY = BuildConfig.GEMINI_KEY;
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/"
                    + "models/gemini-2.5-flash:generateContent?key="
                    + GEMINI_KEY;

    public interface Callback {
        void onResult(String action);
    }

    public static void getIntent(
            String spokenText, Callback callback) {
        new Thread(() -> {
            try {
                // Try Grok first
                String result = callGrok(spokenText);
                if (result != null
                        && !result.equals("AI_ERROR")) {
                    callback.onResult(result);
                    return;
                }
                // Fallback to Gemini
                result = callGemini(spokenText);
                callback.onResult(
                        result != null ? result : "AI_ERROR");
            } catch (Exception e) {
                Log.e(TAG, "AI Error: " + e.getMessage());
                callback.onResult("AI_ERROR");
            }
        }).start();
    }

    // ── APP HELP CHATBOT ──────────────────────────────────
    // Free-form Q&A about how to use THIS app, kept scoped to app
    // usage only via the system prompt. Separate from getIntent()
    // above, which is for turning a spoken command into an action.

    public static void askAppQuestion(
            String question, Callback callback) {
        new Thread(() -> {
            try {
                String result = callGrokChat(question);
                if (result != null && !result.equals("AI_ERROR")) {
                    callback.onResult(result);
                    return;
                }
                result = callGeminiChat(question);
                callback.onResult(
                        result != null ? result : "AI_ERROR");
            } catch (Exception e) {
                Log.e(TAG, "Chat AI Error: " + e.getMessage());
                callback.onResult("AI_ERROR");
            }
        }).start();
    }

    private static String chatSystemPrompt() {
        return "You are the built-in help assistant for a voice-controlled "
                + "Android accessibility app called Voice Control. You ONLY "
                + "answer questions about how to use THIS app — its voice "
                + "commands, the floating button, labels, shortcuts, and "
                + "settings. Keep answers under 4 short sentences, plain "
                + "language, no markdown. If a question isn't about this "
                + "app, politely say you can only help with Voice Control "
                + "usage. Known commands include: click <name>, show labels, "
                + "hide labels, go back, go home, scroll up/down, swipe, "
                + "type <text>, open <app>, call <name>, take photo, "
                + "screenshot, save task, tutorial, help, and more — the "
                + "full list is in the app's tutorial.";
    }

    private static String callGrokChat(String question) {
        try {
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", chatSystemPrompt());
            JSONObject user = new JSONObject();
            user.put("role", "user");
            user.put("content", question);

            JSONArray messages = new JSONArray();
            messages.put(sys);
            messages.put(user);

            JSONObject body = new JSONObject();
            body.put("model", "grok-beta");
            body.put("messages", messages);
            body.put("max_tokens", 220);
            body.put("temperature", 0.4);

            URL url = new URL(GROK_URL);
            HttpURLConnection conn =
                    (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization",
                    "Bearer " + GROK_API_KEY);
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.getOutputStream().write(body.toString().getBytes());

            if (conn.getResponseCode() != 200) return null;

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();

            return new JSONObject(sb.toString())
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content").trim();
        } catch (Exception e) {
            Log.e(TAG, "Grok chat error: " + e.getMessage());
            return null;
        }
    }

    private static String callGeminiChat(String question) {
        try {
            String prompt = chatSystemPrompt() + "\n\nUser question: " + question;
            JSONObject part = new JSONObject().put("text", prompt);
            JSONObject content = new JSONObject()
                    .put("parts", new JSONArray().put(part));
            JSONObject body = new JSONObject()
                    .put("contents", new JSONArray().put(content));

            URL url = new URL(GEMINI_URL);
            HttpURLConnection conn =
                    (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.getOutputStream().write(body.toString().getBytes());

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();

            return new JSONObject(sb.toString())
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text").trim();
        } catch (Exception e) {
            Log.e(TAG, "Gemini chat error: " + e.getMessage());
            return "AI_ERROR";
        }
    }

    // ── GROK API ─────────────────────────────────────────

    private static String callGrok(String text) {
        try {
            String prompt = buildPrompt(text);

            JSONObject message = new JSONObject();
            message.put("role", "user");
            message.put("content", prompt);

            JSONArray messages = new JSONArray();
            // System message for Grok
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content",
                    "You are an Android voice controller. "
                            + "You understand English and Indian "
                            + "English phrasing. "
                            + "Always respond with ONLY the action "
                            + "format specified. Nothing else.");
            messages.put(sys);
            messages.put(message);

            JSONObject body = new JSONObject();
            body.put("model", "grok-beta");
            body.put("messages", messages);
            body.put("max_tokens", 100);
            body.put("temperature", 0);

            URL url = new URL(GROK_URL);
            HttpURLConnection conn =
                    (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type",
                    "application/json");
            conn.setRequestProperty("Authorization",
                    "Bearer " + GROK_API_KEY);
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.getOutputStream().write(
                    body.toString().getBytes());

            int code = conn.getResponseCode();
            if (code != 200) return null;

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(
                            conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null)
                sb.append(line);
            br.close();

            JSONObject resp =
                    new JSONObject(sb.toString());
            return resp.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content").trim();

        } catch (Exception e) {
            Log.e(TAG, "Grok error: " + e.getMessage());
            return null;
        }
    }

    // ── GEMINI FALLBACK ───────────────────────────────────

    private static String callGemini(String text) {
        try {
            String prompt = buildPrompt(text);

            JSONObject part = new JSONObject()
                    .put("text", prompt);
            JSONObject content = new JSONObject()
                    .put("parts", new JSONArray().put(part));
            JSONObject body = new JSONObject()
                    .put("contents",
                            new JSONArray().put(content));

            URL url = new URL(GEMINI_URL);
            HttpURLConnection conn =
                    (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type",
                    "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.getOutputStream().write(
                    body.toString().getBytes());

            BufferedReader br = new BufferedReader(
                    new InputStreamReader(
                            conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null)
                sb.append(line);
            br.close();

            return new JSONObject(sb.toString())
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text").trim();

        } catch (Exception e) {
            Log.e(TAG, "Gemini error: " + e.getMessage());
            return "AI_ERROR";
        }
    }

    // ── PROMPT ────────────────────────────────────────────

    private static String buildPrompt(String text) {
        return
                "You control an Android phone via voice. "
                        + "Map to ONE action only. No explanation.\n\n"
                        + "Return ONLY one:\n"
                        + "BACK|HOME|RECENTS|NOTIFICATIONS\n"
                        + "SCROLL_DOWN|SCROLL_UP\n"
                        + "VOLUME_UP|VOLUME_DOWN\n"
                        + "SCREENSHOT|LOCK|POWER_MENU\n"
                        + "GRID_ON|GRID_OFF\n"
                        + "OPEN_WIFI|WIFI_ON|WIFI_OFF\n"
                        + "OPEN_BLUETOOTH|BLUETOOTH_ON|BLUETOOTH_OFF\n"
                        + "DATA_ON|DATA_OFF\n"
                        + "PLAY_PAUSE|NEXT_SONG|PREV_SONG\n"
                        + "TAKE_PHOTO|RECORD_VIDEO\n"
                        + "ANSWER_CALL|DECLINE_CALL\n"
                        + "SEND_MESSAGE|VOICE_MESSAGE\n"
                        + "ANALYZE_SCREEN\n"
                        + "BACKSPACE|BACKWORD|SELECT_ALL\n"
                        + "GRID_TAP:<number>\n"
                        + "OPEN:<appname>\n"
                        + "CALL:<name>\n"
                        + "TYPE:<text>\n"
                        + "APPEND:<text>\n"
                        + "SEARCH:<query>\n"
                        + "CLICK:<element>\n"
                        + "WHATSAPP_OPEN:<name>\n"
                        + "WHATSAPP_SEARCH:<query>\n"
                        + "UNKNOWN\n\n"
                        + "WIFI_ON|WIFI_OFF|BLUETOOTH_ON|BLUETOOTH_OFF\n"
                        + "DATA_ON|DATA_OFF|FLASHLIGHT_ON|FLASHLIGHT_OFF\n"
                        + "AIRPLANE_ON|DND_ON\n"
                        + "INSTA_NEXT_REEL|INSTA_PREV_REEL\n"
                        + "INSTA_LIKE|INSTA_COMMENT|INSTA_SHARE\n"
                        + "WA_STATUS|WA_STATUS_PLAY\n"
                        + "MEDIA_PLAY|MEDIA_PAUSE|MEDIA_NEXT|MEDIA_PREV\n"
                        + "TAKE_PHOTO|RECORD_VIDEO\n"
                        + "ANSWER_CALL|DECLINE_CALL\n"
                        + "CLICK_EMOJI:<symbol name> — for clicking "
                        + "emoji/symbol buttons\n"
                        + "Examples: 'click play emoji'=CLICK_EMOJI:play, "
                        + "'click heart'=CLICK_EMOJI:like, "
                        + "'click three dots'=CLICK_EMOJI:more, "
                        + "'click mic symbol'=CLICK_EMOJI:mic\n"
                        + "like cheyu=INSTA_LIKE, "
                        + "status chudali=WA_STATUS\n"
                        + "Said: \"" + text + "\"";
    }
}
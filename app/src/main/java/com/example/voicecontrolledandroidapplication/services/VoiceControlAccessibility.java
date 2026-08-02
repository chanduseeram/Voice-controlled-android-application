package com.example.voicecontrolledandroidapplication.services;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

public class VoiceControlAccessibility
        extends AccessibilityService {

    private static final String TAG = "Accessibility";
    public static VoiceControlAccessibility instance;

    // Auto-scroll state for Instagram
    private boolean autoScrollActive = false;
    private Handler autoScrollHandler = null;
    private Runnable autoScrollRunnable = null;

    // WhatsApp voice message hold state
    private boolean holdingVoiceMic = false;
    private float voiceMicX = 0, voiceMicY = 0;

    // Screen recording state
    private boolean isRecording = false;

    @Override
    public void onServiceConnected() {
        instance = this;
        Log.d(TAG, "Connected ✅");
    }

    public void longPress(float x, float y) {
        try {
            Path path = new Path();
            path.moveTo(x, y);
            GestureDescription gesture =
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(
                                            path, 0, 1500)) // 1.5 seconds
                            .build();
            dispatchGesture(gesture, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void longPressByName(String elementName) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        String target = elementName.toLowerCase().trim();

        // First try finding by text content
        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByText(
                        elementName);
        for (AccessibilityNodeInfo n : nodes) {
            Rect bounds = new Rect();
            n.getBoundsInScreen(bounds);
            if (bounds.width() > 0 && bounds.height() > 0) {
                longPress(bounds.centerX(),
                        bounds.centerY());
                return;
            }
        }

        // Then try screen elements
        List<ScreenElement> elements = getScreenElements();
        for (ScreenElement el : elements) {
            String text = el.text != null
                    ? el.text.toLowerCase() : "";
            String desc = el.description != null
                    ? el.description.toLowerCase() : "";
            if (text.contains(target)
                    || desc.contains(target)) {
                longPress(el.bounds.centerX(),
                        el.bounds.centerY());
                return;
            }
        }
    }


    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() ==
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (autoScrollActive) {
                // Reset auto scroll timer on new window
                resetAutoScrollTimer();
            }
        }
    }



    // Add this YouTube-specific scroll:
    public void youtubeScroll(boolean down) {
        try {
            DisplayMetrics dm =
                    getResources().getDisplayMetrics();
            int cx = dm.widthPixels / 2;
            Path p = new Path();
            if (down) {
                p.moveTo(cx, dm.heightPixels * 0.65f);
                p.lineTo(cx, dm.heightPixels * 0.25f);
            } else {
                p.moveTo(cx, dm.heightPixels * 0.25f);
                p.lineTo(cx, dm.heightPixels * 0.65f);
            }
            dispatchGesture(
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(p, 0, 400))
                            .build(), null, null);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onInterrupt() {
        stopAutoScroll();
    }

    // ── NAVIGATION ───────────────────────────────────────

    public void goBack() {
        performGlobalAction(GLOBAL_ACTION_BACK);
    }
    public void goHome() {
        performGlobalAction(GLOBAL_ACTION_HOME);
    }
    public void openRecents() {
        performGlobalAction(GLOBAL_ACTION_RECENTS);
    }
    public void openNotifications() {
        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
    }
    public void takeScreenshot() {
        if (android.os.Build.VERSION.SDK_INT >= 28)
            performGlobalAction(
                    GLOBAL_ACTION_TAKE_SCREENSHOT);
    }
    public void lockScreen() {
        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }
    public void openPowerMenu() {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);
    }

    // ── BRIGHTNESS (actual control) ───────────────────────

    public void increaseBrightness() {
        try {
            if (android.os.Build.VERSION.SDK_INT
                    >= android.os.Build.VERSION_CODES.M
                    && !Settings.System.canWrite(this)) {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        android.net.Uri.parse(
                                "package:" + getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return;
            }
            int current = Settings.System.getInt(
                    getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 128);
            int newVal = Math.min(255, current + 51);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, newVal);
            Log.d(TAG, "Brightness up: " + current + "→" + newVal);
        } catch (Exception e) {
            Log.e(TAG, "Brightness error: " + e.getMessage());
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        }
    }
    public void decreaseBrightness() {
        try {
            if (android.os.Build.VERSION.SDK_INT
                    >= android.os.Build.VERSION_CODES.M
                    && !Settings.System.canWrite(this)) {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        android.net.Uri.parse(
                                "package:" + getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return;
            }

            int current = Settings.System.getInt(
                    getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 128);
            int newVal = Math.max(10, current - 51);

            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, newVal);

            Log.d(TAG, "Brightness: " + current
                    + " → " + newVal);
        } catch (Exception e) {
            Log.e(TAG, "Brightness error: " + e.getMessage());
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        }
    }


    // Always use gesture for Facebook

    // ── SCREEN RECORDING ─────────────────────────────────

    public void startScreenRecording() {
        // Use Quick Settings tile for screen recording
        performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {
                    AccessibilityNodeInfo root =
                            getRootInActiveWindow();
                    if (root == null) return;
                    boolean found =
                            findByDescAndClick(root, "Screen record");
                    if (!found) found =
                            findByDescAndClick(root, "Screen recorder");
                    if (!found) found =
                            findByDescAndClick(root, "Record screen");
                    if (!found) found =
                            findByDescAndClick(root, "Screen recording");
                    if (found) {
                        isRecording = true;
                        // Dismiss quick settings after starting
                        new Handler(Looper.getMainLooper())
                                .postDelayed(() ->
                                        performGlobalAction(
                                                GLOBAL_ACTION_BACK), 1500);
                    }
                }, 1000);
    }

    public void stopScreenRecording() {
        if (isRecording) {
            // Find and click stop button in notification
            performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
            new Handler(Looper.getMainLooper())
                    .postDelayed(() -> {
                        AccessibilityNodeInfo root =
                                getRootInActiveWindow();
                        if (root == null) return;
                        boolean found =
                                findByDescAndClick(root, "Stop");
                        if (!found) found =
                                findByDescAndClick(root, "stop recording");
                        if (found) isRecording = false;
                    }, 800);
        }
    }

    public void pauseScreenRecording() {
        // Find pause in notification bar
        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {
                    AccessibilityNodeInfo root =
                            getRootInActiveWindow();
                    if (root != null)
                        findByDescAndClick(root, "Pause");
                }, 800);
    }

    // ── ANSWER / DECLINE CALL ────────────────────────────

    public void answerCall() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Answer")) return;
            if (findByDescAndClick(root, "answer")) return;
            if (findByDescAndClick(root, "Accept")) return;
        }
        try {
            AudioManager am = (AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null) {
                am.setMode(AudioManager.MODE_IN_CALL);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void declineCall() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Decline")) return;
            if (findByDescAndClick(root, "decline")) return;
            if (findByDescAndClick(root, "End")) return;
        }
        performGlobalAction(GLOBAL_ACTION_BACK);
    }

    // ── MEDIA CONTROLS ───────────────────────────────────

    public void mediaPlay() {
        // Try finding play button on screen first
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Play")) return;
            if (findByDescAndClick(root, "play")) return;
        }
        // Fallback: media key
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY);
    }

    public void mediaPause() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Pause")) return;
            if (findByDescAndClick(root, "pause")) return;
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE);
    }

    public void mediaPlayPause() {
        // Try tap center of screen (works in most video apps)
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            // Try pause first, then play
            if (findByDescAndClick(root, "Pause")) return;
            if (findByDescAndClick(root, "Play")) return;
        }
        // Tap center of screen
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        tapAtPosition(dm.widthPixels / 2f,
                dm.heightPixels / 2f);
    }

    public void mediaNext() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Next")) return;
            if (findByDescAndClick(root, "next")) return;
            if (findByDescAndClick(root, "Skip")) return;
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    public void mediaPrevious() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (findByDescAndClick(root, "Previous")) return;
            if (findByDescAndClick(root, "previous")) return;
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    }

    private void dispatchMediaKey(int keyCode) {
        try {
            AudioManager am = (AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null) {
                am.dispatchMediaKeyEvent(new KeyEvent(
                        KeyEvent.ACTION_DOWN, keyCode));
                am.dispatchMediaKeyEvent(new KeyEvent(
                        KeyEvent.ACTION_UP, keyCode));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── CAMERA ───────────────────────────────────────────




    private boolean isVideoRecording = false;



    public void takePhoto() {
        isVideoRecording = false;
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;

        String[] photoLabels = {
                "Shutter", "shutter",
                "Take photo", "Capture",
                "capture", "Take picture",
                "Photo", "Camera button",
                "Take Photo"
        };

        for (String label : photoLabels) {
            if (findByDescAndClick(root, label)) {
                Log.d(TAG, "Photo via: " + label);
                return;
            }
        }

        // Smart: find large circular button
        // at bottom-center of screen
        List<ScreenElement> elements =
                getScreenElements();
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        int cx = dm.widthPixels / 2;
        int bottomY = (int)(dm.heightPixels * 0.72f);

        // Sort by proximity to center-bottom
        ScreenElement bestBtn = null;
        float bestDist = Float.MAX_VALUE;

        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            if (el.bounds.centerY() < bottomY) continue;

            int w = el.bounds.width();
            int h = el.bounds.height();
            // Must be roughly square/circle shaped
            if (Math.abs(w - h) > 60) continue;
            // Must be reasonably large
            if (w < 50 || w > 300) continue;

            float dist = Math.abs(
                    el.bounds.centerX() - cx);
            if (dist < bestDist) {
                bestDist = dist;
                bestBtn = el;
            }
        }

        if (bestBtn != null && bestDist < 200) {
            tapAtPosition(
                    bestBtn.bounds.centerX(),
                    bestBtn.bounds.centerY());
            Log.d(TAG, "Photo via smart circle");
            return;
        }

        // Final fallback
        tapAtPosition(
                dm.widthPixels / 2f,
                dm.heightPixels * 0.85f);
    }


    // Recognize emojis and symbols by description
    public boolean clickByEmojiOrSymbol(String description) {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return false;

        // Map spoken words to emoji/symbol meanings
        String target = mapToSymbol(
                description.toLowerCase());

        // Search all elements
        List<ScreenElement> elements = getScreenElements();
        for (ScreenElement el : elements) {
            if (!el.clickable) continue;

            // Check text content for emoji
            if (el.text != null) {
                String t = el.text.toLowerCase();
                // Direct emoji check
                if (containsSymbol(t, target)) {
                    tapAtPosition(
                            el.bounds.centerX(),
                            el.bounds.centerY());
                    Log.d(TAG, "Clicked emoji: "
                            + target + " via text");
                    return true;
                }
            }

            // Check description
            if (el.description != null) {
                String d = el.description.toLowerCase();
                if (d.contains(target)
                        || containsSymbol(d, target)) {
                    tapAtPosition(
                            el.bounds.centerX(),
                            el.bounds.centerY());
                    Log.d(TAG, "Clicked emoji: "
                            + target + " via desc");
                    return true;
                }
            }
        }

        // Try finding by node text in full tree
        return findByDescAndClick(root, target);
    }

    private String mapToSymbol(String spoken) {
        // Map spoken words to what appears on screen
        switch (spoken.trim()) {
            // Media symbols
            case "play": case "play button":
            case "play emoji": case "play symbol":
                return "play";
            case "pause": case "pause button":
            case "pause emoji":
                return "pause";
            case "next": case "next button":
            case "forward":
                return "next";
            case "previous": case "back button":
            case "prev":
                return "previous";
            case "stop": case "stop button":
                return "stop";

            // Camera symbols
            case "camera": case "photo":
            case "camera button":
                return "shutter";
            case "video": case "video mode":
            case "video button":
                return "video";
            case "flip": case "switch camera":
            case "selfie":
                return "flip";
            case "flash": case "flash button":
                return "flash";

            // Social media
            case "like": case "heart":
            case "like button":
                return "like";
            case "comment": case "comment button":
                return "comment";
            case "share": case "share button":
                return "share";
            case "send": case "send button":
                return "send";

            // Navigation
            case "home": case "home button":
                return "home";
            case "search": case "search button":
                return "search";
            case "menu": case "menu button":
                return "menu";
            case "back": case "back arrow":
                return "back";
            case "close": case "close button":
            case "x button":
                return "close";

            // Settings
            case "settings": case "gear":
            case "settings button":
                return "settings";
            case "more": case "three dots":
            case "options":
                return "more";

            // Instagram specific
            case "reels": case "reels button":
                return "reels";
            case "explore": case "explore button":
                return "explore";
            case "profile": case "profile button":
                return "profile";

            // WhatsApp specific
            case "attach": case "attachment":
            case "paperclip":
                return "attach";
            case "mic": case "microphone":
            case "voice":
                return "mic";
            case "emoji": case "emoji button":
                return "emoji";

            default:
                return spoken.trim();
        }
    }

    private boolean containsSymbol(String text,
                                   String symbol) {
        if (text == null || symbol == null) return false;
        // Direct contains
        if (text.contains(symbol)) return true;
        // Check for Unicode emoji representations
        switch (symbol) {
            case "play":
                return text.contains("▶")
                        || text.contains("▶️")
                        || text.contains("play");
            case "pause":
                return text.contains("⏸")
                        || text.contains("⏸️")
                        || text.contains("pause")
                        || text.contains("⏯");
            case "stop":
                return text.contains("⏹")
                        || text.contains("⏹️")
                        || text.contains("stop");
            case "next":
                return text.contains("⏭")
                        || text.contains("⏩")
                        || text.contains("next")
                        || text.contains("forward");
            case "previous":
                return text.contains("⏮")
                        || text.contains("⏪")
                        || text.contains("previous");
            case "like":
                return text.contains("❤")
                        || text.contains("♥")
                        || text.contains("👍")
                        || text.contains("like");
            case "share":
                return text.contains("↗")
                        || text.contains("share")
                        || text.contains("forward");
            case "mic":
                return text.contains("🎤")
                        || text.contains("mic")
                        || text.contains("microphone");
            case "search":
                return text.contains("🔍")
                        || text.contains("search");
            case "home":
                return text.contains("🏠")
                        || text.contains("home");
            case "camera":
                return text.contains("📷")
                        || text.contains("camera");
            default:
                return text.contains(symbol);
        }
    }
    // Switch camera to video mode


    // ── YOUTUBE VIDEO SELECTION (accurate) ───────────────





    // ── INSTAGRAM FEATURES ───────────────────────────────

    // Swipe up for next reel
    // ── WHATSAPP SEARCH RESULT CLICK ─────────────────────────
// After searching, click the RESULT (not the search text)
    public boolean clickSearchResult(String name) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;

        // Collect ALL clickable items
        List<ScreenElement> elements = getScreenElements();
        String target = name.toLowerCase().trim();

        // Find items that contain the name AND are clickable
        // Skip items that are in search/input fields
        List<ScreenElement> matches = new ArrayList<>();
        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            // Skip edit text / search bar elements
            if (el.type.contains("EditText")) continue;
            if (el.type.contains("Edit")) continue;

            String text = el.text != null
                    ? el.text.toLowerCase() : "";
            String desc = el.description != null
                    ? el.description.toLowerCase() : "";

            if (text.contains(target)
                    || desc.contains(target)) {
                matches.add(el);
            }
        }

        if (matches.isEmpty()) return false;

        // In search results, the LAST match is usually
        // the result card (not the search bar text)
        // So pick the one lowest on screen (highest Y)
        ScreenElement best = matches.get(0);
        for (ScreenElement m : matches) {
            if (m.bounds.top > best.bounds.top)
                best = m;
        }

        tapAtPosition(best.bounds.centerX(),
                best.bounds.centerY());
        return true;
    }

// ── IMPROVED INSTAGRAM NEXT / PREVIOUS ───────────────────

    public void youtubeScrollDown() {
        doSwipe(0.5f, 0.65f, 0.5f, 0.25f, 400);
    }

    public void youtubeScrollUp() {
        doSwipe(0.5f, 0.25f, 0.5f, 0.65f, 400);
    }

    public void facebookScroll(boolean down) {
        if (down)
            doSwipe(0.5f, 0.7f, 0.5f, 0.3f, 400);
        else
            doSwipe(0.5f, 0.3f, 0.5f, 0.7f, 400);
    }

    public void instagramNextReel() {
        doSwipe(0.5f, 0.7f, 0.5f, 0.2f, 500);
    }

    public void instagramPrevReel() {
        doSwipe(0.5f, 0.3f, 0.5f, 0.8f, 500);
    }
// ── YOUTUBE VIDEO SELECTION ───────────────────────────────
// Tap LEFT side of video thumbnail to avoid 3-dots

    public void playVideoAtPosition(int position) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        DisplayMetrics dm = getResources().getDisplayMetrics();
        List<AccessibilityNodeInfo> videoItems =
                new ArrayList<>();
        collectVideoItems(root, videoItems, dm);

        Log.d(TAG, "Video items found: " + videoItems.size());

        if (videoItems.size() >= position) {
            AccessibilityNodeInfo target =
                    videoItems.get(position - 1);
            Rect bounds = new Rect();
            target.getBoundsInScreen(bounds);

            // Tap at 25% from left (thumbnail area)
            // NOT right side where 3-dots button is
            float tapX = bounds.left
                    + bounds.width() * 0.25f;
            float tapY = bounds.centerY();

            // Make sure not tapping status bar area
            if (tapY > 100) {
                tapAtPosition(tapX, tapY);
                Log.d(TAG, "Tapping video " + position
                        + " at " + tapX + "," + tapY);
            }
        } else {
            Log.d(TAG, "Not enough videos found: "
                    + videoItems.size());
        }
    }

// ── SHOW LABELS (numbered overlay, like Voice Access) ─────
// Collects every clickable, visible node on screen so the caller
// (FloatingUIService) can draw a numbered badge over each one.
// "click <number>" or just saying the number afterwards taps it.

    private final List<AccessibilityNodeInfo> labeledNodes =
            new ArrayList<>();

    public List<Rect> showLabels() {
        labeledNodes.clear();
        List<Rect> bounds = new ArrayList<>();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return bounds;
        collectLabelableNodes(root, labeledNodes);
        for (AccessibilityNodeInfo n : labeledNodes) {
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            bounds.add(r);
        }
        return bounds;
    }

    public void hideLabels() {
        labeledNodes.clear();
    }

    // number is 1-based, matching what's drawn on screen
    public boolean clickLabel(int number) {
        int idx = number - 1;
        if (idx < 0 || idx >= labeledNodes.size()) return false;
        AccessibilityNodeInfo n = labeledNodes.get(idx);
        if (n == null) return false;
        boolean ok = n.performAction(
                AccessibilityNodeInfo.ACTION_CLICK);
        if (!ok) {
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            tapAtPosition(r.centerX(), r.centerY());
            ok = true;
        }
        return ok;
    }

    private void collectLabelableNodes(
            AccessibilityNodeInfo node,
            List<AccessibilityNodeInfo> list) {
        if (node == null) return;
        if (node.isClickable() && node.isVisibleToUser()) {
            Rect b = new Rect();
            node.getBoundsInScreen(b);
            if (b.width() > 4 && b.height() > 4) list.add(node);
        }
        for (int i = 0; i < node.getChildCount(); i++)
            collectLabelableNodes(node.getChild(i), list);
    }

    // ── READ SCREEN / WHERE AM I ───────────────────────────

    public String getCurrentPackageName() {
        try {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            return root != null ? String.valueOf(root.getPackageName())
                    : null;
        } catch (Exception e) { return null; }
    }

    // Walks the visible tree collecting readable text/content
    // descriptions in top-to-bottom order, for the "read screen"
    // command. Deduplicates immediate repeats.
    public String collectScreenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        StringBuilder sb = new StringBuilder();
        collectReadableText(root, sb);
        return sb.toString().trim();
    }

    private void collectReadableText(
            AccessibilityNodeInfo node, StringBuilder sb) {
        if (node == null) return;
        if (node.isVisibleToUser()) {
            CharSequence t = node.getText();
            CharSequence d = node.getContentDescription();
            String piece = t != null && t.length() > 0
                    ? t.toString()
                    : (d != null ? d.toString() : null);
            if (piece != null && !piece.trim().isEmpty()
                    && (sb.length() == 0
                    || !sb.toString().endsWith(piece.trim()))) {
                sb.append(piece.trim()).append(". ");
            }
        }
        for (int i = 0; i < node.getChildCount(); i++)
            collectReadableText(node.getChild(i), sb);
    }

    private void collectVideoItems(
            AccessibilityNodeInfo node,
            List<AccessibilityNodeInfo> list,
            DisplayMetrics dm) {
        if (node == null) return;
        if (node.isClickable()
                && node.isVisibleToUser()) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            int w = bounds.width();
            int h = bounds.height();
            // Video thumbnails: landscape ratio,
            // wider than tall, reasonable size
            if (w > dm.widthPixels * 0.4f
                    && h > 60
                    && w > h * 1.3f
                    && bounds.top > 100) {
                list.add(node);
            }
        }
        for (int i = 0; i < node.getChildCount(); i++)
            collectVideoItems(node.getChild(i), list, dm);
    }

// ── CAMERA — improved video mode + stop ──────────────────

    public void switchToVideoMode() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        // Try text labels first
        String[] labels = {
                "Video", "video", "VIDEO",
                "Video mode", "Vdo", "Movie"
        };
        for (String l : labels) {
            if (findByDescAndClick(root, l)) {
                Log.d(TAG, "Switched to video via: " + l);
                return;
            }
        }

        // Try finding tab/button near bottom of screen
        // Camera mode tabs are usually at bottom
        DisplayMetrics dm = getResources().getDisplayMetrics();
        List<ScreenElement> elements = getScreenElements();

        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            // Must be in lower 30% of screen (mode tabs)
            if (el.bounds.top < dm.heightPixels * 0.65f)
                continue;
            String t = el.text != null
                    ? el.text.toLowerCase() : "";
            String d = el.description != null
                    ? el.description.toLowerCase() : "";
            if (t.contains("video") || d.contains("video")
                    || t.contains("vdo")
                    || d.contains("vdo")) {
                tapAtPosition(el.bounds.centerX(),
                        el.bounds.centerY());
                return;
            }
        }

        // Final fallback: swipe left
        swipeLeft();
    }

    // Track video recording state
    private float lastShutterX = -1, lastShutterY = -1;

    public void startVideoRecording() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        DisplayMetrics dm = getResources().getDisplayMetrics();

        // Find shutter/record button
        List<ScreenElement> elements = getScreenElements();
        ScreenElement shutter = findShutterButton(
                elements, dm);

        if (shutter != null) {
            lastShutterX = shutter.bounds.centerX();
            lastShutterY = shutter.bounds.centerY();
            tapAtPosition(lastShutterX, lastShutterY);
            isVideoRecording = true;
            Log.d(TAG, "Video started at "
                    + lastShutterX + "," + lastShutterY);
        } else {
            // Tap default shutter position
            lastShutterX = dm.widthPixels / 2f;
            lastShutterY = dm.heightPixels * 0.85f;
            tapAtPosition(lastShutterX, lastShutterY);
            isVideoRecording = true;
        }
    }

    public void stopVideoRecording() {
        // Tap SAME position as where recording started
        if (lastShutterX > 0 && lastShutterY > 0) {
            tapAtPosition(lastShutterX, lastShutterY);
            isVideoRecording = false;
            Log.d(TAG, "Video stopped at "
                    + lastShutterX + "," + lastShutterY);
            return;
        }

        // Try finding stop button
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            String[] stopLabels = {
                    "Stop", "stop", "Stop recording"
            };
            for (String l : stopLabels) {
                if (findByDescAndClick(root, l)) {
                    isVideoRecording = false;
                    return;
                }
            }
        }

        // Fallback: tap shutter area
        DisplayMetrics dm = getResources().getDisplayMetrics();
        tapAtPosition(dm.widthPixels / 2f,
                dm.heightPixels * 0.85f);
        isVideoRecording = false;
    }

    private ScreenElement findShutterButton(
            List<ScreenElement> elements,
            DisplayMetrics dm) {
        int cx = dm.widthPixels / 2;
        int bottomY = (int)(dm.heightPixels * 0.7f);
        ScreenElement best = null;
        float bestDist = Float.MAX_VALUE;

        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            if (el.bounds.centerY() < bottomY) continue;
            int w = el.bounds.width();
            int h = el.bounds.height();
            // Roughly circular
            if (Math.abs(w - h) > 50) continue;
            if (w < 50 || w > 300) continue;

            float dist = Math.abs(
                    el.bounds.centerX() - cx);
            if (dist < bestDist) {
                bestDist = dist;
                best = el;
            }
        }
        return (bestDist < 200) ? best : null;
    }
    // Double tap for like
    public void instagramLikeReel() {
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        float cx = dm.widthPixels / 2f;
        float cy = dm.heightPixels / 2f;

        // First tap
        Path path1 = new Path();
        path1.moveTo(cx, cy);

        GestureDescription.Builder builder =
                new GestureDescription.Builder();
        builder.addStroke(
                new GestureDescription.StrokeDescription(
                        path1, 0, 80));

        dispatchGesture(builder.build(),
                new GestureResultCallback() {
                    @Override
                    public void onCompleted(
                            GestureDescription g) {
                        // Second tap after 100ms
                        new Handler(Looper.getMainLooper())
                                .postDelayed(() -> {
                                    try {
                                        Path path2 = new Path();
                                        path2.moveTo(cx, cy);
                                        dispatchGesture(
                                                new GestureDescription
                                                        .Builder()
                                                        .addStroke(
                                                                new GestureDescription
                                                                        .StrokeDescription(
                                                                        path2, 0, 80))
                                                        .build(), null, null);
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }
                                }, 100);
                    }
                    @Override
                    public void onCancelled(
                            GestureDescription g) {}
                }, null);
    }



    public boolean closeAd() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return false;

        // Common close button labels
        String[] closeLabels = {
                "Close", "close", "✕", "✗", "×",
                "X", "CLOSE", "Skip", "skip",
                "Dismiss", "dismiss", "Cancel",
                "Close ad", "Skip ad", "Skip Ad"
        };

        for (String label : closeLabels) {
            if (findByDescAndClick(root, label))
                return true;
        }

        // Try finding small button in corners
        // Ads usually have close button at top-right
        DisplayMetrics dm =
                getResources().getDisplayMetrics();

        List<ScreenElement> elements =
                getScreenElements();
        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            // Small button at top corners
            int w = el.bounds.width();
            int h = el.bounds.height();
            if (w < 100 && h < 100
                    && el.bounds.top < dm.heightPixels * 0.3f
                    && (el.bounds.right > dm.widthPixels * 0.7f
                    || el.bounds.left < dm.widthPixels * 0.3f)) {
                tapAtPosition(
                        el.bounds.centerX(),
                        el.bounds.centerY());
                return true;
            }
        }
        return false;
    }


    // Get current screen as bitmap
    public android.graphics.Bitmap captureScreen() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                // Use AccessibilityService screenshot
                // Not available via accessibility directly
                // Use alternative: read screen elements
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    // Get screen content as structured text
// for AI to understand
    public String getScreenDescription() {
        List<ScreenElement> elements = getScreenElements();
        StringBuilder sb = new StringBuilder();
        sb.append("Screen elements:\n");
        for (ScreenElement el : elements) {
            if (el.text != null && !el.text.isEmpty()) {
                sb.append("TEXT: \"").append(el.text)
                        .append("\" at (")
                        .append(el.bounds.centerX()).append(",")
                        .append(el.bounds.centerY())
                        .append(")")
                        .append(el.clickable ? " [clickable]" : "")
                        .append("\n");
            }
            if (el.description != null
                    && !el.description.isEmpty()) {
                sb.append("ICON: \"")
                        .append(el.description)
                        .append("\" at (")
                        .append(el.bounds.centerX()).append(",")
                        .append(el.bounds.centerY())
                        .append(")")
                        .append(el.clickable ? " [clickable]" : "")
                        .append("\n");
            }
        }
        return sb.toString();
    }
    // Open comments — finds comment icon by position
    public void instagramOpenComments() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;

        if (findByDescAndClick(root, "Comment")) return;
        if (findByDescAndClick(root, "comment")) return;
        if (findByDescAndClick(root, "Comments")) return;

        // After clicking, wait for comment box
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        tapAtPosition(dm.widthPixels * 0.88f,
                dm.heightPixels * 0.65f);

        // Auto-focus comment input after opening
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {
                    AccessibilityNodeInfo r =
                            getRootInActiveWindow();
                    if (r != null) {
                        AccessibilityNodeInfo ed =
                                findEditableNode(r);
                        if (ed != null)
                            ed.performAction(
                                    AccessibilityNodeInfo
                                            .ACTION_CLICK);
                    }
                }, 1000);
    }

    // Click Instagram nav items by position
    public void instagramClickHome() {
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        // Home is first icon in bottom nav
        tapAtPosition(dm.widthPixels * 0.1f,
                dm.heightPixels * 0.95f);
    }

    public void instagramClickReels() {
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        // Reels is third icon in bottom nav
        tapAtPosition(dm.widthPixels * 0.5f,
                dm.heightPixels * 0.95f);
    }

    public void instagramClickMessages() {
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        // Messages is 4th icon in bottom nav
        tapAtPosition(dm.widthPixels * 0.75f,
                dm.heightPixels * 0.95f);
    }

    public void instagramClickProfile() {
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        // Profile is last icon in bottom nav
        tapAtPosition(dm.widthPixels * 0.9f,
                dm.heightPixels * 0.95f);
    }

    // Auto-scroll Instagram reels
    private static final long AUTO_SCROLL_INTERVAL
            = 15000; // 15 seconds per reel

    public void startAutoScroll() {
        autoScrollActive = true;
        autoScrollHandler = new Handler(
                Looper.getMainLooper());
        autoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                if (!autoScrollActive) return;
                instagramNextReel();
                autoScrollHandler.postDelayed(
                        this, AUTO_SCROLL_INTERVAL);
            }
        };
        autoScrollHandler.postDelayed(
                autoScrollRunnable, AUTO_SCROLL_INTERVAL);
        Log.d(TAG, "Auto-scroll started ✅");
    }

    public void stopAutoScroll() {
        autoScrollActive = false;
        if (autoScrollHandler != null
                && autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(
                    autoScrollRunnable);
        }
        Log.d(TAG, "Auto-scroll stopped");
    }

    private void resetAutoScrollTimer() {
        if (autoScrollActive && autoScrollHandler != null) {
            autoScrollHandler.removeCallbacks(
                    autoScrollRunnable);
            autoScrollHandler.postDelayed(
                    autoScrollRunnable, AUTO_SCROLL_INTERVAL);
        }
    }

    // ── WHATSAPP FEATURES ────────────────────────────────

    public void whatsappOpenStatus() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;
        if (findByDescAndClick(root, "Status")) return;
        if (findByDescAndClick(root, "Updates")) return;
        // Try position — Updates tab
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        tapAtPosition(dm.widthPixels * 0.5f,
                dm.heightPixels * 0.07f);
    }

    public void whatsappPlayAllStatus() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;
        List<ScreenElement> elements = getScreenElements();
        for (ScreenElement el : elements) {
            if (el.clickable && el.bounds.top > 200) {
                tapAtPosition(el.bounds.centerX(),
                        el.bounds.centerY());
                return;
            }
        }
    }

    // Hold mic for voice message
    public void whatsappStartVoiceMessage() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;

        // Find mic button
        ScreenElement micEl = null;
        List<ScreenElement> elements = getScreenElements();
        for (ScreenElement el : elements) {
            if (el.description != null) {
                String d = el.description.toLowerCase();
                if (d.contains("voice")
                        || d.contains("mic")
                        || d.contains("audio")
                        || d.contains("record")) {
                    micEl = el;
                    break;
                }
            }
        }

        if (micEl != null) {
            voiceMicX = micEl.bounds.centerX();
            voiceMicY = micEl.bounds.centerY();
        } else {
            // Mic is usually bottom right of chat
            DisplayMetrics dm =
                    getResources().getDisplayMetrics();
            voiceMicX = dm.widthPixels * 0.92f;
            voiceMicY = dm.heightPixels * 0.92f;
        }

        // Long press to hold mic
        holdingVoiceMic = true;
        Path path = new Path();
        path.moveTo(voiceMicX, voiceMicY);

        try {
            // Hold for 10 seconds max
            GestureDescription gesture =
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(
                                            path, 0, 10000))
                            .build();
            dispatchGesture(gesture, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Release mic to send
    public void whatsappSendVoiceMessage() {
        holdingVoiceMic = false;
        // Cancel current gesture by dispatching empty
        try {
            Path path = new Path();
            path.moveTo(voiceMicX, voiceMicY);
            // Short tap to release
            GestureDescription gesture =
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(
                                            path, 0, 50))
                            .build();
            dispatchGesture(gesture, null, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── SMART KEYBOARD ENTER ─────────────────────────────

    public void pressKeyboardEnter() {

        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            // Try Gboard IME action button
            String[] keyboardIds = {
                    "com.google.android.inputmethod.latin"
                            + ":id/ime_action_button",
                    "com.google.android.inputmethod.latin"
                            + ":id/key_pos_ime_action",
                    "com.samsung.android.honeyboard"
                            + ":id/btn_function_done"
            };
            for (String resId : keyboardIds) {
                List<AccessibilityNodeInfo> buttons =
                        root.findAccessibilityNodeInfosByViewId(
                                resId);
                for (AccessibilityNodeInfo node : buttons) {
                    if (node != null && node.isClickable()) {
                        node.performAction(
                                AccessibilityNodeInfo
                                        .ACTION_CLICK);
                        return;
                    }
                }
            }

            // Try finding by enter/search symbols
            String[] enterSymbols = {
                    "➤", "➜", "↵", "⏎", "→", "↗",
                    "▶", "➡", "⬆", "↑",
                    "Search", "Go", "Done", "Send",
                    "Next", "Enter", "OK", "Ok"
            };
            for (String sym : enterSymbols) {
                if (findByDescAndClick(root, sym)) return;
            }

            // Try searching emoji symbols
            String[] searchSymbols = {
                    "🔍", "⌕", "Search", "search"
            };
            // Only for search action
            AccessibilityNodeInfo focused =
                    root.findFocus(
                            AccessibilityNodeInfo.FOCUS_INPUT);
            if (focused != null)
                focused.performAction(16908313);
        }

        // Final fallback — tap bottom-right keyboard corner
        DisplayMetrics dm =
                getResources().getDisplayMetrics();
        tapAtPosition(
                dm.widthPixels * 0.93f,
                dm.heightPixels * 0.915f);
    }

    // Separate search icon click method:
    public boolean clickSearchIcon() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return false;
        String[] searchSyms = {
                "🔍", "⌕", "Search", "search",
                "Find", "find"
        };
        for (String s : searchSyms) {
            if (findByDescAndClick(root, s)) return true;
        }
        return false;
    }

    // ── APPEND TEXT (does NOT replace) ───────────────────

    public void appendText(String text) {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;

        // Try focused input first
        AccessibilityNodeInfo node =
                root.findFocus(
                        AccessibilityNodeInfo.FOCUS_INPUT);
        if (node == null)
            node = findEditableNode(root);

        if (node == null) {
            // Tap center to try focusing
            DisplayMetrics dm =
                    getResources().getDisplayMetrics();
            tapAtPosition(dm.widthPixels / 2f,
                    dm.heightPixels * 0.9f);
            try { Thread.sleep(400); }
            catch (Exception ignored) {}
            root = getRootInActiveWindow();
            if (root != null)
                node = findEditableNode(root);
        }

        if (node != null) {
            node.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK);
            try { Thread.sleep(100); }
            catch (Exception ignored) {}

            // Get current text
            CharSequence existing = node.getText();
            String current = (existing != null
                    && existing.length() > 0)
                    ? existing.toString() : "";

            String newText = current.isEmpty()
                    ? text : current + " " + text;

            Bundle args = new Bundle();
            args.putCharSequence(
                    AccessibilityNodeInfo
                            .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                    newText);
            node.performAction(
                    AccessibilityNodeInfo.ACTION_SET_TEXT,
                    args);
        }
    }

    // Type text (replaces current)
    public void typeText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        AccessibilityNodeInfo focused =
                root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused == null) focused = findEditableNode(root);
        if (focused != null) {
            focused.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            // Select all existing text first
            Bundle selArgs = new Bundle();
            selArgs.putInt(AccessibilityNodeInfo
                    .ACTION_ARGUMENT_SELECTION_START_INT, 0);
            int len = focused.getText() != null
                    ? focused.getText().length() : 0;
            selArgs.putInt(AccessibilityNodeInfo
                    .ACTION_ARGUMENT_SELECTION_END_INT, len);
            focused.performAction(
                    AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs);
            // Now set text (replaces selection)
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo
                    .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            focused.performAction(
                    AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        }
    }

    // ── SEARCH BAR HANDLER ───────────────────────────────

    public boolean findSearchBarAndType(String query) {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return false;

        // Focused input
        AccessibilityNodeInfo focused =
                root.findFocus(
                        AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused != null && focused.isEditable()) {
            typeIntoNode(focused, query);
            // Press enter after typing
            new Handler(Looper.getMainLooper())
                    .postDelayed(
                            this::pressKeyboardEnter, 400);
            return true;
        }

        // Any editable field
        AccessibilityNodeInfo editable =
                findEditableNode(root);
        if (editable != null) {
            editable.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK);
            try { Thread.sleep(200); }
            catch (Exception ignored) {}
            typeIntoNode(editable, query);
            new Handler(Looper.getMainLooper())
                    .postDelayed(
                            this::pressKeyboardEnter, 400);
            return true;
        }

        // Click search icon first
        if (findByDescAndClick(root, "Search")
                || findByDescAndClick(root, "search")) {
            try { Thread.sleep(600); }
            catch (Exception ignored) {}
            root = getRootInActiveWindow();
            if (root != null) {
                editable = findEditableNode(root);
                if (editable != null) {
                    typeIntoNode(editable, query);
                    new Handler(Looper.getMainLooper())
                            .postDelayed(
                                    this::pressKeyboardEnter,
                                    400);
                    return true;
                }
            }
        }
        return false;
    }

    private void typeIntoNode(
            AccessibilityNodeInfo node, String text) {
        node.performAction(
                AccessibilityNodeInfo.ACTION_CLICK);
        Bundle args = new Bundle();
        args.putCharSequence(
                AccessibilityNodeInfo
                        .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text);
        node.performAction(
                AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    // ── FIND AND TAP ─────────────────────────────────────

    public boolean findAndTap(String label) {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return false;

        String targetLower = label.toLowerCase().trim();

        // 1. Try exact text search (case-insensitive)
        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByText(label);
        for (AccessibilityNodeInfo n : nodes) {
            if (performClickOnNode(n)) return true;
        }

        // 2. Try description search
        if (findByDescAndClick(root, label)) return true;

        // 3. Try ALL elements — partial match
        List<ScreenElement> elements = getScreenElements();
        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            String t = el.text != null
                    ? el.text.toLowerCase() : "";
            String d = el.description != null
                    ? el.description.toLowerCase() : "";
            if (t.contains(targetLower)
                    || d.contains(targetLower)) {
                tapAtPosition(
                        el.bounds.centerX(),
                        el.bounds.centerY());
                return true;
            }
        }

        // 4. Try non-clickable elements whose parent is clickable
        for (ScreenElement el : elements) {
            String t = el.text != null
                    ? el.text.toLowerCase() : "";
            String d = el.description != null
                    ? el.description.toLowerCase() : "";
            if (t.contains(targetLower)
                    || d.contains(targetLower)) {
                tapAtPosition(
                        el.bounds.centerX(),
                        el.bounds.centerY());
                return true;
            }
        }
        return false;
    }


    // SCROLL DOWN = content moves down = finger swipes UP
    public void scrollDown() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (scrollNode(root,
                    AccessibilityNodeInfo
                            .ACTION_SCROLL_FORWARD))
                return;
        }
        // Finger goes from bottom to top
        doSwipe(0.5f, 0.75f, 0.5f, 0.25f, 400);
    }

    // SCROLL UP = content moves up = finger swipes DOWN
    public void scrollUp() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root != null) {
            if (scrollNode(root,
                    AccessibilityNodeInfo
                            .ACTION_SCROLL_BACKWARD))
                return;
        }
        // Finger goes from top to bottom
        doSwipe(0.5f, 0.25f, 0.5f, 0.75f, 400);
    }

    // SWIPE UP = finger moves up (for reels/stories)
    public void swipeUp() {
        doSwipe(0.5f, 0.75f, 0.5f, 0.25f, 350);
    }

    // SWIPE DOWN = finger moves down
    public void swipeDown() {
        doSwipe(0.5f, 0.25f, 0.5f, 0.75f, 350);
    }

    // SWIPE LEFT = finger moves left
    public void swipeLeft() {
        doSwipe(0.85f, 0.5f, 0.15f, 0.5f, 300);
    }

    public void swipeRight() {
        doSwipe(0.15f, 0.5f, 0.85f, 0.5f, 300);
    }

    // Central gesture method
    private void doSwipe(float fromX, float fromY,
                         float toX, float toY, long duration) {
        try {
            DisplayMetrics dm =
                    getResources().getDisplayMetrics();
            Path p = new Path();
            p.moveTo(dm.widthPixels * fromX,
                    dm.heightPixels * fromY);
            p.lineTo(dm.widthPixels * toX,
                    dm.heightPixels * toY);
            dispatchGesture(
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(
                                            p, 0, duration))
                            .build(), null, null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private boolean scrollNode(AccessibilityNodeInfo node,
                               int action) {
        if (node == null) return false;
        if (node.isScrollable()) {
            node.performAction(action);
            return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo c = node.getChild(i);
            if (c != null && scrollNode(c, action))
                return true;
        }
        return false;
    }
    public boolean clickByAnalysis(String whatToClick) {
        List<ScreenElement> elements =
                getScreenElements();
        String target = whatToClick.toLowerCase();
        ScreenElement best = null;
        int bestScore = 0;
        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            int score = 0;
            if (el.text != null) {
                String t = el.text.toLowerCase();
                if (t.equals(target)) score = 100;
                else if (t.contains(target)) score = 80;
                else if (target.contains(t)
                        && t.length() > 2) score = 60;
            }
            if (el.description != null) {
                String d = el.description.toLowerCase();
                if (d.equals(target)) score = 90;
                else if (d.contains(target)) score = 70;
            }
            if (score > bestScore) {
                bestScore = score;
                best = el;
            }
        }
        if (best != null) {
            tapAtPosition(best.bounds.centerX(),
                    best.bounds.centerY());
            return true;
        }
        return false;
    }

    private boolean performClickOnNode(
            AccessibilityNodeInfo node) {
        if (node == null) return false;
        if (node.isClickable()) {
            node.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK);
            return true;
        }
        AccessibilityNodeInfo p = node.getParent();
        if (p != null && p.isClickable()) {
            p.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK);
            return true;
        }
        return false;
    }

    private boolean findByDescAndClick(
            AccessibilityNodeInfo node, String desc) {
        if (node == null) return false;
        try {
            CharSequence cd =
                    node.getContentDescription();
            if (cd != null && cd.toString().toLowerCase()
                    .contains(desc.toLowerCase())) {
                if (performClickOnNode(node)) return true;
            }
            CharSequence txt = node.getText();
            if (txt != null && txt.toString().toLowerCase()
                    .contains(desc.toLowerCase())) {
                if (performClickOnNode(node)) return true;
            }
        } catch (Exception ignored) {}
        for (int i = 0; i < node.getChildCount(); i++) {
            if (findByDescAndClick(
                    node.getChild(i), desc))
                return true;
        }
        return false;
    }

    // ── SMART TOGGLE (WiFi/BT/Data etc) ──────────────────

    public boolean smartToggle(String featureName) {
        performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {
                    AccessibilityNodeInfo root =
                            getRootInActiveWindow();
                    if (root == null) return;
                    String[] variants =
                            getFeatureVariants(featureName);
                    for (String v : variants) {
                        if (findByDescAndClick(root, v)) {
                            Log.d(TAG, "Toggled: " + v);
                            // Close quick settings
                            new Handler(Looper.getMainLooper())
                                    .postDelayed(() ->
                                                    performGlobalAction(
                                                            GLOBAL_ACTION_BACK),
                                            500);
                            return;
                        }
                    }
                }, 900);
        return true;
    }

    private String[] getFeatureVariants(String feature) {
        switch (feature.toLowerCase()) {
            case "wifi":
                return new String[]{
                        "Wi-Fi", "wifi", "WiFi",
                        "Wireless", "Internet"};
            case "bluetooth":
                return new String[]{
                        "Bluetooth", "bluetooth", "BT"};
            case "data":
                return new String[]{
                        "Mobile data", "Data", "data",
                        "Cellular", "4G", "5G", "LTE",
                        "Internet"};
            case "flashlight":
                return new String[]{
                        "Flashlight", "flashlight",
                        "Torch", "torch", "Flash"};
            case "dnd":
                return new String[]{
                        "Do not disturb", "DND", "dnd",
                        "Silent", "Priority only"};
            case "rotation":
                return new String[]{
                        "Auto rotate", "Rotation",
                        "rotation"};
            default:
                return new String[]{feature};
        }
    }

    // ── BACKSPACE / SELECT ALL ────────────────────────────

    public void pressBackspace() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;
        AccessibilityNodeInfo focused =
                root.findFocus(
                        AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused == null)
            focused = findEditableNode(root);
        if (focused != null) {
            CharSequence text = focused.getText();
            if (text != null && text.length() > 0) {
                Bundle args = new Bundle();
                args.putCharSequence(
                        AccessibilityNodeInfo
                                .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        text.toString()
                                .substring(0, text.length() - 1));
                focused.performAction(
                        AccessibilityNodeInfo
                                .ACTION_SET_TEXT, args);
            }
        }
    }

    public void pressBackword() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;
        AccessibilityNodeInfo focused =
                root.findFocus(
                        AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused == null)
            focused = findEditableNode(root);
        if (focused != null) {
            CharSequence text = focused.getText();
            if (text != null && text.length() > 0) {
                String s = text.toString()
                        .replaceAll("\\s+$", "");
                int ls = s.lastIndexOf(' ');
                String newText = ls >= 0
                        ? s.substring(0, ls) : "";
                Bundle args = new Bundle();
                args.putCharSequence(
                        AccessibilityNodeInfo
                                .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        newText);
                focused.performAction(
                        AccessibilityNodeInfo
                                .ACTION_SET_TEXT, args);
            }
        }
    }

    public void selectAll() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        if (root == null) return;

        AccessibilityNodeInfo node =
                root.findFocus(
                        AccessibilityNodeInfo.FOCUS_INPUT);
        if (node == null)
            node = findEditableNode(root);

        if (node != null) {
            node.performAction(
                    AccessibilityNodeInfo.ACTION_CLICK);
            try { Thread.sleep(100); }
            catch (Exception ignored) {}

            CharSequence txt = node.getText();
            int len = txt != null ? txt.length() : 0;
            if (len > 0) {
                Bundle args = new Bundle();
                args.putInt(AccessibilityNodeInfo
                        .ACTION_ARGUMENT_SELECTION_START_INT, 0);
                args.putInt(AccessibilityNodeInfo
                        .ACTION_ARGUMENT_SELECTION_END_INT, len);
                boolean ok = node.performAction(
                        AccessibilityNodeInfo
                                .ACTION_SET_SELECTION, args);
                if (!ok) {
                    // Fallback: long click triggers select all
                    node.performAction(
                            AccessibilityNodeInfo
                                    .ACTION_LONG_CLICK);
                }
            }
        }
    }

    private AccessibilityNodeInfo findEditableNode(
            AccessibilityNodeInfo node) {
        if (node == null) return null;
        if (node.isEditable()) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo f =
                    findEditableNode(node.getChild(i));
            if (f != null) return f;
        }
        return null;
    }

    // ── SCREEN ELEMENTS ──────────────────────────────────

    public static class ScreenElement {
        public String text;
        public String description;
        public boolean clickable;
        public Rect bounds = new Rect();
        public String type;

        @Override
        public String toString() {
            return (text != null ? text : "")
                    + (description != null
                    ? " (" + description + ")" : "")
                    + (clickable ? " [tap]" : "");
        }
    }

    public List<ScreenElement> getScreenElements() {
        AccessibilityNodeInfo root =
                getRootInActiveWindow();
        List<ScreenElement> list = new ArrayList<>();
        if (root == null) return list;
        collectElements(root, list);
        return list;
    }

    private void collectElements(
            AccessibilityNodeInfo node,
            List<ScreenElement> list) {
        if (node == null) return;
        if (node.getText() != null
                || node.getContentDescription() != null
                || node.isClickable()) {
            ScreenElement el = new ScreenElement();
            el.text = node.getText() != null
                    ? node.getText().toString() : null;
            el.description =
                    node.getContentDescription() != null
                            ? node.getContentDescription()
                            .toString() : null;
            el.clickable = node.isClickable();
            node.getBoundsInScreen(el.bounds);
            el.type = node.getClassName() != null
                    ? node.getClassName().toString()
                    .replaceAll(".*\\.", "") : "View";
            if (el.text != null
                    || el.description != null)
                list.add(el);
        }
        for (int i = 0; i < node.getChildCount(); i++)
            collectElements(node.getChild(i), list);
    }

    // ── ACCURATE TAP ─────────────────────────────────────

    public void tapAtPosition(float x, float y) {
        if (instance == null) return;
        try {
            DisplayMetrics dm =
                    getResources().getDisplayMetrics();
            final float fx = Math.max(5,
                    Math.min(x, dm.widthPixels - 5));
            final float fy = Math.max(5,
                    Math.min(y, dm.heightPixels - 5));
            Path path = new Path();
            path.moveTo(fx, fy);
            GestureDescription gesture =
                    new GestureDescription.Builder()
                            .addStroke(
                                    new GestureDescription
                                            .StrokeDescription(
                                            path, 0, 100))
                            .build();
            dispatchGesture(gesture,
                    new GestureResultCallback() {
                        @Override
                        public void onCompleted(
                                GestureDescription g) {
                            Log.d(TAG, "Tap ✅ "
                                    + fx + "," + fy);
                        }
                        @Override
                        public void onCancelled(
                                GestureDescription g) {
                            Log.w(TAG, "Tap cancelled");
                        }
                    }, null);
        } catch (Exception e) {
            Log.e(TAG, "Tap: " + e.getMessage());
        }
    }

    // ── SWIPE GESTURES ───────────────────────────────────


    // ── VOLUME ───────────────────────────────────────────

    public void volumeUp() {
        try {
            AudioManager am = (AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null)
                am.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void volumeDown() {
        try {
            AudioManager am = (AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null)
                am.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void openWifiSettings() {
        try {
            Intent i = new Intent(
                    Settings.ACTION_WIFI_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void openBluetoothSettings() {
        try {
            Intent i = new Intent(
                    Settings.ACTION_BLUETOOTH_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ── 1. SWIPE RIGHT (new) ─────────────────────────────────

    // ── 2. CLICK BY COLOR (new) ──────────────────────────────
// Usage: clickByColor("red") / clickByColor("green") etc.

    public boolean clickByColor(String colorName) {
        List<ScreenElement> elements = getScreenElements();
        String[] hints = getColorHints(colorName);

        for (ScreenElement el : elements) {
            if (!el.clickable) continue;
            if (el.description != null) {
                String d = el.description.toLowerCase();
                for (String h : hints) {
                    if (d.contains(h)) {
                        tapAtPosition(el.bounds.centerX(),
                                el.bounds.centerY());
                        return true;
                    }
                }
            }
            if (el.text != null) {
                String t = el.text.toLowerCase();
                for (String h : hints) {
                    if (t.contains(h)) {
                        tapAtPosition(el.bounds.centerX(),
                                el.bounds.centerY());
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private String[] getColorHints(String color) {
        switch (color.toLowerCase().trim()) {
            case "red": return new String[]{
                    "red", "cancel", "decline", "delete",
                    "remove", "stop", "reject"};
            case "green": return new String[]{
                    "green", "confirm", "accept", "ok",
                    "yes", "allow", "save", "done"};
            case "blue": return new String[]{
                    "blue", "primary", "send", "submit"};
            case "yellow": return new String[]{
                    "yellow", "warning", "caution"};
            case "white": return new String[]{"white", "light"};
            case "black": return new String[]{"black", "dark"};
            default: return new String[]{color};
        }
    }


// ── 3. CLICK THREE DOTS / MORE OPTIONS (new) ─────────────

    public boolean clickThreeDots() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;

        String[] labels = {
                "More options", "more options",
                "More", "more", "Menu", "menu",
                "Options", "options", "⋮", "...",
                "overflow", "Overflow"
        };
        for (String l : labels) {
            if (findByDescAndClick(root, l)) return true;
        }

        // Try common view IDs
        String[] ids = {
                "android:id/overflow_icon",
                "com.android.systemui:id/overflow_icon"
        };
        for (String id : ids) {
            List<AccessibilityNodeInfo> nodes =
                    root.findAccessibilityNodeInfosByViewId(id);
            for (AccessibilityNodeInfo n : nodes) {
                if (n != null && n.isClickable()) {
                    n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return true;
                }
            }
        }

        // Last resort: tap top-right corner
        DisplayMetrics dm = getResources().getDisplayMetrics();
        tapAtPosition(dm.widthPixels * 0.95f,
                dm.heightPixels * 0.05f);
        return true;
    }


// ── 4. TYPE WITH CLIPBOARD FALLBACK (new) ────────────────
// Smarter typing — works in Chrome, number-only fields etc.
// Replace your existing typeIntoNode() calls with this,
// OR just add this alongside and use where needed.

    private void typeIntoNodeWithActions(
            AccessibilityNodeInfo node, String text) {
        node.performAction(AccessibilityNodeInfo.ACTION_CLICK);

        Bundle args = new Bundle();
        args.putCharSequence(
                AccessibilityNodeInfo
                        .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text);
        boolean result = node.performAction(
                AccessibilityNodeInfo.ACTION_SET_TEXT, args);

        if (!result) {
            // Fallback: paste via clipboard
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager)
                            getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(
                        android.content.ClipData
                                .newPlainText("", text));
                node.performAction(
                        AccessibilityNodeInfo.ACTION_PASTE);
            }
        }
    }


// ── 5. FIND AND CLICK SEARCH EMOJI (new) ─────────────────
// Looks for 🔍 ⌕ icons before trying other search methods

    private boolean findAndClickSearchEmoji(
            AccessibilityNodeInfo root) {
        return findByDescAndClick(root, "Search")
                || findByDescAndClick(root, "search")
                || findByDescAndClick(root, "🔍")
                || findByDescAndClick(root, "⌕")
                || findByDescAndClick(root, "Find");
    }


}
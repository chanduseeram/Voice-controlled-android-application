package com.example.voicecontrolledandroidapplication.commands;

import java.util.*;

public class CommandRegistry {

    public static class CommandInfo {
        public String action;
        public String description;
        public List<String> synonyms;
        public String example;

        CommandInfo(String action, String description,
                    String example, String... synonyms) {
            this.action      = action;
            this.description = description;
            this.example     = example;
            this.synonyms    = Arrays.asList(synonyms);
        }
    }

    private static final List<CommandInfo> ALL =
            new ArrayList<>();

    static {
        // ── NAVIGATION ───────────────────────────────────
        ALL.add(new CommandInfo("BACK",
                "Go to previous screen", "go back",
                "go back", "back", "return",
                "navigate back", "press back"));

        ALL.add(new CommandInfo("HOME",
                "Go to home screen", "go home",
                "go home", "home screen",
                "main screen", "press home",
                "home button"));

        ALL.add(new CommandInfo("SHOW_LABELS",
                "Show numbered labels on every tappable item",
                "show labels",
                "show labels", "show label", "labels on"));

        ALL.add(new CommandInfo("HIDE_LABELS",
                "Hide the numbered labels", "hide labels",
                "hide labels", "hide label",
                "clear labels", "labels off"));

        ALL.add(new CommandInfo("TUTORIAL",
                "Open the full command tutorial", "tutorial",
                "tutorial", "show tutorial", "open tutorial",
                "start tutorial", "teach me"));

        ALL.add(new CommandInfo("HELP",
                "Open the tutorial to learn what you can say",
                "help",
                "help", "i need help", "how do i use this",
                "what can i say", "show help"));

        ALL.add(new CommandInfo("ASK_AI",
                "Open the AI chatbot to ask app questions",
                "ask ai",
                "ask ai", "chat with ai", "open chatbot",
                "ai chat", "talk to ai", "open assistant"));

        ALL.add(new CommandInfo("READ_SCREEN",
                "Reads everything visible on screen out loud",
                "read screen",
                "read screen", "read this screen", "read the screen"));

        ALL.add(new CommandInfo("WHERE_AM_I",
                "Announces which app/screen you're currently in",
                "where am i",
                "where am i", "what screen is this", "what app is this"));

        ALL.add(new CommandInfo("UNDO",
                "Goes back a screen — reverses most navigation actions",
                "undo",
                "undo", "undo that", "go back to before that"));

        ALL.add(new CommandInfo("REPEAT",
                "Repeats your last spoken command",
                "repeat",
                "repeat", "repeat that", "do that again",
                "say that again"));

        ALL.add(new CommandInfo("START_DICTATION",
                "Types everything you say into the focused field "
                        + "until you say \"stop typing\"",
                "start dictation",
                "start dictation", "begin dictation",
                "start typing mode"));

        ALL.add(new CommandInfo("STOP_DICTATION",
                "Ends continuous dictation mode",
                "stop typing",
                "stop typing", "stop dictation", "end dictation"));

        ALL.add(new CommandInfo("REMIND_ME",
                "Sets a reminder notification",
                "remind me to check the oven in 10 minutes",
                "remind me to ___ in ___ minutes",
                "remind me to ___ in ___ hours"));

        ALL.add(new CommandInfo("SEARCH_HISTORY",
                "Voice-searches your command history",
                "search history for wifi",
                "search history for ___"));

        ALL.add(new CommandInfo("EMERGENCY",
                "Calls (and texts, if permitted) your saved emergency "
                        + "contact — set the number in Shortcut settings",
                "call emergency contact",
                "call emergency contact", "emergency",
                "help me", "call for help"));

        ALL.add(new CommandInfo("CREATE_ALIAS",
                "Creates a custom shortcut phrase for any command",
                "create alias my banking app for open sbi bank",
                "create alias ___ for ___"));

        ALL.add(new CommandInfo("REMOVE_ALIAS",
                "Deletes a previously created alias",
                "remove alias my banking app",
                "remove alias ___"));

        ALL.add(new CommandInfo("RECENTS",
                "Show recent apps", "show recent apps",
                "recent apps", "recents",
                "app switcher", "switch apps",
                "show recents", "recent applications"));

        ALL.add(new CommandInfo("NOTIFICATIONS",
                "Open notifications", "open notifications",
                "notifications", "open notifications",
                "show notifications",
                "notification bar", "notification panel",
                "check notifications", "alerts",
                "pull down notifications"));

        // ── SCROLL (separate from SWIPE) ─────────────────
        ALL.add(new CommandInfo("SCROLL_DOWN",
                "Scroll page down", "scroll down",
                "scroll down", "go down", "move down",
                "page down", "show more"));

        ALL.add(new CommandInfo("SCROLL_UP",
                "Scroll page up", "scroll up",
                "scroll up", "go up", "move up",
                "page up"));

        // ── SWIPE (separate from SCROLL) ─────────────────
        ALL.add(new CommandInfo("SWIPE_LEFT",
                "Swipe left", "swipe left",
                "swipe left", "slide left",
                "move left", "go left"));

        ALL.add(new CommandInfo("SWIPE_RIGHT",
                "Swipe right", "swipe right",
                "swipe right", "slide right",
                "move right", "go right"));

        ALL.add(new CommandInfo("SWIPE_UP",
                "Swipe up", "swipe up",
                "swipe up", "slide up",
                "flick up"));

        ALL.add(new CommandInfo("SWIPE_DOWN",
                "Swipe down", "swipe down",
                "swipe down", "slide down",
                "flick down", "pull down"));

        // ── GRID ─────────────────────────────────────────
        ALL.add(new CommandInfo("GRID_ON",
                "Show number grid overlay", "show grid",
                "show grid", "grid on", "open grid",
                "display grid", "show numbers",
                "number grid", "enable grid",
                "grid mode", "turn on grid",
                "so great", "show great", "so grid",
                "sure grid", "show greed",
                "grid please", "start grid"));

        ALL.add(new CommandInfo("GRID_OFF",
                "Hide number grid", "hide grid",
                "hide grid", "grid off", "close grid",
                "remove grid", "no grid", "stop grid",
                "disable grid", "turn off grid",
                "grid away", "grid stop"));

        ALL.add(new CommandInfo("GRID_TAP",
                "Tap a grid cell", "tap 15",
                "tap number", "click number",
                "press number", "touch number",
                "tap cell", "click cell"));

        // ── APP OPEN ─────────────────────────────────────
        ALL.add(new CommandInfo("OPEN",
                "Open any app", "open YouTube",
                "open", "launch", "start app",
                "load", "bring up", "navigate to"));

        // ── TEXT INPUT ───────────────────────────────────
        ALL.add(new CommandInfo("TYPE",
                "Type text", "type hello",
                "type", "write", "input",
                "type text", "write text"));

        ALL.add(new CommandInfo("CLICK",
                "Click element by name", "click Settings",
                "click on", "tap on", "click",
                "tap", "select", "choose"));

        ALL.add(new CommandInfo("BACKSPACE",
                "Delete one character", "backspace",
                "backspace", "back space",
                "delete", "erase", "delete character",
                "remove character"));

        ALL.add(new CommandInfo("BACKWORD",
                "Delete one word", "back word",
                "backword", "back word",
                "delete word", "remove word",
                "erase word", "delete last word"));

        ALL.add(new CommandInfo("SELECT_ALL",
                "Select all text", "select all",
                "select all", "select everything",
                "highlight all", "select all text"));

        ALL.add(new CommandInfo("PRESS_ENTER",
                "Press Enter or Send", "press enter",
                "enter", "press enter", "press go",
                "press send", "press done",
                "press search", "press submit",
                "click enter", "click go",
                "click send", "click done",
                "click search button",
                "click search icon"));

        ALL.add(new CommandInfo("APPEND",
                "Add text to existing", "append hello",
                "append", "continue type",
                "add text", "add more text",
                "type more", "continue writing"));

        ALL.add(new CommandInfo("SEND_MESSAGE",
                "Send the message", "send",
                "send", "send message",
                "send it", "deliver message"));

        // ── VOLUME ───────────────────────────────────────
        ALL.add(new CommandInfo("VOLUME_UP",
                "Increase volume", "volume up",
                "volume up", "increase volume",
                "louder", "sound up", "raise volume"));

        ALL.add(new CommandInfo("VOLUME_DOWN",
                "Decrease volume", "volume down",
                "volume down", "decrease volume",
                "quieter", "sound down", "lower volume",
                "mute"));

        // ── DEVICE ───────────────────────────────────────
        ALL.add(new CommandInfo("SCREENSHOT",
                "Take screenshot", "take screenshot",
                "screenshot", "take screenshot",
                "capture screen", "snap screen",
                "screen capture"));

        ALL.add(new CommandInfo("LOCK",
                "Lock the phone", "lock phone",
                "lock", "lock phone", "lock screen",
                "screen off", "sleep phone"));

        ALL.add(new CommandInfo("POWER_MENU",
                "Open power menu", "open power menu",
                "power menu", "power off menu",
                "shutdown menu", "power options"));

        ALL.add(new CommandInfo("BRIGHTNESS_UP",
                "Increase brightness", "increase brightness",
                "brightness up", "increase brightness",
                "brighter", "more brightness",
                "screen brighter"));

        ALL.add(new CommandInfo("BRIGHTNESS_DOWN",
                "Decrease brightness", "decrease brightness",
                "brightness down", "decrease brightness",
                "dimmer", "less brightness",
                "screen dimmer", "dim screen"));

        // ── WIFI / BT / DATA ─────────────────────────────
        ALL.add(new CommandInfo("WIFI_ON",
                "Turn on WiFi", "turn on wifi",
                "turn on wifi", "wifi on",
                "enable wifi", "start wifi"));

        ALL.add(new CommandInfo("WIFI_OFF",
                "Turn off WiFi", "turn off wifi",
                "turn off wifi", "wifi off",
                "disable wifi", "stop wifi"));

        ALL.add(new CommandInfo("OPEN_WIFI",
                "Open WiFi settings", "open wifi settings",
                "open wifi settings", "wifi settings",
                "go to wifi"));

        ALL.add(new CommandInfo("BLUETOOTH_ON",
                "Turn on Bluetooth", "turn on bluetooth",
                "turn on bluetooth", "bluetooth on",
                "enable bluetooth"));

        ALL.add(new CommandInfo("BLUETOOTH_OFF",
                "Turn off Bluetooth", "turn off bluetooth",
                "turn off bluetooth", "bluetooth off",
                "disable bluetooth"));

        ALL.add(new CommandInfo("OPEN_BLUETOOTH",
                "Open Bluetooth settings",
                "open bluetooth settings",
                "open bluetooth settings",
                "bluetooth settings",
                "go to bluetooth"));

        ALL.add(new CommandInfo("DATA_ON",
                "Turn on mobile data", "turn on data",
                "turn on data", "data on",
                "enable data", "mobile data on"));

        ALL.add(new CommandInfo("DATA_OFF",
                "Turn off mobile data", "turn off data",
                "turn off data", "data off",
                "disable data", "mobile data off"));

        ALL.add(new CommandInfo("FLASHLIGHT_ON",
                "Turn on flashlight", "turn on flashlight",
                "turn on flashlight", "flashlight on",
                "torch on", "light on", "flash on"));

        ALL.add(new CommandInfo("FLASHLIGHT_OFF",
                "Turn off flashlight", "turn off flashlight",
                "turn off flashlight", "flashlight off",
                "torch off", "light off", "flash off"));

        ALL.add(new CommandInfo("HOTSPOT_ON",
                "Turn on hotspot", "turn on hotspot",
                "turn on hotspot", "hotspot on",
                "enable hotspot", "mobile hotspot on",
                "start hotspot", "personal hotspot on"));

        ALL.add(new CommandInfo("HOTSPOT_OFF",
                "Turn off hotspot", "turn off hotspot",
                "turn off hotspot", "hotspot off",
                "disable hotspot", "mobile hotspot off"));

        ALL.add(new CommandInfo("DND_ON",
                "Turn on Do Not Disturb", "do not disturb",
                "do not disturb", "dnd on",
                "silent mode", "quiet mode"));

        ALL.add(new CommandInfo("AIRPLANE_ON",
                "Turn on airplane mode",
                "airplane mode on",
                "airplane mode", "flight mode",
                "airplane mode on", "flight mode on"));

        // ── CALLS ────────────────────────────────────────
        ALL.add(new CommandInfo("CALL",
                "Make a phone call", "call John",
                "call", "phone", "dial", "ring",
                "make a call", "place a call"));

        ALL.add(new CommandInfo("ANSWER_CALL",
                "Answer incoming call", "answer call",
                "answer", "answer call",
                "receive call", "pick up",
                "attend call", "accept call"));

        ALL.add(new CommandInfo("DECLINE_CALL",
                "Decline incoming call", "decline call",
                "decline", "reject",
                "decline call", "reject call",
                "ignore call", "cancel call"));

        // ── MEDIA ────────────────────────────────────────
        ALL.add(new CommandInfo("PLAY_PAUSE",
                "Toggle play/pause", "play pause",
                "play pause", "toggle play"));

        ALL.add(new CommandInfo("MEDIA_PLAY",
                "Play music or video", "play music",
                "play music", "play song",
                "play video", "start music",
                "start song", "start video",
                "resume music", "resume song"));

        ALL.add(new CommandInfo("MEDIA_PAUSE",
                "Pause music or video", "pause music",
                "pause music", "pause song",
                "pause video", "stop music",
                "stop song", "stop audio"));

        ALL.add(new CommandInfo("MEDIA_NEXT",
                "Next song or video", "next song",
                "next song", "next track",
                "next video", "skip song",
                "skip track", "forward song"));

        ALL.add(new CommandInfo("MEDIA_PREV",
                "Previous song or video", "previous song",
                "previous song", "previous track",
                "previous video", "last song",
                "go back song"));

        // ── SCREEN RECORDING ─────────────────────────────
        ALL.add(new CommandInfo("START_RECORDING",
                "Start screen recording", "start recording",
                "start recording", "screen record",
                "start screen recording",
                "record screen", "recording start"));

        ALL.add(new CommandInfo("STOP_RECORDING",
                "Stop screen recording", "stop recording",
                "stop recording", "stop screen recording",
                "recording stop", "end recording"));

        ALL.add(new CommandInfo("PAUSE_RECORDING",
                "Pause screen recording", "pause recording",
                "pause recording", "recording pause"));

        // ── CAMERA ───────────────────────────────────────
        ALL.add(new CommandInfo("TAKE_PHOTO",
                "Take a photo", "take photo",
                "take photo", "click photo",
                "capture photo", "take picture",
                "click picture", "snap photo"));

        ALL.add(new CommandInfo("SWITCH_VIDEO_MODE",
                "Switch to video mode", "switch to video",
                "switch to video", "video mode",
                "open video mode", "camera video"));

        ALL.add(new CommandInfo("START_VIDEO",
                "Start video recording", "start video",
                "start video", "record video",
                "video record", "begin video"));

        ALL.add(new CommandInfo("STOP_VIDEO",
                "Stop video recording", "stop video",
                "stop video", "stop recording video",
                "video stop", "end video"));

        // ── YOUTUBE ──────────────────────────────────────
        ALL.add(new CommandInfo("PLAY_FIRST_VIDEO",
                "Play first video", "play first video",
                "play first video", "first video",
                "open first video", "play first",
                "click first video"));

        ALL.add(new CommandInfo("PLAY_SECOND_VIDEO",
                "Play second video", "play second video",
                "play second video", "second video",
                "open second video", "play second",
                "click second video"));

        ALL.add(new CommandInfo("PLAY_THIRD_VIDEO",
                "Play third video", "play third video",
                "play third video", "third video",
                "open third video", "play third",
                "click third video"));

        // ── INSTAGRAM ────────────────────────────────────
        ALL.add(new CommandInfo("INSTA_NEXT_REEL",
                "Next Instagram reel", "next reel",
                "next reel", "skip reel",
                "next instagram reel"));

        ALL.add(new CommandInfo("INSTA_PREV_REEL",
                "Previous Instagram reel", "previous reel",
                "previous reel", "prev reel",
                "go back reel", "last reel",
                "previous instagram reel"));

        ALL.add(new CommandInfo("INSTA_LIKE",
                "Like Instagram post or reel", "like this",
                "like", "like this", "like the reel",
                "like this post", "heart this",
                "double tap", "heart post"));

        ALL.add(new CommandInfo("INSTA_COMMENT",
                "Open Instagram comments", "open comments",
                "open comments", "comments",
                "view comments", "comment section",
                "show comments"));

        ALL.add(new CommandInfo("INSTA_SHARE",
                "Share Instagram post", "share this",
                "share", "share this", "share post",
                "share video"));

        ALL.add(new CommandInfo("INSTA_HOME",
                "Instagram home tab", "instagram home",
                "instagram home", "home feed",
                "insta home"));

        ALL.add(new CommandInfo("INSTA_REELS",
                "Instagram reels tab", "open reels",
                "open reels", "reels tab",
                "instagram reels"));

        ALL.add(new CommandInfo("INSTA_MESSAGES",
                "Instagram messages", "instagram messages",
                "instagram messages", "instagram dm",
                "direct messages"));

        ALL.add(new CommandInfo("INSTA_PROFILE",
                "Instagram profile tab", "my profile",
                "my profile", "instagram profile",
                "open profile", "profile tab"));

        ALL.add(new CommandInfo("INSTA_AUTO_SCROLL",
                "Auto-scroll Instagram reels",
                "auto scroll reels",
                "auto scroll", "auto scroll reels",
                "auto play reels", "automatic scroll",
                "continuous scroll"));

        ALL.add(new CommandInfo("STOP_AUTO_SCROLL",
                "Stop auto-scrolling", "stop auto scroll",
                "stop auto scroll", "stop automatic",
                "stop auto play", "manual scroll"));

        // ── WHATSAPP ─────────────────────────────────────
        ALL.add(new CommandInfo("WA_STATUS",
                "Open WhatsApp status", "whatsapp status",
                "whatsapp status", "open status",
                "status check", "view status"));

        ALL.add(new CommandInfo("WA_STATUS_PLAY",
                "Play all WhatsApp statuses",
                "play all status",
                "play all status", "play status",
                "watch status"));

        ALL.add(new CommandInfo("WA_VOICE_START",
                "Start WhatsApp voice message",
                "voice message",
                "voice message", "record voice",
                "voice note", "voice message start",
                "hold mic", "press mic"));

        ALL.add(new CommandInfo("WA_VOICE_SEND",
                "Send WhatsApp voice message",
                "send voice message",
                "send voice", "send voice message",
                "release mic", "stop voice recording"));

        ALL.add(new CommandInfo("VOICE_MESSAGE",
                "Record a voice message", "voice message",
                "voice note", "audio message",
                "send audio"));

        // ── AI / SCREEN ───────────────────────────────────
        ALL.add(new CommandInfo("ANALYZE_SCREEN",
                "AI reads the screen", "analyze screen",
                "analyze screen", "read screen",
                "what is on screen", "what do you see",
                "screen read", "read this screen",
                "describe screen"));

        // ── LONG PRESS ───────────────────────────────────
        ALL.add(new CommandInfo("LONG_PRESS",
                "Long press an element", "long press",
                "long press", "hold down",
                "press and hold", "long tap",
                "long click", "hold press"));

        // ── CLOSE AD ─────────────────────────────────────
        ALL.add(new CommandInfo("CLOSE_AD",
                "Close advertisement or popup", "close ad",
                "close ad", "skip ad",
                "dismiss ad", "close popup",
                "close advertisement",
                "close x", "close button",
                "skip advertisement"));

        // ── THREE DOTS ───────────────────────────────────
        ALL.add(new CommandInfo("THREE_DOTS",
                "Click three dots menu", "three dots",
                "three dots", "more options",
                "open menu", "click menu",
                "three dot menu", "overflow menu",
                "more menu"));

        // ── ENTER / PRESS ─────────────────────────────────
        ALL.add(new CommandInfo("PRESS_ENTER",
                "Press Enter or Go button", "press enter",
                "press enter", "go", "done",
                "submit", "press go", "press done",
                "search now", "click go button",
                "click enter button"));
    }

    public static List<CommandInfo> getAllCommands() {
        return ALL;
    }

    public static String matchCommand(String spokenText) {
        if (spokenText == null || spokenText.isEmpty())
            return "UNKNOWN:" + spokenText;

        String lower = spokenText.toLowerCase().trim();

        // Fix spaced letters "O K" → "OK"
        String fixed = lower
                .replaceAll("\\b([a-z]) ([a-z])\\b", "$1$2");
        fixed = fixed
                .replaceAll("\\b([a-z]) ([a-z])\\b", "$1$2");
        lower = fixed;

        // ── Tap + number = GRID_TAP ───────────────────────
        boolean hasTapWord =
                lower.contains("tap")
                        || lower.contains("click")
                        || lower.contains("press")
                        || lower.contains("touch")
                        || lower.contains("number")
                        || lower.contains("cell")
                        || lower.contains("select");
        if (hasTapWord) {
            String num = extractNumber(lower);
            if (num != null) return "GRID_TAP:" + num;
        }

        // ── Just a number alone = GRID_TAP ───────────────
        if (lower.matches("^\\d+$")) {
            String num = extractNumber(lower);
            if (num != null) return "GRID_TAP:" + num;
        }

        // ── Dot notation "22.3" ───────────────────────────
        if (lower.matches(".*\\d+\\.\\d+.*")) {
            java.util.regex.Matcher m =
                    java.util.regex.Pattern
                            .compile("(\\d{1,3})\\.(\\d)")
                            .matcher(lower);
            if (m.find()) {
                int main = Integer.parseInt(m.group(1));
                int sub  = Integer.parseInt(m.group(2));
                if (main >= 1 && main <= 170
                        && sub >= 1 && sub <= 9)
                    return "GRID_TAP:" + m.group(1)
                            + "." + m.group(2);
            }
        }

        // ── Grid expand "open 22" ─────────────────────────
        String[] expandWords = {
                "expand", "zoom", "sub",
                "inside", "enter cell", "go to cell"
        };
        for (String ew : expandWords) {
            if (lower.startsWith(ew + " ")) {
                String rest = lower.substring(
                        ew.length()).trim();
                String num = extractNumber(rest);
                if (num != null && !isNavigationWord(rest))
                    return "GRID_EXPAND:" + num;
            }
        }

        // ── OPEN app ─────────────────────────────────────
        String[] openWords = {
                "open", "launch", "start", "run",
                "go to", "take me to", "load",
                "bring up", "navigate to", "switch to"
        };
        for (String ow : openWords) {
            if (lower.startsWith(ow + " ")) {
                String app = lower.substring(
                        ow.length()).trim();
                if (!app.isEmpty()
                        && !isNavigationWord(app))
                    return "OPEN:" + app;
            }
        }

        // ── TYPE ─────────────────────────────────────────
        String[] typeWords = {
                "type", "write", "input"
        };
        for (String tw : typeWords) {
            if (lower.startsWith(tw + " ")) {
                String text = lower.substring(
                        tw.length()).trim();
                if (!text.isEmpty())
                    return "TYPE:" + text;
            }
        }

        // ── SEARCH ───────────────────────────────────────
        String[] searchWords = {
                "search for", "search", "find"
        };
        for (String sw : searchWords) {
            if (lower.startsWith(sw + " ")) {
                String query = lower.substring(
                        sw.length()).trim();
                if (!query.isEmpty())
                    return "SEARCH:" + query;
            }
        }

        // ── APPEND ───────────────────────────────────────
        String[] appendWords = {
                "append", "continue type", "add text",
                "add more text", "type more",
                "continue writing"
        };
        for (String aw : appendWords) {
            if (lower.startsWith(aw + " ")) {
                String text = lower.substring(
                        aw.length()).trim();
                if (!text.isEmpty())
                    return "APPEND:" + text;
            }
        }

        // ── CLICK element ────────────────────────────────
        String[] clickWords = {
                "click on", "click", "tap on", "press on",
                "touch on"
        };
        for (String cw : clickWords) {
            if (lower.startsWith(cw + " ")) {
                String el = lower.substring(
                        cw.length()).trim();
                if (!el.isEmpty()
                        && extractNumber(el) == null)
                    return "CLICK:" + el;
            }
        }

        // ── CALL ─────────────────────────────────────────
        if (lower.startsWith("call ")) {
            String name = lower.substring(5).trim();
            if (!name.isEmpty())
                return "CALL:" + name;
        }

        // ── LONG PRESS specific target ────────────────────
        if (lower.startsWith("long press ")) {
            String target = lower.substring(11).trim();
            if (!target.isEmpty())
                return "LONG_PRESS:" + target;
        }

        // ── Exact synonym match ───────────────────────────
        for (CommandInfo cmd : ALL) {
            if (skipSpecial(cmd.action)) continue;
            for (String syn : cmd.synonyms) {
                if (lower.equals(syn.toLowerCase()))
                    return cmd.action;
            }
        }

        // ── Contains synonym match ────────────────────────
        CommandInfo bestMatch = null;
        int bestScore = 0;
        for (CommandInfo cmd : ALL) {
            if (skipSpecial(cmd.action)) continue;
            for (String syn : cmd.synonyms) {
                String sl = syn.toLowerCase();
                if (lower.contains(sl)) {
                    int score = sl.length();
                    if (score > bestScore) {
                        bestScore = score;
                        bestMatch = cmd;
                    }
                }
            }
        }
        if (bestMatch != null) return bestMatch.action;

        return "UNKNOWN:" + spokenText;
    }

    private static boolean skipSpecial(String action) {
        return action.equals("GRID_TAP")
                || action.equals("OPEN")
                || action.equals("TYPE")
                || action.equals("SEARCH")
                || action.equals("APPEND")
                || action.equals("CLICK")
                || action.equals("CALL")
                || action.equals("LONG_PRESS");
    }

    private static boolean isNavigationWord(String s) {
        return s.equals("grid")
                || s.equals("notifications")
                || s.equals("wifi")
                || s.equals("bluetooth")
                || s.equals("settings")
                || s.equals("home")
                || s.equals("back")
                || s.equals("recents")
                || s.equals("reels")
                || s.equals("status");
    }

    public static List<String> getSuggestions(
            String spokenText) {
        if (spokenText == null) return new ArrayList<>();
        String lower = spokenText.toLowerCase();
        List<String> suggestions = new ArrayList<>();
        for (CommandInfo cmd : ALL) {
            for (String syn : cmd.synonyms) {
                if (isSimilar(lower, syn.toLowerCase())) {
                    suggestions.add("\"" + cmd.example
                            + "\" — " + cmd.description);
                    break;
                }
            }
            if (suggestions.size() >= 3) break;
        }
        return suggestions;
    }

    private static boolean isSimilar(String a, String b) {
        String[] aw = a.split("\\s+");
        String[] bw = b.split("\\s+");
        for (String x : aw) {
            if (x.length() < 3) continue;
            for (String y : bw) {
                if (y.length() < 3) continue;
                if (x.contains(y) || y.contains(x))
                    return true;
            }
        }
        return false;
    }

    public static int levenshtein(String a, String b) {
        int[][] dp =
                new int[a.length()+1][b.length()+1];
        for (int i = 0; i <= a.length(); i++)
            dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++)
            dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                dp[i][j] = a.charAt(i-1)
                        == b.charAt(j-1)
                        ? dp[i-1][j-1]
                        : 1 + Math.min(dp[i-1][j-1],
                        Math.min(dp[i-1][j],
                                dp[i][j-1]));
            }
        }
        return dp[a.length()][b.length()];
    }

    public static String extractNumber(String text) {
        String[] words = text.split("\\s+");
        for (String w : words) {
            try {
                int n = Integer.parseInt(w);
                if (n >= 1 && n <= 170)
                    return String.valueOf(n);
            } catch (NumberFormatException ignored) {}
        }
        return extractWordNumber(text);
    }

    private static String extractSingleNumber(String w) {
        try {
            int n = Integer.parseInt(w);
            if (n >= 1 && n <= 170)
                return String.valueOf(n);
        } catch (NumberFormatException ignored) {}
        return extractWordNumber(w);
    }

    private static String extractWordNumber(String text) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("one seventy", 170);
        map.put("one sixty nine", 169);
        map.put("one sixty eight", 168);
        map.put("one sixty seven", 167);
        map.put("one sixty six", 166);
        map.put("one sixty five", 165);
        map.put("one sixty four", 164);
        map.put("one sixty three", 163);
        map.put("one sixty two", 162);
        map.put("one sixty one", 161);
        map.put("one sixty", 160);
        map.put("one fifty nine", 159);
        map.put("one fifty eight", 158);
        map.put("one fifty seven", 157);
        map.put("one fifty six", 156);
        map.put("one fifty five", 155);
        map.put("one fifty four", 154);
        map.put("one fifty three", 153);
        map.put("one fifty two", 152);
        map.put("one fifty one", 151);
        map.put("one fifty", 150);
        map.put("one forty nine", 149);
        map.put("one forty eight", 148);
        map.put("one forty seven", 147);
        map.put("one forty six", 146);
        map.put("one forty five", 145);
        map.put("one forty four", 144);
        map.put("one forty three", 143);
        map.put("one forty two", 142);
        map.put("one forty one", 141);
        map.put("one forty", 140);
        map.put("one thirty nine", 139);
        map.put("one thirty eight", 138);
        map.put("one thirty seven", 137);
        map.put("one thirty six", 136);
        map.put("one thirty five", 135);
        map.put("one thirty four", 134);
        map.put("one thirty three", 133);
        map.put("one thirty two", 132);
        map.put("one thirty one", 131);
        map.put("one thirty", 130);
        map.put("one twenty nine", 129);
        map.put("one twenty eight", 128);
        map.put("one twenty seven", 127);
        map.put("one twenty six", 126);
        map.put("one twenty five", 125);
        map.put("one twenty four", 124);
        map.put("one twenty three", 123);
        map.put("one twenty two", 122);
        map.put("one twenty one", 121);
        map.put("one twenty", 120);
        map.put("one nineteen", 119);
        map.put("one eighteen", 118);
        map.put("one seventeen", 117);
        map.put("one sixteen", 116);
        map.put("one fifteen", 115);
        map.put("one fourteen", 114);
        map.put("one thirteen", 113);
        map.put("one twelve", 112);
        map.put("one eleven", 111);
        map.put("one ten", 110);
        map.put("one nine", 109);
        map.put("one eight", 108);
        map.put("one seven", 107);
        map.put("one six", 106);
        map.put("one five", 105);
        map.put("one four", 104);
        map.put("one three", 103);
        map.put("one two", 102);
        map.put("one one", 101);
        map.put("one hundred", 100);
        map.put("ninety nine", 99);
        map.put("ninety eight", 98);
        map.put("ninety seven", 97);
        map.put("ninety six", 96);
        map.put("ninety five", 95);
        map.put("ninety four", 94);
        map.put("ninety three", 93);
        map.put("ninety two", 92);
        map.put("ninety one", 91);
        map.put("ninety", 90);
        map.put("eighty nine", 89);
        map.put("eighty eight", 88);
        map.put("eighty seven", 87);
        map.put("eighty six", 86);
        map.put("eighty five", 85);
        map.put("eighty four", 84);
        map.put("eighty three", 83);
        map.put("eighty two", 82);
        map.put("eighty one", 81);
        map.put("eighty", 80);
        map.put("seventy nine", 79);
        map.put("seventy eight", 78);
        map.put("seventy seven", 77);
        map.put("seventy six", 76);
        map.put("seventy five", 75);
        map.put("seventy four", 74);
        map.put("seventy three", 73);
        map.put("seventy two", 72);
        map.put("seventy one", 71);
        map.put("seventy", 70);
        map.put("sixty nine", 69);
        map.put("sixty eight", 68);
        map.put("sixty seven", 67);
        map.put("sixty six", 66);
        map.put("sixty five", 65);
        map.put("sixty four", 64);
        map.put("sixty three", 63);
        map.put("sixty two", 62);
        map.put("sixty one", 61);
        map.put("sixty", 60);
        map.put("fifty nine", 59);
        map.put("fifty eight", 58);
        map.put("fifty seven", 57);
        map.put("fifty six", 56);
        map.put("fifty five", 55);
        map.put("fifty four", 54);
        map.put("fifty three", 53);
        map.put("fifty two", 52);
        map.put("fifty one", 51);
        map.put("fifty", 50);
        map.put("forty nine", 49);
        map.put("forty eight", 48);
        map.put("forty seven", 47);
        map.put("forty six", 46);
        map.put("forty five", 45);
        map.put("forty four", 44);
        map.put("forty three", 43);
        map.put("forty two", 42);
        map.put("forty one", 41);
        map.put("forty", 40);
        map.put("thirty nine", 39);
        map.put("thirty eight", 38);
        map.put("thirty seven", 37);
        map.put("thirty six", 36);
        map.put("thirty five", 35);
        map.put("thirty four", 34);
        map.put("thirty three", 33);
        map.put("thirty two", 32);
        map.put("thirty one", 31);
        map.put("thirty", 30);
        map.put("twenty nine", 29);
        map.put("twenty eight", 28);
        map.put("twenty seven", 27);
        map.put("twenty six", 26);
        map.put("twenty five", 25);
        map.put("twenty four", 24);
        map.put("twenty three", 23);
        map.put("twenty two", 22);
        map.put("twenty one", 21);
        map.put("twenty", 20);
        map.put("nineteen", 19);
        map.put("eighteen", 18);
        map.put("seventeen", 17);
        map.put("sixteen", 16);
        map.put("fifteen", 15);
        map.put("fourteen", 14);
        map.put("thirteen", 13);
        map.put("twelve", 12);
        map.put("eleven", 11);
        map.put("ten", 10);
        map.put("nine", 9);
        map.put("eight", 8);
        map.put("seven", 7);
        map.put("six", 6);
        map.put("five", 5);
        map.put("four", 4);
        map.put("three", 3);
        map.put("two", 2);
        map.put("one", 1);
        for (Map.Entry<String, Integer> e : map.entrySet())
            if (text.contains(e.getKey()))
                return String.valueOf(e.getValue());
        return null;
    }
}
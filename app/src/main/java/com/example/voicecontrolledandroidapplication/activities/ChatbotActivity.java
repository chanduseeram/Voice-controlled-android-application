package com.example.voicecontrolledandroidapplication.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.ai.GeminiHelper;
import com.example.voicecontrolledandroidapplication.commands.CommandRegistry;
import java.util.List;

/**
 * The app's own help chatbot — "only knows about our app". Two modes,
 * chosen by the user (first offered during onboarding, changeable here
 * any time with the Switch button):
 *   OFFLINE — matches the question against CommandRegistry locally,
 *             no internet needed, works instantly.
 *   ONLINE  — sends the question to GeminiHelper.askAppQuestion() for
 *             a proper free-form answer (needs internet).
 * Reached from the "ask ai" / "chat with ai" voice command, or the
 * 🤖 button on the tutorial welcome screen.
 */
public class ChatbotActivity extends AppCompatActivity {

    private LinearLayout chatContainer;
    private ScrollView   scrollChat;
    private TextView     tvChatMode;
    private SharedPreferences prefs;
    private boolean isOnline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        prefs = getSharedPreferences(
                ShortcutSettingsActivity.PREFS, MODE_PRIVATE);
        isOnline = prefs.getString("ai_mode", "offline")
                .equals("online");

        chatContainer = findViewById(R.id.chatContainer);
        scrollChat    = findViewById(R.id.scrollChat);
        tvChatMode    = findViewById(R.id.tvChatMode);
        EditText etMessage = findViewById(R.id.etMessage);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSwitchMode).setOnClickListener(v -> {
            isOnline = !isOnline;
            prefs.edit().putString("ai_mode",
                    isOnline ? "online" : "offline").apply();
            updateModeLabel();
            Toast.makeText(this, isOnline
                            ? "Switched to Online AI (needs internet)"
                            : "Switched to Offline (no internet needed)",
                    Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnSend).setOnClickListener(v ->
                sendMessage(etMessage));
        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage(etMessage);
                return true;
            }
            return false;
        });

        updateModeLabel();
        addBubble("Hi! I'm the Voice Control assistant — ask me how to "
                + "do something in this app, like \"how do I click a "
                + "button\" or \"how do labels work\".", false);
    }

    private void updateModeLabel() {
        tvChatMode.setText(isOnline
                ? "Online (AI-powered)" : "Offline (basic, no internet)");
    }

    private void sendMessage(EditText et) {
        String text = et.getText().toString().trim();
        if (text.isEmpty()) return;
        addBubble(text, true);
        et.setText("");

        if (isOnline) {
            addBubble("Thinking…", false);
            GeminiHelper.askAppQuestion(text, answer -> runOnUiThread(() -> {
                removeLastBubble();
                if (answer == null || answer.equals("AI_ERROR")) {
                    addBubble(offlineAnswer(text)
                            + "\n\n(Online AI was unreachable, "
                            + "answered offline instead.)", false);
                } else {
                    addBubble(answer, false);
                }
            }));
        } else {
            addBubble(offlineAnswer(text), false);
        }
    }

    // Local, no-internet matcher: finds the closest known commands
    // for the question and explains how to use them.
    private String offlineAnswer(String question) {
        List<String> suggestions = CommandRegistry.getSuggestions(question);
        if (suggestions.isEmpty()) {
            return "I couldn't find a matching command for that. "
                    + "Say \"tutorial\" to see everything Voice Control "
                    + "can do, or switch to Online mode for a smarter "
                    + "answer.";
        }
        StringBuilder sb = new StringBuilder("Here's what should help:\n");
        for (String s : suggestions) sb.append("• ").append(s).append("\n");
        return sb.toString().trim();
    }

    private void addBubble(String text, boolean fromUser) {
        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextColor(fromUser ? 0xFFFFFFFF : 0xFFE0E0F0);
        bubble.setTextSize(14f);
        bubble.setPadding(30, 22, 30, 22);
        bubble.setBackground(getResources().getDrawable(
                fromUser ? R.drawable.btn_gradient : R.drawable.perm_card_bg));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = fromUser ? Gravity.END : Gravity.START;
        lp.bottomMargin = 20;
        int maxWidth = (int) (getResources()
                .getDisplayMetrics().widthPixels * 0.78f);
        bubble.setMaxWidth(maxWidth);
        bubble.setLayoutParams(lp);

        chatContainer.addView(bubble);
        scrollChat.post(() -> scrollChat.fullScroll(
                android.view.View.FOCUS_DOWN));
    }

    private void removeLastBubble() {
        int count = chatContainer.getChildCount();
        if (count > 0) chatContainer.removeViewAt(count - 1);
    }
}
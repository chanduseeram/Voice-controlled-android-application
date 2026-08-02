package com.example.voicecontrolledandroidapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.voicecontrolledandroidapplication.R;
import com.example.voicecontrolledandroidapplication.commands.CommandRegistry;
import java.util.ArrayList;
import java.util.List;

/**
 * Full tutorial system:
 *  1) Welcome screen — cycles through 5-6 main commands with a small
 *     animated phone-tap preview (see PhoneMockupView).
 *  2) "Skip Tutorial" → closes straight away.
 *     "Brief Tutorial" → every single command gets its own page,
 *     Next/Prev + Skip available on every page.
 *
 * Reached from: the "tutorial" and "help" voice commands (both open
 * this activity directly on the brief pager's first page — see
 * FloatingUIService.openTutorial()), or manually from the app UI.
 */
public class TutorialActivity extends AppCompatActivity {

    // 5-6 headline commands shown on the animated welcome screen,
    // each with a different tap point on the mock phone so it feels
    // like a different action every time.
    private static final String[][] DEMO = {
            {"\"click Settings\"", "Taps any button or icon by name", "0.5", "0.30"},
            {"\"show labels\"", "Numbers every tappable item on screen", "0.25", "0.55"},
            {"\"scroll down\"", "Scrolls the current screen", "0.75", "0.65"},
            {"\"go back\"", "Returns to the previous screen", "0.20", "0.20"},
            {"\"type hello world\"", "Types whatever you dictate", "0.5", "0.75"},
            {"\"save task\"", "Saves a command chain to run again later", "0.65", "0.40"},
    };

    private final Handler demoHandler = new Handler(Looper.getMainLooper());
    private int demoIndex = 0;
    private PhoneMockupView phoneMockupView;
    private TextView tvDemoCommand, tvDemoDesc;

    private final Runnable demoCycle = new Runnable() {
        @Override
        public void run() {
            String[] step = DEMO[demoIndex % DEMO.length];
            tvDemoCommand.setText(step[0]);
            tvDemoDesc.setText(step[1]);
            phoneMockupView.setTapPoint(
                    Float.parseFloat(step[2]), Float.parseFloat(step[3]));
            demoIndex++;
            demoHandler.postDelayed(this, 2600);
        }
    };

    // Brief per-command pager state
    private List<CommandRegistry.CommandInfo> pages;
    private int pageIndex = 0;
    private boolean fromOnboarding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tutorial);

        fromOnboarding = getIntent()
                .getBooleanExtra("fromOnboarding", false);

        phoneMockupView = findViewById(R.id.phoneMockupView);
        tvDemoCommand    = findViewById(R.id.tvDemoCommand);
        tvDemoDesc       = findViewById(R.id.tvDemoDesc);

        findViewById(R.id.btnSkipTutorial).setOnClickListener(v -> finishTutorial());
        findViewById(R.id.btnBriefTutorial).setOnClickListener(v -> openBrief());
        findViewById(R.id.btnOpenChatbot).setOnClickListener(v ->
                startActivity(new Intent(this, ChatbotActivity.class)));
        findViewById(R.id.btnCloseBrief).setOnClickListener(v -> finishTutorial());
        findViewById(R.id.btnPrev).setOnClickListener(v -> {
            if (pageIndex > 0) { pageIndex--; renderPage(); }
        });
        findViewById(R.id.btnNext).setOnClickListener(v -> {
            if (pageIndex < pages.size() - 1) { pageIndex++; renderPage(); }
            else finishTutorial(); // last page → done
        });

        pages = buildPages();
    }

    // Reached during first-launch onboarding → continue on to the
    // permissions flow. Reached later via the "tutorial"/"help" voice
    // command → just close and return to whatever was on screen.
    private void finishTutorial() {
        if (fromOnboarding) {
            startActivity(new Intent(this, SplashActivity.class));
        }
        finish();
    }

    // Real, usable commands only — drop section-header placeholder
    // entries (action == null in the MainActivity list; CommandRegistry
    // itself only stores real commands, so this is a direct copy).
    private List<CommandRegistry.CommandInfo> buildPages() {
        List<CommandRegistry.CommandInfo> list = new ArrayList<>();
        for (CommandRegistry.CommandInfo c : CommandRegistry.getAllCommands()) {
            if (c.action != null && !c.action.isEmpty()) list.add(c);
        }
        return list;
    }

    private void openBrief() {
        demoHandler.removeCallbacks(demoCycle);
        findViewById(R.id.welcomeSection).setVisibility(android.view.View.GONE);
        findViewById(R.id.briefSection).setVisibility(android.view.View.VISIBLE);
        pageIndex = 0;
        renderPage();
    }

    private void renderPage() {
        if (pages.isEmpty()) { finish(); return; }
        CommandRegistry.CommandInfo c = pages.get(pageIndex);

        ((TextView) findViewById(R.id.tvBriefProgress)).setText(
                (pageIndex + 1) + " / " + pages.size());
        ((TextView) findViewById(R.id.tvBriefTitle)).setText(c.action);
        PhoneMockupView mockup = findViewById(R.id.phoneMockupBrief);
        mockup.setModeForAction(c.action);
        ((TextView) findViewById(R.id.tvBriefExample)).setText(
                c.example != null ? "Say: \"" + c.example + "\"" : "");
        ((TextView) findViewById(R.id.tvBriefDesc)).setText(
                c.description != null ? c.description : "");
        ((TextView) findViewById(R.id.tvBriefSynonyms)).setText(
                c.synonyms != null && !c.synonyms.isEmpty()
                        ? String.join(", ", c.synonyms) : "—");

        Button next = findViewById(R.id.btnNext);
        next.setText(pageIndex == pages.size() - 1 ? "DONE ✓" : "NEXT ▶");
        findViewById(R.id.btnPrev).setEnabled(pageIndex > 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (findViewById(R.id.welcomeSection).getVisibility()
                == android.view.View.VISIBLE) {
            demoIndex = 0;
            demoHandler.removeCallbacks(demoCycle);
            demoHandler.post(demoCycle);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        demoHandler.removeCallbacks(demoCycle);
    }
}
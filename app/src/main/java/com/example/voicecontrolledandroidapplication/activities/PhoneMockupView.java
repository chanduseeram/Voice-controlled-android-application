package com.example.voicecontrolledandroidapplication.activities;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Small animated illustration of a phone screen, used on the tutorial
 * welcome screen AND on every per-command tutorial page to show what
 * that command actually does. Not a full 3D render — a lightweight,
 * fast, dependency-free 2D animation with a different motion per
 * command category (tap, scroll, swipe, back, home, type, open, call).
 * One shared looping progress value drives whichever mode is active.
 */
public class PhoneMockupView extends View {

    public static final int MODE_TAP         = 0;
    public static final int MODE_SCROLL_DOWN = 1;
    public static final int MODE_SCROLL_UP   = 2;
    public static final int MODE_SWIPE_LEFT  = 3;
    public static final int MODE_SWIPE_RIGHT = 4;
    public static final int MODE_BACK        = 5;
    public static final int MODE_HOME        = 6;
    public static final int MODE_TYPE        = 7;
    public static final int MODE_OPEN        = 8;
    public static final int MODE_CALL        = 9;
    public static final int MODE_VOLUME      = 10;
    public static final int MODE_LOCK        = 11;

    // Maps an action code (e.g. "CLICK", "SCROLL_DOWN") to the
    // animation mode that best represents it visually.
    public static int categorize(String action) {
        if (action == null) return MODE_TAP;
        String a = action.toUpperCase();
        if (a.startsWith("CLICK")) return MODE_TAP;
        if (a.startsWith("SCROLL_DOWN") || a.equals("SCROLL_DOWN"))
            return MODE_SCROLL_DOWN;
        if (a.startsWith("SCROLL_UP") || a.equals("SCROLL_UP"))
            return MODE_SCROLL_UP;
        if (a.contains("SWIPE_LEFT")) return MODE_SWIPE_LEFT;
        if (a.contains("SWIPE_RIGHT") || a.contains("SWIPE"))
            return MODE_SWIPE_RIGHT;
        if (a.contains("BACK") || a.contains("UNDO")) return MODE_BACK;
        if (a.contains("HOME")) return MODE_HOME;
        if (a.startsWith("TYPE") || a.startsWith("APPEND")
                || a.contains("DICTATION")) return MODE_TYPE;
        if (a.startsWith("OPEN")) return MODE_OPEN;
        if (a.contains("CALL")) return MODE_CALL;
        if (a.contains("VOLUME")) return MODE_VOLUME;
        if (a.contains("LOCK")) return MODE_LOCK;
        return MODE_TAP;
    }

    private final Paint framePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint screenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float progress = 0f;
    private float tapXFraction = 0.5f;
    private float tapYFraction = 0.35f;
    private int   mode = MODE_TAP;
    private ValueAnimator animator;

    public PhoneMockupView(Context c, AttributeSet a) {
        super(c, a);
        framePaint.setColor(0xFF1A1A2E);
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(10f);
        screenPaint.setColor(0xFF11112A);
        dotPaint.setColor(0xFF6C7AFF);
        ripplePaint.setColor(0xFF6C7AFF);
        ripplePaint.setStyle(Paint.Style.STROKE);
        ripplePaint.setStrokeWidth(4f);
        barPaint.setColor(0xFF2A2A44);
        accentPaint.setColor(0xFF00FF88);
        startAnimation();
    }

    private void startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1400);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    /** Moves the tap point (0..1 fractions of screen area) for MODE_TAP. */
    public void setTapPoint(float xFraction, float yFraction) {
        tapXFraction = xFraction;
        tapYFraction = yFraction;
        invalidate();
    }

    /** Sets which animation to play — see the MODE_* constants above. */
    public void setMode(int mode) {
        this.mode = mode;
        invalidate();
    }

    /** Convenience: derive and set the mode directly from an action code. */
    public void setModeForAction(String action) {
        setMode(categorize(action));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;

        float phoneW = Math.min(w * 0.5f, h * 0.42f);
        float phoneH = phoneW * 2.05f;
        float left = (w - phoneW) / 2f;
        float top = (h - phoneH) / 2f;
        RectF frame = new RectF(left, top, left + phoneW, top + phoneH);

        canvas.save();
        canvas.clipRect(frame);
        canvas.drawRoundRect(frame, 46f, 46f, screenPaint);

        switch (mode) {
            case MODE_SCROLL_DOWN: drawScroll(canvas, frame, true); break;
            case MODE_SCROLL_UP:   drawScroll(canvas, frame, false); break;
            case MODE_SWIPE_LEFT:  drawSwipe(canvas, frame, true); break;
            case MODE_SWIPE_RIGHT: drawSwipe(canvas, frame, false); break;
            case MODE_BACK:        drawBack(canvas, frame); break;
            case MODE_HOME:        drawHome(canvas, frame); break;
            case MODE_TYPE:        drawType(canvas, frame); break;
            case MODE_OPEN:        drawOpen(canvas, frame); break;
            case MODE_CALL:        drawCall(canvas, frame); break;
            case MODE_VOLUME:      drawVolume(canvas, frame); break;
            case MODE_LOCK:        drawLock(canvas, frame); break;
            case MODE_TAP:
            default:                drawTap(canvas, frame); break;
        }
        canvas.restore();
        canvas.drawRoundRect(frame, 46f, 46f, framePaint);
    }

    private void staticBars(Canvas canvas, RectF f) {
        float barLeft = f.left + f.width() * 0.14f;
        float barRight = f.left + f.width() * 0.86f;
        canvas.drawRoundRect(barLeft, f.top + f.height() * 0.16f,
                barRight, f.top + f.height() * 0.20f, 8f, 8f, barPaint);
        canvas.drawRoundRect(barLeft, f.top + f.height() * 0.24f,
                f.left + f.width() * 0.6f, f.top + f.height() * 0.28f,
                8f, 8f, barPaint);
    }

    private void drawTap(Canvas canvas, RectF f) {
        staticBars(canvas, f);
        float cx = f.left + f.width() * tapXFraction;
        float cy = f.top + f.height() * tapYFraction;
        float r = 14f + progress * 30f;
        ripplePaint.setAlpha((int) (200 * (1f - progress)));
        canvas.drawCircle(cx, cy, r, ripplePaint);
        canvas.drawCircle(cx, cy, 12f, dotPaint);
    }

    // Content lines drift upward (scroll down) or downward (scroll up),
    // wrapping around, so it reads as continuous scrolling.
    private void drawScroll(Canvas canvas, RectF f, boolean down) {
        float dir = down ? -1f : 1f;
        float shift = dir * progress * f.height() * 0.9f;
        for (int i = 0; i < 6; i++) {
            float rowY = f.top + f.height() * (0.15f + i * 0.14f) + shift;
            float wrapped = ((rowY - f.top) % f.height() + f.height())
                    % f.height() + f.top;
            if (wrapped < f.top + f.height() * 0.95f) {
                canvas.drawRoundRect(
                        f.left + f.width() * 0.14f, wrapped,
                        f.left + f.width() * (i % 2 == 0 ? 0.86f : 0.6f),
                        wrapped + f.height() * 0.05f, 8f, 8f, barPaint);
            }
        }
        drawArrow(canvas, f.centerX(), f.top + f.height() * 0.5f,
                0, down ? 1 : -1);
    }

    private void drawSwipe(Canvas canvas, RectF f, boolean left) {
        staticBars(canvas, f);
        float dir = left ? -1f : 1f;
        float cardW = f.width() * 0.5f;
        float startX = f.centerX() - cardW / 2f
                + dir * progress * f.width() * 0.9f;
        accentPaint.setAlpha((int) (255 * (1f - progress)));
        canvas.drawRoundRect(startX, f.top + f.height() * 0.42f,
                startX + cardW, f.top + f.height() * 0.58f,
                14f, 14f, accentPaint);
        accentPaint.setAlpha(255);
    }

    private void drawBack(Canvas canvas, RectF f) {
        staticBars(canvas, f);
        float slide = progress * f.width() * 0.9f;
        accentPaint.setColor(0xFF11112A);
        canvas.drawRect(f.left + slide, f.top, f.right + slide, f.bottom,
                accentPaint);
        accentPaint.setColor(0xFF00FF88);
        drawArrow(canvas, f.left + f.width() * 0.2f,
                f.top + f.height() * 0.5f, -1, 0);
    }

    private void drawHome(Canvas canvas, RectF f) {
        float scale = 1f - progress * 0.7f;
        float cx = f.centerX();
        float cy = f.top + f.height() * (0.4f + progress * 0.5f);
        float cw = f.width() * 0.6f * scale;
        float ch = f.height() * 0.3f * scale;
        barPaint.setAlpha((int) (255 * (1f - progress * 0.7f)));
        canvas.drawRoundRect(cx - cw / 2, cy - ch / 2,
                cx + cw / 2, cy + ch / 2, 14f, 14f, barPaint);
        barPaint.setAlpha(255);
        canvas.drawCircle(cx, f.bottom - f.height() * 0.06f, 8f, dotPaint);
    }

    private void drawType(Canvas canvas, RectF f) {
        float barLeft = f.left + f.width() * 0.14f;
        float barY = f.top + f.height() * 0.3f;
        float grow = (float) (0.5 - 0.5 * Math.cos(progress * Math.PI * 2));
        float textW = f.width() * 0.6f * grow;
        canvas.drawRoundRect(barLeft, barY, barLeft + textW,
                barY + f.height() * 0.04f, 6f, 6f, accentPaint);
        if (progress < 0.5f) {
            canvas.drawRect(barLeft + textW, barY - 4f,
                    barLeft + textW + 4f, barY + f.height() * 0.04f + 4f,
                    dotPaint);
        }
    }

    private void drawOpen(Canvas canvas, RectF f) {
        float scale = 0.3f + progress * 0.7f;
        float cx = f.centerX();
        float cy = f.top + f.height() * 0.4f;
        float size = f.width() * 0.4f * scale;
        dotPaint.setAlpha((int) (255 * Math.min(1f, progress * 2f)));
        canvas.drawRoundRect(cx - size / 2, cy - size / 2,
                cx + size / 2, cy + size / 2, 18f, 18f, dotPaint);
        dotPaint.setAlpha(255);
    }

    private void drawCall(Canvas canvas, RectF f) {
        float cx = f.centerX();
        float cy = f.top + f.height() * 0.4f;
        float r = 16f + progress * 22f;
        ripplePaint.setColor(0xFF00FF88);
        ripplePaint.setAlpha((int) (200 * (1f - progress)));
        canvas.drawCircle(cx, cy, r, ripplePaint);
        ripplePaint.setColor(0xFF6C7AFF);
        accentPaint.setAlpha(255);
        canvas.drawCircle(cx, cy, 14f, accentPaint);
    }

    private void drawVolume(Canvas canvas, RectF f) {
        staticBars(canvas, f);
        float baseX = f.left + f.width() * 0.3f;
        float baseY = f.top + f.height() * 0.55f;
        float level = 0.3f + progress * 0.6f;
        for (int i = 0; i < 4; i++) {
            float bh = f.height() * 0.05f * (i + 1) * level;
            barPaint.setAlpha(i < (int) (level * 4) + 1 ? 255 : 90);
            canvas.drawRect(baseX + i * 24f, baseY - bh,
                    baseX + i * 24f + 14f, baseY, barPaint);
        }
        barPaint.setAlpha(255);
    }

    private void drawLock(Canvas canvas, RectF f) {
        accentPaint.setColor(0xFF000000);
        accentPaint.setAlpha((int) (220 * progress));
        canvas.drawRect(f, accentPaint);
        accentPaint.setColor(0xFF00FF88);
        accentPaint.setAlpha(255);
        float cx = f.centerX();
        float cy = f.top + f.height() * 0.42f;
        canvas.drawRoundRect(cx - 18f, cy, cx + 18f, cy + 26f,
                6f, 6f, dotPaint);
    }

    private void drawArrow(Canvas canvas, float cx, float cy,
                           int dx, int dy) {
        float len = 20f;
        accentPaint.setStrokeWidth(5f);
        accentPaint.setStyle(Paint.Style.STROKE);
        canvas.drawLine(cx - dx * len, cy - dy * len,
                cx + dx * len, cy + dy * len, accentPaint);
        accentPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }
}
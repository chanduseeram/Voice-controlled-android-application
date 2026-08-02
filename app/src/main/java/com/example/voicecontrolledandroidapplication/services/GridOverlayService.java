package com.example.voicecontrolledandroidapplication.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import androidx.core.app.NotificationCompat;
import com.example.voicecontrolledandroidapplication.R;

public class GridOverlayService extends Service {

    private static final String TAG        = "GridOverlay";
    private static final String CHANNEL_ID = "GridChannel";
    private static final int    NOTIF_ID   = 2;

    // Main grid: 10 cols x 15 rows = 150 cells
    public static final int COLS = 10;
    public static final int ROWS = 17;

    // Sub grid: 3x3 = 9 cells (numbered 1-9)
    private static final int SUB_COLS = 3;
    private static final int SUB_ROWS = 3;

    private WindowManager windowManager;
    private GridView gridView;

    // Which main cell is selected (showing sub-grid)
    private static int selectedMainCell = -1;
    // Track screen dimensions
    private static int screenW = 0;
    private static int screenH = 0;
    private static int statusH = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        statusH = getRealStatusBarHeight();
        createChannel();
        startForeground(NOTIF_ID, buildNotif());
        try {
            windowManager = (WindowManager)
                    getSystemService(Context.WINDOW_SERVICE);
            if (statusH == 0) {
                int resId = getResources().getIdentifier(
                        "status_bar_height", "dimen", "android");
                if (resId > 0)
                    statusH = getResources().getDimensionPixelSize(resId);
            }
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            windowManager.getDefaultDisplay().getRealMetrics(dm);
            screenW = dm.widthPixels;
            screenH = dm.heightPixels;

            // Real status bar height
            statusH = getRealStatusBarHeight();


            gridView = new GridView(this);
            WindowManager.LayoutParams params =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.MATCH_PARENT,
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                                    : WindowManager.LayoutParams.TYPE_PHONE,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                    | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.TRANSLUCENT);
            params.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
            params.x = 0;
            params.y = 0;
            windowManager.addView(gridView, params);
            Log.d(TAG, "Grid " + COLS + "x" + ROWS
                    + "=" + (COLS * ROWS) + " cells ✅");
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
        }
    }

    @Override
    public int onStartCommand(Intent intent,
                              int flags, int startId) {
        if (intent != null) {
            int cell = intent.getIntExtra(
                    "select_cell", -1);
            if (cell != -1) {
                selectedMainCell = cell;
                if (gridView != null)
                    gridView.postInvalidate();
            }
            boolean clear = intent.getBooleanExtra(
                    "clear_sub", false);
            if (clear) {
                selectedMainCell = -1;
                if (gridView != null)
                    gridView.postInvalidate();
            }
        }
        return START_NOT_STICKY;
    }


    // ── 1. getRealStatusBarHeight() — NEW helper method ──────
// Add this as a private method in GridOverlayService

    private int getRealStatusBarHeight() {
        try {
            int resId = getResources().getIdentifier(
                    "status_bar_height", "dimen", "android");
            if (resId > 0)
                return getResources()
                        .getDimensionPixelSize(resId);
        } catch (Exception e) {
            e.printStackTrace();
        }
        // Fallback: 24dp
        float density =
                getResources().getDisplayMetrics().density;
        return (int)(24 * density);
    }


    @Override
    public void onDestroy() {
        selectedMainCell = -1;
        try {
            if (gridView != null && windowManager != null)
                windowManager.removeView(gridView);
        } catch (Exception e) { e.printStackTrace(); }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }

    // ── Cell calculations ─────────────────────────────────

    // Get center of main cell
    public static float[] getCellCenter(int cell, int sw, int sh) {
        if (screenW > 0) { sw = screenW; sh = screenH; }
        cell = Math.max(1, Math.min(cell, COLS * ROWS));
        int idx = cell - 1;
        int col = idx % COLS;
        int row = idx / COLS;
        int sbH = statusH; // ← use real status bar height
        float cW = (float) sw / COLS;
        float cH = (float)(sh - sbH) / ROWS;
        return new float[]{
                col * cW + cW / 2f,
                sbH + row * cH + cH / 2f
        };
    }

    public static float[] getCellBounds(int cell, int sw, int sh) {
        if (screenW > 0) { sw = screenW; sh = screenH; }
        cell = Math.max(1, Math.min(cell, COLS * ROWS));
        int idx = cell - 1;
        int col = idx % COLS;
        int row = idx / COLS;
        int sbH = statusH; // ← use real status bar height
        float cW = (float) sw / COLS;
        float cH = (float)(sh - sbH) / ROWS;
        return new float[]{
                col * cW,
                sbH + row * cH,
                (col + 1) * cW,
                sbH + (row + 1) * cH
        };
    }

    public static float[] getSubCellCenter(int mainCell, int subCell, int sw, int sh) {
        float[] b = getCellBounds(mainCell, sw, sh);
        float left = b[0], top = b[1];
        float right = b[2], bottom = b[3];
        float subW = (right - left) / SUB_COLS;
        float subH = (bottom - top) / SUB_ROWS;
        int si = subCell - 1;
        int sc = si % SUB_COLS;
        int sr = si / SUB_COLS;
        return new float[]{
                left + sc * subW + subW / 2f,
                top  + sr * subH + subH / 2f
        };
    }

    // Parse "22.3" format → [22, 3]
    public static int[] parseDotNotation(String input) {
        try {
            if (input.contains(".")) {
                String[] parts = input.split("\\.");
                if (parts.length == 2) {
                    int main = Integer.parseInt(
                            parts[0].trim());
                    int sub  = Integer.parseInt(
                            parts[1].trim());
                    if (main >= 1
                            && main <= COLS * ROWS
                            && sub >= 1
                            && sub <= 9) {
                        return new int[]{main, sub};
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Grid Overlay",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotif() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Grid Active")
                .setContentText(COLS + "×" + ROWS
                        + " = " + (COLS * ROWS) + " cells")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    // ── Grid drawing ─────────────────────────────────────

    static class GridView extends View {
        private final Paint line   = new Paint();
        private final Paint text   = new Paint();
        private final Paint bg     = new Paint();
        private final Paint badge  = new Paint();
        private final Paint hiPaint = new Paint();
        private final Paint subLine = new Paint();
        private final Paint subText = new Paint();
        private final Paint subBg   = new Paint();
        private final Paint subBadge = new Paint();

        GridView(Context ctx) {
            super(ctx);
            // Main grid
            line.setColor(Color.argb(100, 0, 210, 160));
            line.setStrokeWidth(0.7f);
            line.setStyle(Paint.Style.STROKE);
            line.setAntiAlias(true);

            text.setColor(Color.WHITE);
            text.setTextSize(12f);
            text.setFakeBoldText(true);
            text.setTextAlign(Paint.Align.CENTER);
            text.setAntiAlias(true);

            bg.setColor(Color.argb(18, 0, 0, 0));
            bg.setStyle(Paint.Style.FILL);

            badge.setColor(Color.argb(140, 10, 10, 60));
            badge.setStyle(Paint.Style.FILL);
            badge.setAntiAlias(true);

            hiPaint.setColor(Color.argb(70, 255, 200, 0));
            hiPaint.setStyle(Paint.Style.FILL);

            // Sub grid (brighter)
            subLine.setColor(Color.argb(230, 255, 210, 0));
            subLine.setStrokeWidth(1.5f);
            subLine.setStyle(Paint.Style.STROKE);
            subLine.setAntiAlias(true);

            subText.setColor(Color.WHITE);
            subText.setTextSize(16f);
            subText.setFakeBoldText(true);
            subText.setTextAlign(Paint.Align.CENTER);
            subText.setAntiAlias(true);

            subBg.setColor(Color.argb(200, 0, 0, 50));
            subBg.setStyle(Paint.Style.FILL);

            subBadge.setColor(
                    Color.argb(220, 180, 120, 0));
            subBadge.setStyle(Paint.Style.FILL);
            subBadge.setAntiAlias(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w == 0 || h == 0) return;
            screenW = w;
            screenH = h;
            int sbH = 0;
            int availH = h - sbH;
            float cW = (float) w / COLS;
            float cH = (float) availH / ROWS;

            int num = 1;
            for (int row = 0; row < ROWS; row++) {
                for (int col = 0; col < COLS; col++) {
                    float l = col * cW;
                    float t = sbH + row * cH;
                    float r = l + cW;
                    float b2 = t + cH;
                    float cx = l + cW / 2f;
                    float cy = t + cH / 2f;

                    if (num == selectedMainCell)
                        canvas.drawRect(l, t, r, b2, hiPaint);
                    else
                        canvas.drawRect(l, t, r, b2, bg);

                    canvas.drawRect(l, t, r, b2, line);

                    // Only draw number if not selected
                    if (num != selectedMainCell) {
                        canvas.drawCircle(cx, cy,
                                10f, badge);
                        canvas.drawText(
                                String.valueOf(num),
                                cx, cy + 4f, text);
                    }
                    num++;
                }
            }

            // Draw sub-grid inside selected cell
            if (selectedMainCell > 0
                    && selectedMainCell <= COLS * ROWS) {
                drawSubGrid(canvas, w, h, sbH,
                        availH, cW, cH);
            }
        }

        private void drawSubGrid(Canvas canvas,
                                 int w, int h, int sbH, int availH,
                                 float cW, float cH) {
            int idx  = selectedMainCell - 1;
            int mCol = idx % COLS;
            int mRow = idx / COLS;
            float l = mCol * cW;
            float t = sbH + mRow * cH;
            float r = l + cW;
            float b = t + cH;

            // Dark bg over selected cell
            canvas.drawRect(l, t, r, b, subBg);

            float sw = (r - l) / SUB_COLS;
            float sh = (b - t) / SUB_ROWS;

            int sn = 1;
            for (int sr = 0; sr < SUB_ROWS; sr++) {
                for (int sc = 0; sc < SUB_COLS; sc++) {
                    float sl  = l + sc * sw;
                    float st  = t + sr * sh;
                    float sr2 = sl + sw;
                    float sb  = st + sh;
                    float scx = sl + sw / 2f;
                    float scy = st + sh / 2f;

                    canvas.drawRect(sl, st, sr2, sb, subBg);
                    canvas.drawRect(sl, st, sr2, sb, subLine);
                    canvas.drawCircle(scx, scy,
                            14f, subBadge);
                    // Show as "22.1", "22.2" etc
                    canvas.drawText(
                            selectedMainCell + "." + sn,
                            scx, scy + 5f, subText);
                    sn++;
                }
            }
        }
    }
}
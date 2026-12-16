package com.opencheps.overlay;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.TextView;

import com.opencheps.R;
import com.opencheps.util.Side;

public class FloatingPanel {

    private static final String TAG = "OC/Panel";

    private final Context ctx;
    private final WindowManager wm;
    private View root;
    private WindowManager.LayoutParams lp;
    private TextView statusTv, evalTv, sideWhiteTv, sideBlackTv;
    private TextView boardModeTv;
    private ImageButton toggleBtn;
    private View details;
    private boolean paused = false;
    private boolean expanded = true;
    private String boardMode = "auto";
    private Side userSide = Side.WHITE;

    public interface Listener {
        void onPauseToggle(boolean paused);
        void onStop();
        void onRecalibrate();
        void onSideChange(Side newSide);
        void onBoardModeChange(String mode);
        void onSelectBoard();
    }
    private Listener listener;

    public FloatingPanel(Context ctx) {
        this.ctx = ctx;
        this.wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
    }

    public void setListener(Listener l) { this.listener = l; }

    @SuppressLint("ClickableViewAccessibility")
    public void attach() {
        if (root != null) return;
        root = LayoutInflater.from(ctx).inflate(R.layout.floating_panel, null);
        statusTv    = root.findViewById(R.id.panelStatus);
        evalTv      = root.findViewById(R.id.panelEval);
        sideWhiteTv = root.findViewById(R.id.sideWhite);
        sideBlackTv = root.findViewById(R.id.sideBlack);
        toggleBtn   = root.findViewById(R.id.panelToggle);
        ImageButton stopBtn  = root.findViewById(R.id.panelStop);
        ImageButton recalBtn = root.findViewById(R.id.panelRecal);
        ImageButton expandBtn = root.findViewById(R.id.panelExpand);
        TextView selectBoardBtn = root.findViewById(R.id.panelSelectBoard);
        boardModeTv = root.findViewById(R.id.panelBoardMode);
        details = root.findViewById(R.id.panelDetails);

        toggleBtn.setOnClickListener(v -> {
            paused = !paused;
            toggleBtn.setImageResource(paused
                    ? android.R.drawable.ic_media_play
                    : android.R.drawable.ic_media_pause);
            if (listener != null) listener.onPauseToggle(paused);
        });
        stopBtn.setOnClickListener(v -> {
            if (listener != null) listener.onStop();
        });
        recalBtn.setOnClickListener(v -> {
            if (listener != null) listener.onRecalibrate();
        });
        expandBtn.setOnClickListener(v -> {
            expanded = !expanded;
            details.setVisibility(expanded ? View.VISIBLE : View.GONE);
            expandBtn.setImageResource(expanded
                    ? android.R.drawable.arrow_up_float
                    : android.R.drawable.arrow_down_float);
        });
        boardModeTv.setOnClickListener(v -> {
            boardMode = "auto".equals(boardMode) ? "manual" : "auto";
            renderBoardMode();
            if (listener != null) listener.onBoardModeChange(boardMode);
        });
        selectBoardBtn.setOnClickListener(v -> {
            if (listener != null) listener.onSelectBoard();
        });
        sideWhiteTv.setOnClickListener(v -> chooseSide(Side.WHITE));
        sideBlackTv.setOnClickListener(v -> chooseSide(Side.BLACK));

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 16;
        lp.y = 80;

        root.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int sx, sy; boolean dragging;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dx = e.getRawX(); dy = e.getRawY();
                        sx = lp.x; sy = lp.y;
                        dragging = false;
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        float dist = (float) Math.hypot(e.getRawX() - dx, e.getRawY() - dy);
                        if (dist > 16) {
                            dragging = true;
                            lp.x = sx + (int) (e.getRawX() - dx);
                            lp.y = sy + (int) (e.getRawY() - dy);
                            android.util.DisplayMetrics metrics =
                                    ctx.getResources().getDisplayMetrics();
                            lp.x = Math.max(0, Math.min(lp.x,
                                    Math.max(0, metrics.widthPixels - root.getWidth())));
                            lp.y = Math.max(0, Math.min(lp.y,
                                    Math.max(0, metrics.heightPixels - root.getHeight())));
                            try { wm.updateViewLayout(root, lp); } catch (Exception ignored) {}
                            return true;
                        }
                        return false;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return dragging;
                    default:
                        return false;
                }
            }
        });

        try {
            wm.addView(root, lp);
        } catch (RuntimeException e) {
            Log.e(TAG, "Unable to attach floating panel; check overlay permission", e);
            root = null;
            lp = null;
            return;
        }
        renderSideToggle();
        renderBoardMode();
    }

    private void chooseSide(Side s) {
        if (s == userSide) return;
        userSide = s;
        renderSideToggle();
        if (listener != null) listener.onSideChange(s);
    }

    private void renderSideToggle() {
        if (sideWhiteTv == null || sideBlackTv == null) return;
        sideWhiteTv.post(() -> {
            if (userSide == Side.WHITE) {
                sideWhiteTv.setBackgroundResource(R.drawable.pill_white);
                sideWhiteTv.setTextColor(0xFF000000);
                sideBlackTv.setBackgroundResource(R.drawable.pill_unselected);
                sideBlackTv.setTextColor(0xFFCCCCCC);
            } else {
                sideBlackTv.setBackgroundResource(R.drawable.pill_black);
                sideBlackTv.setTextColor(0xFFFFFFFF);
                sideWhiteTv.setBackgroundResource(R.drawable.pill_unselected);
                sideWhiteTv.setTextColor(0xFFCCCCCC);
            }
        });
    }

    public void setUserSide(Side s) {
        userSide = s;
        renderSideToggle();
    }

    public void setBoardMode(String mode) {
        boardMode = "manual".equals(mode) ? "manual" : "auto";
        renderBoardMode();
    }

    private void renderBoardMode() {
        if (boardModeTv == null) return;
        boardModeTv.setText("manual".equals(boardMode) ? "✋  MANUAL" : "✦  AUTO");
        boardModeTv.setBackgroundResource("manual".equals(boardMode)
                ? R.drawable.mode_manual : R.drawable.mode_auto);
    }

    public void placeBottomLeft(int screenWidth, int screenHeight) {
        if (root == null || lp == null) return;
        root.post(() -> {
            int h = root.getHeight();
            if (h <= 0) h = 180;
            lp.x = 16;
            lp.y = Math.max(40, Math.min(screenHeight - h - 24, screenHeight - h - 200));
            try { wm.updateViewLayout(root, lp); } catch (Exception ignored) {}
        });
    }

    public boolean isPaused() { return paused; }

    public void setStatus(String s) {
        if (statusTv != null) statusTv.post(() -> statusTv.setText(s));
    }

    public void setEval(String s) {
        if (evalTv != null) evalTv.post(() -> evalTv.setText(s == null ? "" : s));
    }

    public void detach() {
        if (root != null) {
            try { wm.removeView(root); } catch (Exception ignored) {}
            root = null;
        }
    }
}

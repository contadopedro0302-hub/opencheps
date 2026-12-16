package com.opencheps.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

public final class BoardSelectionView extends View {

    public interface Listener {
        void onSelected(Rect screenBounds);
        void onCancelled();
    }

    private final Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private Listener listener;
    private float startX, startY, currentX, currentY;
    private boolean selecting;
    private boolean cancelPressed;

    public BoardSelectionView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        setContentDescription("Drag around the complete chessboard to select its square area");
        setFocusable(true);
        scrim.setColor(0xB9081017);
        border.setColor(0xFF61F4C5);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(3f * density);
        grid.setColor(0xCC61F4C5);
        grid.setStrokeWidth(1f * density);
        text.setColor(0xFFFFFFFF);
        text.setTextSize(15f * density);
        text.setFakeBoldText(true);
        pill.setColor(0xFF192630);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(scrim.getColor());
        float margin = 20f * density;
        float headerBottom = 102f * density;
        canvas.drawRoundRect(margin, margin, getWidth() - margin, headerBottom, 20f * density,
                20f * density, pill);
        canvas.drawText("SELECT CHESSBOARD", 38f * density, 52f * density, text);
        Paint hint = new Paint(text);
        hint.setTextSize(12f * density);
        hint.setFakeBoldText(false);
        canvas.drawText("Drag a square around all 64 squares", 38f * density, 78f * density, hint);

        RectF cancel = cancelBounds();
        canvas.drawRoundRect(cancel, 14f * density, 14f * density, pill);
        canvas.drawText("CANCEL", cancel.left + 14f * density, cancel.centerY() + 5f * density, hint);

        if (selecting) {
            RectF selection = selectionBounds();
            canvas.drawRect(selection, border);
            for (int i = 1; i < 8; i++) {
                float x = selection.left + selection.width() * i / 8f;
                float y = selection.top + selection.height() * i / 8f;
                canvas.drawLine(x, selection.top, x, selection.bottom, grid);
                canvas.drawLine(selection.left, y, selection.right, y, grid);
            }
            canvas.drawRoundRect(selection.left, selection.top, selection.left + 86f * density,
                    selection.top + 30f * density, 8f * density, 8f * density, pill);
            canvas.drawText("8 × 8", selection.left + 12f * density,
                    selection.top + 21f * density, hint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelPressed = cancelBounds().contains(x, y);
                if (!cancelPressed) {
                    selecting = true;
                    startX = currentX = x;
                    startY = currentY = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (selecting) {
                    currentX = x;
                    currentY = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (cancelPressed) {
                    cancelPressed = false;
                    if (listener != null) listener.onCancelled();
                    return true;
                }
                if (selecting) {
                    currentX = x;
                    currentY = y;
                    RectF square = squareBounds();
                    selecting = false;
                    invalidate();
                    float minSide = 96f * density;
                    if (square.width() >= minSide) {
                        int[] screenLocation = new int[2];
                        getLocationOnScreen(screenLocation);
                        int left = Math.round(square.left + screenLocation[0]);
                        int top = Math.round(square.top + screenLocation[1]);
                        int side = Math.round(square.width());
                        if (listener != null) {
                            listener.onSelected(new Rect(left, top, left + side, top + side));
                        }
                    }
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                selecting = false;
                cancelPressed = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private RectF cancelBounds() {
        float right = getWidth() - 34f * density;
        return new RectF(right - 100f * density, 34f * density, right, 76f * density);
    }

    private RectF selectionBounds() {
        return new RectF(Math.min(startX, currentX), Math.min(startY, currentY),
                Math.max(startX, currentX), Math.max(startY, currentY));
    }

    private RectF squareBounds() {
        RectF selection = selectionBounds();
        float side = Math.min(selection.width(), selection.height());
        float left = selection.centerX() - side / 2f;
        float top = selection.centerY() - side / 2f;
        return new RectF(left, top, left + side, top + side);
    }
}

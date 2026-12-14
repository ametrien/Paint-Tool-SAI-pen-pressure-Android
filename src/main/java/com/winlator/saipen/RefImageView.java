package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/**
 * The reference picture in its window (ReferencePanel): fitted whole at
 * first; two fingers zoom and move it, one finger (or the pen) moves it, a
 * double tap fits it again. Drawn only when something changes: nothing runs
 * while the artist draws in SAI.
 */
@SuppressLint("ViewConstructor")
final class RefImageView extends View {
    private static final float MIN_ZOOM = 0.25f, MAX_ZOOM = 24f;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final TextPaint hintPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final ScaleGestureDetector scaler;
    private final GestureDetector taps;
    private Bitmap bitmap;
    private boolean flip;
    private String hint = "";
    private StaticLayout hintLayout;
    /* the user's zoom over the fit, and how far the middle moved, in view pixels */
    private float zoom = 1f, panX, panY;
    private float lastX, lastY;
    private int lastPointers;

    RefImageView(Context c) {
        super(c);
        float dp = c.getResources().getDisplayMetrics().density;
        hintPaint.setColor(Color.argb(0xB0, 0xF5, 0xF4, 0xFD));
        hintPaint.setTextSize(14 * dp);
        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoomAt(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        taps = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                fitAgain();
                return true;
            }
        });
    }

    /** The picture to show, or null for the hint; the zoom kept when only
     *  its look changed (`sameAspect`). */
    void setBitmap(Bitmap b, boolean keepZoom) {
        if (!keepZoom) { zoom = 1f; panX = 0; panY = 0; }
        bitmap = b;
        invalidate();
    }

    Bitmap bitmap() {
        return bitmap;
    }

    void setFlip(boolean f) {
        if (flip == f) return;
        flip = f;
        /* the same part stays in the middle, mirrored */
        panX = -panX;
        invalidate();
    }

    void setHint(String h) {
        hint = h == null ? "" : h;
        hintLayout = null;
        invalidate();
    }

    void fitAgain() {
        zoom = 1f;
        panX = 0;
        panY = 0;
        invalidate();
    }

    private void zoomAt(float factor, float fx, float fy) {
        float z = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * factor));
        float f = z / zoom;
        /* the point under the fingers stays under them */
        float cx = getWidth() / 2f + panX, cy = getHeight() / 2f + panY;
        panX += (fx - cx) * (1 - f);
        panY += (fy - cy) * (1 - f);
        zoom = z;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (bitmap == null) {
            if (hintLayout == null || hintLayout.getWidth() != Math.max(1, w - 32)) {
                hintLayout = StaticLayout.Builder.obtain(hint, 0, hint.length(), hintPaint, Math.max(1, w - 32))
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).build();
            }
            c.save();
            c.translate(16, (h - hintLayout.getHeight()) / 2f);
            hintLayout.draw(c);
            c.restore();
            return;
        }
        float s = RefLook.fit(w, h, bitmap.getWidth(), bitmap.getHeight()) * zoom;
        c.save();
        c.clipRect(0, 0, w, h);
        c.translate(w / 2f + panX, h / 2f + panY);
        c.scale(flip ? -s : s, s);
        c.drawBitmap(bitmap, -bitmap.getWidth() / 2f, -bitmap.getHeight() / 2f, paint);
        c.restore();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        /* the window's touches never reach the canvas under it */
        getParent().requestDisallowInterceptTouchEvent(true);
        taps.onTouchEvent(e);
        scaler.onTouchEvent(e);
        int n = e.getPointerCount();
        float x = 0, y = 0;
        for (int i = 0; i < n; i++) {
            if (e.getActionMasked() == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) continue;
            x += e.getX(i);
            y += e.getY(i);
        }
        int counted = e.getActionMasked() == MotionEvent.ACTION_POINTER_UP ? n - 1 : n;
        x /= Math.max(1, counted);
        y /= Math.max(1, counted);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                if (counted == lastPointers && bitmap != null) {
                    panX += x - lastX;
                    panY += y - lastY;
                    invalidate();
                }
                break;
            default:
                break;
        }
        lastX = x;
        lastY = y;
        lastPointers = counted;
        return true;
    }
}

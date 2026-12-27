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

import java.util.function.IntConsumer;

/**
 * The reference picture in its window (ReferencePanel): fitted whole at
 * first; two fingers zoom, turn and move it, one finger (or the pen) moves
 * it, a double tap fits it again, straight. A turn close to straight (or a
 * quarter turn) snaps to it. Drawn only when something changes: nothing runs
 * while the artist draws in SAI.
 *
 * With the pipette on (setPipette), or after holding still on the picture,
 * one finger or the pen takes a colour instead: a round sample shows it over
 * the finger, and it is taken when the finger lifts. It is the colour of the
 * picture itself, also while it is shown in black and white. Two fingers
 * still move and zoom.
 */
@SuppressLint("ViewConstructor")
final class RefImageView extends View {
    private static final float MIN_ZOOM = 0.25f, MAX_ZOOM = 24f;
    /** Within this many degrees of a quarter turn, it is shown straight. */
    private static final float SNAP_DEG = 4f;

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
    /* the turn the fingers made, in degrees, before any snap */
    private float turn;
    private float lastX, lastY, lastAngle;
    private int lastPointers;

    /* the pipette: the picture without its look, the touch it follows, the
     * colour under it (0: none) and who is told when it is taken */
    private static final long CHECK_MS = 700, WAIT_MS = 8000;
    private final Paint samplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private Bitmap original;
    private boolean pipette, picking, byHold, checked;
    private float sampleX, sampleY;
    private int sample;
    private IntConsumer onTaken;
    private Runnable onEmptyTap;
    private final Runnable forgetSample = this::dropSample;

    RefImageView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        samplePaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setColor(Color.argb(0xB0, 0xF5, 0xF4, 0xFD));
        hintPaint.setTextSize(14 * dp);
        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoomAt(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        taps = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapUp(MotionEvent e) {
                if (bitmap == null && onEmptyTap != null) onEmptyTap.run();
                return true;
            }

            @Override public boolean onDoubleTap(MotionEvent e) {
                if (!picking) fitAgain();
                return true;
            }

            /* held still: the pipette, as in other drawing apps */
            @Override public void onLongPress(MotionEvent e) {
                if (pipette || lastPointers != 1 || onTaken == null) return;
                startPick(true);
                sampleUnder(e.getX(), e.getY());
            }
        });
    }

    /** A tap where no picture is yet. */
    void setOnEmptyTap(Runnable r) {
        onEmptyTap = r;
    }

    // ---- the pipette ----------------------------------------------------

    /** The picture without blur, black and white or values: its colours are
     *  the ones taken. */
    void setOriginal(Bitmap b) {
        original = b;
    }

    void setOnTaken(IntConsumer c) {
        onTaken = c;
    }

    /** On: every touch with one finger or the pen takes a colour. */
    void setPipette(boolean on) {
        pipette = on;
        if (!on) dropSample();
    }

    /** SAI has the colour (a tick in the sample, then it goes), or not. */
    void taken(boolean ok) {
        if (picking || sample == 0) return;
        removeCallbacks(forgetSample);
        if (!ok) {
            dropSample();
            return;
        }
        checked = true;
        invalidate();
        postDelayed(forgetSample, CHECK_MS);
    }

    private void startPick(boolean held) {
        removeCallbacks(forgetSample);
        checked = false;
        sample = 0;
        picking = bitmap != null && onTaken != null;
        byHold = held;
    }

    private void dropSample() {
        removeCallbacks(forgetSample);
        picking = byHold = checked = false;
        if (sample == 0) return;
        sample = 0;
        invalidate();
    }

    private void sampleUnder(float x, float y) {
        sampleX = x;
        sampleY = y;
        sample = colorUnder(x, y);
        invalidate();
    }

    /** The picture's own colour under a point of the view; 0 beside it. */
    private int colorUnder(float x, float y) {
        Bitmap shown = bitmap, b = original != null ? original : bitmap;
        if (shown == null || b.isRecycled()) return 0;
        float s = RefLook.fit(getWidth(), getHeight(), shown.getWidth(), shown.getHeight()) * zoom;
        float[] at = RefPick.place(x, y, getWidth() / 2f + panX, getHeight() / 2f + panY, shownTurn(turn), s, flip,
            shown.getWidth(), shown.getHeight());
        if (at[0] < 0 || at[1] < 0 || at[0] >= 1 || at[1] >= 1) return 0;
        int bw = b.getWidth(), bh = b.getHeight(), px = (int) (at[0] * bw), py = (int) (at[1] * bh);
        int r = RefPick.reach(s * shown.getWidth() / bw);
        int x0 = Math.max(0, px - r), y0 = Math.max(0, py - r);
        int w = Math.min(bw - 1, px + r) - x0 + 1, h = Math.min(bh - 1, py + r) - y0 + 1;
        int[] around = new int[w * h];
        b.getPixels(around, 0, w, x0, y0, w, h);
        return RefPick.mean(around, w * h);
    }

    /** The colour as a round sample over the finger, and a small ring at the
     *  very point it is taken from; a tick once SAI has it. */
    private void drawSample(Canvas c) {
        float radius = 26 * dp, edge = 3 * dp;
        float[] at = RefPick.sampleAt(sampleX, sampleY, getWidth(), getHeight(), radius + edge, 62 * dp);
        samplePaint.setStyle(Paint.Style.FILL);
        samplePaint.setColor(Color.argb(0xB0, 0, 0, 0));
        c.drawCircle(at[0], at[1], radius + edge + dp, samplePaint);
        samplePaint.setColor(Color.WHITE);
        c.drawCircle(at[0], at[1], radius + edge, samplePaint);
        samplePaint.setColor(sample);
        c.drawCircle(at[0], at[1], radius, samplePaint);
        if (checked) {
            samplePaint.setColor(RefLook.lightness(sample) > 140 ? Color.BLACK : Color.WHITE);
            samplePaint.setTextSize(26 * dp);
            c.drawText("\u2713", at[0], at[1] + 9 * dp, samplePaint);
        }
        samplePaint.setStyle(Paint.Style.STROKE);
        samplePaint.setStrokeWidth(3 * dp);
        samplePaint.setColor(Color.argb(0xB0, 0, 0, 0));
        c.drawCircle(sampleX, sampleY, 6 * dp, samplePaint);
        samplePaint.setStrokeWidth(1.5f * dp);
        samplePaint.setColor(Color.WHITE);
        c.drawCircle(sampleX, sampleY, 6 * dp, samplePaint);
    }

    /** The picture to show, or null for the hint; the zoom kept when only
     *  its look changed (`sameAspect`). */
    void setBitmap(Bitmap b, boolean keepZoom) {
        if (!keepZoom) { zoom = 1f; panX = 0; panY = 0; turn = 0; }
        if (b == null || !keepZoom) dropSample();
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
        turn = 0;
        invalidate();
    }

    /** The turn as shown: snapped to the nearest quarter turn when close. */
    static float shownTurn(float deg) {
        float q = Math.round(deg / 90f) * 90f;
        return Math.abs(deg - q) <= SNAP_DEG ? q : deg;
    }

    private void turnAt(float deg, float fx, float fy) {
        float before = shownTurn(turn);
        turn += deg;
        float d = (float) Math.toRadians(shownTurn(turn) - before);
        if (d == 0) return;
        /* the point between the fingers stays under them */
        float cx = getWidth() / 2f + panX - fx, cy = getHeight() / 2f + panY - fy;
        float cos = (float) Math.cos(d), sin = (float) Math.sin(d);
        panX = fx + cx * cos - cy * sin - getWidth() / 2f;
        panY = fy + cx * sin + cy * cos - getHeight() / 2f;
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
        c.rotate(shownTurn(turn));
        c.scale(flip ? -s : s, s);
        c.drawBitmap(bitmap, -bitmap.getWidth() / 2f, -bitmap.getHeight() / 2f, paint);
        c.restore();
        if (sample != 0) drawSample(c);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        /* the window's touches never reach the canvas under it */
        getParent().requestDisallowInterceptTouchEvent(true);
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN) {
            if (pipette) startPick(false);
            else dropSample();
        }
        /* a second finger: the picture is moved, no colour taken */
        if (what == MotionEvent.ACTION_POINTER_DOWN || what == MotionEvent.ACTION_CANCEL) dropSample();
        /* two colours taken quickly are no double tap */
        if (!picking || byHold) {
            taps.onTouchEvent(e);
            scaler.onTouchEvent(e);
        }
        if (picking) {
            sampleUnder(e.getX(), e.getY());
            if (what == MotionEvent.ACTION_UP) {
                picking = byHold = false;
                if (sample != 0) {
                    /* it stays until SAI has the colour */
                    postDelayed(forgetSample, WAIT_MS);
                    onTaken.accept(sample);
                }
            }
            lastX = e.getX();
            lastY = e.getY();
            lastAngle = Float.NaN;
            lastPointers = 1;
            return true;
        }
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
        /* the angle between the first two fingers still down */
        float angle = Float.NaN;
        if (counted >= 2) {
            int a = -1, b = -1;
            for (int i = 0; i < n && b < 0; i++) {
                if (e.getActionMasked() == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) continue;
                if (a < 0) a = i; else b = i;
            }
            if (b >= 0) angle = (float) Math.toDegrees(Math.atan2(e.getY(b) - e.getY(a), e.getX(b) - e.getX(a)));
        }
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && counted == lastPointers && bitmap != null) {
            panX += x - lastX;
            panY += y - lastY;
            if (!Float.isNaN(angle) && !Float.isNaN(lastAngle)) {
                float d = angle - lastAngle;
                if (d > 180) d -= 360;
                if (d < -180) d += 360;
                turnAt(d, x, y);
            }
            invalidate();
        }
        lastX = x;
        lastY = y;
        lastAngle = angle;
        lastPointers = counted;
        return true;
    }
}

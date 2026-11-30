package com.winlator.saipen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * "Draw here" beside the pen feel's curve, as on the Mac (PenScratchView):
 * a stroke thins and thickens with the pen's pressure through the feel, so
 * the taper at a line's ends, what artists care about, can be felt rather
 * than read off a number. NOT SAI's brush: only the width follows.
 *
 * Only the pen (and a mouse) draws; a finger scrolls the page as before.
 * A finished stroke stays 1 s, then fades in 1 s (the owner found 2 + 2 s
 * too slow to tell they go); Clear under the pad wipes it at once, and is
 * grey while there is nothing to wipe.
 */
public final class PenFeelPad extends View {
    private static final long HOLD_MS = 1000, FADE_MS = 1000;

    private static final class Stroke {
        final List<float[]> pts = new ArrayList<>();   // x, y, width
        long finished;                                 // 0 while drawing
    }

    private PenPressure.Feel feel = PenPressure.NORMAL;
    private final List<Stroke> strokes = new ArrayList<>();
    private Stroke current;
    private Consumer<Float> onPressure = p -> {};
    private Consumer<Boolean> onEmpty = e -> {};
    private boolean empty = true;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private String hintText = "";

    public PenFeelPad(Context c, AttributeSet a) {
        super(c, a);
        dp = getResources().getDisplayMetrics().density;
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setColor(0xffe8eaed);
        hint.setColor(0x80ffffff);
        hint.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        hint.setTextAlign(Paint.Align.CENTER);
    }

    void setFeel(PenPressure.Feel f) { feel = f; }
    /** Wipe the pad; a stroke still being drawn goes too. */
    void clear() {
        strokes.clear();
        current = null;
        onPressure.accept(0f);
        tellEmpty();
        invalidate();
    }

    /** Told true when the pad gets empty (cleared, or the last line faded)
     *  and false when a line starts: Clear is grey while there is nothing. */
    void setOnEmpty(Consumer<Boolean> c) {
        onEmpty = c;
        c.accept(empty);
    }

    private void tellEmpty() {
        boolean now = strokes.isEmpty();
        if (now == empty) return;
        empty = now;
        onEmpty.accept(now);
    }
    void setHint(String s) { hintText = s; invalidate(); }
    /** The pen's own pressure as it draws, 0 when it lifts (for the curve's dot). */
    void setOnPressure(Consumer<Float> c) { onPressure = c; }

    private float width(float pressure) {
        return 1.5f * dp + Math.min(1f, PenPressure.apply(pressure, feel)) * 10 * dp;
    }

    private static boolean draws(MotionEvent e) {
        int t = e.getToolType(0);
        return t == MotionEvent.TOOL_TYPE_STYLUS || t == MotionEvent.TOOL_TYPE_ERASER || t == MotionEvent.TOOL_TYPE_MOUSE;
    }

    private static float pressure(MotionEvent e, int h) {
        if (e.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE) return 1f;
        return h < 0 ? e.getPressure() : e.getHistoricalPressure(h);
    }

    private void add(float x, float y, float p) {
        current.pts.add(new float[] {x, y, width(p)});
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!draws(e)) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                current = new Stroke();
                strokes.add(current);
                tellEmpty();
                add(e.getX(), e.getY(), pressure(e, -1));
                onPressure.accept(pressure(e, -1));
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (current == null) return false;
                for (int k = 0; k < e.getHistorySize(); k++)
                    add(e.getHistoricalX(k), e.getHistoricalY(k), pressure(e, k));
                add(e.getX(), e.getY(), pressure(e, -1));
                onPressure.accept(pressure(e, -1));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (current == null) return false;
                current.finished = SystemClock.uptimeMillis();
                current = null;
                onPressure.accept(0f);
                invalidate();
                return true;
        }
        return false;
    }

    private static float alpha(Stroke s, long now) {
        if (s.finished == 0) return 1f;
        long age = now - s.finished - HOLD_MS;
        return age <= 0 ? 1f : Math.max(0f, 1f - (float) age / FADE_MS);
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        if (strokes.removeIf(s -> alpha(s, now) <= 0f)) post(this::tellEmpty);
        if (strokes.isEmpty()) {
            c.drawText(hintText, getWidth() / 2f, getHeight() / 2f + hint.getTextSize() / 3, hint);
            return;
        }
        c.save();
        c.clipRect(0, 0, getWidth(), getHeight());
        for (Stroke s : strokes) {
            /* one layer per stroke, so where its pieces overlap it does not
               get darker, and it fades as one line (the Mac's lesson) */
            float a = alpha(s, now);
            if (a < 1f) c.saveLayerAlpha(0, 0, getWidth(), getHeight(), Math.round(a * 255));
            if (s.pts.size() == 1) {
                float[] p = s.pts.get(0);
                ink.setStyle(Paint.Style.FILL);
                c.drawCircle(p[0], p[1], p[2] / 2, ink);
                ink.setStyle(Paint.Style.STROKE);
            }
            for (int i = 1; i < s.pts.size(); i++) {
                float[] p = s.pts.get(i - 1), q = s.pts.get(i);
                ink.setStrokeWidth((p[2] + q[2]) / 2);
                c.drawLine(p[0], p[1], q[0], q[1], ink);
            }
            if (a < 1f) c.restore();
        }
        c.restore();
        /* 20 frames a second is plenty for a fade; it stops once the pad is empty */
        for (Stroke s : strokes) if (s.finished != 0) { postInvalidateDelayed(50); break; }
    }
}

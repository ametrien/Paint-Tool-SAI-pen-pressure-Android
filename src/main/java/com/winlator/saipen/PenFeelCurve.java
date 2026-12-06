package com.winlator.saipen;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * The pen feel as a picture, as on the Mac (GammaCurveView): how hard the
 * pen presses across, what SAI gets up. The dashed diagonal is Normal; the
 * dot is where the pen is right now, while it touches the pad beside it.
 *
 * Drawn through PenPressure.apply, the same function the pen goes through,
 * so the picture cannot drift from what SAI gets.
 */
public final class PenFeelCurve extends View {
    private PenPressure.Feel feel = PenPressure.NORMAL;
    private volatile float live;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint diag = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float dp;

    public PenFeelCurve(Context c, AttributeSet a) {
        super(c, a);
        dp = getResources().getDisplayMetrics().density;
        int accent = accent(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(2 * dp);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(accent);
        diag.setStyle(Paint.Style.STROKE);
        diag.setStrokeWidth(dp);
        diag.setColor(0x55ffffff);
        diag.setPathEffect(new DashPathEffect(new float[] {3 * dp, 3 * dp}, 0));
        dot.setColor(accent);
    }

    static int accent(Context c) {
        TypedValue v = new TypedValue();
        if (c.getTheme().resolveAttribute(android.R.attr.colorAccent, v, true) && v.type >= TypedValue.TYPE_FIRST_COLOR_INT
            && v.type <= TypedValue.TYPE_LAST_COLOR_INT) return v.data;
        return 0xff4fa3e0;
    }

    void setFeel(PenPressure.Feel f) {
        if (f.equals(feel)) return;
        feel = f;
        invalidate();
    }

    /** The pen's own pressure right now, 0 when it is up. From any thread
     *  (the floating panel follows SAI's pen); drawn once per frame at most. */
    void setLive(float p) {
        if (p == live) return;
        live = p;
        postInvalidateOnAnimation();
    }

    @Override protected void onDraw(Canvas c) {
        float pad = 6 * dp;
        float l = pad, t = pad, w = getWidth() - 2 * pad, h = getHeight() - 2 * pad;
        if (w <= 0 || h <= 0) return;
        c.drawLine(l, t + h, l + w, t, diag);
        /* 120 points: the lightest touch makes a corner that fewer round off */
        path.rewind();
        for (int i = 0; i <= 120; i++) {
            float x = i / 120f, y = Math.min(1f, PenPressure.apply(x, feel));
            if (i == 0) path.moveTo(l, t + h);
            else path.lineTo(l + x * w, t + h - y * h);
        }
        c.drawPath(path, line);
        if (live > 0.001f) {
            float x = Math.min(1f, live), y = Math.min(1f, PenPressure.apply(live, feel));
            c.drawCircle(l + x * w, t + h - y * h, 4 * dp, dot);
        }
    }
}

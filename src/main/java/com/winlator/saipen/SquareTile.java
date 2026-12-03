package com.winlator.saipen;

import android.content.Context;
import android.content.res.Configuration;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * A start-screen button's square: as wide as its column lets it, but never
 * more than 120 dp lying sideways (140 dp standing), and as tall as it is
 * wide. The light icon square inside is 58 % of the side, the drawing in it
 * keeps about a quarter of that as a margin. A badge after the icon (days
 * in a row on Stats) sits where its layout_gravity says. Same sizes as
 * design/menu-tiles/prototype.html.
 */
public class SquareTile extends FrameLayout {
    static final int MAX_DP_LYING = 120, MAX_DP_STANDING = 140;
    static final float ICON = 0.58f, ICON_PADDING = 0.24f;

    public SquareTile(Context context) { super(context); }
    public SquareTile(Context context, AttributeSet attrs) { super(context, attrs); }

    /** The side for a column this wide (px), capped by the orientation's maximum (px). */
    static int side(int width, int max) {
        return width <= 0 ? max : Math.min(width, max);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        boolean lying = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int max = Math.round((lying ? MAX_DP_LYING : MAX_DP_STANDING) * density);
        int width = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED ? 0 : MeasureSpec.getSize(widthMeasureSpec);
        int side = side(width, max);
        int icon = Math.round(side * ICON);
        int pad = Math.round(icon * ICON_PADDING);
        int exact = MeasureSpec.makeMeasureSpec(icon, MeasureSpec.EXACTLY);
        /* the first child is the icon; any other (the Stats badge) keeps its own size */
        int fit = MeasureSpec.makeMeasureSpec(side, MeasureSpec.AT_MOST);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (i > 0) {
                /* its own size from the layout (a 14 dp dot, a wrap_content badge) */
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                child.measure(getChildMeasureSpec(fit, 0, lp.width), getChildMeasureSpec(fit, 0, lp.height));
                continue;
            }
            if (child.getPaddingLeft() != pad || child.getPaddingTop() != pad) child.setPadding(pad, pad, pad, pad);
            child.measure(exact, exact);
        }
        setMeasuredDimension(side, side);
    }
}

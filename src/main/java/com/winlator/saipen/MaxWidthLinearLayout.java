package com.winlator.saipen;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

/**
 * A column that is never wider than 640 dp (or what {@link #setMaxDp} says): on a wide screen (a tablet held
 * sideways) the cards keep a phone-like width instead of stretching edge to
 * edge. The cap is worked out on every measure from the width the parent
 * really gives, so a turn of the screen, split screen or a return from SAI's
 * landscape window can't leave the column wider than the screen.
 */
public class MaxWidthLinearLayout extends LinearLayout {
    static final int MAX_DP = 640;
    private int maxDp = MAX_DP;

    public MaxWidthLinearLayout(Context context) { super(context); }
    public MaxWidthLinearLayout(Context context, AttributeSet attrs) { super(context, attrs); }

    /** The start screen lying sideways is wider than a phone column (SaiPenPages). */
    public void setMaxDp(int dp) {
        if (dp == maxDp) return;
        maxDp = dp;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int max = Math.round(maxDp * getResources().getDisplayMetrics().density);
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && width > max)
            widthMeasureSpec = MeasureSpec.makeMeasureSpec(max, MeasureSpec.getMode(widthMeasureSpec));
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}

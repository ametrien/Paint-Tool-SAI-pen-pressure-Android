package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;

/**
 * The scroll bar of SAI's column of panels, found in the picture of its
 * window (SaiColor): with the colour wheel scrolled away, Pen drags the bar
 * up, as a hand would, and back again.
 *
 * It is at the window's right or left edge: a button, the track with the
 * thumb in it, a button, each in one plain colour, over half the height.
 *
 * No Android types: the JVM tests draw bars and check the places.
 */
final class SaiScrollBar {
    /** How far in from the window's edge the bar is looked for. */
    private static final int EDGE = 48;
    private static final int RUN_MIN = 6, GAP_MAX = 4, THUMB_MIN = 24, SAME = 6;

    /** The bar's middle, the track's first row, the thumb's first and last. */
    final int x, trackTop, thumbTop, thumbBottom;

    private SaiScrollBar(int x, int trackTop, int thumbTop, int thumbBottom) {
        this.x = x;
        this.trackTop = trackTop;
        this.thumbTop = thumbTop;
        this.thumbBottom = thumbBottom;
    }

    /** The same bar in a cut-out of the picture that starts at column `left`. */
    SaiScrollBar in(int left) {
        return new SaiScrollBar(x - left, trackTop, thumbTop, thumbBottom);
    }

    /** The bar at the window's right edge, or its left one; null: none. */
    static SaiScrollBar find(int[] px, int w, int h, boolean right) {
        SaiScrollBar first = null, last = null;
        for (int i = 0; i < Math.min(EDGE, w); i++) {
            SaiScrollBar b = at(px, w, h, right ? w - 1 - i : i);
            if (b != null && first == null) first = b;
            if (b != null && (last == null || b.thumbTop == first.thumbTop && b.thumbBottom == first.thumbBottom)) last = b;
            else if (first != null && b == null && i > EDGE / 2) break;
        }
        return first == null ? null : new SaiScrollBar((first.x + last.x) / 2, first.trackTop, first.thumbTop, first.thumbBottom);
    }

    private static SaiScrollBar at(int[] px, int w, int h, int x) {
        /* the plain stretches from top to bottom: first row, last row, colour */
        List<int[]> runs = new ArrayList<>();
        for (int y = 0; y < h; ) {
            int c = px[y * w + x] & 0xFFFFFF, e = y + 1;
            while (e < h && (px[e * w + x] & 0xFFFFFF) == c) e++;
            if (e - y >= RUN_MIN) runs.add(new int[] {y, e - 1, c});
            y = e;
        }
        for (int i = 0; i + 3 < runs.size(); i++) {
            int[] button = runs.get(i);
            boolean above = !same(runs.get(i + 1), button);
            int t = above ? i + 2 : i + 1;
            int[] first = runs.get(i + 1), thumb = runs.get(t), after = runs.get(t + 1);
            boolean below = !same(after, thumb) && !same(after, button);
            int end = below ? t + 2 : t + 1;
            if (!above && !below || end >= runs.size() || thumb[1] - thumb[0] + 1 < THUMB_MIN) continue;
            if (above && (same(first, thumb) || below && !same(first, after)) || !same(runs.get(end), button)) continue;
            if (runs.get(end)[0] - first[0] < h / 2) continue;
            boolean close = true;
            for (int j = i; j < end; j++) if (runs.get(j + 1)[0] - runs.get(j)[1] - 1 > GAP_MAX) close = false;
            if (close) return new SaiScrollBar(x, first[0], thumb[0], thumb[1]);
        }
        return null;
    }

    private static boolean same(int[] a, int[] b) {
        return SaiColorWheel.apart(a[2], b[2]) <= SAME;
    }
}

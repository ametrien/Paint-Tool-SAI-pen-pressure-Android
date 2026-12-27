package com.winlator.saipen;

/**
 * The pipette over a reference picture (RefImageView): which part of the
 * picture is under the finger, and which colour that is. The picture may be
 * moved, zoomed, turned and flipped in its window.
 *
 * No Android types: the JVM tests check the places and the colours.
 */
public final class RefPick {
    private RefPick() {}

    /**
     * The place under (vx, vy) in the view, as shares of the picture's width
     * and height (0 to 1 is inside), the way RefImageView draws it: middle at
     * (midX, midY), turned by `degrees`, `scale` view pixels for one of its
     * bw*bh pixels, mirrored first when `flip`.
     */
    public static float[] place(float vx, float vy, float midX, float midY, float degrees, float scale, boolean flip, int bw, int bh) {
        double t = Math.toRadians(degrees);
        float dx = vx - midX, dy = vy - midY;
        float x = (float) (dx * Math.cos(t) + dy * Math.sin(t)) / scale, y = (float) (-dx * Math.sin(t) + dy * Math.cos(t)) / scale;
        if (flip) x = -x;
        return new float[] {x / bw + 0.5f, y / bh + 0.5f};
    }

    /**
     * How many picture pixels round the one under the finger count, each way.
     * A large photo is shown small: one point on the screen is many of its
     * pixels, and one alone may be a speck of noise nobody sees. The colour
     * taken is the one seen: about three screen pixels across. Zoomed in, it
     * is the one pixel under the finger. `shown`: view pixels for one
     * picture pixel.
     */
    public static int reach(float shown) {
        if (!(shown > 0) || shown >= 1) return 0;
        return Math.min(12, Math.round(1.5f / shown));
    }

    /** The mean colour of these pixels (ARGB), clear ones left out; 0 when
     *  there is nothing but clear ones. */
    public static int mean(int[] px, int n) {
        long r = 0, g = 0, b = 0, seen = 0;
        for (int i = 0; i < n; i++) {
            int c = px[i];
            if ((c >>> 24) < 128) continue;
            r += (c >> 16) & 0xFF;
            g += (c >> 8) & 0xFF;
            b += c & 0xFF;
            seen++;
        }
        if (seen == 0) return 0;
        long half = seen / 2;
        return 0xFF000000 | (int) ((r + half) / seen) << 16 | (int) ((g + half) / seen) << 8 | (int) ((b + half) / seen);
    }

    /** Where the round sample is drawn for a touch at (x, y) in a view w*h
     *  large: over the finger, beside it where there is no room above. */
    public static float[] sampleAt(float x, float y, int w, int h, float radius, float away) {
        float cx = x, cy = y - away;
        if (cy < radius) {
            cy = Math.max(radius, y);
            cx = x > w / 2f ? x - away : x + away;
        }
        return new float[] {Math.max(radius, Math.min(w - radius, cx)), Math.max(radius, Math.min(h - radius, cy))};
    }

    /** The width of one button on the window's bar: 44 dp, less only when the
     *  window was made too narrow for all of them. All in pixels. */
    public static int barButton(int room, int buttons, int usual) {
        return buttons <= 0 ? usual : Math.min(usual, Math.max(0, room) / buttons);
    }
}

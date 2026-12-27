package com.winlator.saipen;

/**
 * SAI's colour wheel, found in the picture of its window (SaiColor): the ring
 * of hues and the square of shades in it, and in them the spot that shows a
 * wanted colour. The artist takes a colour from a reference picture, Pen
 * clicks that spot, as a hand would. Only what is on the screen is looked at:
 * nothing of SAI's own (its memory, its code) is read or needed.
 *
 * Every spot is found by the colour it shows, not worked out. So it does not
 * matter how large SAI's interface is, whether it is dark or light, which way
 * round the ring goes, or which HSV/HSL Mode SAI mixes the shades with.
 *
 * No Android types: the JVM tests draw wheels and check the spots.
 */
public final class SaiColorWheel {
    /** The smallest ring looked for, in pixels from its middle. */
    static final int RADIUS_MIN = 24;
    /** The middle of the ring's band and its edges, as shares of the ring's
     *  outer radius (SAI: 96 to 120 pixels at 150 %). */
    private static final float BAND = 0.9f, BAND_IN = 0.83f, BAND_OUT = 0.97f;
    /** Half the square, as a share of the ring's outer radius (65 of 120). */
    private static final float HALF = 0.542f;
    /** Neighbours further apart than this are an edge or SAI's round marker,
     *  not the square's slow change of shade. */
    static final int STEP = 14;
    /** A shade this near is the colour: no eye sees 2 of 255. */
    static final int GOOD = 2;
    /** SAI's marker hides some 10 degrees of the ring; more than this is
     *  missing when the ring is scrolled partly away. */
    private static final float GAP = 24;

    /** The ring's middle and outer radius; the square's edges, the last
     *  pixel of it on each side. */
    public final float cx, cy, radius;
    public final int left, top, right, bottom;
    /** The whole ring is there; false: scrolled partly out of its panel. */
    public final boolean whole;

    private SaiColorWheel(float cx, float cy, float radius, int left, int top, int right, int bottom, boolean whole) {
        this.cx = cx;
        this.cy = cy;
        this.radius = radius;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.whole = whole;
    }

    /** A pixel to click, and how far its colour is from the wanted one. */
    public static final class Spot {
        public final int x, y;
        /** For a shade: the largest difference of red, green or blue (0 to
         *  255). */
        public final int off;

        Spot(int x, int y, int off) {
            this.x = x;
            this.y = y;
            this.off = off;
        }
    }

    /** The same wheel in a cut-out of the picture that starts at (x, y). */
    public SaiColorWheel in(int x, int y) {
        return new SaiColorWheel(cx - x, cy - y, radius, left - x, top - y, right - x, bottom - y, whole);
    }

    // ---- colours --------------------------------------------------------

    private static int r(int c) { return (c >> 16) & 0xFF; }
    private static int g(int c) { return (c >> 8) & 0xFF; }
    private static int b(int c) { return c & 0xFF; }

    static int max(int c) { return Math.max(r(c), Math.max(g(c), b(c))); }
    static int min(int c) { return Math.min(r(c), Math.min(g(c), b(c))); }

    /** A hue at its fullest, as in the ring: one part full, one part none. */
    private static boolean full(int c) {
        return max(c) >= 248 && min(c) <= 8;
    }

    /** 0 to 360; NaN for a grey, which has none. */
    static float hue(int c) {
        int max = max(c), min = min(c), d = max - min;
        if (d == 0) return Float.NaN;
        float h = max == r(c) ? (g(c) - b(c)) / (float) d
            : max == g(c) ? 2 + (b(c) - r(c)) / (float) d
            : 4 + (r(c) - g(c)) / (float) d;
        return (h * 60 + 360) % 360;
    }

    /** The way round from a to b, -180 to 180. */
    static float turn(float a, float b) {
        float d = (b - a) % 360;
        return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    /** The largest difference of red, green or blue. */
    static int apart(int a, int c) {
        return Math.max(Math.abs(r(a) - r(c)), Math.max(Math.abs(g(a) - g(c)), Math.abs(b(a) - b(c))));
    }

    // ---- the wheel --------------------------------------------------------

    /** The colour wheel in a picture of w*h pixels (0xRRGGBB, the top byte
     *  ignored); null if there is none, or less than half of it. */
    public static SaiColorWheel find(int[] px, int w, int h) {
        /* patches of full hues, looked at in every second row and column */
        int gw = w / 2, gh = h / 2;
        if (gw < 2 || gh < 2) return null;
        boolean[] mask = new boolean[gw * gh];
        for (int y = 0; y < gh; y++)
            for (int x = 0, i = 2 * y * w; x < gw; x++, i += 2) mask[y * gw + x] = full(px[i]);
        int[] stack = new int[1024];
        SaiColorWheel best = null;
        for (int start = 0; start < mask.length; start++) {
            if (!mask[start]) continue;
            int minX = gw, maxX = -1, minY = gh, maxY = -1, n = 0;
            int top = 0;
            stack[top++] = start;
            mask[start] = false;
            while (top > 0) {
                int i = stack[--top], x = i % gw, y = i / gw;
                n++;
                if (x < minX) minX = x;
                if (x > maxX) maxX = x;
                if (y < minY) minY = y;
                if (y > maxY) maxY = y;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= gw || ny >= gh || !mask[ny * gw + nx]) continue;
                        mask[ny * gw + nx] = false;
                        if (top == stack.length) stack = java.util.Arrays.copyOf(stack, top * 2);
                        stack[top++] = ny * gw + nx;
                    }
                }
            }
            /* as wide as high, or less high when scrolled partly away */
            float r = maxX - minX + 1;
            if (r < RADIUS_MIN || (maxY - minY + 1) > r * 1.06f + 2) continue;
            /* a ring's share of its box: 0.28; a filled patch has much more */
            if (n > 0.40f * r * r) continue;
            SaiColorWheel found = ring(px, w, h, 2 * minX, 2 * maxX + 1, 2 * minY, 2 * maxY + 1);
            if (found != null && (best == null || found.radius > best.radius)) best = found;
        }
        return best;
    }

    /** Whether the patch in this box is the ring: the hues go round once.
     *  Cut at the top or the bottom, its middle is where it is widest. */
    private static SaiColorWheel ring(int[] px, int w, int h, int x0, int x1, int y0, int y1) {
        float r = (x1 - x0 + 1) / 2f, cx = (x0 + x1) / 2f;
        boolean whole = y1 - y0 + 1 >= 2 * r * 0.97f;
        float[] middles = whole ? new float[] {(y0 + y1) / 2f} : new float[] {y1 - r + 0.5f, y0 + r - 0.5f};
        for (float cy : middles) {
            int seen = 0;
            float[] with = new float[72], against = new float[72];
            for (int k = 0; k < 72; k++) {
                double a = Math.toRadians(k * 5);
                int x = Math.round(cx + BAND * r * (float) Math.sin(a)), y = Math.round(cy - BAND * r * (float) Math.cos(a));
                if (x < 0 || y < Math.max(0, y0) || x >= w || y > Math.min(h - 1, y1) || !full(px[y * w + x])) continue;
                float hue = hue(px[y * w + x]);
                with[seen] = hue - k * 5;
                against[seen++] = hue + k * 5;
            }
            /* half the ring at least; a few may be under SAI's marker */
            if (seen < 36 || Math.max(alike(with, seen), alike(against, seen)) < 0.85f * seen) continue;
            return square(px, w, h, cx, cy, r, y0, y1, whole);
        }
        return null;
    }

    /** How many of the turns are the same, give or take 6 degrees. */
    private static int alike(float[] turns, int n) {
        int best = 0;
        for (int i = 0; i < n; i += 5) {
            int same = 0;
            for (int j = 0; j < n; j++) if (Math.abs(turn(turns[i], turns[j])) <= 6) same++;
            best = Math.max(best, same);
        }
        return best;
    }

    /** The square's edges: from the middle outwards, the first sharp step
     *  that most of the lines agree on (the marker is in the way of some).
     *  Null without a square: a ring of hues in someone's picture. */
    private static SaiColorWheel square(int[] px, int w, int h, float cx, float cy, float r, int y0, int y1, boolean whole) {
        int mx = Math.round(cx), my = Math.round(cy), usual = Math.round(HALF * r - 0.5f), seen = 0;
        int[] at = {edge(px, w, h, mx, my, 1, 0, r), edge(px, w, h, mx, my, -1, 0, r),
            edge(px, w, h, mx, my, 0, 1, r), edge(px, w, h, mx, my, 0, -1, r)};
        for (int i = 0; i < 4; i++) {
            if (at[i] >= 0) seen++;
            else at[i] = usual;
        }
        if (seen < (whole ? 3 : 2)) return null;
        return new SaiColorWheel(cx, cy, r, mx - at[1], Math.max(my - at[3], y0), mx + at[0], Math.min(my + at[2], y1), whole);
    }

    /** How far out the square's edge is on one side; -1 when none is seen. */
    private static int edge(int[] px, int w, int h, int mx, int my, int dx, int dy, float r) {
        int from = (int) (0.4f * r), to = (int) (0.75f * r), usual = Math.round(HALF * r - 0.5f);
        int[] votes = new int[to + 1];
        for (int k = -5; k <= 5; k++) {
            int side = Math.round(k * 0.09f * r);
            int x = mx + dy * side, y = my + dx * side;
            for (int d = from; d < to; d++) {
                int ax = x + dx * d, ay = y + dy * d, bx = ax + dx, by = ay + dy;
                if (ax < 0 || ay < 0 || bx < 0 || by < 0 || ax >= w || ay >= h || bx >= w || by >= h) break;
                if (apart(px[ay * w + ax], px[by * w + bx]) > STEP) {
                    votes[d]++;
                    break;
                }
            }
        }
        int best = -1;
        for (int d = from; d < to; d++)
            if (Math.abs(d - usual) <= 0.08f * r + 2 && votes[d] >= 4 && (best < 0 || votes[d] > votes[best])) best = d;
        return best;
    }

    // ---- the spots --------------------------------------------------------

    /**
     * Where in the ring the hue of `rgb` is; null for a grey, or when that
     * part of the ring is not on the screen. It is between the two hues
     * nearest to it that show, one on either side: so it is found under SAI's
     * marker too, where the next of several similar colours often is. The
     * marker itself has the opposite colour, blue on orange: what does not
     * fit its place in the ring is no part of it.
     */
    public Spot hueSpot(int[] px, int w, int h, int rgb) {
        float want = hue(rgb);
        if (Float.isNaN(want)) return null;
        int y0 = Math.max(0, (int) (cy - radius)), y1 = Math.min(h - 1, (int) (cy + radius) + 1);
        int x0 = Math.max(0, (int) (cx - radius)), x1 = Math.min(w - 1, (int) (cx + radius) + 1);
        float before = -360, after = 360, atBefore = 0, atAfter = 0;
        float[] way = wayRound(px, w, h);
        if (way == null) return null;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if (!inBand(x, y) || !full(px[y * w + x]) || !smooth(px, w, x, y, x0, y0, x1, y1, 3 * STEP)) continue;
                float hue = hue(px[y * w + x]), t = turn(want, hue);
                if (Math.abs(turn(way[0] * angle(x, y) + way[1], hue)) > 6) continue;
                if (t <= 0 && t > before) {
                    before = t;
                    atBefore = angle(x, y);
                }
                if (t >= 0 && t < after) {
                    after = t;
                    atAfter = angle(x, y);
                }
            }
        }
        if (after - before > GAP) return null;
        float at = after == before ? atBefore : atBefore + turn(atBefore, atAfter) * -before / (after - before);
        /* the pixel nearest to that angle, best in the middle of the band */
        float least = Float.MAX_VALUE;
        int bx = -1, by = -1;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if (!inBand(x, y)) continue;
                float off = Math.abs(turn(at, angle(x, y))) + Math.abs((float) Math.hypot(x - cx, y - cy) / radius - BAND);
                if (off >= least) continue;
                least = off;
                bx = x;
                by = y;
            }
        }
        return bx < 0 ? null : new Spot(bx, by, 0);
    }

    /** How the hues go round: 1 or -1 with the angle, and the hue at the
     *  top; as most of the ring says. */
    private float[] wayRound(int[] px, int w, int h) {
        float[] best = null;
        int most = 0;
        for (int way = -1; way <= 1; way += 2) {
            float[] tops = new float[72];
            int n = 0;
            for (int a = 0; a < 360; a += 5) {
                double t = Math.toRadians(a);
                int x = Math.round(cx + BAND * radius * (float) Math.sin(t)), y = Math.round(cy - BAND * radius * (float) Math.cos(t));
                if (x < 0 || y < 0 || x >= w || y >= h || !full(px[y * w + x])) continue;
                tops[n++] = hue(px[y * w + x]) - way * angle(x, y);
            }
            for (int i = 0; i < n; i++) {
                int same = 0;
                for (int j = 0; j < n; j++) if (Math.abs(turn(tops[i], tops[j])) <= 3) same++;
                if (same <= most) continue;
                most = same;
                best = new float[] {way, tops[i]};
            }
        }
        return best;
    }

    private boolean inBand(int x, int y) {
        float at = (float) Math.hypot(x - cx, y - cy) / radius;
        return at >= BAND_IN && at <= BAND_OUT;
    }

    /** The way to a pixel from the wheel's middle: 0 up, 90 right. */
    private float angle(int x, int y) {
        return (float) Math.toDegrees(Math.atan2(x - cx, cy - y));
    }

    /** The hue the square shows now: that of its most colourful pixel. NaN
     *  when nothing colourful is there. */
    float squareHue(int[] px, int w, int h) {
        int x0 = Math.max(0, left), x1 = Math.min(w - 1, right), y0 = Math.max(0, top), y1 = Math.min(h - 1, bottom);
        int most = 48;
        float hue = Float.NaN;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int c = px[y * w + x], d = max(c) - min(c);
                if (d <= most || !smooth(px, w, x, y, x0, y0, x1, y1, STEP)) continue;
                most = d;
                hue = hue(c);
            }
        }
        return hue;
    }

    /** Whether the square has the hue of `rgb` as near as a click in the ring
     *  could bring it. A grey is in every square. */
    boolean showsHue(int[] px, int w, int h, int rgb) {
        int d = max(rgb) - min(rgb);
        if (d == 0) return true;
        /* a pixel of the ring, or one level of the colour if that is more */
        float near = Math.max(60f / (BAND * radius) + 0.2f, 60f / d);
        return Math.abs(turn(hue(rgb), squareHue(px, w, h))) <= near;
    }

    /** How far off the nearest shade in this square may be, its hue being a
     *  little beside the wanted one. More: SAI's marker hides it. */
    int reach(int[] px, int w, int h, int rgb) {
        int d = max(rgb) - min(rgb);
        float beside = d == 0 ? 0 : Math.abs(turn(hue(rgb), squareHue(px, w, h)));
        return GOOD + (Float.isNaN(beside) ? 0 : (int) Math.ceil(beside * d / 60));
    }

    /** Where in the square the shade nearest to `rgb` is. SAI's marker is
     *  passed over: its white and grey are no shades one can take. */
    public Spot shadeSpot(int[] px, int w, int h, int rgb) {
        int x0 = Math.max(0, left), x1 = Math.min(w - 1, right), y0 = Math.max(0, top), y1 = Math.min(h - 1, bottom);
        long best = Long.MAX_VALUE;
        int bx = -1, by = -1;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int c = px[y * w + x];
                int dr = r(c) - r(rgb), dg = g(c) - g(rgb), db = b(c) - b(rgb);
                long d = (long) dr * dr + (long) dg * dg + (long) db * db;
                if (d >= best || !smooth(px, w, x, y, x0, y0, x1, y1, STEP)) continue;
                best = d;
                bx = x;
                by = y;
            }
        }
        return bx < 0 ? null : new Spot(bx, by, apart(px[by * w + bx], rgb));
    }

    /** The square's corner furthest from a spot, a little inside: where the
     *  marker is put when it hides the shade that is wanted. */
    public Spot awayFrom(Spot s) {
        int in = Math.max(1, (right - left) / 12);
        return new Spot(s.x * 2 < left + right ? right - in : left + in, s.y * 2 < top + bottom ? bottom - in : top + in, 0);
    }

    /** Whether SAI's round marker is at a spot: sharp steps close round it,
     *  which the square itself has none of. */
    public boolean markerAt(int[] px, int w, int h, Spot s) {
        int x0 = Math.max(0, left), x1 = Math.min(w - 1, right), y0 = Math.max(0, top), y1 = Math.min(h - 1, bottom);
        int far = Math.max(4, Math.round(radius * 0.09f)), sharp = 0;
        for (int y = Math.max(y0, s.y - far); y <= Math.min(y1, s.y + far); y++)
            for (int x = Math.max(x0, s.x - far); x <= Math.min(x1, s.x + far); x++)
                if (!smooth(px, w, x, y, x0, y0, x1, y1, STEP)) sharp++;
        return sharp >= 2 * far;
    }

    /** No sharp step from this pixel to the four beside it (inside the box). */
    private static boolean smooth(int[] px, int w, int x, int y, int x0, int y0, int x1, int y1, int step) {
        int i = y * w + x, c = px[i];
        return (x == x0 || apart(c, px[i - 1]) <= step) && (x == x1 || apart(c, px[i + 1]) <= step)
            && (y == y0 || apart(c, px[i - w]) <= step) && (y == y1 || apart(c, px[i + w]) <= step);
    }
}

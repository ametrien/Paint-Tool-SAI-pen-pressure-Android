package com.winlator.saipen;

/**
 * How the reference picture is shown (ReferencePanel): blurred, in black
 * and white, cut down to a few values, flipped. Only the look: the picture
 * kept on the tablet is never changed.
 *
 *   blur:   0 (off) to BLUR_MAX steps; a step is a share of the picture's
 *           long side, so the same step looks the same on a small and a big
 *           picture. Close to a Gaussian blur (three box blurs in a row).
 *   grey:   black and white, by how light each colour looks.
 *   values: 0 (off) or 2 to VALUES_MAX flat greys, darkest to lightest: a
 *           value (notan) study. Always grey. The picture's own darkest and
 *           lightest (its 2 % and 98 % points) become black and white first,
 *           so a dim photo still splits into all its values, not one or two.
 *   balance: where the values split, -BALANCE_MAX (more dark) to
 *           BALANCE_MAX (more light), 0 even: moves every cut at once, as
 *           one decides which half tones go with the lights or the shadows.
 *   flip:   mirrored left to right; done when drawing, not here.
 *
 * Blur first, then grey and values: a blurred picture's values are its big
 * shapes, which is what a value study is for.
 *
 * No Android types: the JVM tests check the pixels.
 */
public final class RefLook {
    public static final int BLUR_MAX = 20;
    public static final int VALUES_MAX = 8;
    public static final int BALANCE_MAX = 10;
    /** The blur at BLUR_MAX: this share of the picture's long side. */
    static final float BLUR_AT_MAX = 0.05f;

    public static final RefLook PLAIN = new RefLook(0, false, 0, 0, false);

    public final int blur;
    public final boolean grey;
    public final int values;
    public final int balance;
    public final boolean flip;

    public RefLook(int blur, boolean grey, int values, int balance, boolean flip) {
        this.blur = Math.max(0, Math.min(BLUR_MAX, blur));
        this.grey = grey;
        this.values = values < 2 ? 0 : Math.min(VALUES_MAX, values);
        this.balance = Math.max(-BALANCE_MAX, Math.min(BALANCE_MAX, balance));
        this.flip = flip;
    }

    public RefLook withBlur(int b) { return new RefLook(b, grey, values, balance, flip); }
    public RefLook withGrey(boolean g) { return new RefLook(blur, g, values, balance, flip); }
    public RefLook withValues(int v) { return new RefLook(blur, grey, v, balance, flip); }
    public RefLook withBalance(int b) { return new RefLook(blur, grey, values, b, flip); }
    public RefLook withFlip(boolean f) { return new RefLook(blur, grey, values, balance, f); }

    /** Whether the pixels change (flip does not: it is done when drawing). */
    public boolean changesPixels() {
        return blur > 0 || grey || values > 0;
    }

    /** The same pixels as `o`: no new picture needed for a flip alone. */
    public boolean samePixels(RefLook o) {
        return o != null && o.blur == blur && o.grey == grey && o.values == values
            && (values == 0 || o.balance == balance);
    }

    /** The blur radius in pixels for a picture this big; 0 for none. */
    public static int blurRadius(int step, int w, int h) {
        if (step <= 0) return 0;
        float r = Math.max(w, h) * BLUR_AT_MAX * step / BLUR_MAX;
        return Math.max(1, Math.round(r));
    }

    /** How light a colour looks, 0 to 255 (Rec. 601 weights). */
    static int lightness(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return (r * 299 + g * 587 + b * 114 + 500) / 1000;
    }

    /** A lightness in one of n flat greys, black and white included. */
    static int band(int light, int n) {
        int i = Math.min(n - 1, light * n / 256);
        return Math.round(i * 255f / (n - 1));
    }

    /** The look applied to these pixels (ARGB, w*h), in place. */
    public static void apply(int[] px, int w, int h, RefLook look) {
        if (look == null || w <= 0 || h <= 0) return;
        int r = blurRadius(look.blur, w, h);
        if (r > 0) gaussian(px, w, h, r);
        if (!look.grey && look.values == 0) return;
        int[] map = null;
        if (look.values > 0) {
            /* the picture's own range, then the balance, then the cut */
            int[] range = range(px, w * h);
            map = new int[256];
            for (int l = 0; l < 256; l++) map[l] = band(balanced(stretch(l, range[0], range[1]), look.balance), look.values);
        }
        for (int i = 0; i < w * h; i++) {
            int c = px[i];
            int l = lightness(c);
            if (map != null) l = map[l];
            px[i] = (c & 0xFF000000) | (l << 16) | (l << 8) | l;
        }
    }

    /** The lightness 2 % and 98 % of the way up, clear pixels left out:
     *  a few specks of black or white do not count as the picture's range. */
    static int[] range(int[] px, int n) {
        int[] hist = new int[256];
        int seen = 0;
        for (int i = 0; i < n; i++) {
            if ((px[i] >>> 24) < 16) continue;
            hist[lightness(px[i])]++;
            seen++;
        }
        if (seen == 0) return new int[] {0, 255};
        int cut = seen / 50, lo = 0, hi = 255, sum = 0;
        for (int l = 0; l < 256; l++) {
            sum += hist[l];
            if (sum > cut) { lo = l; break; }
        }
        sum = 0;
        for (int l = 255; l >= 0; l--) {
            sum += hist[l];
            if (sum > cut) { hi = l; break; }
        }
        /* a nearly flat picture is left as it is */
        if (hi - lo < 16) return new int[] {0, 255};
        return new int[] {lo, hi};
    }

    /** lo becomes black, hi white, the rest in between. */
    static int stretch(int l, int lo, int hi) {
        if (l <= lo) return 0;
        if (l >= hi) return 255;
        return Math.round((l - lo) * 255f / (hi - lo));
    }

    /** More light (balance up) or more dark (down): the half tones lifted
     *  or lowered, black and white kept. */
    static int balanced(int l, int balance) {
        if (balance == 0) return l;
        double gamma = Math.pow(2, -balance / (double) (BALANCE_MAX / 2));
        return (int) Math.round(255 * Math.pow(l / 255.0, gamma));
    }

    /** Close to a Gaussian blur of about `r` pixels: three box blurs each
     *  way, each a third of it. */
    static void gaussian(int[] px, int w, int h, int r) {
        int box = Math.max(1, Math.round(r / 1.7f));
        int[] tmp = new int[px.length];
        for (int pass = 0; pass < 3; pass++) {
            boxRows(px, tmp, w, h, box);
            boxColumns(tmp, px, w, h, box);
        }
    }

    /** Each row's pixels the mean of the 2r+1 around them, the edge pixel
     *  repeated past the edges; colours weighted by alpha so that a clear
     *  pixel does not darken its neighbours. */
    static void boxRows(int[] in, int[] out, int w, int h, int r) {
        for (int y = 0; y < h; y++) blurLine(in, out, y * w, 1, w, r);
    }

    static void boxColumns(int[] in, int[] out, int w, int h, int r) {
        for (int x = 0; x < w; x++) blurLine(in, out, x, w, h, r);
    }

    private static void blurLine(int[] in, int[] out, int start, int step, int n, int r) {
        long sa = 0, sr = 0, sg = 0, sb = 0;
        int span = 2 * r + 1;
        for (int k = -r; k <= r; k++) {
            int c = in[start + clamp(k, n) * step];
            int a = c >>> 24;
            sa += a;
            sr += (long) ((c >> 16) & 0xFF) * a;
            sg += (long) ((c >> 8) & 0xFF) * a;
            sb += (long) (c & 0xFF) * a;
        }
        for (int i = 0; i < n; i++) {
            int a = (int) ((sa + span / 2) / span);
            int cr = 0, cg = 0, cb = 0;
            if (sa > 0) {
                cr = (int) ((sr + sa / 2) / sa);
                cg = (int) ((sg + sa / 2) / sa);
                cb = (int) ((sb + sa / 2) / sa);
            }
            out[start + i * step] = (a << 24) | (cr << 16) | (cg << 8) | cb;
            int cOut = in[start + clamp(i - r, n) * step];
            int cIn = in[start + clamp(i + r + 1, n) * step];
            int aOut = cOut >>> 24, aIn = cIn >>> 24;
            sa += aIn - aOut;
            sr += (long) ((cIn >> 16) & 0xFF) * aIn - (long) ((cOut >> 16) & 0xFF) * aOut;
            sg += (long) ((cIn >> 8) & 0xFF) * aIn - (long) ((cOut >> 8) & 0xFF) * aOut;
            sb += (long) (cIn & 0xFF) * aIn - (long) (cOut & 0xFF) * aOut;
        }
    }

    private static int clamp(int i, int n) {
        return i < 0 ? 0 : i >= n ? n - 1 : i;
    }

    /** How many times smaller a picture is read (a power of two) so its long
     *  side is at most `max`. */
    public static int sampleSize(int w, int h, int max) {
        int s = 1;
        while (Math.max(w, h) / s > max) s *= 2;
        return s;
    }

    /** The scale that fits a w*h picture whole into a vw*vh view. */
    public static float fit(int vw, int vh, int w, int h) {
        if (w <= 0 || h <= 0 || vw <= 0 || vh <= 0) return 1f;
        return Math.min(vw / (float) w, vh / (float) h);
    }
}

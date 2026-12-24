package com.winlator.saipen;

import android.content.SharedPreferences;

/**
 * "Pen pressure" on SAI Pen's screen: the pen feel, ported from the macOS
 * app (PressureCore.feel / PenFeelCore). Three numbers bend Android's 0..1
 * pressure before it is sent to SAI:
 *
 *   gamma   the shape. 1 is the pen as it is; below 1 softer (a light press
 *           already gives a strong line), 0 no pressure at all (every touch
 *           full width); above 1 firmer (lean on it for a full line).
 *   floor   a press at or below this sends nothing, so a graze makes no dot.
 *   fullAt  a press at or above this is already a full line.
 *
 * Order matters, as on the Mac: the floor..fullAt window is cut out first and
 * stretched back to 0..1, then gamma shapes it. A full press stays full.
 *
 * Kept as whole hundredths in the preferences (the sliders step by 0.01).
 * Read when SAI starts (XServerDisplayActivity), and again whenever they
 * change while SAI is open (the Pen tab over SAI, its Cancel), so a change
 * is in use from the next pen point on.
 */
public final class PenPressure {
    private PenPressure() {}

    /** The old 0..10 "softer" slider (0.5.x); read once to carry it over. */
    public static final String PREF_SOFTNESS = "saipen_pen_softness";
    public static final String PREF_GAMMA = "saipen_pen_gamma";
    public static final String PREF_FLOOR = "saipen_pen_floor";
    public static final String PREF_FULL_AT = "saipen_pen_full_at";
    /** The stroke start wait in ms (PenInput.down), 0 = Off. Not part of
     *  the feel: presets and Back to default leave it alone. */
    public static final String PREF_START_WAIT = "saipen_pen_start_wait_ms";
    /** Its slider: 0..START_WAIT_MAX ms in steps of START_WAIT_STEP. */
    public static final int START_WAIT_MAX = 80, START_WAIT_STEP = 5;

    /** Slider ranges in hundredths, the same as the Mac's clamped(). */
    public static final int GAMMA_MAX = 250, FLOOR_MAX = 30, FULL_AT_MIN = 50;

    /** The old slider: step 10 was exponent 0.4. */
    static final int OLD_MAX_SOFTNESS = 10;
    static final float OLD_MIN_EXPONENT = 0.4f;

    /** One feel, in hundredths. Immutable. */
    public static final class Feel {
        public final int gamma, floor, fullAt;

        public Feel(int gamma, int floor, int fullAt) {
            int g = Math.max(0, Math.min(GAMMA_MAX, gamma));
            int f = Math.max(0, Math.min(FLOOR_MAX, floor));
            int c = Math.max(FULL_AT_MIN, Math.min(100, fullAt));
            if (f >= c) { g = 100; f = 0; c = 100; }     // corrupt: back to Normal
            this.gamma = g; this.floor = f; this.fullAt = c;
        }

        public boolean isNormal() { return equals(NORMAL); }

        @Override public boolean equals(Object o) {
            if (!(o instanceof Feel)) return false;
            Feel x = (Feel) o;
            return gamma == x.gamma && floor == x.floor && fullAt == x.fullAt;
        }

        @Override public int hashCode() { return (gamma * 31 + floor) * 131 + fullAt; }

        @Override public String toString() { return gamma + "/" + floor + "/" + fullAt; }
    }

    public static final Feel NORMAL = new Feel(100, 0, 100);

    /** The Mac's presets, by what people do rather than by stiffness. Names
     *  and hints are string resources, in the same order. */
    public static final Feel[] PRESETS = {
        NORMAL,
        new Feel(75, 0, 85),     // Light hand
        new Feel(120, 5, 100),   // Inking
        new Feel(90, 2, 95),     // Painting
        new Feel(135, 3, 100),   // Heavy hand
    };

    /** The preset this feel is, or -1 for Custom. */
    public static int presetIndex(Feel f) {
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i].equals(f)) return i;
        return -1;
    }

    private static volatile float gamma = 1f, floor = 0f, fullAt = 1f;

    /** The feel SAI's session uses from now on. */
    public static void set(Feel f) {
        gamma = f.gamma / 100f;
        floor = f.floor / 100f;
        fullAt = f.fullAt / 100f;
    }

    /** The saved feel; a 0.5.x softness step carries over as its gamma. */
    public static Feel read(SharedPreferences p) {
        if (!p.contains(PREF_GAMMA) && p.contains(PREF_SOFTNESS))
            return fromOldStep(p.getInt(PREF_SOFTNESS, 0));
        return new Feel(p.getInt(PREF_GAMMA, FirstRun.PEN_GAMMA),
                        p.getInt(PREF_FLOOR, FirstRun.PEN_FLOOR),
                        p.getInt(PREF_FULL_AT, FirstRun.PEN_FULL_AT));
    }

    public static void write(SharedPreferences.Editor e, Feel f) {
        e.putInt(PREF_GAMMA, f.gamma).putInt(PREF_FLOOR, f.floor).putInt(PREF_FULL_AT, f.fullAt)
         .remove(PREF_SOFTNESS);
    }

    private static volatile int startWaitMs = 0;

    /** How long a touch-down holds back its click (PenInput), 0 = no wait. */
    public static int startWaitMs() { return startWaitMs; }

    public static void setStartWait(int ms) { startWaitMs = clampStartWait(ms); }

    public static int readStartWait(SharedPreferences p) {
        return clampStartWait(p.getInt(PREF_START_WAIT, 0));
    }

    /** 0..START_WAIT_MAX, on a step. */
    static int clampStartWait(int ms) {
        int m = Math.max(0, Math.min(START_WAIT_MAX, ms));
        return Math.round((float) m / START_WAIT_STEP) * START_WAIT_STEP;
    }

    /* held here: SharedPreferences keeps its listeners only weakly */
    private static SharedPreferences.OnSharedPreferenceChangeListener follow;

    /** Called when SAI starts: the saved feel (and stroke start wait and pen direction), and from then on every change
     *  to it (the Pen tab over SAI saves as it goes; its Cancel puts the
     *  old values back). */
    public static synchronized void load(SharedPreferences p) {
        set(read(p));
        setStartWait(readStartWait(p));
        PenDirection.setOn(PenDirection.read(p));
        if (follow == null) follow = (prefs, key) -> {
            if (key == null || isFeelKey(key)) set(read(prefs));
            if (key == null || PREF_START_WAIT.equals(key)) setStartWait(readStartWait(prefs));
            if (key == null || PenDirection.PREF.equals(key)) PenDirection.setOn(PenDirection.read(prefs));
        };
        p.unregisterOnSharedPreferenceChangeListener(follow);
        p.registerOnSharedPreferenceChangeListener(follow);
    }

    /** One of the preferences the feel is kept in. */
    static boolean isFeelKey(String key) {
        return PREF_GAMMA.equals(key) || PREF_FLOOR.equals(key) || PREF_FULL_AT.equals(key)
            || PREF_SOFTNESS.equals(key);
    }

    static Feel fromOldStep(int step) {
        return new Feel(gammaForStep(step), 0, 100);
    }

    // --- the Softness slider, first in the row, as before 0.5.6 (owner) ---
    // Steps 0..10 are shapes 1.00 down to 0.40, 0.06 apart: the same curves
    // the old slider gave. It moves the shape only; floor and full stay.

    public static final int MAX_SOFTNESS = OLD_MAX_SOFTNESS;

    /** The shape, in hundredths, for a Softness step (out of range clamped). */
    public static int gammaForStep(int step) {
        int s = Math.max(0, Math.min(MAX_SOFTNESS, step));
        return Math.round(100f * (1f - (1f - OLD_MIN_EXPONENT) * s / MAX_SOFTNESS));
    }

    /** Where the Softness slider stands for this shape: the nearest step;
     *  a firmer shape stands at Normal. */
    public static int softnessStep(Feel f) {
        int best = 0;
        for (int s = 1; s <= MAX_SOFTNESS; s++)
            if (Math.abs(gammaForStep(s) - f.gamma) < Math.abs(gammaForStep(best) - f.gamma)) best = s;
        return best;
    }

    /** The feel is only a Softness step: nothing from More is in it. */
    public static boolean onlySoftness(Feel f) {
        return f.floor == 0 && f.fullAt == 100 && gammaForStep(softnessStep(f)) == f.gamma;
    }

    /** This feel with the shape of a Softness step. */
    public static Feel withSoftness(Feel f, int step) {
        return new Feel(gammaForStep(step), f.floor, f.fullAt);
    }

    /** Who wants to see the pen's pressure as SAI's pen goes (the floating
     *  panel's curve, PenPanel), or null: then a pen point costs one read. */
    public interface Live { void pressure(float raw); }
    private static volatile Live live;

    static void setLive(Live l) { live = l; }

    /** Android's pressure (0..1, a little above 1 on some pens) through the
     *  feel: SAI's pen (PenInput) for every point it sends. */
    public static float apply(float pressure) {
        Live l = live;
        if (l != null) l.pressure(pressure);
        return apply(pressure, gamma, floor, fullAt);
    }

    /** SAI's pen is up (PenInput): the live dot goes. */
    public static void lifted() {
        Live l = live;
        if (l != null) l.pressure(0f);
    }

    public static float apply(float pressure, Feel f) {
        return apply(pressure, f.gamma / 100f, f.floor / 100f, f.fullAt / 100f);
    }

    static float apply(float pressure, float g, float lo, float hi) {
        if (Float.isNaN(pressure) || pressure <= 0f) return 0f;
        float x = pressure;
        if (lo > 0f || hi < 1f) {
            if (lo >= hi) return Math.min(1f, pressure);      // corrupt: pass through
            if (pressure <= lo) return 0f;
            x = Math.min(1f, (pressure - lo) / (hi - lo));
        } else if (g == 1f) {
            return pressure;          // Normal: exactly what the pen says, even above 1
        }
        if (g == 1f || x >= 1f) return x;
        return (float) Math.pow(x, Math.max(0f, g));
    }

    /** What a press of `pressure` gives with this feel, in whole percent. */
    public static int percentFor(float pressure, Feel f) {
        return Math.round(100f * Math.min(1f, apply(pressure, f)));
    }
}

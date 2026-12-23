package com.winlator.saipen;

/**
 * "Freeze protection" (experimental, off by default): SAI's threads hand
 * their work to each other in order.
 *
 * An x86 program may count on another thread seeing its writes in the order
 * they were made; an ARM processor does not promise that. Box64 can keep the
 * order (BOX64_DYNAREC_STRONGMEM), but the fast presets, Pen's own among
 * them, leave it out. A thread could then see "ready" before the work that
 * belongs to it, and wait or go round for good. That is one possible cause
 * of SAI's freezes (issues #12 and #21) and NOT a proven one: the switch is
 * there to find out, with people whose SAI freezes often.
 *
 * STRONGMEM=1 alone is nearly no protection: with WEAKBARRIER=2, as in the
 * fast presets, Box64 leaves out the barrier after the last write. A model on
 * a Mac (ARM), 5 x 24,576,000 hand-overs, stale data seen: 151,802 with
 * neither, 978,163 with 1 and 2, 303 with 1 and 1. So: far fewer, not none.
 *
 * What it costs (Tab S6 Lite, 2026-12-23, an empty canvas): a step of a
 * two-finger zoom took 95 ms instead of 55, and SAI's processor time for a
 * gesture grew by 16 %. Pen lines are not measured yet.
 *
 * It goes to SAI with the start itself (EXTRA on XServerDisplayActivity's
 * intent, winlator.patch), never into the container's saved variables: so
 * nothing stays behind once it is off, or once an older Pen is put back.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class HandOver {
    public static final String PREF = "saipen_hand_over";
    public static final boolean ON_BY_DEFAULT = false;
    /** The variables for this start only, "NAME=value NAME=value"; missing while the switch is off. */
    public static final String EXTRA = "saipen_env";
    public static final String STRONGMEM = "BOX64_DYNAREC_STRONGMEM";
    public static final String WEAKBARRIER = "BOX64_DYNAREC_WEAKBARRIER";

    private HandOver() {}

    /**
     * What to add for a start with the switch on; "" when there is nothing
     * to add. It only ever makes the order stricter: a stricter preset, or a
     * value someone set in the container by hand, stays.
     *
     * @param env  what SAI gets anyway, a later value over an earlier one:
     *             Box64's preset, then the container's own variables
     * @param test the speed tests' property (DebugEnv.PROP); a test that
     *             names one of the two decides for itself
     */
    public static String forStart(String env, String test) {
        if (last(test, STRONGMEM) != null || last(test, WEAKBARRIER) != null) return "";
        StringBuilder out = new StringBuilder();
        /* a value that is missing or no number is said outright, not left to Box64's default */
        if (number(last(env, STRONGMEM), 0) < 1) out.append(STRONGMEM).append("=1");
        if (number(last(env, WEAKBARRIER), 2) > 1) {
            if (out.length() > 0) out.append(' ');
            out.append(WEAKBARRIER).append("=1");
        }
        return out.toString();
    }

    /** The speed log's line. `extra`: EXTRA of this start, null while the switch is off. */
    public static String words(String extra) {
        if (extra == null) return "freeze protection: off";
        return "freeze protection: on" + (extra.isEmpty() ? " (nothing to add to Box64's settings)" : " (" + extra + ")");
    }

    /** Whether SAI was started with it, by that session's speed log. Such a
     *  session is slower for a reason of its own: it is kept out of the
     *  comparisons of other settings (CoresCompare, SpeedHistory). */
    static boolean wasOn(String log) {
        return ("\n" + log).contains("\nfreeze protection: on");
    }

    /** The last value of `name` in "NAME=value NAME=value", or null. */
    private static String last(String env, String name) {
        String found = null;
        for (String part : (env == null ? "" : env).trim().split("\\s+")) {
            if (part.startsWith(name + "=")) found = part.substring(name.length() + 1);
        }
        return found;
    }

    private static int number(String value, int otherwise) {
        if (value == null || !value.matches("[0-9]{1,3}")) return otherwise;
        return Integer.parseInt(value);
    }
}

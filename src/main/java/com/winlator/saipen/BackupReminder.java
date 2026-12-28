package com.winlator.saipen;

/**
 * When to suggest "Save all my settings as a zip": now and then on the start
 * screen, and before changing to another SAI, since all of them share the same
 * tools and brushes.
 *
 * Seldom on purpose: a month after the last copy or the last "Not now", and a
 * month after Pen first saw the settings, never on the first day.
 *
 * No Android types: the launcher keeps the times, the JVM tests check the rules.
 */
public final class BackupReminder {
    private static final long DAY_MS = 86_400_000L;
    static final long EVERY_MS = 30 * DAY_MS;
    /** A copy this fresh is good enough before changing SAI. */
    static final long FRESH_MS = 7 * DAY_MS;

    private BackupReminder() {}

    /** Since when the month counts: `since` if it can be true, else now
     *  (nothing noted yet, or the device's clock was put back). */
    public static long since(long now, long since) {
        return since <= 0 || since > now ? now : since;
    }

    /** Time for the reminder on the start screen? */
    public static boolean due(long now, long since) {
        return now - since(now, since) >= EVERY_MS;
    }

    /** Ask before changing SAI? `saved`: the last copy made, 0 if none. */
    public static boolean beforeChange(long now, long saved) {
        return saved <= 0 || saved > now || now - saved >= FRESH_MS;
    }
}

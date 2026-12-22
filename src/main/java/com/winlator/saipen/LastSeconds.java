package com.winlator.saipen;

/**
 * SAI's last two minutes, second by second, in memory only: what came before
 * a freeze (FreezeLog). Three numbers a second that are counted anyway.
 * Written by the once-a-second watcher, read once SAI has stopped answering.
 *
 * No Android types: the JVM tests feed it numbers.
 */
final class LastSeconds {
    static final int KEPT = 120;
    private final long[] at = new long[KEPT];
    private final int[] sai = new int[KEPT], updates = new int[KEPT];
    private final boolean[] touched = new boolean[KEPT];
    private int count;

    /** saiPercent: of one core, -1 if not known. pictures: how often SAI's picture changed. */
    synchronized void add(long now, int saiPercent, int pictures, boolean penTouched) {
        int i = count++ % KEPT;
        at[i] = now;
        sai[i] = saiPercent;
        updates[i] = pictures;
        touched[i] = penTouched;
    }

    /** SAI's use in the last `n` seconds before `t`, oldest first: "45 60 52"; "" if none are known. */
    synchronized String useBefore(long t, int n) {
        StringBuilder b = new StringBuilder();
        for (int k = count - 1, got = 0; k >= Math.max(0, count - KEPT) && got < n; k--) {
            int i = k % KEPT;
            if (at[i] > t) continue;
            b.insert(0, (sai[i] < 0 ? "?" : String.valueOf(sai[i])) + (got == 0 ? "" : " "));
            got++;
        }
        return b.toString();
    }

    /** From `t` on: "the pen touched in 12 of 30 seconds, SAI's picture changed 4 times a second (41 while drawing before that)". */
    synchronized String since(long t) {
        int seconds = 0, pen = 0, drawn = 0;
        long pictures = 0, before = 0;
        for (int k = Math.max(0, count - KEPT); k < count; k++) {
            int i = k % KEPT;
            if (at[i] > t) {
                seconds++;
                pictures += updates[i];
                if (touched[i]) pen++;
            }
            else if (touched[i]) {
                drawn++;
                before += updates[i];
            }
        }
        if (seconds == 0) return "";
        return "the pen touched in " + pen + " of " + seconds + " seconds, SAI's picture changed "
            + Math.round(pictures / (double) seconds) + " times a second"
            + (drawn == 0 ? "" : " (" + Math.round(before / (double) drawn) + " while drawing before that)");
    }
}

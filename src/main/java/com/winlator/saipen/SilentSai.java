package com.winlator.saipen;

import java.util.function.Supplier;

/**
 * Has SAI stopped without using the processor? StuckSai sees only a thread
 * that goes round at a whole core. If SAI's threads wait for each other
 * instead, nothing is busy, and nobody noticed.
 *
 * The sign: the pen's points are posted to SAI, and SAI takes none of them.
 * Our DLL counts both, in C:\wt_status.txt, about once a second. A SAI that
 * is only not the active window still takes them (274 of 274 on a Mac, its
 * issue #2), so that is not mistaken for a freeze.
 *
 * It must not slow the drawing: the file is read only in a second in which
 * the pen touched and SAI's picture hardly changed.
 *
 * Not taken for one:
 * - saving, opening a big file, a filter: SAI works then (IDLE_PERCENT);
 * - a question of SAI's own (its window takes no pen then): before anything
 *   is said, winhandler.exe is asked how SAI's window is (ASK, answer());
 * - Pen off the screen: SAI is stopped with it, and nothing counts.
 *
 * No Android types: the JVM tests feed it numbers.
 */
final class SilentSai {
    /** ASK: have winhandler.exe asked for SAI's state (answer()). SILENT: say so now, once. OVER: SAI takes points again. */
    enum Step { NONE, ASK, SILENT, OVER }

    /** No point taken for this long... */
    static final long SILENT_AFTER_MS = 20_000;
    /** ...though the pen touched and points came in this many seconds of it. */
    static final int TOUCHED_SECONDS = 8;
    /** SAI using more of a core than this is at work. */
    static final int IDLE_PERCENT = 25;
    /** The pen away for this long: what was before says nothing any more. */
    static final long PAUSE_MS = 60_000;
    /** winhandler.exe answers at once, or not at all if Wine as a whole hangs. */
    static final long ANSWER_MS = 3_000;

    /** {tablet open 1 or 0, points posted, points SAI took} from C:\wt_status.txt, null if it cannot be read. */
    static long[] counts(String status) {
        if (status == null) return null;
        long[] out = {-1, -1, -1};
        String[] keys = {"open=", "posted=", "fetched="};
        for (String line : status.split("\n")) {
            for (int i = 0; i < keys.length; i++) {
                if (!line.startsWith(keys[i])) continue;
                try {
                    out[i] = Long.parseLong(line.substring(keys[i].length()).trim());
                }
                catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return out[0] < 0 || out[1] < 0 || out[2] < 0 ? null : out;
    }

    private long since = -1, lastTouch, posted, taken, askedAt = -1, lastedMs;
    private int seconds;
    private boolean silent;
    private volatile int answer = SaiExit.UNKNOWN;

    /**
     * Once a second.
     * @param stopped SAI's processes are stopped as a whole: Pen is not on the screen
     * @param loaded  SAI has finished loading (StuckSai.loaded)
     * @param touched the pen touched since the last tick
     * @param updates how often SAI's picture changed since the last tick
     * @param sai     SAI's processor use, percent of one core, -1 if not known
     * @param saved   SAI wrote a file
     * @param counts  counts(), read only when needed
     */
    Step tick(long now, boolean stopped, boolean loaded, boolean touched, int updates, int sai, boolean saved, Supplier<long[]> counts) {
        if (silent) {
            long[] c = stopped ? null : counts.get();
            if (c == null || c[2] == taken) return Step.NONE;
            silent = false;
            lastedMs = now - since;
            forget();
            return Step.OVER;
        }
        if (stopped || !loaded || saved || sai < 0 || sai > IDLE_PERCENT || touched && updates >= StuckSai.ANSWER_UPDATES) {
            forget();
            return Step.NONE;
        }
        if (touched) {
            long[] c = counts.get();
            /* none taken ever: this SAI does not draw from the tablet at all */
            if (c == null || c[0] != 1 || c[2] == 0) {
                forget();
                return Step.NONE;
            }
            if (since < 0 || c[2] != taken) {
                forget();
                since = now;
                posted = c[1];
                taken = c[2];
            }
            else if (c[1] > posted) {
                posted = c[1];
                seconds++;
            }
            lastTouch = now;
        }
        else if (since >= 0 && now - lastTouch > PAUSE_MS) forget();
        if (since < 0) return Step.NONE;
        if (askedAt < 0) {
            if (seconds < TOUCHED_SECONDS || now - since < SILENT_AFTER_MS) return Step.NONE;
            askedAt = now;
            answer = SaiExit.UNKNOWN;
            return Step.ASK;
        }
        int a = answer;
        if (a == SaiExit.ASKS || a == SaiExit.NO_WINDOW) {
            forget();
            return Step.NONE;
        }
        if (a == SaiExit.UNKNOWN && now - askedAt < ANSWER_MS) return Step.NONE;
        silent = true;
        return Step.SILENT;
    }

    private void forget() {
        since = -1;
        askedAt = -1;
        seconds = 0;
    }

    /** winhandler.exe's answer (SaiPenRequests.askState), on another thread. */
    void answer(int state) {
        answer = state;
    }

    /** At SILENT: when SAI took a point for the last time, as far as was seen. */
    long since() {
        return since;
    }

    /** At OVER: how long it took none, ms. */
    long lastedMs() {
        return lastedMs;
    }
}

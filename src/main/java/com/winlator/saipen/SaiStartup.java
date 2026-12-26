package com.winlator.saipen;

import java.util.Locale;

/**
 * When the start-up cover may go: SAI's window is up and done drawing.
 *
 * For the first seconds after it starts, SAI shows a grey, half-drawn,
 * not yet centred window while it lays out its panels (seen on the Galaxy
 * Tab S6 Lite on 2026-11-18: black areas 7 s after the start, all drawn
 * 10 s later). That looks broken, so the session starts under a cover
 * ("Starting SAI") that lifts once:
 *
 * - a window titled "PaintTool SAI..." has appeared, at least
 *   MIN_SHOWN_AFTER_MAP_MS ago, and
 * - SAI has settled: its processor use over the last CPU_WINDOW_MS dropped
 *   sharply from the level it was loading at (SaiCalm). Where its processor
 *   time cannot be read, the older rule stands instead: no window content
 *   changed for QUIET_MS.
 *
 * Why the processor and not the window: with the window rule the cover
 * lifted 3 to 4 s too early, and SAI was sluggish meanwhile (the owner,
 * 2026-11-19). The speed log of that start showed why: after its window
 * appears SAI works at 55 to 70 % of a core for 5 to 7 s with the window
 * still, paints the whole window once (110+ updates in a second), and only
 * then drops under 10 %. 720 lines: window 8.3 s, cover 11.4 s, calm 15.3 s;
 * 900 lines: window 6.4 s, cover 9.4 s, calm 13.3 s.
 *
 * THE TRAP: never cover something the person must see, and never forever.
 * SAI's status bar may keep redrawing, so after MAX_AFTER_MAP_MS the cover
 * goes anyway, or MAX_AFTER_MAP_CALM_MS when SAI's processor time is read. Another titled window (an error, SAI's missing-files dialog
 * under another title) lifts it after MAX_AFTER_OTHER_WINDOW_MS, and with
 * no window at all it gives up after MAX_TOTAL_MS.
 *
 * THE TRAP: leaving Pen while SAI loads stops SAI. It then uses no processor,
 * which passed for settled, and the cover was gone on coming back, SAI half
 * loaded (Tab S6 Lite, 2026-12-23). So with Pen off the screen the clock here
 * stands still (onPause, onResume) and the cover stays.
 *
 * Times are plain milliseconds from any monotonic clock; no Android here,
 * the JVM tests drive it.
 */
public final class SaiStartup {
    /** At least this long after SAI's window appears. SAI goes on laying
     *  out its panels for a few seconds after that, sluggish meanwhile;
     *  1.5 s (0.3.0) showed that, 5 s (0.3.2) was longer than needed. */
    public static final long MIN_SHOWN_AFTER_MAP_MS = 3000;
    public static final long QUIET_MS = 1000;
    /** Without SAI's processor time: the cover goes this long after SAI's window. */
    public static final long MAX_AFTER_MAP_MS = 15000;
    /** With it, the cover waits for SAI to settle however long it takes
     *  (the owner, 2026-11-28: on the Tab S6 Lite 15 s lifted it 2 s before
     *  SAI had loaded its panels), up to this: never forever. */
    public static final long MAX_AFTER_MAP_CALM_MS = 60000;
    /** After SAI's window the bar goes about 2/3 of the rest of the way in this time. */
    public static final long PROGRESS_AFTER_MAP_MS = 12000;
    public static final long MAX_AFTER_OTHER_WINDOW_MS = 8000;
    public static final long MAX_TOTAL_MS = 120000;
    /** Over this long. */
    public static final long CPU_WINDOW_MS = 1000;
    /** SAI's own word that it waits for the person (StartHelp) needs none of these
     *  guesses. The cover goes this much later: SAI's last picture is still on its way. */
    public static final long AFTER_READY_MS = 200;
    /** Linux counts processor time in 1/100 s. */
    public static final int TICKS_PER_SECOND = 100;

    private final long start;
    private long saiMapped = -1;
    private long otherMapped = -1;
    private long lastUpdate = -1;
    private final java.util.ArrayDeque<long[]> cpu = new java.util.ArrayDeque<>();
    private boolean cpuKnown = false;
    private final SaiCalm calm = new SaiCalm();
    private long saiReady = -1;
    private long expected = 0;

    /** Pen off the screen since then (-1: on it), and how long it was before. */
    private long pausedAt = -1, away = 0;

    public SaiStartup(long now) {
        start = now;
    }

    /** Pen leaves the screen: SAI is stopped. */
    public synchronized void onPause(long now) {
        if (pausedAt < 0) pausedAt = now;
    }

    /** Pen is back, SAI goes on where it was. */
    public synchronized void onResume(long now) {
        if (pausedAt < 0) return;
        away += now - pausedAt;
        pausedAt = -1;
        cpu.clear();
        calm.onReading(-1, clock(now));     /* calm must last from here on */
    }

    /** `now` without the time Pen was off the screen. */
    private long clock(long now) {
        return (pausedAt >= 0 ? pausedAt : now) - away;
    }

    public static boolean isSaiTitle(String title) {
        return title != null && title.toLowerCase(Locale.ROOT).contains("painttool sai");
    }

    /** A window became visible. Not for Wine's desktop window. */
    public synchronized void onWindowMapped(String title, long now) {
        if (isSaiTitle(title)) {
            if (saiMapped < 0) {
                saiMapped = clock(now);
                lastUpdate = saiMapped;
            }
        }
        else if (title != null && !title.isEmpty() && otherMapped < 0) {
            otherMapped = clock(now);
        }
    }

    /** Some window's content changed. */
    public synchronized void onContentUpdate(long now) {
        if (saiMapped >= 0) lastUpdate = clock(now);
    }

    /**
     * SAI's processor time so far, in clock ticks (SaiProcessWatch.cpuTicks),
     * a few times a second; -1 when SAI's process is not found.
     */
    public synchronized void onSaiCpuTicks(long ticks, long at) {
        if (ticks < 0 || pausedAt >= 0) return;
        long now = clock(at);
        cpu.addLast(new long[] {now, ticks});
        /* keep the newest sample that is at least CPU_WINDOW_MS old */
        while (cpu.size() > 2) {
            long[] second = cpu.toArray(new long[0][])[1];
            if (now - second[0] >= CPU_WINDOW_MS) cpu.pollFirst();
            else break;
        }
        long[] old = cpu.peekFirst();
        long dt = now - old[0];
        if (dt < CPU_WINDOW_MS) return;
        cpuKnown = true;
        long percent = (ticks - old[1]) * 1000L * 100 / TICKS_PER_SECOND / dt;
        /* only a stretch wholly after SAI's window appeared */
        if (saiMapped >= 0 && old[0] >= saiMapped) calm.onReading((int) percent, now);
    }

    /** SAI says it has nothing left to do, or asks something (looked at a few times a second). */
    public synchronized void onSaiReady(long now) {
        if (saiReady < 0) saiReady = clock(now);
    }

    /** SAI is there: it said so, or its processor time did. Not when the cover
     *  only went because it must never stay for ever. */
    public synchronized boolean cameUp() {
        return saiReady >= 0 || calm.settled();
    }

    public synchronized boolean ready(long now) {
        return pausedAt < 0 && done(clock(now));
    }

    private boolean done(long now) {
        if (now - start >= MAX_TOTAL_MS) return true;
        /* whatever window it is: SAI waits for the person now */
        if (saiReady >= 0 && (saiMapped >= 0 || otherMapped >= 0)) return now - saiReady >= AFTER_READY_MS;
        if (saiMapped >= 0) {
            if (now - saiMapped < MIN_SHOWN_AFTER_MAP_MS) return false;
            /* THE TRAP: a calm second from before SAI's window does not
             * count (only readings after it reach SaiCalm) */
            if (cpuKnown) return calm.settled() || now - saiMapped >= MAX_AFTER_MAP_CALM_MS;
            if (now - saiMapped >= MAX_AFTER_MAP_MS) return true;
            return now - lastUpdate >= QUIET_MS;
        }
        return otherMapped >= 0 && now - otherMapped >= MAX_AFTER_OTHER_WINDOW_MS;
    }

    /** What the cover says: 0 = Windows (Wine) and SAI are starting,
     *  1 = SAI's window is up and SAI is drawing it. */
    public synchronized int stage() {
        return saiMapped >= 0 ? 1 : 0;
    }

    /** Whole seconds since the start, for "7 s" on the cover: it shows the
     *  start is alive (a still cover read as frozen on the tablet). */
    public synchronized long secondsSince(long now) {
        return Math.max(0, (clock(now) - start) / 1000);
    }

    /** Where the progress bar stands while Windows and SAI start: it
     *  slows down towards this and never passes it before SAI's window. */
    public static final int PROGRESS_BEFORE_WINDOW = 80;
    /** How fast it gets there: about 2/3 of the way in this time. On the
     *  Galaxy Tab S6 Lite SAI's window came after 6 to 9 s (2026-11-18). */
    public static final long PROGRESS_TIME_MS = 5000;

    /** With a time to go by, the bar is here when that time is over. */
    public static final int PROGRESS_AT_EXPECTED = 95;

    /** How long this start will probably take (StartTimes.expected); 0: not known. */
    public synchronized void expect(long ms) {
        expected = ms;
    }

    /**
     * The progress bar, 0..100. When earlier starts say how long this one takes,
     * it moves evenly and is almost full by then; a slower start creeps on
     * towards 99 %. (The curve below was all there was: with SAI up after 8 s it
     * stood at about 65 % and jumped to the end.)
     *
     * Without a time to go by: a proper bar that fills (on the tablet a
     * spinner read as a "refresh" button and the start looked frozen), but
     * there is nothing to count while Wine starts, so it is an estimate:
     * it rises fast and then ever slower towards 80 % until SAI's window is
     * up, then goes on to 100 % while SAI draws it. It never goes back.
     */
    public synchronized int progress(long at) {
        if (ready(at)) return 100;
        long now = clock(at);
        if (expected > 0) {
            double t = (double) Math.max(0, now - start) / expected;
            return (int) (t <= 1 ? PROGRESS_AT_EXPECTED * t
                : PROGRESS_AT_EXPECTED + (99 - PROGRESS_AT_EXPECTED) * (1 - Math.exp(-2 * (t - 1))));
        }
        double before = PROGRESS_BEFORE_WINDOW
            * (1 - Math.exp(-(double) Math.max(0, now - start) / PROGRESS_TIME_MS));
        if (saiMapped < 0) return (int) before;
        double atMap = PROGRESS_BEFORE_WINDOW
            * (1 - Math.exp(-(double) Math.max(0, saiMapped - start) / PROGRESS_TIME_MS));
        /* THE TRAP: a line to 99 % over MIN_SHOWN_AFTER_MAP_MS then stood
         * there for as long as SAI kept drawing (up to 15 s): it looked
         * stuck. Now it keeps creeping towards 99 %, ever slower, as there is
         * no fixed end any more; when SAI is ready it jumps to 100. */
        double part = 1 - Math.exp(-(double) Math.max(0, now - saiMapped) / PROGRESS_AFTER_MAP_MS);
        return (int) Math.min(99, atMap + (99 - atMap) * part);
    }

    /** The start so far, without the time Pen was off the screen (StartTimes). */
    public synchronized long tookMs(long now) {
        return clock(now) - start;
    }

    /** For the log: how long it took, or -1 while it lasts. */
    public synchronized long saiWindowAfterMs() {
        return saiMapped >= 0 ? saiMapped - start : -1;
    }
}

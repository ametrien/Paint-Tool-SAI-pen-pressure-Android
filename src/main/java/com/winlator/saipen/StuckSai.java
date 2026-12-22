package com.winlator.saipen;

/**
 * Has SAI stopped answering for good? Asked once a second, from numbers that
 * are counted anyway (SpeedSession.tick): nothing is read or done for it
 * while the pen draws.
 *
 * How SAI freezes (2026-11-29 and 2026-12-22, Galaxy Tab S6 Lite): one of its
 * threads goes round at a whole core for minutes, the rest of SAI has nothing
 * to do, and no stroke comes out any more. Saving or opening a big canvas and
 * a long filter fill one core too, so it takes STUCK_AFTER_MS of it.
 *
 * THE TRAP: the first rule wanted the pen away for all that time. On
 * 2026-12-22 the pen tried again every second or two, as anybody's would, each
 * touch started the wait again, and the freeze was never noticed. So a touch
 * counts only if SAI answered it: drew, ANSWER_UPDATES times in that second.
 *
 * Where the numbers are from: 4.8 hours of drawing on that tablet, 6776
 * strokes. All of SAI together filled a core for 13 s in a row at most. With
 * SAI that busy and the pen down its picture changed at least 9 times a
 * second, and 4 or 5 times by itself with nobody touching.
 *
 * Should a frozen SAI change its picture more than that all the same, twice
 * the time without a pause is enough whatever it draws (answering()).
 *
 * Never while SAI starts (the owner, 2026-12-23): nearly all of the start runs
 * on one core, and a slow device may need longer than this for it. The time
 * counts from when SAI has loaded (loaded()).
 *
 * No Android types: the JVM tests feed it numbers.
 */
public final class StuckSai {
    public static final long STUCK_AFTER_MS = 30_000;
    static final int ANSWER_UPDATES = 8;
    /** The thread at rest for this long: it went on after all. */
    static final long OVER_AFTER_MS = 5_000;
    /** A line being drawn is not broken by a message, unless SAI has not answered for this much longer. */
    static final long WAIT_FOR_PEN_MS = 10_000;
    /** SAI drew in this many seconds in a row in which the pen touched: it has
     *  loaded, even if its processor use never dropped sharply. In a row, for
     *  while it loads its window draws itself, now and then under a pen too. */
    static final int LOADED_ANSWERS = 5;
    /** The longest wait after busy stretches that ended by themselves. */
    static final long PATIENCE_MAX_MS = 120_000;
    /** A test's lower limits, "percent,seconds" (adb shell setprop debug.saipen.stuck 20,5),
     *  so ordinary drawing shows the message and the record. */
    public static final String PROP = "debug.saipen.stuck";

    /** STUCK: say so now, once per freeze. OVER: SAI goes on after all. */
    public enum Step { NONE, STUCK, OVER }

    private long needMs;
    private long answeredAt = Long.MIN_VALUE, savedAt = Long.MIN_VALUE;
    private long loadedAt = Long.MIN_VALUE;
    private int answers;
    private boolean stuck, answering;
    private int tid = -1;
    private long since, calmSince = -1, lastedMs;

    public StuckSai() {
        this(STUCK_AFTER_MS);
    }

    StuckSai(long needMs) {
        this.needMs = needMs;
    }

    /** {percent of a core, ms} from PROP's text, null for none or nonsense. */
    static long[] test(String prop) {
        String[] p = prop == null ? new String[0] : prop.trim().split(",");
        if (p.length != 2) return null;
        try {
            long percent = Long.parseLong(p[0].trim()), seconds = Long.parseLong(p[1].trim());
            return percent >= 1 && percent <= 100 && seconds >= 1 && seconds <= 600 ? new long[] {percent, seconds * 1000} : null;
        }
        catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Once a second.
     * @param full    the thread that fills a core without a pause, null if none (BusiestThread)
     * @param stopped SAI's processes are stopped as a whole: Pen is not on the screen
     * @param settled SAI has finished loading (SpeedLog.loaded)
     * @param touched the pen touched since the last tick
     * @param updates how often SAI's picture changed since the last tick
     * @param saved   SAI wrote a file: it was saving
     */
    public Step tick(long now, BusiestThread.Full full, boolean stopped, boolean settled, boolean touched, int updates, boolean saved) {
        if (stopped) {
            calmSince = -1;
            return Step.NONE;
        }
        if (stuck) return stillStuck(now, full);
        if (saved) savedAt = now;
        if (touched) {
            boolean answered = updates >= ANSWER_UPDATES;
            answers = answered ? answers + 1 : 0;
            if (answered) answeredAt = now;
        }
        if (!loaded() && (settled || answers >= LOADED_ANSWERS)) loadedAt = now;
        if (full == null || !loaded()) return Step.NONE;
        long from = Math.max(Math.max(full.since, savedAt), loadedAt);
        long silent = now - Math.max(from, answeredAt);
        if (silent < needMs && now - from < 2 * needMs) return Step.NONE;
        if (touched && silent < needMs + WAIT_FOR_PEN_MS) return Step.NONE;
        stuck = true;
        answering = silent < needMs;
        tid = full.tid;
        since = full.since;
        calmSince = -1;
        return Step.STUCK;
    }

    private Step stillStuck(long now, BusiestThread.Full full) {
        if (full != null && full.tid == tid) {
            calmSince = -1;
            return Step.NONE;
        }
        if (calmSince < 0) calmSince = now;
        if (now - calmSince < OVER_AFTER_MS) return Step.NONE;
        stuck = false;
        lastedMs = calmSince - since;
        /* it was only busy: here such a thing takes that long, so the next one gets twice the time */
        needMs = Math.max(needMs, Math.min(PATIENCE_MAX_MS, 2 * lastedMs));
        return Step.OVER;
    }

    /** SAI has finished loading: no message about it comes before that (SpeedSession.say). */
    public boolean loaded() {
        return loadedAt != Long.MIN_VALUE;
    }

    /** At STUCK: SAI's picture still changed under the pen. Perhaps it only
     *  draws something very heavy, so nothing may be done that would slow it. */
    public boolean answering() {
        return answering;
    }

    /** At OVER: how long the thread went round, ms. */
    public long lastedMs() {
        return lastedMs;
    }
}

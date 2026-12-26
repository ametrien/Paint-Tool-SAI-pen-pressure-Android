package com.winlator.saipen;

/**
 * Sends a pinch's zoom steps to SAI as fast as SAI can redraw them, and
 * no faster.
 *
 * Every step makes SAI redraw its canvas, which on a tablet (emulated)
 * takes a visible moment. Steps sent faster than that pile up and play out
 * after the fingers have stopped; steps held back by a fixed timer (0.3.1:
 * 200 ms) wait for nothing when SAI is already done. So the next step goes
 * as soon as SAI has finished drawing the previous one. Steps that arrive
 * meanwhile are added up and go together.
 *
 * WHEN SAI HAS FINISHED: every call brings `zoomed`, the number of zooms SAI has
 * drawn (ZoomSignal). Another number than when the step was sent: its canvas is
 * drawn, and the next step goes with that very picture, on the X server's thread
 * (onContentUpdate). SAI's panels may come after it.
 * If nobody counts (UNKNOWN) it is a guess, as it was up to 0.7.4: SAI drew
 * something after the step, then nothing for QUIET_MS.
 *
 * THE TRAPS: SAI may draw nothing at all for a step, so waiting for a redraw could
 * wait forever; after MAX_WAIT_MS the next step goes anyway. And the count may stay
 * as it is though SAI draws: a pinch over one of SAI's panels turns the wheel there,
 * no canvas is zoomed. So quiet ends the wait here too, but a longer one
 * (QUIET_COUNTED_MS), as SAI draws its scroll bars well before the canvas. After a
 * step that ended like this it is QUIET_MS again, until the count goes up.
 *
 * It also keeps how long the last redraw took, for the log (adb logcat -s
 * SaiPen), to compare sharpness settings by numbers.
 *
 * No Android types: the JVM tests drive it with plain times. Called from the UI
 * thread and the X server's: who asks and then sends holds this object meanwhile.
 */
public final class ZoomPacer {
    /** SAI is done with a step when it drew after it and then not for this
     *  long. Measured on the Galaxy Tab S6 Lite at 2000x1200: SAI draws a
     *  step in 46 to 163 ms, 68 ms typically; 80 ms of quiet on top made
     *  each step wait longer than the drawing itself. */
    public static final long QUIET_MS = 40;
    /** The same while SAI's zooms are counted: only for a step that zooms no canvas. */
    public static final long QUIET_COUNTED_MS = 200;
    /** Never wait longer than this for SAI to show it drew a step. */
    public static final long MAX_WAIT_MS = 600;
    /** `zoomed` when nobody counts SAI's zooms. */
    public static final int UNKNOWN = -1;

    private int pending;
    private boolean busy;
    private long sentAt, lastUpdate;
    private int zoomedAtSend = UNKNOWN;
    /* the last step sent with a count ended with the count */
    private boolean countGoesUp = true;
    private boolean drewSinceSent;
    private long lastRedrawMs = -1;
    /* for the pinch log (PinchLog): the step that finished last */
    private boolean finished;
    private long firstUpdate;
    private int updatesSinceSent;
    private long lastStartMs = -1;
    private boolean lastTimedOut, lastCounted;
    private int lastUpdates;

    /** Steps the pinch wants now (+ in, - out). Returns the steps to send
     *  to SAI right away, 0 to wait. */
    public synchronized int request(int steps, long now, int zoomed) {
        pending += steps;
        endIfCounted(now, zoomed);
        return flushIfFree(now, zoomed);
    }

    /** Some window's content changed. Returns the steps to send now, 0 to wait. */
    public synchronized int onContentUpdate(long now, int zoomed) {
        if (!busy) return 0;
        if (!drewSinceSent) firstUpdate = now;
        lastUpdate = now;
        drewSinceSent = true;
        updatesSinceSent++;
        endIfCounted(now, zoomed);
        return flushIfFree(now, zoomed);
    }

    /** Call every few tens of ms while busy(). Returns the steps to send
     *  now, 0 to wait. */
    public synchronized int tick(long now, int zoomed) {
        endIfCounted(now, zoomed);
        if (busy) {
            long quiet = zoomedAtSend != UNKNOWN && countGoesUp ? QUIET_COUNTED_MS : QUIET_MS;
            if (drewSinceSent && now - lastUpdate >= quiet) end(lastUpdate - sentAt, false, false);
            else if (now - sentAt >= MAX_WAIT_MS) end(drewSinceSent ? lastUpdate - sentAt : -1, false, true);
        }
        return flushIfFree(now, zoomed);
    }

    public synchronized boolean busy() {
        return busy || pending != 0;
    }

    /** True once for every step that finished: the last...() values are about it. */
    public synchronized boolean takeFinished() {
        boolean f = finished;
        finished = false;
        return f;
    }

    /** How long SAI took to draw the last step that finished, -1 if unknown. */
    public synchronized long lastRedrawMs() {
        return lastRedrawMs;
    }

    /** SAI's first drawing after the last finished step, ms after it was
     *  sent; -1 if it drew nothing. */
    public synchronized long lastStartMs() {
        return lastStartMs;
    }

    /** The last finished step was let go after MAX_WAIT_MS, not after
     *  SAI's quiet: SAI drew nothing, or never stopped drawing for long enough. */
    public synchronized boolean lastTimedOut() {
        return lastTimedOut;
    }

    /** The last finished step ended because SAI had drawn its canvas, not by quiet or time. */
    public synchronized boolean lastCounted() {
        return lastCounted;
    }

    /** Window updates seen while the last finished step was out. */
    public synchronized int lastUpdates() {
        return lastUpdates;
    }

    private void endIfCounted(long now, int zoomed) {
        if (busy && zoomed != UNKNOWN && zoomedAtSend != UNKNOWN && zoomed != zoomedAtSend) end(now - sentAt, true, false);
    }

    private void end(long redrawMs, boolean counted, boolean timedOut) {
        busy = false;
        finished = true;
        lastRedrawMs = redrawMs;
        lastCounted = counted;
        lastTimedOut = timedOut;
        lastUpdates = updatesSinceSent;
        lastStartMs = drewSinceSent ? firstUpdate - sentAt : -1;
        if (zoomedAtSend != UNKNOWN) countGoesUp = counted;
    }

    private int flushIfFree(long now, int zoomed) {
        if (busy || pending == 0) return 0;
        int steps = pending;
        pending = 0;
        busy = true;
        sentAt = now;
        zoomedAtSend = zoomed;
        lastUpdate = now;
        drewSinceSent = false;
        updatesSinceSent = 0;
        return steps;
    }
}

package com.winlator.saipen;

/**
 * How a pinch's zoom steps go to SAI, and how Pen hears that SAI has drawn them
 * ("THE INK PAGE" in wintab_core.h says what the DLL does for it):
 * - steps that go together are one message to SAI, so SAI draws its canvas once.
 *   Up to 0.7.4 each was a message of its own, and SAI drew twice;
 * - the DLL counts the zooms SAI has drawn (InkPage.zoomed), so ZoomPacer lets the
 *   next step go with the picture itself, not after 40 ms without a change in any
 *   window. On a Galaxy Tab S6 Lite that guess took about 50 ms of every 120.
 *
 * This is the standard way. Others can be chosen under Gestures (TwoFingerWays.Zoom),
 * for whom it does not work well. Without the page, or with a DLL that cannot see SAI's
 * pictures, it is as it was up to 0.7.4.
 */
public final class ZoomSignal {
    /**
     * Speed test only, no switch in the app: five pinches as in 0.7.4 and five the
     * new way in turn, so the pinch log can compare them in one session (the spread
     * between two starts of SAI is large). Only while the standard way is chosen.
     * Read when SAI starts:
     *     adb shell setprop debug.saipen.zoom_turns 1   (0 to turn off)
     */
    public static final String PROP_TURNS = "debug.saipen.zoom_turns";
    static final int TURN = 5;

    private static int turns, pinches;
    private static volatile TwoFingerWays.Zoom way = TwoFingerWays.Zoom.NEW;
    private static volatile boolean oneMessage, says;

    private ZoomSignal() {}

    /** Does pinch number n (from 0) go the new way? */
    static boolean isNew(int turns, int n) {
        return turns == 0 || n / TURN % 2 == 1;
    }

    static void sessionStarts() {
        turns = PenInput.intProperty(PROP_TURNS, 0, 1);
        pinches = 0;
    }

    /** Two fingers began to zoom, before their first step goes: sets how all of them go. */
    public static void pinch(TwoFingerWays.Zoom chosen) {
        InkPage p = FasterInk.page;
        boolean on = p != null && chosen.oneMessage
            && (chosen != TwoFingerWays.Zoom.NEW || isNew(turns, pinches++));
        if (p != null) p.wantZoom(on);
        way = chosen;
        oneMessage = on;
        says = on && chosen.counted && p.ready();
    }

    /** The way of the pinch going on, or of the last one. */
    public static TwoFingerWays.Zoom way() {
        return way;
    }

    /** For ZoomPacer: the zooms SAI has drawn so far, UNKNOWN if nobody counts them. */
    public static int zoomed() {
        InkPage p = FasterInk.page;
        return says && p != null ? p.zoomed() : ZoomPacer.UNKNOWN;
    }

    /** For the pinch log, either way: how often SAI has drawn its canvas, UNKNOWN if nobody counts
     *  (the DLL does for the zooms it sends, not for a mouse's wheel). */
    public static int canvases() {
        InkPage p = FasterInk.page;
        return p != null && p.ready() && way.byLine() ? p.views() : ZoomPacer.UNKNOWN;
    }

    /** For the pinch log: how the steps of this pinch go. */
    public static String words() {
        return words(way, oneMessage, says);
    }

    static String words(TwoFingerWays.Zoom way, boolean oneMessage, boolean says) {
        switch (way) {
            case AT_ONCE: return "chosen: every step at once, no wait";
            case STEADY: return "chosen: a step every " + TwoFingerWays.STEADY_MS + " ms, no wait for SAI";
            case WHEEL: return "chosen: as a mouse's wheel, then quiet";
            case LIFT: return "chosen: all when the fingers lift; " + words(oneMessage, says);
            case MIXED:
            case OLD: return "chosen; " + words(oneMessage, says);
            default: return words(oneMessage, says);
        }
    }

    static String words(boolean oneMessage, boolean says) {
        return says ? "new way: one message, SAI says when it has drawn"
            : oneMessage ? "half new way: one message, SAI does not say when it has drawn"
            : "old way: a message for each step, then quiet";
    }
}

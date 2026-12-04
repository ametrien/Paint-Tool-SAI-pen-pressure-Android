package com.winlator.saipen;

/**
 * The way out of SAI, as soft as the way in (StartupCover's fade): when SAI's
 * window goes, the closing cover ("SAI closed. Back to SAI Pen") fades up
 * over the black instead of popping up; when SAI Pen's screen comes back,
 * the same cover is on it first and fades away into it, its words and
 * picture first, then the grey. A switch under Start screen, on by default
 * (the owner, 2026-12-04). Off: the cover pops up and SAI Pen's screen is
 * simply there, as before.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class CloseFade {
    private CloseFade() {}

    public static final String PREF = "saipen_close_fade";
    public static final boolean BY_DEFAULT = true;

    /** The closing cover fading up when SAI's window goes. Short: what is
     *  under it is a black screen. */
    public static final long COVER_IN_MS = 250;

    /** SAI Pen's screen drawn once before the cover starts to fade, so the
     *  buttons are there to fade into. */
    public static final long HOME_DELAY_MS = 200;

    /**
     * Does SAI Pen's screen start under the closing cover and fade into
     * view? Only right after a session (`afterSession`: SAI was just
     * closed), not when Android rebuilds the screen (`restored`, a turn of
     * the tablet), and only with the switch `on`.
     */
    public static boolean onReturn(boolean afterSession, boolean restored, boolean on) {
        return afterSession && !restored && on;
    }
}

package com.winlator.saipen;

/**
 * The way out of SAI, as soft as the way in (StartupCover's fade): when SAI
 * Pen's screen comes back after SAI closed, the closing cover ("SAI closed.
 * Back to SAI Pen") is on it first and fades away into it, its words and
 * picture first, then the grey. A switch under Start screen, on by default
 * (the owner, 2026-12-04). Off: SAI Pen's screen is simply there, as before.
 *
 * GREY ALL THE WAY. Between the two, SAI Pen restarts itself (Winlator's way
 * out of a session) and Android showed its own black start-up screen for
 * about 0.9 s (the owner's recording, 2026-12-04). So: the cover's picture
 * and words fade out first (CONTENT_OUT_MS), the restart asks Android for a
 * plain start-up screen in the same grey (SaiPenLauncherTheme, plainSplash
 * in AppUtils.restartApplication), and SAI Pen's screen starts under plain
 * grey that fades away. Android's bars do come back during the restart:
 * SAI Pen's screen is an ordinary Android screen with them.
 *
 * NOT when SAI's window goes: the cover pops up there as it always did. A
 * fade up over the black was tried and the owner did not want it.
 *
 * THE FADE WAITS FOR THE DRAWINGS ROW. SAI Pen's screen is first laid out
 * with Start across the whole width and no pictures; when the drawings come
 * (a moment later, from another thread) Start moves beside them. Fading
 * before that showed the screen jumping into place (the owner's screenshots,
 * 2026-12-04). HOME_WAIT_MAX_MS is the most it waits.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class CloseFade {
    private CloseFade() {}

    public static final String PREF = "saipen_close_fade";
    public static final boolean BY_DEFAULT = true;

    /** The closing cover's picture and words fading out just before the
     *  app restarts, leaving plain grey (as Starting SAI's do, 300 ms). */
    public static final long CONTENT_OUT_MS = 300;

    /** After the drawings row is filled: a moment for the screen to be
     *  laid out and drawn again before the cover starts to fade. */
    public static final long HOME_DELAY_MS = 150;

    /** The most the cover waits for the drawings row (a slow storage, or
     *  something that went wrong there): then it fades anyway. */
    public static final long HOME_WAIT_MAX_MS = 2000;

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

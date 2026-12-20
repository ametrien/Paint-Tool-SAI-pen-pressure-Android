package com.winlator.saipen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.preference.PreferenceManager;

/**
 * Which way SAI's screen stands: landscape (the default) or portrait.
 *
 * Chosen on SAI Pen's screen before SAI starts, never while it runs: Wine's
 * screen gets its size once, at the start (SaiLauncherActivity sets the
 * container's screenSize from wineScreenSize), and the X server keeps it
 * until SAI closes. Turning the tablet while SAI runs only flips it upside
 * down, as before (sensorLandscape / sensorPortrait).
 */
public final class ScreenTurn {
    public static final String PREF_PORTRAIT = "saipen_portrait";

    private ScreenTurn() {}

    @SuppressWarnings("deprecation")
    public static boolean portrait(Activity activity) {
        return PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PREF_PORTRAIT, false);
    }

    /** For SAI's activity (XServerDisplayActivity), before it shows anything. */
    public static void apply(Activity activity) {
        activity.setRequestedOrientation(requested(portrait(activity)));
    }

    /* ---- turning while SAI runs: a restart (the Windows tab over SAI) ---- */

    /** The direction SAI should start in after it closes: 1 landscape, 2 portrait. */
    static final String PREF_TURN_TO = "saipen_turn_to";
    /** When the turn was asked for (System.currentTimeMillis). */
    static final String PREF_TURN_AT = "saipen_turn_at";
    /**
     * How long a turn waits for SAI to close: time enough for SAI's own
     * "save changes?" and its Save dialog. A Cancel there leaves SAI open;
     * a close long after that is an ordinary one, not the turn.
     */
    static final long TURN_FRESH_MS = 10 * 60 * 1000;

    /**
     * Turn SAI: SAI closes the way its red cross does (it asks about unsaved
     * drawings, and stays open on Cancel), and SAI Pen's screen, back after
     * it, starts SAI again the other way (takeTurn). Wine's screen can't
     * change size while SAI runs, so a restart is the only way.
     */
    @SuppressWarnings("deprecation")
    public static void requestTurn(Activity activity, com.winlator.winhandler.WinHandler handler) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        boolean portraitNow = prefs.getBoolean(PREF_PORTRAIT, false);
        prefs.edit().putInt(PREF_TURN_TO, portraitNow ? 1 : 2)
            .putLong(PREF_TURN_AT, System.currentTimeMillis()).commit();
        com.winlator.winhandler.SaiPenRequests.closeSai(handler);
    }

    /** The turn to make now (1 or 2), or 0: none asked, or asked too long ago. */
    static int pendingTurn(int to, long at, long now) {
        if (to != 1 && to != 2) return 0;
        return now >= at && now - at <= TURN_FRESH_MS ? to : 0;
    }

    /**
     * On SAI Pen's screen after SAI closed: a turn asked for? Then the new
     * direction is saved and true comes back (start SAI again right away).
     * The request is used up either way.
     */
    public static boolean takeTurn(SharedPreferences prefs, long now) {
        int to = pendingTurn(prefs.getInt(PREF_TURN_TO, 0), prefs.getLong(PREF_TURN_AT, 0), now);
        SharedPreferences.Editor e = prefs.edit().remove(PREF_TURN_TO).remove(PREF_TURN_AT);
        if (to != 0) e.putBoolean(PREF_PORTRAIT, to == 2);
        e.apply();
        return to != 0;
    }

    public static int requested(boolean portrait) {
        return portrait ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
    }

    /**
     * Wine's screen for a display of w x h pixels: the display's own
     * proportions, standing the chosen way. `shortSide` is the chosen
     * sharpness (Screen sharpness): the short side's length either way, so
     * the same choice is just as sharp and just as fast in both.
     */
    public static String wineScreenSize(int w, int h, int shortSide, boolean portrait) {
        String landscape = SaiLocator.wineScreenSize(w, h, shortSide);
        if (!portrait) return landscape;
        int x = landscape.indexOf('x');
        return landscape.substring(x + 1) + "x" + landscape.substring(0, x);
    }
}

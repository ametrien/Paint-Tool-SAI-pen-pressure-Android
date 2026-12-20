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

package com.winlator.saipen;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

/**
 * Is this SAI's first start since the device was started? It takes much longer
 * (36 and 39 s instead of 8 on a Tab S6 Lite a minute after its start, 2026-12-27:
 * Android is starting some 180 programs of its own then), so StartTimes counts it
 * by itself.
 *
 * Tried and dropped: Pen reading the 98 MB of files a start needs beforehand. It
 * took 1 s and gained nothing (39.4 s with it, 36.1 s without, one start each).
 */
final class DeviceStart {
    static final String PREF = "saipen_started_boot";

    private DeviceStart() {}

    /** Android counts the device's starts; -1: not known. */
    private static int count(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
    }

    /** SAI has not come up since the device was started. */
    static boolean isNew(Context c, SharedPreferences prefs) {
        int now = count(c);
        return now >= 0 && prefs.getInt(PREF, -1) != now;
    }

    /** SAI came up. */
    static void saiCameUp(Context c, SharedPreferences prefs) {
        int now = count(c);
        if (now >= 0) prefs.edit().putInt(PREF, now).apply();
    }
}

package com.winlator.saipen;

import android.content.SharedPreferences;

/**
 * Which way the pen leans, for SAI's brushes set to "Pen Direction" (the
 * Direction of a bristle, the Angle Control of a scatter shape): SAI turns
 * them to it. SAI reads nothing about how far the pen leans.
 *
 * The number is WinTab's azimuth (orAzimuth): tenths of a degree clockwise,
 * 0 = the pen's body leans to the top of the screen, 900 = to the right. It
 * goes to the DLL with every pen point (PenWire.line). 0 is also what SAI got
 * before there was a direction, and what it gets with the switch off or from
 * a pen that reports no tilt.
 *
 * Android has one pair of numbers for every pen, whether it is handed over as
 * a pen on the screen (S Pen) or as pen + mouse (XP-Pen Magic Drawing Pad, a
 * Wacom on USB: PenGrab), so nothing here asks which kind it is.
 */
public final class PenDirection {
    private PenDirection() {}

    /** On unless turned off. "saipen_pen_…": Cancel over SAI (SettingsUndo)
     *  puts it back with the rest of the Pen tab. */
    public static final String PREF = "saipen_pen_direction";

    /** A full turn in WinTab's tenths of a degree. */
    public static final int TURN = 3600;

    /**
     * Straighter up than this (5 degrees) a pen leans nowhere in particular
     * and its direction jumps about: the last one stays. A pen without tilt
     * always reports 0 here, so its direction stays 0.
     */
    static final float MIN_TILT = (float) Math.toRadians(5);

    private static volatile boolean on = true;

    public static boolean isOn() { return on; }

    public static void setOn(boolean v) { on = v; }

    public static boolean read(SharedPreferences p) { return p.getBoolean(PREF, true); }

    /**
     * orientation, tilt: MotionEvent's AXIS_ORIENTATION and AXIS_TILT, in
     * radians; last: what this gave for the point before.
     *
     * THE TRAP: Android says where the pen's TIP points, WinTab where its
     * BODY leans, half a turn apart (Android's TouchInputMapper: a body
     * leaning right is -PI/2, "left"; WinTab: 900, right). A flat brush looks
     * the same either way, a shape with a top and a bottom is upside down.
     */
    public static int azimuth(float orientation, float tilt, int last) {
        if (Float.isNaN(orientation) || Float.isInfinite(orientation) || !(tilt >= MIN_TILT)) return last;
        int a = (int) Math.round(Math.toDegrees(orientation) * 10) + TURN / 2;
        return Math.floorMod(a, TURN);
    }
}

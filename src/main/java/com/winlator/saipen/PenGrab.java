package com.winlator.saipen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pens that Winlator's "Capture pointer on external mouse" takes away from
 * SAI (issue #17).
 *
 * Android hands a pen without its "on the screen" flag to apps as a pen AND
 * a mouse (sources stylus + mouse, no touchscreen): an XP-Pen Magic Drawing
 * Pad's own pen, a Wacom Intuos plugged in by USB. While Winlator captures
 * the pointer, such a pen reaches TouchpadView.onCapturedPointer in the
 * tablet's raw units and never draws. An S Pen is stylus + touchscreen and is
 * never captured. Unticking the setting makes these pens draw with pressure.
 *
 * The device list only says such a pen MAY be the one in use, so before SAI
 * starts Pen asks for one pen touch (PenGrabDialog); a pen touch on Pen's own
 * screen settles it too. The answer is kept per set of such devices.
 */
public final class PenGrab {
    /** Winlator's own preference (SettingsFragment), on by default. */
    public static final String PREF_CAPTURE = "capture_pointer_on_external_mouse";
    /** "<devices key>|<answer>" */
    public static final String PREF_ANSWER = "saipen_pen_grab_answer";

    private static final int CLASS_POINTER = 0x2;
    private static final int BIT_TOUCHSCREEN = 0x1000, BIT_MOUSE = 0x2000, BIT_STYLUS = 0x4000;

    /** What one pen touch (or the person) said. */
    public enum Answer {
        /** the pen came as stylus + mouse: Winlator takes it from SAI */
        GRABBED,
        /** the pen came on the screen: nothing to do */
        SCREEN,
        /** "I only use my fingers" */
        FINGERS,
        /** "Start anyway": not asked again before SAI starts */
        ANYWAY
    }

    private PenGrab() {}

    /** A device (by its sources) that Android hands over as pen + mouse, off the screen. */
    public static boolean grabbable(int sources) {
        return (sources & CLASS_POINTER) != 0 && (sources & BIT_STYLUS) != 0
            && (sources & BIT_MOUSE) != 0 && (sources & BIT_TOUCHSCREEN) == 0;
    }

    /**
     * What a motion event says about the pen: GRABBED for a pen tool from a
     * stylus + mouse source without the touchscreen, SCREEN for a pen tool
     * on the touchscreen, null for anything else (a finger, a mouse).
     */
    public static Answer fromEvent(int source, int toolType) {
        if (!PenInput.isPenTool(toolType)) return null;
        if (grabbable(source)) return Answer.GRABBED;
        if ((source & BIT_TOUCHSCREEN) != 0) return Answer.SCREEN;
        return null;
    }

    /** One key for the set of such devices: the answer holds while it is the same. */
    public static String devicesKey(List<String> descriptors) {
        List<String> d = new ArrayList<>(descriptors);
        Collections.sort(d);
        return Integer.toHexString(String.join("\n", d).hashCode());
    }

    /** The answer kept for these devices, or null. */
    public static Answer answerFor(String stored, String key) {
        if (stored == null || key == null) return null;
        int bar = stored.lastIndexOf('|');
        if (bar < 0 || !stored.substring(0, bar).equals(key)) return null;
        try {
            return Answer.valueOf(stored.substring(bar + 1));
        }
        catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static String store(String key, Answer answer) {
        return key + "|" + answer.name();
    }

    /** What Pen does when Start SAI is tapped. */
    public enum Before { START, ASK_FOR_A_TOUCH, OFFER_THE_FIX }

    /**
     * captureOn: Winlator's setting; key: devicesKey of the grabbable devices,
     * null when there are none; stored: PREF_ANSWER.
     */
    public static Before beforeStart(boolean captureOn, String key, String stored) {
        if (!captureOn || key == null) return Before.START;
        Answer a = answerFor(stored, key);
        if (a == null) return Before.ASK_FOR_A_TOUCH;
        return a == Answer.GRABBED ? Before.OFFER_THE_FIX : Before.START;
    }

    /**
     * Should a pen touch seen on Pen's own screen be kept? A decisive answer
     * replaces "nothing yet" and a choice made without a pen touch
     * (fingers, anyway); a kept pen answer stays.
     */
    public static boolean keep(Answer seen, Answer kept) {
        if (seen == null) return false;
        return kept == null || kept == Answer.FINGERS || kept == Answer.ANYWAY;
    }
}

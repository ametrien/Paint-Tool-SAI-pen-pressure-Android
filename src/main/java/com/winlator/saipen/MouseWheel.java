package com.winlator.saipen;

/**
 * Which of the wheel's inputs (Gestures.Input, Kind.WHEEL) one notch of a
 * mouse wheel is, from the modifiers held in X at that moment: the tablet's
 * keyboard and SAI Pen's own held keys both count, as they both reach SAI.
 *
 * One modifier held picks its row; none picks the plain one; two or more
 * (Ctrl+Shift+wheel) pick nothing, and the notch goes to SAI as it is.
 *
 * No Android types: the JVM tests check the choices.
 */
public final class MouseWheel {
    private MouseWheel() {}

    /** X's modifier flags (Keyboard.getModifierFlag). Caps Lock (2) and
     *  Num Lock (16) are left out: they are on for typing, not held. */
    public static final int SHIFT = 1, CTRL = 4, ALT = 8;

    /** Notches waiting for their keys while one is pressed; any more are
     *  dropped, so a spun wheel does not type on for seconds after. */
    public static final int QUEUE_MAX = 8;

    /** The input of one notch, or null: more than one modifier held. */
    public static Gestures.Input input(boolean up, int xModifiers) {
        int held = xModifiers & (SHIFT | CTRL | ALT);
        switch (held) {
            case 0: return up ? Gestures.Input.WHEEL_UP : Gestures.Input.WHEEL_DOWN;
            case CTRL: return up ? Gestures.Input.CTRL_WHEEL_UP : Gestures.Input.CTRL_WHEEL_DOWN;
            case SHIFT: return up ? Gestures.Input.SHIFT_WHEEL_UP : Gestures.Input.SHIFT_WHEEL_DOWN;
            case ALT: return up ? Gestures.Input.ALT_WHEEL_UP : Gestures.Input.ALT_WHEEL_DOWN;
            default: return null;
        }
    }

    /** The modifier an input is held with (SHIFT, CTRL, ALT), 0 for none. */
    public static int modifier(Gestures.Input in) {
        switch (in) {
            case CTRL_WHEEL_UP:
            case CTRL_WHEEL_DOWN:
                return CTRL;
            case SHIFT_WHEEL_UP:
            case SHIFT_WHEEL_DOWN:
                return SHIFT;
            case ALT_WHEEL_UP:
            case ALT_WHEEL_DOWN:
                return ALT;
            default:
                return 0;
        }
    }

    /** Whether an input is a notch up (towards the screen's top). */
    public static boolean isUp(Gestures.Input in) {
        switch (in) {
            case WHEEL_UP:
            case CTRL_WHEEL_UP:
            case SHIFT_WHEEL_UP:
            case ALT_WHEEL_UP:
                return true;
            default:
                return false;
        }
    }
}

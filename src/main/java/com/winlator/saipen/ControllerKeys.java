package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;

/**
 * Which controller button (Gestures.Input, Kind.CONTROLLER) an Android key
 * code or D-pad position is. A controller's D-pad comes either as key codes
 * or as a "hat", two axes of -1, 0 or 1 (AXIS_HAT_X, AXIS_HAT_Y): the 8BitDo
 * Micro and most Bluetooth pads send the hat. HatState turns its changes into
 * presses and releases of the four directions.
 *
 * No Android types: the key codes are KeyEvent's, written out, so the JVM
 * tests can check them.
 */
public final class ControllerKeys {
    private ControllerKeys() {}

    /* KeyEvent.KEYCODE_* */
    static final int DPAD_UP = 19, DPAD_DOWN = 20, DPAD_LEFT = 21, DPAD_RIGHT = 22;
    static final int BUTTON_A = 96, BUTTON_B = 97, BUTTON_X = 99, BUTTON_Y = 100,
        BUTTON_L1 = 102, BUTTON_R1 = 103, BUTTON_L2 = 104, BUTTON_R2 = 105,
        BUTTON_START = 108, BUTTON_SELECT = 109, BUTTON_MODE = 110;

    /** The button of a key code, or null: not one of the rows. */
    public static Gestures.Input input(int keyCode) {
        switch (keyCode) {
            case DPAD_UP: return Gestures.Input.PAD_UP;
            case DPAD_DOWN: return Gestures.Input.PAD_DOWN;
            case DPAD_LEFT: return Gestures.Input.PAD_LEFT;
            case DPAD_RIGHT: return Gestures.Input.PAD_RIGHT;
            case BUTTON_A: return Gestures.Input.PAD_A;
            case BUTTON_B: return Gestures.Input.PAD_B;
            case BUTTON_X: return Gestures.Input.PAD_X;
            case BUTTON_Y: return Gestures.Input.PAD_Y;
            case BUTTON_L1: return Gestures.Input.PAD_L;
            case BUTTON_R1: return Gestures.Input.PAD_R;
            case BUTTON_L2: return Gestures.Input.PAD_L2;
            case BUTTON_R2: return Gestures.Input.PAD_R2;
            case BUTTON_SELECT: return Gestures.Input.PAD_SELECT;
            case BUTTON_START: return Gestures.Input.PAD_START;
            case BUTTON_MODE: return Gestures.Input.PAD_HOME;
            default: return null;
        }
    }

    /** One D-pad direction going down or up. */
    public static final class Change {
        public final Gestures.Input input;
        public final boolean down;

        Change(Gestures.Input input, boolean down) {
            this.input = input;
            this.down = down;
        }

        @Override
        public String toString() {
            return input.id + (down ? " down" : " up");
        }
    }

    /** The hat's last position, per controller. */
    public static final class HatState {
        private int x, y;

        /** The new position (each axis rounded to -1, 0 or 1): what went up
         *  first, then what went down. */
        public List<Change> move(float hatX, float hatY) {
            int nx = Math.round(Math.max(-1f, Math.min(1f, hatX)));
            int ny = Math.round(Math.max(-1f, Math.min(1f, hatY)));
            List<Change> out = new ArrayList<>();
            if (nx != x && x != 0) out.add(new Change(x < 0 ? Gestures.Input.PAD_LEFT : Gestures.Input.PAD_RIGHT, false));
            if (ny != y && y != 0) out.add(new Change(y < 0 ? Gestures.Input.PAD_UP : Gestures.Input.PAD_DOWN, false));
            if (nx != x && nx != 0) out.add(new Change(nx < 0 ? Gestures.Input.PAD_LEFT : Gestures.Input.PAD_RIGHT, true));
            if (ny != y && ny != 0) out.add(new Change(ny < 0 ? Gestures.Input.PAD_UP : Gestures.Input.PAD_DOWN, true));
            x = nx;
            y = ny;
            return out;
        }
    }
}

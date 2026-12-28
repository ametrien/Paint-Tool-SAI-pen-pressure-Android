package com.winlator.saipen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * What each finger or pen gesture does over SAI, as each person sets it on
 * SAI Pen's screen (GesturesSettings, issue #10). A two-finger tap was
 * always a right click, which in SAI picks a colour; people coming from
 * other drawing apps tap two fingers to undo.
 *
 * Every input has a default that is what SAI Pen did before, so nothing
 * changes for anyone who never opens the settings; the one new default is
 * the side button pressed in the air, a right click like touching with it.
 * The three-finger hold was the on-screen keys' own switch until 0.5.2
 * (FloatingKeys.PREF_GESTURE); it is a gesture like the others now, the
 * keys by default, and off for anyone who had switched it off (actions).
 * The four-finger tap
 * (Winlator's menu) is not here: changed, it could lock a person out.
 * Two-finger drags (scroll, zoom, rotate) are not either: they are
 * continuous, not one action. How each of them goes is TwoFingerWays.
 *
 * A mouse's wheel is: one notch up or down, alone or with Ctrl, Shift or
 * Alt held (MouseWheel). Each goes to SAI as a wheel by default, as on
 * Windows: SAI zooms over its canvas and scrolls its panels. Up to 0.6.2 our
 * DLL turned every wheel into moving the canvas, which also stopped a
 * wheel-remapping program such as X-Mouse Button Control working as on a PC.
 *
 * A game controller's buttons are too (ControllerButtons): a small one such
 * as the 8BitDo Micro is a shortcut remote for many artists. In its gamepad
 * mode Winlator's own gamepad code took its buttons and SAI saw nothing; a
 * button set here does its action instead, a key held as long as the button.
 * Nothing by default, so a controller nobody set up stays as it was.
 *
 * Kept in the preferences one string per input: "right", "keyboard",
 * "key:Ctrl+Z", "key:hold E".
 *
 * No Android types: the JVM tests check parsing, defaults and choices.
 */
public final class Gestures {
    private Gestures() {}

    public static final String PREF_PREFIX = "saipen_gesture_";

    /** The pinch's zoom the other way round: for someone who ticked SAI's
     *  "reverse the wheel's zoom" option, which SAI applies to the pinch as
     *  well, since the pinch reaches SAI as wheel turns (the DLL's Z line). */
    public static final String PINCH_REVERSE_PREF = "saipen_pinch_reverse";
    /** One finger's tap clicks on SAI's canvas too, as up to 0.7.7: off, it only
     *  presses SAI's buttons, menus and panels (CanvasTap; the owner, 2026-12-28).
     *  Under PREF_PREFIX: Cancel in the window over SAI covers it (SettingsUndo). */
    public static final String CANVAS_TAP_PREF = PREF_PREFIX + "touch_canvas";
    /** Two fingers move the canvas with SAI's hand, not in notches: a switch from 0.7.3
     *  to 0.7.5, now TwoFingerWays.Move.HAND, which reads it for who had it on. */
    public static final String TWO_FINGER_DRAG_PREF = "saipen_two_finger_drag";

    /** A pinch's zoom steps (+ in), turned round when the switch is on. */
    public static int pinchSteps(int steps, boolean reverse) {
        return reverse ? -steps : steps;
    }

    /** What an input can do. */
    public enum Type {
        /** nothing at all */
        NONE("none"),
        /** the pen draws as if the button were not there (pen inputs only) */
        DRAW("draw"),
        LEFT_CLICK("left"),
        RIGHT_CLICK("right"),
        /** the tablet's on-screen keyboard */
        KEYBOARD("keyboard"),
        /** SAI Pen's own keyboard, shown or hidden (PadKeyboard) */
        PAD_KEYBOARD("sai_keyboard"),
        /** show or hide the on-screen keys (FloatingKeys) */
        ON_SCREEN_KEYS("keys"),
        /** Winlator's side menu */
        MENU("menu"),
        /** SAI's window back to the whole screen: minimized, made smaller or
         *  moved with its title bar (SaiPenRequests.bringBackSai) */
        BRING_BACK("sai_back"),
        /** SAI Pen's settings over SAI (GesturesOverlay), as four fingers held still */
        SETTINGS("settings"),
        /** the pen pressure panel floating over SAI (PenPanel), shown or hidden */
        PEN_PANEL("pen_panel"),
        /** the reference picture window floating over SAI (ReferencePanel), shown or hidden */
        REFERENCE("reference"),
        /** a mouse wheel notch goes to SAI as it is (wheel inputs only) */
        SAI_WHEEL("sai_wheel"),
        /** the canvas moves up or down a notch, as two fingers drag it
         *  (wheel inputs only; what every wheel did up to 0.6.2) */
        MOVE_CANVAS("move_canvas"),
        /** SAI zooms in (up) or out (down) one step under the cursor
         *  (wheel inputs only) */
        ZOOM("zoom"),
        /** a key combination (Shortcut) */
        KEY("key:");

        public final String saved;

        Type(String saved) {
            this.saved = saved;
        }
    }

    /** Whether an input is a finger gesture (or the pen's button in the
     *  air: an event, not a stroke) or a pen touch, which still draws. */
    public enum Kind { EVENT, PEN_TOUCH, WHEEL, CONTROLLER }

    public enum Input {
        TWO_TAP("two_tap", Kind.EVENT, "right"),
        TWO_DOUBLE_TAP("two_double_tap", Kind.EVENT, "none"),
        THREE_TAP("three_tap", Kind.EVENT, "keyboard"),
        THREE_DOUBLE_TAP("three_double_tap", Kind.EVENT, "none"),
        /** three fingers held still for a moment (FingersHold) */
        THREE_HOLD("three_hold", Kind.EVENT, "keys"),
        LONG_PRESS("long_press", Kind.EVENT, "none"),
        EDGE_LEFT("edge_left", Kind.EVENT, "none"),
        EDGE_RIGHT("edge_right", Kind.EVENT, "none"),
        /** the pen touching with its side button held */
        PEN_BUTTON("pen_button", Kind.PEN_TOUCH, "right"),
        /** the pen's other end, on pens that have an eraser end */
        PEN_ERASER("pen_eraser", Kind.PEN_TOUCH, "draw"),
        /** the pen's side button pressed while the pen hovers */
        PEN_HOVER_BUTTON("pen_hover_button", Kind.EVENT, "right"),
        /** the pen touching with its second side button held, on pens that
         *  have two: it drew as if it were not there before it had a row */
        PEN_BUTTON2("pen_button2", Kind.PEN_TOUCH, "draw"),
        /** the second side button pressed while the pen hovers */
        PEN_HOVER_BUTTON2("pen_hover_button2", Kind.EVENT, "none"),
        /** a mouse wheel notch, alone or with one modifier held (MouseWheel) */
        WHEEL_UP("wheel_up", Kind.WHEEL, "sai_wheel"),
        WHEEL_DOWN("wheel_down", Kind.WHEEL, "sai_wheel"),
        CTRL_WHEEL_UP("ctrl_wheel_up", Kind.WHEEL, "sai_wheel"),
        CTRL_WHEEL_DOWN("ctrl_wheel_down", Kind.WHEEL, "sai_wheel"),
        SHIFT_WHEEL_UP("shift_wheel_up", Kind.WHEEL, "sai_wheel"),
        SHIFT_WHEEL_DOWN("shift_wheel_down", Kind.WHEEL, "sai_wheel"),
        ALT_WHEEL_UP("alt_wheel_up", Kind.WHEEL, "sai_wheel"),
        ALT_WHEEL_DOWN("alt_wheel_down", Kind.WHEEL, "sai_wheel"),
        /** a game controller's buttons (ControllerButtons), as Android names them */
        PAD_UP("pad_up", Kind.CONTROLLER, "none"),
        PAD_DOWN("pad_down", Kind.CONTROLLER, "none"),
        PAD_LEFT("pad_left", Kind.CONTROLLER, "none"),
        PAD_RIGHT("pad_right", Kind.CONTROLLER, "none"),
        PAD_A("pad_a", Kind.CONTROLLER, "none"),
        PAD_B("pad_b", Kind.CONTROLLER, "none"),
        PAD_X("pad_x", Kind.CONTROLLER, "none"),
        PAD_Y("pad_y", Kind.CONTROLLER, "none"),
        PAD_L("pad_l", Kind.CONTROLLER, "none"),
        PAD_R("pad_r", Kind.CONTROLLER, "none"),
        PAD_L2("pad_l2", Kind.CONTROLLER, "none"),
        PAD_R2("pad_r2", Kind.CONTROLLER, "none"),
        PAD_SELECT("pad_select", Kind.CONTROLLER, "none"),
        PAD_START("pad_start", Kind.CONTROLLER, "none"),
        PAD_HOME("pad_home", Kind.CONTROLLER, "none");

        public final String id;
        public final Kind kind;
        public final Action byDefault;

        Input(String id, Kind kind, String byDefault) {
            this.id = id;
            this.kind = kind;
            this.byDefault = Action.parse(byDefault);
        }

        public String pref() {
            return PREF_PREFIX + id;
        }
    }

    /** The types each kind of input offers, in the picker's order (KEY last). */
    public static List<Type> choices(Input in) {
        /* a notch is no click and no place to show a keyboard at */
        if (in.kind == Kind.WHEEL) {
            return Collections.unmodifiableList(Arrays.asList(
                Type.SAI_WHEEL, Type.ZOOM, Type.MOVE_CANVAS, Type.NONE, Type.KEY));
        }
        /* a button: as a finger tap, the click where the cursor is */
        if (in.kind == Kind.CONTROLLER) {
            return Collections.unmodifiableList(Arrays.asList(
                Type.NONE, Type.LEFT_CLICK, Type.RIGHT_CLICK, Type.KEYBOARD, Type.PAD_KEYBOARD, Type.ON_SCREEN_KEYS,
                Type.MENU, Type.BRING_BACK, Type.SETTINGS, Type.PEN_PANEL, Type.REFERENCE, Type.KEY));
        }
        if (in.kind == Kind.PEN_TOUCH) {
            return Collections.unmodifiableList(Arrays.asList(
                Type.DRAW, Type.RIGHT_CLICK, Type.KEYBOARD, Type.PAD_KEYBOARD, Type.ON_SCREEN_KEYS, Type.MENU,
                Type.BRING_BACK, Type.SETTINGS, Type.PEN_PANEL, Type.REFERENCE, Type.KEY));
        }
        /* a hold is no click: the fingers are not on one point */
        if (in == Input.THREE_HOLD) {
            return Collections.unmodifiableList(Arrays.asList(
                Type.NONE, Type.KEYBOARD, Type.PAD_KEYBOARD, Type.ON_SCREEN_KEYS, Type.MENU, Type.BRING_BACK,
                Type.SETTINGS, Type.PEN_PANEL, Type.REFERENCE, Type.KEY));
        }
        return Collections.unmodifiableList(Arrays.asList(
            Type.NONE, Type.LEFT_CLICK, Type.RIGHT_CLICK, Type.KEYBOARD, Type.PAD_KEYBOARD, Type.ON_SCREEN_KEYS,
            Type.MENU, Type.BRING_BACK, Type.SETTINGS, Type.PEN_PANEL, Type.REFERENCE, Type.KEY));
    }

    /** Whether a key may be held: only while a pen touch lasts. A finger
     *  gesture is over when it fires, so its key is pressed once. */
    public static boolean canHold(Input in) {
        return in.kind == Kind.PEN_TOUCH;
    }

    /** One choice: a type, and the keys if it is KEY. */
    public static final class Action {
        public final Type type;
        /** non-null exactly when type is KEY */
        public final Shortcut keys;

        private Action(Type type, Shortcut keys) {
            this.type = type;
            this.keys = keys;
        }

        public static Action of(Type type) {
            if (type == Type.KEY) throw new IllegalArgumentException("KEY needs keys");
            return new Action(type, null);
        }

        public static Action key(Shortcut keys) {
            return new Action(Type.KEY, keys);
        }

        /** "right", "key:Ctrl+Z" -> the action; null if it is not one. */
        public static Action parse(String saved) {
            if (saved == null) return null;
            String t = saved.trim();
            if (t.startsWith(Type.KEY.saved)) {
                Shortcut s = Shortcut.parse(t.substring(Type.KEY.saved.length()));
                return s == null ? null : key(s);
            }
            for (Type ty : Type.values()) {
                if (ty != Type.KEY && ty.saved.equals(t)) return of(ty);
            }
            return null;
        }

        @Override
        public String toString() {
            return type == Type.KEY ? Type.KEY.saved + keys : type.saved;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Action)) return false;
            Action a = (Action) o;
            return a.type == type && (keys == null ? a.keys == null : keys.equals(a.keys));
        }

        @Override
        public int hashCode() {
            return type.hashCode() * 31 + (keys == null ? 0 : keys.hashCode());
        }
    }

    /**
     * The action saved for `in` (from the preferences' strings), its
     * default when nothing or something unusable is saved: a type the input
     * does not offer, or a held key on a finger gesture.
     */
    public static Action action(Input in, String saved) {
        Action a = Action.parse(saved);
        if (a == null || !choices(in).contains(a.type)) return in.byDefault;
        if (a.type == Type.KEY && a.keys.held && !canHold(in)) {
            return Action.key(new Shortcut(a.keys.modifiers, a.keys.key, false));
        }
        return a;
    }

    /** The on-screen keys' old switch for the three-finger hold
     *  (FloatingKeys.PREF_GESTURE, 0.5.2 and earlier). */
    public static final String OLD_KEYS_HOLD_PREF = "saipen_keys_gesture";

    /** All inputs' actions from the saved strings (pref name -> value). */
    public static Action[] actions(Map<String, ?> saved) {
        Input[] all = Input.values();
        Action[] out = new Action[all.length];
        for (int i = 0; i < all.length; i++) {
            Object v = saved == null ? null : saved.get(all[i].pref());
            out[i] = action(all[i], v instanceof String ? (String) v : null);
        }
        /* the hold switched off under On-screen keys before it was a gesture:
         * off it stays, until it is set under Gestures */
        if (saved != null && !(saved.get(Input.THREE_HOLD.pref()) instanceof String)
                && Boolean.FALSE.equals(saved.get(OLD_KEYS_HOLD_PREF))) {
            out[Input.THREE_HOLD.ordinal()] = Action.of(Type.NONE);
        }
        return out;
    }

    /** The inputs set to this type, in the settings' order. */
    public static List<Input> inputsDoing(Action[] actions, Type type) {
        List<Input> l = new ArrayList<>();
        for (Input in : fingerInputs()) if (actions[in.ordinal()].type == type) l.add(in);
        for (Input in : penInputs()) if (actions[in.ordinal()].type == type) l.add(in);
        for (Input in : wheelInputs()) if (actions[in.ordinal()].type == type) l.add(in);
        for (Input in : controllerInputs()) if (actions[in.ordinal()].type == type) l.add(in);
        return l;
    }

    /** Whether three fingers held still show or hide the on-screen keys. */
    public static boolean holdShowsKeys(Action[] actions) {
        return actions[Input.THREE_HOLD.ordinal()].type == Type.ON_SCREEN_KEYS;
    }

    /** How many inputs differ from their default (the settings row's summary). */
    public static int changed(Action[] actions) {
        int n = 0;
        for (Input in : Input.values()) if (!actions[in.ordinal()].equals(in.byDefault)) n++;
        return n;
    }

    /** How many of these inputs differ from their default (a part's summary). */
    public static int changed(Action[] actions, List<Input> inputs) {
        int n = 0;
        for (Input in : inputs) if (!actions[in.ordinal()].equals(in.byDefault)) n++;
        return n;
    }

    /** Whether any input shows or hides the on-screen keys: they must then
     *  be set up even if they are off at the start (FloatingKeys). */
    public static boolean usesOnScreenKeys(Action[] actions) {
        for (Action a : actions) if (a.type == Type.ON_SCREEN_KEYS) return true;
        return false;
    }

    /** The inputs in the settings' order, fingers first. */
    public static List<Input> fingerInputs() {
        List<Input> l = new ArrayList<>();
        for (Input in : Input.values())
            if (!isPen(in) && in.kind != Kind.WHEEL && in.kind != Kind.CONTROLLER) l.add(in);
        return l;
    }

    public static List<Input> penInputs() {
        List<Input> l = new ArrayList<>();
        for (Input in : Input.values()) if (isPen(in)) l.add(in);
        return l;
    }

    /** The mouse wheel's inputs: plain, then Ctrl, Shift, Alt; up before down. */
    public static List<Input> wheelInputs() {
        List<Input> l = new ArrayList<>();
        for (Input in : Input.values()) if (in.kind == Kind.WHEEL) l.add(in);
        return l;
    }

    /** A game controller's buttons: the D-pad, A B X Y, the shoulders, the rest. */
    public static List<Input> controllerInputs() {
        List<Input> l = new ArrayList<>();
        for (Input in : Input.values()) if (in.kind == Kind.CONTROLLER) l.add(in);
        return l;
    }

    private static boolean isPen(Input in) {
        return in == Input.PEN_BUTTON || in == Input.PEN_ERASER || in == Input.PEN_HOVER_BUTTON
            || in == Input.PEN_BUTTON2 || in == Input.PEN_HOVER_BUTTON2;
    }

    /**
     * What a pen touch does at touch-down, from its action:
     * PEN_LEFT draws (a held key, if any, goes down first), PEN_RIGHT is a
     * right click, PEN_NOTHING draws nothing (the action ran at touch-down).
     */
    public static final int PEN_LEFT = 1, PEN_RIGHT = 3, PEN_NOTHING = -1;

    public static int penTouch(Action a) {
        switch (a.type) {
            case DRAW:
            case LEFT_CLICK:
                return PEN_LEFT;
            case RIGHT_CLICK:
                return PEN_RIGHT;
            case KEY:
                return a.keys.held ? PEN_LEFT : PEN_NOTHING;
            default:
                return PEN_NOTHING;
        }
    }
}

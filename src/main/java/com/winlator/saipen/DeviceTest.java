package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * "Test a device" (More, on the start screen): someone with a pen, tablet,
 * keyboard or controller that does not work yet touches, hovers and presses
 * things, and Pen writes down what Android handed it and where Pen would
 * send it in SAI. They copy or share the text; the author reads it.
 *
 * Why: issue #17 (XP-Pen Magic Drawing Pad, the pen does nothing in SAI)
 * stayed open for days because nothing told what that pen sends, and a
 * keyboard report (Space dead, Ctrl+Z needs several presses) could not be
 * read either: Report a problem has no input in it.
 *
 * THE TRAP: the "where Pen sends it" part must say what Pen really does.
 * It asks the same functions the real paths ask (PenInput.isPenTool,
 * KeyboardKeys.toSai, ControllerKeys.input), and the routes below follow
 * TouchpadView.onTouchEvent / onExternalMouseEvent and
 * XServerDisplayActivity.dispatchKeyEvent step by step. Change one of
 * those, change the route here too; DeviceTestTest pins them.
 *
 * Privacy: no device descriptor, serial number or typed words; key NAMES
 * only, as Android calls them (SPACE, A), and the text is only shown, then
 * copied or shared by the person.
 *
 * No Android types: the JVM tests call it with plain numbers.
 */
public final class DeviceTest {
    /** Lines kept; older ones are counted, not kept. */
    public static final int MAX_LINES = 300;
    /** Device names are cut to this many characters. */
    static final int MAX_NAME = 60;

    /* MotionEvent tool types */
    static final int TOOL_UNKNOWN = 0, TOOL_FINGER = 1, TOOL_STYLUS = 2, TOOL_MOUSE = 3, TOOL_ERASER = 4, TOOL_PALM = 5;

    /* MotionEvent actions */
    static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3, ACTION_OUTSIDE = 4,
        ACTION_POINTER_DOWN = 5, ACTION_POINTER_UP = 6, ACTION_HOVER_MOVE = 7, ACTION_SCROLL = 8,
        ACTION_HOVER_ENTER = 9, ACTION_HOVER_EXIT = 10, ACTION_BUTTON_PRESS = 11, ACTION_BUTTON_RELEASE = 12;

    /* MotionEvent button state bits */
    static final int BUTTON_PRIMARY = 1, BUTTON_SECONDARY = 2, BUTTON_TERTIARY = 4, BUTTON_BACK = 8,
        BUTTON_FORWARD = 16, BUTTON_STYLUS_PRIMARY = 32, BUTTON_STYLUS_SECONDARY = 64;

    /* InputDevice sources (whole values: class bits included) */
    static final int SOURCE_KEYBOARD = 0x101, SOURCE_DPAD = 0x201, SOURCE_GAMEPAD = 0x401,
        SOURCE_TOUCHSCREEN = 0x1002, SOURCE_MOUSE = 0x2002, SOURCE_STYLUS = 0x4002,
        SOURCE_BLUETOOTH_STYLUS = 0xC002, SOURCE_TRACKBALL = 0x10004, SOURCE_MOUSE_RELATIVE = 0x20004,
        SOURCE_TOUCHPAD = 0x100008, SOURCE_TOUCH_NAVIGATION = 0x200000, SOURCE_ROTARY_ENCODER = 0x400000,
        SOURCE_JOYSTICK = 0x1000010, SOURCE_HDMI = 0x2000001, SOURCE_SENSOR = 0x4000000;

    /* KeyEvent actions */
    static final int KEY_DOWN = 0, KEY_UP = 1;
    static final int KEYCODE_BACK = 4;

    /** The steps someone goes through, in order; the text says which one each line came in. */
    public enum Step {
        PEN_DRAW("draw a line with the pen"),
        PEN_HOVER("hold the pen in the air, near the screen, not touching"),
        PEN_BUTTONS("press the pen's buttons, in the air and while touching"),
        PEN_ERASER("turn the pen over and touch with its other end"),
        FINGER("tap and draw with a finger"),
        KEYS("press each key or button, one at a time"),
        FREE("anything else that does not work");

        public final String english;

        Step(String english) {
            this.english = english;
        }
    }

    // ---------------------------------------------------------------- names

    public static String toolName(int toolType) {
        switch (toolType) {
            case TOOL_FINGER: return "finger";
            case TOOL_STYLUS: return "stylus";
            case TOOL_MOUSE: return "mouse";
            case TOOL_ERASER: return "eraser";
            case TOOL_PALM: return "palm";
            case TOOL_UNKNOWN: return "unknown";
            default: return "type " + toolType;
        }
    }

    public static String actionName(int action) {
        switch (action) {
            case ACTION_DOWN: return "down";
            case ACTION_UP: return "up";
            case ACTION_MOVE: return "move";
            case ACTION_CANCEL: return "cancel";
            case ACTION_OUTSIDE: return "outside";
            case ACTION_POINTER_DOWN: return "another down";
            case ACTION_POINTER_UP: return "another up";
            case ACTION_HOVER_MOVE: return "hover";
            case ACTION_SCROLL: return "scroll";
            case ACTION_HOVER_ENTER: return "hover in";
            case ACTION_HOVER_EXIT: return "hover out";
            case ACTION_BUTTON_PRESS: return "button press";
            case ACTION_BUTTON_RELEASE: return "button release";
            default: return "action " + action;
        }
    }

    /** "none", or the held buttons joined by "+"; unknown bits as hex. */
    public static String buttonsName(int state) {
        if (state == 0) return "none";
        StringBuilder b = new StringBuilder();
        int known = 0;
        known |= add(b, state, BUTTON_PRIMARY, "primary");
        known |= add(b, state, BUTTON_SECONDARY, "secondary");
        known |= add(b, state, BUTTON_TERTIARY, "middle");
        known |= add(b, state, BUTTON_BACK, "back");
        known |= add(b, state, BUTTON_FORWARD, "forward");
        known |= add(b, state, BUTTON_STYLUS_PRIMARY, "pen button 1");
        known |= add(b, state, BUTTON_STYLUS_SECONDARY, "pen button 2");
        int rest = state & ~known;
        if (rest != 0) {
            if (b.length() > 0) b.append('+');
            b.append(String.format(Locale.ROOT, "0x%x", rest));
        }
        return b.toString();
    }

    private static int add(StringBuilder b, int state, int bit, String name) {
        if ((state & bit) != bit) return 0;
        if (b.length() > 0) b.append('+');
        b.append(name);
        return bit;
    }

    /** The sources a device or event has, by name ("touchscreen+stylus"). */
    public static String sourcesName(int sources) {
        StringBuilder b = new StringBuilder();
        /* Bluetooth stylus contains stylus's bits: it comes first and
         * stylus is then not named again */
        int[] bits = {SOURCE_BLUETOOTH_STYLUS, SOURCE_STYLUS, SOURCE_TOUCHSCREEN, SOURCE_MOUSE, SOURCE_MOUSE_RELATIVE,
            SOURCE_TOUCHPAD, SOURCE_TRACKBALL, SOURCE_KEYBOARD, SOURCE_DPAD, SOURCE_GAMEPAD, SOURCE_JOYSTICK,
            SOURCE_TOUCH_NAVIGATION, SOURCE_ROTARY_ENCODER, SOURCE_HDMI, SOURCE_SENSOR};
        String[] names = {"bluetooth stylus", "stylus", "touchscreen", "mouse", "relative mouse",
            "touchpad", "trackball", "keyboard", "dpad", "gamepad", "joystick",
            "touch navigation", "rotary", "hdmi", "sensor"};
        int covered = 0;
        for (int i = 0; i < bits.length; i++) {
            if ((sources & bits[i]) != bits[i]) continue;
            covered |= bits[i];
            if (bits[i] == SOURCE_STYLUS && (sources & SOURCE_BLUETOOTH_STYLUS) == SOURCE_BLUETOOTH_STYLUS) continue;
            if (b.length() > 0) b.append('+');
            b.append(names[i]);
        }
        /* bits of a source this list does not know (the low byte is only
         * the class: pointer, button, joystick...) */
        int unknown = sources & ~covered & ~0xFF;
        if (unknown != 0) {
            if (b.length() > 0) b.append('+');
            b.append(String.format(Locale.ROOT, "0x%x", unknown));
        }
        return b.length() == 0 ? "none" : b.toString();
    }

    public static String keyboardTypeName(int keyboardType) {
        if (keyboardType == KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC) return "typing keyboard";
        if (keyboardType == KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC) return "keys, no letters";
        return "no keys";
    }

    /** A device name as it may go into the text: one line, no control
     *  characters, at most MAX_NAME characters. */
    public static String cleanName(String name) {
        if (name == null) return "(no name)";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            b.append(c < 0x20 || c == 0x7f ? ' ' : c);
        }
        String s = b.toString().trim();
        if (s.isEmpty()) return "(no name)";
        return s.length() <= MAX_NAME ? s : s.substring(0, MAX_NAME - 1) + "…";
    }

    // --------------------------------------------------------------- routes

    /**
     * Where a touch event goes in SAI (TouchpadView.onTouchEvent): the pen
     * path for a stylus or eraser anywhere in the event, else a mouse's
     * touch-down is dropped and its move only moves the cursor, else it is
     * a finger.
     */
    public static String touchRoute(int toolType, boolean fromMouse, int action) {
        if (PenInput.isPenTool(toolType)) {
            return PenInput.isEraserTool(toolType) ? "pen, eraser end (draws, or its Gestures row)" : "pen (draws in SAI2)";
        }
        if (fromMouse) {
            if (action == ACTION_DOWN || action == ACTION_POINTER_DOWN) return "mouse touch-down: dropped, no click";
            if (action == ACTION_MOVE) return "mouse: moves the cursor only";
            return "mouse: nothing";
        }
        return "finger (moves the cursor; a tap clicks)";
    }

    /**
     * Where a hover, wheel, button or stick event goes
     * (XServerDisplayActivity.dispatchGenericMotionEvent, then
     * TouchpadView.onExternalMouseEvent).
     */
    /**
     * Where a pen goes that comes as pen + mouse (PenGrab.grabbable) while
     * Winlator's "Capture pointer on external mouse" is on: to
     * TouchpadView.onCapturedPointer, which never draws with it (#17).
     */
    public static String grabbedRoute(boolean touch) {
        return (touch ? "pen" : "pen in the air")
            + ", but Capture pointer on external mouse takes it: NOTHING in SAI2 (untick it)";
    }

    public static String motionRoute(int toolType, boolean fromMouse, boolean fromJoystick, int action, int actionButton) {
        if (fromJoystick && action == ACTION_MOVE) return "controller stick or D-pad: its Gestures D-pad rows, if set";
        if (PenInput.isPenTool(toolType)) return "pen in the air: moves the cursor";
        if (fromMouse) {
            switch (action) {
                case ACTION_BUTTON_PRESS:
                case ACTION_BUTTON_RELEASE:
                    if (actionButton == BUTTON_PRIMARY) return "mouse: left button";
                    if (actionButton == BUTTON_SECONDARY) return "mouse: right button";
                    return "mouse: this button does nothing in SAI2";
                case ACTION_HOVER_MOVE: return "mouse: moves the cursor";
                case ACTION_SCROLL: return "mouse wheel: as set under Gestures";
                default: return "mouse: nothing";
            }
        }
        return "nothing in SAI2";
    }

    /**
     * Where a key goes (XServerDisplayActivity.dispatchKeyEvent):
     * a typing keyboard's keys to SAI (KeyboardKeys), a controller's
     * buttons to their Gestures rows (ControllerButtons), the rest to
     * Winlator. mappedToX: Winlator has an X key for this key code
     * (com.winlator.xserver.Keyboard.isMappedKey).
     */
    public static String keyRoute(int keyboardType, int keyCode, boolean gamepad, boolean mappedToX) {
        if (keyCode == KEYCODE_BACK) return "Android's Back: closes this screen";
        if (gamepad && ControllerKeys.isDpad(keyCode)) return "D-pad: its Gestures row if set, else an arrow key to SAI2";
        if (KeyboardKeys.toSai(keyboardType, keyCode)) {
            return mappedToX ? "key to SAI2" : "not a key SAI2 gets (stays with Android)";
        }
        if (gamepad) {
            return ControllerKeys.input(keyCode) != null ? "controller button: does what its Gestures row says"
                : "controller button without a Gestures row: nothing in SAI2";
        }
        return mappedToX ? "key to SAI2" : "not a key SAI2 gets (stays with Android)";
    }

    // ------------------------------------------- what a device is, in words

    /** Where a device is connected. */
    public enum Connection {
        PLUGGED_IN("plugged in or wireless"), BLUETOOTH("Bluetooth"), BUILT_IN("built in"), VIRTUAL("virtual");

        public final String english;

        Connection(String english) {
            this.english = english;
        }
    }

    /**
     * external: InputDevice.isExternal (Android 10+; false before, so all
     * look built in there); bluetooth: it has a Bluetooth address (Android
     * 14+, only asked, never written down). A USB dongle of a wireless pad
     * is "plugged in", as Android cannot tell it from a cable.
     */
    public static Connection connection(boolean virtual, boolean external, boolean bluetooth) {
        if (virtual) return Connection.VIRTUAL;
        if (bluetooth) return Connection.BLUETOOTH;
        return external ? Connection.PLUGGED_IN : Connection.BUILT_IN;
    }

    /** What Android takes a device for, in plain words. */
    public enum Kind {
        PEN("pen"), TOUCHSCREEN("touchscreen"), MOUSE("mouse"), TOUCHPAD("touchpad"),
        KEYBOARD("typing keyboard"), CONTROLLER("controller"), BUTTONS("buttons");

        public final String english;

        Kind(String english) {
            this.english = english;
        }
    }

    public static List<Kind> kinds(int sources, int keyboardType, boolean gamepad) {
        List<Kind> k = new ArrayList<>();
        if ((sources & SOURCE_STYLUS) == SOURCE_STYLUS) k.add(Kind.PEN);
        if ((sources & SOURCE_TOUCHSCREEN) == SOURCE_TOUCHSCREEN) k.add(Kind.TOUCHSCREEN);
        if ((sources & SOURCE_MOUSE) == SOURCE_MOUSE || (sources & SOURCE_MOUSE_RELATIVE) == SOURCE_MOUSE_RELATIVE
            || (sources & SOURCE_TRACKBALL) == SOURCE_TRACKBALL) k.add(Kind.MOUSE);
        if ((sources & SOURCE_TOUCHPAD) == SOURCE_TOUCHPAD) k.add(Kind.TOUCHPAD);
        if (keyboardType == KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC) k.add(Kind.KEYBOARD);
        if (gamepad || (sources & SOURCE_JOYSTICK) == SOURCE_JOYSTICK) k.add(Kind.CONTROLLER);
        /* a pen or screen also says "keys": its own buttons, nothing to list */
        if (k.isEmpty() && keyboardType == KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC) k.add(Kind.BUTTONS);
        return k;
    }

    // ----------------------------------------------------------- the record

    /** One input device, as the text describes it. */
    public static String describeDevice(String name, int vendorId, int productId, int sources, int keyboardType,
                                        Connection connection, boolean gamepad, List<String> axes) {
        StringBuilder b = new StringBuilder();
        b.append(cleanName(name));
        b.append(String.format(Locale.ROOT, " [%04x:%04x]", vendorId & 0xFFFF, productId & 0xFFFF));
        b.append(", ").append(connection.english);
        List<String> seen = new ArrayList<>();
        for (Kind k : kinds(sources, keyboardType, gamepad)) seen.add(k.english);
        if (!seen.isEmpty()) b.append(", seen as ").append(String.join(" + ", seen));
        b.append(": ").append(sourcesName(sources));
        b.append(", ").append(keyboardTypeName(keyboardType));
        if (gamepad) b.append(", Pen takes it for a controller");
        if (axes != null && !axes.isEmpty()) b.append(", axes: ").append(String.join(", ", axes));
        return b.toString();
    }

    /** "pressure 0.00..1.00": one axis of a device, for describeDevice. */
    public static String axis(String name, float min, float max) {
        return String.format(Locale.ROOT, "%s %s..%s", name.toLowerCase(Locale.ROOT), num(min), num(max));
    }

    private static String num(float v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e7) return String.valueOf((long) v);
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** A pointer event (touch, hover, wheel, button), plain values. */
    public static final class Motion {
        public long ms;            /* since the screen opened */
        public int deviceId;
        public String device;
        public int source;
        public int toolType;
        public int action;         /* masked */
        public int actionButton;
        public int buttons;
        public float pressure;
        public float tilt;         /* radians, 0 when the pen has none */
        public float orientation;  /* radians, AXIS_ORIENTATION */
        public int pointers = 1;
        public boolean touch;      /* came as a touch event, not hover/wheel/stick */
    }

    /** A key event, plain values. */
    public static final class Key {
        public long ms;
        public int deviceId;
        public String device;
        public int keyCode;
        public String keyName;     /* KeyEvent.keyCodeToString, without KEYCODE_ */
        public int scanCode;
        public int action;
        public int repeat;
        public int keyboardType;
        public boolean gamepad;
        public boolean mappedToX;
    }

    private final List<String> lines = new ArrayList<>();
    private int dropped = 0;

    /** What came in during one step, counted for the summary (never cut
     *  off like the lines are). */
    static final class Tally {
        boolean visited;
        int grabbed;
        int pen, penButton, eraser, finger, mouse, penAir, mouseAir, controller, keysToSai, keysOther, other, nothing;
        float minPressure = Float.MAX_VALUE, maxPressure = -1f;

        boolean empty() {
            return pen + penButton + eraser + finger + mouse + penAir + mouseAir + controller + keysToSai + keysOther + other + nothing == 0;
        }
    }

    private final Tally[] tallies = new Tally[Step.values().length];

    {
        for (int i = 0; i < tallies.length; i++) tallies[i] = new Tally();
    }

    private Tally tally() {
        return tallies[step.ordinal()];
    }
    private Step step = Step.values()[0];

    /* the line being merged into: moves of one device and tool in a row */
    private boolean merging = false;
    private int mDevice, mTool, mAction, mButtons, mCount;
    private boolean mTouch;
    private float mMinP, mMaxP, mMaxTilt;
    private long mFirstMs;
    private String mBody, mRoute;

    public Step step() {
        return step;
    }

    /** The next step: a heading line in the text; false after the last one. */
    public boolean nextStep() {
        Step[] all = Step.values();
        if (step.ordinal() + 1 >= all.length) return false;
        step = all[step.ordinal() + 1];
        heading();
        return true;
    }

    /** The step before, as a new heading; false on the first one. */
    public boolean previousStep() {
        if (step.ordinal() == 0) return false;
        step = Step.values()[step.ordinal() - 1];
        heading();
        return true;
    }

    /** Straight to a step (its tab tapped); false if already there. */
    public boolean goTo(Step to) {
        if (to == step) return false;
        step = to;
        heading();
        return true;
    }

    /** The heading of the first step, once the screen opens. */
    public void start() {
        heading();
    }

    private void heading() {
        endMerge();
        tally().visited = true;
        add(String.format(Locale.ROOT, "== step %d of %d: %s ==", step.ordinal() + 1, Step.values().length, step.english));
    }

    /** The person says something happened that the screen did not show. */
    public void nothingShowed(long ms) {
        endMerge();
        add(String.format(Locale.ROOT, "%s  (the user pressed or touched something here: NOTHING showed up)", time(ms)));
        tally().nothing++;
    }

    /** A device was connected or disconnected while the screen was open. */
    public void deviceNote(long ms, String device, String what) {
        endMerge();
        add(time(ms) + "  " + cleanName(device) + " " + what);
    }

    /* Winlator's "Capture pointer on external mouse" (PenGrab), as set when the screen opened */
    private boolean captureOn = false;

    public void setCaptureOn(boolean on) {
        captureOn = on;
    }

    public void motion(Motion m) {
        count(m);
        boolean moving = m.action == ACTION_MOVE || m.action == ACTION_HOVER_MOVE;
        boolean grabbed = captureOn && PenInput.isPenTool(m.toolType) && PenGrab.grabbable(m.source);
        if (grabbed) tally().grabbed++;
        String route = grabbed ? grabbedRoute(m.touch) : m.touch ? touchRoute(m.toolType, (m.source & SOURCE_MOUSE) == SOURCE_MOUSE, m.action)
            : motionRoute(m.toolType, (m.source & SOURCE_MOUSE) == SOURCE_MOUSE,
                          (m.source & SOURCE_JOYSTICK) == SOURCE_JOYSTICK, m.action, m.actionButton);
        if (moving && merging && mDevice == m.deviceId && mTool == m.toolType && mAction == m.action
            && mTouch == m.touch && route.equals(mRoute)) {
            mCount++;
            mButtons |= m.buttons;
            mMinP = Math.min(mMinP, m.pressure);
            mMaxP = Math.max(mMaxP, m.pressure);
            mMaxTilt = Math.max(mMaxTilt, m.tilt);
            return;
        }
        endMerge();
        /* the device name goes in as it is, never as a format */
        String body = cleanName(m.device) + ": " + (m.touch ? "touch " : "air ") + actionName(m.action)
            + ", tool " + toolName(m.toolType) + ", from " + sourcesName(m.source);
        if (moving) {
            merging = true;
            mDevice = m.deviceId;
            mTool = m.toolType;
            mAction = m.action;
            mTouch = m.touch;
            mButtons = m.buttons;
            mCount = 1;
            mMinP = mMaxP = m.pressure;
            mMaxTilt = m.tilt;
            mFirstMs = m.ms;
            mBody = body;
            mRoute = route;
            return;
        }
        StringBuilder b = new StringBuilder(time(m.ms)).append("  ").append(body);
        b.append(", buttons ").append(buttonsName(m.buttons));
        if (m.action == ACTION_BUTTON_PRESS || m.action == ACTION_BUTTON_RELEASE)
            b.append(", this button ").append(buttonsName(m.actionButton));
        if (m.touch && m.action != ACTION_UP && m.action != ACTION_CANCEL)
            b.append(String.format(Locale.ROOT, ", pressure %.2f", m.pressure));
        if (m.tilt != 0f) b.append(String.format(Locale.ROOT, ", tilt %.0f°", Math.toDegrees(m.tilt))).append(leaning(m));
        if (m.pointers > 1) b.append(", ").append(m.pointers).append(" pointers");
        b.append("  -> ").append(route);
        add(b.toString());
    }

    public void key(Key k) {
        endMerge();
        if (k.repeat > 0) return;   /* a held key: its first press is enough */
        if (k.action == KEY_DOWN) {
            String route = keyRoute(k.keyboardType, k.keyCode, k.gamepad, k.mappedToX);
            if (route.equals("key to SAI2")) tally().keysToSai++;
            else if (k.gamepad) tally().controller++;
            else tally().keysOther++;
        }
        String name = k.keyName == null || k.keyName.isEmpty() ? "code " + k.keyCode : cleanName(k.keyName);
        add(time(k.ms) + "  " + cleanName(k.device) + ": key " + name + " "
            + (k.action == KEY_DOWN ? "down" : k.action == KEY_UP ? "up" : "other")
            + String.format(Locale.ROOT, " (code %d, scan %d), ", k.keyCode, k.scanCode)
            + keyboardTypeName(k.keyboardType) + (k.gamepad ? ", controller" : "")
            + "  -> " + keyRoute(k.keyboardType, k.keyCode, k.gamepad, k.mappedToX));
    }

    private void count(Motion m) {
        Tally t = tally();
        boolean mouseSource = (m.source & SOURCE_MOUSE) == SOURCE_MOUSE;
        if (!m.touch) {
            if ((m.source & SOURCE_JOYSTICK) == SOURCE_JOYSTICK && m.action == ACTION_MOVE) t.controller++;
            else if (PenInput.isPenTool(m.toolType)) t.penAir++;
            else if (mouseSource) t.mouseAir++;
            else t.other++;
            return;
        }
        if (m.toolType == TOOL_STYLUS) {
            if (PenInput.sideButtonIn(m.buttons) || PenInput.secondButtonIn(m.buttons)) t.penButton++;
            else t.pen++;
        } else if (m.toolType == TOOL_ERASER) t.eraser++;
        else if (m.toolType == TOOL_MOUSE || mouseSource) t.mouse++;
        else if (m.toolType == TOOL_FINGER) t.finger++;
        else t.other++;
        if (PenInput.isPenTool(m.toolType) && m.action != ACTION_UP && m.action != ACTION_CANCEL) {
            t.minPressure = Math.min(t.minPressure, m.pressure);
            t.maxPressure = Math.max(t.maxPressure, m.pressure);
        }
    }

    /**
     * The summary at the top of the text: per step what came in, in counts,
     * and above it whatever matters most for a pen that does not work.
     */
    public List<String> summary() {
        List<String> out = new ArrayList<>();
        int penTouches = 0, fingerTouches = 0, penAir = 0, nothing = 0, grabbed = 0;
        float minP = Float.MAX_VALUE, maxP = -1f;
        for (Tally t : tallies) {
            penTouches += t.pen + t.penButton + t.eraser;
            fingerTouches += t.finger;
            penAir += t.penAir;
            nothing += t.nothing;
            grabbed += t.grabbed;
            minP = Math.min(minP, t.minPressure);
            maxP = Math.max(maxP, t.maxPressure);
        }
        if (penTouches == 0) {
            out.add(fingerTouches > 0
                ? "! No touch came as a pen (stylus or eraser) in any step: every touch was a finger or something else, so SAI2 cannot get pressure."
                : "! No touch came as a pen (stylus or eraser) in any step.");
        } else if (maxP - minP < 0.01f) {
            out.add(String.format(Locale.ROOT, "! The pen came as a pen, but its pressure never changed (always %.2f).", maxP));
        } else {
            out.add(String.format(Locale.ROOT, "The pen came as a pen, pressure %.2f to %.2f.", minP, maxP));
        }
        if (grabbed > 0) {
            out.add("! The pen comes as pen + mouse, like a pen tablet plugged in by USB: with Capture pointer on external mouse on, it does nothing in SAI2. Untick it (Pen offers this before SAI2 starts).");
        }
        if (penAir == 0) out.add("! No pen in the air (hover) in any step.");
        if (nothing > 0) out.add("! \"Nothing showed up\" was pressed " + nothing + (nothing == 1 ? " time." : " times."));
        List<String> skipped = new ArrayList<>();
        for (Step s : Step.values()) {
            Tally t = tallies[s.ordinal()];
            if (!t.visited) {
                skipped.add((s.ordinal() + 1) + " " + s.english);
                continue;
            }
            out.add(String.format(Locale.ROOT, "step %d (%s): %s", s.ordinal() + 1, s.english, tallyText(t)));
        }
        if (!skipped.isEmpty()) out.add("not done: " + String.join("; ", skipped));
        return out;
    }

    private static String tallyText(Tally t) {
        if (t.empty()) return "nothing came in";
        List<String> parts = new ArrayList<>();
        part(parts, t.pen, "pen touches");
        part(parts, t.penButton, "pen touches with a button held");
        part(parts, t.eraser, "eraser-end touches");
        if (t.maxPressure >= 0f) parts.add(String.format(Locale.ROOT, "pressure %.2f to %.2f", t.minPressure, t.maxPressure));
        part(parts, t.penAir, "pen in the air");
        part(parts, t.finger, "finger touches");
        part(parts, t.mouse, "mouse touches");
        part(parts, t.mouseAir, "mouse moves/buttons");
        part(parts, t.keysToSai, "keys to SAI2");
        part(parts, t.keysOther, "keys SAI2 does not get");
        part(parts, t.controller, "controller input");
        part(parts, t.other, "other");
        part(parts, t.nothing, "NOTHING showed up");
        return String.join(", ", parts);
    }

    private static void part(List<String> parts, int n, String what) {
        if (n > 0) parts.add(n + " " + what);
    }

    /** ", leaning 135°": the direction SAI gets (PenDirection: clockwise, 0 = to the top); nothing while upright. */
    private static String leaning(Motion m) {
        int a = PenDirection.azimuth(m.orientation, m.tilt, -1);
        return a < 0 ? "" : String.format(Locale.ROOT, ", leaning %.0f°", a / 10f);
    }

    /** The line of the moves merged so far (merging must be true). */
    private String mergedLine() {
        StringBuilder b = new StringBuilder(time(mFirstMs)).append("  ").append(mBody);
        if (mCount > 1) b.append(" x").append(mCount);
        b.append(", buttons ").append(buttonsName(mButtons));
        if (mTouch) {
            b.append(mMinP == mMaxP ? String.format(Locale.ROOT, ", pressure %.2f", mMinP)
                : String.format(Locale.ROOT, ", pressure %.2f to %.2f", mMinP, mMaxP));
        }
        if (mMaxTilt != 0f) b.append(String.format(Locale.ROOT, ", tilt up to %.0f°", Math.toDegrees(mMaxTilt)));
        b.append("  -> ").append(mRoute);
        return b.toString();
    }

    private void endMerge() {
        if (!merging) return;
        merging = false;
        add(mergedLine());
    }

    private void add(String line) {
        lines.add(line);
        if (lines.size() > MAX_LINES) {
            lines.remove(0);
            dropped++;
        }
    }

    private static String time(long ms) {
        return String.format(Locale.ROOT, "%6.1fs", ms / 1000.0);
    }

    /** The lines so far, the one still being merged included. */
    public List<String> lines() {
        List<String> out = new ArrayList<>();
        if (dropped > 0) out.add("(" + dropped + " older lines left out)");
        out.addAll(lines);
        if (merging) out.add(mergedLine());   /* shown, still open: more moves may join it */
        return out;
    }

    /** The whole text to copy or share. header: lines that say which Pen and device. */
    public String text(List<String> header, List<String> devices) {
        StringBuilder b = new StringBuilder();
        b.append("Pen: Test a device\n");
        for (String h : header) b.append(h).append('\n');
        b.append("\nSummary:\n");
        for (String s : summary()) b.append(s).append('\n');
        b.append("\nInput devices:\n");
        if (devices.isEmpty()) b.append("- none\n");
        for (String d : devices) b.append("- ").append(d).append('\n');
        b.append("\nWhat happened (seconds since the screen opened; -> where Pen sends it in SAI2):\n");
        for (String l : lines()) b.append(l).append('\n');
        return b.toString();
    }
}

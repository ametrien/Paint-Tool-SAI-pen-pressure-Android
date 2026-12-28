package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class DeviceTestTest {

    /* ---- the copied numbers are Android's (compile-time constants of
     *      android.jar: no Android needed to run) ---- */

    @Test
    public void theCopiedNumbersAreAndroids() {
        assertEquals(android.view.MotionEvent.TOOL_TYPE_UNKNOWN, DeviceTest.TOOL_UNKNOWN);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_FINGER, DeviceTest.TOOL_FINGER);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_STYLUS, DeviceTest.TOOL_STYLUS);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_MOUSE, DeviceTest.TOOL_MOUSE);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_ERASER, DeviceTest.TOOL_ERASER);
        /* TOOL_TYPE_PALM (5) is hidden in the SDK: not checkable here */

        assertEquals(android.view.MotionEvent.ACTION_DOWN, DeviceTest.ACTION_DOWN);
        assertEquals(android.view.MotionEvent.ACTION_UP, DeviceTest.ACTION_UP);
        assertEquals(android.view.MotionEvent.ACTION_MOVE, DeviceTest.ACTION_MOVE);
        assertEquals(android.view.MotionEvent.ACTION_CANCEL, DeviceTest.ACTION_CANCEL);
        assertEquals(android.view.MotionEvent.ACTION_OUTSIDE, DeviceTest.ACTION_OUTSIDE);
        assertEquals(android.view.MotionEvent.ACTION_POINTER_DOWN, DeviceTest.ACTION_POINTER_DOWN);
        assertEquals(android.view.MotionEvent.ACTION_POINTER_UP, DeviceTest.ACTION_POINTER_UP);
        assertEquals(android.view.MotionEvent.ACTION_HOVER_MOVE, DeviceTest.ACTION_HOVER_MOVE);
        assertEquals(android.view.MotionEvent.ACTION_SCROLL, DeviceTest.ACTION_SCROLL);
        assertEquals(android.view.MotionEvent.ACTION_HOVER_ENTER, DeviceTest.ACTION_HOVER_ENTER);
        assertEquals(android.view.MotionEvent.ACTION_HOVER_EXIT, DeviceTest.ACTION_HOVER_EXIT);
        assertEquals(android.view.MotionEvent.ACTION_BUTTON_PRESS, DeviceTest.ACTION_BUTTON_PRESS);
        assertEquals(android.view.MotionEvent.ACTION_BUTTON_RELEASE, DeviceTest.ACTION_BUTTON_RELEASE);

        assertEquals(android.view.MotionEvent.BUTTON_PRIMARY, DeviceTest.BUTTON_PRIMARY);
        assertEquals(android.view.MotionEvent.BUTTON_SECONDARY, DeviceTest.BUTTON_SECONDARY);
        assertEquals(android.view.MotionEvent.BUTTON_TERTIARY, DeviceTest.BUTTON_TERTIARY);
        assertEquals(android.view.MotionEvent.BUTTON_BACK, DeviceTest.BUTTON_BACK);
        assertEquals(android.view.MotionEvent.BUTTON_FORWARD, DeviceTest.BUTTON_FORWARD);
        assertEquals(android.view.MotionEvent.BUTTON_STYLUS_PRIMARY, DeviceTest.BUTTON_STYLUS_PRIMARY);
        assertEquals(android.view.MotionEvent.BUTTON_STYLUS_SECONDARY, DeviceTest.BUTTON_STYLUS_SECONDARY);

        assertEquals(android.view.InputDevice.SOURCE_KEYBOARD, DeviceTest.SOURCE_KEYBOARD);
        assertEquals(android.view.InputDevice.SOURCE_DPAD, DeviceTest.SOURCE_DPAD);
        assertEquals(android.view.InputDevice.SOURCE_GAMEPAD, DeviceTest.SOURCE_GAMEPAD);
        assertEquals(android.view.InputDevice.SOURCE_TOUCHSCREEN, DeviceTest.SOURCE_TOUCHSCREEN);
        assertEquals(android.view.InputDevice.SOURCE_MOUSE, DeviceTest.SOURCE_MOUSE);
        assertEquals(android.view.InputDevice.SOURCE_STYLUS, DeviceTest.SOURCE_STYLUS);
        assertEquals(android.view.InputDevice.SOURCE_BLUETOOTH_STYLUS, DeviceTest.SOURCE_BLUETOOTH_STYLUS);
        assertEquals(android.view.InputDevice.SOURCE_TRACKBALL, DeviceTest.SOURCE_TRACKBALL);
        assertEquals(android.view.InputDevice.SOURCE_MOUSE_RELATIVE, DeviceTest.SOURCE_MOUSE_RELATIVE);
        assertEquals(android.view.InputDevice.SOURCE_TOUCHPAD, DeviceTest.SOURCE_TOUCHPAD);
        assertEquals(android.view.InputDevice.SOURCE_TOUCH_NAVIGATION, DeviceTest.SOURCE_TOUCH_NAVIGATION);
        assertEquals(android.view.InputDevice.SOURCE_ROTARY_ENCODER, DeviceTest.SOURCE_ROTARY_ENCODER);
        assertEquals(android.view.InputDevice.SOURCE_JOYSTICK, DeviceTest.SOURCE_JOYSTICK);
        assertEquals(android.view.InputDevice.SOURCE_HDMI, DeviceTest.SOURCE_HDMI);
        assertEquals(android.view.InputDevice.SOURCE_SENSOR, DeviceTest.SOURCE_SENSOR);
        assertEquals(android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC, KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC);
        assertEquals(android.view.InputDevice.KEYBOARD_TYPE_NON_ALPHABETIC, KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC);

        assertEquals(android.view.KeyEvent.ACTION_DOWN, DeviceTest.KEY_DOWN);
        assertEquals(android.view.KeyEvent.ACTION_UP, DeviceTest.KEY_UP);
        assertEquals(android.view.KeyEvent.KEYCODE_BACK, DeviceTest.KEYCODE_BACK);
    }

    /* ---- names ---- */

    @Test
    public void toolsAndActionsHaveNames() {
        assertEquals("stylus", DeviceTest.toolName(DeviceTest.TOOL_STYLUS));
        assertEquals("mouse", DeviceTest.toolName(DeviceTest.TOOL_MOUSE));
        assertEquals("eraser", DeviceTest.toolName(DeviceTest.TOOL_ERASER));
        assertEquals("unknown", DeviceTest.toolName(DeviceTest.TOOL_UNKNOWN));
        assertEquals("type 9", DeviceTest.toolName(9));
        assertEquals("hover", DeviceTest.actionName(DeviceTest.ACTION_HOVER_MOVE));
        assertEquals("button press", DeviceTest.actionName(DeviceTest.ACTION_BUTTON_PRESS));
        assertEquals("action 42", DeviceTest.actionName(42));
    }

    @Test
    public void buttonsAreNamedAndUnknownBitsShown() {
        assertEquals("none", DeviceTest.buttonsName(0));
        assertEquals("pen button 1", DeviceTest.buttonsName(DeviceTest.BUTTON_STYLUS_PRIMARY));
        assertEquals("primary+pen button 2", DeviceTest.buttonsName(DeviceTest.BUTTON_PRIMARY | DeviceTest.BUTTON_STYLUS_SECONDARY));
        assertEquals("secondary+0x100", DeviceTest.buttonsName(DeviceTest.BUTTON_SECONDARY | 0x100));
    }

    @Test
    public void sourcesAreNamed() {
        /* an S Pen tablet's touchscreen */
        assertEquals("stylus+touchscreen", DeviceTest.sourcesName(DeviceTest.SOURCE_TOUCHSCREEN | DeviceTest.SOURCE_STYLUS));
        /* a Bluetooth stylus is not named twice */
        assertEquals("bluetooth stylus", DeviceTest.sourcesName(DeviceTest.SOURCE_BLUETOOTH_STYLUS));
        /* a keyboard that says it is a gamepad too (issue #5) */
        assertEquals("keyboard+gamepad", DeviceTest.sourcesName(DeviceTest.SOURCE_KEYBOARD | DeviceTest.SOURCE_GAMEPAD));
        assertEquals("mouse", DeviceTest.sourcesName(DeviceTest.SOURCE_MOUSE));
        assertEquals("none", DeviceTest.sourcesName(0));
        /* a source bit this list does not know is shown, not hidden */
        assertEquals("keyboard+0x8000000", DeviceTest.sourcesName(DeviceTest.SOURCE_KEYBOARD | 0x8000000));
    }

    @Test
    public void namesAreOneShortLine() {
        assertEquals("(no name)", DeviceTest.cleanName(null));
        assertEquals("(no name)", DeviceTest.cleanName("  \n "));
        assertEquals("Itbit Keyboard", DeviceTest.cleanName(" Itbit\tKeyboard\n"));
        assertFalse(DeviceTest.cleanName("a\nb").contains("\n"));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 200; i++) sb.append('x');
        String longName = sb.toString();
        assertEquals(DeviceTest.MAX_NAME, DeviceTest.cleanName(longName).length());
        assertTrue(DeviceTest.cleanName(longName).endsWith("…"));
        /* a percent sign is just a character */
        assertEquals("100% Pad", DeviceTest.cleanName("100% Pad"));
    }

    /* ---- routes: what Pen does with it in SAI ---- */

    @Test
    public void touchRoutesFollowTheRealPenCheck() {
        for (int tool = 0; tool <= 5; tool++) {
            boolean pen = DeviceTest.touchRoute(tool, false, DeviceTest.ACTION_DOWN).startsWith("pen");
            assertEquals("tool " + tool, PenInput.isPenTool(tool), pen);
        }
    }

    @Test
    public void touchRoutes() {
        assertEquals("pen (draws in SAI2)", DeviceTest.touchRoute(DeviceTest.TOOL_STYLUS, false, DeviceTest.ACTION_DOWN));
        assertTrue(DeviceTest.touchRoute(DeviceTest.TOOL_ERASER, false, DeviceTest.ACTION_DOWN).contains("eraser"));
        /* a stylus from a source that is also a mouse is still the pen */
        assertEquals("pen (draws in SAI2)", DeviceTest.touchRoute(DeviceTest.TOOL_STYLUS, true, DeviceTest.ACTION_DOWN));
        /* #17's suspect: a pen Android calls a mouse, from the touchscreen: the finger path */
        assertTrue(DeviceTest.touchRoute(DeviceTest.TOOL_MOUSE, false, DeviceTest.ACTION_DOWN).startsWith("finger"));
        /* ...and from a mouse source: no click at all */
        assertEquals("mouse touch-down: dropped, no click", DeviceTest.touchRoute(DeviceTest.TOOL_MOUSE, true, DeviceTest.ACTION_DOWN));
        assertEquals("mouse touch-down: dropped, no click", DeviceTest.touchRoute(DeviceTest.TOOL_MOUSE, true, DeviceTest.ACTION_POINTER_DOWN));
        assertEquals("mouse: moves the cursor only", DeviceTest.touchRoute(DeviceTest.TOOL_MOUSE, true, DeviceTest.ACTION_MOVE));
        assertEquals("mouse: nothing", DeviceTest.touchRoute(DeviceTest.TOOL_MOUSE, true, DeviceTest.ACTION_UP));
        assertTrue(DeviceTest.touchRoute(DeviceTest.TOOL_FINGER, false, DeviceTest.ACTION_DOWN).startsWith("finger"));
        assertTrue(DeviceTest.touchRoute(DeviceTest.TOOL_UNKNOWN, false, DeviceTest.ACTION_MOVE).startsWith("finger"));
    }

    @Test
    public void airRoutes() {
        assertEquals("pen in the air: moves the cursor",
            DeviceTest.motionRoute(DeviceTest.TOOL_STYLUS, false, false, DeviceTest.ACTION_HOVER_MOVE, 0));
        assertEquals("pen in the air: moves the cursor",
            DeviceTest.motionRoute(DeviceTest.TOOL_ERASER, true, false, DeviceTest.ACTION_HOVER_ENTER, 0));
        assertEquals("mouse: left button",
            DeviceTest.motionRoute(DeviceTest.TOOL_MOUSE, true, false, DeviceTest.ACTION_BUTTON_PRESS, DeviceTest.BUTTON_PRIMARY));
        assertEquals("mouse: right button",
            DeviceTest.motionRoute(DeviceTest.TOOL_MOUSE, true, false, DeviceTest.ACTION_BUTTON_RELEASE, DeviceTest.BUTTON_SECONDARY));
        assertEquals("mouse: this button does nothing in SAI2",
            DeviceTest.motionRoute(DeviceTest.TOOL_MOUSE, true, false, DeviceTest.ACTION_BUTTON_PRESS, DeviceTest.BUTTON_TERTIARY));
        assertEquals("mouse: moves the cursor",
            DeviceTest.motionRoute(DeviceTest.TOOL_MOUSE, true, false, DeviceTest.ACTION_HOVER_MOVE, 0));
        assertEquals("mouse wheel: as set under Gestures",
            DeviceTest.motionRoute(DeviceTest.TOOL_MOUSE, true, false, DeviceTest.ACTION_SCROLL, 0));
        assertTrue(DeviceTest.motionRoute(DeviceTest.TOOL_UNKNOWN, false, true, DeviceTest.ACTION_MOVE, 0).startsWith("controller"));
        assertEquals("nothing in SAI2", DeviceTest.motionRoute(DeviceTest.TOOL_FINGER, false, false, DeviceTest.ACTION_HOVER_MOVE, 0));
    }

    private static final int ALPHA = KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC;
    private static final int NON_ALPHA = KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC;
    private static final int SPACE = 62, Z = 54, BUTTON_A = 96, BUTTON_C = 98, BUTTON_L1 = 102, DPAD_UP = 19;

    @Test
    public void keyRoutes() {
        /* the S10 FE+ keyboard report: Space and Z do go to SAI */
        assertEquals("key to SAI2", DeviceTest.keyRoute(ALPHA, SPACE, false, true));
        assertEquals("key to SAI2", DeviceTest.keyRoute(ALPHA, Z, false, true));
        /* a key Winlator has no X key for */
        assertEquals("not a key SAI2 gets (stays with Android)", DeviceTest.keyRoute(ALPHA, 300, false, false));
        /* a typing keyboard Android also calls a gamepad (issue #5): still to SAI */
        assertEquals("key to SAI2", DeviceTest.keyRoute(ALPHA, Z, true, true));
        /* a controller's button with a Gestures row, and one without */
        assertEquals("controller button: does what its Gestures row says", DeviceTest.keyRoute(NON_ALPHA, BUTTON_L1, true, false));
        assertEquals("controller button: does what its Gestures row says", DeviceTest.keyRoute(ALPHA, BUTTON_A, true, false));
        assertEquals("controller button without a Gestures row: nothing in SAI2", DeviceTest.keyRoute(NON_ALPHA, BUTTON_C, true, false));
        /* a D-pad on a controller */
        assertTrue(DeviceTest.keyRoute(NON_ALPHA, DPAD_UP, true, true).startsWith("D-pad"));
        /* Back stays Android's */
        assertTrue(DeviceTest.keyRoute(NON_ALPHA, DeviceTest.KEYCODE_BACK, false, true).startsWith("Android's Back"));
    }

    @Test
    public void keyRoutesFollowTheRealKeyboardCheck() {
        /* every key a typing keyboard sends, mapped, goes to SAI exactly when KeyboardKeys says so */
        for (int code = 0; code < 320; code++) {
            if (code == DeviceTest.KEYCODE_BACK || ControllerKeys.isDpad(code)) continue;
            String r = DeviceTest.keyRoute(ALPHA, code, true, true);
            assertEquals("code " + code, KeyboardKeys.toSai(ALPHA, code), r.equals("key to SAI2"));
        }
    }

    /* ---- the record ---- */

    private static DeviceTest.Motion touch(long ms, int device, int tool, int action, float pressure) {
        DeviceTest.Motion m = new DeviceTest.Motion();
        m.ms = ms;
        m.deviceId = device;
        m.device = device == 1 ? "sec_e-pen" : "XPPen Pen";
        m.source = DeviceTest.SOURCE_TOUCHSCREEN | DeviceTest.SOURCE_STYLUS;
        m.toolType = tool;
        m.action = action;
        m.pressure = pressure;
        m.touch = true;
        return m;
    }

    @Test
    public void movesOfOneStrokeBecomeOneLine() {
        DeviceTest t = new DeviceTest();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.1f));
        t.motion(touch(10, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.2f));
        t.motion(touch(20, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.8f));
        t.motion(touch(30, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.5f));
        t.motion(touch(40, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_UP, 0f));
        List<String> l = t.lines();
        assertEquals(3, l.size());
        assertTrue(l.get(0), l.get(0).contains("touch down, tool stylus") && l.get(0).contains("pressure 0.10"));
        assertTrue(l.get(1), l.get(1).contains("touch move, tool stylus") && l.get(1).contains(" x3")
            && l.get(1).contains("pressure 0.20 to 0.80") && l.get(1).endsWith("-> pen (draws in SAI2)"));
        assertTrue(l.get(2), l.get(2).contains("touch up") && !l.get(2).contains("pressure"));
    }

    @Test
    public void anotherDeviceOrToolStartsANewLine() {
        DeviceTest t = new DeviceTest();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.5f));
        t.motion(touch(5, 2, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.5f));
        t.motion(touch(9, 2, DeviceTest.TOOL_MOUSE, DeviceTest.ACTION_MOVE, 0.5f));
        List<String> l = t.lines();
        assertEquals(3, l.size());
        assertTrue(l.get(2), l.get(2).contains("tool mouse") && l.get(2).endsWith("-> finger (moves the cursor; a tap clicks)"));
    }

    @Test
    public void anOpenLineIsShownAndStillGrows() {
        DeviceTest t = new DeviceTest();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.5f));
        assertEquals(1, t.lines().size());
        t.motion(touch(5, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.6f));
        assertEquals(1, t.lines().size());
        assertTrue(t.lines().get(0).contains(" x2"));
    }

    @Test
    public void heldKeysAreWrittenOnce() {
        DeviceTest t = new DeviceTest();
        DeviceTest.Key k = new DeviceTest.Key();
        k.device = "Itbit Keyboard";
        k.keyCode = SPACE;
        k.keyName = "SPACE";
        k.scanCode = 57;
        k.keyboardType = ALPHA;
        k.mappedToX = true;
        t.key(k);
        k.repeat = 1;
        t.key(k);
        k.repeat = 0;
        k.action = DeviceTest.KEY_UP;
        t.key(k);
        List<String> l = t.lines();
        assertEquals(2, l.size());
        assertTrue(l.get(0), l.get(0).contains("Itbit Keyboard: key SPACE down (code 62, scan 57), typing keyboard  -> key to SAI2"));
        assertTrue(l.get(1), l.get(1).contains("key SPACE up"));
    }

    @Test
    public void aKeyEndsAStrokeLine() {
        DeviceTest t = new DeviceTest();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_HOVER_MOVE, 0f));
        DeviceTest.Key k = new DeviceTest.Key();
        k.keyCode = Z;
        t.key(k);
        t.motion(touch(9, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_HOVER_MOVE, 0f));
        assertEquals(3, t.lines().size());
        assertTrue(t.lines().get(1).contains("key code 54"));
    }

    @Test
    public void stepsAreHeadingsAndEnd() {
        DeviceTest t = new DeviceTest();
        t.start();
        assertEquals(DeviceTest.Step.PEN_DRAW, t.step());
        int n = DeviceTest.Step.values().length;
        for (int i = 1; i < n; i++) assertTrue(t.nextStep());
        assertFalse(t.nextStep());
        assertEquals(DeviceTest.Step.FREE, t.step());
        List<String> l = t.lines();
        assertEquals(n, l.size());
        assertEquals("== step 1 of " + n + ": draw a line with the pen ==", l.get(0));
        assertTrue(l.get(n - 1).startsWith("== step " + n + " of " + n));
    }

    @Test
    public void nothingShowedIsWrittenDown() {
        DeviceTest t = new DeviceTest();
        t.nothingShowed(2500);
        assertTrue(t.lines().get(0).contains("2.5s") && t.lines().get(0).contains("NOTHING showed up"));
    }

    @Test
    public void devicesComingAndGoingAreWrittenDown() {
        DeviceTest t = new DeviceTest();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_HOVER_MOVE, 0f));
        t.deviceNote(1200, "Itbit\nKeyboard", "connected");
        List<String> l = t.lines();
        assertEquals(2, l.size());
        assertTrue(l.get(1), l.get(1).endsWith("1.2s  Itbit Keyboard connected"));
    }

    @Test
    public void onlyTheNewestLinesAreKept() {
        DeviceTest t = new DeviceTest();
        for (int i = 0; i < DeviceTest.MAX_LINES + 25; i++) t.nothingShowed(i);
        List<String> l = t.lines();
        assertEquals(DeviceTest.MAX_LINES + 1, l.size());
        assertEquals("(25 older lines left out)", l.get(0));
    }

    @Test
    public void aPercentInADeviceNameDoesNotBreakTheLine() {
        DeviceTest t = new DeviceTest();
        DeviceTest.Motion m = touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.5f);
        m.device = "Pad 100%s %d";
        t.motion(m);
        m.action = DeviceTest.ACTION_MOVE;
        t.motion(m);
        t.motion(touch(5, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_UP, 0f));
        assertTrue(t.lines().get(0).contains("Pad 100%s %d: touch down"));
        assertTrue(t.lines().get(1).contains("Pad 100%s %d: touch move"));
    }

    @Test
    public void buttonPressesNameTheButton() {
        DeviceTest t = new DeviceTest();
        DeviceTest.Motion m = new DeviceTest.Motion();
        m.device = "Mouse";
        m.source = DeviceTest.SOURCE_MOUSE;
        m.toolType = DeviceTest.TOOL_MOUSE;
        m.action = DeviceTest.ACTION_BUTTON_PRESS;
        m.actionButton = DeviceTest.BUTTON_SECONDARY;
        m.buttons = DeviceTest.BUTTON_SECONDARY;
        t.motion(m);
        String line = t.lines().get(0);
        assertTrue(line, line.contains("air button press") && line.contains("this button secondary") && line.endsWith("-> mouse: right button"));
    }

    @Test
    public void tiltIsShownInDegrees() {
        DeviceTest t = new DeviceTest();
        DeviceTest.Motion m = touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.5f);
        m.tilt = (float) Math.toRadians(30);
        t.motion(m);
        assertTrue(t.lines().get(0), t.lines().get(0).contains("tilt 30°, leaning 180°"));
    }

    /* the same numbers whether Android hands the pen over on the screen or as pen + mouse */
    @Test
    public void bothKindsOfPenShowTheLeanSaiGets() {
        for (int source : new int[] {DeviceTest.SOURCE_STYLUS | DeviceTest.SOURCE_TOUCHSCREEN,
                                     DeviceTest.SOURCE_STYLUS | DeviceTest.SOURCE_MOUSE}) {
            DeviceTest t = new DeviceTest();
            DeviceTest.Motion m = touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.5f);
            m.source = source;
            m.tilt = (float) Math.toRadians(40);
            m.orientation = (float) Math.toRadians(-90);
            t.motion(m);
            assertTrue(t.lines().get(0), t.lines().get(0).contains("tilt 40°, leaning 90°"));
        }
    }

    @Test
    public void anUprightPenShowsNoLean() {
        DeviceTest t = new DeviceTest();
        DeviceTest.Motion m = touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.5f);
        m.tilt = (float) Math.toRadians(2);
        t.motion(m);
        assertFalse(t.lines().get(0), t.lines().get(0).contains("leaning"));
    }

    @Test
    public void devicesAreDescribedWithoutIds() {
        String d = DeviceTest.describeDevice("XPPen Pen", 0x28bd, 0x0914,
            DeviceTest.SOURCE_TOUCHSCREEN | DeviceTest.SOURCE_STYLUS, 0, DeviceTest.Connection.PLUGGED_IN, false,
            Arrays.asList(DeviceTest.axis("PRESSURE", 0f, 1f), DeviceTest.axis("X", 0f, 2159f)));
        assertEquals("XPPen Pen [28bd:0914], plugged in or wireless, seen as pen + touchscreen: stylus+touchscreen, no keys, axes: pressure 0..1, x 0..2159", d);
        String k = DeviceTest.describeDevice("8BitDo Micro", 0x2dc8, 0x9020,
            DeviceTest.SOURCE_KEYBOARD | DeviceTest.SOURCE_GAMEPAD, KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC,
            DeviceTest.Connection.BLUETOOTH, true, Collections.emptyList());
        assertEquals("8BitDo Micro [2dc8:9020], Bluetooth, seen as controller: keyboard+gamepad, keys, no letters, Pen takes it for a controller", k);
        assertEquals("tilt 0..1.57", DeviceTest.axis("TILT", 0f, 1.5708f));
    }

    @Test
    public void connections() {
        assertEquals(DeviceTest.Connection.VIRTUAL, DeviceTest.connection(true, true, true));
        assertEquals(DeviceTest.Connection.BLUETOOTH, DeviceTest.connection(false, true, true));
        assertEquals(DeviceTest.Connection.PLUGGED_IN, DeviceTest.connection(false, true, false));
        assertEquals(DeviceTest.Connection.BUILT_IN, DeviceTest.connection(false, false, false));
    }

    @Test
    public void kindsInPlainWords() {
        /* the S Pen (sec_e-pen on a Tab S6 Lite): pen + touchscreen, its button keys not listed */
        assertEquals(Arrays.asList(DeviceTest.Kind.PEN, DeviceTest.Kind.TOUCHSCREEN),
            DeviceTest.kinds(DeviceTest.SOURCE_STYLUS | DeviceTest.SOURCE_TOUCHSCREEN | DeviceTest.SOURCE_KEYBOARD,
                KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC, false));
        assertEquals(Arrays.asList(DeviceTest.Kind.KEYBOARD),
            DeviceTest.kinds(DeviceTest.SOURCE_KEYBOARD, KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC, false));
        /* a typing keyboard Android also calls a gamepad (issue #5) */
        assertEquals(Arrays.asList(DeviceTest.Kind.KEYBOARD, DeviceTest.Kind.CONTROLLER),
            DeviceTest.kinds(DeviceTest.SOURCE_KEYBOARD | DeviceTest.SOURCE_GAMEPAD, KeyboardKeys.KEYBOARD_TYPE_ALPHABETIC, true));
        assertEquals(Arrays.asList(DeviceTest.Kind.MOUSE), DeviceTest.kinds(DeviceTest.SOURCE_MOUSE, 0, false));
        assertEquals(Arrays.asList(DeviceTest.Kind.TOUCHPAD), DeviceTest.kinds(DeviceTest.SOURCE_TOUCHPAD, 0, false));
        /* the volume keys */
        assertEquals(Arrays.asList(DeviceTest.Kind.BUTTONS),
            DeviceTest.kinds(DeviceTest.SOURCE_KEYBOARD, KeyboardKeys.KEYBOARD_TYPE_NON_ALPHABETIC, false));
        assertTrue(DeviceTest.kinds(0x80000000, 0, false).isEmpty());
    }

    @Test
    public void stepsCanGoBackAndJump() {
        DeviceTest t = new DeviceTest();
        t.start();
        assertFalse(t.previousStep());
        assertTrue(t.goTo(DeviceTest.Step.KEYS));
        assertFalse(t.goTo(DeviceTest.Step.KEYS));
        assertTrue(t.previousStep());
        assertEquals(DeviceTest.Step.FINGER, t.step());
        List<String> l = t.lines();
        assertEquals(3, l.size());
        assertTrue(l.get(1), l.get(1).startsWith("== step 6 of 7"));
        assertTrue(l.get(2), l.get(2).startsWith("== step 5 of 7"));
    }

    @Test
    public void theSummarySaysWhenThePenNeverCameAsAPen() {
        /* #17's case: the pen draws, but Android calls it a finger */
        DeviceTest t = new DeviceTest();
        t.start();
        t.motion(touch(0, 2, DeviceTest.TOOL_FINGER, DeviceTest.ACTION_DOWN, 1f));
        t.motion(touch(5, 2, DeviceTest.TOOL_FINGER, DeviceTest.ACTION_MOVE, 1f));
        List<String> s = t.summary();
        assertTrue(s.get(0), s.get(0).startsWith("! No touch came as a pen") && s.get(0).contains("finger"));
        assertTrue(s.contains("! No pen in the air (hover) in any step."));
        assertTrue(s.toString(), s.contains("step 1 (draw a line with the pen): 2 finger touches"));
        assertTrue(s.get(s.size() - 1), s.get(s.size() - 1).startsWith("not done: 2 hold the pen in the air"));
    }

    @Test
    public void theSummaryCountsEachStep() {
        DeviceTest t = new DeviceTest();
        t.start();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.1f));
        t.motion(touch(5, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 0.6f));
        t.motion(touch(9, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_UP, 0f));
        t.goTo(DeviceTest.Step.PEN_BUTTONS);
        DeviceTest.Motion b = touch(20, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.3f);
        b.buttons = DeviceTest.BUTTON_STYLUS_PRIMARY;
        t.motion(b);
        DeviceTest.Motion air = touch(30, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_HOVER_MOVE, 0f);
        air.touch = false;
        t.motion(air);
        t.goTo(DeviceTest.Step.KEYS);
        DeviceTest.Key k = new DeviceTest.Key();
        k.keyCode = SPACE;
        k.keyboardType = ALPHA;
        k.mappedToX = true;
        t.key(k);
        k.action = DeviceTest.KEY_UP;
        t.key(k);   /* an up is not a second key */
        t.nothingShowed(40);
        List<String> s = t.summary();
        assertEquals("The pen came as a pen, pressure 0.10 to 0.60.", s.get(0));
        assertTrue(s.toString(), s.contains("! \"Nothing showed up\" was pressed 1 time."));
        assertTrue(s.toString(), s.contains("step 1 (draw a line with the pen): 3 pen touches, pressure 0.10 to 0.60"));
        assertTrue(s.toString(), s.contains("step 3 (press the pen's buttons, in the air and while touching): "
            + "1 pen touches with a button held, pressure 0.30 to 0.30, 1 pen in the air"));
        assertTrue(s.toString(), s.contains("step 6 (press each key or button, one at a time): 1 keys to SAI2, 1 NOTHING showed up"));
        assertTrue(s.toString(), s.get(s.size() - 1).startsWith("not done: 2 hold"));
        assertFalse(s.toString(), s.toString().contains("No pen in the air"));
    }

    @Test
    public void aPenWhosePressureNeverChangesIsFlagged() {
        DeviceTest t = new DeviceTest();
        t.start();
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 1f));
        t.motion(touch(5, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_MOVE, 1f));
        assertEquals("! The pen came as a pen, but its pressure never changed (always 1.00).", t.summary().get(0));
    }

    @Test
    public void theTextHasTheHeaderDevicesAndLines() {
        DeviceTest t = new DeviceTest();
        t.start();
        String text = t.text(Arrays.asList("Pen 0.7.2-pretest3 (81)", "Device: XPPen MagicDrawingPad"), Collections.emptyList());
        assertTrue(text.startsWith("Pen: Test a device\nPen 0.7.2-pretest3 (81)\nDevice: XPPen MagicDrawingPad\n"));
        assertTrue(text.contains("\nInput devices:\n- none\n"));
        assertTrue(text.contains("\nSummary:\n! No touch came as a pen"));
        assertTrue(text.contains("== step 1 of"));
    }

    /* ---- a pen that Winlator's pointer capture takes (PenGrab, #17) ---- */

    private static DeviceTest.Motion grabbedPen(long ms, int action, boolean touch) {
        DeviceTest.Motion m = touch(ms, 2, DeviceTest.TOOL_STYLUS, action, touch ? 0.2f : 0f);
        m.source = DeviceTest.SOURCE_STYLUS | DeviceTest.SOURCE_MOUSE;
        m.touch = touch;
        return m;
    }

    @Test
    public void aPenAsPenAndMouseIsTakenWhileTheCaptureIsOn() {
        DeviceTest t = new DeviceTest();
        t.setCaptureOn(true);
        t.motion(grabbedPen(0, DeviceTest.ACTION_DOWN, true));
        t.motion(grabbedPen(10, DeviceTest.ACTION_HOVER_MOVE, false));
        String all = String.join("\n", t.lines());
        assertTrue(all.contains("-> " + DeviceTest.grabbedRoute(true)));
        assertTrue(all.contains("-> " + DeviceTest.grabbedRoute(false)));
        assertTrue(DeviceTest.grabbedRoute(true).contains("NOTHING in SAI2"));
        assertTrue(String.join("\n", t.summary()).contains("pen + mouse"));
    }

    @Test
    public void theSamePenDrawsWithTheCaptureOff() {
        DeviceTest t = new DeviceTest();
        t.setCaptureOn(false);
        t.motion(grabbedPen(0, DeviceTest.ACTION_DOWN, true));
        assertTrue(String.join("\n", t.lines()).contains("-> pen (draws in SAI2)"));
        assertFalse(String.join("\n", t.summary()).contains("pen + mouse"));
    }

    @Test
    public void anSPenIsNeverTaken() {
        DeviceTest t = new DeviceTest();
        t.setCaptureOn(true);
        t.motion(touch(0, 1, DeviceTest.TOOL_STYLUS, DeviceTest.ACTION_DOWN, 0.3f));
        assertTrue(String.join("\n", t.lines()).contains("-> pen (draws in SAI2)"));
    }
}

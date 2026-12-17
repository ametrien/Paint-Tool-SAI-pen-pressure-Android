package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.InputDevice;
import java.util.Arrays;
import org.junit.Test;

public class PenGrabTest {
    private static final int STYLUS_MOUSE = InputDevice.SOURCE_STYLUS | InputDevice.SOURCE_MOUSE;
    private static final int STYLUS_SCREEN = InputDevice.SOURCE_STYLUS | InputDevice.SOURCE_TOUCHSCREEN;

    @Test
    public void whichDevicesWinlatorTakes() {
        /* the Magic Drawing Pad's tct_stylus, a USB Intuos */
        assertTrue(PenGrab.grabbable(STYLUS_MOUSE));
        assertTrue(PenGrab.grabbable(InputDevice.SOURCE_BLUETOOTH_STYLUS | InputDevice.SOURCE_MOUSE));
        /* an S Pen, the Magic Drawing Pad's Serial-handwrite-board */
        assertFalse(PenGrab.grabbable(STYLUS_SCREEN));
        assertFalse(PenGrab.grabbable(STYLUS_SCREEN | InputDevice.SOURCE_MOUSE));
        /* a plain mouse, a touchscreen, a keyboard */
        assertFalse(PenGrab.grabbable(InputDevice.SOURCE_MOUSE));
        assertFalse(PenGrab.grabbable(InputDevice.SOURCE_TOUCHSCREEN));
        assertFalse(PenGrab.grabbable(InputDevice.SOURCE_KEYBOARD));
        /* a captured event is a touchpad, not a pointer */
        assertFalse(PenGrab.grabbable(InputDevice.SOURCE_TOUCHPAD));
    }

    @Test
    public void whatOneTouchSays() {
        int stylus = DeviceTest.TOOL_STYLUS, eraser = DeviceTest.TOOL_ERASER, finger = DeviceTest.TOOL_FINGER;
        assertEquals(PenGrab.Answer.GRABBED, PenGrab.fromEvent(STYLUS_MOUSE, stylus));
        assertEquals(PenGrab.Answer.GRABBED, PenGrab.fromEvent(STYLUS_MOUSE, eraser));
        assertEquals(PenGrab.Answer.SCREEN, PenGrab.fromEvent(STYLUS_SCREEN, stylus));
        assertEquals(PenGrab.Answer.SCREEN, PenGrab.fromEvent(InputDevice.SOURCE_TOUCHSCREEN, stylus));
        assertNull(PenGrab.fromEvent(InputDevice.SOURCE_TOUCHSCREEN, finger));
        assertNull(PenGrab.fromEvent(InputDevice.SOURCE_MOUSE, DeviceTest.TOOL_MOUSE));
        assertNull(PenGrab.fromEvent(STYLUS_MOUSE, finger));
    }

    @Test
    public void theKeyIgnoresOrder() {
        assertEquals(PenGrab.devicesKey(Arrays.asList("a", "b")), PenGrab.devicesKey(Arrays.asList("b", "a")));
        assertNotEquals(PenGrab.devicesKey(Arrays.asList("a")), PenGrab.devicesKey(Arrays.asList("a", "b")));
    }

    @Test
    public void answersAreKeptPerSetOfDevices() {
        String s = PenGrab.store("k1", PenGrab.Answer.GRABBED);
        assertEquals(PenGrab.Answer.GRABBED, PenGrab.answerFor(s, "k1"));
        assertNull(PenGrab.answerFor(s, "k2"));
        assertNull(PenGrab.answerFor(null, "k1"));
        assertNull(PenGrab.answerFor("k1|NOPE", "k1"));
        assertNull(PenGrab.answerFor("garbage", "k1"));
    }

    @Test
    public void beforeStart() {
        String k = "k";
        /* no such pen, or the setting is already off: start */
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(true, null, null));
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(false, k, null));
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(false, k, PenGrab.store(k, PenGrab.Answer.GRABBED)));
        /* not known yet: one pen touch */
        assertEquals(PenGrab.Before.ASK_FOR_A_TOUCH, PenGrab.beforeStart(true, k, null));
        assertEquals(PenGrab.Before.ASK_FOR_A_TOUCH, PenGrab.beforeStart(true, k, PenGrab.store("other", PenGrab.Answer.SCREEN)));
        /* known */
        assertEquals(PenGrab.Before.OFFER_THE_FIX, PenGrab.beforeStart(true, k, PenGrab.store(k, PenGrab.Answer.GRABBED)));
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(true, k, PenGrab.store(k, PenGrab.Answer.SCREEN)));
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(true, k, PenGrab.store(k, PenGrab.Answer.FINGERS)));
        assertEquals(PenGrab.Before.START, PenGrab.beforeStart(true, k, PenGrab.store(k, PenGrab.Answer.ANYWAY)));
    }

    @Test
    public void aPenTouchOutweighsAChoice() {
        assertFalse(PenGrab.keep(null, null));
        assertTrue(PenGrab.keep(PenGrab.Answer.GRABBED, null));
        assertTrue(PenGrab.keep(PenGrab.Answer.GRABBED, PenGrab.Answer.FINGERS));
        assertTrue(PenGrab.keep(PenGrab.Answer.SCREEN, PenGrab.Answer.ANYWAY));
        assertFalse(PenGrab.keep(PenGrab.Answer.SCREEN, PenGrab.Answer.GRABBED));
        assertFalse(PenGrab.keep(PenGrab.Answer.GRABBED, PenGrab.Answer.SCREEN));
    }

    @Test
    public void winlatorsKeyIsTheOneItReads() {
        assertEquals("capture_pointer_on_external_mouse", PenGrab.PREF_CAPTURE);
    }
}

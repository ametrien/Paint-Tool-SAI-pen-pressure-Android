package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MouseWheelTest {
    @Test
    public void eachModifierPicksItsRow() {
        assertEquals(Gestures.Input.WHEEL_UP, MouseWheel.input(true, 0));
        assertEquals(Gestures.Input.WHEEL_DOWN, MouseWheel.input(false, 0));
        assertEquals(Gestures.Input.CTRL_WHEEL_UP, MouseWheel.input(true, MouseWheel.CTRL));
        assertEquals(Gestures.Input.CTRL_WHEEL_DOWN, MouseWheel.input(false, MouseWheel.CTRL));
        assertEquals(Gestures.Input.SHIFT_WHEEL_UP, MouseWheel.input(true, MouseWheel.SHIFT));
        assertEquals(Gestures.Input.SHIFT_WHEEL_DOWN, MouseWheel.input(false, MouseWheel.SHIFT));
        assertEquals(Gestures.Input.ALT_WHEEL_UP, MouseWheel.input(true, MouseWheel.ALT));
        assertEquals(Gestures.Input.ALT_WHEEL_DOWN, MouseWheel.input(false, MouseWheel.ALT));
    }

    @Test
    public void capsAndNumLockAreNotHeld() {
        assertEquals(Gestures.Input.WHEEL_UP, MouseWheel.input(true, 2 | 16));
        assertEquals(Gestures.Input.CTRL_WHEEL_DOWN, MouseWheel.input(false, MouseWheel.CTRL | 2 | 16));
    }

    @Test
    public void twoModifiersGoToSaiAsTheyAre() {
        assertNull(MouseWheel.input(true, MouseWheel.CTRL | MouseWheel.SHIFT));
        assertNull(MouseWheel.input(false, MouseWheel.CTRL | MouseWheel.ALT | MouseWheel.SHIFT));
    }

    @Test
    public void rowsKnowTheirModifierAndWay() {
        for (Gestures.Input in : Gestures.wheelInputs()) {
            int mod = MouseWheel.modifier(in);
            assertEquals(in.id, in, MouseWheel.input(MouseWheel.isUp(in), mod));
        }
        assertEquals(0, MouseWheel.modifier(Gestures.Input.TWO_TAP));
        assertTrue(MouseWheel.isUp(Gestures.Input.ALT_WHEEL_UP));
        assertFalse(MouseWheel.isUp(Gestures.Input.ALT_WHEEL_DOWN));
    }

    @Test
    public void theModifierFlagsAreXs() {
        /* com.winlator.xserver.Keyboard.getModifierFlag */
        assertEquals(1, MouseWheel.SHIFT);
        assertEquals(4, MouseWheel.CTRL);
        assertEquals(8, MouseWheel.ALT);
    }
}

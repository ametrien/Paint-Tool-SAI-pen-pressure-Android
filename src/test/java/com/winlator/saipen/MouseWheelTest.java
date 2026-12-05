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

    @Test
    public void anOrdinaryWheelIsOneNotchPerStep() {
        MouseWheel.Notches n = new MouseWheel.Notches();
        assertEquals(1, n.add(1f));
        assertEquals(-1, n.add(-1f));
        assertEquals(0, n.add(0f));
    }

    @Test
    public void aSmoothWheelsPartsAddUpToNotches() {
        MouseWheel.Notches n = new MouseWheel.Notches();
        for (int i = 0; i < 7; i++) assertEquals("an eighth of a notch was dropped before", 0, n.add(0.125f));
        assertEquals(1, n.add(0.125f));
        int made = 0;
        for (int i = 0; i < 10; i++) made += n.add(-0.1f);
        assertEquals("ten tenths make one, even with float's rounding", -1, made);
    }

    @Test
    public void aFastSpinCountsEachNotchAndTurningRoundStartsAfresh() {
        MouseWheel.Notches n = new MouseWheel.Notches();
        assertEquals(3, n.add(3f));
        assertEquals(0, n.add(0.6f));
        assertEquals("the other way: the 0.6 up is forgotten", 0, n.add(-0.6f));
        assertEquals(-1, n.add(-0.4f));
        assertEquals("at most a queue's worth at once", MouseWheel.QUEUE_MAX, n.add(100f));
        assertEquals(0, n.add(Float.NaN));
    }
}

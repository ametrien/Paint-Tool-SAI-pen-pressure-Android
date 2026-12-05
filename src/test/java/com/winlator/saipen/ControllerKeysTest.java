package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

public class ControllerKeysTest {
    @Test
    public void everyButtonHasItsRowAndEveryRowAButton() {
        /* android.view.KeyEvent's codes */
        assertEquals(Gestures.Input.PAD_UP, ControllerKeys.input(19));
        assertEquals(Gestures.Input.PAD_RIGHT, ControllerKeys.input(22));
        assertEquals(Gestures.Input.PAD_A, ControllerKeys.input(96));
        assertEquals(Gestures.Input.PAD_Y, ControllerKeys.input(100));
        assertEquals(Gestures.Input.PAD_L2, ControllerKeys.input(104));
        assertEquals(Gestures.Input.PAD_START, ControllerKeys.input(108));
        assertEquals(Gestures.Input.PAD_SELECT, ControllerKeys.input(109));
        assertEquals(Gestures.Input.PAD_HOME, ControllerKeys.input(110));
        assertNull("C is no row", ControllerKeys.input(98));
        assertNull("a letter is no row", ControllerKeys.input(29));
        Set<Gestures.Input> seen = new HashSet<>();
        for (int k = 0; k < 300; k++) if (ControllerKeys.input(k) != null) seen.add(ControllerKeys.input(k));
        assertEquals(new HashSet<>(Gestures.controllerInputs()), seen);
    }

    @Test
    public void theHatPressesAndLetsGoOfTheDirections() {
        ControllerKeys.HatState h = new ControllerKeys.HatState();
        assertEquals("[pad_up down]", h.move(0, -1).toString());
        assertTrue("held still: nothing new", h.move(0, -1).isEmpty());
        assertEquals("up and right at once", "[pad_right down]", h.move(1, -1).toString());
        assertEquals("[pad_right up, pad_up up, pad_left down, pad_down down]", h.move(-1, 1).toString());
        assertEquals("[pad_left up, pad_down up]", h.move(0, 0).toString());
        assertEquals("a slightly off axis still counts", "[pad_down down]", h.move(0.02f, 0.98f).toString());
    }

    @Test
    public void theDpadKeysAreTheFourDirections() {
        assertTrue(ControllerKeys.isDpad(19));
        assertTrue(ControllerKeys.isDpad(22));
        assertTrue("centre is no direction", !ControllerKeys.isDpad(23));
        assertTrue("A is no direction", !ControllerKeys.isDpad(96));
    }

    @Test
    public void theLeftStickStandsInForTheHatWhileTheHatIsInTheMiddle() {
        assertEquals(-1f, ControllerKeys.padAxis(-1f, 0f), 0f);
        assertEquals("the hat wins", 1f, ControllerKeys.padAxis(1f, -1f), 0f);
        assertEquals(1f, ControllerKeys.padAxis(0f, 0.9f), 0f);
        assertEquals(-1f, ControllerKeys.padAxis(0f, -1f), 0f);
        assertEquals("a stick barely moved is the middle", 0f, ControllerKeys.padAxis(0f, 0.3f), 0f);
        ControllerKeys.HatState h = new ControllerKeys.HatState();
        assertEquals("[pad_left down]", h.move(ControllerKeys.padAxis(0f, -1f), ControllerKeys.padAxis(0f, 0f)).toString());
        assertEquals("[pad_left up]", h.move(ControllerKeys.padAxis(0f, -0.1f), ControllerKeys.padAxis(0f, 0f)).toString());
    }

    @Test
    public void analogTriggersPressL2AndR2WithoutFlickering() {
        ControllerKeys.TriggerState t = new ControllerKeys.TriggerState();
        assertTrue("resting", t.move(0f, 0f).isEmpty());
        assertTrue("a light touch", t.move(0.3f, 0f).isEmpty());
        assertEquals("[pad_l2 down]", t.move(0.6f, 0f).toString());
        assertTrue("held near the middle: still down", t.move(0.45f, 0f).isEmpty());
        assertEquals("[pad_l2 up, pad_r2 down]", t.move(0.1f, 1f).toString());
        assertEquals("[pad_r2 up]", t.move(0f, 0f).toString());
        assertTrue(ControllerKeys.isTriggerKey(104));
        assertTrue(ControllerKeys.isTriggerKey(105));
        assertTrue("L1 is no trigger", !ControllerKeys.isTriggerKey(102));
    }
}

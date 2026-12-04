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
}

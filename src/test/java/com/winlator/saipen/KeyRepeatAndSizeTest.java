package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class KeyRepeatAndSizeTest {
    @Test
    public void aRepeatWaitsForThePressBefore() {
        for (int keys = 1; keys <= 4; keys++)
            assertTrue("keys " + keys, KeyRepeat.everyMs(keys) > KeyRepeat.pressMs(keys));
        assertEquals("Ctrl+Z: 110 ms a press", 110, KeyRepeat.pressMs(2));
        assertTrue(KeyRepeat.everyMs(1) >= KeyRepeat.MIN_EVERY_MS);
        assertTrue("a quick tap does not repeat", KeyRepeat.FIRST_MS >= 300);
    }

    @Test
    public void sizes() {
        assertEquals(1f, KeysSize.scale(KeysSize.BY_DEFAULT), 0f);
        assertEquals("unknown: medium", 1f, KeysSize.scale(9), 0f);
        assertTrue(KeysSize.scale(KeysSize.SMALL) < 1f);
        assertTrue(KeysSize.scale(KeysSize.LARGE) > 1f);
        assertTrue("Cancel over SAI puts it back", SettingsUndo.covers(KeysSize.PREF));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class KeyLabelsTest {
    @Test
    public void saiNamesTheFirstButtons() {
        assertEquals(KeyLabels.Meaning.UNDO, KeyLabels.meaning(Shortcut.parse("Ctrl+Z")));
        assertEquals("held or once, the same keys", KeyLabels.Meaning.UNDO, KeyLabels.meaning(Shortcut.parse("hold Ctrl+Z")));
        assertEquals(KeyLabels.Meaning.REDO, KeyLabels.meaning(Shortcut.parse("Ctrl+Y")));
        assertEquals(KeyLabels.Meaning.TRANSFORM, KeyLabels.meaning(Shortcut.parse("Ctrl+T")));
        assertEquals(KeyLabels.Meaning.HUE_SATURATION, KeyLabels.meaning(Shortcut.parse("Ctrl+U")));
        assertEquals(KeyLabels.Meaning.PANELS, KeyLabels.meaning(Shortcut.parse("Tab")));
        assertNull("other modifiers: other things", KeyLabels.meaning(Shortcut.parse("Ctrl+Shift+Z")));
        assertNull(KeyLabels.meaning(Shortcut.parse("Ctrl+Tab")));
        assertNull("Ctrl alone has no one meaning", KeyLabels.meaning(Shortcut.parse("hold Ctrl")));
        assertNull(KeyLabels.meaning(Shortcut.parse("Enter")));
        assertNull(KeyLabels.meaning(Shortcut.exitSai()));
        assertNull(KeyLabels.meaning(Shortcut.keyboard()));
        assertNull(KeyLabels.meaning(null));
    }

    @Test
    public void theFirstButtonsHaveSaisNames() {
        for (Shortcut s : Shortcut.parseList(Shortcut.DEFAULTS)) {
            if (s.special() || s.key == null || s.key.equals("Enter")) continue;
            assertTrue(s.toString(), KeyLabels.meaning(s) != null);
        }
    }

    @Test
    public void theThreeChoices() {
        assertEquals(Collections.singletonList("Ctrl+Z"), KeyLabels.lines(KeyLabels.KEYS, false, "Ctrl+Z", "Undo"));
        assertEquals(Collections.singletonList("Undo"), KeyLabels.lines(KeyLabels.NAMES, false, "Ctrl+Z", "Undo"));
        assertEquals(Arrays.asList("Undo", "Ctrl+Z"), KeyLabels.lines(KeyLabels.BOTH, false, "Ctrl+Z", "Undo"));
    }

    @Test
    public void noNameShowsTheKeysWhateverTheChoice() {
        for (int mode : new int[]{KeyLabels.KEYS, KeyLabels.NAMES, KeyLabels.BOTH}) {
            assertEquals(Collections.singletonList("Enter"), KeyLabels.lines(mode, false, "Enter", null));
            assertEquals("a name the same as the keys: one line",
                         Collections.singletonList("Tab"), KeyLabels.lines(mode, false, "Tab", "Tab"));
        }
    }

    @Test
    public void exitSaiShowsItsOwnNameEvenWithKeysShown() {
        assertEquals("no keys to show instead", Collections.singletonList("Quit"),
                     KeyLabels.lines(KeyLabels.KEYS, true, "Exit SAI", "Quit"));
        assertEquals(Arrays.asList("Quit", "Exit SAI"), KeyLabels.lines(KeyLabels.BOTH, true, "Exit SAI", "Quit"));
        assertEquals(Collections.singletonList("Exit SAI"), KeyLabels.lines(KeyLabels.KEYS, true, "Exit SAI", null));
    }

    @Test
    public void anUnknownChoiceIsKeys() {
        assertEquals(KeyLabels.KEYS, KeyLabels.of(7));
        assertEquals(KeyLabels.KEYS, KeyLabels.of(-1));
        assertEquals(KeyLabels.BOTH, KeyLabels.of(KeyLabels.BOTH));
        assertEquals(Collections.singletonList("Ctrl+Z"), KeyLabels.lines(9, false, "Ctrl+Z", "Undo"));
    }

    @Test
    public void aaGoesRound() {
        assertEquals(KeyLabels.NAMES, KeyLabels.next(KeyLabels.KEYS));
        assertEquals(KeyLabels.BOTH, KeyLabels.next(KeyLabels.NAMES));
        assertEquals(KeyLabels.KEYS, KeyLabels.next(KeyLabels.BOTH));
        assertEquals(KeyLabels.NAMES, KeyLabels.next(42));
    }

    @Test
    public void theDot() {
        assertEquals("Move", KeyLabels.dotWord(KeyLabels.NAMES, "Ctrl", "Move"));
        assertEquals("Ctrl", KeyLabels.dotWord(KeyLabels.BOTH, "Ctrl", "Move"));
        assertEquals("Ctrl", KeyLabels.dotWord(KeyLabels.KEYS, "Ctrl", "Move"));
        assertEquals("Ctrl", KeyLabels.dotWord(KeyLabels.NAMES, "Ctrl", null));
    }

    @Test
    public void cancelOverSaiPutsTheChoiceBack() {
        assertTrue(SettingsUndo.covers(KeyLabels.PREF));
    }
}

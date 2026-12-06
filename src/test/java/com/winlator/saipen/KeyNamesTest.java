package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class KeyNamesTest {
    @Test
    public void aNameBelongsToTheKeys() {
        Map<String, String> n = KeyNames.with(new LinkedHashMap<>(), Shortcut.parse("Ctrl+Z"), "Undo");
        assertEquals("Undo", KeyNames.of(n, Shortcut.parse("Ctrl+Z")));
        assertEquals("held or once, the same keys", "Undo", KeyNames.of(n, Shortcut.parse("hold Ctrl+Z")));
        assertNull("other keys, no name", KeyNames.of(n, Shortcut.parse("Ctrl+Shift+Z")));
    }

    @Test
    public void everyGroupShowsTheSameName() {
        /* the owner, 2026-12-06: named once, on every button with those keys,
         * in a group made later too */
        Map<String, String> n = KeyNames.with(new LinkedHashMap<>(), Shortcut.parse("Ctrl+Shift+N"), "New layer");
        List<KeyGroups.Group> groups = KeyGroups.parse("Ctrl+Shift+N\n--\nCtrl+Z\nCtrl+Shift+N\n-- hidden");
        assertEquals("New layer", KeyNames.of(n, groups.get(0).buttons.get(0)));
        assertEquals("New layer", KeyNames.of(n, groups.get(1).buttons.get(1)));
        assertEquals("New layer", KeyNames.of(n, Shortcut.parseList("hold Ctrl+Shift+N").get(0)));
    }

    @Test
    public void savedAndReadBack() {
        Map<String, String> n = new LinkedHashMap<>();
        n = KeyNames.with(n, Shortcut.parse("Ctrl+Z"), "Undo");
        n = KeyNames.with(n, Shortcut.parse("Ctrl+-"), "Zoom out");
        n = KeyNames.with(n, Shortcut.exitSai(), "Quit");
        n = KeyNames.with(n, Shortcut.bringBack(), "Back");
        String saved = KeyNames.join(n);
        assertEquals("Ctrl+Z | Undo\nCtrl+- | Zoom out\nExit SAI | Quit\nBring SAI back | Back", saved);
        assertEquals(n, KeyNames.parse(saved));
    }

    @Test
    public void readsWhatIsWrittenByHand() {
        Map<String, String> n = KeyNames.parse(" ctrl + z |  Undo \nhold ctrl | Move\nexit sai|Quit\nCtrl+Z | a|b");
        assertEquals("the keys as SAI Pen writes them; a later line wins",
                     "a|b", n.get("Ctrl+Z"));
        assertEquals("Move", n.get("Ctrl"));
        assertEquals("Quit", n.get(Shortcut.EXIT_SAI));
    }

    @Test
    public void junkIsLeftOut() {
        Map<String, String> n = KeyNames.parse("Ctrl+Banana | x\nno bar\n| Undo\nCtrl+Y |   \nKeyboard | Typing\n\n");
        assertTrue(n.toString(), n.isEmpty());
        assertTrue(KeyNames.parse(null).isEmpty());
        assertEquals("", KeyNames.join(new LinkedHashMap<>()));
    }

    @Test
    public void theKeyboardStaysAKeyboard() {
        assertFalse("the owner, 2026-12-06", KeyNames.canBeNamed(Shortcut.keyboard()));
        assertTrue(KeyNames.canBeNamed(Shortcut.exitSai()));
        assertTrue(KeyNames.canBeNamed(Shortcut.parse("Tab")));
        assertTrue(KeyNames.with(new LinkedHashMap<>(), Shortcut.keyboard(), "Typing").isEmpty());
    }

    @Test
    public void anEmptyNameTakesItAway() {
        Map<String, String> n = KeyNames.with(new LinkedHashMap<>(), Shortcut.parse("Ctrl+Z"), "Undo");
        assertTrue(KeyNames.with(n, Shortcut.parse("Ctrl+Z"), "  ").isEmpty());
        assertTrue(KeyNames.with(n, Shortcut.parse("Ctrl+Z"), null).isEmpty());
        assertEquals("the map given stays as it was", "Undo", n.get("Ctrl+Z"));
    }

    @Test
    public void namesAreOneShortLine() {
        assertEquals("a b", KeyNames.clean(" a\nb\t"));
        assertNull(KeyNames.clean(" \n "));
        assertEquals(KeyNames.MAX_NAME, KeyNames.clean("abcdefghijklmnopqrstuvwxyz").length());
        StringBuilder e = new StringBuilder();
        for (int i = 0; i < KeyNames.MAX_NAME + 3; i++) e.append("🎨");
        String cut = KeyNames.clean(e.toString());
        assertEquals("cut by characters, none split in two", KeyNames.MAX_NAME, cut.codePointCount(0, cut.length()));
    }

    @Test
    public void cancelOverSaiPutsTheNamesBack() {
        assertTrue(SettingsUndo.covers(KeyNames.PREF));
    }

    @Test
    public void theButtonsListIsAsBefore() {
        /* names are kept apart: an older SAI Pen still reads the buttons */
        assertEquals(Shortcut.DEFAULTS, Shortcut.joinList(Shortcut.buttonsOf(null)));
    }

    @Test
    public void theListHasEachShortcutOnce() {
        Map<String, String> n = new LinkedHashMap<>();
        n = KeyNames.with(n, Shortcut.parse("Ctrl+Shift+N"), "New layer");
        n = KeyNames.with(n, Shortcut.parse("Ctrl+Z"), "Back");
        List<Shortcut> l = KeyNames.listed(Shortcut.parseList("hold Ctrl\nCtrl+Z\nKeyboard\nExit SAI"),
            KeyGroups.parse("Ctrl+Z\nTab\n--\nhold Ctrl+Y\n-- hidden"), n);
        StringBuilder sb = new StringBuilder();
        for (Shortcut s : l) sb.append(KeyNames.keyOf(s)).append(';');
        assertEquals("the dot's, then the groups', then named ones on no button; no ⌨",
                     "Ctrl;Ctrl+Z;Exit SAI;Tab;Ctrl+Y;Ctrl+Shift+N;", sb.toString());
    }
}

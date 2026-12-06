package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class KeyGroupsTest {
    private static KeyGroups.Group group(String... buttons) {
        List<Shortcut> l = new ArrayList<>();
        for (String b : buttons) l.add(Shortcut.parse(b));
        return new KeyGroups.Group(l, false);
    }

    @Test
    public void nothingSavedIsNoGroup() {
        assertTrue(KeyGroups.parse(null).isEmpty());
        assertTrue(KeyGroups.parse("").isEmpty());
        assertEquals("", KeyGroups.join(new ArrayList<>()));
    }

    @Test
    public void groupsComeBackAsSaved() {
        List<KeyGroups.Group> g = new ArrayList<>();
        g.add(group("Tab"));
        g.add(group("Ctrl+Z", "Ctrl+Y"));
        g.add(new KeyGroups.Group(Arrays.asList(Shortcut.keyboard(), Shortcut.parse("hold Ctrl")), false));
        String saved = KeyGroups.join(g);
        List<KeyGroups.Group> back = KeyGroups.parse(saved);
        assertEquals(3, back.size());
        assertEquals("Tab", Shortcut.joinList(back.get(0).buttons));
        assertEquals("Ctrl+Z\nCtrl+Y", Shortcut.joinList(back.get(1).buttons));
        assertTrue(back.get(2).buttons.get(0).keyboard);
        assertTrue(back.get(2).buttons.get(1).held);
        assertEquals(saved, KeyGroups.join(back));
    }

    @Test
    public void howItIsSaved() {
        List<KeyGroups.Group> g = new ArrayList<>();
        g.add(new KeyGroups.Group());
        assertEquals("--", KeyGroups.join(g));
        g.add(group("Tab"));
        g.get(1).hidden = true;
        assertEquals("--\nTab\n-- hidden", KeyGroups.join(g));
        /* the minus key is a button, not the end of a group */
        List<KeyGroups.Group> minus = KeyGroups.parse("Ctrl+-\n-\n--");
        assertEquals(1, minus.size());
        assertEquals(2, minus.get(0).buttons.size());
        assertNull("the end lines are no buttons", Shortcut.parse(KeyGroups.SEP));
        assertNull(Shortcut.parse(KeyGroups.SEP_HIDDEN));
    }

    @Test
    public void oneNewEmptyGroupIsAGroup() {
        /* THE TRAP: saved as "" it came back as no group, New group did nothing */
        List<KeyGroups.Group> g = new ArrayList<>();
        g.add(new KeyGroups.Group());
        assertEquals(1, KeyGroups.parse(KeyGroups.join(g)).size());
        g.add(new KeyGroups.Group());
        assertEquals(2, KeyGroups.parse(KeyGroups.join(g)).size());
    }

    @Test
    public void anEmptyGroupIsKeptToBeFilledIn() {
        List<KeyGroups.Group> g = new ArrayList<>();
        g.add(group("Tab"));
        g.add(new KeyGroups.Group());
        List<KeyGroups.Group> back = KeyGroups.parse(KeyGroups.join(g));
        assertEquals(2, back.size());
        assertTrue(back.get(1).buttons.isEmpty());
        g.add(0, new KeyGroups.Group());
        assertEquals(3, KeyGroups.parse(KeyGroups.join(g)).size());
    }

    @Test
    public void aHiddenGroupKeepsItsButtonsAndShowsNothing() {
        List<KeyGroups.Group> g = new ArrayList<>();
        g.add(group("Ctrl+C", "Ctrl+V"));
        g.add(group("Tab"));
        g.get(0).hidden = true;
        List<KeyGroups.Group> back = KeyGroups.parse(KeyGroups.join(g));
        assertTrue(back.get(0).hidden);
        assertFalse(back.get(0).showsOverSai());
        assertEquals("Ctrl+C\nCtrl+V", Shortcut.joinList(back.get(0).buttons));
        assertFalse(back.get(1).hidden);
        assertTrue(back.get(1).showsOverSai());
        /* shown again */
        back.get(0).hidden = false;
        assertTrue(KeyGroups.parse(KeyGroups.join(back)).get(0).showsOverSai());
        /* an empty group shows nothing, hidden or not */
        assertFalse(new KeyGroups.Group().showsOverSai());
    }

    @Test
    public void newGroupThenButtonsThenDelete() {
        /* as the settings do it: New group, + Tab, New group, + Ctrl+Z, Ctrl+Y, delete the first */
        List<KeyGroups.Group> l = KeyGroups.parse(null);
        l.add(new KeyGroups.Group());
        l = KeyGroups.parse(KeyGroups.join(l));
        assertEquals(1, l.size());
        l.get(0).buttons.add(Shortcut.parse("Tab"));
        l = KeyGroups.parse(KeyGroups.join(l));
        l.add(new KeyGroups.Group());
        l = KeyGroups.parse(KeyGroups.join(l));
        l.get(1).buttons.add(Shortcut.parse("Ctrl+Z"));
        l.get(1).buttons.add(Shortcut.parse("Ctrl+Y"));
        l = KeyGroups.parse(KeyGroups.join(l));
        assertEquals("Tab", Shortcut.joinList(l.get(0).buttons));
        assertEquals("Ctrl+Z\nCtrl+Y", Shortcut.joinList(l.get(1).buttons));
        l.remove(0);
        l = KeyGroups.parse(KeyGroups.join(l));
        assertEquals(1, l.size());
        assertEquals("Ctrl+Z\nCtrl+Y", Shortcut.joinList(l.get(0).buttons));
    }

    @Test
    public void whatTheFirstBuildSavedStillReads() {
        /* a200f30 put "--" only between groups */
        List<KeyGroups.Group> l = KeyGroups.parse("Tab\n--\nCtrl+Z\nCtrl+Y");
        assertEquals(2, l.size());
        assertEquals("Ctrl+Z\nCtrl+Y", Shortcut.joinList(l.get(1).buttons));
    }

    @Test
    public void atMostSoManyGroupsAndButtons() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < KeyGroups.MAX_GROUPS + 3; i++) sb.append("Tab\n--\n");
        assertEquals(KeyGroups.MAX_GROUPS, KeyGroups.parse(sb.toString()).size());
        String many = "Ctrl+A\nCtrl+B\nCtrl+C\nCtrl+D\nCtrl+E\nCtrl+F\nCtrl+G\nCtrl+H\n--";
        assertEquals(KeyGroups.MAX_IN_GROUP, KeyGroups.parse(many).get(0).buttons.size());
    }

    @Test
    public void aDragIsNoChangeOfSettings() {
        assertTrue(KeyGroups.isPosition(KeyGroups.prefX(2)));
        assertTrue(KeyGroups.isPosition(KeyGroups.prefY(0)));
        assertFalse(KeyGroups.isPosition(KeyGroups.PREF));
        assertTrue("Cancel over SAI puts the groups back", SettingsUndo.covers(KeyGroups.PREF));
        assertTrue("and their places, which Delete group moved", SettingsUndo.covers(KeyGroups.prefX(1)));
        assertFalse("not where the ⌨ was dragged", SettingsUndo.covers("saipen_keys_kbd_x"));
    }

    @Test
    public void aColumnGroupComesBackAsAColumn() {
        List<KeyGroups.Group> g = KeyGroups.parse("Ctrl+Z\nCtrl+Y\n--\nTab\n-- hidden");
        g.get(0).column = true;
        String saved = KeyGroups.join(g);
        assertEquals("Ctrl+Z\nCtrl+Y\ncolumn\n--\nTab\n-- hidden", saved);
        List<KeyGroups.Group> back = KeyGroups.parse(saved);
        assertTrue(back.get(0).column);
        assertFalse(back.get(1).column);
        assertEquals(2, back.get(0).buttons.size());
        assertTrue("an older SAI Pen reads no button from it", Shortcut.parseList("column").isEmpty());
        assertTrue("an empty column group too", KeyGroups.parse("column\n--").get(0).column);
    }
}

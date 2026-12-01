package com.winlator.saipen;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SaiClosingTest {
    @Test
    public void theCoverGoesUpWhenSaisWindowGoes() {
        SaiClosing c = new SaiClosing();
        assertTrue(c.onSaiWindowGone(1000));
        assertFalse("once", c.onSaiWindowGone(1100));
        assertTrue(c.covered());
        assertFalse("SAI is gone: the app leaves, the cover stays", c.giveUp(false, 1000 + SaiClosing.GIVE_UP_MS * 2));
    }

    @Test
    public void aMinimisedSaiIsUncoveredAgain() {
        /* THE TRAP: the window went, SAI did not */
        SaiClosing c = new SaiClosing();
        c.onSaiWindowGone(1000);
        assertFalse(c.giveUp(true, 1000 + SaiClosing.GIVE_UP_MS - 1));
        assertTrue(c.giveUp(true, 1000 + SaiClosing.GIVE_UP_MS));
        assertFalse(c.covered());
        assertTrue("and goes up again the next time", c.onSaiWindowGone(9000));
    }

    @Test
    public void saisWindowComingBackUncovers() {
        SaiClosing c = new SaiClosing();
        assertFalse("nothing to uncover", c.onSaiWindowBack());
        c.onSaiWindowGone(1000);
        assertTrue(c.onSaiWindowBack());
        assertFalse(c.covered());
    }

    @Test
    public void onlySaisMainWindowCounts() {
        assertTrue(SaiClosing.isSaiMainWindow("PaintTool SAI Ver.2 (64bit)", 0));
        /* the bug: No on SAI's "quit?" dialog, which has SAI's name and an owner */
        assertFalse(SaiClosing.isSaiMainWindow("PaintTool SAI Ver.2 (64bit)", 0x1200005));
        assertFalse(SaiClosing.isSaiMainWindow("PaintTool SAI", 42));
        assertFalse(SaiClosing.isSaiMainWindow("Wine Desktop", 0));
        assertFalse(SaiClosing.isSaiMainWindow(null, 0));
    }

    @Test
    public void noOnSaisQuitDialogLeavesNoCover() {
        /* what SaiSession does with the unmaps when No is tapped: the dialog goes, SAI stays */
        SaiClosing c = new SaiClosing();
        if (SaiClosing.isSaiMainWindow("PaintTool SAI", 0x1200005)) c.onSaiWindowGone(1000);
        assertFalse(c.covered());
    }
}

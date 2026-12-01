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
        assertTrue("and goes up again the next time", c.onSaiWindowGone(99000));
    }

    @Test
    public void saisWindowComingBackForGoodUncovers() {
        SaiClosing c = new SaiClosing();
        c.onSaiWindowBack(500);
        assertFalse("nothing to uncover", c.stillBack(500 + SaiClosing.BACK_STAY_MS * 2));
        c.onSaiWindowGone(1000);
        c.onSaiWindowBack(1200);
        assertFalse("not yet: it may be gone again in a moment", c.stillBack(1200 + SaiClosing.BACK_STAY_MS - 1));
        assertTrue(c.covered());
        assertTrue(c.stillBack(1200 + SaiClosing.BACK_STAY_MS));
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

    @Test
    public void aSaiWindowShownForAMomentWhileSaiEndsKeepsTheCover() {
        /* the owner, 2026-12-01: grey, black with the keys, grey, then out */
        SaiClosing c = new SaiClosing();
        assertTrue(c.onSaiWindowGone(1000));
        c.onSaiWindowBack(1300);
        assertFalse("no cover up twice", c.onSaiWindowGone(1500));
        assertFalse("it went again: still closing", c.stillBack(1300 + SaiClosing.BACK_STAY_MS * 3));
        assertTrue(c.covered());
    }

    @Test
    public void saiDialogGoingLeavesNoCoverWhileItsMainWindowIsUp() {
        /* SAI's quit dialog has SAI's title too: its Cancel is no exit */
        SaiClosing c = new SaiClosing();
        assertFalse(c.onSaiWindowGone(1000, true));
        assertFalse(c.covered());
        /* then the main window goes: the cover now, and its clock from now */
        assertTrue(c.onSaiWindowGone(4000, false));
        assertFalse(c.giveUp(true, 4000 + SaiClosing.GIVE_UP_MS - 1));
    }

    @Test
    public void aSlowSaiEndIsNotUncoveredAfterAFewSeconds() {
        /* a big canvas under emulation: SAI's process lives on for a while */
        SaiClosing c = new SaiClosing();
        c.onSaiWindowGone(1000);
        assertFalse(c.giveUp(true, 1000 + 15000));
        assertTrue(c.covered());
    }
}

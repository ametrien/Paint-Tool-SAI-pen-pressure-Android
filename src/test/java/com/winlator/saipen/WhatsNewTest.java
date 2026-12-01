package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class WhatsNewTest {
    @Test
    public void anUpdateFromBefore056ShowsIt() {
        /* no seen version yet, but the cheat sheet was seen: an old install */
        assertEquals(WhatsNew.Step.SHOW, WhatsNew.step(0, true, 40, 3));
    }

    @Test
    public void aNewInstallGetsTheCheatSheetNotThis() {
        assertEquals(WhatsNew.Step.SEEN, WhatsNew.step(0, false, 40, 3));
    }

    @Test
    public void aLaterUpdateShowsItAgain() {
        assertEquals(WhatsNew.Step.SHOW, WhatsNew.step(40, true, 41, 2));
    }

    @Test
    public void onceSeenItStaysClosed() {
        assertEquals(WhatsNew.Step.NOTHING, WhatsNew.step(40, true, 40, 3));
        assertEquals(WhatsNew.Step.NOTHING, WhatsNew.step(41, true, 40, 3));
    }

    @Test
    public void aReleaseWithNoLinesShowsNothingButCountsAsSeen() {
        assertEquals(WhatsNew.Step.SEEN, WhatsNew.step(40, true, 41, 0));
    }

    @Test
    public void anUnknownVersionDoesNothing() {
        assertEquals(WhatsNew.Step.NOTHING, WhatsNew.step(0, true, 0, 3));
    }
}

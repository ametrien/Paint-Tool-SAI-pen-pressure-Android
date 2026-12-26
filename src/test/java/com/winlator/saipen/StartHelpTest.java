package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StartHelpTest {
    private static final String ME = "125|/sdcard/Download/sai2/sai2.exe|5264896|1";

    private final StartHelp.Past past = new StartHelp.Past("", 0, 0);

    /** One start after another, as the app does it: what is kept is all the next one knows.
     *  Returns whether it was a short one. */
    private boolean start(String who, boolean lastCameUp, boolean comesUp) {
        StartHelp.Past p = new StartHelp.Past(past.bad, past.tries, past.saves);
        boolean brief = p.mayHelp(who, lastCameUp);
        if (comesUp) p.cameUp(who);
        past.bad = p.bad;
        past.tries = p.tries;
        past.saves = p.saves;
        return brief;
    }

    @Test
    public void helpsFromTheFirstStartOn() {
        assertTrue(start(ME, false, true));
        for (int i = 0; i < 20; i++) assertTrue(start(ME, true, true));
    }

    @Test
    public void aSaiThatStoppedWithAnErrorStartsTheOldWay() {
        past.bad = ME;
        for (int i = 0; i < 5; i++) assertFalse(start(ME, false, true));
        assertEquals("for good", ME, past.bad);
        assertTrue("another SAI is tried", start(ME + "2", false, true));
        assertTrue("and so is the next Pen", start("126" + ME.substring(3), false, true));
    }

    @Test
    public void afterTwoStartsThatCameToNothingTheNextIsTheOldWay() {
        assertTrue(start(ME, false, false));
        assertTrue("closed too early once", start(ME, false, false));
        assertFalse(start(ME, false, true));
        assertTrue("it may have been the person: the short way again", start(ME, false, true));
        assertEquals("", past.bad);
    }

    @Test
    public void aStartThatTheNextOneSawCameUpCounts() {
        assertTrue(start(ME, false, false));
        assertTrue(start(ME, false, false));
        assertTrue("SAI asked something first, and came up after that", start(ME, true, true));
    }

    /** Whatever the reason: where the short start never works, SAI must not fail two times out of three. */
    @Test
    public void whereOnlyTheOldWayWorksItStays() {
        int failed = 0;
        for (int i = 0; i < 30; i++) {
            StartHelp.Past p = new StartHelp.Past(past.bad, past.tries, past.saves);
            boolean brief = p.mayHelp(ME, false);
            if (brief) failed++;
            else p.cameUp(ME);
            past.bad = p.bad;
            past.tries = p.tries;
            past.saves = p.saves;
        }
        assertEquals(4, failed);
        assertEquals(ME, past.bad);
    }

    @Test
    public void aShortStartThatWorksInBetweenClearsThat() {
        for (int i = 0; i < 5; i++) {
            assertTrue(start(ME, false, false));
            assertTrue(start(ME, false, false));
            assertFalse(start(ME, false, true));
            assertTrue(start(ME, false, true));
        }
        assertEquals("", past.bad);
    }

    @Test
    public void anOldWayThatDoesNotWorkEitherProvesNothing() {
        for (int i = 0; i < 5; i++) {
            assertTrue(start(ME, false, false));
            assertTrue(start(ME, false, false));
            assertFalse(start(ME, false, false));
        }
        assertEquals("", past.bad);
    }
}

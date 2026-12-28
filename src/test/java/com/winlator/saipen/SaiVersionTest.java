package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import com.winlator.saipen.SaiVersion.State;

import org.junit.Test;

public class SaiVersionTest {
    @Test
    public void theTestedOnesFromTheReadme() {
        /* README, "SAI versions": the rows that say "works" */
        for (int day : new int[] {20261228, 20261216, 20261206, 20261201, 20261120, 20261019, 20260702}) {
            assertEquals(String.valueOf(day), State.TESTED, SaiVersion.state(day));
        }
        /* and those that draw without pressure */
        assertEquals(State.OLD, SaiVersion.state(20241123));
        assertEquals(State.OLD, SaiVersion.state(20190812));
    }

    @Test
    public void theYear2026IsTheLine() {
        assertEquals(State.OLD, SaiVersion.state(20251231));
        assertEquals(State.NOT_TESTED, SaiVersion.state(20260101));
        assertEquals("a build nobody tried", State.NOT_TESTED, SaiVersion.state(20260727));
        assertEquals("next year's", State.NOT_TESTED, SaiVersion.state(20270115));
        assertEquals(State.UNKNOWN, SaiVersion.state(0));
    }

    @Test
    public void writtenAsInSaisTitleBar() {
        assertEquals("2026.10.19", SaiVersion.words(20261019));
        assertEquals("2026.07.02", SaiVersion.words(20260702));
        assertEquals("", SaiVersion.words(0));
    }
}

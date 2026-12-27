package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RestingHandTest {
    private final RestingHand r = new RestingHand();

    /** a hand (0) at rest, two fingers (1, 2) 200 px apart */
    private void handAndFingers() {
        r.down(0, 1500, 1000, false);
        r.down(1, 400, 500, false);
        r.down(2, 600, 500, false);
    }

    @Test
    public void aPinchBesideARestingHandIsFound() {
        handAndFingers();
        r.move(1, 390, 500);
        r.move(2, 610, 500);
        assertFalse("not far enough yet", r.find());
        r.move(0, 1504, 1003);   /* a hand is never quite still */
        r.move(1, 375, 500);
        r.move(2, 625, 500);
        assertTrue(r.find());
        assertFalse("told once", r.find());
        float[] p = r.pair(), s = r.pairStart();
        java.util.Arrays.sort(p);
        java.util.Arrays.sort(s);
        assertArrayEquals(new float[] {375, 500, 500, 625}, p, 0);
        assertArrayEquals(new float[] {400, 500, 500, 600}, s, 0);
    }

    @Test
    public void aRollingHandOrThreeFingersTogetherAreNoPair() {
        handAndFingers();
        for (int d = 0; d < 200; d += 10) {
            r.move(0, 1500 + d, 1000);
            r.move(1, 400 + d, 500);
            r.move(2, 600 + d, 500);
            assertFalse(r.find());
        }
    }

    @Test
    public void oneMovingFingerIsNoPair() {
        handAndFingers();
        r.move(1, 100, 500);
        assertFalse(r.find());
    }

    @Test
    public void twoFingersAloneAreLeftToTheOldWay() {
        r.down(0, 400, 500, false);
        r.down(1, 600, 500, false);
        r.move(0, 300, 500);
        r.move(1, 700, 500);
        assertFalse(r.find());
        assertFalse(r.up(0));
        assertFalse(r.isLeftover());
    }

    @Test
    public void theHandMayComeAndGoDuringThePinch() {
        r.down(3, 400, 500, false);
        r.down(5, 600, 500, false);
        assertTrue("a pinch under way goes on", r.down(0, 1500, 1000, true));
        assertTrue(r.up(0));
        assertTrue(r.down(0, 1510, 990, true));
        assertTrue(r.down(1, 1550, 1100, true));
        r.move(3, 350, 500);
        float[] p = r.pair();
        assertArrayEquals(new float[] {350, 500, 600, 500}, p, 0);
    }

    @Test
    public void aThirdFingerBeforeAnythingIsDecidedEndsItAsBefore() {
        r.down(0, 400, 500, false);
        r.down(1, 600, 500, false);
        assertFalse(r.down(2, 800, 500, false));
    }

    @Test
    public void whatIsLeftAfterThePinchIsNoGesture() {
        handAndFingers();
        r.move(1, 350, 500);
        r.move(2, 650, 500);
        assertTrue(r.find());
        assertFalse("a finger of the pair lifted: it ends", r.up(1));
        assertTrue(r.isLeftover());
        r.move(2, 900, 500);
        assertFalse(r.find());
        r.down(1, 400, 500, false);
        assertFalse("a new finger: from the start", r.isLeftover());
        r.move(1, 350, 500);
        r.move(2, 950, 500);
        assertTrue(r.find());
    }

    @Test
    public void manyContactsAndUnknownIdsDoNoHarm() {
        for (int i = 0; i < 40; i++) r.down(i, i, i, false);
        r.move(99, 1, 1);
        r.up(99);
        for (int i = 0; i < 40; i++) r.up(i);
        assertFalse(r.hasPair());
        r.clear();
    }
}

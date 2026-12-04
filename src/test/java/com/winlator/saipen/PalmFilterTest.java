package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PalmFilterTest {
    @Test
    public void aCanceledLiftIsAPalm() {
        assertTrue(PalmFilter.isCanceledLift(PalmFilter.ACTION_POINTER_UP, PalmFilter.FLAG_CANCELED));
        assertTrue(PalmFilter.isCanceledLift(PalmFilter.ACTION_UP, PalmFilter.FLAG_CANCELED | 0x1));
    }

    @Test
    public void anOrdinaryLiftIsAFinger() {
        assertFalse(PalmFilter.isCanceledLift(PalmFilter.ACTION_POINTER_UP, 0));
        assertFalse(PalmFilter.isCanceledLift(PalmFilter.ACTION_UP, 0x1));
    }

    @Test
    public void theFlagOnlyCountsOnALift() {
        assertFalse(PalmFilter.isCanceledLift(PalmFilter.ACTION_DOWN, PalmFilter.FLAG_CANCELED));
        assertFalse(PalmFilter.isCanceledLift(2 /* MOVE */, PalmFilter.FLAG_CANCELED));
    }

    @Test
    public void cancelIsCancel() {
        assertTrue(PalmFilter.isCancel(PalmFilter.ACTION_CANCEL));
        assertFalse(PalmFilter.isCancel(PalmFilter.ACTION_UP));
    }

    @Test
    public void aPalmToolLandingIsAPalm() {
        assertTrue(PalmFilter.isPalmDown(PalmFilter.ACTION_DOWN, PalmFilter.TOOL_TYPE_PALM));
        assertTrue(PalmFilter.isPalmDown(PalmFilter.ACTION_POINTER_DOWN, PalmFilter.TOOL_TYPE_PALM));
        assertFalse(PalmFilter.isPalmDown(PalmFilter.ACTION_DOWN, 1 /* FINGER */));
        assertFalse(PalmFilter.isPalmDown(PalmFilter.ACTION_UP, PalmFilter.TOOL_TYPE_PALM));
    }

    /* ---- pen near ---- */

    @Test
    public void fingersAreFreeBeforeThePenIsSeen() {
        assertFalse(PalmFilter.penNear(10_000, PalmFilter.NEVER, false));
    }

    @Test
    public void thePenTouchingBlocksFingers() {
        assertTrue(PalmFilter.penNear(10_000, PalmFilter.NEVER, true));
    }

    @Test
    public void fingersStayBlockedForAWhileAfterThePen() {
        assertTrue(PalmFilter.penNear(10_000, 10_000, false));
        assertTrue(PalmFilter.penNear(10_499, 10_000, false));
        assertFalse(PalmFilter.penNear(10_500, 10_000, false));
        assertFalse(PalmFilter.penNear(60_000, 10_000, false));
    }

    @Test
    public void theSliderTimeIsUsed() {
        assertTrue(PalmFilter.penNear(10_049, 10_000, false, 50));
        assertFalse(PalmFilter.penNear(10_050, 10_000, false, 50));
        assertTrue(PalmFilter.penNear(10_299, 10_000, false, 300));
        assertFalse(PalmFilter.penNear(10_300, 10_000, false, 300));
        assertTrue(PalmFilter.penNear(99_999, 10_000, true, 50));
    }

    @Test
    public void theSliderGoesFromAFewHundredthsToHalfASecond() {
        assertEquals(9, PalmFilter.PEN_QUIET_STEPS);
        assertEquals(50, PalmFilter.quietStepToMs(0));
        assertEquals(500, PalmFilter.quietStepToMs(PalmFilter.PEN_QUIET_STEPS));
        assertEquals(PalmFilter.PEN_QUIET_STEPS, PalmFilter.quietMsToStep(PalmFilter.PEN_QUIET_MS));
        for (int step = 0; step <= PalmFilter.PEN_QUIET_STEPS; step++)
            assertEquals(step, PalmFilter.quietMsToStep(PalmFilter.quietStepToMs(step)));
    }

    @Test
    public void aStrangeSavedTimeIsKeptInRange() {
        assertEquals(500, PalmFilter.penQuietMs(1500));   /* the old 1.5 s */
        assertEquals(50, PalmFilter.penQuietMs(0));
        assertEquals(50, PalmFilter.penQuietMs(-7));
        assertEquals(150, PalmFilter.penQuietMs(160));
        assertEquals(500, PalmFilter.penQuietMs(Integer.MAX_VALUE));
    }

    @Test
    public void aClockGoingBackDoesNotBlockForever() {
        assertFalse(PalmFilter.penNear(5_000, 10_000, false));
    }

    /* ---- big contact ---- */

    @Test
    public void aFingertipIsNotBig() {
        /* 10 mm at 160 dpi = 63 px */
        assertFalse(PalmFilter.isBigContact(63, 160));
    }

    @Test
    public void aPalmIsBig() {
        /* 30 mm at 160 dpi = 189 px */
        assertTrue(PalmFilter.isBigContact(189, 160));
    }

    @Test
    public void noDpiMeansNotBig() {
        assertFalse(PalmFilter.isBigContact(500, 0));
    }

    @Test
    public void theHoveringPenDropsALoneFingerButNotAGesture() {
        assertTrue(PalmFilter.dropOnPenHover(1));
        assertFalse(PalmFilter.dropOnPenHover(0));
        assertFalse(PalmFilter.dropOnPenHover(2));
    }

    @Test
    public void distanceInMm() {
        /* 300-400-500 px at 254 dpi: 500 px is 50 mm */
        assertEquals(50f, PalmFilter.distanceMm(300, 400, 254), 0.01f);
        assertEquals(50f, PalmFilter.distanceMm(-300, -400, 254), 0.01f);
        assertEquals(0f, PalmFilter.distanceMm(300, 400, 0), 0f);
    }

    @Test
    public void bothFingersOfATwoFingerTapAreBrief() {
        /* 200 ms, 10 px: TouchpadView's own tap */
        assertTrue(PalmFilter.isTapPartner(120, 3, 200, 10));
        /* landed a moment before the lifting finger */
        assertTrue(PalmFilter.isTapPartner(200 + PalmFilter.TAP_PARTNER_SLACK_MS - 1, 3, 200, 10));
        assertFalse(PalmFilter.isTapPartner(200 + PalmFilter.TAP_PARTNER_SLACK_MS, 3, 200, 10));
        /* a palm resting for seconds, the side of the hand brushing next to it */
        assertFalse(PalmFilter.isTapPartner(2500, 0, 200, 10));
        /* a finger that slid is no tap */
        assertFalse(PalmFilter.isTapPartner(120, 12, 200, 10));
    }

    @Test
    public void aPalmsFlickerIsNoTap() {
        /* Galaxy Tab S6 Lite: a resting palm came as touches of 3 to 17 ms;
         * a finger's quickest taps were 41 ms */
        assertFalse(PalmFilter.longEnoughForTap(3));
        assertFalse(PalmFilter.longEnoughForTap(17));
        assertFalse(PalmFilter.longEnoughForTap(PalmFilter.MIN_TAP_MS - 1));
        assertTrue(PalmFilter.longEnoughForTap(PalmFilter.MIN_TAP_MS));
        assertTrue(PalmFilter.longEnoughForTap(41));
        /* nor is a flicker a two-finger tap's other finger */
        assertFalse(PalmFilter.isTapPartner(7, 0, 200, 10));
    }
}

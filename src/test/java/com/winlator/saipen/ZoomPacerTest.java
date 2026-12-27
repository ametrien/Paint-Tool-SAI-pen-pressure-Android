package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ZoomPacerTest {
    /* nobody counts SAI's zooms: the rule up to 0.7.4 */
    private static final int NONE = ZoomPacer.UNKNOWN;

    @Test
    public void theFirstStepGoesAtOnce() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        assertTrue(p.busy());
    }

    @Test
    public void stepsWhileSaiDrawsWaitAndGoTogether() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        assertEquals(0, p.request(1, 30, NONE));      /* SAI is still on the first */
        assertEquals(0, p.request(1, 60, NONE));
        p.onContentUpdate(150, NONE);                 /* SAI draws the first step */
        p.onContentUpdate(260, NONE);
        assertEquals(0, p.tick(260 + ZoomPacer.QUIET_MS - 1, NONE));   /* maybe not done */
        assertEquals("the two that waited, in one go", 2, p.tick(260 + ZoomPacer.QUIET_MS, NONE));
        assertEquals(260, p.lastRedrawMs());
    }

    @Test
    public void aFastSaiGetsTheNextStepRightAway() {
        /* no fixed timer: when SAI is done, the next step is not held back */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        p.onContentUpdate(40, NONE);
        assertEquals(0, p.tick(40 + ZoomPacer.QUIET_MS - 1, NONE));
        assertEquals(0, p.tick(40 + ZoomPacer.QUIET_MS, NONE));        /* done, nothing waiting */
        assertFalse(p.busy());
        assertEquals(1, p.request(1, 40 + ZoomPacer.QUIET_MS + 5, NONE));   /* the next goes at once */
    }

    @Test
    public void aStepSaiDoesNotDrawDoesNotStopTheRest() {
        /* THE TRAP: at SAI's largest zoom a step draws nothing */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        assertEquals(0, p.request(1, 10, NONE));
        assertEquals(0, p.tick(ZoomPacer.MAX_WAIT_MS - 1, NONE));
        assertEquals(1, p.tick(ZoomPacer.MAX_WAIT_MS, NONE));
        assertEquals(-1, p.lastRedrawMs());
    }

    @Test
    public void inAndOutCancelOut() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        p.request(1, 20, NONE);
        p.request(-1, 40, NONE);                      /* the fingers went back */
        p.onContentUpdate(100, NONE);
        assertEquals("nothing left to send", 0, p.tick(200, NONE));
        assertFalse(p.busy());
    }

    @Test
    public void drawingBeforeTheStepDoesNotCount() {
        ZoomPacer p = new ZoomPacer();
        p.onContentUpdate(0, NONE);                   /* not busy: ignored */
        assertEquals(1, p.request(1, 10, NONE));
        assertEquals(0, p.tick(200, NONE));           /* SAI has not drawn it yet */
    }

    @Test
    public void aStepThatNeverGoesQuietIsSaidToTimeOut() {
        /* THE TRAP the pinch log looks for: something redraws all the time,
         * so SAI never looks done and every step waits MAX_WAIT_MS */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        for (long t = 10; t < ZoomPacer.MAX_WAIT_MS; t += 20) {
            p.onContentUpdate(t, NONE);
            assertEquals(0, p.tick(t, NONE));
        }
        p.tick(ZoomPacer.MAX_WAIT_MS, NONE);
        assertFalse(p.busy());
        assertTrue(p.lastTimedOut());
        assertEquals(10, p.lastStartMs());
        assertEquals(30, p.lastUpdates());
    }

    @Test
    public void aQuietStepSaysWhenSaiBeganAndHowOftenItDrew() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 100, NONE));
        p.onContentUpdate(125, NONE);
        p.onContentUpdate(160, NONE);
        p.tick(160 + ZoomPacer.QUIET_MS, NONE);
        assertFalse(p.lastTimedOut());
        assertEquals(25, p.lastStartMs());
        assertEquals(60, p.lastRedrawMs());
        assertEquals(2, p.lastUpdates());
    }

    @Test
    public void aStepSaiNeverDrewHasNoStart() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        p.tick(ZoomPacer.MAX_WAIT_MS, NONE);
        assertTrue(p.lastTimedOut());
        assertEquals(-1, p.lastStartMs());
        assertEquals(0, p.lastUpdates());
    }

    /* ---- SAI's zooms are counted (ZoomSignal) ---- */

    @Test
    public void theNextStepGoesWithThePictureOfTheLast() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 7));
        assertEquals(0, p.request(1, 30, 7));                    /* SAI is still on the first */
        assertEquals("a scroll bar", 0, p.onContentUpdate(35, 7));
        assertEquals(0, p.request(2, 50, 7));
        assertFalse(p.takeFinished());
        assertEquals("the canvas is here: all that waited, at once", 3, p.onContentUpdate(62, 8));
        assertTrue(p.takeFinished());
        assertFalse("said once", p.takeFinished());
        assertTrue(p.lastCounted());
        assertFalse(p.lastTimedOut());
        assertEquals(62, p.lastRedrawMs());
        assertEquals(35, p.lastStartMs());
        assertEquals(2, p.lastUpdates());
        assertEquals("the panels after it are not the next canvas", 0, p.onContentUpdate(70, 8));
        assertTrue(p.busy());
    }

    @Test
    public void withNothingWaitingSaiIsFreeAtOnce() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 0));
        assertEquals(0, p.onContentUpdate(62, 1));
        assertFalse(p.busy());
        assertEquals(-1, p.request(-1, 63, 1));
    }

    @Test
    public void scrollBarsDrawnFirstDoNotFreeTheStep() {
        /* the old rule took a slow canvas for a finished one here, and SAI got a step too early */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 0));
        p.request(1, 5, 0);
        assertEquals(0, p.onContentUpdate(10, 0));
        for (long t = 20; t < 10 + ZoomPacer.QUIET_COUNTED_MS; t += 20) assertEquals(0, p.tick(t, 0));
        assertEquals(1, p.onContentUpdate(205, 1));
        assertEquals(205, p.lastRedrawMs());
    }

    @Test
    public void theMovingDashesOfASelectionDoNotHoldItUp() {
        /* SAI repaints a canvas with a selection every 50 ms: never quiet for long */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 0));
        p.request(1, 5, 0);
        assertEquals(0, p.onContentUpdate(20, 0));
        assertEquals(0, p.tick(40, 0));
        assertEquals(0, p.onContentUpdate(70, 0));
        assertEquals(1, p.onContentUpdate(90, 1));
    }

    @Test
    public void theCountIsAlsoSeenWithoutAPicture() {
        /* the picture came a moment before the count, or comes a moment after it */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 4));
        p.request(1, 10, 4);
        assertEquals(0, p.onContentUpdate(60, 4));
        assertEquals("the tick sees it", 1, p.tick(70, 5));
        assertTrue(p.lastCounted());
        assertEquals(70, p.lastRedrawMs());
        assertEquals("or the fingers' next move", 1, p.request(1, 130, 6));
        assertTrue(p.takeFinished());
        assertEquals(60, p.lastRedrawMs());
        assertEquals("SAI drew nothing the app saw", -1, p.lastStartMs());
    }

    @Test
    public void aPinchThatZoomsNoCanvasIsNotSlowedDownForLong() {
        /* THE TRAP: over a panel SAI draws, but no zoom is ever counted */
        ZoomPacer p = new ZoomPacer();
        long quiet = ZoomPacer.QUIET_COUNTED_MS;
        assertEquals(1, p.request(1, 0, 3));
        p.request(1, 5, 3);
        p.onContentUpdate(20, 3);
        assertEquals(0, p.tick(20 + quiet - 1, 3));
        assertEquals(1, p.tick(20 + quiet, 3));
        assertFalse(p.lastCounted());
        assertFalse(p.lastTimedOut());
        long t = 20 + quiet;
        p.request(1, t + 5, 3);
        p.onContentUpdate(t + 20, 3);
        assertEquals("as before from the second step on", 1, p.tick(t + 20 + ZoomPacer.QUIET_MS, 3));
        /* back over the canvas: the first count brings the longer wait back */
        t += 20 + ZoomPacer.QUIET_MS;
        p.request(1, t + 5, 3);
        assertEquals(1, p.onContentUpdate(t + 60, 4));
        p.request(1, t + 65, 4);
        p.onContentUpdate(t + 70, 4);
        assertEquals(0, p.tick(t + 70 + ZoomPacer.QUIET_MS, 4));
    }

    @Test
    public void aZoomSaiNeverDrawsStillEndsAfterTheLongestWait() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, 3));
        p.request(1, 5, 3);
        assertEquals(0, p.tick(ZoomPacer.MAX_WAIT_MS - 1, 3));
        assertEquals(1, p.tick(ZoomPacer.MAX_WAIT_MS, 3));
        assertTrue(p.lastTimedOut());
        assertEquals(-1, p.lastRedrawMs());
    }

    @Test
    public void aStepSentTheOldWayIsNotEndedByACount() {
        /* debug.saipen.zoom_turns: the next pinch goes the new way while the old one's step is out */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0, NONE));
        assertEquals(0, p.request(1, 20, 9));
        assertEquals(0, p.onContentUpdate(60, 9));
        assertEquals("the old rule for it", 1, p.tick(60 + ZoomPacer.QUIET_MS, 9));
        assertFalse(p.lastCounted());
        assertEquals("the next one is counted", 0, p.onContentUpdate(160, 10));
        assertTrue(p.lastCounted());
        assertFalse(p.busy());
        /* and the other way round */
        assertEquals(1, p.request(1, 200, 10));
        assertEquals(0, p.onContentUpdate(260, NONE));
        assertTrue(p.busy());
    }

    @Test
    public void withoutWaitingEveryStepGoesAndIsLoggedOnce() {
        ZoomPacer p = new ZoomPacer();
        p.pace(0);
        assertEquals(1, p.request(1, 0, NONE));
        assertFalse(p.takeFinished());
        assertEquals(2, p.request(2, 5, NONE));
        assertTrue("the first, let go for the second", p.takeFinished());
        assertFalse(p.lastTimedOut());
        /* the last one ends as SAI falls quiet */
        p.onContentUpdate(50, NONE);
        assertEquals(0, p.tick(50 + ZoomPacer.QUIET_MS, NONE));
        assertTrue(p.takeFinished());
        assertFalse(p.busy());
    }

    @Test
    public void aSteadyPaceDoesNotCareWhatSaiDraws() {
        ZoomPacer p = new ZoomPacer();
        p.pace(120);
        assertEquals(1, p.request(1, 0, NONE));
        assertEquals(0, p.request(1, 10, NONE));
        assertEquals(0, p.onContentUpdate(30, NONE));
        assertEquals(0, p.tick(119, NONE));
        assertEquals(1, p.tick(120, NONE));
        assertEquals(0, p.tick(240, NONE));
        assertFalse(p.busy());
        p.pace(ZoomPacer.FOR_SAI);
        assertEquals(1, p.request(1, 300, NONE));
        assertEquals("it waits for SAI again", 0, p.tick(500, NONE));
    }

    @Test
    public void noMoreAtOnceThanTheDllTakes() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(8, p.request(16, 0, 1));
        assertEquals(8, p.onContentUpdate(50, 2));
        assertEquals(0, p.onContentUpdate(90, 3));
        assertFalse(p.busy());
        p.pace(0);
        assertEquals(-8, p.request(-11, 100, NONE));
        assertEquals(-3, p.tick(120, NONE));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ZoomPacerTest {
    @Test
    public void theFirstStepGoesAtOnce() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        assertTrue(p.busy());
    }

    @Test
    public void stepsWhileSaiDrawsWaitAndGoTogether() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        assertEquals(0, p.request(1, 30));      /* SAI is still on the first */
        assertEquals(0, p.request(1, 60));
        p.onContentUpdate(150);                 /* SAI draws the first step */
        p.onContentUpdate(260);
        assertEquals(0, p.tick(260 + ZoomPacer.QUIET_MS - 1));   /* maybe not done */
        assertEquals("the two that waited, in one go", 2, p.tick(260 + ZoomPacer.QUIET_MS));
        assertEquals(260, p.lastRedrawMs());
    }

    @Test
    public void aFastSaiGetsTheNextStepRightAway() {
        /* no fixed timer: when SAI is done, the next step is not held back */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        p.onContentUpdate(40);
        assertEquals(0, p.tick(40 + ZoomPacer.QUIET_MS - 1));
        assertEquals(0, p.tick(40 + ZoomPacer.QUIET_MS));        /* done, nothing waiting */
        assertFalse(p.busy());
        assertEquals(1, p.request(1, 40 + ZoomPacer.QUIET_MS + 5));   /* the next goes at once */
    }

    @Test
    public void aStepSaiDoesNotDrawDoesNotStopTheRest() {
        /* THE TRAP: at SAI's largest zoom a step draws nothing */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        assertEquals(0, p.request(1, 10));
        assertEquals(0, p.tick(ZoomPacer.MAX_WAIT_MS - 1));
        assertEquals(1, p.tick(ZoomPacer.MAX_WAIT_MS));
        assertEquals(-1, p.lastRedrawMs());
    }

    @Test
    public void inAndOutCancelOut() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        p.request(1, 20);
        p.request(-1, 40);                      /* the fingers went back */
        p.onContentUpdate(100);
        assertEquals("nothing left to send", 0, p.tick(200));
        assertFalse(p.busy());
    }

    @Test
    public void drawingBeforeTheStepDoesNotCount() {
        ZoomPacer p = new ZoomPacer();
        p.onContentUpdate(0);                   /* not busy: ignored */
        assertEquals(1, p.request(1, 10));
        assertEquals(0, p.tick(200));           /* SAI has not drawn it yet */
    }

    @Test
    public void aStepThatNeverGoesQuietIsSaidToTimeOut() {
        /* THE TRAP the pinch log looks for: something redraws all the time,
         * so SAI never looks done and every step waits MAX_WAIT_MS */
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        for (long t = 10; t < ZoomPacer.MAX_WAIT_MS; t += 20) {
            p.onContentUpdate(t);
            assertEquals(0, p.tick(t));
        }
        p.tick(ZoomPacer.MAX_WAIT_MS);
        assertFalse(p.busy());
        assertTrue(p.lastTimedOut());
        assertEquals(10, p.lastStartMs());
        assertEquals(30, p.lastUpdates());
    }

    @Test
    public void aQuietStepSaysWhenSaiBeganAndHowOftenItDrew() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 100));
        p.onContentUpdate(125);
        p.onContentUpdate(160);
        p.tick(160 + ZoomPacer.QUIET_MS);
        assertFalse(p.lastTimedOut());
        assertEquals(25, p.lastStartMs());
        assertEquals(60, p.lastRedrawMs());
        assertEquals(2, p.lastUpdates());
    }

    @Test
    public void aStepSaiNeverDrewHasNoStart() {
        ZoomPacer p = new ZoomPacer();
        assertEquals(1, p.request(1, 0));
        p.tick(ZoomPacer.MAX_WAIT_MS);
        assertTrue(p.lastTimedOut());
        assertEquals(-1, p.lastStartMs());
        assertEquals(0, p.lastUpdates());
    }
}

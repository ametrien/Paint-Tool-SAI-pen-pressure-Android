package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ResumeCoverTest {
    /* glReadPixels' bytes R, G, B, A read as a little-endian int */
    private static int gl(int r, int g, int b, int a) {
        return r | (g << 8) | (b << 16) | (a << 24);
    }

    @Test
    public void colorsComeOutAsArgbAndOpaque() {
        int[] out = ResumeCover.glToArgb(new int[] {gl(0x12, 0x34, 0x56, 0)}, 1, 1);
        assertArrayEquals(new int[] {0xFF123456}, out);
        out = ResumeCover.glToArgb(new int[] {gl(0xFF, 0x80, 0x01, 0x7F)}, 1, 1);
        assertArrayEquals(new int[] {0xFFFF8001}, out);
    }

    @Test
    public void rowsAreTurnedTopDown() {
        /* GL: the first row is the bottom of the screen */
        int bottomLeft = gl(1, 0, 0, 255), bottomRight = gl(2, 0, 0, 255);
        int topLeft = gl(3, 0, 0, 255), topRight = gl(4, 0, 0, 255);
        int[] out = ResumeCover.glToArgb(new int[] {bottomLeft, bottomRight, topLeft, topRight}, 2, 2);
        assertArrayEquals(new int[] {0xFF030000, 0xFF040000, 0xFF010000, 0xFF020000}, out);
    }

    @Test
    public void pictureGoesAfterTheFirstFrameOfThatResume() {
        ResumeCover.State s = new ResumeCover.State();
        assertTrue(s.onPause(true));
        int turn = s.onResume();
        assertTrue(s.isUp());
        assertTrue(s.onFrameShown(turn));
        assertFalse(s.isUp());
        assertFalse(s.onFrameShown(turn));   /* the give-up timer after it: nothing more to do */
    }

    @Test
    public void noPictureReadNothingShows() {
        ResumeCover.State s = new ResumeCover.State();
        assertFalse(s.onPause(false));
        int turn = s.onResume();
        assertFalse(s.onFrameShown(turn));
    }

    @Test
    public void aLateFrameFromBeforeAnotherPauseLeavesThePictureUp() {
        ResumeCover.State s = new ResumeCover.State();
        s.onPause(true);
        int first = s.onResume();
        /* off again before the GL view drew: no surface, nothing read */
        assertTrue(s.onPause(false));        /* the earlier picture stays */
        assertFalse(s.onFrameShown(first));  /* paused now */
        int second = s.onResume();
        assertFalse(s.onFrameShown(first));  /* the first resume's note is stale */
        assertTrue(s.isUp());
        assertTrue(s.onFrameShown(second));
    }

    @Test
    public void notWhilePaused() {
        ResumeCover.State s = new ResumeCover.State();
        int turn = s.onResume();
        s.onPause(true);
        assertFalse(s.onFrameShown(turn));
        assertTrue(s.isUp());
    }
}

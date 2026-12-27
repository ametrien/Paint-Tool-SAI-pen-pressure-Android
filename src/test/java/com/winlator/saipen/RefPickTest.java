package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The pipette's places and colours, and the bar's buttons. */
public class RefPickTest {
    @Test
    public void thePlaceUnderTheFingerHoweverThePictureLies() {
        float u = 0.2f, v = 0.7f, scale = 0.6f, midX = 310, midY = 190;
        int bw = 800, bh = 500;
        for (boolean flip : new boolean[] {false, true}) {
            for (float deg : new float[] {0, 33, 90, -120, 180}) {
                /* the way RefImageView draws: mirrored, scaled, turned, moved */
                double x = (u - 0.5) * bw * scale * (flip ? -1 : 1), y = (v - 0.5) * bh * scale, t = Math.toRadians(deg);
                float vx = (float) (midX + x * Math.cos(t) - y * Math.sin(t)), vy = (float) (midY + x * Math.sin(t) + y * Math.cos(t));
                assertArrayEquals(deg + " " + flip, new float[] {u, v}, RefPick.place(vx, vy, midX, midY, deg, scale, flip, bw, bh), 0.001f);
            }
        }
    }

    @Test
    public void aLargePhotoIsAveragedAZoomedOneIsNot() {
        assertEquals(0, RefPick.reach(3));
        assertEquals(0, RefPick.reach(1));
        assertEquals(3, RefPick.reach(0.5f));
        assertEquals(12, RefPick.reach(0.01f));
        assertEquals(0, RefPick.reach(0));
    }

    @Test
    public void theMeanLeavesClearPixelsOut() {
        assertEquals(0xFF141E28, RefPick.mean(new int[] {0xFF0A1420, 0xFF1E2830, 0x00FFFFFF}, 3));
        assertEquals(0, RefPick.mean(new int[] {0, 0x10FFFFFF}, 2));
        assertEquals(0xFF000000, RefPick.mean(new int[] {0xFF000000}, 1));
    }

    @Test
    public void theSampleIsSeenBesideTheFinger() {
        assertArrayEquals(new float[] {200, 138}, RefPick.sampleAt(200, 200, 400, 300, 30, 62), 0);
        for (float x : new float[] {0, 100, 390}) {
            float[] at = RefPick.sampleAt(x, 10, 400, 300, 30, 62);
            assertTrue(at[0] >= 30 && at[0] <= 370 && at[1] >= 30 && at[1] <= 270);
            assertTrue("clear of the finger", Math.hypot(at[0] - x, at[1] - 10) > 30);
        }
    }

    @Test
    public void theBarFitsANarrowWindow() {
        assertEquals(44, RefPick.barButton(344, 6, 44));
        assertEquals(30, RefPick.barButton(184, 6, 44));
        assertEquals(44, RefPick.barButton(0, 0, 44));
    }
}

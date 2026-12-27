package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Random;

import org.junit.Test;

/** Finding SAI's colour wheel in the picture of its window. */
public class SaiColorWheelTest {
    private static final int DARK = 0x3C3C3C, LIGHT = 0xF0F0F0;

    @Test
    public void foundAtEverySizeDarkAndLight() {
        for (int back : new int[] {DARK, LIGHT}) {
            for (float r : new float[] {60, 80, 120, 170}) {
                DrawnWheel d = new DrawnWheel(700, 500, 430.5f, 210.5f, r, DrawnWheel.Mode.V_HSV, back);
                SaiColorWheel k = SaiColorWheel.find(d.shown, d.w, d.h);
                String at = "radius " + r + " on " + Integer.toHexString(back);
                assertNotNull(at, k);
                assertTrue(at, k.whole);
                assertEquals(at, d.cx, k.cx, 1.5f);
                assertEquals(at, d.cy, k.cy, 1.5f);
                assertEquals(at, r, k.radius, 2);
                assertEquals(at, d.cx - d.half(), k.left, 2);
                assertEquals(at, d.cy + d.half(), k.bottom, 2);
                SaiColorWheel cut = k.in(100, 50);
                assertEquals(k.cx - 100, cut.cx, 0);
                assertEquals(k.top - 50, cut.top);
            }
        }
    }

    @Test
    public void scrolledPartlyAway() {
        DrawnWheel d = new DrawnWheel(400, 400, 200, 200, 120, DrawnWheel.Mode.V_HSV, DARK);
        d.cutTop = 130;
        SaiColorWheel k = SaiColorWheel.find(d.draw(), d.w, d.h);
        assertNotNull(k);
        assertFalse(k.whole);
        assertEquals(200, k.cy, 3);
        d.cutTop = 240;
        assertNull("less than half", SaiColorWheel.find(d.draw(), d.w, d.h));
    }

    @Test
    public void colourfulPicturesAreNoWheel() {
        int w = 500, h = 400;
        int[] px = new int[w * h];
        Arrays.fill(px, DARK);
        assertNull(SaiColorWheel.find(px, w, h));
        for (int i = 0; i < px.length; i++) px[i] = DrawnWheel.color(DrawnWheel.Mode.HSV, i % w * 360f / w, 1, 1);
        assertNull("a rainbow", SaiColorWheel.find(px, w, h));
        for (int kind = 0; kind < 3; kind++) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    double d = Math.hypot(x - 200, y - 200);
                    float a = (float) ((Math.toDegrees(Math.atan2(x - 200, 200 - y)) + 360) % 360);
                    boolean in = d < 120 && (kind == 0 || d > 96);
                    px[y * w + x] = in ? DrawnWheel.color(DrawnWheel.Mode.HSV, kind == 2 ? 30 : a, 1, 1) : DARK;
                }
            }
            assertNull(new String[] {"a filled disc", "a ring of hues with no square", "an orange ring"}[kind], SaiColorWheel.find(px, w, h));
        }
        Random rnd = new Random(7);
        for (int n = 0; n < 60; n++) {
            int cx = rnd.nextInt(w), cy = rnd.nextInt(h), r = 10 + rnd.nextInt(70), c = DrawnWheel.color(DrawnWheel.Mode.HSV, rnd.nextInt(360), 1, 1);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (Math.hypot(x - cx, y - cy) < r) px[y * w + x] = c;
        }
        assertNull("bright circles", SaiColorWheel.find(px, w, h));
    }

    @Test
    public void theMarkerIsSeenWhereItIsAlsoInTheCorners() {
        DrawnWheel d = new DrawnWheel(400, 400, 200, 200, 120, DrawnWheel.Mode.V_HSV, DARK);
        float[] places = {0, 0.5f, 1};
        for (float s : places) {
            for (float v : places) {
                d.s = s;
                d.v = v;
                int[] px = d.draw();
                SaiColorWheel k = SaiColorWheel.find(px, d.w, d.h);
                assertNotNull(k);
                int x = Math.round(200 - 65 + s * 130), y = Math.round(200 + 65 - v * 130);
                assertTrue("at " + s + "," + v, k.markerAt(px, d.w, d.h, new SaiColorWheel.Spot(x, y, 0)));
                SaiColorWheel.Spot other = new SaiColorWheel.Spot(400 - x + (s == 0.5f ? 45 : 0), 400 - y, 0);
                assertFalse("not at " + other.x + "," + other.y, k.markerAt(px, d.w, d.h, other));
            }
        }
    }
}

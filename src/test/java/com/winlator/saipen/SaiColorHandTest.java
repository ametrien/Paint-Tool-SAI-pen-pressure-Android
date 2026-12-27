package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.winlator.saipen.SaiColorHand.Result;

import java.util.Random;

import org.junit.Test;

/** Colours given to SAI through its wheel, SAI played by DrawnWheel. */
public class SaiColorHandTest {
    private static DrawnWheel wheel(float r, DrawnWheel.Mode m) {
        int side = (int) (2 * r) + 9;
        return new DrawnWheel(side, side, r + 4, r + 4, r, m, 0x3C3C3C);
    }

    private static Result take(DrawnWheel d, int rgb) throws Exception {
        SaiColorWheel k = SaiColorWheel.find(d.look(), d.w, d.h);
        assertNotNull(k);
        return SaiColorHand.take(k, d.w, d.h, rgb, d);
    }

    private static void gets(DrawnWheel d, int rgb, int near) throws Exception {
        long t0 = d.now;
        String what = String.format("%06x, radius %s, %s", rgb, d.r, d.mode);
        assertEquals(what, Result.SET, take(d, rgb));
        int off = SaiColorWheel.apart(rgb, d.color());
        assertTrue(what + ": SAI has " + String.format("%06x", d.color()), off <= near);
        assertTrue(what + ": took " + (d.now - t0), d.now - t0 < 900);
        d.now += 500;
        d.look();
    }

    @Test
    public void everyColourArrives() throws Exception {
        Random rnd = new Random(3);
        for (DrawnWheel.Mode m : DrawnWheel.Mode.values()) {
            for (float r : new float[] {80, 120, 160}) {
                DrawnWheel d = wheel(r, m);
                for (int i = 0; i < 60; i++) gets(d, rnd.nextInt(0x1000000), r < 100 ? 6 : 5);
            }
        }
    }

    @Test
    public void similarOrangesOneAfterAnother() throws Exception {
        Random rnd = new Random(5);
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        for (int i = 0; i < 200; i++) {
            int c = 0;
            for (int p : new int[] {235, 145, 30}) c = c << 8 | p + rnd.nextInt(25) - 12;
            gets(d, c, 5);
        }
    }

    @Test
    public void greysLeaveTheHue() throws Exception {
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        for (int c : new int[] {0xFFFFFF, 0x000000, 0x808080, 0x828282, 0x101010}) {
            gets(d, c, 3);
            assertEquals(200, d.hue, 0);
        }
    }

    @Test
    public void aSlowSaiGetsItToo() throws Exception {
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        d.redrawMs = 500;
        assertEquals(Result.SET, take(d, 0xF3911E));
        assertTrue(SaiColorWheel.apart(0xF3911E, d.color()) <= 5);
    }

    @Test
    public void saysSoWhenItDoesNotWork() throws Exception {
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        d.deaf = true;
        assertEquals(Result.NOT_TAKEN, take(d, 0xF3911E));
        d = wheel(120, DrawnWheel.Mode.V_HSV);
        d.refuse = true;
        assertEquals(Result.BUSY, take(d, 0xF3911E));
        SaiColorWheel k = SaiColorWheel.find(d.shown, d.w, d.h);
        d.gone = true;
        assertEquals(Result.NO_WHEEL, SaiColorHand.take(k, d.w, d.h, 0xF3911E, d));
    }

    @Test
    public void noClickForAHueThatIsScrolledAway() throws Exception {
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        d.cutTop = 80;
        d.shown = d.draw();
        /* yellow is at the top of the ring */
        assertEquals(Result.NO_WHEEL, take(d, 0xFFFF00));
        assertEquals(0, d.clicks);
    }

    @Test
    public void aShadeUnderTheMarkerIsTakenExactly() throws Exception {
        for (int a = 0; a < 360; a += 10) {
            DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
            d.s = 0.6f;
            d.v = 0.8f;
            d.shown = d.draw();
            double t = Math.toRadians(a);
            int rgb = DrawnWheel.color(d.mode, d.hue, d.s + (float) (6.6 * Math.cos(t)) / 130, d.v + (float) (6.6 * Math.sin(t)) / 130);
            gets(d, rgb, 3);
        }
    }

    @Test
    public void aHueUnderTheMarkerIsFoundExactly() throws Exception {
        for (float off = -5; off <= 5; off += 0.5f) {
            DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
            /* as wide as the ring: nothing beside it shows */
            d.larger = 1.5;
            d.shown = d.draw();
            SaiColorWheel k = SaiColorWheel.find(d.shown, d.w, d.h);
            SaiColorWheel.Spot at = k.hueSpot(d.shown, d.w, d.h, DrawnWheel.color(DrawnWheel.Mode.HSV, d.hue + off, 1, 1));
            float was = d.hue;
            d.click(at);
            assertEquals("a hue " + off + " degrees on", was + off, d.hue, 0.6f);
        }
    }

    /** SAI's marker in the ring has the opposite colour: with orange chosen
     *  it is blue, and must not be taken for the ring's blue (tablet, 2026-12-26). */
    @Test
    public void theOppositeColourIsNotTheMarkersOwn() throws Exception {
        for (double larger : new double[] {1, 1.5, 2}) {
            for (int hue = 0; hue < 360; hue += 7) {
                DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
                d.larger = larger;
                d.hue = hue;
                d.shown = d.draw();
                gets(d, DrawnWheel.color(d.mode, (hue + 180) % 360, 0.8f, 0.6f), 5);
            }
        }
    }

    @Test
    public void noShadeIsTakenOfAHueThatDidNotCome() throws Exception {
        DrawnWheel d = wheel(120, DrawnWheel.Mode.V_HSV);
        d.redrawMs = 60_000;
        assertEquals(Result.NOT_TAKEN, take(d, 0xF3911E));
        assertEquals("only the ring was clicked", 1, d.clicks);
    }
}

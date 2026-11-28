package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenDamageTest {
    private final int[] out = new int[4];

    @Test
    public void nothingChangedIsEmpty() {
        ScreenDamage d = new ScreenDamage();
        assertTrue(d.isEmpty());
        d.add(10, 10, 0, 5);                                   /* no area */
        assertTrue(d.isEmpty());
        assertFalse(d.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 0, out));
    }

    @Test
    public void oneScaleIsTheSameBoxWithYFromTheBottom() {
        ScreenDamage d = new ScreenDamage();
        d.add(100, 50, 30, 20);                                /* X: top 50, bottom 70 */
        assertTrue(d.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 0, out));
        assertArrayEquals(new int[] {100, 1200 - 70, 30, 20}, out);
    }

    @Test
    public void theBoxHoldsEveryChange() {
        ScreenDamage d = new ScreenDamage();
        d.add(100, 100, 10, 10);                               /* the old circle */
        d.add(300, 40, 10, 10);                                /* the new one */
        assertTrue(d.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 0, out));
        assertArrayEquals(new int[] {100, 1200 - 110, 210, 70}, out);
    }

    @Test
    public void scaledIntoALetterboxedViewWithPadding() {
        ScreenDamage d = new ScreenDamage();
        d.add(10, 10, 10, 10);
        /* a 1000 x 600 X screen shown twice as big, 40 px from the left of a 2080 x 1200 surface */
        assertTrue(d.toSurface(1000, 600, 40, 0, 2000, 1200, 2080, 1200, 3, out));
        assertArrayEquals(new int[] {40 + 20 - 3, (600 - 20) * 2 - 3, 20 + 6, 20 + 6}, out);
    }

    @Test
    public void clippedToTheSurface() {
        ScreenDamage d = new ScreenDamage();
        d.add(-50, -50, 100, 100);                             /* a cursor half off the top left */
        assertTrue(d.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 2, out));
        assertArrayEquals(new int[] {0, 1200 - 52, 52, 52}, out);
        ScreenDamage off = new ScreenDamage();
        off.add(5000, 5000, 10, 10);                           /* all of it outside */
        assertFalse(off.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 2, out));
    }

    @Test
    public void everythingMeansTheWholeFrameAndClearStartsAgain() {
        ScreenDamage d = new ScreenDamage();
        d.add(1, 1, 1, 1);
        d.addAll();
        assertTrue(d.isAll());
        assertFalse(d.isEmpty());
        assertFalse("the whole frame is copied, not a box", d.toSurface(2000, 1200, 0, 0, 2000, 1200, 2000, 1200, 0, out));
        d.clear();
        assertTrue(d.isEmpty());
        assertFalse(d.isAll());
    }
}

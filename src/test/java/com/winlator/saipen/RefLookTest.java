package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class RefLookTest {
    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Test
    public void plainChangesNothing() {
        int[] px = {rgb(10, 200, 30), rgb(255, 0, 0)};
        int[] before = px.clone();
        RefLook.apply(px, 2, 1, RefLook.PLAIN);
        assertTrue(Arrays.equals(before, px));
        assertFalse(RefLook.PLAIN.changesPixels());
        assertFalse(RefLook.PLAIN.withFlip(true).changesPixels());
        assertTrue(RefLook.PLAIN.samePixels(RefLook.PLAIN.withFlip(true)));
    }

    @Test
    public void greyKeepsLightnessAndAlpha() {
        int[] px = {rgb(255, 255, 255), rgb(0, 0, 0), 0x80FF0000};
        RefLook.apply(px, 3, 1, RefLook.PLAIN.withGrey(true));
        assertEquals(rgb(255, 255, 255), px[0]);
        assertEquals(rgb(0, 0, 0), px[1]);
        /* red looks darker than green: 0.299 of white */
        assertEquals(0x80000000 | (76 << 16) | (76 << 8) | 76, px[2]);
    }

    @Test
    public void valuesAreFlatGreysBlackAndWhiteIncluded() {
        assertEquals(0, RefLook.band(0, 2));
        assertEquals(0, RefLook.band(127, 2));
        assertEquals(255, RefLook.band(128, 2));
        assertEquals(255, RefLook.band(255, 3));
        assertEquals(128, RefLook.band(128, 3));
        int[] px = new int[256];
        for (int i = 0; i < 256; i++) px[i] = rgb(i, i, i);
        RefLook.apply(px, 256, 1, RefLook.PLAIN.withValues(4));
        java.util.Set<Integer> seen = new java.util.TreeSet<>();
        for (int c : px) seen.add(c & 0xFF);
        assertEquals(new java.util.TreeSet<>(Arrays.asList(0, 85, 170, 255)), seen);
    }

    @Test
    public void valuesOutOfRangeAreKeptInside() {
        assertEquals(0, new RefLook(0, false, 1, 0, false).values);
        assertEquals(RefLook.VALUES_MAX, new RefLook(0, false, 99, 0, false).values);
        assertEquals(RefLook.BLUR_MAX, new RefLook(999, false, 0, 99, false).blur);
        assertEquals(0, new RefLook(-3, false, 0, 0, false).blur);
        assertEquals(RefLook.BALANCE_MAX, new RefLook(0, false, 2, 99, false).balance);
    }

    @Test
    public void blurSpreadsAPointAndKeepsAFlatColour() {
        int w = 41, h = 41;
        int[] flat = new int[w * h];
        Arrays.fill(flat, rgb(40, 120, 200));
        RefLook.apply(flat, w, h, RefLook.PLAIN.withBlur(10));
        for (int c : flat) assertEquals(rgb(40, 120, 200), c);

        int[] dot = new int[w * h];
        Arrays.fill(dot, rgb(0, 0, 0));
        dot[20 * w + 20] = rgb(255, 255, 255);
        RefLook.apply(dot, w, h, RefLook.PLAIN.withBlur(RefLook.BLUR_MAX));
        int middle = dot[20 * w + 20] & 0xFF, near = dot[20 * w + 21] & 0xFF, far = dot[0] & 0xFF;
        assertTrue(middle < 255);
        assertTrue(middle >= near);
        assertTrue(near > 0);
        assertEquals(0, far);
    }

    @Test
    public void blurOverClearPixelsDoesNotDarken() {
        int w = 9, h = 1;
        int[] px = new int[w];
        px[4] = rgb(255, 255, 255);   /* the rest fully clear */
        RefLook.gaussian(px, w, h, 2);
        for (int c : px) if ((c >>> 24) > 0) assertEquals(0xFFFFFF, c & 0xFFFFFF);
    }

    @Test
    public void blurRadiusFollowsThePictureSize() {
        assertEquals(0, RefLook.blurRadius(0, 1000, 500));
        assertEquals(50, RefLook.blurRadius(RefLook.BLUR_MAX, 1000, 500));
        assertEquals(25, RefLook.blurRadius(RefLook.BLUR_MAX / 2, 500, 1000));
        assertEquals(1, RefLook.blurRadius(1, 10, 10));
    }

    @Test
    public void sampleSizeAndFit() {
        assertEquals(1, RefLook.sampleSize(2048, 1000, 2048));
        assertEquals(2, RefLook.sampleSize(4096, 3000, 2048));
        assertEquals(4, RefLook.sampleSize(5000, 3000, 2048));
        assertEquals(0.5f, RefLook.fit(100, 400, 200, 100), 1e-6);
        assertEquals(2f, RefLook.fit(400, 200, 100, 100), 1e-6);
    }

    @Test
    public void aDimPictureStillSplitsIntoAllItsValues() {
        /* a dark photo: lightness 20 to 80 only */
        int[] px = new int[61];
        for (int i = 0; i < 61; i++) px[i] = rgb(20 + i, 20 + i, 20 + i);
        RefLook.apply(px, 61, 1, RefLook.PLAIN.withValues(3));
        java.util.Set<Integer> seen = new java.util.TreeSet<>();
        for (int c : px) seen.add(c & 0xFF);
        assertEquals(new java.util.TreeSet<>(Arrays.asList(0, 128, 255)), seen);
    }

    @Test
    public void rangeLeavesOutSpecksAndClearPixels() {
        int[] px = new int[200];
        Arrays.fill(px, rgb(100, 100, 100));
        for (int i = 0; i < 100; i++) px[i] = rgb(150, 150, 150);
        px[0] = rgb(0, 0, 0);
        px[1] = rgb(255, 255, 255);
        px[2] = 0x00FFFFFF;
        int[] r = RefLook.range(px, px.length);
        assertEquals(100, r[0]);
        assertEquals(150, r[1]);
        int[] flat = new int[10];
        Arrays.fill(flat, rgb(90, 90, 90));
        assertTrue(Arrays.equals(new int[] {0, 255}, RefLook.range(flat, flat.length)));
    }

    @Test
    public void balanceMovesHalfTonesAndKeepsBlackAndWhite() {
        assertEquals(128, RefLook.balanced(128, 0));
        assertTrue(RefLook.balanced(128, 5) > 128);
        assertTrue(RefLook.balanced(128, -5) < 128);
        for (int b : new int[] {-10, -3, 4, 10}) {
            assertEquals(0, RefLook.balanced(0, b));
            assertEquals(255, RefLook.balanced(255, b));
        }
        int[] grey = {rgb(128, 128, 128), rgb(0, 0, 0), rgb(255, 255, 255)};
        int[] lighter = grey.clone();
        RefLook.apply(lighter, 3, 1, RefLook.PLAIN.withValues(2).withBalance(6));
        assertEquals(255, lighter[0] & 0xFF);
        int[] darker = grey.clone();
        RefLook.apply(darker, 3, 1, RefLook.PLAIN.withValues(2).withBalance(-6));
        assertEquals(0, darker[0] & 0xFF);
        assertFalse(RefLook.PLAIN.withValues(3).samePixels(RefLook.PLAIN.withValues(3).withBalance(2)));
        assertTrue("balance alone does nothing without values",
            RefLook.PLAIN.samePixels(RefLook.PLAIN.withBalance(2)));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class SaiPenPagesTest {
    private static boolean[] all(int n) {
        boolean[] b = new boolean[n];
        Arrays.fill(b, true);
        return b;
    }

    @Test public void twelveInRowsOfSixFourThree() {
        assertEquals(2, SaiPenPages.rows(all(12), 6).size());
        assertEquals(3, SaiPenPages.rows(all(12), 4).size());
        assertEquals(4, SaiPenPages.rows(all(12), 3).size());
    }

    @Test public void fifteenFillFiveRowsOfThreeOnAPhone() {
        assertEquals(15, SaiPenPages.TILES.length);
        assertEquals(5, SaiPenPages.rows(all(15), 3).size());
        for (int[] row : SaiPenPages.rows(all(15), 3)) for (int i : row) org.junit.Assert.assertTrue(i >= 0);
    }

    @Test public void hiddenButtonsLeaveNoHoleAndTheLastRowIsFilledWithGaps() {
        boolean[] shown = all(12);
        shown[SaiPenPages.BRUSHES] = false;
        shown[SaiPenPages.LICENCE] = false;
        List<int[]> rows = SaiPenPages.rows(shown, 4);
        assertEquals(3, rows.size());
        /* Brushes is 1, Licence 6 (Fonts and 3D came in after Brushes) */
        assertArrayEquals(new int[] {0, 2, 3, 4}, rows.get(0));
        assertArrayEquals(new int[] {5, 7, 8, 9}, rows.get(1));
        assertArrayEquals(new int[] {10, 11, -1, -1}, rows.get(2));
    }

    @Test public void everyButtonHasItsPageIconAndName() {
        assertEquals(SaiPenPages.TILES.length, SaiPenPages.PAGES.length);
        assertEquals(SaiPenPages.TILES.length, SaiPenPages.ICONS.length);
        assertEquals(SaiPenPages.TILES.length, SaiPenPages.LABELS.length);
    }

    @Test public void squareIsCappedButFollowsANarrowColumn() {
        assertEquals(300, SquareTile.side(500, 300));
        assertEquals(200, SquareTile.side(200, 300));
        assertEquals(300, SquareTile.side(0, 300));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.Arrays;

import org.junit.Test;

/** The scroll bar of SAI's column, as measured in SAI at 150 %. */
public class SaiScrollBarTest {
    private static final int W = 300, H = 1200, BACK = 0x282828, FACE = 0x606060, TRACK = 0x303030;

    private static void fill(int[] px, int x0, int x1, int y0, int y1, int c) {
        for (int y = y0; y <= y1; y++) Arrays.fill(px, y * W + x0, y * W + x1 + 1, c);
    }

    private static int[] draw(int x0, int thumbTop, int thumb) {
        int[] px = new int[W * H];
        Arrays.fill(px, BACK);
        fill(px, x0, x0 + 20, 71, 93, FACE);
        fill(px, x0 + 6, x0 + 14, 80, 83, 0xD0D0D0);
        fill(px, x0, x0 + 20, 95, 1132, TRACK);
        fill(px, x0, x0 + 20, thumbTop, thumbTop + 709, thumb);
        fill(px, x0, x0 + 20, 1134, 1156, FACE);
        return px;
    }

    @Test
    public void foundWhereverItIsScrolledTo() {
        for (int thumb : new int[] {FACE, 0x7070C0}) {
            for (int top : new int[] {95, 200, 423}) {
                /* lit up it is under the pointer, which is not there at the top */
                if (thumb != FACE && top == 95) continue;
                for (int x0 : new int[] {275, 4}) {
                    SaiScrollBar b = SaiScrollBar.find(draw(x0, top, thumb), W, H, x0 > 100);
                    assertNotNull(x0 + " " + top, b);
                    assertEquals(x0 + 10, b.x, 1);
                    assertEquals(95, b.trackTop);
                    assertEquals(top, b.thumbTop);
                    assertEquals(top + 709, b.thumbBottom);
                    assertNull("on the other side", SaiScrollBar.find(draw(x0, top, thumb), W, H, x0 < 100));
                }
            }
        }
    }

    @Test
    public void noBarNothingFound() {
        int[] px = new int[W * H];
        assertNull(SaiScrollBar.find(px, W, H, true));
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) px[y * W + x] = (y / 30 * 0x1F3355 + x / 9) & 0xFFFFFF;
        assertNull(SaiScrollBar.find(px, W, H, true));
        /* nothing to scroll: the thumb fills the track */
        px = draw(275, 95, FACE);
        fill(px, 275, 295, 95, 1132, FACE);
        assertNull(SaiScrollBar.find(px, W, H, true));
    }
}

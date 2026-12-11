package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SecondScreenTest {
    @Test
    public void theStripHasTheDisplaysShapeAtTheTabletsHeight() {
        /* Tab S6 Lite 2000x1200 beside a 1920x1080 TV: 1200 * 16/9 = 2133.3 -> 2133 -> even 2132 */
        assertEquals(2132, SecondScreen.stripWidth(2000, 1200, 1920, 1080));
        assertEquals(1920, SecondScreen.stripWidth(2000, 1200, 1920, 1200));   /* 16:10 */
        assertEquals(1600, SecondScreen.stripWidth(2000, 1200, 1024, 768));    /* 4:3 */
        assertEquals(2866, SecondScreen.stripWidth(2000, 1200, 3440, 1440));   /* 21:9: 2866.7 -> 2867 -> even 2866 */
    }

    @Test
    public void theStripIsEven() {
        assertEquals(0, SecondScreen.stripWidth(2000, 1201, 1920, 1080) % 2);
        assertEquals(0, SecondScreen.stripWidth(1999, 1199, 1280, 720) % 2);
    }

    @Test
    public void aVeryWideOrNarrowDisplayCannotMakeTheScreenHuge() {
        assertEquals(4000, SecondScreen.stripWidth(2000, 1200, 10000, 1000));  /* at most twice the tablet */
        assertEquals(1000, SecondScreen.stripWidth(2000, 1200, 1080, 1920));   /* portrait: at least half */
    }

    @Test
    public void unusableSizesGiveNoStrip() {
        assertEquals(0, SecondScreen.stripWidth(0, 1200, 1920, 1080));
        assertEquals(0, SecondScreen.stripWidth(2000, 0, 1920, 1080));
        assertEquals(0, SecondScreen.stripWidth(2000, 1200, 0, 1080));
        assertEquals(0, SecondScreen.stripWidth(2000, 1200, 1920, -1));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SaiStartupTest {
    private static final String SAI = "PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19";

    @Test
    public void knowsSaisWindowByItsTitle() {
        assertTrue(SaiStartup.isSaiTitle(SAI));
        assertTrue(SaiStartup.isSaiTitle("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - NewCanvas1"));
        assertFalse(SaiStartup.isSaiTitle("Wine Desktop"));
        assertFalse(SaiStartup.isSaiTitle(""));
        assertFalse(SaiStartup.isSaiTitle(null));
    }

    @Test
    public void staysUntilSaisWindowAppears() {
        SaiStartup s = new SaiStartup(0);
        assertFalse(s.ready(5000));
        s.onWindowMapped("", 5000);              /* an untitled window: not SAI */
        assertFalse(s.ready(20000));
    }

    @Test
    public void staysWhileSaiIsStillDrawing() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 3000);
        for (long t = 3000; t <= 9000; t += 300) {
            s.onContentUpdate(t);
            assertFalse("still drawing at " + t, s.ready(t + 100));
        }
        /* quiet now: lifts 700 ms after the last update */
        assertFalse(s.ready(9000 + SaiStartup.QUIET_MS - 1));
        assertTrue(s.ready(9000 + SaiStartup.QUIET_MS));
    }

    @Test
    public void showsAtLeastABitAfterTheWindowAppears() {
        /* a window that maps and goes quiet at once is not yet laid out */
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 3000);
        assertFalse(s.ready(3000 + SaiStartup.QUIET_MS));
        assertTrue(s.ready(3000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS));
    }

    @Test
    public void aStatusBarThatNeverStopsDoesNotKeepItForever() {
        /* THE TRAP: SAI's memory meter may redraw all the time */
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 3000);
        long t = 3000;
        for (; t < 3000 + SaiStartup.MAX_AFTER_MAP_MS; t += 400) {
            s.onContentUpdate(t);
            assertFalse(s.ready(t));
        }
        s.onContentUpdate(t);
        assertTrue(s.ready(3000 + SaiStartup.MAX_AFTER_MAP_MS));
    }

    @Test
    public void anotherWindowIsShownSoonerThanNever() {
        /* an error or a dialog under another title must not stay hidden */
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped("Program Error", 4000);
        assertFalse(s.ready(4000 + SaiStartup.MAX_AFTER_OTHER_WINDOW_MS - 1));
        assertTrue(s.ready(4000 + SaiStartup.MAX_AFTER_OTHER_WINDOW_MS));
    }

    @Test
    public void givesUpWhenNothingEverAppears() {
        SaiStartup s = new SaiStartup(1000);
        assertFalse(s.ready(1000 + SaiStartup.MAX_TOTAL_MS - 1));
        assertTrue(s.ready(1000 + SaiStartup.MAX_TOTAL_MS));
    }

    @Test
    public void saysWhatIsHappening() {
        SaiStartup s = new SaiStartup(1000);
        assertEquals(0, s.stage());
        assertEquals(0, s.secondsSince(1999));
        assertEquals(9, s.secondsSince(10250));
        s.onWindowMapped("Program Error", 9000);
        assertEquals("another window is not SAI drawing", 0, s.stage());
        s.onWindowMapped(SAI, 10250);
        assertEquals(1, s.stage());
    }

    @Test
    public void theBarFillsAndNeverGoesBack() {
        SaiStartup s = new SaiStartup(0);
        int last = -1;
        for (long t = 0; t <= 7000; t += 250) {
            int p = s.progress(t);
            assertTrue("went back at " + t, p >= last);
            assertTrue("past 80 before SAI's window at " + t, p < SaiStartup.PROGRESS_BEFORE_WINDOW);
            last = p;
        }
        assertTrue("visibly moving after 3 s", s.progress(3000) >= 30);
        s.onWindowMapped(SAI, 7000);
        for (long t = 7000; t < 7000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS; t += 100) {
            int p = s.progress(t);
            assertTrue("went back at " + t, p >= last);
            assertTrue(p < 100);
            last = p;
        }
        assertEquals(100, s.progress(7000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS));
    }

    @Test
    public void theBarKeepsMovingWhileSaiStillDraws() {
        /* THE TRAP: 0.3.x reached 99 % 5 s after SAI's window and stood
         * there while SAI went on drawing: it looked stuck */
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        int last = s.progress(7000);
        for (long t = 8000; t <= 7000 + SaiStartup.MAX_AFTER_MAP_MS - 2000; t += 1000) {
            s.onContentUpdate(t);                       /* still drawing */
            int p = s.progress(t);
            assertTrue("stood still at " + p + " % at " + t, p > last);
            last = p;
        }
    }

    @Test
    public void aSlowStartStillCreepsOnButWaitsForSai() {
        SaiStartup s = new SaiStartup(0);
        assertTrue(s.progress(20000) > s.progress(10000));
        assertTrue(s.progress(60000) < SaiStartup.PROGRESS_BEFORE_WINDOW);
    }

    @Test
    public void withATimeToGoByTheBarMovesEvenly() {
        SaiStartup s = new SaiStartup(1000);
        s.expect(8000);
        int last = 0;
        for (long t = 0; t < 8000; t += 500) {
            if (t == 5500) s.onWindowMapped(SAI, 1000 + t);     /* its window changes nothing */
            int p = s.progress(1000 + t);
            assertTrue("a jump at " + t + ": " + last + " to " + p, p >= last && p - last <= 7);
            last = p;
        }
        assertEquals("half way", 47, s.progress(5000));
        assertEquals("almost full when SAI is due", SaiStartup.PROGRESS_AT_EXPECTED, s.progress(9000));
    }

    @Test
    public void aStartSlowerThanExpectedCreepsOnAndWaits() {
        SaiStartup s = new SaiStartup(0);
        s.expect(8000);
        assertTrue(s.progress(10_000) > s.progress(8000));
        assertTrue(s.progress(12_000) > s.progress(10_000));
        assertTrue("full only when SAI is there", s.progress(100_000) < 100);
        s.onWindowMapped(SAI, 100_000);
        s.onSaiReady(101_000);
        assertEquals(100, s.progress(101_000 + SaiStartup.AFTER_READY_MS));
    }

    @Test
    public void theEvenBarStandsStillWhilePenIsAway() {
        SaiStartup s = new SaiStartup(0);
        s.expect(8000);
        s.onPause(4000);
        assertEquals(47, s.progress(60_000));
        s.onResume(60_000);
        assertEquals(47, s.progress(60_000));
    }

    @Test
    public void updatesBeforeSaisWindowDoNotCount() {
        SaiStartup s = new SaiStartup(0);
        s.onContentUpdate(1000);
        s.onWindowMapped(SAI, 5000);
        assertEquals(5000, s.saiWindowAfterMs());
        assertFalse(s.ready(5000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS - 1));
        assertTrue(s.ready(5000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS));
    }

    /** Ticks of SAI's process: `percent` of a core from `from` to `to`, sampled
     *  every 250 ms, on top of `ticks` so far. Returns the ticks at the end. */
    private static long busy(SaiStartup s, long ticks, int percent, long from, long to) {
        for (long t = from; t <= to; t += 250) {
            s.onSaiCpuTicks(ticks + (t - from) * percent / 1000, t);
        }
        return ticks + (to - from) * percent / 1000;
    }

    @Test
    public void theCoverStaysWhileSaiWorksWithItsWindowStill() {
        /* the 900-line start of 2026-11-19: window at 6.4 s, SAI at 55-65 %
         * of a core with nothing drawn until 12.2 s, then calm */
        SaiStartup s = new SaiStartup(0);
        long ticks = busy(s, 0, 120, 0, 6400);
        s.onWindowMapped("PaintTool SAI Ver.2 (64bit)", 6400);
        ticks = busy(s, ticks, 60, 6400, 12200);
        assertFalse("the window is still, SAI is not", s.ready(9400));
        assertFalse(s.ready(12200));
        ticks = busy(s, ticks, 8, 12200, 13250);
        assertFalse("calm, but not for long enough yet", s.ready(13250));
        busy(s, ticks, 8, 13250, 13250 + SaiCalm.HOLD_MS);
        assertTrue("calm long enough", s.ready(13250 + SaiCalm.HOLD_MS));
    }

    @Test
    public void aCalmMomentBeforeSaisWindowDoesNotCount() {
        SaiStartup s = new SaiStartup(0);
        long ticks = busy(s, 0, 5, 0, 3000);       /* Wine waiting on something */
        s.onWindowMapped("PaintTool SAI Ver.2 (64bit)", 3000);
        busy(s, ticks, 70, 3000, 8000);
        assertFalse(s.ready(3000 + SaiStartup.MIN_SHOWN_AFTER_MAP_MS + 500));
    }

    @Test
    public void aSaiThatNeverCalmsIsUncoveredAtTheLimit() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped("PaintTool SAI Ver.2 (64bit)", 1000);
        busy(s, 0, 90, 0, 1000 + SaiStartup.MAX_AFTER_MAP_CALM_MS);
        assertFalse(s.ready(1000 + SaiStartup.MAX_AFTER_MAP_CALM_MS - 1));
        assertTrue(s.ready(1000 + SaiStartup.MAX_AFTER_MAP_CALM_MS));
    }

    @Test
    public void waitsPast15sForASlowTabletsPanels() {
        /* Tab S6 Lite, 2026-11-28 20:01: window at 9.4 s, 15-17 % until
         * 19.5 s, panels at 55-65 % until 25.6 s, then 3-5 %. 0.5.4 lifted
         * the cover at its 15 s limit (24.5 s), SAI still loading. */
        SaiStartup s = new SaiStartup(0);
        long ticks = busy(s, 0, 60, 0, 9400);
        s.onWindowMapped(SAI, 9400);
        ticks = busy(s, ticks, 16, 9400, 19500);
        ticks = busy(s, ticks, 60, 19500, 25600);
        assertFalse("still loading its panels past 15 s", s.ready(25600));
        busy(s, ticks, 4, 25600, 30000);
        assertTrue("calm for long enough", s.ready(30000));
    }

    /** SAI's processor time 4 times a second, `percent` of a core, from `from` to `to`; the new total. */
    private static long work(SaiStartup s, long ticks, int percent, long from, long to) {
        for (long t = from; t <= to; t += 250) s.onSaiCpuTicks(ticks + (t - from) * percent / 1000, t);
        return ticks + (to - from) * percent / 1000;
    }

    @Test
    public void leavingPenWhileSaiLoadsKeepsTheCover() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        long ticks = work(s, 0, 60, 7000, 12_000);
        s.onPause(12_000);
        work(s, ticks, 0, 12_250, 40_000);          /* stopped: no processor time */
        assertFalse("not while Pen is away", s.ready(40_000));
        s.onResume(40_000);
        assertFalse("nor on coming back", s.ready(40_000));
        ticks = work(s, ticks, 60, 40_000, 46_000);
        assertFalse(s.ready(46_000));
        work(s, ticks, 4, 46_000, 50_000);
        assertTrue("SAI has loaded", s.ready(50_000));
    }

    @Test
    public void aLoadedSaiIsShownOnComingBack() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        work(s, work(s, 0, 60, 7000, 12_000), 4, 12_000, 16_000);
        s.onPause(16_000);
        assertFalse("nobody sees the cover fade now", s.ready(16_100));
        s.onResume(30_000);
        assertTrue(s.ready(30_000));
    }

    @Test
    public void calmFromBeforeLeavingDoesNotCount() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        long ticks = work(s, 0, 60, 7000, 12_000);
        ticks = work(s, ticks, 0, 12_000, 13_250);  /* a rest too short to be the end */
        s.onPause(13_250);
        s.onResume(60_000);
        ticks = work(s, ticks, 0, 60_000, 61_250);
        assertFalse(s.ready(61_250));
        work(s, ticks, 60, 61_250, 65_000);
        assertFalse(s.ready(65_000));
    }

    @Test
    public void theLimitsDoNotRunWhilePenIsAway() {
        /* no window yet: MAX_TOTAL_MS counts only what Pen was on the screen */
        SaiStartup s = new SaiStartup(0);
        s.onPause(5000);
        assertFalse(s.ready(5000 + 2 * SaiStartup.MAX_TOTAL_MS));
        s.onResume(605_000);
        assertEquals(5, s.secondsSince(605_000));
        assertFalse(s.ready(600_000 + SaiStartup.MAX_TOTAL_MS - 1));
        assertTrue("but never for ever", s.ready(600_000 + SaiStartup.MAX_TOTAL_MS));
        /* the same after SAI's window, away twice */
        s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        work(s, 0, 60, 7000, 9000);
        s.onPause(9000);
        s.onPause(9500);
        s.onResume(109_000);
        s.onPause(110_000);
        s.onResume(210_000);
        s.onResume(211_000);
        work(s, 0, 60, 211_000, 213_000);
        assertFalse(s.ready(207_000 + SaiStartup.MAX_AFTER_MAP_CALM_MS - 1));
        assertTrue(s.ready(207_000 + SaiStartup.MAX_AFTER_MAP_CALM_MS));
    }

    @Test
    public void goesAsSoonAsSaiSaysItIsReady() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        long ticks = work(s, 0, 60, 7000, 8000);
        assertFalse(s.cameUp());
        s.onSaiReady(8000);
        s.onSaiReady(8150);                         /* asked again: the first time counts */
        assertFalse(s.ready(8000 + SaiStartup.AFTER_READY_MS - 1));
        assertTrue("not 3 s after its window, nor a calm second", s.ready(8000 + SaiStartup.AFTER_READY_MS));
        assertEquals(100, s.progress(8000 + SaiStartup.AFTER_READY_MS));
        assertTrue(s.cameUp());
        work(s, ticks, 90, 8000, 9000);
        assertTrue("whatever SAI does next", s.ready(9000));
    }

    @Test
    public void aQuestionSaiAsksAtItsStartIsShownToo() {
        SaiStartup s = new SaiStartup(0);
        s.onSaiReady(5000);
        assertFalse("nothing to show yet", s.ready(6000));
        s.onWindowMapped("Restore", 6000);
        assertTrue(s.ready(6000));
    }

    @Test
    public void readyWhilePenIsAwayWaitsForItsReturn() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        s.onPause(8000);
        s.onSaiReady(8100);
        assertFalse(s.ready(60_000));
        s.onResume(60_000);
        assertFalse(s.ready(60_000 + SaiStartup.AFTER_READY_MS - 1));
        assertTrue(s.ready(60_000 + SaiStartup.AFTER_READY_MS));
    }

    @Test
    public void onlyASaiThatCameUpCountsAsUp() {
        SaiStartup s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        work(s, 0, 60, 7000, 7000 + SaiStartup.MAX_AFTER_MAP_CALM_MS);
        assertTrue(s.ready(7000 + SaiStartup.MAX_AFTER_MAP_CALM_MS));
        assertFalse("the cover only gave up", s.cameUp());
        s = new SaiStartup(0);
        s.onWindowMapped(SAI, 7000);
        work(s, work(s, 0, 60, 7000, 12_000), 4, 12_000, 16_000);
        assertTrue("seen by its processor time", s.cameUp());
    }

    @Test
    public void theBarStandsStillWhilePenIsAway() {
        SaiStartup s = new SaiStartup(0);
        s.onPause(4000);
        int was = s.progress(4000);
        assertEquals(was, s.progress(100_000));
        s.onResume(100_000);
        assertEquals(was, s.progress(100_000));
        s.onWindowMapped(SAI, 103_000);
        assertEquals(7000, s.saiWindowAfterMs());
        assertTrue(s.progress(104_000) > was && s.progress(104_000) < 99);
    }
}

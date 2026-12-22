package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StuckSaiTest {
    private static final StuckSai.Step NONE = StuckSai.Step.NONE, STUCK = StuckSai.Step.STUCK, OVER = StuckSai.Step.OVER;

    private static BusiestThread.Full full(int tid, int sinceS) {
        return new BusiestThread.Full(tid, sinceS * 1000L, 99);
    }

    /** What a second of drawing with the pen changes in SAI's picture, and what SAI changes by itself. */
    private static final int DRAWS = 41, IDLE = 4;

    /** It has finished loading at second 0. */
    private static StuckSai loaded(StuckSai s) {
        assertEquals(NONE, s.tick(0, null, false, true, false, IDLE, false));
        return s;
    }

    /** The first second in which `s` says STUCK, -1 if not within `seconds`. */
    private interface Second { StuckSai.Step at(StuckSai s, int second); }
    private static int first(StuckSai s, int seconds, StuckSai.Step want, Second one) {
        for (int i = 1; i <= seconds; i++) if (one.at(s, i) == want) return i;
        return -1;
    }

    @Test
    public void theFreezeOf20261222IsNoticedThoughThePenTriesAgainAndAgain() {
        /* 2026-12-22, 20:49:14 to 20:50:44: one thread at a whole core, the pen
         * down every second or two, SAI drew nothing. The rule before this one
         * never noticed it: every touch started its wait again. */
        StuckSai s = loaded(new StuckSai());
        int at = first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(14106, 0), false, true, i % 3 != 0, IDLE, false));
        assertEquals(30, at);
        assertFalse(s.answering());
    }

    @Test
    public void aTouchInEverySecondHoldsTheMessageBackATimeOnly() {
        /* not into a line being drawn, but a SAI that has not answered for 40 s draws none */
        StuckSai s = loaded(new StuckSai());
        assertEquals(40, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, true, IDLE, false)));
        /* the pen up earlier: at once */
        s = loaded(new StuckSai());
        assertEquals(33, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, i < 33, IDLE, false)));
    }

    @Test
    public void saiThatDrawsUnderThePenIsNotStuck() {
        /* a heavy brush on a big canvas: a thread full for 50 s, and every touch shows on the picture */
        StuckSai s = loaded(new StuckSai());
        assertEquals(-1, first(s, 50, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, i % 3 != 0, DRAWS, false)));
        /* it draws for 20 s, then no touch is answered any more: 30 s after the last
         * answer, and a second more, for the pen is down in that one */
        s = loaded(new StuckSai());
        assertEquals(51, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, i % 3 != 0, i <= 20 ? DRAWS : IDLE, false)));
        assertFalse(s.answering());
    }

    @Test
    public void onlyThePictureUnderThePenIsAnAnswer() {
        /* SAI's window may change by itself (a progress bar) while its thread goes round */
        StuckSai s = loaded(new StuckSai());
        assertEquals(30, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, false, 60, false)));
    }

    @Test
    public void aMinuteWithoutAPauseIsEnoughEvenIfThePictureChanges() {
        StuckSai s = loaded(new StuckSai());
        assertEquals(60, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, i % 3 != 0, DRAWS, false)));
        assertTrue("it may still be drawing: nothing may slow it", s.answering());
        /* but never into a line: with the pen down it waits for it to go up */
        s = loaded(new StuckSai());
        assertEquals(75, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, i != 75, DRAWS, false)));
    }

    @Test
    public void aSaveStartsTheWaitAgain() {
        StuckSai s = loaded(new StuckSai());
        assertEquals(55, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, false, IDLE, i == 25)));
    }

    @Test
    public void ordinaryDrawingAndRestSayNothing() {
        StuckSai s = loaded(new StuckSai());
        /* no thread fills a core for long: SAI at 60% of one, or busy for 13 s, the most ever seen */
        assertEquals(-1, first(s, 600, STUCK, (x, i) -> x.tick(i * 1000L, null, false, true, i % 2 == 0, DRAWS, false)));
        for (int from = 1000; from < 4000; from += 20)
            for (int i = 1; i <= 20; i++) {
                BusiestThread.Full f = i <= 13 ? full(1, from) : null;
                assertEquals(NONE, s.tick((from + i) * 1000L, f, false, true, i % 2 == 0, DRAWS, false));
            }
    }

    @Test
    public void saidOncePerFreeze() {
        StuckSai s = loaded(new StuckSai());
        int said = 0;
        for (int i = 1; i <= 600; i++) if (s.tick(i * 1000L, full(1, 0), false, true, i % 3 == 0, IDLE, false) != NONE) said++;
        assertEquals(1, said);
    }

    @Test
    public void saiGoesOnAfterAll() {
        StuckSai s = loaded(new StuckSai());
        assertEquals(30, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(7, 0), false, true, false, IDLE, false)));
        /* one weak second is no end */
        assertEquals(NONE, s.tick(41_000, null, false, true, false, IDLE, false));
        assertEquals(NONE, s.tick(42_000, full(7, 41), false, true, false, IDLE, false));
        /* five are */
        for (int i = 43; i < 48; i++) assertEquals(NONE, s.tick(i * 1000L, null, false, true, false, IDLE, false));
        assertEquals(OVER, s.tick(48_000, null, false, true, false, IDLE, false));
        assertEquals(43_000, s.lastedMs());
        assertEquals("said once", NONE, s.tick(49_000, null, false, true, false, IDLE, false));
    }

    @Test
    public void anotherBusyThreadDoesNotKeepTheFreezeGoing() {
        StuckSai s = loaded(new StuckSai());
        assertEquals(30, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(7, 0), false, true, false, IDLE, false)));
        assertEquals(6, first(s, 20, OVER, (x, i) -> x.tick((30 + i) * 1000L, full(8, 31), false, true, false, IDLE, false)));
    }

    @Test
    public void afterALongSaveTheNextMessageTakesTwiceThatLong() {
        /* a filter of 45 s: said at 30 s, over at 45. The next one like it says nothing, a real freeze does at 90 */
        StuckSai s = loaded(new StuckSai());
        assertEquals(30, first(s, 45, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, false, IDLE, false)));
        assertEquals(6, first(s, 20, OVER, (x, i) -> x.tick((45 + i) * 1000L, null, false, true, false, IDLE, false)));
        assertEquals(46_000, s.lastedMs());
        assertEquals(-1, first(s, 45, STUCK, (x, i) -> x.tick((100 + i) * 1000L, full(1, 100), false, true, false, IDLE, false)));
        assertEquals(NONE, s.tick(150_000, null, false, true, false, IDLE, false));
        assertEquals(92, first(s, 300, STUCK, (x, i) -> x.tick((200 + i) * 1000L, full(1, 200), false, true, false, IDLE, false)));
        /* and after a very long one never more than two minutes */
        assertEquals(6, first(s, 20, OVER, (x, i) -> x.tick((900 + i) * 1000L, null, false, true, false, IDLE, false)));
        assertEquals(120, first(s, 900, STUCK, (x, i) -> x.tick((1000 + i) * 1000L, full(1, 1000), false, true, false, IDLE, false)));
    }

    @Test
    public void leavingPenIsNoEndOfTheFreeze() {
        /* Pen stops SAI when it leaves the screen: its thread stands still, and goes round again after */
        StuckSai s = loaded(new StuckSai());
        assertEquals(30, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, false, IDLE, false)));
        for (int i = 31; i < 200; i++) assertEquals(NONE, s.tick(i * 1000L, null, true, true, false, 0, false));
        for (int i = 200; i < 203; i++) assertEquals(NONE, s.tick(i * 1000L, null, false, true, false, IDLE, false));
        for (int i = 203; i < 300; i++) assertEquals(NONE, s.tick(i * 1000L, full(1, 202), false, true, false, IDLE, false));
    }

    @Test
    public void theTestPropertyLowersTheLimits() {
        assertEquals(20, StuckSai.test("20,5")[0]);
        assertEquals(5000, StuckSai.test(" 20 , 5 ")[1]);
        for (String bad : new String[] {null, "", "20", "a,b", "0,5", "101,5", "20,0", "20,601", "1,2,3"}) assertNull(bad, StuckSai.test(bad));
        StuckSai s = loaded(new StuckSai(5000));
        assertEquals(5, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, true, false, IDLE, false)));
    }

    @Test
    public void whileSaiLoadsNothingIsSaid() {
        /* the owner, 2026-12-23: not before SAI has loaded. A core filled for ten minutes, the pen
         * poking at it, its window drawing itself: nothing. Then 30 s from the end of loading */
        StuckSai s = new StuckSai();
        assertEquals(-1, first(s, 600, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, false, i % 7 == 0, i % 5 == 0 ? 110 : IDLE, false)));
        assertFalse(s.loaded());
        assertEquals(31, first(s, 90, STUCK, (x, i) -> x.tick((600 + i) * 1000L, full(1, 0), false, true, false, IDLE, false)));
        assertTrue(s.loaded());
    }

    @Test
    public void theTimeCountsFromTheEndOfLoading() {
        /* loaded at 40 s with the thread still going round */
        StuckSai s = new StuckSai();
        assertEquals(70, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, i >= 40, false, IDLE, false)));
        /* and it stays loaded: said again or not makes no difference */
        s = new StuckSai();
        assertEquals(70, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, i == 40, false, IDLE, false)));
    }

    @Test
    public void aTestsLowLimitsDoNotBreakIntoLoadingEither() {
        /* on the tablet, 2026-12-22: with 40% and 5 s the message came 4 s before the start-up cover went */
        StuckSai s = new StuckSai(5000);
        assertEquals(29, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 14), false, i >= 24, false, IDLE, false)));
    }

    @Test
    public void saiThatDrawsHasLoadedWhateverItsProcessorUseSays() {
        /* a device where SAI's use never drops that sharply: five seconds of drawing, then it freezes */
        StuckSai s = new StuckSai();
        assertEquals(35, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, false, i <= 5, i <= 5 ? DRAWS : IDLE, false)));
        /* no touch in between is no break, an unanswered one is */
        s = new StuckSai();
        assertEquals(40, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, false, i <= 10 && i % 2 == 0, i <= 10 ? DRAWS : IDLE, false)));
        s = new StuckSai();
        assertEquals(-1, first(s, 90, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, false, i <= 9, i <= 9 && i != 5 ? DRAWS : IDLE, false)));
        /* four are not enough: its window draws itself while it loads, and a pen may touch by then */
        s = new StuckSai();
        assertEquals(-1, first(s, 600, STUCK, (x, i) -> x.tick(i * 1000L, full(1, 0), false, false, i <= 4, i <= 4 ? DRAWS : IDLE, false)));
        assertFalse(s.loaded());
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SilentSaiTest {
    private static final SilentSai.Step NONE = SilentSai.Step.NONE, ASK = SilentSai.Step.ASK, SILENT = SilentSai.Step.SILENT, OVER = SilentSai.Step.OVER;

    /** SAI and the DLL's counts; a second is one call. */
    private static final class Rig {
        final SilentSai s = new SilentSai();
        long now, posted = 1200, taken = 1180;
        int open = 1, reads;
        boolean stopped, loaded = true, saved;
        int sai = 3, updates = 2;
        /** winhandler.exe's answer, -1: none */
        int state = SaiExit.FREE;

        /** SAI takes what is posted (or not); the first step but NONE, and ASK is answered. */
        SilentSai.Step second(boolean touched, boolean takes) {
            now += 1000;
            if (touched) posted += 60;
            if (takes) taken = posted;
            SilentSai.Step step = s.tick(now, stopped, loaded, touched, updates, sai, saved, () -> {
                reads++;
                return new long[] {open, posted, taken};
            });
            if (step == ASK && state >= 0) s.answer(state);
            return step;
        }

        /** The first of `seconds` seconds with `want`, -1 if none. */
        int first(int seconds, SilentSai.Step want, boolean takes) {
            for (int i = 1; i <= seconds; i++) if (second(i % 2 == 1, takes) == want) return i;
            return -1;
        }
    }

    @Test
    public void saiThatTakesNoPointAnyMoreAndRestsIsNoticed() {
        Rig r = new Rig();
        assertEquals(-1, r.first(60, ASK, true));
        long from = r.now;   /* the pen touched, and SAI took it, a second before that */
        assertEquals(19, r.first(60, ASK, false));
        assertEquals("the answer is there by the next second", SILENT, r.second(false, false));
        assertEquals("it took one for the last time then", from - 1000, r.s.since());
        for (int i = 0; i < 300; i++) assertEquals("said once", NONE, r.second(i % 2 == 0, false));
    }

    @Test
    public void saiThatGoesOnAfterAll() {
        Rig r = new Rig();
        r.first(10, ASK, true);
        assertEquals(20, r.first(60, SILENT, false));
        for (int i = 0; i < 20; i++) assertEquals(NONE, r.second(true, false));
        assertEquals(OVER, r.second(true, true));
        assertEquals(42_000, r.s.lastedMs());
        assertEquals(-1, r.first(60, ASK, true));
        assertTrue("a second freeze is noticed too", r.first(60, SILENT, false) > 0);
    }

    @Test
    public void aQuestionOfSaisOwnIsNoFreeze() {
        Rig r = new Rig();
        r.first(10, ASK, true);
        r.state = SaiExit.ASKS;
        assertEquals(-1, r.first(600, SILENT, false));
        r.state = SaiExit.NO_WINDOW;
        assertEquals(-1, r.first(600, SILENT, false));
    }

    @Test
    public void withoutAnAnswerItIsSaidAllTheSame() {
        /* Wine as a whole hangs: winhandler.exe does not answer either */
        Rig r = new Rig();
        r.first(10, ASK, true);
        r.state = -1;
        assertEquals(19, r.first(60, ASK, false));
        assertEquals(3, r.first(10, SILENT, false));
    }

    @Test
    public void saiAtWorkIsNoFreeze() {
        /* saving, opening a big file, a filter: it takes no point meanwhile, but it works */
        Rig r = new Rig();
        r.first(10, ASK, true);
        r.sai = 98;
        assertEquals(-1, r.first(300, ASK, false));
        /* writing the file, with little to compute */
        r.sai = 5;
        r.saved = true;
        assertEquals(-1, r.first(300, ASK, false));
        r.saved = false;
        /* not known how busy it is */
        r.sai = -1;
        assertEquals(-1, r.first(300, ASK, false));
    }

    @Test
    public void saiThatDrawsCostsNothing() {
        Rig r = new Rig();
        r.updates = 41;
        assertEquals(-1, r.first(300, ASK, true));
        assertEquals("the file is not read while SAI draws", 0, r.reads);
        /* nor while the pen is away */
        r.updates = 0;
        for (int i = 0; i < 300; i++) r.second(false, true);
        assertEquals(0, r.reads);
    }

    @Test
    public void aFewTouchesAreNotEnough() {
        Rig r = new Rig();
        r.first(10, ASK, true);
        for (int i = 0; i < 600; i++) assertEquals(NONE, r.second(i % 70 == 0, false));
        /* seven tries within half a minute, then the pen stays away */
        r = new Rig();
        r.first(10, ASK, true);
        for (int i = 0; i < 300; i++) assertEquals(NONE, r.second(i < 7, false));
    }

    @Test
    public void notWhileSaiLoadsNorWithPenOffTheScreen() {
        Rig r = new Rig();
        r.loaded = false;
        assertEquals(-1, r.first(300, ASK, false));
        r.loaded = true;
        r.stopped = true;
        assertEquals(-1, r.first(300, ASK, false));
        r.stopped = false;
        assertEquals("counted from the return", 21, r.first(60, ASK, false));
    }

    @Test
    public void leavingPenIsNoEndOfTheFreeze() {
        Rig r = new Rig();
        r.first(10, ASK, true);
        assertEquals(20, r.first(60, SILENT, false));
        r.stopped = true;
        for (int i = 0; i < 100; i++) assertEquals(NONE, r.second(false, false));
        r.stopped = false;
        for (int i = 0; i < 100; i++) assertEquals(NONE, r.second(i % 2 == 0, false));
    }

    @Test
    public void saiThatNeverTookAPointIsLeftAlone() {
        /* SAI set to the mouse, or a tablet it did not open: the pen draws another way */
        Rig r = new Rig();
        r.taken = 0;
        assertEquals(-1, r.first(300, ASK, false));
        r = new Rig();
        r.open = 0;
        assertEquals(-1, r.first(300, ASK, false));
    }

    @Test
    public void theDllsStatusFile() {
        /* wtc_format_status and wtc_format_screens, third_party/wintab/wintab_core.h */
        assertArrayEquals(new long[] {1, 1200, 1198},
            SilentSai.counts("v=1\nbuild=Dec 23 2026 10:00:00\nopen=1\nrecv=1234\nposted=1200\nfetched=1198\npmax=4095\nnewscreen=0\nmismatch=0\n"));
        assertNull(SilentSai.counts(null));
        assertNull("half written", SilentSai.counts("v=1\nbuild=x\nopen=1\nrecv=1234\nposted=12"));
        assertNull(SilentSai.counts("open=1\nposted=?\nfetched=3\n"));
    }
}

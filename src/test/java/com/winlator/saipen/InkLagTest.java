package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class InkLagTest {
    /** A pen point every 5 ms; SAI's picture every 20 ms, `old` old when finished, on
     *  its way for `way` and then waiting `wait` for its frame. Microseconds. */
    private static void stroke(InkLag l, long at, int kind, long old, long way, long wait) {
        l.penDown(at, kind);
        for (long t = 0; t <= 1_000_000; t += 1000) {
            if (t % 5000 == 0) l.point(at + t);
            if (t >= 100_000 && t % 20_000 == 0) {
                l.picture(at + t - way, at + t - way - old, at + t);
                l.frame(at + t + wait - 500, at + t + wait);
            }
        }
        l.penUp(at + 1_000_000);
    }

    @Test
    public void lagIsThePicturesAgePlusHalfTheTimeItStays() {
        InkLag l = new InkLag();
        stroke(l, 1_000_000, 0, 10_000, 5_000, 900);
        InkLag.Result r = l.results().get(0);
        /* 15.9 ms old at its frame, minus the 5 ms to the next point, plus 10 on average until the next */
        assertEquals(20.9, r.behindMs, 0.6);
        assertEquals(5.0, r.wayMs, 0.01);
        assertEquals(0.9, r.frameMs, 0.01);
        assertEquals(1, r.strokes);
    }

    @Test
    public void whatIsSavedShowsAndKindsStayApart() {
        InkLag l = new InkLag();
        for (int i = 0; i < 4; i++) stroke(l, (1 + 3L * i) * 1_000_000, i % 2 == 0 ? 0 : 3, 10_000, i % 2 == 0 ? 10_000 : 0, 900);
        assertEquals(2, l.results().size());
        InkLag.Result a = l.results().get(0), b = l.results().get(1);
        assertEquals(0, a.kind);
        assertEquals(3, b.kind);
        assertEquals(2, b.strokes);
        assertEquals(10.0, a.behindMs - b.behindMs, 0.2);
    }

    @Test
    public void aRestingPenWithItsInkThereHasNoLag() {
        InkLag l = new InkLag();
        l.penDown(1_000_000, 0);
        l.point(1_001_000);
        l.point(1_005_000);
        l.picture(1_010_000, 1_005_000, 1_011_000);
        l.frame(1_011_000, 1_012_000);
        l.penUp(2_000_000);
        assertEquals(0, l.results().get(0).behindMs, 0.0001);
    }

    @Test
    public void theLastStrokesInkSaysNothingAboutThisOne() {
        InkLag l = new InkLag();
        l.penDown(1_000_000, 0);
        l.point(1_001_000);
        l.picture(1_010_000, 900_000, 1_011_000);
        l.frame(1_011_000, 1_012_000);
        l.penUp(2_000_000);
        assertTrue(l.results().isEmpty());
    }

    /** The same stroke and the same ink, only the pen's points reach the app at
     *  once or at the display's next refresh: that is no difference in the lag. */
    private static double behind(int refresh) {
        InkLag l = new InkLag();
        l.penDown(1_000_000, 0);
        int told = 0;
        for (int t = 0; t <= 1_000_000; t += 500) {
            if (t % refresh == 0) for (; told <= t / 4000; told++) l.point(1_000_000 + told * 4000L);
            /* a picture every 6 ms, its newest point 20 ms old */
            if (t >= 100_000 && t % 6000 == 0) {
                l.picture(1_000_000 + t - 1000, 1_000_000 + (t - 20_000) / 4000 * 4000L, 1_000_000 + t);
                l.frame(1_000_000 + t, 1_000_000 + t + 400);
            }
        }
        l.penUp(2_000_000);
        return l.results().get(0).behindMs;
    }

    @Test
    public void pointsAndroidTellsLateAreNoPenAtRest() {
        assertEquals(behind(500), behind(16_500), 0.3);
        assertEquals(behind(500), behind(33_000), 0.3);
    }

    @Test
    public void theClicksWaitAndSaisShareOfThePointsArePerKind() {
        InkLag l = new InkLag();
        l.points(0, 0);
        stroke(l, 1_000_000, 3, 10_000, 5_000, 900);
        l.start(InkPage.CLICK, 6_000);
        l.points(400, 300);
        stroke(l, 5_000_000, 7, 10_000, 5_000, 900);
        l.start(InkPage.CLICK, 8_000);
        l.start(InkPage.NO_CLICK, 31_000);
        l.start(InkPage.LIFTED, 2_000);          /* a dab over before its click: says nothing about the click */
        l.points(800, 700);
        InkLag.Result a = l.results().get(0), b = l.results().get(1);
        assertEquals(6.0, a.clickMs, 0.001);
        assertEquals(0, a.noClick);
        assertEquals(75.0, a.pointsPercent, 0.001);
        assertEquals(8.0, b.clickMs, 0.001);
        assertEquals(1, b.clicks);
        assertEquals(1, b.noClick);
        assertEquals(100.0, b.pointsPercent, 0.001);
        l.points(10, 10);                        /* another SAI counts from the start: no numbers from that */
        assertEquals(100.0, l.results().get(1).pointsPercent, 0.001);
        assertTrue(InkLag.startLine(b, "x").contains("SAI got 100.0% of the pen's points"));
    }

    @Test
    public void fasterInkIsOnForEveryoneAndOffIsAsBefore() {
        assertTrue(FirstRun.FASTER_INK);
        int all = FasterInk.SEND | FasterInk.DRAW | FasterInk.POINTS, bundles = FasterInk.SEND | FasterInk.DRAW;
        for (int n = 0; n < 20; n++) {
            assertEquals(all, FasterInk.kind(true, true, 0, n));
            assertEquals("the second switch off", bundles, FasterInk.kind(true, false, 0, n));
            for (int turns = 0; turns <= 2; turns++) {
                assertEquals("off is all of it off", 0, FasterInk.kind(false, true, turns, n));
                assertEquals(0, FasterInk.kind(false, false, turns, n));
            }
            /* the speed test's turns */
            assertEquals(n / 5 % 2 == 0 ? 0 : all, FasterInk.kind(true, true, 1, n));
            assertEquals(n / 5 % 2 == 0 ? 0 : bundles, FasterInk.kind(true, false, 1, n));
            assertEquals(n / 5 % 2 == 0 ? bundles : all, FasterInk.kind(true, false, 2, n));
        }
        assertEquals(16_667, FasterInk.refreshUs(60));
        assertEquals(8_333, FasterInk.refreshUs(120));
        assertEquals("a display that does not say", 16_667, FasterInk.refreshUs(0));
    }
}

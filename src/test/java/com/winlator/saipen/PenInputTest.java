package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class PenInputTest {
    private static final int PMAX = 4095;

    /** Records what the pen did, one readable line per call. */
    private static final class Rec implements PenInput.Sink {
        final List<String> log = new ArrayList<>();
        Boolean inRange = null;
        public void movePointer(int x, int y) { log.add("move " + x + " " + y); }
        public void pressButton(int b) { log.add("press " + b); }
        public void releaseButton(int b) { log.add("release " + b); }
        final List<Integer> azimuths = new ArrayList<>();
        public void sample(int p, float sx, float sy, int azimuth, long evUs) {
            azimuths.add(azimuth);
            log.add("sample " + p + " " + (int) sx + " " + (int) sy + " t" + evUs);
        }
        public void setInRange(boolean r) { inRange = r; }
        List<String> only(String prefix) {
            List<String> out = new ArrayList<>();
            for (String s : log) if (s.startsWith(prefix)) out.add(s);
            return out;
        }
    }

    /** A pen pointer with history: points[i] = {x, y, pressure, timeUs}. */
    private static PenInput.Event ev(boolean side, float[]... points) {
        return new PenInput.Event() {
            public int historySize() { return points.length - 1; }
            public float x(int pos) { return points[pos][0]; }
            public float y(int pos) { return points[pos][1]; }
            public float pressure(int pos) { return points[pos][2]; }
            public long timeUs(int pos) { return (long) points[pos][3]; }
            public boolean sideButton() { return side; }
        };
    }

    private static float[] pt(float x, float y, float p, long t) {
        return new float[] {x, y, p, t};
    }

    private Rec rec;
    private PenInput pen;

    @Before
    public void setUp() {
        rec = new Rec();
        /* view to X screen: halve, as a 2x phone screen over a 1x X screen */
        pen = new PenInput(rec, (vx, vy, out) -> { out[0] = vx / 2; out[1] = vy / 2; }, PMAX, 1000, 500);
    }

    @Test
    public void stylusAndEraserArePensFingersAndMiceAreNot() {
        assertTrue(PenInput.isPenTool(PenInput.TOOL_TYPE_STYLUS));
        assertTrue(PenInput.isPenTool(PenInput.TOOL_TYPE_ERASER));
        assertFalse(PenInput.isPenTool(PenInput.TOOL_TYPE_FINGER));
        assertFalse(PenInput.isPenTool(PenInput.TOOL_TYPE_MOUSE));
    }

    /* The copies of Android's numbers are Android's numbers: these are
     * compile-time constants of android.jar, so no Android is needed to run. */
    @Test
    public void theCopiedToolTypesAndButtonBitsAreAndroids() {
        assertEquals(android.view.MotionEvent.TOOL_TYPE_FINGER, PenInput.TOOL_TYPE_FINGER);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_STYLUS, PenInput.TOOL_TYPE_STYLUS);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_MOUSE, PenInput.TOOL_TYPE_MOUSE);
        assertEquals(android.view.MotionEvent.TOOL_TYPE_ERASER, PenInput.TOOL_TYPE_ERASER);
        assertEquals(android.view.MotionEvent.BUTTON_SECONDARY, PenInput.MOTION_BUTTON_SECONDARY);
        assertEquals(android.view.MotionEvent.BUTTON_TERTIARY, PenInput.MOTION_BUTTON_TERTIARY);
        assertEquals(android.view.MotionEvent.BUTTON_STYLUS_PRIMARY, PenInput.MOTION_BUTTON_STYLUS_PRIMARY);
        assertEquals(android.view.MotionEvent.BUTTON_STYLUS_SECONDARY, PenInput.MOTION_BUTTON_STYLUS_SECONDARY);
    }

    @Test
    public void onlyTheEraserEndIsTheEraser() {
        assertTrue(PenInput.isEraserTool(PenInput.TOOL_TYPE_ERASER));
        assertFalse(PenInput.isEraserTool(PenInput.TOOL_TYPE_STYLUS));
        assertFalse(PenInput.isEraserTool(PenInput.TOOL_TYPE_FINGER));
        assertFalse(PenInput.isEraserTool(PenInput.TOOL_TYPE_MOUSE));
    }

    @Test
    public void theSideButtonsAreReadFromTheButtonState() {
        assertFalse(PenInput.sideButtonIn(0));
        assertFalse(PenInput.secondButtonIn(0));
        /* the S Pen's button, and the right button some pens send instead */
        assertTrue(PenInput.sideButtonIn(PenInput.MOTION_BUTTON_STYLUS_PRIMARY));
        assertTrue(PenInput.sideButtonIn(PenInput.MOTION_BUTTON_SECONDARY));
        assertFalse(PenInput.secondButtonIn(PenInput.MOTION_BUTTON_STYLUS_PRIMARY));
        /* a second button, by Android's name or as a middle button */
        assertTrue(PenInput.secondButtonIn(PenInput.MOTION_BUTTON_STYLUS_SECONDARY));
        assertTrue(PenInput.secondButtonIn(PenInput.MOTION_BUTTON_TERTIARY));
        assertFalse(PenInput.sideButtonIn(PenInput.MOTION_BUTTON_STYLUS_SECONDARY));
        /* a plain left button (a pen some driver calls a mouse) is neither */
        assertFalse(PenInput.sideButtonIn(1));
        assertFalse(PenInput.secondButtonIn(1));
    }

    /** An S Pen: it hovers at the point before it touches there. */
    private void hoverAt(float x, float y, long t) {
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(x, y, 0f, t)));
    }

    @Test
    public void penDownPutsTheCursorUnderTheTipThenSamplesThenPresses() {
        hoverAt(200, 100, 9);
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals(Arrays.asList("move 100 50", "sample 2048 100 50 t10", "press 1"), rec.log);
        assertTrue(pen.isTouching());
    }

    @Test
    public void aHeldMovingPenKeepsTheButtonDown() {
        /* the official Winlator bug: a moving pen released the button at
         * once (tap only), so no stroke. One press, no release until up. */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.3f, 1)));
        for (int i = 1; i <= 20; i++) {
            pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(i * 10, i * 4, 0.4f, 1 + i)));
        }
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertEquals(0, rec.only("release").size());
        assertEquals("move 100 40", rec.only("move").get(20));
    }

    @Test
    public void cursorIntervalThinsTheMovesNotTheSamples() {
        /* PROP_CURSOR_MS: at most one cursor move per 33 ms while touching,
         * every sample still to the DLL, the cursor under the tip at lift */
        pen.setCursorInterval(33);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 0)));
        for (int i = 1; i <= 6; i++) {
            pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(i * 20, 0, 0.5f, i * 16_000L)));
        }
        assertEquals("down, then 48 and 96 ms", Arrays.asList("move 0 0", "move 30 0", "move 60 0"), rec.only("move"));
        assertEquals(7, rec.only("sample 2048").size());
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(140, 0, 0.5f, 112_000L)));
        assertEquals("move 70 0", rec.only("move").get(3));
    }

    /** Samples every `stepUs`, one event each, as they come with FasterInk.POINTS. */
    private int movesOf(int samples, long stepUs, long fromUs) {
        int before = rec.only("move").size();
        for (int i = 1; i <= samples; i++)
            pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(i % 300, 0, 0.5f, fromUs + i * stepUs)));
        return rec.only("move").size() - before;
    }

    @Test
    public void samplesOneByOneMoveTheCursorOncePerRefresh() {
        /* THE TRAP: an event per sample is a cursor move per sample, and that
         * crowded the tablet's fast cores (theCursorMovesOncePerEvent...). */
        pen.setCursorEvery(16_667);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 0)));
        assertEquals("240 samples a second, one second at 60 Hz", 60, movesOf(240, 4_167, 0), 1);
        assertEquals("every sample still goes to the DLL", 241, rec.only("sample 2048").size());
        /* samples that do not fit the refreshes: still one per refresh, not fewer */
        pen.setCursorEvery(11_111);
        assertEquals("one second at 90 Hz", 90, movesOf(240, 4_167, 2_000_000), 1);
        pen.setCursorEvery(8_333);
        assertEquals("one second at 120 Hz", 120, movesOf(240, 4_167, 4_000_000), 1);
        /* after a pause the moves do not catch up in a burst */
        assertEquals(1, movesOf(2, 1_000, 9_000_000));
        pen.setCursorEvery(0);
        assertEquals("off: an event, a move", 10, movesOf(10, 1_000, 10_000_000));
    }

    @Test
    public void theLastSampleStillMovesTheCursorWhenNoneFollows() {
        Later later = waiting(0);
        pen.setCursorEvery(16_667);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 0)));
        movesOf(1, 1_000, 0);                          /* the first one moves it */
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(80, 40, 0.5f, 3_000)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(90, 50, 0.5f, 4_000)));
        assertEquals("not yet", "move 0 0", rec.only("move").get(rec.only("move").size() - 1));
        assertEquals(17, later.ms);
        later.fire();
        assertEquals("move 45 25", rec.only("move").get(rec.only("move").size() - 1));
        int n = rec.only("move").size();
        assertEquals("only one was asked for", null, later.r);

        /* nothing left behind, or the pen gone: nothing moves */
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(100, 60, 0.5f, 18_000)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(110, 60, 0.5f, 19_000)));
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(120, 60, 0.4f, 20_000)));
        assertEquals("move 60 30", rec.only("move").get(rec.only("move").size() - 1));
        int after = rec.only("move").size();
        later.fire();
        assertEquals(after, rec.only("move").size());
        assertTrue(after > n);
    }

    @Test
    public void noCursorIntervalByDefault() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 0)));
        for (int i = 1; i <= 6; i++) {
            pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(i * 20, 0, 0.5f, i * 1000L)));
        }
        assertEquals(7, rec.only("move").size());
    }

    @Test
    public void everyBatchedSampleIsSentInOrderWithItsOwnPressure() {
        /* THE TRAP: Android packs the samples since the last frame into ONE
         * event. Reading only getX()/getPressure() keeps the last of them,
         * and a quick stroke loses most of its pressure curve. */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.1f, 100)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_MOVE, ev(false,
                pt(10, 10, 0.2f, 104), pt(20, 20, 0.3f, 108), pt(30, 30, 0.4f, 112),
                pt(40, 40, 0.5f, 116)));
        assertEquals(Arrays.asList(
                "sample 819 5 5 t104", "sample 1229 10 10 t108",
                "sample 1638 15 15 t112", "sample 2048 20 20 t116"), rec.only("sample"));
    }

    @Test
    public void theCursorMovesOncePerEventToItsNewestSample() {
        /* THE TRAP, the other way round: every cursor move is a trip through
         * the X server, Wine, wineserver and SAI's message loop, emulated.
         * One per sample crowded the tablet's two fast cores while drawing
         * (2026-11-18). The DLL has every sample; the cursor needs the last. */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.1f, 100)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_MOVE, ev(false,
                pt(10, 10, 0.2f, 104), pt(20, 20, 0.3f, 108), pt(30, 30, 0.4f, 112),
                pt(40, 40, 0.5f, 116)));
        assertEquals(Arrays.asList("move 20 20"), rec.only("move"));
        /* and it moves before that newest sample goes out, as at pen-down */
        assertEquals("move 20 20", rec.log.get(3));
        assertEquals("sample 2048 20 20 t116", rec.log.get(4));

        rec.log.clear();
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(50, 50, 0.3f, 120), pt(60, 60, 0.2f, 124)));
        assertEquals(Arrays.asList("move 30 30"), rec.only("move"));
        assertEquals(Arrays.asList("sample 1229 25 25 t120", "sample 0 30 30 t124"), rec.only("sample"));
    }

    @Test
    public void liftingSendsZeroThenReleases() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(60, 80, 0.4f, 9)));
        assertEquals(Arrays.asList("move 30 40", "sample 0 30 40 t9", "release 1"), rec.log);
        assertFalse(pen.isTouching());
    }

    @Test
    public void aDownWhoseLastLiftWasLostEndsThatStrokeFirst() {
        /* the lift can be lost (Android handed the touch to a palm); pressing
         * on would join the old stroke and the new one with a straight line */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(20, 20, 0.5f, 2)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 3)));
        assertEquals(Arrays.asList("sample 0 10 10 t3", "release 1", "move 100 50"), rec.log.subList(0, 3));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertTrue(pen.isTouching());
    }

    @Test
    public void aFeatherTouchIsStillATouch() {
        hoverAt(0, 0, 0);
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0f, 1)));
        assertEquals("sample 1 0 0 t1", rec.only("sample").get(0));
    }

    @Test
    public void sideButtonAtTouchIsARightClickWithoutInk() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(true, pt(10, 10, 0.8f, 1)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(true, pt(12, 12, 0.9f, 2)));
        pen.onTouch(PenInput.ACTION_UP, ev(true, pt(12, 12, 0.9f, 3)));
        assertEquals(Arrays.asList("press 3"), rec.only("press"));
        assertEquals(Arrays.asList("release 3"), rec.only("release"));
        for (String s : rec.only("sample")) assertTrue(s, s.startsWith("sample 0 "));
    }

    @Test
    public void aFingerLandingMidStrokeIsJustAPenMove() {
        /* pen is pointer 0, a palm lands as pointer 1 and lifts again */
        assertEquals(PenInput.ACTION_MOVE, PenInput.penAction(PenInput.ACTION_POINTER_DOWN, 1, 0));
        assertEquals(PenInput.ACTION_MOVE, PenInput.penAction(PenInput.ACTION_POINTER_UP, 1, 0));
        /* the pen itself as the second pointer */
        assertEquals(PenInput.ACTION_DOWN, PenInput.penAction(PenInput.ACTION_POINTER_DOWN, 1, 1));
        assertEquals(PenInput.ACTION_UP, PenInput.penAction(PenInput.ACTION_POINTER_UP, 1, 1));
        assertEquals(PenInput.ACTION_MOVE, PenInput.penAction(PenInput.ACTION_MOVE, 0, 0));

        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        pen.onTouch(PenInput.penAction(PenInput.ACTION_POINTER_DOWN, 1, 0), ev(false, pt(4, 4, 0.5f, 2)));
        pen.onTouch(PenInput.penAction(PenInput.ACTION_POINTER_UP, 1, 0), ev(false, pt(8, 8, 0.5f, 3)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertEquals(0, rec.only("release").size());
        assertTrue(pen.isTouching());
    }

    @Test
    public void cancelNeverLeavesTheButtonHeld() {
        hoverAt(0, 0, 0);
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_CANCEL, ev(false, pt(0, 0, 0.5f, 2)));
        assertEquals(Arrays.asList("release 1"), rec.only("release"));
        assertEquals("sample 0 0 0 t2", rec.only("sample").get(1));
        assertFalse(pen.isTouching());
    }

    @Test
    public void aMoveWithoutADownStartsTheStroke() {
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(20, 20, 0.5f, 1)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
    }

    @Test
    public void anUpWithoutADownDoesNothing() {
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(20, 20, 0.5f, 1)));
        assertEquals(0, rec.log.size());
    }

    /* Issue #1, Ugee UT2: a pen without hover. Without a packet before the
     * touch SAI took the touch as a mouse click: a full-size dot. */
    @Test
    public void aTouchWithoutHoverTellsSaiThePenIsHereFirst() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals(Arrays.asList("move 100 50", "sample 0 100 50 t10", "sample 2048 100 50 t10", "press 1"),
                     rec.log);
    }

    @Test
    public void aPenThatHoveredSendsNothingExtra() {
        hoverAt(200, 100, 9);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals(Arrays.asList("sample 0 100 50 t9", "sample 2048 100 50 t10"), rec.only("sample"));
    }

    @Test
    public void everyTouchWithoutHoverIsAnnouncedNotOnlyTheFirst() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(10, 0, 0.5f, 2)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals("sample 0 100 50 t10", rec.only("sample").get(0));
    }

    @Test
    public void aPenLeavingRangeIsAnnouncedOnItsNextTouch() {
        hoverAt(0, 0, 1);
        pen.onHover(PenInput.ACTION_HOVER_EXIT, ev(false, pt(0, 0, 0f, 2)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals("sample 0 100 50 t10", rec.only("sample").get(0));
    }

    @Test
    public void theNoHoverTestDropsHoverAndStillAnnouncesTheTouch() {
        pen.setIgnoreHover(true);
        hoverAt(200, 100, 9);
        assertEquals(0, rec.log.size());
        assertEquals(null, rec.inRange);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals(Arrays.asList("sample 0 100 50 t10", "sample 2048 100 50 t10"), rec.only("sample"));
    }

    @Test
    public void noSystemPropertiesOffAndroidMeansEmpty() {
        assertEquals("", PenInput.systemProperty(PenInput.PROP_TEST_NO_HOVER));
    }

    @Test
    public void hoverMovesTheCursorAndSendsZeroPressure() {
        pen.onHover(PenInput.ACTION_HOVER_ENTER, ev(false, pt(100, 100, 0f, 1)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(110, 100, 0f, 2), pt(120, 100, 0f, 3)));
        assertEquals(Arrays.asList("move 50 50", "sample 0 50 50 t1", "sample 0 55 50 t2",
                                   "move 60 50", "sample 0 60 50 t3"), rec.log);
        assertEquals(Boolean.TRUE, rec.inRange);
        pen.onHover(PenInput.ACTION_HOVER_EXIT, ev(false, pt(120, 100, 0f, 4)));
        assertEquals(Boolean.FALSE, rec.inRange);
    }

    @Test
    public void theCursorStaysOnTheScreenOverTheLetterbox() {
        /* X screen is 1000x500 here; the pen is beyond its left/top and
         * right/bottom edges. The cursor clamps; the sample keeps the raw
         * point (PenWire.toWire clamps it the same way for the DLL). */
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(-40, -10, 0f, 1)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(2400, 1200, 0f, 2)));
        assertEquals(Arrays.asList("move 0 0", "move 999 499"), rec.only("move"));
    }

    @Test
    public void hoverWhileTouchingIsIgnored() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(0, 0, 0.5f, 1)));
        rec.log.clear();
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(50, 50, 0f, 2)));
        assertEquals(0, rec.log.size());
    }

    /* ---- the side button, the eraser end and the button in the air (Gestures) ---- */

    private static PenInput.Event evEraser(float[]... points) {
        return new PenInput.Event() {
            public int historySize() { return points.length - 1; }
            public float x(int pos) { return points[pos][0]; }
            public float y(int pos) { return points[pos][1]; }
            public float pressure(int pos) { return points[pos][2]; }
            public long timeUs(int pos) { return (long) points[pos][3]; }
            public boolean sideButton() { return false; }
            public boolean eraser() { return true; }
        };
    }

    /** Buttons that answer `answer` and log what they were asked. */
    private static final class Btn implements PenInput.Buttons {
        final List<String> log = new ArrayList<>();
        final int answer;
        Btn(int answer) { this.answer = answer; }
        public int down(boolean side, boolean eraser) { log.add("down " + side + " " + eraser); return answer; }
        public void up() { log.add("up"); }
        public void hoverButton(int x, int y) { log.add("air " + x + " " + y); }
    }

    @Test
    public void byDefaultTheSideButtonIsARightClickAndTheEraserDraws() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(true, pt(100, 100, 0.5f, 1)));
        assertEquals(Arrays.asList("press 3"), rec.only("press"));
        pen.onTouch(PenInput.ACTION_UP, ev(true, pt(100, 100, 0f, 2)));
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, evEraser(pt(100, 100, 0.5f, 3)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
    }

    @Test
    public void aTouchThatDrawsNothingPressesNoButtonAndHasNoPressure() {
        Btn b = new Btn(PenInput.NO_BUTTON);
        pen.setButtons(b);
        pen.onTouch(PenInput.ACTION_DOWN, ev(true, pt(100, 100, 0.8f, 1)));
        assertTrue(pen.isTouching());
        pen.onTouch(PenInput.ACTION_MOVE, ev(true, pt(110, 100, 0.8f, 2)));
        pen.onTouch(PenInput.ACTION_UP, ev(true, pt(110, 100, 0f, 3)));
        assertEquals(0, rec.only("press").size());
        assertEquals(0, rec.only("release").size());
        for (String s : rec.only("sample")) assertTrue(s, s.startsWith("sample 0 "));
        assertEquals(Arrays.asList("down true false", "up"), b.log);
        assertFalse(pen.isTouching());
    }

    @Test
    public void theEraserEndCanBeARightClickOrDrawWithAKeyHeld() {
        Btn right = new Btn(PenInput.BUTTON_RIGHT);
        pen.setButtons(right);
        pen.onTouch(PenInput.ACTION_DOWN, evEraser(pt(100, 100, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_UP, evEraser(pt(100, 100, 0f, 2)));
        assertEquals(Arrays.asList("press 3"), rec.only("press"));
        assertEquals(Arrays.asList("release 3"), rec.only("release"));
        assertEquals(Arrays.asList("down false true", "up"), right.log);
    }

    @Test
    public void theSideButtonInTheAirFiresOncePerPress() {
        Btn b = new Btn(PenInput.BUTTON_LEFT);
        pen.setButtons(b);
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(100, 100, 0f, 1)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(true, pt(100, 100, 0f, 2)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(true, pt(102, 100, 0f, 3)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(false, pt(104, 100, 0f, 4)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(true, pt(106, 100, 0f, 5)));
        /* view to X screen halves the point */
        assertEquals(Arrays.asList("air 50 50", "air 53 50"), b.log);
    }

    @Test
    public void aButtonStillHeldWhenThePenLiftsIsNoPressInTheAir() {
        Btn b = new Btn(PenInput.BUTTON_RIGHT);
        pen.setButtons(b);
        pen.onTouch(PenInput.ACTION_DOWN, ev(true, pt(100, 100, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_UP, ev(true, pt(100, 100, 0f, 2)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, ev(true, pt(100, 100, 0f, 3)));
        assertEquals(Arrays.asList("down true false", "up"), b.log);
    }

    /** A pen pointer with its second side button held (or not). */
    private static PenInput.Event evSecond(boolean second, float[]... points) {
        return new PenInput.Event() {
            public int historySize() { return points.length - 1; }
            public float x(int pos) { return points[pos][0]; }
            public float y(int pos) { return points[pos][1]; }
            public float pressure(int pos) { return points[pos][2]; }
            public long timeUs(int pos) { return (long) points[pos][3]; }
            public boolean sideButton() { return false; }
            public boolean secondButton() { return second; }
        };
    }

    /** Buttons that know the second button and log it. */
    private static final class Btn2 implements PenInput.Buttons {
        final List<String> log = new ArrayList<>();
        final int answer;
        Btn2(int answer) { this.answer = answer; }
        public int down(boolean side, boolean eraser) { log.add("old down"); return answer; }
        public int down(boolean side, boolean second, boolean eraser) {
            log.add("down " + side + " " + second + " " + eraser);
            return answer;
        }
        public void up() { log.add("up"); }
        public void hoverButton(int x, int y) { log.add("old air"); }
        public void hoverButton(int x, int y, boolean second) { log.add((second ? "air2 " : "air ") + x + " " + y); }
    }

    @Test
    public void byDefaultTheSecondButtonDrawsAsBeforeItHadARow() {
        pen.onTouch(PenInput.ACTION_DOWN, evSecond(true, pt(100, 100, 0.5f, 1)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        /* buttons that only know the first button: the second is not there */
        pen.onTouch(PenInput.ACTION_UP, evSecond(true, pt(100, 100, 0f, 2)));
        Btn b = new Btn(PenInput.BUTTON_LEFT);
        pen.setButtons(b);
        pen.onTouch(PenInput.ACTION_DOWN, evSecond(true, pt(100, 100, 0.5f, 3)));
        pen.onTouch(PenInput.ACTION_UP, evSecond(true, pt(100, 100, 0f, 4)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(false, pt(100, 100, 0f, 5)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(true, pt(100, 100, 0f, 6)));
        assertEquals("no air press for the second button", Arrays.asList("down false false", "up"), b.log);
    }

    @Test
    public void theSecondButtonHasItsOwnTouchAndAirPress() {
        Btn2 b = new Btn2(PenInput.BUTTON_RIGHT);
        pen.setButtons(b);
        pen.onTouch(PenInput.ACTION_DOWN, evSecond(true, pt(100, 100, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_UP, evSecond(true, pt(100, 100, 0f, 2)));
        assertEquals(Arrays.asList("press 3"), rec.only("press"));
        /* still held after lifting: no press in the air */
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(true, pt(100, 100, 0f, 3)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(false, pt(100, 100, 0f, 4)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(true, pt(104, 100, 0f, 5)));
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evSecond(true, pt(106, 100, 0f, 6)));
        assertEquals(Arrays.asList("down false true false", "up", "air2 52 50"), b.log);
    }

    // --- the stroke start wait (PenPressure.startWaitMs) ---

    /** Runs what was scheduled only when the test says the time is up. */
    private static final class Later implements PenInput.Scheduler {
        Runnable r;
        long ms;
        public void schedule(Runnable r, long delayMs) { this.r = r; ms = delayMs; }
        public void cancel(Runnable r) { if (this.r == r) this.r = null; }
        void fire() { Runnable x = r; r = null; if (x != null) x.run(); }
    }

    @After
    public void noWait() {
        PenPressure.setStartWait(0);
    }

    private Later waiting(int ms) {
        Later later = new Later();
        pen.setScheduler(later);
        PenPressure.setStartWait(ms);
        return later;
    }

    @Test
    public void theWaitSendsAPenIsHereAtOnceAndTheClickLater() {
        Later later = waiting(20);
        hoverAt(200, 100, 9);
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        /* even after a hover: the wait is for tablets where hover was not enough */
        assertEquals(Arrays.asList("move 100 50", "sample 0 100 50 t10"), rec.log);
        assertEquals(20, later.ms);
        assertTrue("touching, for the palm checks", pen.isTouching());

        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(210, 100, 0.5f, 14), pt(220, 100, 0.5f, 18)));
        assertEquals("nothing more until the wait is over", 2, rec.log.size());

        later.fire();
        assertEquals(Arrays.asList("move 100 50", "sample 0 100 50 t10",
                "sample 2048 100 50 t10", "press 1",
                "sample 2048 105 50 t14", "sample 2048 110 50 t18", "move 110 50"), rec.log);

        rec.log.clear();
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(230, 100, 0.5f, 22)));
        assertEquals("then as always", Arrays.asList("move 115 50", "sample 2048 115 50 t22"), rec.log);
    }

    @Test
    public void aTapShorterThanTheWaitStillClicksAndLifts() {
        Later later = waiting(40);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(200, 100, 0.4f, 20)));
        assertEquals(0, rec.only("press").size());
        assertTrue(pen.isTouching());
        later.fire();
        assertEquals(Arrays.asList("sample 0 100 50 t10", "sample 2048 100 50 t10",
                "sample 1638 100 50 t20", "sample 0 100 50 t20"), rec.only("sample"));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertEquals(Arrays.asList("release 1"), rec.only("release"));
        assertFalse(pen.isTouching());
    }

    @Test
    public void aTouchTakenBackDuringTheWaitPressesNothing() {
        Later later = waiting(40);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        pen.onTouch(PenInput.ACTION_CANCEL, ev(false, pt(200, 100, 0.5f, 12)));
        assertEquals("the timer is gone", null, later.r);
        assertFalse(pen.isTouching());
        assertEquals(0, rec.only("press").size());
        assertEquals(0, rec.only("release").size());
    }

    @Test
    public void aNewTouchDuringTheWaitFinishesTheOldOneFirst() {
        Later later = waiting(40);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(400, 200, 0.5f, 50)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertEquals(Arrays.asList("release 1"), rec.only("release"));
        assertTrue("the new one waits", later.r != null);
        later.fire();
        assertEquals(2, rec.only("press").size());
    }

    @Test
    public void hoverDuringTheWaitIsIgnored() {
        waiting(40);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        rec.log.clear();
        hoverAt(300, 100, 12);
        assertEquals(0, rec.log.size());
    }

    @Test
    public void noWaitWithoutAScheduler() {
        PenPressure.setStartWait(40);
        hoverAt(200, 100, 9);
        rec.log.clear();
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        assertEquals(Arrays.asList("move 100 50", "sample 2048 100 50 t10", "press 1"), rec.log);
    }

    @Test
    public void theSideButtonIsReadAtTheTouchNotWhenTheWaitEnds() {
        Later later = waiting(20);
        pen.onTouch(PenInput.ACTION_DOWN, ev(true, pt(200, 100, 0.5f, 10)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(200, 100, 0.5f, 14)));
        later.fire();
        assertEquals(Arrays.asList("press 3"), rec.only("press"));
    }

    // --- after an error in the middle of a touch (TouchpadView.letGoAfterError) ---

    @Test
    public void lettingGoEndsTheStrokeAndHoldsNothing() {
        hoverAt(200, 100, 9);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        rec.log.clear();
        pen.letGo();
        assertEquals(Arrays.asList("sample 0 100 50 t0", "release 1"), rec.log);
        assertFalse(pen.isTouching());
        rec.log.clear();
        pen.letGo();
        assertEquals("nothing held, nothing sent", 0, rec.log.size());
        /* and the pen draws again */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(300, 100, 0.5f, 20)));
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
    }

    @Test
    public void lettingGoDuringTheWaitDropsTheClick() {
        Later later = waiting(40);
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(200, 100, 0.5f, 10)));
        pen.onTouch(PenInput.ACTION_UP, ev(false, pt(200, 100, 0.4f, 20)));
        pen.letGo();
        assertEquals("the timer is gone", null, later.r);
        assertFalse(pen.isTouching());
        assertEquals(0, rec.only("press").size());
        /* the next touch is whole: not lifted by the one that was dropped */
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(300, 100, 0.5f, 60)));
        later.fire();
        assertEquals(Arrays.asList("press 1"), rec.only("press"));
        assertEquals(0, rec.only("release").size());
    }

    // --- which way the pen leans (PenDirection) ---

    /** A pen pointer that leans: points[i] = {x, y, pressure, timeUs, orientation, tilt} in degrees. */
    private static PenInput.Event evLean(float[]... points) {
        return new PenInput.Event() {
            public int historySize() { return points.length - 1; }
            public float x(int pos) { return points[pos][0]; }
            public float y(int pos) { return points[pos][1]; }
            public float pressure(int pos) { return points[pos][2]; }
            public long timeUs(int pos) { return (long) points[pos][3]; }
            public float orientation(int pos) { return (float) Math.toRadians(points[pos][4]); }
            public float tilt(int pos) { return (float) Math.toRadians(points[pos][5]); }
            public boolean sideButton() { return false; }
        };
    }

    @After
    public void directionBackOn() {
        PenDirection.setOn(true);
    }

    @Test
    public void everyPointCarriesItsOwnLeanHistoryIncluded() {
        pen.onHover(PenInput.ACTION_HOVER_MOVE, evLean(new float[] {10, 10, 0, 1, -90, 40}));
        pen.onTouch(PenInput.ACTION_DOWN, evLean(new float[] {10, 10, 0.5f, 2, -80, 40}));
        pen.onTouch(PenInput.ACTION_MOVE, evLean(new float[] {12, 10, 0.5f, 3, -70, 40},
            new float[] {14, 10, 0.5f, 4, -60, 40}));
        pen.onTouch(PenInput.ACTION_UP, evLean(new float[] {14, 10, 0, 5, -50, 40}));
        assertEquals(Arrays.asList(900, 1000, 1100, 1200, 1300), rec.azimuths);
    }

    @Test
    public void anUprightPenKeepsItsLastLean() {
        pen.onTouch(PenInput.ACTION_DOWN, evLean(new float[] {10, 10, 0.5f, 1, -90, 40}));
        pen.onTouch(PenInput.ACTION_MOVE, evLean(new float[] {12, 10, 0.5f, 2, 33, 2}));
        assertEquals(Integer.valueOf(900), rec.azimuths.get(rec.azimuths.size() - 1));
    }

    @Test
    public void aPenWithoutTiltSendsWhatItAlwaysDid() {
        pen.onTouch(PenInput.ACTION_DOWN, ev(false, pt(10, 10, 0.5f, 1)));
        pen.onTouch(PenInput.ACTION_MOVE, ev(false, pt(12, 10, 0.5f, 2)));
        for (int a : rec.azimuths) assertEquals(0, a);
    }

    @Test
    public void switchedOffSaiGetsNoLeanAndOnAgainItIsRightAtOnce() {
        PenDirection.setOn(false);
        pen.onTouch(PenInput.ACTION_DOWN, evLean(new float[] {10, 10, 0.5f, 1, -90, 40}));
        for (int a : rec.azimuths) assertEquals(0, a);
        PenDirection.setOn(true);
        pen.onTouch(PenInput.ACTION_MOVE, evLean(new float[] {12, 10, 0.5f, 2, -90, 40}));
        assertEquals(Integer.valueOf(900), rec.azimuths.get(rec.azimuths.size() - 1));
    }

    @Test
    public void pointsHeldByTheStrokeStartWaitKeepTheirOwnLean() {
        PenPressure.setStartWait(40);
        try {
            Runnable[] later = new Runnable[1];
            pen.setScheduler(new PenInput.Scheduler() {
                public void schedule(Runnable r, long delayMs) { later[0] = r; }
                public void cancel(Runnable r) {}
            });
            pen.onTouch(PenInput.ACTION_DOWN, evLean(new float[] {10, 10, 0.5f, 1, -90, 40}));
            pen.onTouch(PenInput.ACTION_MOVE, evLean(new float[] {12, 10, 0.5f, 2, -80, 40},
                new float[] {14, 10, 0.5f, 3, -70, 40}));
            rec.azimuths.clear();
            later[0].run();
            assertEquals(Arrays.asList(900, 1000, 1100), rec.azimuths);
        }
        finally {
            PenPressure.setStartWait(0);
        }
    }
}

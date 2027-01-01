package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.Before;
import org.junit.Test;

public class TwoFingerGestureTest {
    private final List<String> log = new ArrayList<>();
    private TwoFingerGesture g;
    /** the fingers' clock: 10 ms for every move of them */
    private long now = 1000;

    @Before
    public void setUp() {
        g = new TwoFingerGesture(new TwoFingerGesture.Sink() {
            public void moveCursor(int x, int y) { log.add("cursor " + x + " " + y); }
            public void wheel(int button) { log.add("wheel " + button); }
            public void finer(int button) { log.add("finer " + button); }
            public void arrow(int button) { log.add("arrow " + button); }
            public void zoom(int steps) { log.add("zoom " + steps); }
            public void rotateBegin(int x, int y) { log.add("rotbegin " + x + " " + y); }
            public void rotateDrag(int x, int y) { log.add("rotdrag " + x + " " + y); }
            public void rotateEnd() { log.add("rotend"); }
            public void panBegin(int x, int y) { log.add("panbegin " + x + " " + y); }
            public void panDrag(int x, int y) { log.add("pandrag " + x + " " + y); }
            public void panEnd() { log.add("panend"); }
        });
        g.setClock(() -> now);
    }

    private List<String> only(String prefix) {
        List<String> out = new ArrayList<>();
        for (String s : log) if (s.startsWith(prefix)) out.add(s);
        return out;
    }

    private int zoomTotal() {
        int sum = 0;
        for (String s : only("zoom")) sum += Integer.parseInt(s.substring(5));
        return sum;
    }

    /** two fingers 200 px apart, side by side, centred on (cx, cy) */
    private void pair(float cx, float cy) {
        now += 10;
        g.move(cx - 100, cy, cx + 100, cy);
    }

    /** two fingers `spread` apart, centred on (cx, cy) */
    private void spread(float cx, float cy, float spread) {
        now += 10;
        g.move(cx - spread / 2, cy, cx + spread / 2, cy);
    }

    /** they lift, and SAI gets the rest */
    private void end() {
        g.end();
        for (int i = 0; g.tick(); i++) {
            now += 20;
            assertTrue("it comes to an end", i < 100);
        }
    }

    /** each of the tests below that says so is about a gesture that stays what it began as */
    private void stays(TwoFingerWays.Zoom z, TwoFingerWays.Move m) {
        g.setWays(() -> new TwoFingerWays(z, TwoFingerWays.Speed.X1, m, TwoFingerWays.Speed.X1, TwoFingerWays.Turn.FOLLOW,
            TwoFingerWays.Change.STAY, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT));
    }

    private static TwoFingerWays ways(TwoFingerWays.Zoom z, TwoFingerWays.Move m, TwoFingerWays.Turn t) {
        return new TwoFingerWays(z, TwoFingerWays.Speed.X1, m, TwoFingerWays.Speed.X1, t);
    }

    private void zoom(TwoFingerWays.Zoom z) {
        g.setWays(() -> ways(z, TwoFingerWays.Move.STEPS, TwoFingerWays.Turn.FOLLOW));
    }

    private void move(TwoFingerWays.Move m) {
        g.setWays(() -> ways(TwoFingerWays.Zoom.NEW, m, TwoFingerWays.Turn.FOLLOW));
    }

    private void turnWay(TwoFingerWays.Turn t) {
        g.setWays(() -> ways(TwoFingerWays.Zoom.NEW, TwoFingerWays.Move.STEPS, t));
    }

    @Test
    public void theFirstTouchOnlySetsTheStart() {
        pair(500, 300);
        assertTrue(log.isEmpty());
    }

    /* ---- scroll ---- */

    @Test
    public void fingersDownScrollTheViewUp() {
        /* like any touch screen: the canvas follows the fingers */
        pair(500, 300);
        pair(500, 420);               /* 120 px down: one click, 20 kept */
        assertEquals(Arrays.asList("wheel 4"), only("wheel"));
        pair(500, 500);               /* 80 more: 100 in all since the click */
        assertEquals(Arrays.asList("wheel 4", "wheel 4"), only("wheel"));
    }

    @Test
    public void fingersUpScrollTheViewDown() {
        pair(500, 500);
        pair(500, 280);
        assertEquals(Arrays.asList("wheel 5", "wheel 5"), only("wheel"));
    }

    @Test
    public void sidewaysScrollsToo() {
        /* what Winlator lacked: its two fingers only scrolled up and down.
         * Fingers right pull the canvas right, so the view goes left (6). */
        pair(300, 300);
        pair(530, 300);
        assertEquals(Arrays.asList("wheel 6", "wheel 6"), only("wheel"));
        end();
        log.clear();
        pair(300, 300);
        pair(190, 300);
        assertEquals(Arrays.asList("wheel 7"), only("wheel"));
    }

    @Test
    public void theWheelGoesWhereTheFingersAre() {
        pair(500, 300);
        pair(500, 420);
        assertEquals("cursor 500 420", log.get(0));
    }

    @Test
    public void aScrollWhoseFingersDriftDoesNotZoom() {
        g.move(400, 300, 600, 300);
        g.move(395, 360, 605, 360);   /* moved 60 down first: a scroll */
        g.move(385, 500, 615, 500);   /* spread +15 % now: too late to zoom */
        g.end();
        assertEquals(0, only("zoom").size());
        assertEquals(Arrays.asList("wheel 4", "wheel 4"), only("wheel"));
    }

    @Test
    public void fingersThatDriftApartWhileScrollingStillScroll() {
        /* THE TRAP of 0.3.3: 10 px down and 6 px apart per move read as a
         * zoom ("spread +10 %" came before "40 px of travel") */
        float spread = 200, y = 300;
        g.move(500 - spread / 2, y, 500 + spread / 2, y);
        for (int i = 0; i < 12; i++) {
            spread += 6;
            y += 10;
            g.move(500 - spread / 2, y, 500 + spread / 2, y);
        }
        end();
        assertEquals(0, only("zoom").size());
        assertEquals(Arrays.asList("wheel 4"), only("wheel"));
    }

    /* ---- zoom ---- */

    @Test
    public void aPinchZoomsSaiAsSoonAsTheFingersAskForIt() {
        spread(500, 300, 200);
        spread(500, 300, 218);        /* +9 %: not a zoom yet */
        assertEquals(0, only("zoom").size());
        spread(500, 300, 230);        /* +15 %: the first step, already */
        assertEquals(Arrays.asList("zoom 1"), only("zoom"));
        spread(500, 300, 290);        /* 2.2 steps */
        spread(500, 300, 400);        /* x2 = 4.2 steps of 18 % */
        assertEquals(Arrays.asList("zoom 1", "zoom 1", "zoom 2"), only("zoom"));
        end();
        assertEquals("nothing owed at the end", 4, zoomTotal());
    }

    @Test
    public void quickWithoutATimer() {
        /* THE TRAP of 0.3.1: a 30 % spread before the first step and then at
         * most one message per 200 ms felt "very laggy". Every step goes as
         * soon as it is due; ZoomPacer then sends them at SAI's own pace. */
        spread(500, 300, 100);
        for (int i = 1; i <= 15; i++) spread(500, 300, 100 + 20 * i);   /* x4 */
        end();
        assertEquals(8, zoomTotal());
        assertEquals(7, only("zoom").size());
    }

    @Test
    public void zoomIsAtThePointWhereThePinchBegan() {
        spread(500, 300, 200);
        g.move(250, 200, 650, 200);   /* spread to 400, centre now (450, 200) */
        assertEquals("cursor 500 300", log.get(0));
        assertEquals("zoom 4", log.get(1));
    }

    @Test
    public void pinchingInZoomsOut() {
        spread(500, 300, 400);
        spread(500, 300, 200);
        end();
        assertEquals(-4, zoomTotal());
    }

    @Test
    public void restingNearAHalfStepDoesNotFlicker() {
        /* fingers held still at about half a step: no zoom in and out by
         * turns; what is left goes once, at the end */
        spread(500, 300, 200);
        spread(500, 300, 233);                               /* one step */
        for (int i = 0; i < 20; i++) {
            /* 1.40 and 1.58 steps: either side of the next half step */
            spread(500, 300, i % 2 == 0 ? 252 : 260);
        }
        assertEquals(Arrays.asList("zoom 1"), only("zoom"));
        end();                                               /* at 1.58: rounds to two */
        assertEquals(Arrays.asList("zoom 1", "zoom 1"), only("zoom"));
    }

    @Test
    public void aPinchUnderTenPercentDoesNothing() {
        spread(500, 300, 200);
        spread(500, 300, 218);        /* x1.09: not yet a zoom */
        end();
        assertEquals(0, only("zoom").size());
    }

    @Test
    public void aZoomDoesNotScroll() {
        stays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Move.STEPS);
        spread(500, 300, 200);
        spread(500, 300, 260);        /* a zoom first */
        spread(500, 500, 300);        /* then the fingers wander 200 px down */
        end();
        assertEquals(0, only("wheel").size());
        assertEquals(2, zoomTotal());
    }

    @Test
    public void aViolentPinchIsCapped() {
        spread(500, 300, 8);
        spread(500, 300, 4000);       /* x500: 37.5 steps of 18 % */
        end();
        assertEquals(TwoFingerGesture.MAX_ZOOM_STEPS, zoomTotal());
    }

    @Test
    public void endingWithoutAGestureDoesNothing() {
        end();
        pair(500, 300);
        end();
        assertTrue(log.isEmpty());
    }

    @Test
    public void zoomLinesAreTheDllsFormat() {
        assertEquals("Z 3", PenWire.zoomLine(3));
        assertEquals("Z -2", PenWire.zoomLine(-2));
        assertEquals(null, PenWire.zoomLine(0));          /* the DLL refuses 0 */
        assertEquals("Z 64", PenWire.zoomLine(500));      /* and more than 64 */
        assertEquals("Z -64", PenWire.zoomLine(-500));
    }
    /* ---- rotate ---- */

    /** two fingers 200 px apart around (cx, cy), the line between them at `deg` */
    private void turn(float cx, float cy, double deg) {
        double a = Math.toRadians(deg);
        float dx = (float) (100 * Math.cos(a)), dy = (float) (100 * Math.sin(a));
        now += 10;
        g.move(cx - dx, cy - dy, cx + dx, cy + dy);
    }

    /** the angle of the last drag point around (cx, cy), degrees */
    private double dragAngle(float cx, float cy) {
        List<String> d = only("rotdrag");
        String[] p = d.get(d.size() - 1).split(" ");
        return Math.toDegrees(Math.atan2(Integer.parseInt(p[2]) - cy, Integer.parseInt(p[1]) - cx));
    }

    @Test
    public void turningClockwiseDragsTheCursorClockwise() {
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        /* starts on the first finger's side: left of the centre, 180 deg */
        assertEquals("rotbegin 350 300", only("rotbegin").get(0));
        end();
        assertEquals("as far as the fingers", -135, dragAngle(500, 300), 1.5);
        assertEquals(Arrays.asList("rotend"), only("rotend"));
        assertTrue(only("zoom").isEmpty());
        assertTrue(only("wheel").isEmpty());
    }

    @Test
    public void turningCounterClockwiseDragsTheOtherWay() {
        for (int d = 0; d >= -30; d -= 3) turn(500, 300, d);
        end();
        assertEquals(150, dragAngle(500, 300), 1.5);
    }

    @Test
    public void turningAcrossTheHalfTurnDoesNotJump() {
        for (int d = 170; d <= 200; d += 3) turn(500, 300, d);
        end();
        /* started at 170 (first finger at -10), turned 30 */
        assertEquals(20, dragAngle(500, 300), 1.5);
    }

    @Test
    public void aRotationIsEndedOnce() {
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        end();
        end();
        assertEquals(1, only("rotend").size());
        assertEquals(1, only("rotbegin").size());
    }

    @Test
    public void aPinchIsNotARotation() {
        for (float sp = 200; sp <= 400; sp += 10) spread(500, 300, sp);
        end();
        assertTrue(only("rot").isEmpty());
        assertTrue(zoomTotal() > 0);
    }

    @Test
    public void aScrollIsNotARotation() {
        for (float y = 300; y <= 600; y += 10) pair(500, y);
        end();
        assertTrue(only("rot").isEmpty());
    }
    @Test
    public void fingersInSwappedOrderAreNotATurn() {
        for (float y = 300; y <= 600; y += 10) {
            if (((int) y / 10) % 2 == 0) g.move(400, y, 600, y);
            else g.move(600, y, 400, y);
        }
        end();
        assertTrue(only("rot").isEmpty());
        assertTrue(!only("wheel").isEmpty());
    }
    /* ---- the canvas in SAI's hand (TwoFingerWays.Move.HAND) ---- */

    @Test
    public void withTheSwitchOnTheCanvasIsDraggedAndNotScrolled() {
        move(TwoFingerWays.Move.HAND);
        pair(500, 300);
        pair(500, 320);               /* 20 px: not decided, so nothing is pressed */
        assertTrue(log.isEmpty());
        pair(504, 340);
        pair(507, 351);
        assertEquals("where the fingers began, so that the canvas does not jump", "panbegin 500 300", log.get(0));
        for (int i = 0; i < 20; i++) pair(507, 351);
        assertEquals("and soon it is with the fingers", "pandrag 507 351", log.get(log.size() - 1));
        int said = log.size();
        pair(507, 351);               /* resting fingers say nothing new */
        assertEquals(said, log.size());
        end();
        assertEquals("panend", log.get(log.size() - 1));
        int last = 300;
        for (String s : only("pandrag")) {
            int y = Integer.parseInt(s.split(" ")[2]);
            assertTrue("steadily, never back: " + log, y >= last && y - last <= 15);
            last = y;
        }
        end();
        assertEquals("let go once", 1, only("panend").size());
    }

    @Test
    public void aPalmLetsTheCanvasGo() {
        move(TwoFingerWays.Move.HAND);
        pair(500, 300);
        pair(500, 360);
        g.cancel();
        assertEquals("panend", log.get(log.size() - 1));
        g.cancel();
        assertEquals(1, only("panend").size());
    }

    @Test
    public void theSwitchChangesNoZoomAndNoTurn() {
        move(TwoFingerWays.Move.HAND);
        spread(500, 300, 200);
        spread(500, 300, 400);
        end();
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        end();
        assertTrue(only("pan").isEmpty());
        assertEquals(4, zoomTotal());
        assertEquals(1, only("rotend").size());
    }

    @Test
    public void theSwitchTurnedInTheMiddleOfAScrollWaitsForTheNext() {
        boolean[] on = {true};
        g.setWays(() -> ways(TwoFingerWays.Zoom.NEW, on[0] ? TwoFingerWays.Move.HAND : TwoFingerWays.Move.STEPS, TwoFingerWays.Turn.FOLLOW));
        pair(500, 300);
        pair(500, 360);
        on[0] = false;
        pair(500, 460);
        end();
        assertEquals("panend", log.get(log.size() - 1));
        assertTrue(only("wheel").isEmpty());
        log.clear();
        pair(500, 300);
        pair(500, 420);
        end();
        assertTrue(only("pan").isEmpty());
        assertEquals(Arrays.asList("wheel 4"), only("wheel"));
    }

    @Test
    public void anErrorWhileLettingGoIsNotRepeated() {
        int[] ends = {0};
        TwoFingerGesture t = new TwoFingerGesture(new TwoFingerGesture.Sink() {
            public void moveCursor(int x, int y) {}
            public void wheel(int button) {}
            public void finer(int button) {}
            public void arrow(int button) {}
            public void zoom(int steps) {}
            public void rotateBegin(int x, int y) {}
            public void rotateDrag(int x, int y) {}
            public void rotateEnd() {}
            public void panBegin(int x, int y) {}
            public void panDrag(int x, int y) {}
            public void panEnd() { ends[0]++; throw new IllegalStateException("made up"); }
        });
        t.setWays(() -> ways(TwoFingerWays.Zoom.NEW, TwoFingerWays.Move.HAND, TwoFingerWays.Turn.FOLLOW));
        t.move(400, 300, 600, 300);
        t.move(400, 360, 600, 360);
        try {
            t.end();
        }
        catch (IllegalStateException expected) {
        }
        t.cancel();
        assertEquals(1, ends[0]);
    }

    /* ---- cancel (a palm) ---- */

    @Test
    public void cancelSendsNoOwedZoom() {
        spread(500, 300, 400);
        spread(500, 300, 438);   /* a zoom (38 px), 0.55 of a step: owed only at the end */
        assertTrue(only("zoom").isEmpty());
        g.cancel();
        assertTrue(only("zoom").isEmpty());
        assertTrue(!g.isActive());
    }

    @Test
    public void endWouldHaveSentTheOwedStep() {
        spread(500, 300, 400);
        spread(500, 300, 438);
        end();
        assertEquals(1, zoomTotal());
    }

    @Test
    public void theSecondRotationStartsItsOwnDrag() {
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        end();
        log.clear();
        /* it begins where the fingers are now, and not where the last drag ended */
        for (int d = 27; d <= 60; d += 3) turn(500, 300, d);
        end();
        assertEquals(1, only("rotbegin").size());
        assertEquals("33 degrees on from 27", 60 - 180, dragAngle(500, 300), 1.5);
    }

    @Test
    public void cancelLetsGoOfARotateDrag() {
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        g.cancel();
        assertEquals(1, only("rotend").size());
        g.end();
        assertEquals(1, only("rotend").size());
    }

    @Test
    public void aNotchMovesTheCanvasAsTheWheelButtonDidInWine() {
        /* Wine: button 4 = up (+120), 5 = down, 6 = left (-120 sideways), 7 = right */
        assertEquals(Arrays.toString(new int[] {0, 120}), Arrays.toString(TwoFingerGesture.notchMove(TwoFingerGesture.WHEEL_UP)));
        assertEquals(Arrays.toString(new int[] {0, -120}), Arrays.toString(TwoFingerGesture.notchMove(TwoFingerGesture.WHEEL_DOWN)));
        assertEquals(Arrays.toString(new int[] {-120, 0}), Arrays.toString(TwoFingerGesture.notchMove(TwoFingerGesture.WHEEL_LEFT)));
        assertEquals(Arrays.toString(new int[] {120, 0}), Arrays.toString(TwoFingerGesture.notchMove(TwoFingerGesture.WHEEL_RIGHT)));
        assertEquals(Arrays.toString(new int[] {0, 0}), Arrays.toString(TwoFingerGesture.notchMove(1)));
    }

    @Test
    public void theWatchHearsBeginDecideAndEnd() {
        List<String> w = new ArrayList<>();
        g.setWatch(new TwoFingerGesture.Watch() {
            public void begun() { w.add("begun"); }
            public void decided(String mode, float spread, float travel, float arc) { w.add(mode); }
            public void ended(boolean cancelled) { w.add(cancelled ? "cancelled" : "ended"); }
        });
        spread(500, 300, 200);
        spread(500, 300, 300);
        end();
        end();                        /* nothing under way: not told twice */
        spread(500, 300, 200);
        pair(500, 400);
        g.cancel();
        assertEquals(java.util.Arrays.asList("begun", "zoom", "ended", "begun", "scroll", "cancelled"), w);
    }

    /* ---- the other ways (TwoFingerWays) ---- */

    @Test
    public void zoomWhenTheFingersLiftGoesOnceAndNotForAPalm() {
        zoom(TwoFingerWays.Zoom.LIFT);
        for (int d = 200; d <= 400; d += 10) spread(500, 300, d);
        assertTrue(only("zoom").isEmpty());
        end();
        assertEquals(Arrays.asList("cursor 500 300", "zoom 4"), log);
        log.clear();
        spread(500, 300, 200);
        spread(500, 300, 400);
        g.cancel();
        assertTrue(log.isEmpty());
    }

    @Test
    public void whatIsOffDoesNothingAndDecidesNothing() {
        zoom(TwoFingerWays.Zoom.OFF);
        spread(500, 300, 200);
        spread(500, 300, 400);
        spread(500, 420, 400);
        end();
        assertTrue(only("zoom").isEmpty());
        assertEquals("they still scroll", 1, only("wheel").size());
        log.clear();
        move(TwoFingerWays.Move.OFF);
        pair(500, 300);
        pair(500, 600);
        end();
        assertTrue(log.isEmpty());
        turnWay(TwoFingerWays.Turn.OFF);
        for (int d = 0; d <= 60; d += 3) turn(500, 300, d);
        end();
        assertTrue(only("rot").isEmpty());
        g.setWays(() -> ways(TwoFingerWays.Zoom.OFF, TwoFingerWays.Move.OFF, TwoFingerWays.Turn.OFF));
        log.clear();
        spread(500, 300, 200);
        spread(700, 600, 500);
        end();
        assertTrue(log.isEmpty());
    }

    @Test
    public void speedsMakeMoreOrLessOfTheSameFingers() {
        g.setWays(() -> new TwoFingerWays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Speed.X2,
            TwoFingerWays.Move.STEPS, TwoFingerWays.Speed.X05, TwoFingerWays.Turn.FOLLOW));
        spread(500, 300, 200);
        spread(500, 300, 400);
        end();
        assertEquals("4.19 steps, twice", 8, zoomTotal());
        pair(500, 300);
        pair(500, 505);
        end();
        assertEquals("half of two notches", 1, only("wheel").size());
    }

    @Test
    public void smallerStepsAndArrowKeysGoAsFarAsNotches() {
        for (TwoFingerWays.Move m : new TwoFingerWays.Move[] {TwoFingerWays.Move.FINE, TwoFingerWays.Move.KEYS}) {
            log.clear();
            move(m);
            pair(500, 300);
            for (int y = 310; y <= 1010; y += 10) pair(500, y);   /* 710 px: 7 notches, 12 keys */
            end();
            assertEquals(12, only(m == TwoFingerWays.Move.FINE ? "finer 4" : "arrow 4").size());
            assertTrue(only("wheel").isEmpty());
        }
        assertEquals("one key press of our DLL each", 70, TwoFingerGesture.keyMove(TwoFingerGesture.WHEEL_UP)[1]);
        assertEquals(-70, TwoFingerGesture.keyMove(TwoFingerGesture.WHEEL_LEFT)[0]);
    }

    @Test
    public void theHandInHopsMovesSeldomButArrives() {
        move(TwoFingerWays.Move.HOPS);
        pair(500, 300);
        for (int y = 310; y <= 450; y += 10) pair(500, y);
        end();
        assertEquals(Arrays.asList("panbegin 500 300", "pandrag 500 360", "pandrag 500 420", "pandrag 500 450", "panend"), log);
    }

    @Test
    public void theHandWhenTheFingersLiftMovesOnce() {
        move(TwoFingerWays.Move.LIFT);
        pair(500, 300);
        for (int y = 310; y <= 450; y += 10) pair(500, y);
        assertEquals(Arrays.asList("panbegin 500 300"), log);
        end();
        assertEquals(Arrays.asList("panbegin 500 300", "pandrag 500 450", "panend"), log);
        log.clear();
        pair(500, 300);
        pair(500, 400);
        g.cancel();
        assertEquals("a palm moves nothing", Arrays.asList("panbegin 500 300", "panend"), log);
    }

    /** The angle SAI's rotation was dragged by, in degrees. */
    private long dragged() {
        String[] a = only("rotbegin").get(0).split(" ");
        List<String> drags = only("rotdrag");
        String[] b = drags.get(drags.size() - 1).split(" ");
        double d = Math.toDegrees(Math.atan2(Integer.parseInt(b[2]) - 300, Integer.parseInt(b[1]) - 500)
            - Math.atan2(Integer.parseInt(a[2]) - 300, Integer.parseInt(a[1]) - 500));
        return Math.round((d + 540) % 360 - 180);
    }

    @Test
    public void turningInSteps() {
        int[][] want = {{15, 45, 3}, {45, 45, 1}, {90, 90, 1}};
        TwoFingerWays.Turn[] all = {TwoFingerWays.Turn.STEPS_15, TwoFingerWays.Turn.STEPS_45, TwoFingerWays.Turn.STEPS_90};
        for (int i = 0; i < all.length; i++) {
            log.clear();
            turnWay(all[i]);
            for (int d = 0; d <= want[i][1] - want[i][0] / 5; d++) turn(500, 300, d);
            end();
            assertEquals(all[i].id(), want[i][1], dragged(), 1);
            assertEquals(all[i].id(), want[i][2], only("rotdrag").size());
            assertEquals("rotend", log.get(log.size() - 1));
        }
    }

    @Test
    public void turningWhenTheFingersLift() {
        turnWay(TwoFingerWays.Turn.LIFT);
        for (int d = 0; d <= 45; d += 3) turn(500, 300, d);
        assertTrue(only("rotdrag").isEmpty());
        end();
        assertEquals(45, dragged(), 1);
        assertEquals(1, only("rotdrag").size());
    }

    @Test
    public void onlyAClearTurnTurnsAndFromThereOn() {
        turnWay(TwoFingerWays.Turn.CLEAR);
        for (int d = 0; d <= 30; d++) turn(500, 300, d);   /* a 52 px arc */
        assertTrue(only("rot").isEmpty());
        for (int d = 31; d <= 60; d++) turn(500, 300, d);
        end();
        assertEquals("decided at 35 degrees", 25, dragged(), 2);
    }

    /* ---- a move that becomes a zoom (TwoFingerWays.Change) ---- */

    private void change(TwoFingerWays.Move m, TwoFingerWays.Change c) {
        g.setWays(() -> new TwoFingerWays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Speed.X1, m, TwoFingerWays.Speed.X1,
            TwoFingerWays.Turn.FOLLOW, c, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT));
    }

    /** a move that has moved the canvas, then clearly a pinch */
    private void moveThenPinch() {
        spread(500, 300, 200);
        spread(500, 410, 210);
        spread(500, 415, 330);
        spread(500, 415, 400);
        end();
    }

    @Test
    public void aMoveStaysAMoveIfChosen() {
        change(TwoFingerWays.Move.STEPS, TwoFingerWays.Change.STAY);
        moveThenPinch();
        assertEquals(0, zoomTotal());
    }

    @Test
    public void aMoveBecomesAZoomIfChosen() {
        change(TwoFingerWays.Move.STEPS, TwoFingerWays.Change.TO_ZOOM);
        moveThenPinch();
        assertEquals("all of the pinch, 200 to 400 px", 4, zoomTotal());
        assertEquals("where the fingers are", Arrays.asList("cursor 500 410", "cursor 500 415"), only("cursor"));
    }

    @Test
    public void saisHandLetsGoBeforeTheZoom() {
        change(TwoFingerWays.Move.HAND, TwoFingerWays.Change.TO_ZOOM);
        moveThenPinch();
        assertEquals(1, only("panend").size());
        assertTrue(log.indexOf("panend") < log.indexOf(only("zoom").get(0)));
        assertEquals(4, zoomTotal());
    }

    @Test
    public void aLongMoveWithSomeDriftStaysAMove() {
        change(TwoFingerWays.Move.STEPS, TwoFingerWays.Change.TO_ZOOM);
        spread(500, 300, 200);
        for (int i = 1; i <= 10; i++) spread(500, 300 + 30 * i, 200 + 8 * i);
        end();
        assertEquals(0, zoomTotal());
    }

    /* ---- what the fingers do most (decide) ---- */

    private static TwoFingerWays starts(int zoom, int move, int turn, int wait) {
        return new TwoFingerWays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Speed.X1, TwoFingerWays.Move.STEPS, TwoFingerWays.Speed.X1,
            TwoFingerWays.Turn.FOLLOW, TwoFingerWays.Change.STAY, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT, zoom, move, turn, wait, TwoFingerWays.Feel.NEW);
    }

    private static TwoFingerGesture.Mode decide(TwoFingerWays w, float spread, float travel, float arc) {
        return TwoFingerGesture.decide(new TwoFingerGesture.Shares().of(w, spread, travel, arc, 1), w, false);
    }

    private static final TwoFingerWays STANDARD = TwoFingerWays.STANDARD;
    private static final TwoFingerGesture.Mode NONE = TwoFingerGesture.Mode.NONE, SCROLL = TwoFingerGesture.Mode.SCROLL,
        ZOOM = TwoFingerGesture.Mode.ZOOM, ROTATE = TwoFingerGesture.Mode.ROTATE;

    /** two fingers `spread` apart around (cx, cy), the line between them at `deg` */
    private void hand(double cx, double cy, double spread, double deg) {
        double a = Math.toRadians(deg), dx = spread / 2 * Math.cos(a), dy = spread / 2 * Math.sin(a);
        now += 10;
        g.move((float) (cx - dx), (float) (cy - dy), (float) (cx + dx), (float) (cy + dy));
    }

    @Test
    public void theGesturesOfTheReportsAreWhatTheyWere() {
        /* spread, travel and arc when these were decided, from the pinch logs in issues #15, #16
         * and #18 (three tablets): three pinches and a move, as untidy as real hands are */
        for (float[] p : new float[][] {{32, 22, 14}, {30, 24, 11}, {31, 27, 0}})
            assertSame(Arrays.toString(p), ZOOM, decide(STANDARD, p[0], p[1], p[2]));
        assertSame(SCROLL, decide(STANDARD, 18, 31, 2));
    }

    @Test
    public void anUntidyTurnIsATurn() {
        /* the hand opens while it turns: 2 px apart for every degree. Up to 0.7.8 that was a zoom,
         * as the fingers were 30 px further apart before one of them had gone 30 px around */
        for (int d = 0; d <= 30; d++) hand(500, 300, 200 + 2 * d, d);
        end();
        assertTrue(only("zoom").isEmpty());
        assertEquals(1, only("rotbegin").size());
        assertEquals("as far as the fingers", 30, dragged(), 1.5);
    }

    @Test
    public void aTurnFromTheWristIsATurn() {
        /* around a point beyond the thumb: the middle goes further than a fingertip turns, which
         * up to 0.7.8 was a move, however far they turned */
        for (int d = 0; d <= 30; d++) hand(380 + 120 * Math.cos(Math.toRadians(d)), 300 + 120 * Math.sin(Math.toRadians(d)), 200, d);
        end();
        assertTrue(only("wheel").isEmpty());
        assertEquals("as far as the fingers", 30, dragged(), 1.5);
    }

    @Test
    public void thePercentagesShiftWhatStarts() {
        /* 30 px apart and 22 around: too close to tell in the standard */
        assertSame(NONE, decide(STANDARD, 30, 5, 22));
        assertSame(ROTATE, decide(starts(100, 100, 130, 100), 30, 5, 22));
        assertSame(ROTATE, decide(starts(70, 100, 100, 100), 30, 5, 22));
        assertSame(ZOOM, decide(starts(100, 100, 70, 100), 30, 5, 22));
        assertSame(ZOOM, decide(starts(150, 100, 100, 100), 30, 5, 22));
        /* 28 px apart and 34 along */
        assertSame(NONE, decide(STANDARD, 28, 34, 0));
        assertSame(SCROLL, decide(starts(100, 130, 100, 100), 28, 34, 0));
        assertSame(ZOOM, decide(starts(100, 70, 100, 100), 28, 34, 0));
    }

    @Test
    public void onlyTheDifferencesCount() {
        Random r = new Random(1);
        for (int i = 0; i < 2000; i++) {
            float spread = r.nextFloat() * 120, travel = r.nextFloat() * 120, arc = r.nextFloat() * 80;
            for (int p : new int[] {TwoFingerWays.EASE_MIN, 50, 200, TwoFingerWays.EASE_MAX})
                assertSame(spread + " " + travel + " " + arc + " at " + p,
                    decide(STANDARD, spread, travel, arc), decide(starts(p, p, p, 100), spread, travel, arc));
        }
    }

    @Test
    public void aHighPercentageStartsNothingAsTheFingersLand() {
        TwoFingerWays most = starts(TwoFingerWays.EASE_MAX, TwoFingerWays.EASE_MAX, TwoFingerWays.EASE_MAX, 100);
        assertSame(NONE, decide(most, 20, 10, 10));
        assertSame(NONE, decide(starts(100, 100, TwoFingerWays.EASE_MAX, 100), 5, 5, 19));
    }

    @Test
    public void howLongItIsWatched() {
        assertSame(NONE, decide(starts(100, 100, 100, 200), 59, 0, 0));
        assertSame(ZOOM, decide(starts(100, 100, 100, 200), 61, 0, 0));
        /* not clear: up to three times as far */
        assertSame(NONE, decide(STANDARD, 89, 89, 0));
        assertSame(ZOOM, decide(STANDARD, 91, 91, 0));
        assertSame(NONE, decide(starts(100, 100, 100, 200), 179, 179, 0));
        assertSame(ZOOM, decide(starts(100, 100, 100, 200), 181, 181, 0));
        /* the shortest still lets two fingers tap: each may go as far as Tap.SHORT, apart or along */
        TwoFingerWays shortest = starts(100, 100, 100, TwoFingerWays.WAIT_MIN);
        float tap = TwoFingerWays.Tap.SHORT.maxTravel(1);
        assertSame(NONE, decide(shortest, 2 * tap, 0, 0));
        assertSame(NONE, decide(shortest, 0, tap, 0));
        assertSame(NONE, decide(shortest, 0, 0, tap));
        assertSame(ZOOM, decide(shortest, 22, 0, 0));
    }

    @Test
    public void aWrongStartIsPutRightBeforeAnyoneSeesIt() {
        /* the hand opens first, 32 px of 400: a zoom, but no step of it yet. Then it turns */
        hand(500, 300, 400, 0);
        hand(500, 300, 432, 0);
        for (int d = 1; d <= 30; d++) hand(500, 300, 432, d);
        end();
        assertTrue(only("zoom").isEmpty());
        assertEquals("as far as the fingers", 30, dragged(), 1.5);
        log.clear();
        /* the hand sinks first, 31 px: a move, but no notch of it yet. Then it pinches */
        spread(500, 300, 200);
        spread(500, 331, 210);
        spread(500, 335, 300);
        spread(500, 335, 400);
        end();
        assertTrue(only("wheel").isEmpty());
        assertEquals(4, zoomTotal());
    }

    @Test
    public void whatSaiWasToldStaysIfChosen() {
        stays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Move.STEPS);
        /* it has zoomed: fingers that turn after that do not turn the canvas */
        hand(500, 300, 200, 0);
        hand(500, 300, 240, 0);
        for (int d = 1; d <= 60; d++) hand(500, 300, 240, d);
        end();
        assertEquals(1, zoomTotal());
        assertTrue(only("rot").isEmpty());
        log.clear();
        /* SAI's hand holds the canvas from the start: it is not let go for a turn */
        stays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Move.HAND);
        hand(500, 300, 200, 0);
        hand(500, 331, 200, 0);
        for (int d = 1; d <= 60; d++) hand(500, 331, 200, d);
        end();
        assertEquals(1, only("panbegin").size());
        assertTrue(only("rot").isEmpty());
        log.clear();
        /* and a turn stays a turn */
        for (int d = 0; d <= 20; d++) hand(500, 300, 200, d);
        for (int sp = 200; sp <= 400; sp += 10) hand(500, 300, sp, 20);
        end();
        assertEquals(1, only("rotbegin").size());
        assertTrue(only("zoom").isEmpty());
    }

    @Test
    public void aZoomThatWaitsForTheLiftStaysOne() {
        stays(TwoFingerWays.Zoom.LIFT, TwoFingerWays.Move.STEPS);
        spread(500, 300, 200);
        spread(500, 300, 260);        /* 1.6 steps, for when the fingers lift */
        spread(500, 600, 260);        /* and then the hand wanders */
        end();
        assertTrue(only("wheel").isEmpty());
        assertEquals(2, zoomTotal());
    }

    /** Fingers that wander at random, every way and percentage: SAI is told one of the three in
     *  a gesture and never a second one, and whatever was pressed is let go. */
    @Test
    public void oneGestureIsOneThingWhateverTheFingersDo() {
        Random r = new Random(5);
        int[] seen = new int[3];
        for (int i = 0; i < 6000; i++) {
            TwoFingerWays w = new TwoFingerWays(any(r, TwoFingerWays.Zoom.values()), any(r, TwoFingerWays.Speed.values()),
                any(r, TwoFingerWays.Move.values()), any(r, TwoFingerWays.Speed.values()), any(r, TwoFingerWays.Turn.values()),
                TwoFingerWays.Change.STAY, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT,
                20 + 10 * r.nextInt(29), 20 + 10 * r.nextInt(29), 20 + 10 * r.nextInt(29), 70 + 10 * r.nextInt(24), TwoFingerWays.Feel.NEW);
            g.setWays(() -> w);
            log.clear();
            double x = 500, y = 300, apart = 100 + r.nextInt(700), deg = r.nextInt(360);
            double vx = 0, vy = 0, va = 0, vd = 0;
            for (int e = 0; e < 40; e++) {
                if (e % 8 == 0) {
                    vx = 8 * r.nextGaussian() * r.nextInt(2);
                    vy = 8 * r.nextGaussian() * r.nextInt(2);
                    va = 12 * r.nextGaussian() * r.nextInt(2);
                    vd = 2.5 * r.nextGaussian() * r.nextInt(2);
                }
                hand(x += vx, y += vy, apart = Math.max(20, apart + va), deg += vd);
            }
            if (r.nextInt(4) == 0) g.cancel();
            else end();
            String said = w.zoomWords() + " | " + w.moveWords() + " | " + w.turnWords() + " | " + log;
            boolean zoomed = !only("zoom").isEmpty(), turned = !only("rot").isEmpty();
            boolean moved = !only("pan").isEmpty() || !only("wheel").isEmpty() || !only("finer").isEmpty() || !only("arrow").isEmpty();
            assertTrue(said, (zoomed ? 1 : 0) + (turned ? 1 : 0) + (moved ? 1 : 0) <= 1);
            assertEquals(said, only("rotbegin").size(), only("rotend").size());
            assertEquals(said, only("panbegin").size(), only("panend").size());
            assertTrue(said, only("rotbegin").size() <= 1 && only("panbegin").size() <= 1);
            if (turned || !only("pan").isEmpty()) assertTrue(said, log.get(log.size() - 1).endsWith("end"));
            assertFalse(said, zoomed && w.zoom == TwoFingerWays.Zoom.OFF || moved && w.move == TwoFingerWays.Move.OFF
                || turned && w.turn == TwoFingerWays.Turn.OFF);
            if (zoomed) seen[0]++;
            if (moved) seen[1]++;
            if (turned) seen[2]++;
        }
        for (int n : seen) assertTrue("each of the three came up often: " + Arrays.toString(seen), n > 300);
    }

    private static <T> T any(Random r, T[] all) {
        return all[r.nextInt(all.length)];
    }

    @Test
    public void aGestureIsUnderWayBeforeItIsClearWhich() {
        /* for the other hand that comes to rest on the glass meanwhile (RestingHand) */
        spread(500, 300, 200);
        spread(500, 320, 220);
        assertFalse("they hardly moved", g.isUnderWay());
        spread(500, 342, 242);
        assertTrue(log.isEmpty());
        assertTrue(g.isUnderWay());
        end();
        assertFalse(g.isUnderWay());
        spread(500, 300, 200);
        assertFalse("the next one begins", g.isUnderWay());
    }

    @Test
    public void whatIsNotClearIsSettledWhenTheFingersLift() {
        spread(500, 300, 200);
        spread(500, 342, 242);        /* as far down as apart */
        assertTrue("watched a little longer", log.isEmpty());
        end();
        assertEquals("then it is what was ahead", Arrays.asList("cursor 500 300", "zoom 1"), log);
        log.clear();
        spread(500, 300, 200);
        spread(500, 342, 242);
        g.cancel();
        assertTrue("not for a palm", log.isEmpty());
        spread(500, 300, 200);
        spread(500, 320, 220);
        end();
        assertTrue("nor for fingers that hardly moved", log.isEmpty());
    }

    @Test
    public void theZoomSpeedInPercent() {
        int[] want = {39, 25, 18, 12, 9, 6};
        TwoFingerWays.Speed[] all = TwoFingerWays.Speed.values();
        assertEquals(want.length, all.length);
        for (int i = 0; i < want.length; i++) assertEquals(all[i].id(), want[i], TwoFingerGesture.percentPerStep(all[i]));
    }
}

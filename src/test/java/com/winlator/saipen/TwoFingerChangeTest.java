package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

/**
 * Gestures that change from one thing to another while the fingers are down (TwoFingerWays.Change.ANY),
 * against a stand-in for SAI that is as strict as SAI (seen with SAI under Wine on a Mac, 2026-12-31):
 * it turns the canvas around the middle of its window, by as much as the cursor goes around that; it takes
 * no zoom and no key while a drag is held; and it needs time for a zoom. What it would lose or mix up fails.
 */
public class TwoFingerChangeTest {
    private static final int LEFT = 600, TOP = 100, WIDTH = 1300, HEIGHT = 1000;

    private final class Sai implements TwoFingerGesture.Sink {
        double angle, last;
        int steps, keysX, keysY, leftX, leftY, handX, handY, x, y, drags;
        long keyAt = -10_000, busyUntil = -1, drawMs = 60;
        boolean rotating, panning, afterDrag, answers = true;
        /** when the answer to askView comes, -1: none is due */
        long answerAt = -1, answerMs = 6;
        final StringBuilder log = new StringBuilder();

        private void say(String s) { log.append(now).append(' ').append(s).append('\n'); }
        private void free(String what) { assertFalse(what + " while a drag is held:\n" + log, rotating || panning); }
        private void ready(String what) {
            say(what);
            free(what);
            assertFalse(what + " while SAI zooms:\n" + log, zooming());
            assertTrue(what + " before the notches are through:\n" + log, afterDrag || now - keyAt >= 50);
            drags++;
        }
        private void units(int dx, int dy) {
            if (now - keyAt > 250) leftX = leftY = 0;
            keyAt = now;
            leftX += dx;
            leftY += dy;
            keysX += leftX / 70;
            keysY += leftY / 70;
            leftX %= 70;
            leftY %= 70;
        }
        /** a line to the DLL: it would overtake the end of a drag */
        private void line(String what) {
            say(what);
            free(what);
            assertFalse(what + " as a line after a drag:\n" + log, afterDrag);
        }
        private double at(int px, int py) { return Math.atan2(py - (TOP + HEIGHT / 2.0), px - (LEFT + WIDTH / 2.0)); }

        public void moveCursor(int cx, int cy) { say("cursor " + cx + " " + cy); free("the cursor"); }
        public void wheel(int b) { line("wheel " + b); int[] d = TwoFingerGesture.notchMove(b); units(d[0], d[1]); }
        public void finer(int b) { line("finer " + b); int[] d = TwoFingerGesture.keyMove(b); units(d[0], d[1]); }
        public void shift(int dx, int dy) { line("shift " + dx + " " + dy); units(dx, dy); }
        public void arrow(int b) {
            say("arrow " + b);
            free("an arrow key");
            int[] d = TwoFingerGesture.keyMove(b);
            keysX += d[0] / 70;
            keysY += d[1] / 70;
        }
        public void zoom(int n) {
            say("zoom " + n + " " + g.zoomBy());
            free("a zoom");
            if (afterDrag) assertEquals("in line behind the drag:\n" + log, TwoFingerWays.Zoom.WHEEL, g.zoomBy());
            steps += n;
            busyUntil = Math.max(now, busyUntil) + drawMs;
        }
        public void rotateBegin(int px, int py) { ready("rotbegin " + px + " " + py); rotating = true; inside(px, py); last = at(px, py); }
        public void rotateDrag(int px, int py) {
            assertTrue("no rotation is held:\n" + log, rotating);
            inside(px, py);
            double d = at(px, py) - last;
            angle += Math.atan2(Math.sin(d), Math.cos(d));
            last = at(px, py);
            say("rotdrag " + Math.round(Math.toDegrees(angle)));
        }
        public void rotateEnd() { assertTrue(rotating); rotating = false; afterDrag = true; say("rotend"); }
        public void panBegin(int px, int py) { ready("panbegin " + px + " " + py); panning = true; handX = px; handY = py; }
        public void panDrag(int px, int py) { assertTrue(panning); x += px - handX; y += py - handY; handX = px; handY = py; say("pandrag " + px + " " + py); }
        public void panEnd() { assertTrue(panning); panning = false; afterDrag = true; say("panend"); }
        public boolean zooming() { return now < busyUntil; }
        public boolean askView(int px, int py) { if (answers) answerAt = now + answerMs; return answers; }

        private void inside(int px, int py) {
            if (viewKnown) assertTrue(px + "," + py + " is off the canvas:\n" + log, px >= LEFT && px < LEFT + WIDTH && py >= TOP && py < TOP + HEIGHT);
        }
        double degrees() { return Math.toDegrees(angle); }
    }

    private final Sai sai = new Sai();
    private final TwoFingerGesture g = new TwoFingerGesture(sai);
    private long now = 1000, ticked = 1000;
    private boolean viewKnown;
    private int changes, undone;
    /* the fingers */
    private double x = 1250, y = 600, apart = 500, deg = 20;

    public TwoFingerChangeTest() {
        g.setClock(() -> now);
        g.setWatch(new TwoFingerGesture.Watch() {
            public void begun() { sai.afterDrag = false; }
            public void decided(String mode, float spread, float travel, float arc) { sai.say("decided " + mode); }
            public void changed(boolean takenBack) { changes++; if (takenBack) undone++; sai.say("changed " + takenBack); }
            public void ended(boolean cancelled) { sai.say("ended"); }
        });
        put();
    }

    private void ways(TwoFingerWays.Move m, TwoFingerWays.Change c) {
        g.setWays(() -> new TwoFingerWays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Speed.X1, m, TwoFingerWays.Speed.X1,
            TwoFingerWays.Turn.FOLLOW, c, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT));
    }

    private void put() {
        double a = Math.toRadians(deg), dx = apart / 2 * Math.cos(a), dy = apart / 2 * Math.sin(a);
        g.move((float) (x - dx), (float) (y - dy), (float) (x + dx), (float) (y + dy));
    }

    /** the time goes on: SAI's answer comes, and the app's tick every 20 ms */
    private boolean pass(long ms) {
        boolean more = false;
        for (long end = now + ms; now < end; ) {
            now++;
            if (sai.answerAt >= 0 && now >= sai.answerAt) {
                sai.answerAt = -1;
                viewKnown = true;
                g.view(LEFT, TOP, WIDTH, HEIGHT, true);
            }
            if (now - ticked >= 20) {
                ticked = now;
                more = g.tick();
            }
        }
        return more;
    }

    /** the fingers go on by this much, evenly in so many ms */
    private void go(double dx, double dy, double factor, double turn, long ms) {
        long n = ms / 10;
        for (int i = 0; i < n; i++) {
            pass(10);
            x += dx / n;
            y += dy / n;
            apart *= Math.pow(factor, 1.0 / n);
            deg += turn / n;
            put();
        }
    }

    private void lift() {
        g.end();
        for (int i = 0; g.isActive(); i++) {
            pass(20);
            assertTrue("it comes to an end:\n" + sai.log, i < 50);
        }
        assertFalse("nothing stays held:\n" + sai.log, sai.rotating || sai.panning);
    }

    private void canvas(double degrees, int steps, int keysX, int keysY) {
        assertEquals("turned\n" + sai.log, degrees, sai.degrees(), 1.5);
        assertEquals("zoomed\n" + sai.log, steps, sai.steps);
        assertEquals("moved sideways\n" + sai.log, keysX, sai.keysX);
        assertEquals("moved up\n" + sai.log, keysY, sai.keysY);
    }

    /* ---- a wrong start is taken back ---- */

    @Test
    public void aTurnThatBeganAsAPinch() {
        go(0, 0, 1.2, 2, 100);
        assertEquals("SAI has zoomed", 1, sai.steps);
        go(0, 0, 1, 50, 400);
        lift();
        canvas(52, 0, 0, 0);
        assertEquals(1, undone);
    }

    @Test
    public void aTurnThatBeganAsAMove() {
        go(0, 110, 1, 1, 120);
        assertTrue("SAI has moved", sai.keysY != 0);
        go(0, 0, 1, 50, 400);
        lift();
        canvas(51, 0, 0, 0);
    }

    @Test
    public void aPinchThatBeganAsATurnAndAsAMove() {
        go(0, 0, 1, 9, 100);
        assertTrue("SAI has turned", Math.abs(sai.degrees()) > 1);
        go(0, 0, 2, 0, 400);
        lift();
        canvas(0, 4, 0, 0);
        go(0, 120, 1, 0, 100);
        assertTrue("SAI has moved", sai.keysY != 0);
        go(0, 0, .5, 0, 400);
        lift();
        canvas(0, 0, 0, 0);
        assertEquals(2, undone);
    }

    @Test
    public void aMoveThatBeganAsAPinchAndAsATurn() {
        go(0, 0, 1.13, 0, 100);
        assertEquals(1, sai.steps);
        go(0, 400, 1, 0, 400);
        lift();
        canvas(0, 0, 0, 6);
        go(0, 0, 1, 9, 100);
        go(0, -400, 1, 0, 400);
        lift();
        assertEquals("the turn is back at 0\n" + sai.log, 0, sai.degrees(), 1.5);
        assertEquals(2, undone);
    }

    @Test
    public void saisHandGoesBackToo() {
        ways(TwoFingerWays.Move.HAND, TwoFingerWays.Change.ANY);
        lift();
        go(0, 0, 1, 0, 10);
        go(0, 60, 1, 0, 100);
        assertTrue("it held the canvas", sai.panning);
        go(0, 0, 1, 45, 400);
        lift();
        canvas(45, 0, 0, 0);
        assertEquals(0, sai.x);
        assertEquals(0, sai.y);
    }

    /* ---- what was meant stays, and the next goes on from there ---- */

    @Test
    public void oneThingAndThenAnother() {
        go(0, 0, 2, 0, 400);
        go(0, 0, 1, 60, 500);
        lift();
        canvas(60, 4, 0, 0);
        assertEquals(0, undone);
        go(0, 0, 1, -60, 500);
        go(0, 0, .5, 0, 500);
        lift();
        canvas(0, 0, 0, 0);
        go(0, 0, 1, 40, 400);
        go(0, 420, 1, 0, 500);
        lift();
        assertEquals(40, sai.degrees(), 1.5);
        assertTrue("moved by keys, " + sai.keysY, sai.keysY >= 5 && sai.keysY <= 7);
        assertEquals(0, undone);
    }

    @Test
    public void aMoveAndThenATurnOrAZoom() {
        go(0, 310, 1, 0, 400);
        go(0, 0, 1, 50, 500);
        lift();
        canvas(50, 0, 0, 5);
        go(0, -310, 1, 0, 400);
        go(0, 0, 1.6, 0, 500);
        lift();
        assertEquals(50, sai.degrees(), 1.5);
        assertEquals(3, sai.steps);
        assertEquals(0, undone);
    }

    @Test
    public void threeThingsInOneGesture() {
        go(0, 0, 1.8, 0, 400);
        go(0, 0, 1, 50, 500);
        go(0, 450, 1, 0, 500);
        lift();
        assertEquals(50, sai.degrees(), 1.5);
        assertEquals(4, sai.steps, 1);
        assertTrue("moved too: " + sai.keysY, sai.keysY >= 5);
        assertEquals(2, changes);
        assertEquals(0, undone);
    }

    /* ---- the turn itself ---- */

    @Test
    public void theCanvasTurnsAsFarAsTheFingersWhereverTheyAre() {
        double was = 0;
        for (double[] at : new double[][] {{1250, 600}, {760, 260}, {1740, 300}, {800, 950}, {1700, 940}, {1250, 180}, {500, 600}}) {
            lift();
            x = at[0];
            y = at[1];
            apart = 300;
            put();
            go(0, 0, 1, 45, 400);
            lift();
            assertEquals(at[0] + "," + at[1] + "\n" + sai.log, was += 45, sai.degrees(), 1.5);
        }
    }

    @Test
    public void aTurnDoesNotJumpAsItBegins() {
        double most = 0, last = 0;
        for (int i = 0; i < 60; i++) {
            go(0, 0, 1, 1, 10);
            most = Math.max(most, sai.degrees() - last);
            last = sai.degrees();
        }
        assertTrue("a degree of the fingers is at most " + most, most < 4);
        assertEquals(60, last, 1.5);
    }

    @Test
    public void withNobodyToAskItTurnsAroundTheFingersAsBefore() {
        sai.answers = false;
        lift();
        x = LEFT + WIDTH / 2.0;
        y = TOP + HEIGHT / 2.0;
        put();
        go(0, 0, 1, 45, 400);
        lift();
        assertEquals(45, sai.degrees(), 1.5);
    }

    @Test
    public void anAnswerThatNeverComesHoldsNothingUpForLong() {
        sai.answerMs = 1_000_000;
        lift();
        put();
        go(0, 0, 1, 12, 100);
        assertFalse(sai.rotating);
        go(0, 0, 1, 12, 100);
        assertTrue(sai.log.toString(), sai.rotating);
        lift();
    }

    /* ---- the end ---- */

    @Test
    public void aTurnStillWaitingForSaiIsDoneAfterTheLift() {
        sai.drawMs = 200;
        go(0, 0, 1.2, 0, 60);
        go(0, 0, 1, 40, 100);
        assertFalse(sai.rotating);
        g.end();
        assertTrue("SAI still zooms", g.isFinishing());
        assertFalse(g.isUnderWay());
        lift();
        canvas(40, 0, 0, 0);
    }

    @Test
    public void thePenOrTheNextGestureDropsWhatStillWaits() {
        sai.drawMs = 400;
        go(0, 0, 1.2, 0, 60);
        go(0, 0, 1, 40, 100);
        g.finish();
        assertFalse(g.isActive());
        assertFalse(sai.rotating);
        assertEquals("the wrong start is taken back all the same", 0, sai.steps);
        go(0, 0, 1.2, 0, 60);
        go(0, 0, 1, 40, 100);
        g.end();
        assertTrue(g.isFinishing());
        put();
        assertFalse("the next gesture has begun", g.isFinishing());
        assertTrue(g.isActive());
        lift();
    }

    @Test
    public void aPalmInTheMiddleOfATurnOnItsWayBack() {
        go(0, 0, 1, 9, 100);
        go(0, 0, 2, 0, 150);
        g.cancel();
        assertFalse(sai.rotating);
        assertEquals(0, sai.degrees(), 1.5);
        assertFalse(g.isActive());
    }

    /* ---- what else can be chosen ---- */

    @Test
    public void whoeverWantsItToStayWhatItBeganAsGetsThat() {
        ways(TwoFingerWays.Move.STEPS, TwoFingerWays.Change.STAY);
        lift();
        put();
        go(0, 0, 1.3, 0, 150);
        go(0, 0, 1, 60, 400);
        lift();
        canvas(0, 2, 0, 0);
        ways(TwoFingerWays.Move.STEPS, TwoFingerWays.Change.TO_ZOOM);
        go(0, 0, 1 / 1.3, 0, 150);
        go(0, 0, 1, 60, 400);
        lift();
        assertEquals("only a move becomes a zoom", 0, sai.degrees(), 0);
        assertEquals(0, changes);
    }

    @Test
    public void nothingChangesToWhatIsOff() {
        g.setWays(() -> new TwoFingerWays(TwoFingerWays.Zoom.NEW, TwoFingerWays.Speed.X1, TwoFingerWays.Move.STEPS, TwoFingerWays.Speed.X1, TwoFingerWays.Turn.OFF));
        lift();
        put();
        go(0, 0, 1.5, 0, 200);
        go(0, 0, 1, 90, 500);
        lift();
        assertEquals(0, sai.drags);
        assertEquals(2, sai.steps);
    }

    /** Fingers that wander at random, every way and percentage, a slow or quick SAI, any end: SAI is never
     *  told what it would lose (Sai fails then), and nothing stays held. */
    @Test
    public void neverTwoAtATimeAndNothingStaysHeld() {
        Random r = new Random(9);
        int[] ended = new int[4];
        for (int i = 0; i < 4000; i++) {
            TwoFingerWays w = new TwoFingerWays(any(r, TwoFingerWays.Zoom.values()), any(r, TwoFingerWays.Speed.values()),
                any(r, TwoFingerWays.Move.values()), any(r, TwoFingerWays.Speed.values()), any(r, TwoFingerWays.Turn.values()),
                r.nextInt(5) == 0 ? any(r, TwoFingerWays.Change.values()) : TwoFingerWays.Change.ANY, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT,
                20 + 10 * r.nextInt(29), 20 + 10 * r.nextInt(29), 20 + 10 * r.nextInt(29), 70 + 10 * r.nextInt(24), TwoFingerWays.Feel.NEW);
            g.finish();
            assertFalse(sai.rotating || sai.panning);
            g.setWays(() -> w);
            sai.log.setLength(0);
            sai.drawMs = 20 + r.nextInt(60);
            sai.answers = r.nextInt(5) != 0;
            sai.answerMs = r.nextInt(250);
            /* a drag of the last gesture is over by now, and SAI has caught up */
            pass(1500);
            x = 700 + r.nextInt(1100);
            y = 200 + r.nextInt(800);
            apart = 150 + r.nextInt(600);
            deg = r.nextInt(360);
            put();
            for (int leg = 2 + r.nextInt(4); leg > 0; leg--) {
                go(300 * r.nextGaussian() * r.nextInt(2), 300 * r.nextGaussian() * r.nextInt(2),
                    r.nextInt(2) == 0 ? 1 : Math.max(.5, Math.min(2, 1 + .4 * r.nextGaussian())), 40 * r.nextGaussian() * r.nextInt(2), 60 + 10 * r.nextInt(30));
                apart = Math.max(60, Math.min(1500, apart));
            }
            int how = r.nextInt(4);
            ended[how]++;
            if (how == 0) g.cancel();
            else if (how == 1) g.finish();
            else if (how == 2) lift();
            else {
                g.end();
                pass(r.nextInt(60));
                put();
                g.finish();
            }
            assertFalse(sai.log.toString(), g.isActive() || sai.rotating || sai.panning);
        }
        assertTrue("it did change: " + changes + ", " + undone, undone > 300 && changes - undone > 300);
    }

    private static <T> T any(Random r, T[] all) {
        return all[r.nextInt(all.length)];
    }
}

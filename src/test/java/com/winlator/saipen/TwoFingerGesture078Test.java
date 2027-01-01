package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import java.util.zip.CRC32;

import org.junit.Test;

/** Feel.AS_0_7_8 tells SAI just what 0.7.8 did. */
public class TwoFingerGesture078Test {
    private static final class Log implements TwoFingerGesture.Sink {
        final StringBuilder b = new StringBuilder();
        private void add(String s) { b.append(s).append('\n'); }
        public void moveCursor(int x, int y) { add("cursor " + x + " " + y); }
        public void wheel(int button) { add("wheel " + button); }
        public void finer(int button) { add("finer " + button); }
        public void arrow(int button) { add("arrow " + button); }
        public void zoom(int steps) { add("zoom " + steps); }
        public void rotateBegin(int x, int y) { add("rotbegin " + x + " " + y); }
        public void rotateDrag(int x, int y) { add("rotdrag " + x + " " + y); }
        public void rotateEnd() { add("rotend"); }
        public void panBegin(int x, int y) { add("panbegin " + x + " " + y); }
        public void panDrag(int x, int y) { add("pandrag " + x + " " + y); }
        public void panEnd() { add("panend"); }
    }

    private static <T> T any(Random r, T[] all) {
        return all[r.nextInt(all.length)];
    }

    private static TwoFingerWays ways(Random r) {
        TwoFingerWays.Zoom z = any(r, TwoFingerWays.Zoom.values());
        TwoFingerWays.Speed zs = any(r, TwoFingerWays.Speed.values());
        TwoFingerWays.Move m = any(r, TwoFingerWays.Move.values());
        TwoFingerWays.Speed ms = any(r, TwoFingerWays.Speed.values());
        TwoFingerWays.Turn t = any(r, TwoFingerWays.Turn.values());
        TwoFingerWays.Change c = r.nextBoolean() ? TwoFingerWays.Change.TO_ZOOM : TwoFingerWays.Change.STAY;
        return new TwoFingerWays(z, zs, m, ms, t, c, TwoFingerWays.Hand.IGNORED, TwoFingerWays.Tap.SHORT,
            150, 50, 200, 100, TwoFingerWays.Feel.AS_0_7_8);
    }

    /** 4000 gestures of fingers that wander at random, in every way there is. */
    private static String all() {
        Random r = new Random(78);
        Log log = new Log();
        TwoFingerGesture g = new TwoFingerGesture(log);
        for (int i = 0; i < 4000; i++) {
            TwoFingerWays w = ways(r);
            g.setWays(() -> w);
            double x = 500, y = 300, apart = 100 + r.nextInt(600), deg = r.nextInt(360), vx = 0, vy = 0, va = 0, vd = 0;
            for (int e = 0; e < 32; e++) {
                if (e % 8 == 0) {
                    vx = 8 * r.nextGaussian() * r.nextInt(2);
                    vy = 8 * r.nextGaussian() * r.nextInt(2);
                    va = 12 * r.nextGaussian() * r.nextInt(2);
                    vd = 2.5 * r.nextGaussian() * r.nextInt(2);
                }
                x += vx;
                y += vy;
                apart = Math.max(20, apart + va);
                deg += vd;
                double a = Math.toRadians(deg), dx = apart / 2 * Math.cos(a), dy = apart / 2 * Math.sin(a);
                g.move((float) (x - dx), (float) (y - dy), (float) (x + dx), (float) (y + dy));
            }
            if (r.nextInt(4) == 0) g.cancel();
            else g.end();
        }
        return log.b.toString();
    }

    @Test
    public void saiHearsWhatItHeardFrom078() {
        String said = all();
        CRC32 crc = new CRC32();
        crc.update(said.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        /* the same fingers through the class of the tag v0.7.8, taken 2026-12-31 */
        assertEquals("24991, 4dbeb2ac", said.split("\n").length + ", " + Long.toHexString(crc.getValue()));
    }

    @Test
    public void itIsActiveUntilTheFingersLiftAndNeedsNoTick() {
        Log log = new Log();
        TwoFingerGesture g = new TwoFingerGesture(log);
        TwoFingerWays old = ways(new Random(1));
        g.setWays(() -> old);
        g.move(400, 300, 600, 300);
        assertTrue(g.isActive());
        assertFalse(g.isUnderWay());
        assertFalse(g.tick());
        g.finish();
        assertFalse(g.isActive());
        g.setWays(() -> TwoFingerWays.STANDARD);
        g.move(400, 300, 600, 300);
        for (int i = 0; i <= 60; i++) g.move(400 - i, 300, 600 + i, 300);
        g.end();
        assertTrue("and back to the new one without a restart", log.b.toString().contains("zoom "));
    }
}

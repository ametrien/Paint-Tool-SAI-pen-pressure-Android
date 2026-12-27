package com.winlator.saipen;

/**
 * Two fingers zoom, move and turn the canvas while the other hand rests on the glass.
 *
 * Why: TouchpadView counts every contact, and with three of them none of the gestures
 * ran. Someone who leaves the drawing hand on the glass and pinches with the other saw
 * nothing happen, and a hand put down in the middle of a pinch ended it.
 *
 * With three contacts or more, the two that move are the fingers if all the others stay
 * where they are. A hand that rolls moves all its contacts alike, and so does a
 * three-finger swipe: neither has two that stand out, so nothing happens, as before.
 * Once found, the pair stays the pair until one of the two lifts: a resting hand comes
 * and goes as a string of short touches (PalmFilter.MIN_TAP_MS), and none of them may
 * end the gesture.
 *
 * Can be turned off (TwoFingerWays.Hand). No Android types: the JVM tests drive it.
 */
public final class RestingHand {
    /** Both fingers must have moved this far, X screen pixels. */
    public static final float FINGER_PX = 20f;
    /** ...and at least this many times as far as any other contact. */
    public static final float TIMES_THE_REST = 2f;
    /** Android's own limit is far below this. */
    private static final int MAX = 16;

    private final int[] ids = new int[MAX];
    private final float[] x = new float[MAX], y = new float[MAX], fromX = new float[MAX], fromY = new float[MAX];
    private int count, first = -1, second = -1;
    private boolean leftover;

    /** Nothing is on the glass. */
    public void clear() {
        count = 0;
        first = second = -1;
        leftover = false;
    }

    /**
     * A contact came down. `gestureRuns`: two fingers alone are in the middle of a
     * gesture, which then goes on with them. True: there is a pair, do not end it.
     */
    public boolean down(int id, float px, float py, boolean gestureRuns) {
        leftover = false;
        if (count == 2 && gestureRuns && first < 0) {
            first = ids[0];
            second = ids[1];
        }
        /* how far each has moved counts from the newest contact on */
        for (int i = 0; i < count; i++) {
            fromX[i] = x[i];
            fromY[i] = y[i];
        }
        int at = indexOf(id);
        if (at < 0 && count < MAX) at = count++;
        if (at >= 0) {
            ids[at] = id;
            x[at] = fromX[at] = px;
            y[at] = fromY[at] = py;
        }
        return hasPair();
    }

    public void move(int id, float px, float py) {
        int at = indexOf(id);
        if (at < 0) return;
        x[at] = px;
        y[at] = py;
    }

    /** A contact lifted. True: the pair is still there, do not end its gesture. */
    public boolean up(int id) {
        int at = indexOf(id);
        if (at >= 0) {
            count--;
            ids[at] = ids[count];
            x[at] = x[count];
            y[at] = y[count];
            fromX[at] = fromX[count];
            fromY[at] = fromY[count];
        }
        if (hasPair() && (id == first || id == second)) {
            first = second = -1;
            leftover = true;
        }
        return hasPair();
    }

    /** After all contacts of an event moved: looks for the pair. True: it was found just now. */
    public boolean find() {
        if (hasPair() || leftover || count < 3) return false;
        int a = -1, b = -1;
        float most = -1, next = -1, rest = 0;
        for (int i = 0; i < count; i++) {
            float d = (float) Math.hypot(x[i] - fromX[i], y[i] - fromY[i]);
            if (d > most) {
                rest = Math.max(rest, next);
                b = a;
                next = most;
                a = i;
                most = d;
            }
            else if (d > next) {
                rest = Math.max(rest, next);
                b = i;
                next = d;
            }
            else rest = Math.max(rest, d);
        }
        if (next < FINGER_PX || next < rest * TIMES_THE_REST) return false;
        first = ids[a];
        second = ids[b];
        return true;
    }

    public boolean hasPair() {
        return first >= 0;
    }

    /** One finger of the pair has lifted, and nothing new came down: what is left,
     *  the hand and the other finger, is no gesture of its own. */
    public boolean isLeftover() {
        return leftover;
    }

    /** The pair now: x1, y1, x2, y2. */
    public float[] pair() {
        int a = indexOf(first), b = indexOf(second);
        return new float[] {x[a], y[a], x[b], y[b]};
    }

    /** Where the pair was when its fingers began to move. */
    public float[] pairStart() {
        int a = indexOf(first), b = indexOf(second);
        return new float[] {fromX[a], fromY[a], fromX[b], fromY[b]};
    }

    private int indexOf(int id) {
        for (int i = 0; i < count; i++) if (ids[i] == id) return i;
        return -1;
    }
}

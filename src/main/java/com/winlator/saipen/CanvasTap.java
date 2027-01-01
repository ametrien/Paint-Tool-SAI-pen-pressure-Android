package com.winlator.saipen;

import java.nio.ByteBuffer;

/**
 * One finger's tap: on SAI's canvas or not. A tap is a left click, which is how a
 * finger presses SAI's buttons and menus. On the canvas that click was a dot of the
 * brush's full size, and a hand that brushes the glass after a line taps too: down
 * 41 ms, too short for Android to know it for a palm (seen in the log, Galaxy Tab
 * S6 Lite, 2026-11-29). So on the canvas a tap does nothing, unless the switch
 * Gestures.CANVAS_TAP_PREF is on, and everywhere else it clicks as before.
 *
 * winhandler.exe knows where the canvas is (CANVAS_AT, winhandler/protocol.h). It is
 * asked as the finger lands, so the answer is here when it lifts. One that is not
 * is waited for, WAIT_MS at most: then the tap clicks, so SAI's buttons work
 * whatever happens.
 *
 * Two fingers ask too, with a number of their own: with the answer comes where the inside of
 * the canvas's window is, and SAI turns the canvas around the middle of that (TwoFingerGesture).
 *
 * No Android types: the JVM tests drive it. Main thread only, but for answer().
 */
public final class CanvasTap {
    public static final long WAIT_MS = 150;

    /** The number two fingers ask with (TwoFingerGesture.view); a tap's are over 0. */
    public static final int FOR_TWO_FINGERS = -1;

    /** What to do with the tap. */
    public enum Do { NOTHING, WAIT, CLICK, CANVAS }

    /** The number of the question, so a late answer is not taken for the next tap's. */
    private int id;
    private boolean known, canvas, waiting;

    /** A finger landed, the only one: the number to ask with. */
    public int down() {
        known = waiting = false;
        return ++id;
    }

    /** Nobody to ask: the tap clicks. */
    public void nobody() {
        known = true;
        canvas = false;
    }

    /** It lifted, and it was a tap. WAIT: an answer or timeUp() decides. */
    public Do tapped() {
        waiting = !known;
        return waiting ? Do.WAIT : what();
    }

    /** winhandler.exe's answer. Not NOTHING: the tap waited for it. */
    public Do answered(int id, boolean canvas) {
        if (id != this.id || known) return Do.NOTHING;
        known = true;
        this.canvas = canvas;
        boolean was = waiting;
        waiting = false;
        return was ? what() : Do.NOTHING;
    }

    /** WAIT_MS after a WAIT, or the next finger lands: CLICK if it still waits. */
    public Do timeUp() {
        if (!waiting) return Do.NOTHING;
        waiting = false;
        return Do.CLICK;
    }

    /** The pen came: no click may come after it. */
    public void drop() {
        waiting = false;
        id++;
    }

    private Do what() {
        return canvas ? Do.CANVAS : Do.CLICK;
    }

    /** Gets winhandler.exe's answers, on its thread (TouchpadView). */
    public interface Listener {
        /** left, top, width, height: the inside of the canvas's window on the X screen; 0 where there is none */
        void canvasAt(int id, boolean canvas, int left, int top, int width, int height);
    }

    private static volatile Listener listener;

    public static void listen(Listener l) {
        listener = l;
    }

    /** The view is gone; another one may listen already. */
    public static void stop(Listener l) {
        if (listener == l) listener = null;
    }

    /** The answer after its code: int number, byte 1 a canvas, int left, top, width, height (WinHandler). */
    public static void answer(ByteBuffer data) {
        int id = data.getInt();
        boolean canvas = data.get() == 1;
        int left = data.getInt(), top = data.getInt(), width = data.getInt(), height = data.getInt();
        Listener l = listener;
        if (l != null) l.canvasAt(id, canvas, left, top, width, height);
    }
}

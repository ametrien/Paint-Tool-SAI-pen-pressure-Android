package com.winlator.saipen;

/**
 * The side menu's Exit and "Pen: licence and settings": SAI is closed as its
 * own red cross closes it, so it asks about unsaved drawings itself, and its
 * Cancel leaves it open. Before, both ended SAI at once, and what was not
 * saved was gone without a word from Exit.
 *
 * THE TRAP: that way needs a SAI that can answer. One that is still starting
 * has no window to close, one with a window of its own open (New Canvas, its
 * question about saving) does nothing on its red cross, and a frozen one
 * never answers: Exit would do nothing at all. So each of these gets a
 * message with a way out, ANSWER_MS after the tap at the latest.
 *
 * winhandler.exe tells how SAI's window is (protocol.h, SAI_STATE): asked
 * once just before SAI is told to close, then every LOOK_MS.
 *
 * No Android types: the JVM tests drive it. SaiSession.leave does what it says.
 */
final class SaiExit {
    enum Step {
        /** Nothing to do now. */
        NONE,
        /** No SAI here that could lose anything. */
        LEAVE,
        /** Ask: SAI is still starting, leave now? */
        ASK_STARTING,
        /** Ask: SAI is closing already, leave without waiting? */
        ASK_CLOSING,
        /** Ask for SAI's state, then tell SAI to close, then look(). */
        CLOSE,
        /** Say: SAI had a window open already, that one has to go first. */
        TELL_WINDOW,
        /** Say: SAI does not answer. Looking goes on: it may yet. */
        TELL_SILENT,
        /** SAI closes, or asks by itself: a message of ours goes away. */
        DONE
    }

    /** SAI_STATE's answers (protocol.h); UNKNOWN: none came yet. */
    static final int UNKNOWN = -1, NO_WINDOW = 0, FREE = 1, ASKS = 2;
    static final long LOOK_MS = 250;
    static final long ANSWER_MS = 5000;

    /** When SAI was told to close; -1: not waiting for it. */
    private long since = -1;
    private boolean told;
    /** SAI's window when Exit was tapped, and after that. */
    private int before = UNKNOWN, after = UNKNOWN;

    /**
     * Exit was tapped. closing: SAI's window or its process has gone already;
     * starting: the start-up cover is up; runs, ran: SAI's process is there,
     * was there.
     */
    synchronized Step tapped(boolean closing, boolean starting, boolean runs, boolean ran, long now) {
        if (closing || ran && !runs) return Step.ASK_CLOSING;
        if (starting) return Step.ASK_STARTING;
        if (!runs) return Step.LEAVE;
        if (since >= 0) return Step.NONE;   /* look() answers within ANSWER_MS */
        since = now;
        told = false;
        before = after = UNKNOWN;
        return Step.CLOSE;
    }

    /** winhandler.exe's answer. */
    synchronized void state(int s) {
        if (since < 0) return;
        if (before == UNKNOWN) before = s;
        else after = s;
    }

    /** Every LOOK_MS while waiting(). */
    synchronized Step look(boolean closing, long now) {
        if (since < 0) return Step.NONE;
        if (closing) return over(Step.DONE);
        /* before `after`: a window that was open already still is */
        if (before == ASKS) return over(Step.TELL_WINDOW);
        if (after == ASKS) return over(Step.DONE);
        if (!told && now - since >= ANSWER_MS) {
            told = true;
            return Step.TELL_SILENT;
        }
        return Step.NONE;
    }

    private Step over(Step s) {
        since = -1;
        return s;
    }

    synchronized boolean waiting() {
        return since >= 0;
    }

    /** The person has read "does not answer": the next tap asks SAI anew. */
    synchronized void stop() {
        since = -1;
    }
}

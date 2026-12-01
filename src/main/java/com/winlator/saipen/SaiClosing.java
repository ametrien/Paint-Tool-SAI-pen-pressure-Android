package com.winlator.saipen;

/**
 * The closing cover goes up the moment SAI's main window disappears.
 *
 * Closing SAI with its red cross used to leave a black screen with a white
 * cursor for 2 to 3 s (the owner, 2026-11-19): the app noticed only from
 * the process list, once a second, and waited for SAI's process to stay
 * gone. The window goes first, so the cover goes up then, and the app
 * leaves once the process is gone (SaiProcessWatch).
 *
 * THE TRAP: a window can go without SAI closing (minimised, or SAI making
 * its window anew). If SAI's window comes back, or SAI still runs
 * GIVE_UP_MS later, the cover comes down again.
 *
 * ONLY SAI'S MAIN WINDOW (isSaiMainWindow). SAI's own dialogs carry its
 * name in their title too, its "quit?" one among them: tapping No there
 * unmapped the dialog, that looked like SAI's window going, and the cover
 * hid a SAI that stayed open until GIVE_UP_MS was over (the owner,
 * 2026-12-01). Wine marks a window owned by another (a dialog) with
 * WM_TRANSIENT_FOR; SAI's main window has no owner.
 *
 * NO FLICKER ON THE WAY OUT (the owner, 2026-12-01: grey, then black with
 * the on-screen keys, then grey again, then SAI Pen's screen). Two things
 * took the cover down in the middle of a real exit:
 *  - a SAI window (its "PaintTool SAI" titled dialog or a short-lived window
 *    of SAI's own) shown for a moment while SAI ends. "Back" now counts only
 *    once a SAI window has stayed BACK_STAY_MS; one that goes again sooner
 *    leaves the cover up.
 *  - SAI taking longer than 5 s to end after its window went (a big canvas
 *    under emulation; 6.5 to 7 s on the tablet, 2026-12-01). GIVE_UP_MS is now 20 s.
 * And SAI's own Save dialog closing (its title is SAI's too) no longer puts
 * the cover up while SAI's main window is still on the screen (Cancel).
 *
 * Plain milliseconds of a monotonic clock; no Android, the JVM tests drive it.
 */
public final class SaiClosing {
    public static final long GIVE_UP_MS = 20000;
    /** How long a SAI window must stay on the screen to count as SAI back. */
    public static final long BACK_STAY_MS = 700;

    private long since = -1;
    private long backSince = -1;

    /** SAI's main window, not one of its dialogs: its title, and no window
     *  it belongs to (X's WM_TRANSIENT_FOR, 0 when there is none). */
    public static boolean isSaiMainWindow(String title, int transientFor) {
        return transientFor == 0 && SaiStartup.isSaiTitle(title);
    }

    /**
     * A SAI window was unmapped. `otherSaiShown`: another SAI window is still
     * on the screen (SAI's main window, when its own dialog goes). True: put
     * the cover up now.
     */
    public synchronized boolean onSaiWindowGone(long now, boolean otherSaiShown) {
        if (since >= 0) {
            /* came back for a moment only: still closing */
            if (!otherSaiShown) backSince = -1;
            return false;
        }
        if (otherSaiShown) return false;
        since = now;
        backSince = -1;
        return true;
    }

    /** SAI's main window was unmapped, nothing else of SAI's on the screen. */
    public synchronized boolean onSaiWindowGone(long now) {
        return onSaiWindowGone(now, false);
    }

    /**
     * A SAI window was mapped. Nothing changes yet: stillBack() tells, once
     * BACK_STAY_MS have passed, whether it stayed.
     */
    public synchronized void onSaiWindowBack(long now) {
        if (since < 0 || backSince >= 0) return;
        backSince = now;
    }

    /** A look a while after a SAI window was mapped. True: SAI is back for
     *  good, take the cover down. */
    public synchronized boolean stillBack(long now) {
        if (since < 0 || backSince < 0 || now - backSince < BACK_STAY_MS) return false;
        since = -1;
        backSince = -1;
        return true;
    }

    /** A look at the processes. True: SAI did not close after all, take
     *  the cover down. */
    public synchronized boolean giveUp(boolean saiRunning, long now) {
        if (since < 0 || !saiRunning || now - since < GIVE_UP_MS) return false;
        since = -1;
        backSince = -1;
        return true;
    }

    public synchronized boolean covered() {
        return since >= 0;
    }
}

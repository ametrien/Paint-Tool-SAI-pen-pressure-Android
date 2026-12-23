package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * One wish to have SAI made active (SaiWake), asked for until SAI has done it.
 *
 * THE TRAP it is for (found 2026-12-23): the request is a line on the pen port,
 * and only our DLL inside SAI's process listens there. SAI shows its window
 * first and loads the DLL last, after its brushes and panels: 16 to 19 s later
 * on a Galaxy Tab S6 Lite. Asked once, 3 s after the window (0.7.2 to
 * 0.7.3-pretest11), nobody heard it, and the app still noted "SAI made active".
 * So SAI's start never had the fix for issues #14 and #18.
 *
 * What counts is the DLL's own wake log (SaiWake.WAKE_LOG): it writes down each
 * request it takes, and whether SAI's own thread then did it.
 *
 * Asking every second is safe. It is the same line until there is an answer, and
 * the DLL does each token once (wtc_wake_datagram in wintab_core.h): what piles
 * up on the port while SAI is stopped or busy makes one wake, not many. Each
 * wake moves the keyboard focus to SAI's main window and holds the pen up for
 * up to a second, so there must be no needless one. A new token only after an
 * answer that says it did not work.
 *
 * No Android types: the JVM tests play the DLL.
 */
final class WakeAsk {
    /** Between two looks. */
    static final int EVERY_MS = 1000;
    /** Three minutes of asking: SAI loads for 25 s here, longer on a slower device or with many brushes. */
    static final int LOOKS = 180;
    /** SAI's window not shown for so many looks: closed or minimized, no more asking. */
    static final int GONE_LOOKS = 10;
    /** Another window takes the front back at once: so many times, no fight over it. */
    static final int FIGHTS = 3;
    /** SAI's thread too busy to do it: asked again at the next look so many times, then only every BUSY_PAUSE looks. */
    static final int BUSY_QUICK = 5;
    static final int BUSY_PAUSE = 5;
    /** The DLL needs a second for one request at most: not finished after so many looks, it never will be. */
    static final int RUNNING_LOOKS = 5;

    /** What the DLL's log says about the last request. */
    enum Answer {
        /** nobody has heard it */
        NOTHING,
        /** heard, not done with it yet */
        RUNNING,
        /** SAI has its activation messages, and its window is in front */
        DONE,
        /** heard, but SAI's own thread did not get to it: nothing has happened */
        BUSY,
        /** done, but another window is in front again */
        TAKEN_BACK
    }

    /** What to do after a look. */
    static final class Step {
        /** the line for the pen port, or null */
        final String send;
        /** for the start order and the speed log, or null */
        final String note;
        /** this wish is finished, one way or the other */
        final boolean over;

        private Step(String send, String note, boolean over) {
            this.send = send;
            this.note = note;
            this.over = over;
        }
    }

    private final Supplier<String> newLine;
    private final boolean patient;
    private String line;            /* asked with this one, null: the next is new */
    private boolean asked, waitNoted;
    private int looks, gone, running, busy, fights, quietTo;
    private int taken;              /* lines of the log dealt with */

    /** `newLine`: a request with a token of its own, each time (SaiWake.wakeLine).
     *  `patient`: another window of SAI's is waited for until it closes (SAI's
     *  start: its question about a drawing not saved). Not at any other time: a
     *  wake minutes later, when some window closes, would only take the focus. */
    WakeAsk(Supplier<String> newLine, boolean patient) {
        this.newLine = newLine;
        this.patient = patient;
    }

    /** Once every EVERY_MS. `state`: SAI's windows now; `log`: all lines the
     *  DLL has added to its wake log since this wish began. */
    Step look(SaiWake.State state, List<String> log) {
        looks++;
        gone = state == SaiWake.State.GONE || state == SaiWake.State.NO_CLASS ? gone + 1 : 0;
        if (asked) {
            List<String> news = log.subList(Math.min(taken, log.size()), log.size());
            Answer a = answer(news);
            running = a == Answer.RUNNING ? running + 1 : 0;
            if (a == Answer.DONE) return over("SAI made active" + (looks > 2 ? " " + seconds() + " s later" : "") + front(news));
            if (a == Answer.RUNNING && running < RUNNING_LOOKS && gone < GONE_LOOKS) return go(null, null);
            if (a == Answer.TAKEN_BACK && ++fights >= FIGHTS) return over("another window took the front back " + fights + " times: SAI NOT active");
            if (a == Answer.BUSY || a == Answer.RUNNING) {
                busy++;
                quietTo = busy < BUSY_QUICK ? 0 : looks + BUSY_PAUSE;
            }
            if (a != Answer.NOTHING) answered(log);
        }
        if (looks > LOOKS) return over(gaveUp(state));
        if (gone >= GONE_LOOKS) return over(SaiWake.words(state));
        if (state != SaiWake.State.READY) {
            /* its question, a menu: it must not end up behind SAI's window */
            if (state == SaiWake.State.OTHER_WINDOW && !patient) return over(SaiWake.words(state));
            boolean first = state == SaiWake.State.OTHER_WINDOW && !waitNoted;
            waitNoted |= first;
            return go(null, first ? SaiWake.words(state) + " until that has closed" : null);
        }
        if (looks < quietTo) return go(null, null);
        if (line == null) line = newLine.get();
        asked = true;
        return go(line, null);
    }

    /** A newer wish takes this one's place: what to note of this one. */
    String replaced() {
        return "not made active in " + seconds() + " s, asked anew";
    }

    private void answered(List<String> log) {
        taken = log.size();
        line = null;
    }

    private int seconds() {
        return Math.max(0, looks - 1) * EVERY_MS / 1000;
    }

    private String gaveUp(SaiWake.State state) {
        if (!asked) return SaiWake.words(state);
        if (busy > 0) return "SAI too busy for it, asked " + busy + " times in " + seconds() + " s: SAI NOT made active";
        return "SAI did not hear it in " + seconds() + " s: SAI NOT made active";
    }

    private static Step go(String send, String note) {
        return new Step(send, note, false);
    }

    private static Step over(String note) {
        return new Step(null, note, true);
    }

    /**
     * The last request in these lines, by what win32_wake() in wintab32.c writes.
     *
     * THE TRAP: "OK, foreground is ours" alone is no success. SAI eats clicks by
     * a flag of its own that only the activation messages set, and those are
     * sent by the hook on SAI's own thread: "hook: target=", or, with that
     * thread busy, "hook never ticked" and nothing sent. The hook's line can
     * come after the OK: it is written when SAI has dealt with the messages,
     * and SAI may repaint a lot for them.
     */
    static Answer answer(List<String> news) {
        int from = -1;
        for (int i = 0; i < news.size(); i++) {
            String l = news.get(i);
            if (l.contains("win32_wake: target=") || l.contains("win32_wake: no window found")) from = i;
        }
        if (from < 0) return Answer.NOTHING;
        if (!news.get(from).contains("target=")) return Answer.BUSY;    /* SAI has no window yet */
        boolean ran = false, ended = false, front = false;
        int runs = 1, failed = 0;
        for (String l : news.subList(from + 1, news.size())) {
            if (l.contains("hook: target=")) ran = true;
            else if (l.contains("hook never ticked") || l.contains("SetWindowsHookEx failed")) failed++;
            else if (l.contains("win32_wake: fg=")) runs = 2;           /* not in front: it tries once more */
            else if (l.contains("OK, foreground is ours")) ended = front = true;
            else if (l.contains("win32_wake: after retry")) {
                ended = true;
                front = !l.contains("STILL LOST");
            }
        }
        if (!ended) return Answer.RUNNING;
        if (ran) return front ? Answer.DONE : Answer.TAKEN_BACK;
        return failed >= runs ? Answer.BUSY : Answer.RUNNING;
    }

    /** Who was in front when it was asked: whether SAI needed it (#14, #18). */
    static String front(List<String> news) {
        for (String l : news) {
            int t = l.indexOf("win32_wake: target="), f = l.indexOf(" fg=");
            if (t < 0 || f < t) continue;
            String target = word(l, t + "win32_wake: target=".length()), fg = word(l, f + " fg=".length());
            if (fg.equals(target)) return " (its window was in front already)";
            return fg.matches("0*|\\(nil\\)|\\(null\\)") ? " (no window was in front)" : " (another window was in front)";
        }
        return "";
    }

    private static String word(String l, int from) {
        int end = l.indexOf(' ', from);
        return (end < 0 ? l.substring(from) : l.substring(from, end)).trim();
    }

    /** The complete lines after byte `mark` of the wake log; a file shorter than
     *  that is a new one. Never more than its last 64 KB. */
    static List<String> linesSince(File log, long mark) {
        if (log == null || !log.isFile()) return Collections.emptyList();
        try (RandomAccessFile f = new RandomAccessFile(log, "r")) {
            long length = f.length(), from = length < mark ? 0 : mark;
            from = Math.max(from, length - 64 * 1024);
            byte[] b = new byte[(int) (length - from)];
            f.seek(from);
            f.readFully(b);
            String s = new String(b, StandardCharsets.ISO_8859_1);
            int end = s.lastIndexOf('\n');
            return end < 0 ? Collections.emptyList() : Arrays.asList(s.substring(0, end + 1).split("\r?\n"));
        }
        catch (IOException e) {
            return Collections.emptyList();
        }
    }
}

package com.winlator.saipen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * How each two-finger gesture went (zoom, scroll, turn), one line per
 * gesture, so someone whose zoom lags can send it in with Report a problem.
 *
 * Why: the zoom lags a lot for some people (a Galaxy Tab S11, an Ugee
 * Triopad UT3) and not on the author's tablet, so the numbers have to come
 * from theirs. The line tells apart what could be slow:
 * - SAI: how long it took to draw a step ("drew"), and when it began;
 * - our wait (ZoomPacer): when the next step was let go ("free"), and how
 *   often that was only after MAX_WAIT_MS ("timeouts": SAI drew nothing,
 *   or never stopped drawing long enough to look done);
 * - the canvas itself, apart from SAI's panels: when it was there with all the
 *   steps of a send, and how often SAI drew it for one ("canvas"). The same
 *   count whichever way the steps went (ZoomSignal, at the end of the line), so
 *   the two ways can be compared;
 * - the fingers: how often Android handed them over, how late, and how
 *   long this app took with each;
 * - the app's own frames and its uploads of SAI's picture to the GPU.
 *
 * A gesture's line is written once the fingers are up AND SAI has drawn the
 * zoom steps they asked for (or FINISH_AFTER_MS later at the latest), so its
 * last numbers are in. Gestures never decided (a two-finger tap) are left out.
 *
 * A gesture can change from one of the three to another (TwoFingerGesture): the line is about
 * the last one, and "first" at its end says what came before it.
 *
 * Numbers and times only: no file names, nothing private.
 *
 * No Android types: the JVM tests drive it with plain times (milliseconds
 * of one monotonic clock).
 */
public final class PinchLog {
    public interface Out {
        void line(String text);
    }

    /** In the app's own folder: the newest lines last, at most MAX_LINES. */
    public static final String FILE = "saipen-zoom.txt";
    public static final int MAX_LINES = 80;
    /** Report a problem shows this many of the newest lines. */
    public static final int REPORT_LINES = 30;
    /** A gesture whose steps SAI never finishes is written this long after
     *  the fingers lifted, anyway. */
    static final long FINISH_AFTER_MS = 3000;

    private final Out out;

    private boolean open, fingersDown, cancelled;
    private String mode;
    /** What the gesture was before `mode`, in order. */
    private final List<String> before = new ArrayList<>();
    private long beganAt, endedAt;
    private int moves, history;
    private final List<Long> lateMs = new ArrayList<>(), handledUs = new ArrayList<>();
    private int wanted, sent, sends, done, timeouts, stepUpdates, wheels, rotates, updates;
    private long lastWantedAt, lastSentAt, lastDrawnAt;
    private final List<Long> startMs = new ArrayList<>(), drawMs = new ArrayList<>(), freeMs = new ArrayList<>();
    private int frames, uploads;
    private long uploadBytes;
    private final List<Long> frameMs = new ArrayList<>(), uploadUs = new ArrayList<>();
    /* 2026-12-09, what else could be slow (ZOOM-LAG-SUSPECTS): */
    /** Scroll and turn: written once SAI has been quiet this long after the fingers lifted. */
    static final long TAIL_QUIET_MS = 300;
    /** Updates before a gesture count over this long, for the background rate. */
    static final long BACKGROUND_MS = 2000;
    /** Fingers dropped as palms this long before a gesture count for it. */
    static final long PALM_BEFORE_MS = 5000;
    private final java.util.ArrayDeque<Long> recentUpdates = new java.util.ArrayDeque<>();
    private final java.util.ArrayDeque<Long> recentPalms = new java.util.ArrayDeque<>();
    private final java.util.Map<String, Integer> windowUpdates = new java.util.HashMap<>();
    private int backgroundUpdates, palmsBefore, palmsDuring, gestureNo;
    private long lastUpdateAt = -1, lastInputAt = -1, lastPenAt = -1, penBefore = -1;
    private boolean penDuring;
    private String decidedBy;
    private final List<Long> tickLateMs = new ArrayList<>();
    private final List<long[]> frameTimes = new ArrayList<>();   /* start, end */
    private final java.util.Map<Long, Long> glassAt = new java.util.HashMap<>();   /* frame start -> shown */
    /* 2026-12-25, SAI's canvas apart from its panels (InkPage.views, ZoomSignal): */
    private int canvasCount = ZoomPacer.UNKNOWN, canvases;
    private long canvasOfSend = -1, lastCanvasAt = -1, lastDoneAt = -1;
    private final List<Long> canvasMs = new ArrayList<>();
    /** SAI's zooms are counted: its panels come after the step has ended. */
    private boolean panelsToCome;
    private String way;
    /** The most contacts on the glass at once during the gesture. */
    private int contacts;
    private final long createdAt;

    public PinchLog(Out out) {
        this(out, 0);
    }

    /** `now`: when SAI's screen opened (the gesture's number and age in the log). */
    public PinchLog(Out out, long now) {
        this.out = out;
        this.createdAt = now;
    }

    /** Two fingers started moving together. */
    public synchronized void begin(long now) {
        if (open) finish(allDrawn() ? null : "the next gesture began");
        open = true;
        fingersDown = true;
        cancelled = false;
        mode = null;
        before.clear();
        beganAt = now;
        endedAt = -1;
        moves = history = 0;
        lateMs.clear();
        handledUs.clear();
        wanted = sent = sends = done = timeouts = stepUpdates = wheels = rotates = updates = 0;
        lastWantedAt = lastSentAt = lastDrawnAt = -1;
        startMs.clear();
        drawMs.clear();
        freeMs.clear();
        frames = uploads = 0;
        uploadBytes = 0;
        frameMs.clear();
        uploadUs.clear();
        while (!recentUpdates.isEmpty() && recentUpdates.peekFirst() < now - BACKGROUND_MS) recentUpdates.pollFirst();
        backgroundUpdates = recentUpdates.size();
        while (!recentPalms.isEmpty() && recentPalms.peekFirst() < now - PALM_BEFORE_MS) recentPalms.pollFirst();
        palmsBefore = recentPalms.size();
        palmsDuring = 0;
        windowUpdates.clear();
        lastUpdateAt = lastInputAt = -1;
        penBefore = lastPenAt < 0 ? -1 : now - lastPenAt;
        penDuring = false;
        decidedBy = null;
        tickLateMs.clear();
        frameTimes.clear();
        glassAt.clear();
        canvases = 0;
        canvasOfSend = lastCanvasAt = lastDoneAt = -1;
        canvasMs.clear();
        panelsToCome = false;
        way = null;
        contacts = 0;
        gestureNo++;
        beganAt = now;
    }

    /** "zoom", "scroll" or "rotate" (TwoFingerGesture.Watch). */
    public synchronized void decided(String mode) {
        if (open) this.mode = mode;
    }

    /** As decided(mode), with what decided it: X screen pixels of spread
     *  change, travel of the midpoint, and arc a fingertip turned. */
    public synchronized void decided(String mode, float spread, float travel, float arc) {
        if (!open) return;
        this.mode = mode;
        decidedBy = String.format(Locale.ROOT, "spread %.0f, travel %.0f, arc %.0f px", spread, travel, arc);
    }

    /** It is something else from here on (decided says what); takenBack: what it had done so far is undone. */
    public synchronized void changed(boolean takenBack) {
        if (!open || mode == null) return;
        String done = "zoom".equals(mode) ? signed(wanted) + " steps" : "scroll".equals(mode) ? wheels + (wheels == 1 ? " notch" : " notches")
            : rotates + " drag points";
        before.add(mode + " " + done + (takenBack ? ", taken back" : ""));
    }

    /** How this pinch's steps go to SAI (ZoomSignal.words). */
    public synchronized void way(String words) {
        if (open) way = words;
    }

    /**
     * Android handed over a move of the fingers: `eventTime` is when the
     * screen felt it (same clock as `now`), `handledNanos` how long this app
     * took with it, `historySize` the older samples that came with it.
     */
    public synchronized void move(long now, long eventTime, long handledNanos, int historySize) {
        if (!open || !fingersDown) return;
        moves++;
        history += Math.max(0, historySize);
        lateMs.add(Math.max(0, now - eventTime));
        handledUs.add(Math.max(0, handledNanos / 1000));
    }

    /** The fingers asked for zoom steps (+ in, - out). */
    public synchronized void zoomWanted(long now, int steps) {
        if (!open) return;
        wanted += steps;
        lastWantedAt = now;
        lastInputAt = now;
    }

    /** Zoom steps went to SAI. */
    public synchronized void zoomSent(long now, int steps) {
        if (!open) return;
        keepCanvas();
        sent += steps;
        sends++;
        lastSentAt = now;
    }

    /**
     * ZoomPacer let the last sent steps go: SAI began drawing `startMs`
     * after they were sent and drew the last of them `redrawMs` after
     * (-1: it drew nothing), with `updates` window updates in all.
     */
    public synchronized void stepDone(long now, long startMs, long redrawMs, boolean timedOut, int updates) {
        stepDone(now, startMs, redrawMs, timedOut, updates, false);
    }

    /** The same; `counted`: it was let go because SAI's canvas was drawn, not because SAI was quiet. */
    public synchronized void stepDone(long now, long startMs, long redrawMs, boolean timedOut, int updates, boolean counted) {
        if (!open || done >= sends) return;
        done++;
        lastDoneAt = now;
        panelsToCome = counted;
        if (timedOut) timeouts++;
        stepUpdates += updates;
        if (startMs >= 0) this.startMs.add(startMs);
        if (redrawMs >= 0) {
            drawMs.add(redrawMs);
            lastDrawnAt = lastSentAt + redrawMs;
        }
        freeMs.add(Math.max(0, now - lastSentAt));
        finishIfDone(now);
    }

    /** Some window's content changed. */
    public synchronized void update() {
        update(-1, 0, 0, -1);
    }

    /** Some window's content changed: which window (X id, size), when. */
    public synchronized void update(int windowId, int width, int height, long now) {
        update(windowId, width, height, now, ZoomPacer.UNKNOWN);
    }

    /** The same, with how often SAI has drawn its canvas so far (ZoomSignal.canvases). */
    public synchronized void update(int windowId, int width, int height, long now, int canvasCount) {
        int more = canvasCount == ZoomPacer.UNKNOWN || this.canvasCount == ZoomPacer.UNKNOWN ? 0 : canvasCount - this.canvasCount;
        this.canvasCount = canvasCount;
        if (open && more > 0 && sends > 0) {
            canvases += more;
            lastCanvasAt = now;
            canvasOfSend = now - lastSentAt;     /* the last one before the next send has all its steps */
        }
        if (now >= 0) {
            recentUpdates.addLast(now);
            while (recentUpdates.size() > 4000) recentUpdates.pollFirst();
        }
        if (!open) return;
        updates++;
        if (now >= 0) lastUpdateAt = now;
        if (windowId >= 0) windowUpdates.merge(width + "x" + height, 1, Integer::sum);
    }

    /** A finger was dropped as a palm (PalmFilter). */
    public synchronized void palm(long now) {
        recentPalms.addLast(now);
        while (recentPalms.size() > 100) recentPalms.pollFirst();
        if (open) palmsDuring++;
    }

    /** This many contacts are on the glass: more than two is a hand or another finger. */
    public synchronized void contacts(int now) {
        if (open && fingersDown) contacts = Math.max(contacts, now);
    }

    /** The pen touched or hovered. */
    public synchronized void pen(long now) {
        lastPenAt = now;
        if (open && fingersDown) penDuring = true;
    }

    /** The gesture's tick ran this many ms after it was due (the UI thread was busy). */
    public synchronized void tickLate(long ms) {
        if (open) tickLateMs.add(Math.max(0, ms));
    }

    /** Android's frame timestamps: the frame that began at `frameStart` was on the glass at `shown` (-1 never). */
    public synchronized void glass(long frameStart, long shown) {
        if (open && shown >= 0) glassAt.put(frameStart, shown);
    }

    /** A scroll notch went to SAI. */
    public synchronized void wheel() {
        wheel(-1);
    }

    public synchronized void wheel(long now) {
        if (!open) return;
        wheels++;
        if (now >= 0) lastInputAt = now;
    }

    /** The rotate drag moved. */
    public synchronized void rotateDrag() {
        rotateDrag(-1);
    }

    public synchronized void rotateDrag(long now) {
        if (!open) return;
        rotates++;
        if (now >= 0) lastInputAt = now;
    }

    /** The app drew a frame for Android. */
    public synchronized void frame(long start, long end) {
        if (!open) return;
        frames++;
        frameMs.add(Math.max(0, end - start));
        if (frameTimes.size() < 2000) frameTimes.add(new long[] {start, end});
    }

    /** A window's picture went to the GPU. */
    public synchronized void upload(long micros, long bytes) {
        if (!open) return;
        uploads++;
        uploadBytes += bytes;
        uploadUs.add(Math.max(0, micros));
    }

    /** The fingers are done (TwoFingerGesture.Watch); the steps they still
     *  owe SAI went to ZoomPacer just before. */
    public synchronized void end(long now, boolean cancelled) {
        if (!open || !fingersDown) return;
        fingersDown = false;
        this.cancelled = cancelled;
        endedAt = now;
        finishIfDone(now);
    }

    /** Now and then (ZoomPacer's tick): a gesture SAI never finished is written anyway. */
    public synchronized void tick(long now) {
        if (!open || fingersDown) return;
        finishIfDone(now);
        if (!open) return;
        if (mode != null && !"zoom".equals(mode) && now - Math.max(endedAt, lastUpdateAt) >= TAIL_QUIET_MS) finish(null);
        else if (now - endedAt >= FINISH_AFTER_MS) finish("SAI not done " + FINISH_AFTER_MS / 1000 + " s later");
    }

    public synchronized boolean isOpen() {
        return open;
    }

    /** The fingers are up and SAI has drawn all they asked for. */
    private boolean allDrawn() {
        /* a scroll or turn waits for SAI's tail (tick) */
        return (mode == null || "zoom".equals(mode)) && !fingersDown && wanted == sent && done >= sends;
    }

    private void finishIfDone(long now) {
        if (!allDrawn()) return;
        /* THE TRAP: with SAI's zooms counted, the last step ends before SAI's panels are
         * drawn. A line written now would leave out work (updates, SAI's processor) that
         * the old way counts, and look better than it is. So: the same quiet here. */
        if (panelsToCome && now - Math.max(lastDoneAt, lastUpdateAt) < ZoomPacer.QUIET_MS && now - lastDoneAt < TAIL_QUIET_MS) return;
        finish(null);
    }

    private void keepCanvas() {
        if (canvasOfSend >= 0) canvasMs.add(canvasOfSend);
        canvasOfSend = -1;
    }

    private void finish(String cutShort) {
        open = false;
        if (mode == null) return;
        keepCanvas();
        long fingerMs = Math.max(1, (endedAt >= 0 ? endedAt : lastAt()) - beganAt);
        StringBuilder b = new StringBuilder();
        b.append(mode).append(' ').append(seconds(fingerMs)).append(" s");
        if (cancelled) b.append(" (taken for a palm)");
        b.append(':');
        if ("zoom".equals(mode)) {
            b.append(' ').append(signed(sent)).append(" steps in ").append(sends).append(sends == 1 ? " send" : " sends");
            if (done > 0) {
                b.append("; SAI drew a step in ").append(spread(drawMs))
                 .append(", began after ").append(spread(startMs))
                 .append(", next step free after ").append(spread(freeMs))
                 .append(", ").append(timeouts).append(timeouts == 1 ? " timeout" : " timeouts")
                 .append(", ").append(perStep(stepUpdates, done)).append(" updates a step");
            }
            if (lastDrawnAt >= 0 && lastWantedAt >= 0) {
                b.append("; last picture ").append(Math.max(0, lastDrawnAt - lastWantedAt)).append(" ms after the last finger step");
            }
            if (canvases > 0) {
                b.append("; canvas after ").append(spread(canvasMs))
                 .append(", drawn ").append(perStep(canvases, sends)).append(" times a send");
                if (lastWantedAt >= 0) b.append(", the last ").append(Math.max(0, lastCanvasAt - lastWantedAt)).append(" ms after the last finger step");
            }
        }
        else if ("scroll".equals(mode)) {
            b.append(' ').append(wheels).append(wheels == 1 ? " notch" : " notches");
            b.append(" (").append(wheels * 1000L / fingerMs).append("/s), ").append(perStep(updates, Math.max(1, wheels))).append(" updates a notch");
        }
        else {
            b.append(' ').append(rotates).append(" drag points");
        }
        if (!"zoom".equals(mode) && lastInputAt >= 0) {
            b.append("; SAI's last picture ").append(lastUpdateAt >= lastInputAt ? (lastUpdateAt - lastInputAt) + " ms" : "none")
             .append(" after the last ").append("scroll".equals(mode) ? "notch" : "drag point");
        }
        if (lastUpdateAt >= 0) {
            long[] f = firstFrameFrom(lastUpdateAt);
            if (f != null) {
                b.append("; that picture in a frame ").append(f[1] - lastUpdateAt).append(" ms later");
                Long shown = glassAt.get(f[0]);
                if (shown != null) b.append(", on the glass ").append(shown - lastUpdateAt).append(" ms later");
            }
        }
        b.append("; fingers: ").append(moves).append(" moves (").append(moves * 1000L / fingerMs).append("/s");
        if (history > 0) b.append(", +").append(history).append(" in between");
        b.append("), ").append(spread(lateMs)).append(" late, handled in ").append(spreadTenths(handledUs));
        b.append("; window updates ").append(updates).append(windowWords());
        b.append(", ").append(backgroundUpdates * 1000 / BACKGROUND_MS).append("/s before the gesture");
        b.append("; app: ").append(frames).append(" frames, ").append(spread(frameMs)).append(" each");
        if (uploads > 0) {
            b.append(", ").append(uploads).append(" uploads ").append(spreadTenths(uploadUs))
             .append(", ").append(uploadBytes >> 20).append(" MB");
        }
        if (!tickLateMs.isEmpty()) b.append("; ticks ").append(spread(tickLateMs)).append(" late");
        if (decidedBy != null) b.append("; decided by ").append(decidedBy);
        if (!before.isEmpty()) b.append("; first ").append(String.join("; then ", before));
        if (way != null) b.append("; ").append(way);
        if (palmsBefore > 0 || palmsDuring > 0) b.append("; palms dropped: ").append(palmsBefore).append(" in the 5 s before, ").append(palmsDuring).append(" during");
        if (contacts > 2) b.append("; up to ").append(contacts).append(" contacts on the glass");
        if (penDuring) b.append("; pen seen during the gesture");
        else if (penBefore >= 0 && penBefore < 10_000) b.append("; pen last seen ").append(penBefore).append(" ms before");
        b.append("; gesture ").append(gestureNo).append(", ").append((beganAt - createdAt) / 1000).append(" s after SAI's screen opened");
        if (cutShort != null) b.append(" [written early: ").append(cutShort).append(']');
        out.line(b.toString());
    }

    /** The first frame that began at or after `t`: {start, end}. */
    private long[] firstFrameFrom(long t) {
        for (long[] f : frameTimes) if (f[0] >= t) return f;
        return null;
    }

    /** " (1532x1083 x12, 1200x2000 x3)": the windows that drew most, by size. */
    private String windowWords() {
        if (windowUpdates.isEmpty()) return "";
        List<java.util.Map.Entry<String, Integer>> l = new ArrayList<>(windowUpdates.entrySet());
        l.sort((a, c) -> c.getValue() - a.getValue());
        StringBuilder w = new StringBuilder(" (");
        for (int i = 0; i < Math.min(3, l.size()); i++) {
            if (i > 0) w.append(", ");
            w.append(l.get(i).getKey()).append(" x").append(l.get(i).getValue());
        }
        if (l.size() > 3) w.append(", +").append(l.size() - 3).append(" more");
        return w.append(')').toString();
    }

    private long lastAt() {
        return Math.max(beganAt, Math.max(lastWantedAt, lastSentAt));
    }

    /** "58 ms (max 96)", or "-" with nothing. */
    static String spread(List<Long> ms) {
        if (ms.isEmpty()) return "-";
        List<Long> s = new ArrayList<>(ms);
        Collections.sort(s);
        return s.get(s.size() / 2) + " ms (max " + s.get(s.size() - 1) + ")";
    }

    /** Microseconds as "0.4 ms (max 2.1)". */
    static String spreadTenths(List<Long> us) {
        if (us.isEmpty()) return "-";
        List<Long> s = new ArrayList<>(us);
        Collections.sort(s);
        return tenths(s.get(s.size() / 2)) + " ms (max " + tenths(s.get(s.size() - 1)) + ")";
    }

    private static String tenths(long us) {
        return String.format(Locale.ROOT, "%.1f", us / 1000.0);
    }

    private static String seconds(long ms) {
        return String.format(Locale.ROOT, "%.1f", ms / 1000.0);
    }

    private static String signed(int n) {
        return n > 0 ? "+" + n : String.valueOf(n);
    }

    private static String perStep(int total, int steps) {
        return String.format(Locale.ROOT, "%.1f", total / (double) Math.max(1, steps));
    }

    /** Keeps the newest `max` lines of `lines` plus `line`. */
    public static List<String> appended(List<String> lines, String line, int max) {
        List<String> out = new ArrayList<>(lines);
        out.add(line);
        return out.size() > max ? new ArrayList<>(out.subList(out.size() - max, out.size())) : out;
    }
}

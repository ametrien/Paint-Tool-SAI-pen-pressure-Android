package com.winlator.saipen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * How far SAI's ink is behind the pen in the MIDDLE of a stroke. The speed log's
 * other numbers are about the first ink of each stroke; what an artist feels all
 * the time is this one.
 *
 * At any moment the newest ink on the app's frame ends at some point of the
 * stroke, and the pen has moved on since. The lag is how long ago the pen left
 * that point; a pen that rests with its ink all there has none. It is averaged
 * over the time drawn, so it holds both how old a picture is when it gets there
 * and how long it then stays the newest one. It ends at the app's frame: Android
 * and the display come on top, the same for every setting that is compared.
 *
 * Also the two waits on a picture's way: from SAI finishing it to the X server
 * having it, and from there to the end of the first frame that shows it; how long
 * a stroke's first points waited for SAI to take the click; and how many of the
 * pen's points SAI got.
 *
 * Every number is kept per kind (FasterInk: which switches were on), so strokes
 * with and without can take turns in one session.
 *
 * Times are microseconds of one clock (System.nanoTime() / 1000). No Android:
 * the JVM tests drive it.
 */
public final class InkLag {
    /** This SAI session's, null without one. */
    static volatile InkLag current;

    /** A stroke's first moments are not its middle: SAI starts up for it. */
    static final long MIDDLE_US = 150_000;
    /** Longer behind than this is no lag but something else (SAI busy, a menu). */
    static final long MOST_US = 2_000_000;
    /** So long the pen's points may take to be known here (LATE below). */
    static final long LATE_US = 100_000;
    private static final int POINTS = 4096;
    private static final int MOST_WAITS = 100_000;

    private static final class Kind {
        double lag;             /* the sum of lag * time, us * us */
        long time;              /* the time drawn, us */
        int strokes;
        final List<Long> way = new ArrayList<>(), frame = new ArrayList<>(), click = new ArrayList<>();
        int noClick;            /* strokes whose click did not come in time */
        long got, taken;        /* pen points: come to the DLL, fetched by SAI */
    }

    private final Map<Integer, Kind> kinds = new TreeMap<>();
    private int kind;
    /* this stroke's pen points, by time: a ring */
    private final long[] points = new long[POINTS];
    private int pointCount;
    private long down = -1, up = -1;
    private boolean counted;                /* this stroke is in its kind's number of strokes */
    private long shown = -1;                /* the newest point on the last frame, -1: none of this stroke's */
    private long since = -1;                /* counted up to here */
    private int got, taken;                 /* the DLL's numbers at the last call */

    /* LATE. Time with the same ink on the frame is counted a while after it has
     * passed: Android may hand the pen's points over only at its next refresh,
     * and one not known yet would look like a pen at rest, so the setting that
     * gets them late would look the better one. */
    private static final class Stretch {
        final long from, to, ink;
        Stretch(long from, long to, long ink) { this.from = from; this.to = to; this.ink = ink; }
    }

    private final ArrayDeque<Stretch> stretches = new ArrayDeque<>();

    private static final class Arrived {
        final long at, point;
        final boolean middle;
        Arrived(long at, long point, boolean middle) { this.at = at; this.point = point; this.middle = middle; }
    }

    private final ArrayDeque<Arrived> waiting = new ArrayDeque<>();   /* pictures no frame has shown yet */

    /** The pen touched: a stroke of this kind starts. */
    public synchronized void penDown(long now, int kind) {
        finishStroke(now);
        this.kind = kind;
        down = now;
        up = -1;
        shown = -1;
        since = -1;
        counted = false;
        pointCount = 0;
    }

    public synchronized void penUp(long now) {
        finishStroke(now);
    }

    private void finishStroke(long now) {
        if (down < 0 || up >= 0) return;
        up = now;
        count(now);
        countUpTo(Long.MAX_VALUE);
    }

    /** A pen point of this stroke (its own time), on its way to SAI. */
    public synchronized void point(long at) {
        if (down < 0 || up >= 0) return;
        if (pointCount > 0 && at <= points[(pointCount - 1) % POINTS]) return;
        points[pointCount++ % POINTS] = at;
    }

    /** SAI's brush finished a picture at `finished`; its newest pen point is
     *  from `point` (InkPage.NONE: not known); the X server has it `now`. */
    public synchronized void picture(long finished, long point, long now) {
        boolean middle = down >= 0 && up < 0 && finished >= down + MIDDLE_US;
        if (middle) add(kind().way, now - finished);
        if (waiting.size() >= 64) waiting.pollFirst();
        waiting.addLast(new Arrived(now, point, middle));
    }

    /** The app drew a frame, from start to end: it shows every picture that was there at start. */
    public synchronized void frame(long start, long end) {
        long newest = -1;
        while (!waiting.isEmpty() && waiting.peekFirst().at <= start) {
            Arrived a = waiting.pollFirst();
            if (a.middle && up < 0) add(kind().frame, end - a.at);
            if (a.point > newest) newest = a.point;
        }
        if (down < 0 || up >= 0 || newest < 0) return;
        /* THE TRAP: the last stroke's end may still be coming. Only a picture
         * with a point of this stroke says how far this one is. */
        if (pointCount == 0 || newest < firstPoint()) return;
        count(end);
        if (newest > shown) shown = newest;
        if (since < 0) since = Math.max(end, down + MIDDLE_US);
    }

    private long firstPoint() {
        return points[pointCount > POINTS ? pointCount % POINTS : 0];
    }

    /** The first pen point after `t`, -1 if the pen has not moved on. */
    private long nextPoint(long t) {
        int oldest = Math.max(0, pointCount - POINTS);
        int lo = oldest, hi = pointCount;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (points[mid % POINTS] > t) hi = mid;
            else lo = mid + 1;
        }
        return lo == pointCount ? -1 : points[lo % POINTS];
    }

    /** From `since` to `until` the same ink was on the frame. */
    private void count(long until) {
        if (since < 0 || until <= since) return;
        stretches.addLast(new Stretch(since, until, shown));
        since = until;
        countUpTo(until - LATE_US);
    }

    /** The lag of every stretch that was over by then. */
    private void countUpTo(long then) {
        while (!stretches.isEmpty() && stretches.peekFirst().to <= then) {
            Stretch s = stretches.pollFirst();
            long left = nextPoint(s.ink);          /* the pen left the ink's end then */
            double sum = 0;
            if (left >= 0 && s.to > left) {
                double a = Math.max(s.from, left) - left, b = s.to - left;
                if (b > MOST_US) continue;
                sum = (b * b - a * a) / 2;
            }
            Kind k = kind();
            k.lag += sum;
            k.time += s.to - s.from;
            if (!counted) { counted = true; k.strokes++; }
        }
    }

    /** A stroke's first points were let go to SAI (InkPage.Start). */
    public synchronized void start(int why, long us) {
        if (why == InkPage.CLICK) add(kind().click, us);
        else if (why == InkPage.NO_CLICK) kind().noClick++;
    }

    /** The DLL's count of the pen's points so far (InkPage.got, taken); called
     *  between strokes, so what is new since the last call was this kind's. */
    public synchronized void points(int got, int taken) {
        int g = got - this.got, t = taken - this.taken;
        if (g > 0 && t >= 0) {
            kind().got += g;
            kind().taken += t;
        }
        this.got = got;
        this.taken = taken;
    }

    private Kind kind() {
        return kinds.computeIfAbsent(kind, x -> new Kind());
    }

    private static void add(List<Long> list, long v) {
        if (list.size() < MOST_WAITS) list.add(v);
    }

    /** One kind's numbers. Milliseconds; -1 for no value. */
    public static final class Result {
        public final int kind, strokes;
        public final double behindMs, seconds, wayMs, waySlowMs, frameMs, frameSlowMs, clickMs, clickSlowMs;
        public final int clicks, noClick;
        /** how many percent of the pen's points SAI got, -1 unknown */
        public final double pointsPercent;

        Result(int kind, Kind k) {
            this.kind = kind;
            strokes = k.strokes;
            seconds = k.time / 1e6;
            behindMs = k.time > 0 ? k.lag / k.time / 1000 : -1;
            wayMs = ms(SpeedLog.median(k.way));
            waySlowMs = ms(SpeedLog.percentile(k.way, 90));
            frameMs = ms(SpeedLog.median(k.frame));
            frameSlowMs = ms(SpeedLog.percentile(k.frame, 90));
            clickMs = ms(SpeedLog.median(k.click));
            clickSlowMs = ms(SpeedLog.percentile(k.click, 90));
            clicks = k.click.size();
            noClick = k.noClick;
            pointsPercent = k.got > 0 ? 100.0 * k.taken / k.got : -1;
        }

        private static double ms(long us) {
            return us < 0 ? -1 : us / 1000.0;
        }
    }

    /** Every kind that has numbers, in the order of the kinds. */
    public synchronized List<Result> results() {
        List<Result> out = new ArrayList<>();
        for (Map.Entry<Integer, Kind> e : kinds.entrySet())
            if (e.getValue().time > 0) out.add(new Result(e.getKey(), e.getValue()));
        return out;
    }

    /** A line for the speed log's summary. */
    static String line(Result r, String name) {
        return String.format(Locale.ROOT, "  mid-stroke, %s: ink behind the pen %.1f ms on average (%d strokes, %.0f s)"
            + "; SAI's picture on its way %s, slowest 10%%: %s; then waiting for the frame %s, slowest 10%%: %s",
            name, r.behindMs, r.strokes, r.seconds, ms(r.wayMs), ms(r.waySlowMs), ms(r.frameMs), ms(r.frameSlowMs));
    }

    /** And one about the strokes' starts and points. */
    static String startLine(Result r, String name) {
        return String.format(Locale.ROOT, "  stroke starts, %s: SAI took the click %s after the first point, slowest 10%%: %s"
            + " (%d strokes; no click in time: %d); SAI got %s of the pen's points",
            name, ms(r.clickMs), ms(r.clickSlowMs), r.clicks, r.noClick,
            r.pointsPercent < 0 ? "?" : String.format(Locale.ROOT, "%.1f%%", r.pointsPercent));
    }

    private static String ms(double v) {
        return v < 0 ? "?" : String.format(Locale.ROOT, "%.1f ms", v);
    }
}

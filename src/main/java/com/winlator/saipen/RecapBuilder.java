package com.winlator.saipen;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Makes a Recap for any days from what SAI Pen already keeps: the days of
 * drawing (DrawingStats), the time per drawing (CanvasTime, since 0.5.0),
 * the timelapses' sessions and the brush log (BrushAdds). A month's recap,
 * a year's and one somebody asked for are the same thing for different days.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class RecapBuilder {
    private RecapBuilder() {}

    /** Everything the recap is made from; any of it may be left empty. */
    public static final class Sources {
        public Map<String, DrawingStats.Day> days = Collections.emptyMap();
        public Map<String, CanvasTime.Canvas> canvases = Collections.emptyMap();
        public ZoneId zone = ZoneOffset.UTC;
        /** Each timelapse drawing's sessions: when they started, ms. */
        public Map<String, List<Long>> timelapses = Collections.emptyMap();
        /** BrushAdds.load; null when never logged. */
        public List<BrushAdds.Entry> brushAdds;
        /** BrushAdds.fromFolders(BrushImport.count(...)); null when not known. */
        public int[] brushesInSai;
    }

    /** The first day anything was drawn on, from either file; null for none. */
    public static LocalDate firstDay(Sources s) {
        LocalDate first = null;
        for (Map.Entry<String, DrawingStats.Day> e : s.days.entrySet()) {
            if (e.getValue().strokes <= 0) continue;
            LocalDate d = parse(e.getKey());
            if (d != null && (first == null || d.isBefore(first))) first = d;
        }
        LocalDate sat = firstSitting(s);
        if (sat != null && (first == null || sat.isBefore(first))) first = sat;
        return first;
    }

    /** Everything, from the first day drawn on to `today`. */
    public static Recap everything(Sources s, LocalDate today) {
        LocalDate first = firstDay(s);
        return build(s, Recap.Kind.ALL, first == null ? today : first, today);
    }

    public static Recap month(Sources s, YearMonth m) {
        return build(s, Recap.Kind.MONTH, m.atDay(1), m.atEndOfMonth());
    }

    /** The year's recap: the whole year, 1 January to 31 December. */
    public static Recap year(Sources s, int year) {
        return build(s, Recap.Kind.YEAR, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));   /* opens 1 January: the whole year */
    }

    public static Recap build(Sources s, Recap.Kind kind, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) { LocalDate t = from; from = to; to = t; }
        Recap r = new Recap();
        r.kind = kind;
        r.from = from;
        r.to = to;

        /* ---- the days ---- */
        double[] hourly = new double[24];
        double[] weekdays = new double[7];
        TreeMap<LocalDate, DrawingStats.Day> inRange = new TreeMap<>();
        for (Map.Entry<String, DrawingStats.Day> e : s.days.entrySet()) {
            LocalDate d = parse(e.getKey());
            if (d == null || d.isBefore(from) || d.isAfter(to)) continue;
            DrawingStats.Day day = e.getValue();
            if (day.strokes <= 0) continue;
            inRange.put(d, day);
            r.seconds += day.activeSeconds;
            r.strokes += day.strokes;
            r.days++;
            r.sessions += day.sessions;
            if (day.longestSession > r.longestSession) {
                r.longestSession = day.longestSession;
                r.longestSessionDay = d;
            }
            if (day.activeSeconds > r.bestDaySeconds) {
                r.bestDaySeconds = day.activeSeconds;
                r.bestDay = d;
            }
            weekdays[d.getDayOfWeek().getValue() - 1] += day.activeSeconds;
            if (day.hourly != null) for (int h = 0; h < 24 && h < day.hourly.length; h++) hourly[h] += day.hourly[h];
        }
        streak(r, inRange);
        when(r, hourly);
        int best = -1;
        for (int i = 0; i < 7; i++) if (weekdays[i] > 0 && (best < 0 || weekdays[i] > weekdays[best])) best = i;
        r.weekday = best < 0 ? null : DayOfWeek.of(best + 1);
        bars(r, inRange);
        if (kind == Recap.Kind.MONTH) r.previousSeconds = seconds(s, from.minusMonths(1).withDayOfMonth(1), from.minusDays(1));

        /* ---- the drawings ---- */
        drawings(r, s);
        /* ---- timelapses and brushes ---- */
        long fromMs = from.atStartOfDay(s.zone).toInstant().toEpochMilli();
        long toMs = to.plusDays(1).atStartOfDay(s.zone).toInstant().toEpochMilli();
        for (List<Long> starts : s.timelapses.values()) {
            int n = 0;
            for (Long t : starts) if (t != null && t >= fromMs && t < toMs) n++;
            if (n > 0) {
                r.timelapseDrawings++;
                r.timelapseSessions += n;
            }
        }
        r.brushesAdded = BrushAdds.between(s.brushAdds, from, to);
        r.brushesInSai = s.brushesInSai == null ? null : s.brushesInSai.clone();
        return r;
    }

    /** Drawing time from `from` to `to`, both included. */
    static double seconds(Sources s, LocalDate from, LocalDate to) {
        double sum = 0;
        for (Map.Entry<String, DrawingStats.Day> e : s.days.entrySet()) {
            LocalDate d = parse(e.getKey());
            if (d != null && !d.isBefore(from) && !d.isAfter(to)) sum += e.getValue().activeSeconds;
        }
        return sum;
    }

    /** The most days in a row inside the range. */
    private static void streak(Recap r, TreeMap<LocalDate, DrawingStats.Day> days) {
        LocalDate runFrom = null, last = null;
        int run = 0;
        for (LocalDate d : days.keySet()) {
            if (last != null && last.plusDays(1).equals(d)) run++;
            else { run = 1; runFrom = d; }
            if (run > r.streak) {
                r.streak = run;
                r.streakFrom = runFrom;
            }
            last = d;
        }
    }

    /** Night 0 to 5, morning 5 to 12, day 12 to 17, evening 17 to 24:
     *  the part with the most drawing names the recap's "when". */
    static void when(Recap r, double[] hourly) {
        double total = 0;
        for (double h : hourly) total += h;
        if (total <= 0) return;
        int peak = 0;
        for (int h = 1; h < 24; h++) if (hourly[h] > hourly[peak]) peak = h;
        r.peakHour = peak;
        double[] parts = new double[4];
        for (int h = 0; h < 24; h++) parts[part(h).ordinal()] += hourly[h];
        int best = 0;
        for (int i = 1; i < 4; i++) if (parts[i] > parts[best]) best = i;
        r.when = Recap.When.values()[best];
    }

    static Recap.When part(int hour) {
        if (hour < 5) return Recap.When.NIGHT;
        if (hour < 12) return Recap.When.MORNING;
        if (hour < 17) return Recap.When.DAY;
        return Recap.When.EVENING;
    }

    /** By month for a long recap; by year when Everything covers more than
     *  two years (more months than fit). None for a short one. */
    private static void bars(Recap r, TreeMap<LocalDate, DrawingStats.Day> days) {
        if (r.isShort()) return;
        YearMonth first = YearMonth.from(r.from), last = YearMonth.from(r.to);
        r.barsByYear = r.kind == Recap.Kind.ALL && last.getYear() - first.getYear() >= 2;
        TreeMap<String, Double> sums = new TreeMap<>();
        if (r.barsByYear) {
            for (int y = first.getYear(); y <= last.getYear(); y++) sums.put(String.valueOf(y), 0.0);
        }
        else {
            for (YearMonth m = first; !m.isAfter(last); m = m.plusMonths(1)) sums.put(m.toString(), 0.0);
        }
        for (Map.Entry<LocalDate, DrawingStats.Day> e : days.entrySet()) {
            String k = r.barsByYear ? String.valueOf(e.getKey().getYear()) : YearMonth.from(e.getKey()).toString();
            sums.merge(k, e.getValue().activeSeconds, Double::sum);
        }
        for (Map.Entry<String, Double> e : sums.entrySet()) r.bars.add(new Recap.Bar(e.getKey(), e.getValue()));
    }

    /** One drawing's numbers inside the range, for the top list and the awards. */
    private static final class Worked {
        final Recap.Top top;
        final int inARow;
        final double longestSitting;

        Worked(Recap.Top top, int inARow, double longestSitting) {
            this.top = top;
            this.inARow = inARow;
            this.longestSitting = longestSitting;
        }
    }

    private static void drawings(Recap r, Sources s) {
        List<Recap.Top> all = new ArrayList<>();
        List<Worked> worked = new ArrayList<>();
        LocalDate since = firstSitting(s);
        for (Map.Entry<String, CanvasTime.Canvas> e : s.canvases.entrySet()) {
            String key = e.getKey();
            /* an unsaved canvas (":NewCanvas1") has no file to show */
            if (key == null || key.startsWith(":")) continue;
            /* reference pictures are the artist's, not drawings (owner, 2026-12-05) */
            if (isReference(key)) continue;
            Map<String, DrawingStats.Day> days = DrawingDays.days(e.getValue(), s.zone);
            double seconds = 0, sitting = 0;
            int strokes = 0, n = 0, run = 0, bestRun = 0;
            LocalDate firstOfIt = null, lastDrawn = null;
            for (Map.Entry<String, DrawingStats.Day> d : days.entrySet()) {
                LocalDate day = parse(d.getKey());
                if (day == null) continue;
                if (firstOfIt == null || day.isBefore(firstOfIt)) firstOfIt = day;
                if (day.isBefore(r.from) || day.isAfter(r.to)) continue;
                seconds += d.getValue().activeSeconds;
                strokes += d.getValue().strokes;
                sitting = Math.max(sitting, d.getValue().longestSession);
                if (d.getValue().strokes > 0) {
                    n++;
                    /* the days come in order (a TreeMap of "2027-11-05" keys) */
                    run = lastDrawn != null && lastDrawn.plusDays(1).equals(day) ? run + 1 : 1;
                    bestRun = Math.max(bestRun, run);
                    lastDrawn = day;
                }
            }
            if (firstOfIt != null && !firstOfIt.isBefore(r.from) && !firstOfIt.isAfter(r.to)) r.newDrawings++;
            if (strokes <= 0) continue;
            r.drawingsWorkedOn++;
            Recap.Top top = new Recap.Top(key, name(key), seconds, strokes, n);
            all.add(top);
            worked.add(new Worked(top, bestRun, sitting));
        }
        awards(r, worked);
        all.sort((a, b) -> Double.compare(b.seconds, a.seconds));
        for (int i = 0; i < Math.min(5, all.size()); i++) r.top.add(all.get(i));
        for (Recap.Top t : all) {
            long first = s.canvases.get(t.key).first;
            if (first > 0) r.pics.add(new Recap.Pic(t.key, first));
        }
        if (since != null && r.from.isBefore(since)) r.perDrawingSince = since;
    }

    /**
     * Which drawing won what: the most days worked on, the most days in a
     * row, the most strokes, the longest single sitting. Only with two or
     * more drawings, and only when it says something (2 days or more for
     * the days; a sitting of 10 minutes or more). A tie goes to the drawing
     * with more time.
     */
    static void awards(Recap r, List<Worked> worked) {
        if (worked.size() < 2) return;
        for (Recap.AwardKind kind : Recap.AwardKind.values()) {
            Worked best = null;
            double bestValue = 0;
            for (Worked w : worked) {
                double v = value(kind, w);
                if (best == null || v > bestValue || (v == bestValue && w.top.seconds > best.top.seconds)) {
                    best = w;
                    bestValue = v;
                }
            }
            double least = kind == Recap.AwardKind.LONGEST_SITTING ? 600 : kind == Recap.AwardKind.MOST_STROKES ? 1 : 2;
            if (best != null && bestValue >= least)
                r.awards.add(new Recap.Award(kind, best.top.key, best.top.name, bestValue));
        }
    }

    private static double value(Recap.AwardKind kind, Worked w) {
        switch (kind) {
            case MOST_DAYS: return w.top.days;
            case IN_A_ROW: return w.inARow;
            case MOST_STROKES: return w.top.strokes;
            default: return w.longestSitting;
        }
    }

    /** The first day of any sitting on a drawing (time per drawing is kept since 0.5.0). */
    static LocalDate firstSitting(Sources s) {
        long first = Long.MAX_VALUE;
        for (CanvasTime.Canvas c : s.canvases.values())
            for (CanvasTime.Session x : c.sessions) if (x.strokes > 0 && x.start > 0) first = Math.min(first, x.start);
        return first == Long.MAX_VALUE ? null : Instant.ofEpochMilli(first).atZone(s.zone).toLocalDate();
    }

    /** A CanvasTime key in SAI Drawings/References ("References/cat.png"), any case. */
    static boolean isReference(String key) {
        String k = key.replace('\\', '/');
        String refs = RecentDrawings.REFERENCES + "/";
        return k.regionMatches(true, 0, refs, 0, refs.length());
    }

    /** "comics/hand.sai2" and "D:/art/hand.sai2" are "hand". */
    static String name(String key) {
        String n = key;
        int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (slash >= 0) n = n.substring(slash + 1);
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        return n.isEmpty() ? key : n;
    }

    private static LocalDate parse(String day) {
        try {
            return LocalDate.parse(day);
        }
        catch (RuntimeException e) {
            return null;
        }
    }
}

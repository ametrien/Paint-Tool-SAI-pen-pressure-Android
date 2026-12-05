package com.winlator.saipen;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * One recap of drawing (RecapBuilder makes it): a month, a year, any days
 * someone picked, or everything. Only numbers and names, so a saved one
 * (RecapStore) shows the same later even after drawings are renamed or
 * deleted.
 *
 * Nothing about the licence is in it, on purpose (owner, 2026-12-04).
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class Recap {
    public enum Kind { MONTH, YEAR, CUSTOM, ALL }

    /** When most of the drawing happened (RecapBuilder.when). */
    public enum When { NIGHT, MORNING, DAY, EVENING }

    /** Up to this many days the recap is a short one (the month's cards). */
    public static final int SHORT_DAYS = 45;

    public static final class Bar {
        /** "2027-03" for a month, "2027" for a year. */
        public final String label;
        public final double seconds;

        public Bar(String label, double seconds) {
            this.label = label;
            this.seconds = seconds;
        }
    }

    public static final class Top {
        /** CanvasTime's key: "comics/x.sai2" on F:, "D:/art/x.sai2" on other drives. */
        public final String key;
        /** The file name without its folder and extension. */
        public final String name;
        public final double seconds;
        public final int strokes, days;

        public Top(String key, String name, double seconds, int strokes, int days) {
            this.key = key;
            this.name = name;
            this.seconds = seconds;
            this.strokes = strokes;
            this.days = days;
        }
    }

    /** A drawing that can have a picture in the recap (PictureDiary). */
    public static final class Pic {
        /** CanvasTime's key when the recap was made. */
        public final String key;
        /** Its first stroke, ms (CanvasTime.Canvas.first): the picture's name. */
        public final long first;

        public Pic(String key, long first) {
            this.key = key;
            this.first = first;
        }
    }

    /** Up to this many pictures in the mosaic come at full size; with more,
     *  each is made smaller (Recaps.picPx), so the memory stays about the same. */
    public static final int FULL_SIZE_PICS = 24;

    /** The drawing awards (RecapBuilder.awards): which drawing won what. */
    public enum AwardKind { MOST_DAYS, IN_A_ROW, MOST_STROKES, LONGEST_SITTING }

    public static final class Award {
        public final AwardKind kind;
        public final String key, name;
        /** Days for MOST_DAYS and IN_A_ROW, strokes, or seconds for LONGEST_SITTING. */
        public final double value;

        public Award(AwardKind kind, String key, String name, double value) {
            this.kind = kind;
            this.key = key;
            this.name = name;
            this.value = value;
        }
    }

    public Kind kind = Kind.CUSTOM;
    /** The days it covers, both included. */
    public LocalDate from, to;
    /** When it was made, ms; 0 unknown. */
    public long madeAt;

    public double seconds;
    public int strokes, days, sessions;
    public double longestSession;
    public LocalDate longestSessionDay;
    public LocalDate bestDay;
    public double bestDaySeconds;
    /** The most days in a row inside the range, and its first day. */
    public int streak;
    public LocalDate streakFrom;
    /** Null when no hour of the day is known. */
    public When when;
    public int peakHour = -1;
    /** Null when nothing was drawn. */
    public DayOfWeek weekday;
    /** Drawing time by month, or by year (barsByYear); empty for a short recap. */
    public final List<Bar> bars = new ArrayList<>();
    public boolean barsByYear;
    /** The drawings with the most time in the range, most first, at most 5. */
    public final List<Top> top = new ArrayList<>();
    public int drawingsWorkedOn, newDrawings;
    /** The drawings worked on, most time first, every one: for the
     *  pictures (the top drawing's and the mosaic). */
    public final List<Pic> pics = new ArrayList<>();
    /** At most one per AwardKind, in AwardKind's order; none with one drawing. */
    public final List<Award> awards = new ArrayList<>();
    /** Time per drawing is known only from this day on (0.5.0); null when
     *  the range starts after it. */
    public LocalDate perDrawingSince;
    public int timelapseDrawings, timelapseSessions;
    /** Brush textures, paper textures, brush shapes, scatter shapes added in
     *  the range (BrushAdds); null when nothing was added or not known. */
    public int[] brushesAdded;
    /** The same four kinds in SAI when it was made; null when not known. */
    public int[] brushesInSai;
    /** The month before's drawing time, for a month's recap; -1 when none. */
    public double previousSeconds = -1;

    /** Its name in RecapStore: "2027-11", "2027", "2027-03-03_2027-06-20", "all_2027-12-04". */
    public String id() {
        switch (kind) {
            case MONTH: return from.toString().substring(0, 7);
            case YEAR: return String.valueOf(from.getYear());
            case ALL: return "all_" + to;
            default: return from + "_" + to;
        }
    }

    public long length() {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /** The month's cards; a longer recap gets the year's. */
    public boolean isShort() {
        return length() <= SHORT_DAYS;
    }

    /** The picture name (first stroke) of the drawing with `key`, 0 for none. */
    public long firstOf(String key) {
        for (Pic p : pics) if (p.key.equals(key)) return p.first;
        return 0;
    }

    /** A year with too little drawing for the full cards (RecapSchedule.yearWorth):
     *  it only says so. */
    public boolean thin;

    public boolean isEmpty() {
        return strokes <= 0;
    }

    /* ---- the file ---- */

    public String write() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("kind", kind.name());
        p.setProperty("from", from.toString());
        p.setProperty("to", to.toString());
        p.setProperty("madeAt", String.valueOf(madeAt));
        p.setProperty("seconds", String.valueOf(seconds));
        p.setProperty("strokes", String.valueOf(strokes));
        p.setProperty("days", String.valueOf(days));
        if (thin) p.setProperty("thin", "true");
        p.setProperty("sessions", String.valueOf(sessions));
        p.setProperty("longestSession", String.valueOf(longestSession));
        put(p, "longestSessionDay", longestSessionDay);
        put(p, "bestDay", bestDay);
        p.setProperty("bestDaySeconds", String.valueOf(bestDaySeconds));
        p.setProperty("streak", String.valueOf(streak));
        put(p, "streakFrom", streakFrom);
        if (when != null) p.setProperty("when", when.name());
        p.setProperty("peakHour", String.valueOf(peakHour));
        if (weekday != null) p.setProperty("weekday", weekday.name());
        p.setProperty("barsByYear", String.valueOf(barsByYear));
        p.setProperty("bars", String.valueOf(bars.size()));
        for (int i = 0; i < bars.size(); i++) {
            p.setProperty("bar." + i + ".label", bars.get(i).label);
            p.setProperty("bar." + i + ".seconds", String.valueOf(bars.get(i).seconds));
        }
        p.setProperty("top", String.valueOf(top.size()));
        for (int i = 0; i < top.size(); i++) {
            Top t = top.get(i);
            p.setProperty("top." + i + ".key", t.key);
            p.setProperty("top." + i + ".name", t.name);
            p.setProperty("top." + i + ".seconds", String.valueOf(t.seconds));
            p.setProperty("top." + i + ".strokes", String.valueOf(t.strokes));
            p.setProperty("top." + i + ".days", String.valueOf(t.days));
        }
        p.setProperty("awards", String.valueOf(awards.size()));
        for (int i = 0; i < awards.size(); i++) {
            Award w = awards.get(i);
            p.setProperty("award." + i + ".kind", w.kind.name());
            p.setProperty("award." + i + ".key", w.key);
            p.setProperty("award." + i + ".name", w.name);
            p.setProperty("award." + i + ".value", String.valueOf(w.value));
        }
        p.setProperty("pics", String.valueOf(pics.size()));
        for (int i = 0; i < pics.size(); i++) {
            p.setProperty("pic." + i + ".key", pics.get(i).key);
            p.setProperty("pic." + i + ".first", String.valueOf(pics.get(i).first));
        }
        p.setProperty("drawingsWorkedOn", String.valueOf(drawingsWorkedOn));
        p.setProperty("newDrawings", String.valueOf(newDrawings));
        put(p, "perDrawingSince", perDrawingSince);
        p.setProperty("timelapseDrawings", String.valueOf(timelapseDrawings));
        p.setProperty("timelapseSessions", String.valueOf(timelapseSessions));
        if (brushesAdded != null) p.setProperty("brushesAdded", ints(brushesAdded));
        if (brushesInSai != null) p.setProperty("brushesInSai", ints(brushesInSai));
        p.setProperty("previousSeconds", String.valueOf(previousSeconds));
        StringWriter w = new StringWriter();
        try {
            p.store(w, "SAI Pen recap");
        }
        catch (IOException e) {
            throw new IllegalStateException(e);   /* a StringWriter does not fail */
        }
        return w.toString();
    }

    /** A recap from write()'s text; null when it is not one. */
    public static Recap read(String text) {
        try {
            Properties p = new Properties();
            Reader r = new StringReader(text);
            p.load(r);
            Recap c = new Recap();
            c.kind = Kind.valueOf(p.getProperty("kind"));
            c.from = LocalDate.parse(p.getProperty("from"));
            c.to = LocalDate.parse(p.getProperty("to"));
            c.madeAt = lng(p, "madeAt");
            c.seconds = dbl(p, "seconds");
            c.strokes = (int) lng(p, "strokes");
            c.days = (int) lng(p, "days");
            c.sessions = (int) lng(p, "sessions");
            c.longestSession = dbl(p, "longestSession");
            c.longestSessionDay = date(p, "longestSessionDay");
            c.bestDay = date(p, "bestDay");
            c.bestDaySeconds = dbl(p, "bestDaySeconds");
            c.streak = (int) lng(p, "streak");
            c.streakFrom = date(p, "streakFrom");
            String w = p.getProperty("when");
            c.when = w == null ? null : When.valueOf(w);
            c.peakHour = (int) lng(p, "peakHour", -1);
            String wd = p.getProperty("weekday");
            c.weekday = wd == null ? null : DayOfWeek.valueOf(wd);
            c.thin = Boolean.parseBoolean(p.getProperty("thin"));
            c.barsByYear = Boolean.parseBoolean(p.getProperty("barsByYear"));
            int bars = (int) lng(p, "bars");
            for (int i = 0; i < bars; i++)
                c.bars.add(new Bar(p.getProperty("bar." + i + ".label", ""), dbl(p, "bar." + i + ".seconds")));
            int top = (int) lng(p, "top");
            for (int i = 0; i < top; i++)
                c.top.add(new Top(p.getProperty("top." + i + ".key", ""), p.getProperty("top." + i + ".name", ""),
                    dbl(p, "top." + i + ".seconds"), (int) lng(p, "top." + i + ".strokes"), (int) lng(p, "top." + i + ".days")));
            int awards = (int) lng(p, "awards");
            for (int i = 0; i < awards; i++)
                c.awards.add(new Award(AwardKind.valueOf(p.getProperty("award." + i + ".kind")), p.getProperty("award." + i + ".key", ""),
                    p.getProperty("award." + i + ".name", ""), dbl(p, "award." + i + ".value")));
            int pics = (int) lng(p, "pics");
            for (int i = 0; i < pics; i++)
                c.pics.add(new Pic(p.getProperty("pic." + i + ".key", ""), lng(p, "pic." + i + ".first")));
            c.drawingsWorkedOn = (int) lng(p, "drawingsWorkedOn");
            c.newDrawings = (int) lng(p, "newDrawings");
            c.perDrawingSince = date(p, "perDrawingSince");
            c.timelapseDrawings = (int) lng(p, "timelapseDrawings");
            c.timelapseSessions = (int) lng(p, "timelapseSessions");
            c.brushesAdded = ints(p.getProperty("brushesAdded"));
            c.brushesInSai = ints(p.getProperty("brushesInSai"));
            c.previousSeconds = dbl(p, "previousSeconds", -1);
            return c;
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void put(Properties p, String k, LocalDate d) {
        if (d != null) p.setProperty(k, d.toString());
    }

    private static LocalDate date(Properties p, String k) {
        String v = p.getProperty(k);
        return v == null ? null : LocalDate.parse(v);
    }

    private static long lng(Properties p, String k) {
        return lng(p, k, 0);
    }

    private static long lng(Properties p, String k, long or) {
        String v = p.getProperty(k);
        return v == null ? or : Long.parseLong(v.trim());
    }

    private static double dbl(Properties p, String k) {
        return dbl(p, k, 0);
    }

    private static double dbl(Properties p, String k, double or) {
        String v = p.getProperty(k);
        return v == null ? or : Double.parseDouble(v.trim());
    }

    private static String ints(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) b.append(i == 0 ? "" : " ").append(a[i]);
        return b.toString();
    }

    private static int[] ints(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        String[] parts = s.trim().split("\\s+");
        int[] a = new int[parts.length];
        for (int i = 0; i < parts.length; i++) a[i] = Integer.parseInt(parts[i]);
        return a;
    }
}

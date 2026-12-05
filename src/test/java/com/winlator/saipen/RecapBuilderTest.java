package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

public class RecapBuilderTest {
    private static final ZoneId ZONE = ZoneOffset.UTC;

    private static DrawingStats.Day day(int strokes, double minutes, int hour) {
        DrawingStats.Day d = new DrawingStats.Day();
        d.strokes = strokes;
        d.activeSeconds = minutes * 60;
        d.penSeconds = minutes * 30;
        d.sessions = 1;
        d.longestSession = minutes * 60;
        if (hour >= 0) {
            d.hourly = new double[24];
            d.hourly[hour] = minutes * 60;
        }
        return d;
    }

    private static long at(LocalDate d, int hour) {
        return LocalDateTime.of(d, java.time.LocalTime.of(hour, 0)).atZone(ZONE).toInstant().toEpochMilli();
    }

    private static CanvasTime.Canvas canvas(LocalDate d, int hour, int strokes, double seconds) {
        CanvasTime.Canvas c = new CanvasTime.Canvas();
        add(c, d, hour, strokes, seconds);
        return c;
    }

    private static void add(CanvasTime.Canvas c, LocalDate d, int hour, int strokes, double seconds) {
        CanvasTime.Session s = new CanvasTime.Session();
        s.start = at(d, hour);
        s.end = s.start + (long) (seconds * 1000);
        s.strokes = strokes;
        s.seconds = seconds;
        c.sessions.add(s);
        c.strokes += strokes;
        c.seconds += seconds;
        c.last = Math.max(c.last, s.end);
    }

    private static RecapBuilder.Sources sources(Map<String, DrawingStats.Day> days) {
        RecapBuilder.Sources s = new RecapBuilder.Sources();
        s.days = days;
        s.zone = ZONE;
        return s;
    }

    @Test
    public void monthAddsUpItsDaysOnly() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2027-10-31", day(50, 30, 20));
        days.put("2027-11-01", day(100, 60, 21));
        days.put("2027-11-02", day(10, 10, 9));
        days.put("2027-11-15", day(200, 120, 22));
        days.put("2027-12-01", day(70, 40, 20));
        Recap r = RecapBuilder.month(sources(days), YearMonth.of(2027, 11));
        assertEquals(Recap.Kind.MONTH, r.kind);
        assertEquals("2027-11", r.id());
        assertEquals(LocalDate.of(2027, 11, 30), r.to);
        assertEquals(310, r.strokes);
        assertEquals(190 * 60, r.seconds, 0.01);
        assertEquals(3, r.days);
        assertEquals(LocalDate.of(2027, 11, 15), r.bestDay);
        assertEquals(120 * 60, r.bestDaySeconds, 0.01);
        assertEquals(2, r.streak);
        assertEquals(LocalDate.of(2027, 11, 1), r.streakFrom);
        assertEquals(Recap.When.EVENING, r.when);
        assertEquals(22, r.peakHour);
        assertEquals(DayOfWeek.MONDAY, r.weekday);   /* 15 Nov 2027 */
        assertEquals(30 * 60, r.previousSeconds, 0.01);
        assertTrue(r.isShort());
        assertTrue(r.bars.isEmpty());
    }

    @Test
    public void streakCrossingTheRangeEdgeCountsOnlyInside() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        for (int d = 25; d <= 31; d++) days.put("2027-10-" + d, day(1, 5, -1));
        days.put("2027-11-01", day(1, 5, -1));
        days.put("2027-11-02", day(1, 5, -1));
        Recap r = RecapBuilder.month(sources(days), YearMonth.of(2027, 11));
        assertEquals(2, r.streak);
        assertNull(r.when);
        assertEquals(-1, r.peakHour);
    }

    @Test
    public void nothingDrawnIsAnEmptyRecap() {
        Recap r = RecapBuilder.build(sources(new TreeMap<>()), Recap.Kind.CUSTOM,
            LocalDate.of(2027, 3, 3), LocalDate.of(2027, 3, 9));
        assertTrue(r.isEmpty());
        assertEquals(0, r.seconds, 0);
        assertNull(r.bestDay);
        assertNull(r.weekday);
        assertEquals("2027-03-03_2027-03-09", r.id());
    }

    @Test
    public void reversedDatesAreTurnedRound() {
        Recap r = RecapBuilder.build(sources(new TreeMap<>()), Recap.Kind.CUSTOM,
            LocalDate.of(2027, 3, 9), LocalDate.of(2027, 3, 3));
        assertEquals(LocalDate.of(2027, 3, 3), r.from);
        assertEquals(7, r.length());
    }

    @Test
    public void oneDayRange() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2027-03-05", day(40, 25, 3));
        Recap r = RecapBuilder.build(sources(days), Recap.Kind.CUSTOM, LocalDate.of(2027, 3, 5), LocalDate.of(2027, 3, 5));
        assertEquals(1, r.length());
        assertEquals(1, r.streak);
        assertEquals(Recap.When.NIGHT, r.when);
    }

    @Test
    public void yearIsTheWholeYearWithMonthBars() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2027-01-10", day(10, 60, 10));
        days.put("2027-06-10", day(10, 120, 10));
        days.put("2027-12-10", day(10, 500, 10));
        Recap r = RecapBuilder.year(sources(days), 2027);
        assertEquals("2027", r.id());
        assertEquals(LocalDate.of(2027, 12, 31), r.to);
        assertEquals(680 * 60, r.seconds, 0.01);
        assertFalse(r.isShort());
        assertEquals(12, r.bars.size());
        assertFalse(r.barsByYear);
        assertEquals("2027-01", r.bars.get(0).label);
        assertEquals(120 * 60, r.bars.get(5).seconds, 0.01);
        assertEquals(Recap.When.MORNING, r.when);
        assertEquals(-1, r.previousSeconds, 0);
    }

    @Test
    public void everythingStartsAtTheFirstDayAndBarsByYearWhenLong() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2026-11-20", day(10, 60, 14));
        days.put("2029-02-01", day(10, 60, 14));
        Recap r = RecapBuilder.everything(sources(days), LocalDate.of(2029, 3, 1));
        assertEquals(Recap.Kind.ALL, r.kind);
        assertEquals(LocalDate.of(2026, 11, 20), r.from);
        assertEquals("all_2029-03-01", r.id());
        assertTrue(r.barsByYear);
        assertEquals(4, r.bars.size());
        assertEquals("2026", r.bars.get(0).label);
        assertEquals(Recap.When.DAY, r.when);
    }

    @Test
    public void everythingWithNothingIsJustToday() {
        Recap r = RecapBuilder.everything(sources(new TreeMap<>()), LocalDate.of(2027, 5, 5));
        assertEquals(LocalDate.of(2027, 5, 5), r.from);
        assertTrue(r.isEmpty());
    }

    @Test
    public void topDrawingsNewOnesAndTheDayPerDrawingStarted() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2026-11-01", day(10, 60, 12));
        days.put("2027-11-02", day(10, 60, 12));
        RecapBuilder.Sources s = sources(days);
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        CanvasTime.Canvas old = canvas(LocalDate.of(2027, 10, 1), 10, 5, 600);
        add(old, LocalDate.of(2027, 11, 3), 10, 30, 1800);
        canvases.put("comics/old.sai2", old);
        canvases.put("hand.sai2", canvas(LocalDate.of(2027, 11, 5), 10, 50, 3600));
        canvases.put("D:/art/small.sai2", canvas(LocalDate.of(2027, 11, 6), 10, 2, 60));
        canvases.put(":NewCanvas1", canvas(LocalDate.of(2027, 11, 6), 10, 99, 9000));
        canvases.put("elsewhen.sai2", canvas(LocalDate.of(2027, 9, 6), 10, 99, 9000));
        s.canvases = canvases;
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 11));
        assertEquals(3, r.drawingsWorkedOn);
        assertEquals(2, r.newDrawings);   /* hand and small: old began in October */
        assertEquals("hand", r.top.get(0).name);
        assertEquals(3600, r.top.get(0).seconds, 0.01);
        assertEquals("old", r.top.get(1).name);
        assertEquals(1800, r.top.get(1).seconds, 0.01);
        assertEquals("small", r.top.get(2).name);
        assertNull(r.perDrawingSince);

        Recap all = RecapBuilder.everything(s, LocalDate.of(2027, 12, 1));
        assertEquals(LocalDate.of(2026, 11, 1), all.from);
        assertEquals(LocalDate.of(2027, 9, 6), all.perDrawingSince);
    }

    @Test
    public void drawingAwards() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        /* "long": the most time, in one 50-minute sitting on one day */
        canvases.put("long.sai2", canvas(LocalDate.of(2027, 11, 20), 10, 100, 3000));
        /* "often": four days, three of them in a row, the most strokes */
        CanvasTime.Canvas often = canvas(LocalDate.of(2027, 11, 1), 10, 200, 300);
        add(often, LocalDate.of(2027, 11, 2), 10, 200, 300);
        add(often, LocalDate.of(2027, 11, 3), 10, 200, 300);
        add(often, LocalDate.of(2027, 11, 9), 10, 200, 300);
        add(often, LocalDate.of(2027, 10, 31), 10, 900, 300);   /* October: not counted */
        canvases.put("often.sai2", often);
        s.canvases = canvases;
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 11));
        assertEquals("long", r.top.get(0).name);
        assertEquals(4, r.awards.size());
        assertEquals(Recap.AwardKind.MOST_DAYS, r.awards.get(0).kind);
        assertEquals("often", r.awards.get(0).name);
        assertEquals(4, r.awards.get(0).value, 0);
        assertEquals(Recap.AwardKind.IN_A_ROW, r.awards.get(1).kind);
        assertEquals("often", r.awards.get(1).name);
        assertEquals(3, r.awards.get(1).value, 0);
        assertEquals(Recap.AwardKind.MOST_STROKES, r.awards.get(2).kind);
        assertEquals(800, r.awards.get(2).value, 0);
        assertEquals(Recap.AwardKind.LONGEST_SITTING, r.awards.get(3).kind);
        assertEquals("long", r.awards.get(3).name);
        assertEquals(3000, r.awards.get(3).value, 0.01);

        Recap back = Recap.read(r.write());
        assertEquals(4, back.awards.size());
        assertEquals("often", back.awards.get(1).name);
        assertEquals(Recap.AwardKind.LONGEST_SITTING, back.awards.get(3).kind);
    }

    @Test
    public void noAwardsForOneDrawingOrNothingToSay() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        canvases.put("only.sai2", canvas(LocalDate.of(2027, 11, 20), 10, 100, 3000));
        s.canvases = canvases;
        assertTrue(RecapBuilder.month(s, YearMonth.of(2027, 11)).awards.isEmpty());
        /* two drawings, one day each, short sittings: only the strokes say something */
        canvases.put("other.sai2", canvas(LocalDate.of(2027, 11, 21), 10, 5, 120));
        canvases.put("only.sai2", canvas(LocalDate.of(2027, 11, 20), 10, 100, 300));
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 11));
        assertEquals(1, r.awards.size());
        assertEquals(Recap.AwardKind.MOST_STROKES, r.awards.get(0).kind);
        assertEquals("only", r.awards.get(0).name);
    }

    @Test
    public void atMostFiveTopDrawings() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        for (int i = 0; i < 8; i++) canvases.put("d" + i + ".sai2", canvas(LocalDate.of(2027, 4, 2), 10, 5, 100 + i));
        s.canvases = canvases;
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 4));
        assertEquals(5, r.top.size());
        assertEquals(8, r.drawingsWorkedOn);
        assertEquals("d7", r.top.get(0).name);
    }

    @Test
    public void referencePicturesAreNoDrawings() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        CanvasTime.Canvas ref = canvas(LocalDate.of(2027, 4, 2), 10, 50, 5000);
        ref.first = 7;
        canvases.put("references/lamp.png", ref);
        CanvasTime.Canvas deep = canvas(LocalDate.of(2027, 4, 2), 10, 50, 5000);
        deep.first = 8;
        canvases.put("References/photos/kettle.jpg", deep);
        CanvasTime.Canvas mine = canvas(LocalDate.of(2027, 4, 2), 10, 5, 100);
        mine.first = 9;
        canvases.put("comics/References page.sai2", mine);
        s.canvases = canvases;
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 4));
        assertEquals(1, r.drawingsWorkedOn);
        assertEquals("References page", r.top.get(0).name);
        assertEquals(1, r.pics.size());
    }

    @Test
    public void picturesForEveryDrawingWorkedOnMostTimeFirstWithAKnownFirstStroke() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        for (int i = 0; i < 30; i++) {
            CanvasTime.Canvas c = canvas(LocalDate.of(2027, 4, 2), 10, 5, 100 + i);
            c.first = i == 29 ? 0 : 1000 + i;   /* d29: first stroke not known, no picture */
            canvases.put("d" + i + ".sai2", c);
        }
        CanvasTime.Canvas other = canvas(LocalDate.of(2027, 5, 2), 10, 5, 999);
        other.first = 5;
        canvases.put("may.sai2", other);
        s.canvases = canvases;
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 4));
        assertEquals(29, r.pics.size());   /* every one with a known first stroke, no cap */
        assertEquals("d28.sai2", r.pics.get(0).key);
        assertEquals(1028, r.pics.get(0).first);
        assertEquals(1028, r.firstOf("d28.sai2"));
        for (Recap.Pic p : r.pics) assertTrue(p.first > 0 && !p.key.equals("may.sai2"));
    }

    @Test
    public void timelapsesAndBrushesInTheRange() {
        RecapBuilder.Sources s = sources(new TreeMap<>());
        Map<String, List<Long>> t = new HashMap<>();
        t.put("a", Arrays.asList(at(LocalDate.of(2027, 4, 2), 10), at(LocalDate.of(2027, 4, 3), 10)));
        t.put("b", Arrays.asList(at(LocalDate.of(2027, 3, 31), 23)));
        t.put("c", Arrays.asList(at(LocalDate.of(2027, 4, 30), 23), at(LocalDate.of(2027, 5, 1), 0)));
        s.timelapses = t;
        List<BrushAdds.Entry> adds = new ArrayList<>();
        adds.add(new BrushAdds.Entry(LocalDate.of(2027, 4, 9), new int[] {10, 0, 3, 1}));
        adds.add(new BrushAdds.Entry(LocalDate.of(2027, 5, 9), new int[] {99, 0, 0, 0}));
        s.brushAdds = adds;
        s.brushesInSai = new int[] {300, 400, 500, 600};
        Recap r = RecapBuilder.month(s, YearMonth.of(2027, 4));
        assertEquals(2, r.timelapseDrawings);
        assertEquals(3, r.timelapseSessions);
        assertArrayEquals(new int[] {10, 0, 3, 1}, r.brushesAdded);
        assertArrayEquals(new int[] {300, 400, 500, 600}, r.brushesInSai);
        assertNull(RecapBuilder.month(s, YearMonth.of(2027, 6)).brushesAdded);
    }

    @Test
    public void partsOfTheDay() {
        assertEquals(Recap.When.NIGHT, RecapBuilder.part(0));
        assertEquals(Recap.When.NIGHT, RecapBuilder.part(4));
        assertEquals(Recap.When.MORNING, RecapBuilder.part(5));
        assertEquals(Recap.When.MORNING, RecapBuilder.part(11));
        assertEquals(Recap.When.DAY, RecapBuilder.part(12));
        assertEquals(Recap.When.EVENING, RecapBuilder.part(17));
        assertEquals(Recap.When.EVENING, RecapBuilder.part(23));
    }

    @Test
    public void names() {
        assertEquals("hand", RecapBuilder.name("comics/hand.sai2"));
        assertEquals("hand", RecapBuilder.name("D:/art/hand.sai2"));
        assertEquals("a.b", RecapBuilder.name("a.b.psd"));
        assertEquals("noext", RecapBuilder.name("noext"));
    }

    /** The file's lines without the date comment, in order. */
    private static java.util.SortedSet<String> lines(String text) {
        java.util.SortedSet<String> out = new java.util.TreeSet<>();
        for (String l : text.split("\n")) if (!l.startsWith("#")) out.add(l.trim());
        return out;
    }

    @Test
    public void writtenAndReadBackTheSame() {
        Map<String, DrawingStats.Day> days = new TreeMap<>();
        days.put("2027-01-10", day(10, 60, 22));
        days.put("2027-06-10", day(10, 120, 22));
        RecapBuilder.Sources s = sources(days);
        Map<String, CanvasTime.Canvas> canvases = new HashMap<>();
        canvases.put("x/Händ = 1.sai2", canvas(LocalDate.of(2027, 6, 10), 22, 5, 600));
        s.canvases = canvases;
        s.brushesInSai = new int[] {1, 2, 3, 4};
        Recap r = RecapBuilder.year(s, 2027);
        r.madeAt = 1234;
        r.thin = true;
        Recap back = Recap.read(r.write());
        assertNotNull(back);
        assertEquals(lines(r.write()), lines(back.write()));
        assertEquals("Händ = 1", back.top.get(0).name);
        assertEquals(Recap.When.EVENING, back.when);
        assertEquals(12, back.bars.size());
        assertNull(back.brushesAdded);
        assertTrue(back.thin);
        assertArrayEquals(new int[] {1, 2, 3, 4}, back.brushesInSai);
        assertNull(Recap.read("not a recap"));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class RecapScheduleTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void firstWednesdayOfDecember() {
        assertEquals(LocalDate.of(2024, 12, 4), RecapSchedule.yearDay(2024));   /* Spotify's */
        assertEquals(LocalDate.of(2025, 12, 3), RecapSchedule.yearDay(2025));   /* Spotify's */
        assertEquals(LocalDate.of(2027, 12, 1), RecapSchedule.yearDay(2027));
        assertEquals(LocalDate.of(2028, 12, 6), RecapSchedule.yearDay(2028));
    }

    @Test
    public void monthDueOnceAfterItEnds() {
        assertEquals(YearMonth.of(2027, 10), RecapSchedule.monthDue(LocalDate.of(2027, 11, 1), null));
        assertEquals(YearMonth.of(2027, 10), RecapSchedule.monthDue(LocalDate.of(2027, 11, 20), "2027-09"));
        assertNull(RecapSchedule.monthDue(LocalDate.of(2027, 11, 20), "2027-10"));
        assertEquals(YearMonth.of(2027, 12), RecapSchedule.monthDue(LocalDate.of(2028, 1, 1), "2027-11"));
        assertEquals(YearMonth.of(2027, 10), RecapSchedule.monthDue(LocalDate.of(2027, 11, 1), "rubbish"));
    }

    @Test
    public void yearDueFromTheFirstWednesdayUntilMidJanuary() {
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2027, 11, 30), 0));
        assertEquals(2027, RecapSchedule.yearDue(LocalDate.of(2027, 12, 1), 0));
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2027, 12, 20), 2027));
        assertEquals(2027, RecapSchedule.yearDue(LocalDate.of(2028, 1, 15), 2026));
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2028, 1, 16), 2026));
        /* not before 2027: the feature came in December 2026 */
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2026, 12, 4), 0));
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2027, 1, 5), 0));
        assertEquals(2028, RecapSchedule.yearDue(LocalDate.of(2028, 12, 6), 2027));
        assertEquals(0, RecapSchedule.yearDue(LocalDate.of(2028, 12, 5), 2027));
    }

    @Test
    public void worthIt() {
        Recap m = new Recap();
        m.seconds = 29 * 60;
        assertFalse(RecapSchedule.monthWorth(m));
        m.seconds = 30 * 60;
        assertTrue(RecapSchedule.monthWorth(m));

        Map<String, DrawingStats.Day> days = new TreeMap<>();
        DrawingStats.Day d = new DrawingStats.Day();
        d.strokes = 1;
        d.activeSeconds = 6 * 3600;
        days.put("2027-03-01", d);
        Recap y = new Recap();
        y.from = LocalDate.of(2027, 1, 1);
        y.to = LocalDate.of(2027, 11, 30);
        y.seconds = 6 * 3600;
        assertFalse(RecapSchedule.yearWorth(y, days));   /* one month only */
        days.put("2027-04-01", d);
        assertTrue(RecapSchedule.yearWorth(y, days));
        y.seconds = 4 * 3600;
        assertFalse(RecapSchedule.yearWorth(y, days));
    }

    @Test
    public void cardDays() {
        Recap m = new Recap();
        m.kind = Recap.Kind.MONTH;
        m.from = LocalDate.of(2027, 11, 1);
        m.to = LocalDate.of(2027, 11, 30);
        assertEquals(LocalDate.of(2027, 12, 14), RecapSchedule.cardUntil(m));
        Recap y = new Recap();
        y.kind = Recap.Kind.YEAR;
        y.from = LocalDate.of(2027, 1, 1);
        y.to = LocalDate.of(2027, 11, 30);
        assertEquals(LocalDate.of(2028, 1, 15), RecapSchedule.cardUntil(y));
    }

    @Test
    public void storeKeepsListsAndDeletes() {
        RecapStore store = new RecapStore(tmp.getRoot());
        assertTrue(store.list().isEmpty());
        Recap month = new Recap();
        month.kind = Recap.Kind.MONTH;
        month.from = LocalDate.of(2027, 11, 1);
        month.to = LocalDate.of(2027, 11, 30);
        Recap year = new Recap();
        year.kind = Recap.Kind.YEAR;
        year.from = LocalDate.of(2027, 1, 1);
        year.to = LocalDate.of(2027, 11, 30);
        Recap older = new Recap();
        older.kind = Recap.Kind.CUSTOM;
        older.from = LocalDate.of(2027, 3, 3);
        older.to = LocalDate.of(2027, 3, 9);
        assertTrue(store.save(month));
        assertTrue(store.save(older));
        assertTrue(store.save(year));
        assertTrue(store.has("2027-11"));
        List<Recap> list = store.list();
        assertEquals(3, list.size());
        assertEquals("2027", list.get(0).id());
        assertEquals("2027-11", list.get(1).id());
        assertEquals("2027-03-03_2027-03-09", list.get(2).id());
        store.delete("2027-11");
        assertFalse(store.has("2027-11"));
        assertEquals(2, store.list().size());
    }

    @Test
    public void brushLog() throws Exception {
        File f = new File(tmp.getRoot(), BrushAdds.FILE);
        assertNull(BrushAdds.load(f));
        assertTrue(BrushAdds.append(f, LocalDate.of(2027, 3, 5), new int[] {12, 0, 4, 0}));
        assertTrue(BrushAdds.append(f, LocalDate.of(2027, 3, 6), new int[] {0, 0, 0, 0}));   /* nothing: no line */
        assertTrue(BrushAdds.append(f, LocalDate.of(2027, 4, 1), new int[] {1, 2, 3, 4}));
        List<BrushAdds.Entry> all = BrushAdds.load(f);
        assertEquals(2, all.size());
        assertArrayEquals(new int[] {13, 2, 7, 4}, BrushAdds.between(all, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)));
        assertArrayEquals(new int[] {12, 0, 4, 0}, BrushAdds.between(all, LocalDate.of(2027, 3, 5), LocalDate.of(2027, 3, 5)));
        assertNull(BrushAdds.between(all, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 31)));
        assertNull(BrushAdds.parse("# comment"));
        assertNull(BrushAdds.parse("garbage 1 2"));
        /* six folders to four kinds: the three brush shape folders together */
        assertArrayEquals(new int[] {1, 2, 4 + 5 + 6, 3}, BrushAdds.fromFolders(new int[] {1, 2, 3, 4, 5, 6, 99}));
    }
}

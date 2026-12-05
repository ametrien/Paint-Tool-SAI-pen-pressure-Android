package com.winlator.saipen;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

/**
 * When the recaps come by themselves:
 * - a month's on the 1st of the next month (or the next time SAI Pen opens),
 *   if there was at least half an hour of drawing in it;
 * - the year's on 1 January of the next year, for everyone (the first one,
 *   2026's, on 1 January 2027; owner, 2026-12-05). A year with less than 5
 *   hours over 2 months still gets one, marked thin: it just says so.
 *   December's month recap is left out then: the year covers it.
 * The start screen shows a card for a new one for a while (cardUntil).
 * A recap someone makes by hand (Make a recap now) has no such rules.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class RecapSchedule {
    private RecapSchedule() {}

    /** No yearly recap before this year's (2026's, on 1 January 2027). */
    public static final int FIRST_YEAR = 2026;
    public static final double MONTH_MIN_SECONDS = 30 * 60;
    public static final double YEAR_MIN_SECONDS = 5 * 3600;
    public static final int YEAR_MIN_MONTHS = 2;
    /** A month's card stays this many days into the next month at most. */
    public static final int MONTH_CARD_DAYS = 14;

    /** 1 January of the next year: the day the year's recap opens. */
    public static LocalDate yearDay(int year) {
        return LocalDate.of(year + 1, 1, 1);
    }

    /** The month whose recap is due (the one before today's), or null when
     *  `checked` ("2027-10", or null when never) already covers it. */
    public static YearMonth monthDue(LocalDate today, String checked) {
        YearMonth due = YearMonth.from(today).minusMonths(1);
        if (checked != null) {
            try {
                if (!YearMonth.parse(checked).isBefore(due)) return null;
            }
            catch (RuntimeException ignored) {}
        }
        return due;
    }

    /** The year whose recap is due, or 0: last year's, all through January,
     *  once (`checked` is the last year done). */
    public static int yearDue(LocalDate today, int checked) {
        int last = today.getYear() - 1;
        if (today.getMonthValue() == 1 && last >= FIRST_YEAR && checked < last) return last;
        return 0;
    }

    /** December's month recap is not made when the year's comes with it. */
    public static boolean monthLeftForYear(YearMonth month, int yearDue) {
        return yearDue > 0 && month.getYear() == yearDue && month.getMonthValue() == 12;
    }

    public static boolean monthWorth(Recap r) {
        return r.seconds >= MONTH_MIN_SECONDS;
    }

    public static boolean yearWorth(Recap r, Map<String, DrawingStats.Day> days) {
        if (r.seconds < YEAR_MIN_SECONDS) return false;
        java.util.Set<String> months = new java.util.HashSet<>();
        for (Map.Entry<String, DrawingStats.Day> e : days.entrySet()) {
            String k = e.getKey();
            if (e.getValue().strokes <= 0 || k.length() < 7) continue;
            try {
                LocalDate d = LocalDate.parse(k);
                if (!d.isBefore(r.from) && !d.isAfter(r.to)) months.add(k.substring(0, 7));
            }
            catch (RuntimeException ignored) {}
        }
        return months.size() >= YEAR_MIN_MONTHS;
    }

    /** The last day the start screen shows the card for this recap. */
    public static LocalDate cardUntil(Recap r) {
        if (r.kind == Recap.Kind.YEAR) return LocalDate.of(r.from.getYear() + 1, 1, 31);
        if (r.kind == Recap.Kind.MONTH) return r.to.plusDays(MONTH_CARD_DAYS);
        return r.to;
    }
}

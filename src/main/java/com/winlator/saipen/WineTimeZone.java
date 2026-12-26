package com.winlator.saipen;

/**
 * SAI's start: every program of Wine's finds the time zone at once.
 *
 * A Windows program asks for the time zone while it starts. Wine then goes through
 * the registry's list of the world's 139 zones, by the alphabet, until one fits,
 * and asks its server eight or nine things about each. Winlator gives Wine no time
 * zone, so inside it is always UTC, and what fits is always the 50th of the list,
 * Greenwich Standard Time: 442 questions with the same answer, in each of the seven
 * programs of SAI's start (counted on a Mac, 2026-12-26).
 *
 * So the list gets a copy of that zone under a name that comes first: 19 questions.
 * Nothing leaves the list. If Wine has another zone after all (somebody set TZ in
 * the container's variables), the copy does not fit, and Wine goes on as before.
 *
 * THE TRAP: Wine sorts the list by name, whatever the order in the file is. The copy
 * is only first as long as its name comes before "Afghanistan Standard Time".
 *
 * For SAI the time is the same: the hours and the zone's names are copied too. Only
 * TimeZoneKeyName in System\CurrentControlSet\Control\TimeZoneInformation, which
 * Wine writes at every start, says the copy's name.
 *
 * A start the old way, and any program other than SAI, has Wine's own list
 * (StartHelp.oldWay). No Android types: the JVM tests run it.
 */
final class WineTimeZone {
    /** Speed tests only, no switch in the app: 0 Wine searches the list as before.
     *      adb shell setprop debug.saipen.wine_zone 0 */
    static final String PROP = "debug.saipen.wine_zone";

    private static final String ZONES = "[Software\\\\Microsoft\\\\Windows NT\\\\CurrentVersion\\\\Time Zones\\\\";
    private static final String FITS = ZONES + "Greenwich Standard Time]";
    private static final String COPY = ZONES + "A Greenwich Standard Time]";

    private WineTimeZone() {}

    /** Is the copy in Wine's system.reg? */
    static boolean isFirst(String systemReg) {
        return head(systemReg, COPY) >= 0;
    }

    /** system.reg with the copy, or without it. The same string when there is nothing to change. */
    static String apply(String systemReg, boolean first) {
        int copy = head(systemReg, COPY);
        if (first == copy >= 0) return systemReg;
        if (!first) return systemReg.substring(0, copy) + systemReg.substring(end(systemReg, copy));
        int fits = head(systemReg, FITS);
        if (fits < 0) return systemReg;                  /* another Wine */
        String zone = systemReg.substring(fits + FITS.length(), end(systemReg, fits));
        return systemReg.substring(0, fits) + COPY + zone + (zone.endsWith("\n") ? "" : "\n") + systemReg.substring(fits);
    }

    /** Where the section's line starts, or -1. */
    private static int head(String reg, String section) {
        if (reg.startsWith(section)) return 0;
        int nl = reg.indexOf("\n" + section);
        return nl < 0 ? -1 : nl + 1;
    }

    /** Where the next section starts, or the end of the file. */
    private static int end(String reg, int head) {
        int nl = reg.indexOf("\n[", head);
        return nl < 0 ? reg.length() : nl + 1;
    }
}

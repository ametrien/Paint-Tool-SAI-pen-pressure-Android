package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

/** On the settings Wine starts with in Winlator (winlator-start.reg). */
public class WineTimeZoneTest {
    private static final String ZONES = "[Software\\\\Microsoft\\\\Windows NT\\\\CurrentVersion\\\\Time Zones\\\\";
    private static final String FITS = ZONES + "Greenwich Standard Time]", COPY = ZONES + "A Greenwich Standard Time]";

    private String wines;

    @Before
    public void read() throws Exception {
        try (InputStream in = WineTimeZoneTest.class.getResourceAsStream("/winlator-start.reg")) {
            wines = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(wines.contains("\n" + FITS));
    }

    private static String section(String reg, String head) {
        int at = reg.indexOf(head);
        int end = reg.indexOf("\n[", at);
        return reg.substring(at, end < 0 ? reg.length() : end + 1);
    }

    /** The zones in Wine's order: it sorts them by name, and capital letters count as small ones. */
    private static List<String> inWinesOrder(String reg) {
        List<String> names = new ArrayList<>();
        for (String line : reg.split("\n")) {
            if (line.startsWith(ZONES)) names.add(line.substring(ZONES.length(), line.indexOf(']')).split("\\\\")[0]);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    private static void theFirstOneFits(String wines) {
        assertNotEquals("Greenwich Standard Time", inWinesOrder(wines).get(0));
        String reg = WineTimeZone.apply(wines, true);
        assertEquals("A Greenwich Standard Time", inWinesOrder(reg).get(0));
        assertEquals("all others are still there", inWinesOrder(wines), inWinesOrder(reg).subList(1, inWinesOrder(reg).size()));
        assertEquals("the same time, the same names", section(wines, FITS).substring(FITS.length()),
            section(reg, COPY).substring(COPY.length()));
        assertEquals("and nothing else", wines, reg.replace(section(reg, COPY), ""));
    }

    @Test
    public void theFirstOneFits() {
        theFirstOneFits(wines);
    }

    /** All 139, if there is a whole system.reg to try (not in the repository: 3 MB of Wine's). */
    @Test
    public void alsoInAWholeFile() throws Exception {
        String file = System.getenv("SAIPEN_SYSTEM_REG");
        org.junit.Assume.assumeTrue(file != null && !file.isEmpty());
        theFirstOneFits(new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8));
    }

    @Test
    public void nothingToWriteWhenItIsSoAlready() {
        assertSame(wines, WineTimeZone.apply(wines, false));
        assertFalse(WineTimeZone.isFirst(wines));
        String reg = WineTimeZone.apply(wines, true);
        assertSame(reg, WineTimeZone.apply(reg, true));
        assertTrue(WineTimeZone.isFirst(reg));
    }

    @Test
    public void theOldWayHasWinesOwnList() {
        assertEquals(wines, WineTimeZone.apply(WineTimeZone.apply(wines, true), false));
    }

    @Test
    public void anotherWineWithoutThatZone() {
        String other = wines.replace(FITS, ZONES + "Another Standard Time]");
        assertSame(other, WineTimeZone.apply(other, true));
        assertSame("", WineTimeZone.apply("", true));
    }

    @Test
    public void atTheVeryStartOrEndOfTheFile() {
        String only = section(wines, FITS).trim();
        String reg = WineTimeZone.apply(only, true);
        assertEquals(COPY + only.substring(FITS.length()) + "\n" + only, reg);
        assertEquals(only, WineTimeZone.apply(reg, false));
        assertEquals("the copy last", only + "\n", WineTimeZone.apply(only + "\n" + COPY + only.substring(FITS.length()), false));
    }

    /** The path in a value is not the section. */
    @Test
    public void onlyAtTheStartOfALine() {
        String odd = "\"x\"=\"" + COPY + "\"\n" + wines;
        assertFalse(WineTimeZone.isFirst(odd));
        assertEquals("\"x\"=\"" + COPY + "\"\n" + WineTimeZone.apply(wines, true), WineTimeZone.apply(odd, true));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.winlator.core.ProcessHelper;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.Before;
import org.junit.Test;

/** On the settings Wine starts with in Winlator (container_pattern.tzst's system.reg,
 *  trimmed to what starts with Wine, its controller driver and three time zones). */
public class WinePartsTest {
    private static final String MENUS = "\"winemenubuilder\"=\"C:\\\\windows\\\\system32\\\\winemenubuilder.exe -a -r\"\n";
    private static final String CONTROLLERS = "\"Service\"=\"winebus\"\n";

    private String shipped;

    @Before
    public void read() throws Exception {
        try (InputStream in = WinePartsTest.class.getResourceAsStream("/winlator-start.reg")) {
            assertNotNull("the fixture is on the test classpath", in);
            shipped = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertEquals(2, shipped.split(MENUS.replace("\\", "\\\\"), -1).length);
        assertEquals(2, shipped.split(CONTROLLERS, -1).length);
    }

    @Test
    public void takesTwoLinesOutAndNothingElse() {
        assertEquals(shipped.replace(MENUS, "").replace(CONTROLLERS, ""), WineParts.apply(shipped, WineParts.ALL));
    }

    @Test
    public void eachOnItsOwn() {
        assertEquals(shipped.replace(MENUS, ""), WineParts.apply(shipped, WineParts.MENUS));
        assertEquals(shipped.replace(CONTROLLERS, ""), WineParts.apply(shipped, WineParts.CONTROLLERS));
        assertSame("start.exe is not in there", shipped, WineParts.apply(shipped, WineParts.STARTER));
    }

    @Test
    public void nothingToWriteWhenItIsSoAlready() {
        String less = WineParts.apply(shipped, WineParts.ALL);
        assertSame(less, WineParts.apply(less, WineParts.ALL));
        assertSame(shipped, WineParts.apply(shipped, 0));
    }

    @Test
    public void putsThemBackAsTheyWere() {
        assertEquals(shipped, WineParts.apply(WineParts.apply(shipped, WineParts.ALL), 0));
        assertEquals(shipped.replace(CONTROLLERS, ""),
            WineParts.apply(WineParts.apply(shipped, WineParts.ALL), WineParts.CONTROLLERS));
    }

    /** Drives, the network and the driver's neighbours are not touched. */
    @Test
    public void theRestOfWineStays() {
        String less = WineParts.apply(shipped, WineParts.ALL);
        for (String kept : new String[]{"\"Service\"=\"winehid\"", "drivers\\\\mountmgr.sys", "drivers\\\\nsiproxy.sys",
                                        "drivers\\\\winebus.sys", "\"HardwareId\"=str(7):\"root\\\\winebus\\0\"", "#link"}) {
            assertTrue(kept, shipped.contains(kept));
            assertTrue(kept, less.contains(kept));
        }
        assertFalse(less.contains("winemenubuilder"));
    }

    @Test
    public void aSectionThatIsNotThereIsLeftSo() {
        String other = "WINE REGISTRY Version 2\n\n[Software\\\\Other] 1\n\"Service\"=\"winebus\"\n\"winemenubuilder\"=\"x\"\n";
        assertSame(other, WineParts.apply(other, WineParts.ALL));
        assertSame(other, WineParts.apply(other, 0));
        assertSame("", WineParts.apply("", WineParts.ALL));
    }

    /** The same names elsewhere, also inside another value, are not ours. */
    @Test
    public void onlyInTheirOwnSections() {
        String reg = "[Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\RunServices] 1\n\"a\"=\"\\\"winemenubuilder\\\"=\"\n"
            + "\"other\"=\"stays\"\n\n[Software\\\\X] 2\n\"winemenubuilder\"=\"stays\"\n"
            + "\"text\"=\"[System\\\\ControlSet001\\\\Enum\\\\ROOT\\\\WINE\\\\WINEBUS] 1\"\n\"Service\"=\"winebus\"\n";
        assertSame(reg, WineParts.apply(reg, WineParts.ALL));
    }

    /** The last section of a file, without a line end behind it. */
    @Test
    public void atTheEndOfTheFile() {
        String head = "x\n\n[System\\\\ControlSet001\\\\Enum\\\\ROOT\\\\WINE\\\\WINEBUS] 5\n#time=1\n\"HardwareId\"=str(7):\"a\\0\"";
        String with = head + "\n\"Service\"=\"winebus\"";
        assertEquals(head + "\n", WineParts.apply(with, WineParts.ALL));
        assertEquals(with + "\n", WineParts.apply(head, 0));
    }

    /** What Winlator makes of the start command: Wine gets the program's full name in one piece, backslashes and all. */
    @Test
    public void theDesktopProgramByItsFullName() {
        String rest = " /desktop=nogui,2000x1200 C:\\windows\\winhandler.exe /dir S:\\My\\ SAI \"sai2.exe\"";
        String[] now = ProcessHelper.splitCommand("box64 " + WineParts.desktop(WineParts.ALL, true) + rest);
        String[] before = ProcessHelper.splitCommand("box64 " + WineParts.desktop(0, true) + rest);
        assertEquals("C:\\windows\\system32\\explorer.exe", now[2]);
        assertEquals("explorer", before[2]);
        now[2] = before[2];
        assertArrayEquals(before, now);
        assertEquals("/desktop=nogui,2000x1200", now[3]);
    }

    /** Wine gives up on a full name that is not there: then it looks for it as before. */
    @Test
    public void withoutTheFileAsBefore() {
        assertEquals("wine explorer", WineParts.desktop(WineParts.ALL, false));
        assertEquals("wine explorer", WineParts.desktop(WineParts.MENUS | WineParts.CONTROLLERS, true));
    }
}

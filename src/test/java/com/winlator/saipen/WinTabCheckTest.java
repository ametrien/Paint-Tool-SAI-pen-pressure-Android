package com.winlator.saipen;

import static org.junit.Assert.*;

import com.winlator.saipen.WinTabCheck.State;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;

public class WinTabCheckTest {
    private static final String OPEN = "v=1\nbuild=x\nopen=1\nrecv=0\n", CLOSED = "v=1\r\nopen=0\r\n";

    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    @Test public void openIsSaidOnceAndAtOnce() {
        WinTabCheck c = new WinTabCheck();
        assertEquals(State.OPEN, c.look(2000, false, OPEN));
        assertNull(c.look(60_000, true, null));
    }

    @Test public void noOnlyAfterTheWait() {
        for (String status : new String[] {null, CLOSED}) {
            WinTabCheck c = new WinTabCheck();
            for (long t = 2000; t < WinTabCheck.WAIT_MS; t += 2000) assertNull(c.look(2000, true, status));
            assertEquals(State.NOT_OPEN, c.look(2000, true, status));
            assertNull(c.look(2000, true, status));
        }
    }

    @Test public void timeWithoutSaisMainWindowDoesNotCount() {
        WinTabCheck c = new WinTabCheck();
        assertNull(c.look(600_000, false, null));
        assertNull(c.look(2000, true, null));
    }

    @Test public void openedLateStillCounts() {
        WinTabCheck c = new WinTabCheck();
        assertEquals(State.NOT_OPEN, c.look(WinTabCheck.WAIT_MS, true, null));
        assertEquals(State.OPEN, c.look(2000, true, OPEN));
    }

    @Test public void aSmallWindowOrADialogIsNotTheMainWindow() {
        assertTrue(WinTabCheck.isMain("PaintTool SAI Ver.2", 0, 2000, 1200, 2000, 1200));
        assertFalse(WinTabCheck.isMain("PaintTool SAI Ver.2", 0, 600, 400, 2000, 1200));
        assertFalse(WinTabCheck.isMain("PaintTool SAI Ver.2", 7, 2000, 1200, 2000, 1200));
        assertFalse(WinTabCheck.isMain("Wine", 0, 2000, 1200, 2000, 1200));
    }

    @Test public void theReportsWords() {
        assertEquals("not known yet", WinTabCheck.words(null));
        assertEquals("yes (seen 2026-12-27 22:30)", WinTabCheck.words(WinTabCheck.stored(State.OPEN, "2026-12-27 22:30")));
        assertEquals("NO, SAI had not opened it (seen 2026-12-27 22:30)",
            WinTabCheck.words(WinTabCheck.stored(State.NOT_OPEN, "2026-12-27 22:30")));
    }

    @Test public void theIniThatOverrulesTheOption() {
        assertFalse(WinTabCheck.forcedOff(null));
        assertFalse(WinTabCheck.forcedOff("[PenTablet]\r\n\tAlwaysUseTabletPcApi = no\r\n"));
        assertTrue(WinTabCheck.forcedOff("[PenTablet]\r\n\tAlwaysUseTabletPcApi = yes\r\n"));
        assertTrue(WinTabCheck.forcedOff("AlwaysUseTabletPcApi=Y"));
    }

    @Test public void theLastSessionsStatusGoes() throws Exception {
        File f = tmp.newFile("wt_status.txt");
        Files.write(f.toPath(), OPEN.getBytes());
        WinTabCheck.forget(tmp.getRoot());
        assertFalse(f.exists());
    }

    @Test
    public void theCardReadsWhatWasKept() {
        String no = WinTabCheck.stored(WinTabCheck.State.NOT_OPEN, "2026-12-28 10:15");
        assertEquals(WinTabCheck.State.NOT_OPEN, WinTabCheck.seen(no));
        assertEquals("2026-12-28 10:15", WinTabCheck.when(no));
        assertEquals(WinTabCheck.State.OPEN, WinTabCheck.seen(WinTabCheck.stored(WinTabCheck.State.OPEN, "x")));
        for (String bad : new String[] {null, "", "OPEN", "what 2026"}) {
            assertEquals(WinTabCheck.State.UNKNOWN, WinTabCheck.seen(bad));
            assertEquals("", WinTabCheck.when(bad));
        }
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

public class SaiWindowLogTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File write(String text) throws Exception {
        File c = tmp.newFolder("drive_c");
        Files.write(new File(c, SaiWindowLog.FILE).toPath(), text.getBytes(StandardCharsets.UTF_8));
        return c;
    }

    @Test public void noFileNoLines() throws Exception {
        assertTrue(SaiWindowLog.last(tmp.newFolder("empty"), 5).isEmpty());
        assertTrue(SaiWindowLog.last(null, 5).isEmpty());
    }

    @Test public void lastLinesOldestFirst() throws Exception {
        File c = write("a\nb\nc\n\nd\n");
        assertEquals(Arrays.asList("c", "d"), SaiWindowLog.last(c, 3));
        assertEquals(Arrays.asList("a", "b", "c", "d"), SaiWindowLog.last(c, 10));
    }

    @Test public void winhandlersLineAsWritten() throws Exception {
        File c = write("2026-12-11 13:05:53 SAI: 2 windows; SAI's window waits for an answer; question \"Aborted Works\" BEHIND SAI's window; focus: none\r\n");
        List<String> lines = SaiWindowLog.last(c, SaiWindowLog.REPORT_LINES);
        assertEquals(1, lines.size());
        assertEquals("2026-12-11 13:05:53 SAI: 2 windows; SAI's window waits for an answer; question \"Aborted Works\" BEHIND SAI's window; focus: none", lines.get(0));
    }
}

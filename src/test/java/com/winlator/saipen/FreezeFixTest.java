package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FreezeFixTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** As the DLL writes it (wintab_core.h, wtc_format_barrier after the older lines). */
    private static String status(String barrier) {
        return "v=1\nbuild=Dec 23 2026 21:10:00\nopen=1\nrecv=10\nposted=9\nfetched=8\npmax=8191\nnewscreen=0\nmismatch=0\ntl=none\n" + barrier;
    }

    @Test
    public void everyAnswerOfTheDll() {
        assertEquals("in place", FreezeFix.words(status("barrier=fixed\n")));
        assertEquals("not needed for this SAI", FreezeFix.words(status("barrier=fine\n")));
        assertEquals("NOT in place, this SAI build is not known", FreezeFix.words(status("barrier=unknown\n")));
        assertEquals("NOT in place, SAI's code could not be changed", FreezeFix.words(status("barrier=failed\n")));
        assertEquals("switched off", FreezeFix.words(status("barrier=off\n")));
    }

    @Test
    public void anOlderDllSaysNothing() {
        assertNull(FreezeFix.words(status("")));
        assertNull(FreezeFix.words(""));
        assertNull(FreezeFix.words(null));
    }

    @Test
    public void aWordFromANewerDllIsNotTakenForAnAnswer() {
        assertEquals("?", FreezeFix.words(status("barrier=halfway\n")));
        assertEquals("?", FreezeFix.words(status("barrier=\n")));
        /* only the line's own name counts */
        assertNull(FreezeFix.words("nobarrier=fixed\nx barrier=fixed\n"));
    }

    @Test
    public void windowsLineEndsDoNotMatter() {
        assertEquals("in place", FreezeFix.words("v=1\r\nbarrier=fixed\r\n"));
    }

    @Test
    public void theReportSaysWhatSaisLastStartLeft() throws IOException {
        File c = tmp.newFolder("drive_c");
        assertEquals("not known yet (SAI has not run)", FreezeFix.lastStart(c));
        File f = new File(c, "wt_status.txt");
        Files.write(f.toPath(), status("").getBytes(StandardCharsets.UTF_8));
        assertEquals("not known yet (SAI has not run with this Pen)", FreezeFix.lastStart(c));
        Files.write(f.toPath(), status("barrier=fixed\n").getBytes(StandardCharsets.UTF_8));
        assertEquals("in place", FreezeFix.lastStart(c));
    }
}

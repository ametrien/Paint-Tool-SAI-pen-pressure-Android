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

public class AppSwitchTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File process(File proc, int pid, String comm, String cpuset, String slackNs) throws IOException {
        File d = new File(proc, String.valueOf(pid));
        d.mkdirs();
        write(new File(d, "comm"), comm + "\n");
        if (cpuset != null) write(new File(d, "cpuset"), cpuset + "\n");
        if (slackNs != null) write(new File(d, "timerslack_ns"), slackNs + "\n");
        return d;
    }

    private static void write(File f, String s) throws IOException {
        Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void appAndSaiWithTheirGroups() throws IOException {
        File proc = tmp.newFolder("proc");
        process(proc, 100, "sai.penpress", "/top-app", "50000");
        process(proc, 200, "wineserver", "/top-app", "50000");
        process(proc, 300, "sai2.exe", "/background", "40000000");
        assertEquals("display 90 Hz; app: cpuset /top-app, timer slack 50 µs; SAI: cpuset /background, timer slack 40 ms",
            AppSwitch.words(proc, 100, "sai2.exe", 90.0f));
    }

    @Test
    public void whatCannotBeReadIsAQuestionMark() throws IOException {
        File proc = tmp.newFolder("proc");
        process(proc, 100, "sai.penpress", null, null);
        assertEquals("display ?; app: cpuset ?, timer slack ?; SAI: not running",
            AppSwitch.words(proc, 100, "sai2.exe", 0));
    }

    @Test
    public void saiFoundByItsShortName() throws IOException {
        File proc = tmp.newFolder("proc");
        new File(proc, "self").mkdirs();
        File sai = process(proc, 42, "SAI2.EXE", "/top-app", "50000");
        assertEquals(sai, AppSwitch.processDir(proc, "sai2.exe"));
        assertNull(AppSwitch.processDir(proc, "other.exe"));
    }

    @Test
    public void slackInMicrosecondsOrMilliseconds() {
        assertEquals("50 µs", AppSwitch.slackWords("50000"));
        assertEquals("40 ms", AppSwitch.slackWords("40000000\n"));
        assertEquals("?", AppSwitch.slackWords("x"));
        assertEquals("?", AppSwitch.slackWords(null));
    }
}

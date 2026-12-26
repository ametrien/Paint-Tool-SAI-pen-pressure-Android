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

    /** A process as /proc shows it; `slackNs` too, as a process's own file
     *  (the kernel refuses it to every other thread: words() must not use it). */
    private File process(File proc, int pid, String comm, String cpuset, String cgroup, String slackNs) throws IOException {
        File d = new File(proc, String.valueOf(pid));
        d.mkdirs();
        write(new File(d, "comm"), comm + "\n");
        if (cpuset != null) write(new File(d, "cpuset"), cpuset + "\n");
        if (cgroup != null) write(new File(d, "cgroup"), cgroup);
        if (slackNs != null) write(new File(d, "timerslack_ns"), slackNs + "\n");
        return d;
    }

    /** The reading thread's own folder, /proc/self/task/<tid>. */
    private File ownThread(File proc, String slackNs) throws IOException {
        File d = new File(proc, "self/task/7");
        d.mkdirs();
        if (slackNs != null) write(new File(d, "timerslack_ns"), slackNs + "\n");
        return d;
    }

    private static void write(File f, String s) throws IOException {
        Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8));
    }

    private static final String TOP = "5:schedtune:/top-app\n4:cpu:/top-app\n3:cpuset:/top-app\n0::/uid_10123/pid_100\n";
    private static final String BG = "4:cpu:/background\n3:cpuset:/background\n0::/uid_10123/pid_300\n";

    @Test
    public void appAndSaiWithTheirGroups() throws IOException {
        File proc = tmp.newFolder("proc");
        process(proc, 100, "sai.penpress", "/top-app", TOP, "999");
        process(proc, 200, "wineserver", "/top-app", TOP, "50000");
        process(proc, 300, "sai2.exe", "/background", BG, "40000000");
        File dll = tmp.newFile("wt_status.txt");
        write(dll, "v=1\nbuild=x\nopen=1\nrecv=5000\nposted=1200\nfetched=1180\npmax=4095\nnewscreen=0\n");
        assertEquals("display 90 Hz; app: cpuset /top-app, cpu /top-app, timer slack 50 µs; "
                + "SAI: cpuset /background, cpu /background; pen: tablet open, 1200 packets posted, SAI took 1180",
            AppSwitch.words(proc, 100, ownThread(proc, "50000"), "sai2.exe", 90.0f, dll));
    }

    @Test
    public void theAppsSlackIsTheReadingThreadsOwn() throws IOException {
        File proc = tmp.newFolder("proc");
        /* the main thread's file says 999 ns, but only its own thread may read it */
        process(proc, 100, "sai.penpress", "/background", BG, "999");
        assertEquals("display 60 Hz; app: cpuset /background, cpu /background, timer slack 40 ms; SAI: not running",
            AppSwitch.words(proc, 100, ownThread(proc, "40000000"), "sai2.exe", 60.0f, null));
    }

    @Test
    public void whatCannotBeReadIsAQuestionMark() throws IOException {
        File proc = tmp.newFolder("proc");
        process(proc, 100, "sai.penpress", null, null, null);
        assertEquals("display ?; app: cpuset ?, cpu ?, timer slack ?; SAI: not running",
            AppSwitch.words(proc, 100, ownThread(proc, null), "sai2.exe", 0, new File(proc, "no-such-file")));
    }

    @Test
    public void saiFoundByItsShortName() throws IOException {
        File proc = tmp.newFolder("proc");
        new File(proc, "self").mkdirs();
        File sai = process(proc, 42, "SAI2.EXE", "/top-app", null, "50000");
        assertEquals(sai, AppSwitch.processDir(proc, "sai2.exe"));
        assertNull(AppSwitch.processDir(proc, "other.exe"));
    }

    @Test
    public void cpuGroupFromTheCpuControllerElseSchedtune() {
        assertEquals("cpu /top-app", AppSwitch.cpuGroup(TOP));
        assertEquals("cpu /foreground", AppSwitch.cpuGroup("6:cpu,cpuacct:/foreground\n"));
        assertEquals("cpu /top-app", AppSwitch.cpuGroup("2:cpuctl:/top-app\n"));
        assertEquals("schedtune /background", AppSwitch.cpuGroup("5:schedtune:/background\n3:cpuset:/background\n"));
        assertEquals("cpu ?", AppSwitch.cpuGroup("0::/uid_10123/pid_100\n3:cpuset:/top-app\n"));
        assertEquals("cpu ?", AppSwitch.cpuGroup(null));
        assertEquals("cpu ?", AppSwitch.cpuGroup("garbage"));
    }

    @Test
    public void penCountsFromTheDllStatus() {
        assertEquals("tablet NOT open, 40 packets posted, SAI took 0",
            AppSwitch.dllWords("v=1\nopen=0\nrecv=900\nposted=40\nfetched=0\n"));
        assertEquals("tablet ?, 7 packets posted, SAI took ?", AppSwitch.dllWords("posted=7\n"));
        assertEquals("tablet open, 40 packets posted, SAI took 39",
            AppSwitch.dllWords("v=1\nopen=1\nrecv=900\nposted=40\nfetched=39\npmax=8191\n"));
        assertNull(AppSwitch.dllWords("nothing we know\n"));
        assertNull(AppSwitch.dllWords(null));
    }

    /** A freeze with the fix in place has another cause, so the log and the freeze record both say it. */
    @Test
    public void theFreezeFixComesLast() throws IOException {
        File proc = tmp.newFolder("proc");
        process(proc, 100, "sai.penpress", "/background", BG, "999");
        FreezeFix.started("0.3.8");
        try {
            assertEquals("display 60 Hz; app: cpuset /background, cpu /background, timer slack 40 ms; SAI: not running; freeze fix: NOT in this Box64 (0.3.8)",
                AppSwitch.words(proc, 100, ownThread(proc, "40000000"), "sai2.exe", 60.0f, null));
            assertEquals("pen: ?; freeze fix: NOT in this Box64 (0.3.8)", AppSwitch.penWords());
        }
        finally {
            FreezeFix.started(null);
        }
        assertEquals("pen: ?", AppSwitch.penWords());
    }

    @Test
    public void timeAway() {
        assertEquals("", AppSwitch.awayWords(-1));
        assertEquals(" after 2.5 s away", AppSwitch.awayWords(2500));
        assertEquals(" after 9.9 s away", AppSwitch.awayWords(9940));
        assertEquals(" after 42 s away", AppSwitch.awayWords(42_900));
    }

    @Test
    public void slackInMicrosecondsOrMilliseconds() {
        assertEquals("50 µs", AppSwitch.slackWords("50000"));
        assertEquals("40 ms", AppSwitch.slackWords("40000000\n"));
        assertEquals("?", AppSwitch.slackWords("x"));
        assertEquals("?", AppSwitch.slackWords(null));
    }
}

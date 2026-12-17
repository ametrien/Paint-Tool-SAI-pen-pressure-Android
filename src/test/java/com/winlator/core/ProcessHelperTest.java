package com.winlator.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Winlator's scan of /proc, which stops the Wine processes when the app
 *  leaves the screen and continues them when it comes back. */
public class ProcessHelperTest {
    private static final int APP_PID = 5000;

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static File folder(File proc, String pid) {
        File d = new File(proc, pid);
        d.mkdirs();
        return d;
    }

    private static void write(File f, String text) throws Exception {
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static void process(File proc, String pid, String stat, String cmdline) throws Exception {
        File d = folder(proc, pid);
        write(new File(d, "stat"), stat + "\n");
        if (cmdline != null) write(new File(d, "cmdline"), cmdline);
    }

    private static Map<Integer, ProcessHelper.PStat> byPid(List<ProcessHelper.PStat> list) {
        Map<Integer, ProcessHelper.PStat> m = new TreeMap<>();
        for (ProcessHelper.PStat p : list) m.put(p.pid, p);
        return m;
    }

    /** A fake /proc: the app, its Wine processes and some that are not. */
    private File proc() throws Exception {
        File proc = tmp.newFolder("proc");
        process(proc, "900", "900 (logd) S 1 900 0 0 -1", null);                     /* not ours */
        process(proc, "5000", "5000 (sai.penpress) S 700 700 0 0 -1", null);         /* the app itself */
        process(proc, "5100", "5100 (wineserver) S 5000 5100 0 0 -1",
                "/data/data/sai.penpress/files/imagefs/usr/bin/wineserver\0");
        process(proc, "5200", "5200 (sai2.exe) T 5100 5100 0 0 -1",
                "C:\\Program Files\\SAI2\\sai2.exe\0");
        process(proc, "5600", "5600 (pulseaudio) S 5000 5600 0 0 -1", null);
        folder(proc, "self");                                                       /* not a process number */
        write(new File(proc, "5700"), "");                                          /* not a folder */
        return proc;
    }

    @Test
    public void findsTheWineProcessesAndTheirState() throws Exception {
        Map<Integer, ProcessHelper.PStat> found = byPid(ProcessHelper.getChildProcesses(proc(), APP_PID));
        assertEquals("[5100, 5200, 5600]", found.keySet().toString());

        ProcessHelper.PStat wineserver = found.get(5100);
        assertEquals("the name from cmdline, without its folder", "wineserver", wineserver.name);
        assertEquals(APP_PID, wineserver.parentPID);
        assertEquals(ProcessHelper.PState.SLEEPING, wineserver.state);
        assertTrue(wineserver.guestProcess);

        ProcessHelper.PStat sai = found.get(5200);
        assertEquals("C:\\Program Files\\SAI2\\sai2.exe", sai.name);
        assertEquals("sai2.exe", sai.shortName);
        assertEquals(ProcessHelper.PState.STOPPED, sai.state);
        assertTrue(sai.guestProcess);

        ProcessHelper.PStat pulse = found.get(5600);
        assertEquals("no cmdline: the short name from stat", "pulseaudio", pulse.name);
        assertFalse(pulse.guestProcess);
    }

    @Test
    public void aProcessThatEndedIsSkippedNotEveryProcess() throws Exception {
        File proc = proc();
        /* a taskset listed, then gone before its stat was read */
        folder(proc, "5300");
        /* one whose stat cannot be parsed */
        process(proc, "5400", "5400 (taskset) S gone", null);

        Map<Integer, ProcessHelper.PStat> found = byPid(ProcessHelper.getChildProcesses(proc, APP_PID));
        assertEquals("[5100, 5200, 5600]", found.keySet().toString());
        assertEquals("the stopped SAI is still found, so coming back continues it",
                ProcessHelper.PState.STOPPED, found.get(5200).state);
        assertTrue(found.get(5200).guestProcess);
    }

    @Test
    public void noProcFolderGivesAnEmptyList() {
        assertTrue(ProcessHelper.getChildProcesses(new File(tmp.getRoot(), "no-proc"), APP_PID).isEmpty());
    }
}

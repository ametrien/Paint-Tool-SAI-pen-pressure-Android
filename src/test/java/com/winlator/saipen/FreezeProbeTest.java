package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FreezeProbeTest {
    private static final long SECOND = 1_000_000_000L, MS = 1_000_000L;
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File proc, freq;
    private FreezeProbe p;

    @Before
    public void sai() throws IOException {
        proc = tmp.newFolder("proc");
        freq = tmp.newFolder("cpufreq");
        p = new FreezeProbe(proc, freq, "sai2.exe", 100);
        write(new File(proc, "meminfo"), "MemTotal:  3600000 kB\nMemAvailable:  655360 kB\n");
        write(new File(freq, "policy0/scaling_cur_freq"), "1804800\n");
        write(new File(freq, "policy6/scaling_cur_freq"), "2304000\n");
        program(4242, "sai2.exe", 'S', 1000);
        write(new File(proc, "4242/status"), "Name:\tsai2.exe\nVmRSS:\t  831488 kB\nVmSwap:\t  122880 kB\n");
        program(4000, "wineserver", 'S', 500);
        program(3000, "sai.penpress", 'S', 700);
        write(new File(proc, "version"), "Linux\n");
    }

    private static void write(File f, String text) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String stat(int id, String name, char state, long own, long android, int core) {
        return id + " (" + name + ") " + state + " 1 1 1 0 -1 0 100 0 0 0 " + own + " " + android
            + " 0 0 15 -5 30 0 99 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 17 " + core + " 0 0\n";
    }

    private void program(int pid, String name, char state, long ticks) throws IOException {
        write(new File(proc, pid + "/stat"), stat(pid, name, state, ticks, 0, 3));
    }

    private void thread(int tid, char state, long own, long android, int core, long ranMs, long waitedMs) throws IOException {
        File t = new File(proc, "4242/task/" + tid);
        write(new File(t, "stat"), stat(tid, "sai2.exe", state, own, android, core));
        write(new File(t, "schedstat"), ranMs * MS + " " + waitedMs * MS + " 77\n");
        write(new File(t, "status"), "Name:\tsai2.exe\nCpus_allowed:\tc0\nCpus_allowed_list:\t6-7\n");
    }

    @Test
    public void anEndlessLoopWithTheOthersAtRest() throws IOException {
        thread(4242, 'R', 1000, 100, 6, 11_000, 300);
        thread(4243, 'S', 100, 10, 7, 1_100, 20);
        thread(4244, 'S', 50, 10, 7, 600, 20);
        FreezeProbe.Look a = p.look(4242, 0);
        thread(4242, 'R', 1097, 102, 6, 11_990, 304);
        thread(4243, 'S', 106, 11, 7, 1_170, 22);
        thread(4244, 'S', 50, 10, 7, 602, 20);
        program(4000, "wineserver", 'S', 503);
        program(3000, "sai.penpress", 'S', 714);
        List<String> w = p.words(a, p.look(4242, SECOND), 4242, false);
        assertEquals("thread 4242 (SAI's main one): 99% of a core, waited for a core 0.4% of the time; "
            + "98% of its work in its own code, 2% in Android's; on cpu6, may use cpu6-7", w.get(0));
        assertEquals("SAI's other 2 threads: 7.2% of a core together (4243 7%), waited for a core 0.2% together", w.get(1));
        assertEquals("Pen's and Wine's other programs: 17% of a core together (sai.penpress 14%, wineserver 3%)", w.get(2));
        assertEquals("memory: SAI 812 MB and 120 MB swapped out, 640 MB free on the device; clocks: cpu0+ 1804 MHz, cpu6+ 2304 MHz", w.get(3));
        assertEquals(4, w.size());
    }

    @Test
    public void theOthersWaitForACore() throws IOException {
        /* the guess of 2026-12-22: "may it be that not everything fitted into that core?" It would look like this */
        thread(4242, 'S', 0, 0, 1, 0, 0);
        thread(4243, 'R', 0, 0, 6, 0, 0);
        thread(4244, 'R', 0, 0, 6, 0, 0);
        FreezeProbe.Look a = p.look(4243, 0);
        thread(4243, 'R', 95, 0, 6, 950, 50);
        thread(4244, 'R', 5, 0, 6, 50, 940);
        List<String> w = p.words(a, p.look(4243, SECOND), 4243, true);
        assertEquals("one line when brief", 1, w.size());
        assertEquals("thread 4243: 95% of a core, waited for a core 5% of the time; "
            + "SAI's other 2 threads: 5% of a core together (4244 5%), waited for a core 94% together (4244 94%)", w.get(0));
    }

    @Test
    public void theBusiestIfNobodySaysWhich() throws IOException {
        thread(4242, 'S', 0, 0, 6, 0, 0);
        thread(4243, 'R', 0, 0, 7, 0, 0);
        FreezeProbe.Look a = p.look(-1, 0);
        thread(4243, 'R', 10, 40, 7, 1000, 0);
        List<String> w = p.words(a, p.look(-1, 2 * SECOND), -1, false);
        assertEquals("thread 4243: 50% of a core, waited for a core 0% of the time; "
            + "20% of its work in its own code, 80% in Android's; on cpu7", w.get(0));
    }

    @Test
    public void aKernelThatDoesNotSayHowLongThreadsWait() throws IOException {
        thread(4242, 'R', 0, 0, 6, 0, 0);
        thread(4243, 'S', 0, 0, 6, 0, 0);
        new File(proc, "4242/task/4242/schedstat").delete();
        new File(proc, "4242/task/4243/schedstat").delete();
        FreezeProbe.Look a = p.look(4242, 0);
        write(new File(proc, "4242/task/4242/stat"), stat(4242, "sai2.exe", 'R', 98, 1, 6));
        assertEquals("thread 4242 (SAI's main one): 99% of a core, waited for a core ? of the time; "
            + "SAI's other 1 threads: 0% of a core together, waited for a core ? together",
            p.words(a, p.look(4242, SECOND), 4242, true).get(0));
    }

    @Test
    public void whatEndsOrStopsMeanwhile() throws IOException {
        thread(4242, 'S', 0, 0, 6, 0, 0);
        thread(4243, 'R', 0, 0, 6, 0, 0);
        FreezeProbe.Look a = p.look(4243, 0);
        File t = new File(proc, "4242/task/4243");
        for (File f : t.listFiles()) f.delete();
        t.delete();
        assertEquals("thread 4243 has ended", p.words(a, p.look(4243, SECOND), 4243, false).get(0));
        thread(4242, 'T', 0, 0, 6, 0, 0);
        assertEquals("[SAI is stopped: Pen is not on the screen]", p.words(a, p.look(4243, SECOND), 4243, false).toString());
        program(4242, "other.exe", 'S', 0);
        assertEquals("[SAI is not running]", p.words(a, p.look(4243, SECOND), 4243, false).toString());
    }
}

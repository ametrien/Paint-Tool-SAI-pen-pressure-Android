package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class PinchProbeTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static void write(File f, String text) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String stat(long majflt, long utime, long stime) {
        /* pid (comm) state ppid pgrp session tty tpgid flags minflt cminflt majflt cmajflt utime stime ... */
        return "4242 (sai2.exe) S 1 1 1 0 -1 0 100 0 " + majflt + " 0 " + utime + " " + stime + " 0 0 20 0 30 0\n";
    }

    @Test
    public void saiTimeCoreWaitFaultsAndClocks() throws IOException {
        File proc = tmp.newFolder("proc"), freq = tmp.newFolder("cpufreq");
        write(new File(proc, "1/comm"), "init\n");
        write(new File(proc, "4242/comm"), "sai2.exe\n");
        write(new File(proc, "4242/stat"), stat(3, 100, 50));
        write(new File(proc, "4242/status"), "Name:\tsai2.exe\nVmRSS:\t  819200 kB\nVmSwap:\t   10240 kB\n");
        write(new File(proc, "4242/task/4242/schedstat"), "1000 5000000 10\n");
        write(new File(proc, "4242/task/4243/schedstat"), "1000 1000000 10\n");
        write(new File(freq, "policy0/scaling_cur_freq"), "576000\n");
        write(new File(freq, "policy6/scaling_cur_freq"), "652800\n");
        PinchProbe p = new PinchProbe(proc, freq, "sai2.exe");
        PinchProbe.Snapshot a = p.snapshot();
        assertNotNull(a);
        p.sampleClocks();
        write(new File(freq, "policy6/scaling_cur_freq"), "2304000\n");
        p.sampleClocks();
        p.sampleClocks();
        write(new File(proc, "4242/stat"), stat(5, 110, 58));
        write(new File(proc, "4242/task/4242/schedstat"), "1000 45000000 10\n");
        String w = p.words(a, p.snapshot());
        assertTrue(w, w.contains("; SAI: 180 ms processor, 40 ms waiting for a core (2 threads), 2 major faults, 800 MB (swap 10 MB)"));
        assertTrue(w, w.contains("; clocks MHz policy0 576-576 (median 576), policy6 652-2304 (median 2304)"));
        assertEquals("samples cleared", "", p.words(null, null));
    }

    @Test
    public void noSaiNoSnapshot() throws IOException {
        PinchProbe p = new PinchProbe(tmp.newFolder("proc"), tmp.newFolder("cpufreq"), "sai2.exe");
        assertEquals(null, p.snapshot());
    }
}

package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the device and SAI's process did during one two-finger gesture, for
 * the pinch log (PinchLog): read from /proc and /sys before and after it, and
 * the cores' clocks sampled while it went on.
 *
 * Why (ZOOM-LAG-SUSPECTS, 2026-12-09): a zoom step lags either because SAI
 * had work to do (processor time), or waited for a free core (run-queue
 * wait, /proc/<pid>/task/<tid>/schedstat: too few cores or busy ones), or
 * for memory (major page faults, swap), or ran on a slow clock: zooming is
 * short bursts, and the governor may lower the clock in the gaps between them.
 *
 * Numbers only. No Android types: the JVM tests use fake folders.
 */
public final class PinchProbe {
    /** One look at SAI's process. */
    public static final class Snapshot {
        final long cpuTicks, waitNanos, majorFaults, rssKb, swapKb;
        final int threads;

        Snapshot(long cpuTicks, long waitNanos, long majorFaults, long rssKb, long swapKb, int threads) {
            this.cpuTicks = cpuTicks;
            this.waitNanos = waitNanos;
            this.majorFaults = majorFaults;
            this.rssKb = rssKb;
            this.swapKb = swapKb;
            this.threads = threads;
        }
    }

    private static final int TICKS_PER_SECOND = 100;
    private final File proc, cpufreq;
    private final String saiComm;
    private int pid = -1;
    private final List<String> policies = new ArrayList<>();
    private final List<List<Long>> mhz = new ArrayList<>();

    public PinchProbe(File proc, File cpufreq, String saiComm) {
        this.proc = proc;
        this.cpufreq = cpufreq;
        this.saiComm = saiComm;
        File[] ps = cpufreq.listFiles((d, n) -> n.startsWith("policy"));
        if (ps != null) {
            List<String> names = new ArrayList<>();
            for (File f : ps) names.add(f.getName());
            Collections.sort(names, (a, b) -> Integer.compare(num(a), num(b)));
            for (String n : names) {
                policies.add(n);
                mhz.add(new ArrayList<>());
            }
        }
    }

    /** SAI's process now; null if it is not running. */
    public synchronized Snapshot snapshot() {
        if (pid < 0 || !new File(proc, String.valueOf(pid)).isDirectory()) pid = findPid();
        if (pid < 0) return null;
        File p = new File(proc, String.valueOf(pid));
        long[] st = stat(read(new File(p, "stat")));
        if (st == null) return null;
        long wait = 0;
        int threads = 0;
        File[] tasks = new File(p, "task").listFiles();
        if (tasks != null) {
            for (File t : tasks) {
                String ss = read(new File(t, "schedstat"));
                if (ss == null) continue;
                String[] f = ss.trim().split("\\s+");
                if (f.length >= 2) {
                    try { wait += Long.parseLong(f[1]); threads++; } catch (NumberFormatException ignored) {}
                }
            }
        }
        String status = read(new File(p, "status"));
        return new Snapshot(st[0], wait, st[1], statusKb(status, "VmRSS:"), statusKb(status, "VmSwap:"), threads);
    }

    /** Every core group's clock now (call every few ms during a gesture). */
    public synchronized void sampleClocks() {
        for (int i = 0; i < policies.size(); i++) {
            String v = read(new File(new File(cpufreq, policies.get(i)), "scaling_cur_freq"));
            if (v == null) continue;
            try {
                List<Long> l = mhz.get(i);
                if (l.size() < 5000) l.add(Long.parseLong(v.trim()) / 1000);
            }
            catch (NumberFormatException ignored) {}
        }
    }

    /** "; SAI: 180 ms processor, 40 ms waiting for a core, 0 major faults, 812 MB (swap 0 MB);
     *  clocks policy0 576-1804 (median 1209) MHz, ..." from `a` to `b`; clears the clock samples. */
    public synchronized String words(Snapshot a, Snapshot b) {
        StringBuilder w = new StringBuilder();
        if (a != null && b != null) {
            w.append("; SAI: ").append((b.cpuTicks - a.cpuTicks) * 1000 / TICKS_PER_SECOND).append(" ms processor, ")
             .append(Math.max(0, b.waitNanos - a.waitNanos) / 1_000_000).append(" ms waiting for a core (")
             .append(b.threads).append(" threads), ")
             .append(b.majorFaults - a.majorFaults).append(" major faults, ")
             .append(b.rssKb >> 10).append(" MB (swap ").append(b.swapKb >> 10).append(" MB)");
        }
        StringBuilder c = new StringBuilder();
        for (int i = 0; i < policies.size(); i++) {
            List<Long> l = new ArrayList<>(mhz.get(i));
            mhz.get(i).clear();
            if (l.isEmpty()) continue;
            Collections.sort(l);
            if (c.length() > 0) c.append(", ");
            c.append(policies.get(i)).append(' ').append(l.get(0)).append('-').append(l.get(l.size() - 1))
             .append(" (median ").append(l.get(l.size() / 2)).append(')');
        }
        if (c.length() > 0) w.append("; clocks MHz ").append(c);
        return w.toString();
    }

    /** utime+stime and majflt from a /proc/<pid>/stat line. */
    static long[] stat(String line) {
        if (line == null) return null;
        int close = line.lastIndexOf(')');
        if (close < 0) return null;
        String[] f = line.substring(close + 2).trim().split("\\s+");
        /* after "(comm) ": state is f[0], majflt field 12 = f[9], utime 14 = f[11], stime 15 = f[12] */
        if (f.length < 13) return null;
        try {
            return new long[] {Long.parseLong(f[11]) + Long.parseLong(f[12]), Long.parseLong(f[9])};
        }
        catch (NumberFormatException e) {
            return null;
        }
    }

    static long statusKb(String status, String key) {
        if (status == null) return 0;
        for (String l : status.split("\n")) {
            if (l.startsWith(key)) {
                String[] f = l.substring(key.length()).trim().split("\\s+");
                try { return Long.parseLong(f[0]); } catch (NumberFormatException e) { return 0; }
            }
        }
        return 0;
    }

    private int findPid() {
        File[] entries = proc.listFiles();
        if (entries == null) return -1;
        for (File e : entries) {
            String n = e.getName();
            if (n.isEmpty() || !Character.isDigit(n.charAt(0))) continue;
            String comm = read(new File(e, "comm"));
            if (comm != null && comm.trim().equalsIgnoreCase(saiComm)) return Integer.parseInt(n);
        }
        return -1;
    }

    private static int num(String policy) {
        try { return Integer.parseInt(policy.substring("policy".length())); } catch (RuntimeException e) { return 0; }
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }
}

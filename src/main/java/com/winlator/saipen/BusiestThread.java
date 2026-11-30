package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * SAI's busiest thread, once a second: percent of one core, from each
 * thread's ticks in /proc/<pid>/task/<tid>/stat (BusySai.oneCore).
 * No Android types: the JVM tests give it a folder laid out like /proc.
 */
public final class BusiestThread {
    private final File proc;
    private final String comm;
    private final int ticksPerSecond;
    private int pid = -1, tid = -1;
    private long lastAt = -1;
    private Map<Integer, Long> last = new HashMap<>();

    public BusiestThread(File proc, String comm, int ticksPerSecond) {
        this.proc = proc;
        this.comm = comm;
        this.ticksPerSecond = ticksPerSecond;
    }

    /** The thread the last tick found busiest, -1 if none. */
    public int tid() {
        return tid;
    }

    /** Percent of one core of the busiest SAI thread since the last call, -1 if not known. */
    public int tick(long now) {
        if (pid < 0 || !new File(proc, Integer.toString(pid)).isDirectory()) {
            pid = findPid();
            last.clear();
            lastAt = -1;
            if (pid < 0) return -1;
        }
        Map<Integer, Long> ticks = threadTicks();
        int best = -1;
        tid = -1;
        if (lastAt >= 0 && now > lastAt) {
            for (Map.Entry<Integer, Long> e : ticks.entrySet()) {
                Long was = last.get(e.getKey());
                if (was == null) continue;
                int p = (int) ((e.getValue() - was) * 1000L * 100 / ticksPerSecond / (now - lastAt));
                if (p > best) {
                    best = p;
                    tid = e.getKey();
                }
            }
        }
        last = ticks;
        lastAt = now;
        return best;
    }

    private int findPid() {
        File[] entries = proc.listFiles();
        if (entries == null) return -1;
        for (File e : entries) {
            String n = e.getName();
            if (n.isEmpty() || !Character.isDigit(n.charAt(0))) continue;
            try {
                String c = new String(Files.readAllBytes(new File(e, "comm").toPath()), StandardCharsets.UTF_8).trim();
                if (c.equalsIgnoreCase(comm)) return Integer.parseInt(n);
            }
            catch (IOException | NumberFormatException ignored) {
                /* the process ended while we looked */
            }
        }
        return -1;
    }

    private Map<Integer, Long> threadTicks() {
        Map<Integer, Long> out = new HashMap<>();
        File[] tasks = new File(new File(proc, Integer.toString(pid)), "task").listFiles();
        if (tasks == null) return out;
        for (File t : tasks) {
            try {
                long ticks = SpeedLog.cpuTicks(new String(Files.readAllBytes(new File(t, "stat").toPath()),
                                                          StandardCharsets.UTF_8));
                if (ticks >= 0) out.put(Integer.parseInt(t.getName()), ticks);
            }
            catch (IOException | NumberFormatException ignored) {
                /* the thread ended while we looked */
            }
        }
        return out;
    }
}

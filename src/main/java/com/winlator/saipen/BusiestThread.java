package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Which of SAI's threads has filled a core without a pause, and since when,
 * from each thread's ticks in /proc/<pid>/task/<tid>/stat once a second.
 * What that means is for StuckSai to say.
 * No Android types: the JVM tests give it a folder laid out like /proc.
 */
public final class BusiestThread {
    /** Filling a core: this much of it on average... */
    static final int FULL_PERCENT = 95;
    /** ...and never less than this in one second. Not 95 in every second: a
     *  thread going round for good still gives way for a moment when another
     *  one shares its core, and one such second would start the count again. */
    static final int DIP_PERCENT = 80;

    /** A thread that fills a core without a pause. */
    public static final class Full {
        public final int tid;
        /** since when, the clock of tick() */
        public final long since;
        /** percent of one core since then */
        public final int percent;

        Full(int tid, long since, int percent) {
            this.tid = tid;
            this.since = since;
            this.percent = percent;
        }
    }

    private final File proc;
    private final String comm;
    private final int ticksPerSecond, fullPercent, dipPercent;
    private int pid = -1;
    private long lastAt = -1;
    private Map<Integer, Long> last = new HashMap<>();
    /** threads over DIP_PERCENT in every second: {since when, their ticks then} */
    private final Map<Integer, long[]> busySince = new HashMap<>();
    private boolean stopped;

    public BusiestThread(File proc, String comm, int ticksPerSecond) {
        this(proc, comm, ticksPerSecond, FULL_PERCENT);
    }

    /** fullPercent: a test's lower one, so ordinary drawing counts as full (StuckSai.PROP). */
    BusiestThread(File proc, String comm, int ticksPerSecond, int fullPercent) {
        this.proc = proc;
        this.comm = comm;
        this.ticksPerSecond = ticksPerSecond;
        this.fullPercent = fullPercent;
        this.dipPercent = Math.min(DIP_PERCENT, fullPercent * DIP_PERCENT / FULL_PERCENT);
    }

    /** SAI's processes stopped as a whole (Pen is not on the screen): nothing they do now says anything. */
    public boolean stopped() {
        return stopped;
    }

    /** The thread that has filled a core the longest, null if none does. */
    public Full full() {
        Full longest = null;
        for (Map.Entry<Integer, long[]> e : busySince.entrySet()) {
            long since = e.getValue()[0];
            if (longest != null && longest.since <= since) continue;
            int p = percent(last.get(e.getKey()) - e.getValue()[1], lastAt - since);
            if (p >= fullPercent) longest = new Full(e.getKey(), since, p);
        }
        return longest;
    }

    private int percent(long ticks, long ms) {
        return (int) (ticks * 1000L * 100 / ticksPerSecond / ms);
    }

    /** Once a second. */
    public void tick(long now) {
        if (pid < 0 || !new File(proc, Integer.toString(pid)).isDirectory()) {
            pid = findPid();
            last.clear();
            busySince.clear();
            stopped = false;
            lastAt = -1;
            if (pid < 0) return;
        }
        Map<Integer, Long> ticks = threadTicks();
        if (lastAt >= 0 && now > lastAt) {
            for (Map.Entry<Integer, Long> e : ticks.entrySet()) {
                Long was = last.get(e.getKey());
                if (was == null) continue;
                if (percent(e.getValue() - was, now - lastAt) >= dipPercent)
                    busySince.putIfAbsent(e.getKey(), new long[] {lastAt, was});
                else busySince.remove(e.getKey());
            }
        }
        busySince.keySet().retainAll(ticks.keySet());
        last = ticks;
        lastAt = now;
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
                String stat = new String(Files.readAllBytes(new File(t, "stat").toPath()), StandardCharsets.UTF_8);
                int id = Integer.parseInt(t.getName());
                long ticks = SpeedLog.cpuTicks(stat);
                if (ticks >= 0) out.put(id, ticks);
                /* the state is the letter after the name: T is stopped */
                if (id == pid) stopped = stat.startsWith(") T", stat.lastIndexOf(')'));
            }
            catch (IOException | NumberFormatException ignored) {
                /* the thread ended while we looked */
            }
        }
        return out;
    }
}

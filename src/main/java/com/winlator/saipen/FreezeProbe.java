package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * A look at every thread of a SAI that has stopped answering (FreezeLog). Two
 * looks a second apart say of each thread how much of a core it used, how much
 * of that was its own code and how much Android's work for it, and how long it
 * was ready to run but got no core. That tells the causes apart:
 *
 *   one thread at a whole core in its own code, the others at rest
 *                                    an endless loop
 *   the same, much of it in Android  asks over and over for what does not come
 *   the others wait for a core       they had no room
 *   nobody runs, nobody waits        they wait for each other
 *
 * It only reads, and only once SAI has stopped answering. Numbers and
 * programs' names, nothing private.
 *
 * No Android types: the JVM tests give it folders laid out like /proc and /sys.
 */
final class FreezeProbe {
    /** A thread, or a whole program, at one moment. */
    private static final class One {
        String name;
        char state;
        /** clock ticks */
        long own, android;
        int core;
        /** nanoseconds, -1 if this kernel does not say */
        long ran = -1, waited = -1;
    }

    static final class Look {
        private long atNanos;
        private int pid = -1;
        private final Map<Integer, One> threads = new TreeMap<>(), programs = new TreeMap<>();
        private String mayUse, status;
        private long freeMb = -1;
        private final List<String> clocks = new ArrayList<>();
    }

    private static final long APART_MS = 1000;
    private final File proc, cpufreq;
    private final String saiComm;
    private final int ticksPerSecond;

    FreezeProbe(File proc, File cpufreq, String saiComm, int ticksPerSecond) {
        this.proc = proc;
        this.cpufreq = cpufreq;
        this.saiComm = saiComm;
        this.ticksPerSecond = ticksPerSecond;
    }

    /** Two looks a second apart, in words; takes that second. tid: the thread
     *  that goes round, -1 for whichever is busiest. brief: one line. */
    List<String> watch(int tid, boolean brief) {
        Look a = look(tid, System.nanoTime());
        try {
            Thread.sleep(APART_MS);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return words(a, look(tid, System.nanoTime()), tid, brief);
    }

    Look look(int tid, long nanos) {
        Look l = new Look();
        l.atNanos = nanos;
        for (File e : numbered(proc)) {
            One p = one(e);
            if (p == null) continue;
            int id = Integer.parseInt(e.getName());
            if (p.name.equalsIgnoreCase(saiComm)) l.pid = id;
            else l.programs.put(id, p);
        }
        if (l.pid >= 0) {
            File sai = new File(proc, String.valueOf(l.pid)), tasks = new File(sai, "task");
            for (File t : numbered(tasks)) {
                One o = one(t);
                if (o == null) continue;
                String[] s = String.valueOf(read(new File(t, "schedstat"))).trim().split("\\s+");
                if (s.length >= 2) {
                    o.ran = number(s[0]);
                    o.waited = number(s[1]);
                }
                l.threads.put(Integer.parseInt(t.getName()), o);
            }
            l.status = read(new File(sai, "status"));
            if (tid >= 0) l.mayUse = field(read(new File(new File(tasks, String.valueOf(tid)), "status")), "Cpus_allowed_list:");
        }
        l.freeMb = MemoryUse.availableMb(new File(proc, "meminfo"));
        File[] policies = cpufreq.listFiles((d, n) -> n.startsWith("policy"));
        if (policies != null) {
            java.util.Arrays.sort(policies);
            for (File p : policies) {
                long khz = number(String.valueOf(read(new File(p, "scaling_cur_freq"))).trim());
                if (khz > 0) l.clocks.add("cpu" + p.getName().substring("policy".length()) + "+ " + khz / 1000 + " MHz");
            }
        }
        return l;
    }

    List<String> words(Look a, Look b, int tid, boolean brief) {
        List<String> out = new ArrayList<>();
        if (a.pid < 0 || a.pid != b.pid) {
            out.add("SAI is not running");
            return out;
        }
        if (b.threads.containsKey(b.pid) && b.threads.get(b.pid).state == 'T') {
            out.add("SAI is stopped: Pen is not on the screen");
            return out;
        }
        double ns = Math.max(1, b.atNanos - a.atNanos);
        Map<Integer, Double> ran = new TreeMap<>(), waited = new TreeMap<>();
        for (Map.Entry<Integer, One> e : b.threads.entrySet()) {
            One was = a.threads.get(e.getKey()), is = e.getValue();
            if (was == null) continue;
            ran.put(e.getKey(), is.ran >= 0 && was.ran >= 0 ? (is.ran - was.ran) * 100 / ns : ticks(was, is, ns));
            if (is.waited >= 0 && was.waited >= 0) waited.put(e.getKey(), (is.waited - was.waited) * 100 / ns);
        }
        if (tid < 0) for (int t : ran.keySet()) if (tid < 0 || ran.get(t) > ran.get(tid)) tid = t;
        One was = a.threads.get(tid), is = b.threads.get(tid);
        String who = "thread " + tid + (tid == b.pid ? " (SAI's main one)" : "");
        if (was == null || is == null) out.add(who + " has ended");
        else {
            double all = Math.max(1, is.own - was.own + is.android - was.android);
            String s = who + ": " + pct(ran.get(tid)) + " of a core, waited for a core " + pct(waited.get(tid)) + " of the time";
            if (!brief) s += "; " + pct(100 * (is.own - was.own) / all) + " of its work in its own code, " + pct(100 * (is.android - was.android) / all)
                + " in Android's; on cpu" + is.core + (b.mayUse == null ? "" : ", may use cpu" + b.mayUse);
            out.add(s);
        }
        ran.remove(tid);
        waited.remove(tid);
        out.add("SAI's other " + ran.size() + " threads: " + pct(sum(ran)) + " of a core together" + top(ran, null)
            + ", waited for a core " + (waited.isEmpty() ? "?" : pct(sum(waited))) + " together" + top(waited, null));
        if (brief) {
            out.set(0, out.get(0) + "; " + out.remove(1));
            return out;
        }
        Map<Integer, Double> programs = new TreeMap<>();
        for (Map.Entry<Integer, One> e : b.programs.entrySet()) {
            One before = a.programs.get(e.getKey());
            if (before != null) programs.put(e.getKey(), ticks(before, e.getValue(), ns));
        }
        out.add("Pen's and Wine's other programs: " + pct(sum(programs)) + " of a core together" + top(programs, b.programs));
        out.add("memory: SAI " + megabytes(b.status, "VmRSS:") + " and " + megabytes(b.status, "VmSwap:") + " swapped out, "
            + (b.freeMb < 0 ? "?" : b.freeMb) + " MB free on the device" + (b.clocks.isEmpty() ? "" : "; clocks: " + String.join(", ", b.clocks)));
        return out;
    }

    private double ticks(One was, One is, double ns) {
        return (is.own + is.android - was.own - was.android) * 100.0 / ticksPerSecond / (ns / 1e9);
    }

    private static double sum(Map<Integer, Double> m) {
        double s = 0;
        for (double v : m.values()) s += v;
        return s;
    }

    /** " (14156 7%, 14155 4%)": the three busiest of at least 1%, by name if `names` has them; "" if none. */
    private static String top(Map<Integer, Double> m, Map<Integer, One> names) {
        List<Integer> ids = new ArrayList<>(m.keySet());
        ids.sort((x, y) -> Double.compare(m.get(y), m.get(x)));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.min(3, ids.size()) && m.get(ids.get(i)) >= 1; i++)
            b.append(i == 0 ? " (" : ", ").append(names == null ? String.valueOf(ids.get(i)) : names.get(ids.get(i)).name)
             .append(' ').append(pct(m.get(ids.get(i))));
        return b.length() == 0 ? "" : b.append(')').toString();
    }

    /** "99%", "0.4%"; "?" if not known. */
    private static String pct(Double p) {
        if (p == null) return "?";
        return (p >= 10 ? String.valueOf(Math.round(p)) : String.format(Locale.ROOT, "%.1f", p).replace(".0", "")) + "%";
    }

    private static String megabytes(String status, String key) {
        long kb = PinchProbe.statusKb(status, key);
        return (kb >> 10) + " MB";
    }

    /** /proc/<id>/stat: the name in brackets, then the state and the numbers. */
    private static One one(File dir) {
        String s = read(new File(dir, "stat"));
        if (s == null) return null;
        int open = s.indexOf('('), close = s.lastIndexOf(')');
        if (open < 0 || close + 2 > s.length()) return null;
        /* f[0] is field 3 (state), so utime (14) is f[11], stime f[12], the core (39) f[36] */
        String[] f = s.substring(close + 2).trim().split("\\s+");
        if (f.length < 37 || f[0].isEmpty()) return null;
        One o = new One();
        o.name = s.substring(open + 1, close);
        o.state = f[0].charAt(0);
        o.own = number(f[11]);
        o.android = number(f[12]);
        o.core = (int) number(f[36]);
        return o;
    }

    private static List<File> numbered(File dir) {
        List<File> out = new ArrayList<>();
        File[] all = dir.listFiles();
        if (all != null) for (File f : all) if (number(f.getName()) >= 0) out.add(f);
        return out;
    }

    private static long number(String s) {
        try {
            return Long.parseLong(s);
        }
        catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String field(String text, String key) {
        if (text != null) for (String l : text.split("\n")) if (l.startsWith(key)) return l.substring(key.length()).trim();
        return null;
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        catch (IOException e) {
            /* it ended while we looked, or this kernel has no such file */
            return null;
        }
    }
}

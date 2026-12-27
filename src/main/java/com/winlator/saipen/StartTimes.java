package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How long SAI took to start, per Pen version, for "Report a problem": from
 * the start until the cover over SAI went (StartupCover). In the app's own
 * folder, saipen-starts.txt, so an update keeps the older versions' times and
 * the speed log may be off. Versions before this file (0.7.4 and older) come
 * from the speed logs still on the device.
 *
 * THE TRAP: a new SAI's first start takes longer, so does the first one of a new
 * Pen (it fills Box64's cache, CodeCache, the next ones read it), and so does one
 * the old way (StartHelp), and the first after the device was restarted (DeviceStart): all stay out of the average and are said beside it.
 *
 * Versions and numbers only: nothing private. No Android types: the JVM
 * tests feed it numbers.
 */
public final class StartTimes {
    public static final String FILE = "saipen-starts.txt";
    /** The newest starts kept of one version, and the newest versions kept. */
    static final int PER_VERSION = 30, VERSIONS = 12;

    private static final Pattern LINE = Pattern.compile("(\\S+) (\\d+) (-?\\d+) (first|update|old|restart|usual)");
    private static final Pattern LOG_VERSION = Pattern.compile("^(?:SAI )?Pen (\\S+) speed log", Pattern.MULTILINE);
    private static final Pattern LOG_LIFTED = Pattern.compile("^\\s*(\\d+)\\.(\\d)s  start-up cover lifted", Pattern.MULTILINE);

    private StartTimes() {}

    /** SAI came up: totalMs until it could be used, windowMs until its window (-1: not known). */
    public static synchronized void add(File dir, String version, long totalMs, long windowMs, boolean first, boolean oldWay, boolean restarted) {
        String v = version == null || version.trim().isEmpty() ? "?" : version.trim().replaceAll("\\s+", "-");
        if (totalMs <= 0) return;
        List<String> lines = read(new File(dir, FILE));
        lines.add(v + " " + totalMs + " " + windowMs + " " + kind(lines, v, first, oldWay, restarted));
        try {
            Files.write(new File(dir, FILE).toPath(),
                (String.join("\n", trimmed(lines)) + "\n").getBytes(StandardCharsets.UTF_8));
        }
        catch (IOException ignored) {}
    }

    /** So many of the newest starts say how long the next one takes. */
    static final int EXPECT_FROM = 5;

    /**
     * How long this start will probably take, for the bar on the cover: the average of this version's
     * newest starts of the same kind, or of the versions before while it has none. 0: nothing to go by
     * (a SAI's first start and one the old way take much longer than a usual one, so those never mix).
     */
    public static synchronized long expected(File dir, String version, boolean first, boolean oldWay, boolean restarted) {
        String v = version == null ? "" : version.trim().replaceAll("\\s+", "-");
        List<String> lines = read(new File(dir, FILE));
        String kind = kind(lines, v, first, oldWay, restarted);
        long ms = newest(lines, v, kind);
        /* no update, or no start after a restart, before this one was timed: a usual start is all there is to go by */
        return ms == 0 && (kind.equals("update") || kind.equals("restart")) ? newest(lines, v, "usual") : ms;
    }

    private static long newest(List<String> lines, String v, String kind) {
        List<Long> own = new ArrayList<>(), others = new ArrayList<>();
        for (int i = lines.size() - 1; i >= 0; i--) {
            Matcher m = LINE.matcher(lines.get(i));
            if (!m.matches() || !m.group(4).equals(kind)) continue;
            List<Long> to = m.group(1).equals(v) ? own : others;
            if (to.size() < EXPECT_FROM) to.add(Long.parseLong(m.group(2)));
        }
        return !own.isEmpty() ? average(own) : others.isEmpty() ? 0 : average(others);
    }

    private static String kind(List<String> lines, String version, boolean first, boolean oldWay, boolean restarted) {
        if (oldWay) return "old";
        if (first) return "first";
        if (restarted) return "restart";
        /* one the old way does not fill the cache, so it is not this version's first */
        for (String l : lines) if (l.startsWith(version + " ") && !l.endsWith(" old")) return "usual";
        return "update";
    }

    /** Without the oldest starts of a version with too many, and without the oldest versions. */
    private static List<String> trimmed(List<String> lines) {
        List<String> versions = new ArrayList<>(), out = new ArrayList<>();
        Map<String, Integer> count = new LinkedHashMap<>();
        for (int i = lines.size() - 1; i >= 0; i--) {
            String v = lines.get(i).split(" ")[0];
            if (!versions.contains(v)) versions.add(v);
            int n = count.merge(v, 1, Integer::sum);
            if (versions.indexOf(v) < VERSIONS && n <= PER_VERSION) out.add(0, lines.get(i));
        }
        return out;
    }

    private static List<String> read(File f) {
        List<String> out = new ArrayList<>();
        if (!f.isFile()) return out;
        try {
            for (String l : new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n"))
                if (LINE.matcher(l.trim()).matches()) out.add(l.trim());
        }
        catch (IOException ignored) {}
        return out;
    }

    /** The report's lines, one per version, the oldest version first. */
    public static List<String> report(File dir, File speedLogs) {
        List<String> texts = new ArrayList<>();
        File[] logs = speedLogs.listFiles((d, n) -> n.startsWith("speed ") && n.endsWith(".txt"));
        if (logs != null) {
            Arrays.sort(logs, (a, b) -> a.getName().compareTo(b.getName()));
            for (File f : logs) {
                try {
                    texts.add(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
                }
                catch (IOException ignored) {}
            }
        }
        return report(read(new File(dir, FILE)), texts);
    }

    static List<String> report(List<String> lines, List<String> logs) {
        Map<String, List<long[]>> usual = new LinkedHashMap<>(), first = new LinkedHashMap<>(), update = new LinkedHashMap<>(), old = new LinkedHashMap<>(), restart = new LinkedHashMap<>();
        Map<String, List<Long>> fromLogs = new LinkedHashMap<>();
        for (String l : lines) {
            Matcher m = LINE.matcher(l);
            if (!m.matches()) continue;
            String v = m.group(1), kind = m.group(4);
            for (Map<String, List<long[]>> k : Arrays.asList(usual, first, update, old, restart)) k.computeIfAbsent(v, x -> new ArrayList<>());
            (kind.equals("old") ? old : kind.equals("first") ? first : kind.equals("update") ? update : kind.equals("restart") ? restart : usual).get(v)
                .add(new long[] {Long.parseLong(m.group(2)), Long.parseLong(m.group(3))});
        }
        for (String log : logs) {
            Matcher v = LOG_VERSION.matcher(log), t = LOG_LIFTED.matcher(log);
            /* a version that writes this file is counted from it alone */
            if (!v.find() || !t.find() || usual.containsKey(v.group(1))) continue;
            fromLogs.computeIfAbsent(v.group(1), x -> new ArrayList<>())
                .add(Long.parseLong(t.group(1)) * 1000 + Long.parseLong(t.group(2)) * 100);
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, List<Long>> e : fromLogs.entrySet())
            out.add(e.getKey() + ": " + times(e.getValue()) + " (from the speed logs)");
        for (String v : usual.keySet()) {
            List<Long> total = new ArrayList<>(), window = new ArrayList<>();
            for (long[] s : usual.get(v)) {
                total.add(s[0]);
                if (s[1] >= 0) window.add(s[1]);
            }
            String s = v + ": " + (total.isEmpty() ? "no usual start yet" : times(total));
            if (!window.isEmpty()) s += ", SAI's window after " + sec(average(window));
            if (!first.get(v).isEmpty()) s += "; a SAI's first start " + times(totals(first.get(v)));
            if (!update.get(v).isEmpty()) s += "; the first start of this version " + times(totals(update.get(v)));
            if (!restart.get(v).isEmpty()) s += "; the first start after the device was restarted " + times(totals(restart.get(v)));
            if (!old.get(v).isEmpty()) s += "; the old way " + times(totals(old.get(v)));
            out.add(s);
        }
        return out;
    }

    private static List<Long> totals(List<long[]> starts) {
        List<Long> out = new ArrayList<>();
        for (long[] s : starts) out.add(s[0]);
        return out;
    }

    /** "10.4 s on average (10.1 to 12.1 s, 12 starts)" */
    private static String times(List<Long> ms) {
        if (ms.size() == 1) return sec(ms.get(0)) + " (1 start)";
        long min = Long.MAX_VALUE, max = 0;
        for (long t : ms) {
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        return sec(average(ms)) + " on average (" + num(min) + " to " + sec(max) + ", " + ms.size() + " starts)";
    }

    private static long average(List<Long> ms) {
        long sum = 0;
        for (long t : ms) sum += t;
        return sum / ms.size();
    }

    private static String num(long ms) {
        return String.format(Locale.ROOT, "%.1f", ms / 1000.0);
    }

    private static String sec(long ms) {
        return num(ms) + " s";
    }
}

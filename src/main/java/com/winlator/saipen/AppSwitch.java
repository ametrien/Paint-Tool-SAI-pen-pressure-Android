package com.winlator.saipen;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * App switches in the speed log (issue #19: on a Wacom Movink Pad SAI was
 * laggy after a licence was added, until the user went to another app and
 * back). Leaving the app stops every Wine process and the GL view; coming
 * back starts them again and makes a new surface. What else changes is up
 * to Android: the display's refresh rate, and the CPU groups (cpuset and the
 * cpu controller's group, which decides boosts and big cores) and timer
 * slack of the app's own process. SAI's processes are children of the app
 * and keep what they had when Wine started them: Android moves only the
 * app's own process between groups.
 *
 * So the speed log notes, at SAI's start, when the app leaves the screen and
 * a second after it is back: the display's refresh rate, the groups of the
 * app and of SAI, the app's timer slack, and our DLL's pen counts (whether
 * SAI takes the pen's packets). A laggy stretch and the fine one after a
 * switch can then be told apart in one log.
 *
 * THE TRAP (found 2026-12-17, the first version read "?" on every device):
 * the kernel shows a thread's timerslack_ns only to that thread itself, or
 * to a caller with CAP_SYS_NICE (fs/proc/base.c, timerslack_ns_show). An app
 * has no CAP_SYS_NICE, so /proc/<app>/timerslack_ns read from this log's own
 * thread, and SAI's, were refused. Now the app's is read by the reading
 * thread from its own file (it is one of the app's threads, moved with the
 * rest); SAI's is left out: it cannot be read, and it cannot change after
 * Wine started anyway (inherited at fork, never touched by Android).
 *
 * The words are made without Android types (the JVM tests use a fake /proc).
 */
public final class AppSwitch {
    /** How long after coming back the groups are read: Android may move the
     *  app only after the activity is shown. */
    static final long SETTLE_MS = 1000;

    private static final ScheduledExecutorService thread = Guard.timer("sai-app-switch");

    /** When the app last left the screen (uptime ms), -1 before. */
    private static volatile long leftAt = -1;
    /** Off the screen now: SAI is stopped, and does nothing it is asked. */
    private static volatile boolean away;

    private AppSwitch() {}

    /** Activity.onPause (ResumeCover): the app leaves the screen. */
    public static void left(Context context) {
        leftAt = android.os.SystemClock.uptimeMillis();
        away = true;
        Context app = context.getApplicationContext();
        thread.execute(() -> SpeedSession.note("app left the screen: " + words(app)));
    }

    /** Activity.onResume (ResumeCover): the app is back; the groups are read a moment later. */
    public static void back(Context context) {
        long was = leftAt;
        away = false;
        SpeedSession.note("app back on the screen" + awayWords(was < 0 ? -1 : android.os.SystemClock.uptimeMillis() - was));
        noteSoon(context, "1 s after coming back");
    }

    /** A new SAI session: nothing of the one before, which may have ended off the screen. */
    static void started() {
        away = false;
    }

    static boolean away() {
        return away;
    }

    /** `what`: when, for the log line ("at SAI's start"). */
    public static void noteSoon(Context context, String what) {
        Context app = context.getApplicationContext();
        thread.schedule(() -> SpeedSession.note(what + ": " + words(app)), SETTLE_MS, TimeUnit.MILLISECONDS);
    }

    /** " after 12 s away": how long the app was off the screen (BusySai's
     *  calm and anything else that goes by time need it); "" if not known. */
    static String awayWords(long ms) {
        if (ms < 0) return "";
        if (ms < 10_000) return String.format(Locale.ROOT, " after %.1f s away", ms / 1000.0);
        return " after " + (ms / 1000) + " s away";
    }

    /** On this log's own thread: one of the app's threads. */
    private static String words(Context app) {
        File proc = new File("/proc");
        File ownThread = new File(new File(new File(proc, "self"), "task"), String.valueOf(android.os.Process.myTid()));
        return words(proc, android.os.Process.myPid(), ownThread, "sai2.exe", refreshRate(app), dllStatus());
    }

    private static File dllStatus() {
        File sent = PenSampleSender.statusFile;
        return sent == null ? null : new File(sent.getParentFile(), "wt_status.txt");
    }

    /** "pen: tablet open, 1200 packets posted, SAI took 1180", for a SAI that has stopped answering (FreezeLog). */
    static String penWords() {
        File f = dllStatus();
        String pen = f == null ? null : dllWords(read(f));
        return "pen: " + (pen == null ? "?" : pen);
    }

    /** The same counts as numbers (SilentSai.counts), null if not known. */
    static long[] penCounts() {
        File f = dllStatus();
        return f == null ? null : SilentSai.counts(read(f));
    }

    @SuppressWarnings("deprecation")
    private static float refreshRate(Context context) {
        try {
            android.view.WindowManager wm = (android.view.WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            return wm != null ? wm.getDefaultDisplay().getRefreshRate() : 0;
        }
        catch (RuntimeException e) {
            return 0;
        }
    }

    /**
     * "display 90 Hz; app: cpuset /top-app, cpu /top-app, timer slack 50 µs;
     * SAI: cpuset /top-app, cpu /top-app; pen: tablet open, 1200 packets
     * posted, SAI took 1180". `ownThread`: the reading thread's own /proc
     * folder (/proc/self/task/<tid>), the only timerslack_ns the app may read.
     * `dllStatus`: our DLL's C:\wt_status.txt, null if not known.
     */
    static String words(File proc, int appPid, File ownThread, String saiExe, float displayHz, File dllStatus) {
        StringBuilder w = new StringBuilder();
        w.append("display ").append(displayHz > 0 ? Math.round(displayHz) + " Hz" : "?");
        w.append("; app: ").append(groups(new File(proc, String.valueOf(appPid))))
         .append(", timer slack ").append(slackWords(read(new File(ownThread, "timerslack_ns"))));
        File sai = processDir(proc, saiExe);
        w.append("; SAI: ").append(sai == null ? "not running" : groups(sai));
        String pen = dllWords(dllStatus == null ? null : read(dllStatus));
        if (pen != null) w.append("; pen: ").append(pen);
        return w.toString();
    }

    /** One process's cpuset and cpu controller group, "?" for what cannot be read. */
    static String groups(File pidDir) {
        String cpuset = read(new File(pidDir, "cpuset"));
        return "cpuset " + (cpuset == null || cpuset.isEmpty() ? "?" : cpuset)
            + ", " + cpuGroup(read(new File(pidDir, "cgroup")));
    }

    /**
     * The cpu controller's group from /proc/<pid>/cgroup: "cpu /top-app"
     * (Android's /dev/cpuctl: uclamp, which keeps the big cores and high
     * clocks for the app on top) or "schedtune /top-app" (older kernels,
     * /dev/stune: the boost). Lines are "id:controllers:path"; cgroup v2's
     * "0::/uid_..." line says nothing about CPU and is skipped. "cpu ?" if
     * there is neither.
     */
    static String cpuGroup(String cgroup) {
        if (cgroup != null) {
            String stune = null;
            for (String line : cgroup.split("\n")) {
                String[] p = line.trim().split(":", 3);
                if (p.length < 3) continue;
                for (String c : p[1].split(",")) {
                    if (c.equals("cpu") || c.equals("cpuctl")) return "cpu " + p[2];
                    if (c.equals("schedtune") && stune == null) stune = "schedtune " + p[2];
                }
            }
            if (stune != null) return stune;
        }
        return "cpu ?";
    }

    /**
     * Our DLL's counts from C:\wt_status.txt (wtc_format_status, rewritten
     * about once a second): "tablet open, 1200 packets posted, SAI took 1180".
     * Both are counts since SAI's start: the difference between two lines is
     * what happened in between. SAI taking far fewer than were posted in a
     * laggy stretch, and as many after a switch, would mean SAI was not
     * reading the pen through WinTab then. After them what the DLL says of the
     * freeze fix (FreezeFix), if it says anything. Null without a readable file.
     */
    static String dllWords(String status) {
        if (status == null) return null;
        String open = null, posted = null, fetched = null;
        for (String line : status.split("\n")) {
            String l = line.trim();
            if (l.startsWith("open=")) open = l.substring(5);
            else if (l.startsWith("posted=")) posted = l.substring(7);
            else if (l.startsWith("fetched=")) fetched = l.substring(8);
        }
        if (open == null && posted == null && fetched == null) return null;
        String fix = FreezeFix.words(status);
        return "tablet " + ("1".equals(open) ? "open" : "0".equals(open) ? "NOT open" : "?")
            + ", " + (posted != null ? posted : "?") + " packets posted, SAI took " + (fetched != null ? fetched : "?")
            + (fix != null ? "; freeze fix: " + fix : "");
    }

    static String slackWords(String ns) {
        if (ns == null) return "?";
        try {
            long v = Long.parseLong(ns.trim());
            if (v >= 1_000_000) return String.format(Locale.ROOT, "%.0f ms", v / 1e6);
            return String.format(Locale.ROOT, "%.0f µs", v / 1e3);
        }
        catch (NumberFormatException e) {
            return "?";
        }
    }

    /** The /proc folder of the process named like `exeName`, null if none. */
    static File processDir(File proc, String exeName) {
        String want = SaiProcessWatch.commOf(exeName);
        File[] entries = proc.listFiles();
        if (entries == null) return null;
        for (File e : entries) {
            String n = e.getName();
            if (n.isEmpty() || !Character.isDigit(n.charAt(0))) continue;
            String comm = read(new File(e, "comm"));
            if (comm != null && comm.toLowerCase(Locale.ROOT).equals(want)) return e;
        }
        return null;
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim();
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }
}

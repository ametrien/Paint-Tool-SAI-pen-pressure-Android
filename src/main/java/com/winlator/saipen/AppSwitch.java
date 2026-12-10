package com.winlator.saipen;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * App switches in the speed log (issue #19: on a Wacom Movink Pad SAI was
 * laggy after a licence was added, until the user went to another app and
 * back). Leaving the app stops every Wine process and the GL view; coming
 * back starts them again and makes a new surface. What else changes is up
 * to Android: the display's refresh rate, and the CPU group (cpuset) and
 * timer slack of the app's own process. SAI's processes are children of the
 * app and keep what they had when Wine started them: Android moves only the
 * app's own process between groups.
 *
 * So the speed log notes, at SAI's start, when the app leaves the screen and
 * a second after it is back: the display's refresh rate, and the cpuset and
 * timer slack of the app and of SAI. A laggy stretch and the fine one after
 * a switch can then be told apart in one log.
 *
 * The words are made without Android types (the JVM tests use a fake /proc).
 */
public final class AppSwitch {
    /** How long after coming back the groups are read: Android may move the
     *  app only after the activity is shown. */
    static final long SETTLE_MS = 1000;

    private static final ScheduledExecutorService thread = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sai-app-switch");
        t.setDaemon(true);
        return t;
    });

    private AppSwitch() {}

    /** Activity.onPause (ResumeCover): the app leaves the screen. */
    public static void left(Context context) {
        Context app = context.getApplicationContext();
        thread.execute(() -> SpeedSession.note("app left the screen: " + words(app)));
    }

    /** Activity.onResume (ResumeCover): the app is back; the groups are read a moment later. */
    public static void back(Context context) {
        SpeedSession.note("app back on the screen");
        noteSoon(context, "1 s after coming back");
    }

    /** `what`: when, for the log line ("at SAI's start"). */
    public static void noteSoon(Context context, String what) {
        Context app = context.getApplicationContext();
        thread.schedule(() -> SpeedSession.note(what + ": " + words(app)), SETTLE_MS, TimeUnit.MILLISECONDS);
    }

    private static String words(Context app) {
        return words(new File("/proc"), android.os.Process.myPid(), "sai2.exe", refreshRate(app));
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

    /** "display 90 Hz; app: cpuset /top-app, timer slack 50 µs; SAI: ..." */
    static String words(File proc, int appPid, String saiExe, float displayHz) {
        StringBuilder w = new StringBuilder();
        w.append("display ").append(displayHz > 0 ? Math.round(displayHz) + " Hz" : "?");
        w.append("; app: ").append(place(new File(proc, String.valueOf(appPid))));
        File sai = processDir(proc, saiExe);
        w.append("; SAI: ").append(sai == null ? "not running" : place(sai));
        return w.toString();
    }

    /** One process's cpuset and timer slack, "?" for what cannot be read. */
    static String place(File pidDir) {
        String cpuset = read(new File(pidDir, "cpuset"));
        String slack = read(new File(pidDir, "timerslack_ns"));
        return "cpuset " + (cpuset == null || cpuset.isEmpty() ? "?" : cpuset)
            + ", timer slack " + slackWords(slack);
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

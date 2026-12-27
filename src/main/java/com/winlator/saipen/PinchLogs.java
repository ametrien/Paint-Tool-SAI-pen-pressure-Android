package com.winlator.saipen;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

/**
 * Where PinchLog's lines go: logcat (SaiPen), the speed log, and FILE in the
 * app's own folder, which Report a problem shows. The file is written on a
 * thread of its own, off the touch path. Before a session's first line a
 * line says what the screen was like.
 */
public final class PinchLogs {
    private static final String TAG = "SaiPen";
    /** The SAI screen's PinchLog now, for the frame and upload hooks (SpeedSession). */
    public static volatile PinchLog current;

    private static final ExecutorService writer = Guard.worker("sai-pinch-log");

    /* what SAI's process and the cores did during a gesture (PinchProbe),
     * on a thread of its own: reading /proc for every SAI thread takes a few ms */
    private static final java.util.concurrent.ScheduledExecutorService probeThread =
        Guard.timer("sai-pinch-probe");
    private static final PinchProbe probe = new PinchProbe(new File("/proc"),
        new File("/sys/devices/system/cpu/cpufreq"), SaiProcessWatch.commOf("sai2.exe"));
    private static PinchProbe.Snapshot before;
    private static long[] gcBefore;
    private static java.util.concurrent.ScheduledFuture<?> clocks;
    /** Clock samples this far apart during a gesture. */
    private static final long CLOCK_EVERY_MS = 10;

    private static volatile java.util.function.Consumer<String> save;
    /** Missed taps in the file, at most this many a session: the gestures need its room. */
    private static final int MAX_MISSED_TAPS = 3;
    private static int missedTaps;

    private PinchLogs() {}

    /** A finger's touch that was nearly a tap (TouchpadView): people whose taps do nothing. */
    public static void missedTap(long ms, float px, long maxMs, float maxPx) {
        String text = String.format(Locale.ROOT, "no tap: a finger was down %d ms and moved %.0f px (a tap: under %d ms and %.0f px)",
            ms, px, maxMs, maxPx);
        Log.i(TAG, text);
        java.util.function.Consumer<String> s = save;
        if (s != null && missedTaps++ < MAX_MISSED_TAPS) s.accept(text);
    }

    /** A two-finger gesture began: SAI's process and the app's GC now, and
     *  the clocks sampled until its line is written. */
    public static void begun() {
        probeThread.execute(() -> {
            before = probe.snapshot();
            gcBefore = gc();
            probe.sampleClocks();   /* also drops samples left from before */
            probe.words(null, null);
            if (clocks != null) clocks.cancel(false);
            clocks = probeThread.scheduleWithFixedDelay(probe::sampleClocks, CLOCK_EVERY_MS, CLOCK_EVERY_MS,
                java.util.concurrent.TimeUnit.MILLISECONDS);
        });
    }

    /** The app's garbage collections so far: count, ms, blocking count, blocking ms. */
    private static long[] gc() {
        String[] keys = {"art.gc.gc-count", "art.gc.gc-time", "art.gc.blocking-gc-count", "art.gc.blocking-gc-time"};
        long[] v = new long[keys.length];
        for (int i = 0; i < keys.length; i++) {
            try { v[i] = Long.parseLong(android.os.Debug.getRuntimeStat(keys[i])); } catch (RuntimeException e) { v[i] = -1; }
        }
        return v;
    }

    /** What the probe saw since begun(), as words for the end of the line. */
    private static String probeWords(Context context) {
        if (clocks != null) {
            clocks.cancel(false);
            clocks = null;
        }
        String w = probe.words(before, probe.snapshot());
        long[] g = gc();
        if (gcBefore != null && g[0] >= 0 && gcBefore[0] >= 0) {
            w += "; app GC " + (g[0] - gcBefore[0]) + " (" + (g[1] - gcBefore[1]) + " ms), blocking "
                + (g[2] - gcBefore[2]) + " (" + (g[3] - gcBefore[3]) + " ms)";
        }
        float hz = refreshRate(context);
        if (hz > 0) w += "; display " + Math.round(hz) + " Hz now";
        return w;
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

    /** A PinchLog for the SAI screen now; `screen` says how it is set up. */
    public static PinchLog start(Context context, String screen) {
        File file = new File(context.getFilesDir(), PinchLog.FILE);
        boolean[] headed = {false};
        missedTaps = 0;
        save = text -> probeThread.execute(() -> {
            String now = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
            String head = null;
            if (!headed[0]) {
                headed[0] = true;
                head = "session " + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date()) + ", " + screen;
            }
            String first = head;
            String line = now + " " + text;
            writer.execute(() -> {
                /* the file itself (lines() takes the folder: given the file, it
                 * read nothing, and every gesture wrote over the ones before) */
                List<String> lines = read(file);
                if (first != null) lines = PinchLog.appended(lines, first, PinchLog.MAX_LINES);
                lines = PinchLog.appended(lines, line, PinchLog.MAX_LINES);
                try {
                    Files.write(file.toPath(), (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
                }
                catch (IOException e) {
                    Guard.caught("pinch log not saved", e);
                }
            });
        });
        java.util.function.Consumer<String> saved = save;
        PinchLog log = new PinchLog(gestureText -> probeThread.execute(() -> {
            String text = gestureText + probeWords(context);
            Log.i(TAG, "pinch: " + text);
            SpeedSession.note("pinch: " + text);
            saved.accept(text);
        }), android.os.SystemClock.uptimeMillis());
        current = log;
        return log;
    }

    /** The session line: what decides how heavy a zoom step is. */
    @SuppressWarnings("deprecation")
    public static String screenWords(Context context, int saiWidth, int saiHeight) {
        String version = "?";
        try {
            version = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        }
        catch (Exception ignored) {}
        float hz = 0;
        try {
            android.view.WindowManager wm = (android.view.WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) hz = wm.getDefaultDisplay().getRefreshRate();
        }
        catch (RuntimeException ignored) {}
        String oneUi = oneUi();
        return "SAI Pen " + version + ", " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
            + ", Android " + android.os.Build.VERSION.RELEASE + (oneUi != null ? ", One UI " + oneUi : "")
            + ", SAI's screen " + saiWidth + "x" + saiHeight + ", display " + Math.round(hz) + " Hz"
            + ", screen drawing " + FrontBuffer.state
            + ", zoom pacing: when SAI has drawn, else quiet " + ZoomPacer.QUIET_MS + " ms, at most " + ZoomPacer.MAX_WAIT_MS + " ms"
            + contextWords(context);
    }

    /** More that could slow a gesture down (ZOOM-LAG-SUSPECTS): the memory
     *  page size, Android's game mode (SAI Pen is a game in its manifest),
     *  split screen, and touch markers some people turn on for videos. */
    static String contextWords(Context context) {
        StringBuilder w = new StringBuilder();
        try {
            w.append(", page size ").append(android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE));
        }
        catch (RuntimeException ignored) {}
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            try {
                android.app.GameManager gm = context.getSystemService(android.app.GameManager.class);
                if (gm != null) {
                    int m = gm.getGameMode();
                    w.append(", game mode ").append(m == 1 ? "standard" : m == 2 ? "performance" : m == 3 ? "battery" : m == 4 ? "custom" : "unsupported");
                }
            }
            catch (RuntimeException ignored) {}
        }
        if (context instanceof android.app.Activity && ((android.app.Activity) context).isInMultiWindowMode()) w.append(", split screen or pop-up");
        try {
            android.content.ContentResolver cr = context.getContentResolver();
            if (android.provider.Settings.System.getInt(cr, "show_touches", 0) != 0) w.append(", show touches on");
            if (android.provider.Settings.System.getInt(cr, "pointer_location", 0) != 0) w.append(", pointer location on");
        }
        catch (RuntimeException ignored) {}
        android.os.PowerManager pm = (android.os.PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm != null && pm.isPowerSaveMode()) w.append(", battery saver on");
        return w.toString();
    }

    /** Samsung's One UI version ("6.1"), null elsewhere. Samsung puts it in
     *  Build.VERSION.SEM_PLATFORM_INT: 150100 is One UI 6.1. */
    public static String oneUi() {
        try {
            int v = android.os.Build.VERSION.class.getField("SEM_PLATFORM_INT").getInt(null);
            return oneUiOf(v);
        }
        catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static String oneUiOf(int semPlatformInt) {
        if (semPlatformInt < 100000) return null;
        int major = (semPlatformInt - 90000) / 10000, minor = (semPlatformInt % 10000) / 100;
        return major + "." + minor;
    }

    /** The saved lines, oldest first. */
    public static List<String> lines(File dir) {
        return read(new File(dir, PinchLog.FILE));
    }

    private static List<String> read(File f) {
        if (!f.isFile()) return new ArrayList<>();
        try {
            List<String> out = new ArrayList<>(Arrays.asList(
                new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n")));
            out.removeIf(l -> l.trim().isEmpty());
            return out;
        }
        catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public static void frame(long start, long end) {
        PinchLog p = current;
        if (p != null) p.frame(start, end);
    }

    /** Android's frame timestamps for a frame (SpeedSession, GlassTimes). */
    public static void glass(long frameStart, long shown) {
        PinchLog p = current;
        if (p != null) p.glass(frameStart, shown);
    }

    public static void upload(long micros, long bytes) {
        PinchLog p = current;
        if (p != null) p.upload(micros, bytes);
    }
}

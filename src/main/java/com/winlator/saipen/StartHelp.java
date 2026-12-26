package com.winlator.saipen;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import com.winlator.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * SAI's start, made shorter: Pen's side. saistart.dll (saistart/saistart.c says
 * where the time goes) answers inside SAI what SAI otherwise asks Wine for again
 * and again; Pen brings it the names of the brush files there is nothing to look
 * up in (BrushFiles), and lifts its cover once the DLL says SAI is ready.
 *
 * It works from the first start on: nothing is kept from one start to the next.
 *
 * If SAI stops with an error while it starts this way, this Pen starts this SAI
 * the old way from then on. If SAI did not come up twice in a row for another
 * reason (closed too early, or it hung), the next start is the old way (Past).
 * The old way means Wine with all its programs too (WineParts). Another program,
 * started from Winlator's own screens, always gets that.
 */
public final class StartHelp {
    static final String DLL_ASSET = "saipen/saistart.dll";
    static final String DLL = "windows/system32/saistart.dll";

    /** Speed tests only, no switch in the app: 0 SAI starts the old way, 1 (or
     *  empty) with this help, 2 the DLL only says when SAI is ready, 3 all but the
     *  folders listed ahead.
     *      adb shell setprop debug.saipen.start_help 0 */
    public static final String PROP = "debug.saipen.start_help";

    static final String PREF_BAD = "saipen_start_help_bad";
    static final String PREF_TRIES = "saipen_start_help_tries";
    static final String PREF_SAVES = "saipen_start_help_saves";

    /** null: this SAI starts the old way. */
    private static volatile StartPage page;
    /** null: no SAI starts. */
    private static volatile Past past;
    private static volatile String who = "";
    private static volatile String files = "";
    private static volatile boolean oldWay;
    private static volatile boolean cameUpBefore;

    private StartHelp() {}

    /** How the starts before this one went, and which way the next one goes. */
    static final class Past {
        static final int TRIES = 2, SAVES = 2;

        /** The Pen and SAI that start the old way for good ("": none). */
        String bad;
        /** Short starts in a row SAI did not come up in, and how often the old way then did it. */
        int tries, saves;
        /** The start now goes the old way to see whether SAI comes up so. */
        boolean saving;

        Past(String bad, int tries, int saves) {
            this.bad = bad;
            this.tries = tries;
            this.saves = saves;
        }

        /** Before a start; `lastCameUp`: SAI came up in the last short one. True: this one is short too. */
        boolean mayHelp(String who, boolean lastCameUp) {
            if (lastCameUp) tries = saves = 0;
            boolean given = who.equals(bad);
            saving = !given && tries >= TRIES;
            boolean may = !given && !saving;
            tries = may ? tries + 1 : 0;
            return may;
        }

        /** SAI is there. If only the old way did that, twice, with no short start in between that worked: it stays. */
        void cameUp(String who) {
            saves = saving ? saves + 1 : 0;
            if (saves >= SAVES) bad = who;
            saving = false;
            tries = 0;
        }
    }

    /** This start goes the old way: the short one did not do for this SAI, or it is not SAI. */
    static boolean oldWay() {
        return oldWay;
    }

    /** The start is a short one (not a speed test the old way either). */
    static boolean helps() {
        return page != null;
    }

    /** SAI came up in the last short start. */
    static boolean cameUpBefore() {
        return cameUpBefore;
    }

    /** Before SAI starts; not on the UI thread's time: the files are read on threads of their own.
     *  `sai`: the sai2.exe that starts, null when another program does. */
    static void prepare(Context context, File driveC, File settings, File sai) {
        page = null;
        past = null;
        files = "";
        File dll = new File(driveC, DLL);
        if (sai == null) {
            oldWay = true;
            dll.delete();                /* winhandler.exe goes by whether it is there */
            return;
        }
        SharedPreferences prefs = android.preference.PreferenceManager.getDefaultSharedPreferences(context);
        who = SaiEndedNotice.versionCode(context) + "|" + StartupCover.identity(sai);
        File file = new File(driveC, StartPage.FILE);
        Past before = new Past(prefs.getString(PREF_BAD, ""), prefs.getInt(PREF_TRIES, 0), prefs.getInt(PREF_SAVES, 0));
        int how = PenInput.intProperty(PROP, 1, 3);
        cameUpBefore = StartPage.cameUp(file);
        oldWay = !before.mayHelp(who, cameUpBefore);
        boolean on = how != 0 && !oldWay;
        if (how == 0) before.tries = 0;  /* a speed test the old way says nothing about the short one */
        keep(prefs, before);
        past = before;
        if (!on) {
            dll.delete();
            return;
        }
        try {
            FileUtils.copy(context, DLL_ASSET, dll);
            StartPage p = StartPage.create(file, how == 2 ? StartPage.WAITS
                : StartPage.FILES | StartPage.WINDOWS | StartPage.WAITS | (how == 3 ? 0 : StartPage.FOLDERS));
            page = p;
            if (how == 2) return;
            p.reading();
            Thread reader = new Thread(Guard.wrap("reading brush files", () -> read(p, settings)), "saipen-brush-files");
            reader.setDaemon(true);
            reader.start();
        }
        catch (IOException | RuntimeException e) {
            page = null;
            dll.delete();
            Guard.caught("SAI's shorter start", e);
        }
    }

    private static void keep(SharedPreferences prefs, Past p) {
        prefs.edit().putString(PREF_BAD, p.bad).putInt(PREF_TRIES, p.tries).putInt(PREF_SAVES, p.saves).apply();
    }

    private static void read(StartPage p, File settings) {
        long from = SystemClock.uptimeMillis();
        boolean done = false;
        try {
            List<String> all = BrushFiles.inis(settings);
            List<String> without = BrushFiles.withoutOrders(settings, all, BrushFiles.THREADS);
            int in = p.list(without);
            done = true;
            files = all.size() + " brush files read in " + (SystemClock.uptimeMillis() - from) + " ms, "
                + (all.size() - in) + " of them left to Wine";
        }
        catch (InterruptedException ignored) {}
        finally {
            if (!done) p.noList();       /* SAI must not wait for it */
        }
    }

    /** SAI says it waits for the person; false without the help. */
    static boolean saiReady() {
        StartPage p = page;
        return p != null && p.waits();
    }

    /** SAI is there, seen by itself or by the old rule. Not yet with a question
     *  of SAI's: then the next start looks at how this one went (prepare). */
    static void saiCameUp(SharedPreferences prefs) {
        StartPage p = page;
        Past now = past;
        if (now == null || p != null && p.waits() && !p.up()) return;
        now.cameUp(who);
        keep(prefs, now);
    }

    /** SAI stopped with an error of its own: while it started with this help? */
    static void saiCrashed(SharedPreferences prefs) {
        StartPage p = page;
        Past now = past;
        if (now == null || p == null || !p.in() || p.up()) return;
        now.bad = who;
        keep(prefs, now);
        SpeedSession.note("SAI stopped while it started: from now on the old way");
    }

    /** For the end of the speed log, if SAI was not up yet when the cover went; or null. */
    static String lateWords() {
        StartPage p = page;
        return p == null || p.get(StartPage.AT_ASKED_MS) == 0 ? null : words();
    }

    /** For the speed log. */
    static String words() {
        StartPage p = page;
        return p == null ? "the old way" : files + "; " + p.words();
    }
}

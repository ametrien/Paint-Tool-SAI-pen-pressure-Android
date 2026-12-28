package com.winlator.saipen;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.winlator.xserver.Window;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Did SAI open WinTab in this session? For Report a problem, with or without
 * the speed log. Pen's pressure and its zoom steps go through our
 * wintab32.dll, so a report about either should say it.
 *
 * Only our own DLL is asked: it writes "open=1" into C:\wt_status.txt about
 * once a second once a program has opened WinTab through it. No file at all:
 * nothing has loaded the DLL.
 *
 * THE TRAP: the file stays when SAI ends, so the next session read the "open"
 * of the one before. forget() takes it away before Wine starts.
 *
 * "No" is said only after SAI's main window has been on the screen for WAIT_MS
 * (a question of SAI's at the start is smaller, and WinTab may come after it).
 * It says what was seen, not that something is wrong: which gestures and
 * strokes still work then has not been measured.
 *
 * SAI opens WinTab with all three choices of its "Pen Tablet Control API", so
 * "open" alone says little (it said "as it should be" with the wrong one). How
 * SAI asks for the tablet tells Ver.1 Compatible Method apart, and the DLL
 * writes that down (ctxopts). Seen on a Tab S6 Lite with Alpha.2026.12.28,
 * 2026-12-28: 5 with Use WinTab API, 4 with Ver.1. With Use Windows API it is 5
 * again, and rightly so: SAI falls back to WinTab in Wine, its Options show Use
 * WinTab API in bold, the one it really uses.
 *
 * A change in SAI's Options counts from its next start. So once they have been
 * open, what was seen before is not said any more.
 */
public final class WinTabCheck {
    enum State { UNKNOWN, OPEN, NOT_OPEN,
        /** WinTab is open, but with Ver.1 Compatible Method: one tap can count as several clicks. */
        VER1 }

    static final String PREF = "saipen_wintab_seen";
    static final long WAIT_MS = 20_000;
    private static final long EVERY_MS = 2_000;
    private static final String STATUS = "wt_status.txt";

    private static volatile ScheduledExecutorService thread;
    /** The old status could not be taken away: nothing it says counts. */
    private static volatile boolean stale;
    /** The title of SAI's Options window; in a SAI in another language it has another one, not seen yet. */
    private static final String OPTIONS = "Options";
    /** SAI's Options have been open since it started. */
    private static volatile boolean options;

    private State state = State.UNKNOWN;
    private long waited;

    /**
     * @param passed ms since the last look
     * @param shown  SAI's main window is on the screen, and Pen too
     * @param status C:\wt_status.txt, null if there is none
     * @return the state if it is new, else null. NOT_OPEN can still become OPEN, not the other way.
     */
    State look(long passed, boolean shown, String status) {
        if (state == State.OPEN || state == State.VER1) return null;
        if (isOpen(status)) return state = isVer1(status) ? State.VER1 : State.OPEN;
        if (state == State.NOT_OPEN || !shown) return null;
        waited += passed;
        return waited < WAIT_MS ? null : (state = State.NOT_OPEN);
    }

    static boolean isOpen(String status) {
        if (status == null) return false;
        for (String line : status.split("\n")) if (line.trim().equals("open=1")) return true;
        return false;
    }

    /** SAI asked for the tablet without CXO_SYSTEM (1). An older DLL does not say how it asked: no. */
    static boolean isVer1(String status) {
        if (status == null) return false;
        for (String line : status.split("\n")) {
            String l = line.trim();
            if (!l.startsWith("ctxopts=")) continue;
            try { return (Long.parseLong(l.substring(8)) & 1) == 0; }
            catch (NumberFormatException e) { return false; }
        }
        return false;
    }

    /** What is kept of what was seen: nothing sure once SAI's Options have been open. */
    static State kept(State seen, boolean optionsOpened) {
        return optionsOpened ? State.UNKNOWN : seen;
    }

    /** SAI's main window by its size: at least half the screen each way. */
    static boolean isMain(String title, int transientFor, int width, int height, int screenWidth, int screenHeight) {
        return SaiClosing.isSaiMainWindow(title, transientFor) && width * 2 >= screenWidth && height * 2 >= screenHeight;
    }

    /** What is kept: "OPEN 2026-12-27 22:30". */
    static String stored(State s, String when) {
        return s.name() + " " + when;
    }

    /** What was seen the last time SAI ran. */
    static State seen(String stored) {
        if (stored != null) for (State s : State.values()) if (stored.startsWith(s.name() + " ")) return s;
        return State.UNKNOWN;
    }

    /** When that was, "" if not known. */
    static String when(String stored) {
        return seen(stored) == State.UNKNOWN ? "" : stored.substring(stored.indexOf(' ') + 1);
    }

    /** For the report. */
    static String words(String stored) {
        if (stored != null) {
            int space = stored.indexOf(' ');
            String s = space < 0 ? stored : stored.substring(0, space), when = space < 0 ? "?" : stored.substring(space + 1);
            if (s.equals(State.OPEN.name())) return "yes (seen " + when + ")";
            if (s.equals(State.VER1.name())) return "yes, but with Ver.1 Compatible Method (seen " + when + ")";
            if (s.equals(State.UNKNOWN.name())) return "not known: SAI's Options have been open since it was seen (" + when + ")";
            if (s.equals(State.NOT_OPEN.name())) return "NO, SAI had not opened it (seen " + when + ")";
        }
        return "not known yet";
    }

    /** SAI's own sai2.ini can overrule the option in its dialog: "yes" there means Windows API always. */
    static boolean forcedOff(String ini) {
        if (ini == null) return false;
        for (String line : ini.split("\n")) {
            String l = line.trim().toLowerCase(Locale.ROOT);
            int eq = l.indexOf('=');
            if (l.startsWith("alwaysusetabletpcapi") && eq > 0) {
                String v = l.substring(eq + 1).trim();
                return v.equals("yes") || v.equals("y");
            }
        }
        return false;
    }

    /* ---- on the device ---- */

    /** Before Wine starts (SaiPenSetup). */
    static void forget(File driveC) {
        File f = new File(driveC, STATUS);
        f.delete();
        stale = f.exists();
        options = false;
    }

    /** A window of SAI's came up (StartupCover). */
    static void windowShown(Context context, String title) {
        if (options || !OPTIONS.equals(title)) return;
        options = true;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        if (seen(prefs.getString(PREF, null)) == State.UNKNOWN) return;
        prefs.edit().putString(PREF, stored(State.UNKNOWN, now())).apply();
        Log.i("SaiPen", "SAI's Options are open: its pen setting is known again after the next start");
    }

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date());
    }

    /** The report's line. */
    static String report(SharedPreferences prefs, File saiDir) {
        String words = words(prefs.getString(PREF, null));
        try {
            File ini = saiDir == null ? null : new File(saiDir, "sai2.ini");
            if (ini != null && ini.isFile() && forcedOff(SaiLanguage.Ini.decode(Files.readAllBytes(ini.toPath())).text))
                words += "; sai2.ini always chooses Windows API";
        }
        catch (IOException | RuntimeException ignored) {}
        return words;
    }

    /** Once SAI's start cover has gone. */
    static void attach(Activity activity, XServer xServer) {
        ScheduledExecutorService before = thread;
        if (before != null) before.shutdownNow();
        if (stale) return;
        final Context app = activity.getApplicationContext();
        final ScheduledExecutorService timer = Guard.timer("sai-wintab-check");
        thread = timer;
        final WinTabCheck check = new WinTabCheck();
        timer.scheduleWithFixedDelay(() -> {
            State s = check.look(EVERY_MS, !AppSwitch.away() && mainShown(xServer), status());
            if (s == null) return;
            PreferenceManager.getDefaultSharedPreferences(app).edit().putString(PREF, stored(kept(s, options), now())).apply();
            String note = s == State.OPEN ? "SAI has opened WinTab" : s == State.VER1 ? "SAI has opened WinTab with Ver.1 Compatible Method" : "SAI has not opened WinTab, " + WAIT_MS / 1000 + " s after its window came";
            SpeedSession.note(note);
            Log.i("SaiPen", note);
            if (s != State.NOT_OPEN) timer.shutdown();
        }, EVERY_MS, EVERY_MS, TimeUnit.MILLISECONDS);
    }

    private static String status() {
        File sent = PenSampleSender.statusFile;    /* on Wine's C: too */
        if (sent == null) return null;
        try {
            return new String(Files.readAllBytes(new File(sent.getParentFile(), STATUS).toPath()), StandardCharsets.UTF_8);
        }
        catch (IOException e) {
            return null;
        }
    }

    private static boolean mainShown(XServer x) {
        try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER)) {
            return mainShown(x.windowManager.rootWindow, x.screenInfo.width, x.screenInfo.height);
        }
    }

    private static boolean mainShown(Window w, int screenWidth, int screenHeight) {
        for (Window c : w.getChildren()) {
            if (!c.attributes.isMapped()) continue;
            if (!c.isDesktopWindow() && isMain(c.getName(), c.getTransientFor(), c.getWidth(), c.getHeight(), screenWidth, screenHeight)) return true;
            if (mainShown(c, screenWidth, screenHeight)) return true;
        }
        return false;
    }
}

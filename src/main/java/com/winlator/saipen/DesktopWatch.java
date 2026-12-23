package com.winlator.saipen;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.preference.PreferenceManager;

import com.winlator.xserver.Window;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Wine's desktop and SAI's window at the start (DesktopInput, issue #14):
 * keeps the input of SAI's windows when the desktop comes after them, and
 * notes the order in the speed log and, for the last starts, in Report a
 * problem. Called on the X server's thread (XServerDisplayActivity's window
 * listener), one per SAI start.
 */
public final class DesktopWatch {
    static final String PREF = "saipen_start_order";
    /** starts kept for the report */
    static final int KEEP = 5;
    /** times SAI lost the focus kept of one start */
    static final int LOST_KEEP = 5;

    private final SharedPreferences prefs;
    private final Context context;
    /** for SaiWake; null if not started from Winlator's display activity */
    private final com.winlator.xserver.XServer xServer;
    private final long startMs = SystemClock.uptimeMillis();
    private final String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date());
    private final List<String> parts = new ArrayList<>();
    private long desktopAfterMs = -1;
    private boolean saiSeen;
    private int lostTimes;

    public DesktopWatch(Context context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        this.context = context.getApplicationContext();
        xServer = context instanceof com.winlator.XServerDisplayActivity
            ? ((com.winlator.XServerDisplayActivity) context).getXServer() : null;
        AppSwitch.started();
    }

    /** Winlator's desktop rule (XServerDisplayActivity): an explorer.exe window shown for the first time. */
    public synchronized void desktopShown(Window desktop) {
        DesktopInput.Result r = DesktopInput.desktopShown(new XNode(desktop));
        long after = SystemClock.uptimeMillis() - startMs;
        boolean first = desktopAfterMs < 0;
        if (first) desktopAfterMs = after;
        /* Wine's taskbar and tray are explorer.exe windows too: only the
         * first one is noted, the others only if they had SAI's windows */
        if (first || r.kept > 0) note(DesktopInput.desktopText(after, r));
        /* shown after SAI's window: it may have taken the foreground from SAI (SaiWake) */
        if (saiSeen && xServer != null) SaiWake.later("1 s after a window of Wine's desktop came after SAI's", 1000, this::noteFromElsewhere, true);
    }

    /** Any window shown: the first time it is SAI's main window, the order is noted. */
    public synchronized void mapped(Window window) {
        if (saiSeen) return;
        String title = window.getName();
        if (title == null || !title.startsWith(DesktopInput.SAI_TITLE)) return;
        saiSeen = true;
        note(DesktopInput.saiText(SystemClock.uptimeMillis() - startMs, insideDesktop(window), desktopAfterMs));
        /* the speed log: what SAI and the app run on at the start (AppSwitch, #19) */
        AppSwitch.noteSoon(context, "a second after SAI's window came");
        /* SAI with a licence goes straight to this window, and if nothing
         * makes it active it eats every click (SaiWake, #14, #18). What was
         * done goes into the start order, so Report a problem shows it. */
        if (xServer != null) {
            SaiWake.saiShown(xServer, window, this::lost);
            SaiWake.later("3 s after SAI's window", 3000, this::noteFromElsewhere, true);
        }
    }

    private static boolean insideDesktop(Window window) {
        for (Window w = window.getParent(); w != null; w = w.getParent()) {
            if (w.isDesktopWindow()) return true;
        }
        return false;
    }

    /** note() from another thread (SaiWake's) */
    private synchronized void noteFromElsewhere(String text) {
        note(text);
    }

    /** SAI was not active at some later moment, and what was done (SaiWake.lost).
     *  The first few of a start go into the report, all of them into the speed log. */
    private synchronized void lost(String text) {
        String at = DesktopInput.seconds(SystemClock.uptimeMillis() - startMs) + " " + text;
        if (++lostTimes <= LOST_KEEP) note(at);
        else SpeedSession.note(at);
    }

    private void note(String text) {
        SpeedSession.note(text);
        boolean again = !parts.isEmpty();
        parts.add(text);
        String line = stamp + ": " + String.join("; ", parts);
        prefs.edit().putString(PREF, DesktopInput.withStart(prefs.getString(PREF, ""), line, again, KEEP)).apply();
    }

    /** For Report a problem: the last starts, oldest first. */
    public static List<String> lastStarts(SharedPreferences prefs) {
        String stored = prefs.getString(PREF, "");
        if (stored == null || stored.isEmpty()) return Collections.emptyList();
        return Arrays.asList(stored.split("\n"));
    }

    /** One X window for DesktopInput. */
    private static final class XNode implements DesktopInput.Node {
        private final Window w;

        XNode(Window w) {
            this.w = w;
        }

        @Override
        public Object owner() {
            return w.originClient;
        }

        @Override
        public String className() {
            return w.getClassName();
        }

        @Override
        public List<XNode> children() {
            List<Window> windows = w.getChildren();
            List<XNode> nodes = new ArrayList<>(windows.size());
            for (Window c : windows) nodes.add(new XNode(c));
            return nodes;
        }

        @Override
        public void disable() {
            w.attributes.setEnabled(false);
        }
    }
}

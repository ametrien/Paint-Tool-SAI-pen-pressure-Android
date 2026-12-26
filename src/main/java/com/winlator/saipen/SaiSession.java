package com.winlator.saipen;

import android.app.Activity;
import android.graphics.Color;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.winhandler.SaiPenRequests;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;
import com.winlator.xserver.XServer;

import java.io.File;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Ends a SAI session when SAI closes (SaiProcessWatch says when): closing
 * SAI with its own red cross used to leave an empty Wine desktop.
 */
public final class SaiSession {
    private static final String TAG = "SaiPen";

    private SaiSession() {}

    /* this session's closing cover, for an exit from the menu */
    private static Runnable coverUp;

    /** A frame for the closing cover to show before Wine is stopped. */
    private static final long COVER_FIRST_MS = 120;

    /**
     * Leaves without asking SAI (leave() asks it first): the closing
     * cover up and the on-screen keys away first, then `exit` (Winlator's,
     * which stops Wine on this thread and restarts the app). Without it the
     * screen froze on SAI, then black, with the keys still there. On the UI
     * thread.
     */
    public static void exitCovered(Runnable exit) {
        Runnable up = coverUp;
        if (up == null) {
            exit.run();
            return;
        }
        Guard.run("the closing cover", up);   /* without it SAI still closes */
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(exit, COVER_FIRST_MS);
    }

    /** Tests only, from a computer: "silent", and SAI is not told to close, as if
     *  it did not answer (adb shell setprop debug.saipen.exit silent). */
    static final String PROP_EXIT = "debug.saipen.exit";

    /* for leave(): this session's, and how SAI is */
    private static volatile SaiExit leaving;
    private static volatile SaiClosing closingNow;
    private static volatile boolean saiRuns, saiRan;

    /** winhandler.exe's answer to SaiPenRequests.askState (WinHandler). */
    public static void saiState(int state) {
        SpeedSession.saiState(state);
        SaiExit e = leaving;
        if (e != null) e.state(state);
    }

    private static boolean closesAlready() {
        SaiClosing c = closingNow;
        return ending || closedStuck || c != null && c.covered();
    }

    /**
     * The side menu's Exit and "Pen: licence and settings" (SaiExit says what
     * happens when): SAI is told to close as its red cross does it, and the
     * session ends by itself once SAI has gone (watch). `exit`: Winlator's,
     * for when there is no SAI to wait for. On the UI thread.
     */
    public static void leave(XServerDisplayActivity activity, Runnable exit) {
        SaiExit e = leaving;
        if (sai == null || e == null) {   /* another program, not SAI */
            exitCovered(exit);
            return;
        }
        SaiExit.Step step = e.tapped(closesAlready(), StartupCover.up, saiRuns, saiRan, SystemClock.uptimeMillis());
        Log.i(TAG, "Exit: " + step);
        switch (step) {
            case LEAVE:
                exitCovered(exit);
                break;
            case ASK_STARTING:
                CloseSaiDialog.leave(activity, R.string.saipen_exit_starting_title, R.string.saipen_exit_starting,
                    () -> exitCovered(exit));
                break;
            case ASK_CLOSING:
                CloseSaiDialog.leave(activity, R.string.saipen_exit_closing_title, R.string.saipen_exit_closing,
                    () -> exitCovered(exit));
                break;
            case CLOSE:
                closeAndLook(activity, e);
                break;
            default:
        }
    }

    private static void closeAndLook(XServerDisplayActivity activity, SaiExit e) {
        final com.winlator.winhandler.WinHandler h = activity.getWinHandler();
        final long from = SystemClock.uptimeMillis();
        Guard.run("Exit: letting go of the keys", FloatingKeys::letGo);
        SaiPenRequests.askState(h);
        if (!"silent".equals(PenInput.systemProperty(PROP_EXIT).trim())) SaiPenRequests.closeSai(h);
        final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
        final android.app.AlertDialog[] told = {null};
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                SaiExit.Step step = e.look(closesAlready(), SystemClock.uptimeMillis());
                if (step != SaiExit.Step.NONE)
                    Log.i(TAG, "Exit: " + step + " after " + (SystemClock.uptimeMillis() - from) + " ms");
                switch (step) {
                    case DONE:
                        if (told[0] != null) told[0].dismiss();
                        break;
                    case TELL_WINDOW:
                        CloseSaiDialog.tell(activity, R.string.saipen_exit_window_title,
                            activity.getString(R.string.saipen_exit_window));
                        break;
                    case TELL_SILENT:
                        told[0] = CloseSaiDialog.tell(activity, R.string.saipen_exit_silent_title,
                            activity.getString(R.string.saipen_exit_silent, (int) (SaiExit.ANSWER_MS / 1000)));
                        /* read: without this the next Exit would do nothing */
                        told[0].setOnDismissListener(d -> e.stop());
                        break;
                    default:
                }
                if (!e.waiting()) return;
                SaiPenRequests.askState(h);
                ui.postDelayed(this, SaiExit.LOOK_MS);
            }
        }, SaiExit.LOOK_MS);
    }

    /* for closeStuck(): this session's SAI, its exit, and how far it is */
    private static volatile String sai;
    private static volatile Runnable exitNow;
    private static volatile boolean closedStuck, ending;

    /** A SAI that was ended is gone from the process list well before this;
     *  if not, Pen's screen comes back all the same. */
    private static final long STUCK_GONE_MS = 5000;

    /**
     * Ends a SAI that does not answer (CloseSaiDialog, after a yes). Asking
     * it, as the red cross does, is no use: it would have to answer. Its
     * process is ended, and then everything goes on as after any close
     * (watch() sees it gone): the timelapse's last frames, the drawings, the
     * time per drawing, Pen's screen. SAI has no time to tidy up, so its own
     * copies of the drawing stay for its Recover Work. Before that, one last
     * look at what it is doing, for the report. On the UI thread.
     */
    public static void closeStuck() {
        String exe = sai;
        Runnable exit = exitNow;
        if (exe == null || exit == null || closedStuck) return;
        closedStuck = true;
        SpeedSession.closedStuck();
        Runnable up = coverUp;
        if (up != null) Guard.run("the closing cover", up);
        ScheduledExecutorService t = Guard.timer("sai-close-stuck");
        t.execute(() -> {
            File container = SaiPenSetup.containerRoot;
            if (container != null) SpeedSession.lastLook(new File(container, ".wine/drive_c"));
            java.util.List<Integer> pids = SaiProcessWatch.pids(new File("/proc"), exe);
            Log.i(TAG, "SAI does not answer, closed by hand: ending process " + pids);
            for (int pid : pids) com.winlator.core.ProcessHelper.killProcess(pid);
        });
        t.schedule(() -> {
            if (ending) return;
            Log.w(TAG, "SAI's process still there " + STUCK_GONE_MS + " ms after it was ended: leaving without it");
            new android.os.Handler(android.os.Looper.getMainLooper()).post(exit);
        }, SpeedSession.LAST_LOOK_MAX_MS + STUCK_GONE_MS, TimeUnit.MILLISECONDS);
    }

    /** How often the process list is read. Cheap: the app sees only its
     *  own few dozen processes. */
    private static final long POLL_MS = 250;

    /** How long to wait for SAI's exit code once its process has gone. */
    private static final long EXIT_CODE_WAIT_MS = 1500;

    /**
     * Watches for `exeName` (sai2.exe). When SAI's main window goes, puts up
     * the closing cover at once (SaiClosing); when SAI's process has gone,
     * runs `exitSession` (Winlator's own exit, which brings back SAI Pen's
     * screen).
     */
    public static void watch(Activity activity, FrameLayout root, XServer xServer, String exeName,
                             Runnable exitSession) {
        /* a second screen, if the X screen has a strip for it (prototype) */
        SecondScreen.attach(activity, xServer);
        final SaiProcessWatch watch = new SaiProcessWatch();
        final SaiClosing closing = new SaiClosing();
        final View[] cover = {null};
        final Runnable showCover = () -> {
            if (cover[0] != null) return;
            cover[0] = closingCover(activity);
            /* above the floating keys and the red Exit SAI, which have a raised elevation */
            cover[0].setElevation(64 * activity.getResources().getDisplayMetrics().density);
            root.addView(cover[0], new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            /* the on-screen keys and keyboard go at once, not only behind the
             * cover: nothing of them is left to show on the way out */
            FloatingKeys.hideForClosing();
            PadKeyboard.hideForClosing();
            PenPanel.hideForClosing();
            ReferencePanel.hideForClosing();
            /* the renderer may draw again once this frame, with the cover and
             * without the keys, is on its way to the screen (holdFrames) */
            final Runnable release = () -> holdFrames(activity, false);
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q)
                root.getViewTreeObserver().registerFrameCommitCallback(release);
            else root.postDelayed(release, 50);
        };
        final Runnable hideCover = () -> {
            if (cover[0] == null) return;
            holdFrames(activity, false);
            emptyScreenGrey(activity, false);
            root.removeView(cover[0]);
            cover[0] = null;
            /* SAI is back after all: the keys as they were */
            FloatingKeys.showAfterClosing();
            PadKeyboard.showAfterClosing();
            PenPanel.showAfterClosing();
            ReferencePanel.showAfterClosing();
        };
        coverUp = showCover;
        closingNow = closing;
        saiRuns = saiRan = false;
        leaving = new SaiExit();
        sai = exeName;
        exitNow = exitSession;
        final Runnable checkBack = () -> {
            if (closing.stillBack(SystemClock.uptimeMillis())) {
                Log.i(TAG, "SAI's window stayed back: closing cover down");
                hideCover.run();
            }
        };

        xServer.windowManager.addOnWindowModificationListener(SessionGuard.windows("SAI's window coming and going", new WindowManager.OnWindowModificationListener() {
            @Override
            public void onUnmapWindow(Window window) {
                if (window.isDesktopWindow() || !SaiStartup.isSaiTitle(window.getName())) return;
                /* not SAI's own dialogs: No on its "quit?" one must leave SAI as it was.
                 * Once the cover is up, any SAI window going counts (exit flicker). */
                if (!closing.covered() && !SaiClosing.isSaiMainWindow(window.getName(), window.getTransientFor())) return;
                /* SAI's own Save dialog going (Cancel) leaves SAI's main window up */
                boolean other = anySaiWindowShown(xServer.windowManager.rootWindow, window);
                if (closing.onSaiWindowGone(SystemClock.uptimeMillis(), other)) {
                    Log.i(TAG, "SAI's window went: closing cover up");
                    /* here, not on the UI thread: before the renderer draws the
                     * screen without SAI's window (see emptyScreenGrey) */
                    holdFrames(activity, true);
                    emptyScreenGrey(activity, true);
                    activity.runOnUiThread(showCover);
                    /* never held for long, whatever happens to the UI thread's frame */
                    root.postDelayed(() -> holdFrames(activity, false), HOLD_MAX_MS);
                }
                /* minimized with its title bar's button, not closed: no taskbar
                 * to bring it back from, so winhandler.exe restores it (only a
                 * minimized one; a closing SAI is left to close) */
                if (activity instanceof XServerDisplayActivity)
                    SaiPenRequests.restoreSai(((XServerDisplayActivity) activity).getWinHandler());
            }

            @Override
            public void onMapWindow(Window window) {
                if (window.isDesktopWindow() || !SaiStartup.isSaiTitle(window.getName())) return;
                /* only a window that stays: one SAI shows for a moment while
                 * it ends would take the cover down, black with the keys */
                if (closing.covered()) {
                    closing.onSaiWindowBack(SystemClock.uptimeMillis());
                    root.postDelayed(checkBack, SaiClosing.BACK_STAY_MS + 50);
                }
            }
        }));

        /* gestures' Bring SAI back reaches this session's winhandler.exe */
        if (activity instanceof XServerDisplayActivity)
            SaiPenRequests.setCurrent(((XServerDisplayActivity) activity).getWinHandler());
        /* SAI is open: if nothing removes this, SAI did not close by itself (SaiEnded) */
        SaiEnded.started(activity.getFilesDir(), SaiEndedNotice.versionCode(activity), System.currentTimeMillis());
        SaiEnded.catchAppErrors(activity.getFilesDir());
        final boolean[] onScreen = {true};

        /* the container is only being set up now: its folder is asked for later */
        final TimelapseRecorder timelapse = TimelapseRecorder.start(() -> SaiPenSetup.containerRoot,
            xServer, activity.getFilesDir());

        final File drawingsDir = SaiPenSetup.drawingsFolder();
        drawingsDir.mkdirs();
        android.os.FileObserver observerTemp = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                observerTemp = new android.os.FileObserver(drawingsDir,
                    android.os.FileObserver.CLOSE_WRITE | android.os.FileObserver.MOVED_TO) {
                    @Override
                    public void onEvent(int event, String path) {
                        if (path == null || path.startsWith(".")) return;
                        SpeedSession.fileSaved(path);
                        if (DeviceDrawings.isDrawing(path) || path.toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")) {
                            File f = new File(drawingsDir, path);
                            if (f.isFile()) SaiPenSetup.scanFile(activity, f);
                        }
                    }
                };
            } else {
                observerTemp = new android.os.FileObserver(drawingsDir.getAbsolutePath(),
                    android.os.FileObserver.CLOSE_WRITE | android.os.FileObserver.MOVED_TO) {
                    @Override
                    public void onEvent(int event, String path) {
                        if (path == null || path.startsWith(".")) return;
                        SpeedSession.fileSaved(path);
                        if (DeviceDrawings.isDrawing(path) || path.toLowerCase(java.util.Locale.ROOT).endsWith(".mp4")) {
                            File f = new File(drawingsDir, path);
                            if (f.isFile()) SaiPenSetup.scanFile(activity, f);
                        }
                    }
                };
            }
            observerTemp.startWatching();
        }
        catch (Throwable t) {
            Guard.caught("drawings FileObserver not started", t);
        }
        final android.os.FileObserver observer = observerTemp;

        final android.app.Application.ActivityLifecycleCallbacks lifecycle =
            new android.app.Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityPaused(Activity a) {
                    if (a == activity) SaiPenSetup.scanDrawings(activity);
                }
                @Override public void onActivityResumed(Activity a) {}
                @Override public void onActivityCreated(Activity a, android.os.Bundle b) {}
                /* started to stopped: on the screen, even behind a dialog or in split screen */
                @Override public void onActivityStarted(Activity a) {
                    if (a == activity) onScreen[0] = true;
                }
                @Override public void onActivityStopped(Activity a) {
                    if (a == activity) onScreen[0] = false;
                }
                @Override public void onActivitySaveInstanceState(Activity a, android.os.Bundle b) {}
                @Override public void onActivityDestroyed(Activity a) {}
            };
        activity.getApplication().registerActivityLifecycleCallbacks(lifecycle);

        final ScheduledExecutorService thread = Guard.timer("sai-process-watch");
        thread.scheduleWithFixedDelay(() -> {
            long now = SystemClock.uptimeMillis();
            boolean running = SaiProcessWatch.isRunning(new File("/proc"), exeName);
            saiRuns = running;
            if (running) saiRan = true;
            if (closing.giveUp(running, now)) {
                Log.i(TAG, "SAI still runs " + SaiClosing.GIVE_UP_MS + " ms after its window went: closing cover down");
                activity.runOnUiThread(hideCover);
            }
            if (closing.stillBack(now)) {
                Log.i(TAG, "SAI's window stayed back: closing cover down");
                activity.runOnUiThread(hideCover);
            }
            if (!watch.onPoll(running, now)) return;
            ending = true;
            thread.shutdown();
            if (observer != null) {
                try { observer.stopWatching(); } catch (Throwable ignored) {}
            }
            /* SAI is gone and this runs once: whatever fails below, the rest
             * is still done and Pen's screen comes back (exitSession at the
             * end). An error here left "SAI closed" on the screen for good. */
            Guard.run("the end of SAI: Android's callbacks",
                () -> activity.getApplication().unregisterActivityLifecycleCallbacks(lifecycle));
            /* closed by hand because it did not answer: no error of SAI's, and nothing to ask about */
            if (!closedStuck) Guard.run("the end of SAI: how it ended", () -> {
                /* SAI's exit code from winhandler.exe: it may come a moment
                 * after the process has gone from /proc */
                long code = SaiEnded.programExitCode();
                for (int i = 0; code < 0 && i < EXIT_CODE_WAIT_MS / 50; i++) {
                    SystemClock.sleep(50);
                    code = SaiEnded.programExitCode();
                }
                Log.i(TAG, "SAI's exit code: " + (code < 0 ? "not told" : SaiEnded.code(code)));
                if (!onScreen[0]) {
                    /* nobody closes SAI with its cross from another app: Android ended it */
                    Log.i(TAG, "SAI went away while SAI Pen was in the background");
                    SaiEnded.goneInBackground(activity.getFilesDir());
                }
                else if (SaiEnded.saiCrashed(code)) {
                    Log.i(TAG, "SAI stopped with an error of its own");
                    SaiEnded.saiError(activity.getFilesDir(), code);
                    StartHelp.saiCrashed(androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity));
                }
            });
            Log.i(TAG, "SAI closed: back to SAI Pen's screen");
            Guard.run("the end of SAI: the speed log", SpeedSession::finish);
            Guard.run("the end of SAI: the timelapse", timelapse::finish);
            /* what SAI saved inside the app shows on the device at once,
             * behind the closing cover; SAI's process is gone, its files closed.
             * keepOriginals = true: a copy stays inside the app so SAI's
             * Recent list can still open it next session. The copy is harmless:
             * on the next moveDrawingsOut, sameContent() recognises it and
             * does not copy it again (it only takes space inside the app). */
            File container = SaiPenSetup.containerRoot;
            if (container != null) Guard.run("the end of SAI: the drawings", () -> SaiPenSetup.moveDrawingsOut(container, true));
            Guard.run("the end of SAI: telling Android of the drawings", () -> SaiPenSetup.scanDrawings(activity));
            activity.runOnUiThread(() -> {
                long[] wait = {400};
                Guard.run("the end of SAI: the closing cover", () -> {
                    if (cover[0] != null) wait[0] = 100;
                    showCover.run();
                    /* with the closing fade: the picture and words fade out first,
                     * plain grey goes on through the app's restart (a grey start-up
                     * screen) and fades into SAI Pen's screen (CloseFade) */
                    if (androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
                            .getBoolean(CloseFade.PREF, CloseFade.BY_DEFAULT) && cover[0] instanceof ViewGroup) {
                        ViewGroup g = (ViewGroup) cover[0];
                        for (int i = 0; i < g.getChildCount(); i++)
                            g.getChildAt(i).animate().alpha(0f).setDuration(CloseFade.CONTENT_OUT_MS).start();
                        wait[0] = Math.max(wait[0], CloseFade.CONTENT_OUT_MS + 50);
                    }
                });
                /* a moment for a new cover to show before the app restarts */
                root.postDelayed(exitSession, wait[0]);
            });
        }, 2000, POLL_MS, TimeUnit.MILLISECONDS);
    }

    /** Is a SAI window other than `gone` still on the screen? On the X
     *  server's thread, in its window callback. */
    static boolean anySaiWindowShown(Window w, Window gone) {
        if (w == null) return false;
        for (Window c : w.getChildren()) {
            if (c == gone || !c.attributes.isMapped()) continue;
            if (!c.isDesktopWindow() && SaiStartup.isSaiTitle(c.getName())) return true;
            if (anySaiWindowShown(c, gone)) return true;
        }
        return false;
    }

    /** The longest the renderer's frames are held when SAI's window goes. */
    private static final long HOLD_MAX_MS = 300;

    /**
     * No new frame from the renderer from the moment SAI's window goes (true,
     * on the X server's thread, before the renderer hears of it) until the
     * closing cover is on the screen (false). The floating keys and the
     * keyboard are Android views hidden on the UI thread; the renderer drew
     * the screen without SAI's window first, so for one frame they showed on
     * the grey (2026-12-04 recording, 4.41 s). Held, the screen keeps SAI's
     * last picture until the cover is over it. Nothing waits here: the X
     * server's thread goes on at once (a wait for the UI thread could meet a
     * lock the X thread holds).
     */
    static void holdFrames(Activity activity, boolean hold) {
        if (!(activity instanceof XServerDisplayActivity)) return;
        com.winlator.widget.XServerView view = ((XServerDisplayActivity) activity).getXServerView();
        if (view != null) view.holdFrames(hold);
    }

    /**
     * The renderer's empty screen in the cover's grey while SAI's window is
     * gone (true), Winlator's black again when SAI is back (false).
     *
     * THE TRAP: the grey has to be set before the renderer hears that SAI's
     * window went, or the frame it draws next, before the cover (added on the
     * UI thread) is on the screen, is black: a one-frame black flicker on
     * every close (seen 2026-12-04, Tab S6 Lite). Winlator's WindowManager
     * calls its listeners last-added first, and this session's listener is
     * added after the renderer's, so setting it in onUnmapWindow is in time.
     * Only while SAI is closing: while drawing, bars around SAI's picture stay
     * black.
     */
    static void emptyScreenGrey(Activity activity, boolean grey) {
        if (!(activity instanceof XServerDisplayActivity)) return;
        com.winlator.widget.XServerView view = ((XServerDisplayActivity) activity).getXServerView();
        if (view == null || view.getRenderer() == null) return;
        view.getRenderer().setEmptyColor(grey ? (StartupCover.BACKGROUND & 0xFFFFFF) : 0);
    }

    /** "SAI closed. Back to SAI Pen" on StartupCover's grey; also the first
     *  thing on SAI Pen's screen after a session, which fades away (CloseFade). */
    static LinearLayout closingCover(Activity activity) {
        float dp = activity.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(StartupCover.BACKGROUND);
        box.setClickable(true);

        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.mipmap.ic_saipen);
        box.addView(icon, new LinearLayout.LayoutParams((int) (96 * dp), (int) (96 * dp)));

        TextView text = new TextView(activity);
        text.setText(R.string.saipen_closing);
        text.setTextColor(StartupCover.TEXT);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        text.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                                                                     ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (16 * dp);
        box.addView(text, lp);
        return box;
    }
}

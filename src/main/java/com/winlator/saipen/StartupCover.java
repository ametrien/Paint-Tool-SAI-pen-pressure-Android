package com.winlator.saipen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.winlator.R;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;
import com.winlator.xserver.XServer;

/**
 * "Starting SAI" over the session until SAI's window is up and done drawing
 * (the decision is SaiStartup's). Before, the first seconds showed a grey,
 * half-drawn SAI and Wine's empty desktop.
 *
 * The cover takes the touches meant for the screen under it, so a tap while
 * SAI starts cannot land somewhere unexpected. Its decisions go to the log
 * (adb logcat -s SaiPen) for tuning SaiStartup's times on a device.
 */
public final class StartupCover {
    private static final String TAG = "SaiPen";
    private static final String PREF_MENU_HINTS = "saipen_menu_hints_shown";
    private static final int MENU_HINTS = 3;
    /* dark: the owner found the light cover too bright (2026-11-19) */
    static final int BACKGROUND = Color.rgb(0x1E, 0x1E, 0x1E);
    /** The cover fades into SAI when it lifts (on by default), else it is gone at once. */
    public static final String PREF_FADE = "saipen_cover_fade";
    public static final boolean FADE_BY_DEFAULT = true;
    /* the words and the bar go first, then the grey melts into SAI */
    private static final long FADE_CONTENT_MS = 300, FADE_MS = 900, FADE_DELAY_MS = 150;
    /** After the fade should have ended, the cover is taken away by this
     *  time at the latest, ended or not (fadeAway). */
    private static final long COVER_GONE_LATEST_MS = 1000;
    static final int TEXT = Color.rgb(0xEE, 0xEE, 0xEE);
    static final int TEXT_DIM = Color.rgb(0xAA, 0xAA, 0xAA);

    /** The cover is on the screen: SAI is still starting (SaiSession.leave). */
    static volatile boolean up;

    private StartupCover() {}

    /** Which SAI this start is (set by SaiLauncherActivity before it starts
     *  SAI); remembered once SAI has come up, so the next start of the same
     *  SAI does not say "The first start takes longer". */
    static volatile String saiIdentity = "";
    private static final String PREF_STARTED_SAI = "saipen_started_sai";

    /** A SAI file as its path, size and date: another SAI, or the same one
     *  changed, reads as not started yet. */
    static String identity(java.io.File exe) {
        return exe.getAbsolutePath() + "|" + exe.length() + "|" + exe.lastModified();
    }

    private static volatile Runnable kindKnown;

    /** SaiPenSetup, a moment after show(): now StartHelp knows whether this start goes the old way. */
    static void startKindKnown() {
        Runnable r = kindKnown;
        kindKnown = null;
        if (r != null) inBackground(r);
    }

    public static void show(Activity activity, FrameLayout root, XServer xServer, String exeName) {
        final SharedPreferences startPrefs = PreferenceManager.getDefaultSharedPreferences(activity);
        final String thisSai = saiIdentity;
        final boolean restarted = DeviceStart.isNew(activity, startPrefs);
        final boolean firstStart = thisSai.isEmpty() || !thisSai.equals(startPrefs.getString(PREF_STARTED_SAI, ""));
        Guard.run("starting the speed log", () -> SpeedSession.start(activity, xServer, exeName));
        final SaiStartup startup = new SaiStartup(SystemClock.uptimeMillis());
        /* the bar keeps to the time this version's starts take */
        final String penVersion = version(activity);
        final java.io.File files = activity.getFilesDir();
        kindKnown = () -> startup.expect(StartTimes.expected(files, penVersion, firstStart, StartHelp.oldWay(), restarted));
        final View cover = build(activity);
        final TextView stageText = cover.findViewWithTag("stage");
        final ProgressBar bar = cover.findViewWithTag("bar");
        /* above the floating keys and the red Exit SAI, which have a raised elevation */
        cover.setElevation(64 * activity.getResources().getDisplayMetrics().density);
        up = true;
        root.addView(cover, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                                                         ViewGroup.LayoutParams.MATCH_PARENT));

        xServer.windowManager.addOnWindowModificationListener(SessionGuard.windows("SAI's window at the start", new WindowManager.OnWindowModificationListener() {
            @Override
            public void onMapWindow(Window window) {
                if (window.isDesktopWindow()) return;
                String title = window.getName();
                startup.onWindowMapped(title, SystemClock.uptimeMillis());
                if (!title.isEmpty()) Log.i(TAG, "window mapped: " + title);
                WinTabCheck.windowShown(activity, title);
            }

            @Override
            public void onUpdateWindowContent(Window window) {
                startup.onContentUpdate(SystemClock.uptimeMillis());
            }
        }));

        /* SAI's processor time, 4 times a second, for SaiStartup's "settled"
         * rule; on its own thread: reading /proc is not for the UI thread */
        final java.util.concurrent.ScheduledExecutorService cpu =
            Guard.timer("sai-startup-cpu");
        cpu.scheduleWithFixedDelay(() -> startup.onSaiCpuTicks(
            SaiProcessWatch.cpuTicks(new java.io.File("/proc"), exeName), SystemClock.uptimeMillis()),
            0, 250, java.util.concurrent.TimeUnit.MILLISECONDS);

        /* SAI is stopped while Pen is off the screen */
        final android.app.Application.ActivityLifecycleCallbacks leaving = new android.app.Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityPaused(Activity a) {
                if (a == activity) startup.onPause(SystemClock.uptimeMillis());
            }
            @Override public void onActivityResumed(Activity a) {
                if (a == activity) startup.onResume(SystemClock.uptimeMillis());
            }
            @Override public void onActivityCreated(Activity a, android.os.Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, android.os.Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        };
        activity.getApplication().registerActivityLifecycleCallbacks(leaving);

        final Handler ui = new Handler(Looper.getMainLooper());
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (cover.getParent() == null || activity.isDestroyed()) {
                    up = false;
                    cpu.shutdown();
                    activity.getApplication().unregisterActivityLifecycleCallbacks(leaving);
                    return;
                }
                /* an error in here lifts the cover: it must never stay over an open SAI */
                boolean[] wait = {false};
                boolean counted = Guard.run("the start-up cover", () -> {
                    long now = SystemClock.uptimeMillis();
                    if (StartHelp.saiReady()) startup.onSaiReady(now);
                    /* never back, also when the expected time comes in a moment after the bar */
                    bar.setProgress(Math.max(bar.getProgress(), startup.progress(now)), true);
                    if (startup.ready(now)) return;
                    stageText.setText(activity.getString(
                        startup.stage() != 0 ? R.string.saipen_starting_drawing
                            : firstStart ? R.string.saipen_starting_wine_first : R.string.saipen_starting_wine,
                        startup.secondsSince(now)));
                    wait[0] = true;
                });
                if (counted && wait[0]) {
                    ui.postDelayed(this, 150);
                    return;
                }
                up = false;
                cpu.shutdown();
                activity.getApplication().unregisterActivityLifecycleCallbacks(leaving);
                if (!Guard.run("the start-up cover going", () -> {
                    Log.i(TAG, "cover lifted; SAI's window came " + startup.saiWindowAfterMs() + " ms after the start");
                    SpeedSession.coverLifted();
                    SpeedSession.note("SAI's start: " + StartHelp.words());
                    /* per version, for the report; saiWindowAfterMs is -1 when something else than SAI came up */
                    long took = startup.tookMs(SystemClock.uptimeMillis());
                    if (startup.cameUp() && startup.saiWindowAfterMs() >= 0) {
                        String version = version(activity);
                        boolean oldWay = StartHelp.oldWay();
                        inBackground(() -> StartTimes.add(activity.getFilesDir(), version, took, startup.saiWindowAfterMs(), firstStart, oldWay, restarted));
                    }
                    if (startup.cameUp()) {
                        StartHelp.saiCameUp(startPrefs);
                        DeviceStart.saiCameUp(activity, startPrefs);
                    }
                    if (firstStart && !thisSai.isEmpty()) startPrefs.edit().putString(PREF_STARTED_SAI, thisSai).apply();
                    if (startPrefs.getBoolean(PREF_FADE, FADE_BY_DEFAULT)) fadeAway(root, cover);
                    else root.removeView(cover);
                    showMenuHint(activity);
                })) root.removeView(cover);
                /* each on its own: one that fails must not take the others with it */
                /* Ctrl, Alt and Shift for SAI without a keyboard, once SAI is up */
                Guard.run("the floating keys", () -> FloatingKeys.attach(activity, root, xServer));
                /* SAI's processor use, if switched on (CpuMeter) */
                Guard.run("the processor meter", () -> CpuMeter.attach(activity, root));
                /* SAI Pen's own keyboard, shown by a gesture or the ⌨ key */
                Guard.run("Pen's keyboard", () -> PadKeyboard.attach(activity, root, xServer));
                /* the pen pressure floating over SAI, shown from the Pen tab or a gesture */
                Guard.run("the pen pressure window", () -> PenPanel.attach(activity, root));
                /* the reference picture floating over SAI, shown by its key or a gesture */
                Guard.run("the reference window", () -> ReferencePanel.attach(activity, root));
                /* four fingers held still: the gestures' settings over SAI */
                Guard.run("the gestures' settings over SAI", () -> GesturesOverlay.attach(activity));
                /* did SAI open WinTab: for Report a problem */
                Guard.run("the WinTab check", () -> WinTabCheck.attach(activity, xServer));
            }
        }, 150);
    }

    private static String version(Activity activity) {
        try {
            return activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
        }
        catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    /** A file is not written on the UI thread. */
    private static void inBackground(Runnable r) {
        new Thread(() -> Guard.run("the start times", r::run), "sai-start-times").start();
    }

    /** One loading-screen tip, picked at random from those true for the
     *  gestures as they are set now (LoadingTips). */
    static String tip(Activity activity) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        Gestures.Action[] actions = Gestures.actions(prefs.getAll());
        java.util.List<LoadingTips.Tip> tips = LoadingTips.tips(actions);
        LoadingTips.Tip t = tips.get(new java.util.Random().nextInt(tips.size()));
        switch (t.kind) {
            case KEYBOARD:
                /* the standard gesture keeps its own, smoother sentence */
                return t.input == Gestures.Input.THREE_TAP ? activity.getString(R.string.saipen_tip_keyboard)
                    : activity.getString(R.string.saipen_tip_keyboard_any, gestureName(activity, t.input));
            case KEYS_HOLD:
                return activity.getString(R.string.saipen_tip_keys);
            case KEYS:
                return activity.getString(R.string.saipen_tip_keys_any, gestureName(activity, t.input));
            case SETTINGS:
                return activity.getString(R.string.saipen_tip_settings);
            case DRIVES:
                return activity.getString(R.string.saipen_tip_drives);
            case CHANGE_GESTURES:
            default:
                return t.input == null ? activity.getString(R.string.saipen_tip_change_gestures)
                    : activity.getString(R.string.saipen_tip_change_gestures_also, gestureName(activity, t.input));
        }
    }

    /** A gesture's name inside a sentence: "two-finger double tap". */
    private static String gestureName(Activity activity, Gestures.Input in) {
        String n = activity.getString(GesturesSettings.inputName(in));
        if (n.isEmpty()) return n;
        java.util.Locale l = activity.getResources().getConfiguration().getLocales().get(0);
        return n.substring(0, 1).toLowerCase(l) + n.substring(1);
    }

    private static View build(Activity activity) {
        float dp = activity.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(BACKGROUND);
        box.setClickable(true);       /* eat the touches meant for SAI below */

        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.mipmap.ic_saipen);
        box.addView(icon, new LinearLayout.LayoutParams((int) (96 * dp), (int) (96 * dp)));

        TextView text = new TextView(activity);
        text.setText(R.string.saipen_starting);
        text.setTextColor(TEXT);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        text.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                                                                     ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (16 * dp);
        box.addView(text, lp);

        /* a bar that fills (SaiStartup.progress), not the round spinner: on
         * the tablet the spinner read as a "refresh" button and the start
         * looked frozen */
        ProgressBar progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setTag("bar");
        progress.setIndeterminate(false);
        progress.setMax(100);
        progress.setProgress(0);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams((int) (240 * dp),
                                                                     ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = (int) (20 * dp);
        box.addView(progress, pp);

        /* what is happening and for how long: "Windows and SAI are starting, 7 s" */
        TextView stage = new TextView(activity);
        stage.setTag("stage");
        stage.setTextColor(TEXT_DIM);
        stage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        stage.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                                                                     ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = (int) (12 * dp);
        box.addView(stage, sp);

        /* a gesture worth knowing, as it is set now, picked at random each start */
        TextView tip = new TextView(activity);
        tip.setText(tip(activity));
        tip.setTextColor(TEXT);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tip.setGravity(Gravity.CENTER);
        tip.setMaxWidth((int) (420 * dp));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                                                                     ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = (int) (36 * dp);
        box.addView(tip, tp);
        return box;
    }

    /** The first few times: where SAI Pen's menu is (Winlator's drawer). */
    private static void showMenuHint(Activity activity) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        int shown = prefs.getInt(PREF_MENU_HINTS, 0);
        if (shown >= MENU_HINTS) return;
        prefs.edit().putInt(PREF_MENU_HINTS, shown + 1).apply();
        /* the menu's gestures cannot be changed; the keyboard's can */
        String hint = activity.getString(R.string.saipen_menu_hint);
        Gestures.Input keyboard = LoadingTips.first(Gestures.actions(prefs.getAll()), Gestures.Type.KEYBOARD);
        if (keyboard != null) hint += " " + activity.getString(R.string.saipen_menu_hint_keyboard, gestureName(activity, keyboard));
        Toast.makeText(activity, hint, Toast.LENGTH_LONG).show();
    }

    /** From the cover's grey into SAI: its words, picture and bar fade out
     *  first, then the grey itself, slowly, so SAI seems to come out of it.
     *  The closing cover fades into SAI Pen's screen the same way (CloseFade). */
    static void fadeAway(FrameLayout root, View cover) {
        /* what is under it is ready (SAI, or SAI Pen's screen for the closing
         * cover): from now on the cover lets every touch through to it, while
         * it still fades. Before, it went on taking the touches until
         * the animation said it had ended, and a Galaxy Tab S11 on One UI 9
         * (issue #14) had SAI's cursor follow the pen while no tap ever
         * clicked, as if an invisible cover had stayed. */
        cover.setClickable(false);
        /* and it goes even if the animation never says it has ended */
        root.postDelayed(() -> {
            if (cover.getParent() != null) {
                Log.i(TAG, "cover removed without the end of its fade");
                root.removeView(cover);
            }
        }, FADE_DELAY_MS + FADE_MS + COVER_GONE_LATEST_MS);
        if (cover instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) cover;
            for (int i = 0; i < g.getChildCount(); i++)
                g.getChildAt(i).animate().alpha(0f).setDuration(FADE_CONTENT_MS).start();
        }
        cover.animate().alpha(0f).setStartDelay(FADE_DELAY_MS).setDuration(FADE_MS)
            .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
            .withEndAction(() -> root.removeView(cover)).start();
    }
}

package com.winlator.saipen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;

import com.winlator.R;

/**
 * "Faster ink": SAI's ink on the screen as soon as SAI has drawn it. Three waits
 * are left out:
 * - SEND: SAI's finished picture leaves Wine at once, not when SAI's UI thread
 *   next runs out of messages (InkPage, wintab32.dll);
 * - DRAW: with the front buffer, Pen draws it when it arrives and not at the
 *   display's next refresh (FramePacer.picture);
 * - POINTS: the pen's points go to SAI as they are measured, not together once
 *   per refresh (TouchpadView asks Android for them, PenInput keeps the cursor
 *   at one move per refresh), and the newest does not wait in the DLL
 *   (InkPage.NEWEST). SAI's smoothing counts points, not time, and SAI got every
 *   point before too, so lines look the same. It wakes SAI for every point, more
 *   work on a slow tablet: so it has a switch of its own, under the first.
 * On for everyone (FirstRun.FASTER_INK; the owner, 2026-12-25). Off is Pen as it
 * was up to 0.7.4, for those who prefer how that felt. The switches are on SAI
 * Pen's Speed page and in the settings over SAI (GesturesOverlay).
 *
 * It is read at each touch-down, so it can be changed while SAI runs and a
 * stroke is never half and half.
 */
public final class FasterInk {
    public static final String PREF = "saipen_faster_ink";
    public static final String PREF_POINTS = "saipen_points_right_away";
    static final int SEND = 1, DRAW = 2, POINTS = 4;

    /**
     * Speed test only, no switch in the app: with Faster ink on, five strokes
     * without it and five with it in turn, so the speed log can compare them
     * (the spread between two starts of SAI is larger than the gain). 2: only
     * POINTS takes turns, the rest stays on. Read when SAI starts:
     *     adb shell setprop debug.saipen.ink_turns 1   (0 to turn off)
     */
    public static final String PROP_TURNS = "debug.saipen.ink_turns";
    static final int TURN = 5;

    /** The page SAI's DLL has mapped too; null before the container is set up. */
    static volatile InkPage page;
    private static volatile boolean draw, points;
    private static int turns;
    private static int strokes;

    private FasterInk() {}

    /** What stroke number n (from 0) uses: SEND, DRAW and POINTS bits. */
    static int kind(boolean on, boolean points, int turns, int n) {
        boolean without = n / TURN % 2 == 0;
        if (!on || (turns == 1 && without)) return 0;
        return SEND | DRAW | ((turns == 2 ? !without : points) ? POINTS : 0);
    }

    static String name(int kind) {
        return kind == 0 ? "Faster ink off"
            : (kind & POINTS) != 0 ? "Faster ink on, points right away" : "Faster ink on, points once per refresh";
    }

    /** At the end of a stroke's line in the speed log. */
    static String mark(int kind) {
        return kind == 0 ? "" : (kind & POINTS) != 0 ? "  faster+points" : "  faster";
    }

    static boolean isOn(SharedPreferences prefs) {
        return prefs.getBoolean(PREF, FirstRun.FASTER_INK);
    }

    static boolean pointsOn(SharedPreferences prefs) {
        return prefs.getBoolean(PREF_POINTS, FirstRun.POINTS_RIGHT_AWAY);
    }

    /** For the problem report. */
    static String words(SharedPreferences prefs) {
        return !isOn(prefs) ? "off" : pointsOn(prefs) ? "on, points right away" : "on, points once per refresh";
    }

    static void sessionStarts() {
        strokes = 0;
        draw = false;
        points = false;
        turns = PenInput.intProperty(PROP_TURNS, 0, 2);
    }

    /** The pen touched: sets what this stroke uses, and says it. */
    static int penDown(SharedPreferences prefs) {
        int k = kind(isOn(prefs), pointsOn(prefs), turns, strokes++);
        draw = (k & DRAW) != 0;
        points = (k & POINTS) != 0;
        InkPage p = page;
        if (p != null) p.want(((k & SEND) != 0 ? InkPage.SEND_NOW : 0) | ((k & POINTS) != 0 ? InkPage.NEWEST : 0));
        return k;
    }

    /** One refresh of the display in microseconds; 60 Hz if it does not say. */
    public static long refreshUs(float hz) {
        return Math.round(1e6 / (hz >= 24 && hz <= 500 ? hz : 60));
    }

    /** TouchpadView: is this stroke's every point to go to SAI as it is measured? */
    public static boolean pointsNow() {
        return points;
    }

    /** XServerView: is SAI's picture to be drawn now, not at the next refresh? */
    public static boolean drawNow() {
        return draw && FrontBuffer.singleNow() && FrontBuffer.penDrawing();
    }

    /** The two switches into `body`, what each does behind an (i) (the owner, 2026-12-26: too much text). */
    static void build(Activity a, LinearLayout body, SharedPreferences prefs) {
        float dp = a.getResources().getDisplayMetrics().density;
        TypedValue tv = new TypedValue();
        body.removeAllViews();
        Switch s = new Switch(a);
        s.setText(R.string.saipen_faster_ink_switch);
        s.setTextColor(a.getTheme().resolveAttribute(R.attr.colorPrimaryText, tv, true) ? tv.data : Color.WHITE);
        s.setMinHeight((int) (44 * dp));
        s.setChecked(isOn(prefs));
        row(a, dp, body, s, R.string.saipen_faster_ink_switch, R.string.saipen_faster_ink_note);
        Switch p = new Switch(a);
        p.setText(R.string.saipen_points_switch);
        p.setTextColor(s.getTextColors());
        p.setMinHeight((int) (44 * dp));
        p.setChecked(pointsOn(prefs));
        p.setEnabled(isOn(prefs));
        p.setAlpha(isOn(prefs) ? 1f : 0.5f);
        p.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(PREF_POINTS, on).apply());
        row(a, dp, body, p, R.string.saipen_points_switch, R.string.saipen_points_note);
        s.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(PREF, on).apply();
            p.setEnabled(on);
            p.setAlpha(on ? 1f : 0.5f);
        });
    }

    private static void row(Activity a, float dp, LinearLayout body, Switch s, int title, int text) {
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.addView(s, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp));
        lp.setMarginStart((int) (8 * dp));
        line.addView(GesturesSettings.infoButton(a, dp, SaiLauncherActivity.DIALOG_THEME, title, () -> a.getString(text)), lp);
        body.addView(line);
    }
}

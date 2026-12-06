package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.winlator.R;

/**
 * The pen pressure as a small panel floating over SAI, like SAI Pen's
 * keyboard (PadKeyboard): change the feel and draw on the canvas right
 * away, with every control in sight (owner, 2026-12-06): nothing folded.
 *
 *   the curve, always shown, with a dot that follows SAI's pen while it
 *   draws on the canvas (PenPressure.Live), and what a light and a medium
 *   press give under it;
 *   beside it the four sliders: Softness, Shape, Light grazes, Full line at;
 *   under them the presets, one tap each.
 *
 * The same feel and preferences as the Pen page and the Pen tab
 * (PenSettings): a change is saved and in use at once. A change made in the
 * Pen tab while the panel is up shows here too.
 *
 * Opened from the Pen tab over SAI ("Float over the canvas") or by a gesture
 * set to it (Gestures.Type.PEN_PANEL). The bar drags it and it remembers
 * where (top right at first); ↺ back to Normal after a question, × hides it.
 * Main thread only, except the live dot.
 */
public final class PenPanel {
    /* not "saipen_pen_…": Cancel over SAI (SettingsUndo) must not jump it back */
    private static final String PREF_X = "saipen_penpanel_x", PREF_Y = "saipen_penpanel_y";
    private static final float DEFAULT_X = 1f, DEFAULT_Y = 0.08f;

    private static final int TEXT = Color.rgb(0xF5, 0xF4, 0xFD);
    private static final int TEXT_DIM = Color.argb(0x99, 0xF5, 0xF4, 0xFD);
    private static final int CHIP_FILL = Color.argb(0x24, 0xFF, 0xFF, 0xFF);

    private static Activity activity;
    private static FrameLayout root;
    private static View panel;
    private static Runnable refresh;
    /* kept: SharedPreferences holds its listeners weakly */
    private static SharedPreferences.OnSharedPreferenceChangeListener follow;
    private static boolean hiddenForClosing;

    private PenPanel() {}

    /** Once per SAI session, when SAI is up (StartupCover). Shows nothing yet. */
    public static void attach(Activity a, FrameLayout r) {
        if (panel != null && panel.getParent() instanceof ViewGroup) ((ViewGroup) panel.getParent()).removeView(panel);
        activity = a;
        root = r;
        panel = null;
        refresh = null;
        hiddenForClosing = false;
        PenPressure.setLive(null);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        follow = (p, key) -> {
            if (refresh != null && (key == null || PenPressure.isFeelKey(key))) refresh.run();
        };
        prefs.registerOnSharedPreferenceChangeListener(follow);
    }

    public static boolean isShown() {
        return panel != null && panel.getVisibility() == View.VISIBLE;
    }

    public static void toggle() {
        if (isShown()) hide();
        else show();
    }

    public static void show() {
        if (activity == null || root == null || activity.isFinishing()) return;
        if (panel == null) build();
        panel.setVisibility(View.VISIBLE);
        if (refresh != null) refresh.run();
        panel.post(() -> keepInside(panel));
    }

    public static void hide() {
        PenPressure.setLive(null);
        if (panel != null) panel.setVisibility(View.GONE);
    }

    /** SAI is closing (SaiSession's closing cover): the panel goes at once. */
    public static void hideForClosing() {
        hiddenForClosing = isShown();
        if (hiddenForClosing) hide();
    }

    /** SAI did not close after all: the panel back if it was up. */
    public static void showAfterClosing() {
        if (!hiddenForClosing) return;
        hiddenForClosing = false;
        show();
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void build() {
        final Activity a = activity;
        final float dp = a.getResources().getDisplayMetrics().density;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        final int lit = FloatingKeys.COLORS_LIT[0];
        int screenW = a.getResources().getDisplayMetrics().widthPixels;

        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(FloatingKeys.rounded(Color.argb(0xF2, 32, 33, 36), 12 * dp));
        box.setPadding((int) (12 * dp), 0, (int) (12 * dp), (int) (10 * dp));
        box.setElevation(8 * dp);
        /* touches on the panel stay on it, never reach the canvas */
        box.setClickable(true);

        /* the bar: the title and the feel's name, drag here; ↺ and × */
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int barH = (int) (36 * dp);
        TextView title = text(a, "", 14, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setGravity(Gravity.CENTER_VERTICAL);
        bar.addView(title, new LinearLayout.LayoutParams(0, barH, 1));
        TextView reset = text(a, "↺", 20, TEXT_DIM);
        reset.setGravity(Gravity.CENTER);
        reset.setContentDescription(a.getString(R.string.saipen_pressure_reset));
        bar.addView(reset, new LinearLayout.LayoutParams((int) (40 * dp), barH));
        TextView close = text(a, "×", 20, TEXT_DIM);
        close.setGravity(Gravity.CENTER);
        bar.addView(close, new LinearLayout.LayoutParams((int) (40 * dp), barH));
        box.addView(bar);

        /* the curve on the left, always there; the four sliders beside it */
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        int curveSize = (int) (150 * dp);
        PenFeelCurve curve = new PenFeelCurve(a, null);
        curve.setBackgroundResource(R.drawable.saipen_tile);
        left.addView(curve, new LinearLayout.LayoutParams(curveSize, curveSize));
        TextView what = text(a, "", 12, TEXT_DIM);
        left.addView(what, new LinearLayout.LayoutParams(curveSize, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(left);

        LinearLayout sliders = new LinearLayout(a);
        sliders.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        slp.setMarginStart((int) (12 * dp));
        row.addView(sliders, slp);
        box.addView(row);

        TextView[] values = new TextView[4];
        SeekBar soft = slider(a, dp, sliders, R.string.saipen_pressure_soft_title, values, 0);
        SeekBar shape = slider(a, dp, sliders, R.string.saipen_pressure_shape, values, 1);
        SeekBar floor = slider(a, dp, sliders, R.string.saipen_pressure_floor, values, 2);
        SeekBar full = slider(a, dp, sliders, R.string.saipen_pressure_full, values, 3);
        soft.setMax(PenPressure.MAX_SOFTNESS);
        shape.setMax(PenPressure.GAMMA_MAX);
        floor.setMax(PenPressure.FLOOR_MAX);
        full.setMin(PenPressure.FULL_AT_MIN);
        full.setMax(100);

        /* the presets: one tap each, the one in use lit */
        String[] names = a.getResources().getStringArray(R.array.saipen_pressure_presets);
        HorizontalScrollView chipsScroll = new HorizontalScrollView(a);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chipsScroll.addView(chips);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = (int) (8 * dp);
        box.addView(chipsScroll, clp);
        TextView[] chipViews = new TextView[names.length];

        boolean[] syncing = {false};
        PenPressure.Feel[] now = {PenPressure.read(prefs)};
        java.util.function.Consumer<PenPressure.Feel> showFeel = f -> {
            now[0] = f;
            syncing[0] = true;
            soft.setProgress(PenPressure.softnessStep(f));
            shape.setProgress(f.gamma);
            floor.setProgress(f.floor);
            full.setProgress(f.fullAt);
            syncing[0] = false;
            title.setText(a.getString(R.string.saipen_pressure_title) + " · " + PenSettings.summary(a, f));
            values[0].setText(PenSettings.softText(a, f));
            values[1].setText(PenSettings.shapeText(a, f));
            values[2].setText(PenSettings.floorText(a, f));
            values[3].setText(PenSettings.fullText(a, f));
            what.setText(PenSettings.lightText(a, f));
            curve.setFeel(f);
            int at = PenPressure.presetIndex(f);
            for (int i = 0; i < chipViews.length; i++) {
                boolean on = i == at;
                chipViews[i].setBackground(FloatingKeys.rounded(on ? lit : CHIP_FILL, 16 * dp));
                chipViews[i].setTextColor(on ? Color.BLACK : TEXT);
            }
            reset.setEnabled(!f.isNormal());
            reset.setAlpha(f.isNormal() ? 0.4f : 1f);
            PenPressure.set(f);
        };
        java.util.function.Consumer<PenPressure.Feel> pick = f -> {
            SharedPreferences.Editor e = prefs.edit();
            PenPressure.write(e, f);
            e.apply();
            showFeel.accept(f);
        };

        for (int i = 0; i < names.length; i++) {
            TextView c = text(a, names[i], 13, TEXT);
            c.setGravity(Gravity.CENTER);
            c.setMinHeight((int) (32 * dp));
            c.setPadding((int) (12 * dp), 0, (int) (12 * dp), 0);
            final PenPressure.Feel f = PenPressure.PRESETS[i];
            c.setOnClickListener(v -> pick.accept(f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (6 * dp));
            chips.addView(c, lp);
            chipViews[i] = c;
        }

        soft.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user && !syncing[0]) pick.accept(PenPressure.withSoftness(now[0], v));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        SeekBar.OnSeekBarChangeListener fine = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user && !syncing[0]) pick.accept(new PenPressure.Feel(shape.getProgress(), floor.getProgress(), full.getProgress()));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        };
        shape.setOnSeekBarChangeListener(fine);
        floor.setOnSeekBarChangeListener(fine);
        full.setOnSeekBarChangeListener(fine);

        /* back to Normal after a question, as on the Pen page */
        reset.setOnClickListener(v -> new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setMessage(R.string.saipen_pressure_reset_q)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.saipen_pressure_reset_ok, (d, w) -> pick.accept(PenPressure.NORMAL))
            .show());
        close.setOnClickListener(v -> hide());
        bar.setOnTouchListener(dragger(a, box, prefs));
        title.setOnTouchListener(dragger(a, box, prefs));

        /* the curve's dot follows SAI's pen while the panel is up */
        refresh = () -> {
            showFeel.accept(PenPressure.read(prefs));
            PenPressure.setLive(isShown() ? curve::setLive : null);
            if (!isShown()) curve.setLive(0f);
        };
        showFeel.accept(now[0]);

        int width = (int) Math.min(screenW * 0.94f, 520 * dp);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        root.addView(box, lp);
        panel = box;
        box.post(() -> {
            box.setX(prefs.getFloat(PREF_X, DEFAULT_X) * Math.max(0, root.getWidth() - box.getWidth()));
            box.setY(prefs.getFloat(PREF_Y, DEFAULT_Y) * Math.max(0, root.getHeight() - box.getHeight()));
            keepInside(box);
        });
    }

    /** A slider with its name on the left and its value on the right above it. */
    private static SeekBar slider(Activity a, float dp, LinearLayout into, int name, TextView[] values, int i) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        TextView n = text(a, a.getString(name), 13, TEXT);
        head.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        values[i] = text(a, "", 13, TEXT_DIM);
        values[i].setGravity(Gravity.END);
        head.addView(values[i]);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (into.getChildCount() > 0) hlp.topMargin = (int) (2 * dp);
        into.addView(head, hlp);
        SeekBar s = new SeekBar(a);
        into.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (32 * dp)));
        return s;
    }

    private static TextView text(Activity a, String s, int sp, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    /** The bar drags the panel and remembers where, as a share of the room. */
    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener dragger(Activity a, View box, SharedPreferences prefs) {
        final int slop = ViewConfiguration.get(a).getScaledTouchSlop();
        return new View.OnTouchListener() {
            float startRawX, startRawY, startX, startY;
            boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = e.getRawX();
                        startRawY = e.getRawY();
                        startX = box.getX();
                        startY = box.getY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - startRawX, dy = e.getRawY() - startRawY;
                        if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                        if (dragging) {
                            box.setX(startX + dx);
                            box.setY(startY + dy);
                            keepInside(box);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (dragging && root != null) {
                            float roomX = Math.max(1, root.getWidth() - box.getWidth());
                            float roomY = Math.max(1, root.getHeight() - box.getHeight());
                            prefs.edit()
                                .putFloat(PREF_X, Math.max(0f, Math.min(1f, box.getX() / roomX)))
                                .putFloat(PREF_Y, Math.max(0f, Math.min(1f, box.getY() / roomY)))
                                .apply();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        };
    }

    private static void keepInside(View v) {
        if (root == null) return;
        float maxX = Math.max(0, root.getWidth() - v.getWidth());
        float maxY = Math.max(0, root.getHeight() - v.getHeight());
        v.setX(Math.max(0, Math.min(v.getX(), maxX)));
        v.setY(Math.max(0, Math.min(v.getY(), maxY)));
    }
}

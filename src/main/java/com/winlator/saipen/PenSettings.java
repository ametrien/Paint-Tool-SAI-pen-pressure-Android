package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.winlator.R;

/**
 * "Pen pressure" (PenPressure, the pen feel from the Mac app): the same
 * controls in two places, from one layout (saipen_pen_pressure):
 *
 *   SAI Pen's screen, Pen page (SaiLauncherActivity), and
 *   the settings over SAI (GesturesOverlay, Pen tab), so the feel can be
 *   changed while SAI is open and tried on the canvas straight away.
 *
 * On top the Softness slider as before (Normal .. Very soft, 10 steps), the
 * curve beside a pad to try it on with the pen, and Clear. Under More: the
 * presets and the fine sliders (shape, light grazes, full line at). Every
 * control shows the one feel: moving any of them moves the rest. Last, on
 * its own, the pen direction switch (PenDirection): not part of the feel.
 *
 * A change is saved at once (PenPressure.write, the same preferences in
 * both places) and is in use at once (PenPressure.set): the pen in SAI
 * draws with it from the next point on.
 */
public final class PenSettings {
    private PenSettings() {}

    /** The layout, filled and in `body`, for the settings over SAI; on top
     *  a button that swaps the window for the floating panel (PenPanel),
     *  `floatIt`, to keep every control in sight while drawing. */
    public static void build(Activity a, LinearLayout body, SharedPreferences prefs, int dialogTheme,
                             Runnable floatIt) {
        body.removeAllViews();
        TextView note = new TextView(a, null, 0, R.style.SaiPenNote);
        note.setText(R.string.saipen_pen_tab_note);
        body.addView(note);
        android.widget.Button floatButton = new android.widget.Button(a, null, 0, R.style.SaiPenButton);
        floatButton.setText(R.string.saipen_pen_float);
        floatButton.setOnClickListener(v -> floatIt.run());
        body.addView(floatButton);
        View root = LayoutInflater.from(a).inflate(R.layout.saipen_pen_pressure, body, false);
        body.addView(root);
        bind(a, root, null, prefs, dialogTheme);
    }

    /** Sets up the controls under `root` (the saipen_pen_pressure layout);
     *  `value`, if there is one, is the row's summary beside its title. */
    public static void bind(Activity a, View root, TextView value, SharedPreferences prefs, int dialogTheme) {
        SeekBar soft = root.findViewById(R.id.SaiPenPressureSoft);
        SeekBar shape = root.findViewById(R.id.SaiPenPressureShape);
        SeekBar floor = root.findViewById(R.id.SaiPenPressureFloor);
        SeekBar full = root.findViewById(R.id.SaiPenPressureFull);
        RadioGroup presets = root.findViewById(R.id.SaiPenPressurePresets);
        PenFeelCurve curve = root.findViewById(R.id.SaiPenPressureCurve);
        PenFeelPad pad = root.findViewById(R.id.SaiPenPressurePad);
        TextView what = root.findViewById(R.id.SaiPenPressureWhat);
        TextView softValue = root.findViewById(R.id.SaiPenPressureSoftValue);
        TextView shapeValue = root.findViewById(R.id.SaiPenPressureShapeValue);
        TextView floorValue = root.findViewById(R.id.SaiPenPressureFloorValue);
        TextView fullValue = root.findViewById(R.id.SaiPenPressureFullValue);
        String[] names = a.getResources().getStringArray(R.array.saipen_pressure_presets);
        String[] hints = a.getResources().getStringArray(R.array.saipen_pressure_hints);

        /* More: opens or closes what is under it; the arrow turns down when open */
        View moreBody = root.findViewById(R.id.SaiPenPressureMoreBody);
        View moreArrow = root.findViewById(R.id.SaiPenPressureMoreArrow);
        root.findViewById(R.id.SaiPenPressureMoreRow).setOnClickListener(v -> {
            boolean open = moreBody.getVisibility() != View.VISIBLE;
            moreBody.setVisibility(open ? View.VISIBLE : View.GONE);
            moreArrow.animate().rotation(open ? 90 : 0).setDuration(150).start();
        });

        soft.setMax(PenPressure.MAX_SOFTNESS);
        shape.setMax(PenPressure.GAMMA_MAX);
        floor.setMax(PenPressure.FLOOR_MAX);
        full.setMin(PenPressure.FULL_AT_MIN);
        full.setMax(100);
        pad.setHint(a.getString(R.string.saipen_pressure_try));
        pad.setOnPressure(curve::setLive);
        View clear = root.findViewById(R.id.SaiPenPressureClear), reset = root.findViewById(R.id.SaiPenPressureReset);
        clear.setOnClickListener(v -> pad.clear());
        pad.setOnEmpty(empty -> dim(clear, empty));
        /* the long words behind (i), so the sliders stand on their own (owner) */
        info(a, root, R.id.SaiPenPressureSoftInfo, R.string.saipen_pressure_soft_title, R.string.saipen_pressure, dialogTheme);
        info(a, root, R.id.SaiPenPressureShapeInfo, R.string.saipen_pressure_shape, R.string.saipen_pressure_shape_note, dialogTheme);
        info(a, root, R.id.SaiPenPressureFloorInfo, R.string.saipen_pressure_floor, R.string.saipen_pressure_floor_note, dialogTheme);
        info(a, root, R.id.SaiPenPressureFullInfo, R.string.saipen_pressure_full, R.string.saipen_pressure_full_note, dialogTheme);
        info(a, root, R.id.SaiPenPressureStartWaitInfo, R.string.saipen_pressure_start_wait, R.string.saipen_pressure_start_wait_note, dialogTheme);
        bindStartWait(a, root, prefs);
        info(a, root, R.id.SaiPenDirectionInfo, R.string.saipen_pen_direction, R.string.saipen_pen_direction_note, dialogTheme);
        bindDirection(root, prefs);

        int hintColor = what.getCurrentTextColor();
        RadioButton[] buttons = new RadioButton[PenPressure.PRESETS.length];
        boolean[] syncing = {false};
        PenPressure.Feel[] now = {PenPressure.read(prefs)};
        java.util.function.Consumer<PenPressure.Feel> show = f -> {
            now[0] = f;
            int step = PenPressure.softnessStep(f), at = PenPressure.presetIndex(f);
            syncing[0] = true;
            soft.setProgress(step);
            shape.setProgress(f.gamma);
            floor.setProgress(f.floor);
            full.setProgress(f.fullAt);
            if (at < 0) presets.clearCheck();
            else buttons[at].setChecked(true);
            syncing[0] = false;

            softValue.setText(softText(a, f));
            shapeValue.setText(shapeText(a, f));
            if (value != null) value.setText(summary(a, f));
            floorValue.setText(floorText(a, f));
            fullValue.setText(fullText(a, f));
            what.setText(lightText(a, f));
            curve.setFeel(f);
            pad.setFeel(f);
            dim(reset, f.isNormal());
            /* in use at once: SAI's pen (over SAI) and the brush browser's
               Try it pad (on SAI Pen's screen) draw through it */
            PenPressure.set(f);
        };
        java.util.function.Consumer<PenPressure.Feel> pick = f -> {
            SharedPreferences.Editor e = prefs.edit();
            PenPressure.write(e, f);
            e.apply();
            show.accept(f);
        };

        for (int i = 0; i < buttons.length; i++) {
            RadioButton b = new RadioButton(a);
            android.text.SpannableStringBuilder t = new android.text.SpannableStringBuilder(names[i]);
            int from = t.length();
            t.append("\n").append(hints[i]);
            t.setSpan(new android.text.style.ForegroundColorSpan(hintColor), from, t.length(), 0);
            t.setSpan(new android.text.style.RelativeSizeSpan(0.85f), from, t.length(), 0);
            b.setText(t);
            b.setId(View.generateViewId());
            presets.addView(b);
            buttons[i] = b;
            PenPressure.Feel f = PenPressure.PRESETS[i];
            b.setOnCheckedChangeListener((v, checked) -> {
                if (checked && !syncing[0]) pick.accept(f);
            });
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

        /* Back to default: as on a fresh install, after a question, so one
           wrong tap does not lose a feel set up by hand */
        reset.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setMessage(R.string.saipen_pressure_reset_q)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.saipen_pressure_reset_ok, (d, w) -> pick.accept(PenPressure.NORMAL))
            .show());

        show.accept(now[0]);
    }

    /** The stroke start wait: its own preference, saved and in use at once
     *  (PenPressure.load follows it over SAI; Cancel there puts it back). */
    private static void bindStartWait(Activity a, View root, SharedPreferences prefs) {
        SeekBar bar = root.findViewById(R.id.SaiPenPressureStartWait);
        TextView value = root.findViewById(R.id.SaiPenPressureStartWaitValue);
        bar.setMax(PenPressure.START_WAIT_MAX / PenPressure.START_WAIT_STEP);
        int ms = PenPressure.readStartWait(prefs);
        bar.setProgress(ms / PenPressure.START_WAIT_STEP);
        value.setText(startWaitText(a, ms));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                int now = v * PenPressure.START_WAIT_STEP;
                prefs.edit().putInt(PenPressure.PREF_START_WAIT, now).apply();
                PenPressure.setStartWait(now);
                value.setText(startWaitText(a, now));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
    }

    /** The pen direction switch: saved and in use at once, like the wait. */
    private static void bindDirection(View root, SharedPreferences prefs) {
        Switch s = root.findViewById(R.id.SaiPenDirection);
        s.setChecked(PenDirection.read(prefs));
        s.setOnCheckedChangeListener((v, checked) -> {
            prefs.edit().putBoolean(PenDirection.PREF, checked).apply();
            PenDirection.setOn(checked);
        });
    }

    static String startWaitText(android.content.Context a, int ms) {
        return ms == 0 ? a.getString(R.string.saipen_pressure_start_wait_off)
            : a.getString(R.string.saipen_pressure_start_wait_value, ms);
    }

    // --- what each control says, the same on the Pen page, the Pen tab and
    //     the floating panel (PenPanel) ---

    /** The shape in words: Normal, Softer 0.70, Firmer 1.20, No pressure. */
    static String shapeText(android.content.Context a, PenPressure.Feel f) {
        String g = String.format(java.util.Locale.ROOT, "%.2f", f.gamma / 100f);
        return f.gamma == 0 ? a.getString(R.string.saipen_pressure_shape_none)
            : f.gamma == 100 ? a.getString(R.string.saipen_pressure_shape_normal)
            : a.getString(f.gamma < 100 ? R.string.saipen_pressure_shape_soft : R.string.saipen_pressure_shape_firm, g);
    }

    /** The Softness step in words, or the shape when it is between steps. */
    static String softText(android.content.Context a, PenPressure.Feel f) {
        int step = PenPressure.softnessStep(f);
        if (PenPressure.gammaForStep(step) != f.gamma) return shapeText(a, f);
        return stepText(a, step);
    }

    private static String stepText(android.content.Context a, int step) {
        return step == 0 ? a.getString(R.string.saipen_pressure_normal)
            : a.getString(R.string.saipen_pressure_soft, step);
    }

    /** Beside the title: the Softness step while that is all there is, else
     *  the preset, else Custom. */
    static String summary(android.content.Context a, PenPressure.Feel f) {
        if (PenPressure.onlySoftness(f)) return stepText(a, PenPressure.softnessStep(f));
        int at = PenPressure.presetIndex(f);
        return at >= 0 ? a.getResources().getStringArray(R.array.saipen_pressure_presets)[at]
            : a.getString(R.string.saipen_pressure_custom);
    }

    static String floorText(android.content.Context a, PenPressure.Feel f) {
        return f.floor == 0 ? a.getString(R.string.saipen_pressure_floor_off)
            : a.getString(R.string.saipen_pressure_floor_value, f.floor);
    }

    static String fullText(android.content.Context a, PenPressure.Feel f) {
        return f.fullAt == 100 ? a.getString(R.string.saipen_pressure_full_off)
            : a.getString(R.string.saipen_pressure_full_value, f.fullAt);
    }

    /** "A light press gives 40 %, a medium one 66 %". */
    static String lightText(android.content.Context a, PenPressure.Feel f) {
        return a.getString(R.string.saipen_pressure_light,
            PenPressure.percentFor(0.25f, f), PenPressure.percentFor(0.5f, f));
    }

    private static void info(Activity a, View root, int id, int title, int text, int dialogTheme) {
        root.findViewById(id).setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setTitle(title).setMessage(text).setPositiveButton(android.R.string.ok, null).show());
    }

    /** A button with nothing to do: grey, and taps do nothing. */
    private static void dim(View b, boolean off) {
        b.setEnabled(!off);
        b.setAlpha(off ? 0.4f : 1f);
    }
}

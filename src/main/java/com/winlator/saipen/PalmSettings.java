package com.winlator.saipen;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.winlator.R;

/**
 * Palm rejection's settings (PalmFilter) in the settings over SAI
 * (GesturesOverlay, Palm tab): the three switches and, under the pen-near
 * one while it is on, the slider for how long after the pen. The same as on
 * SAI Pen's screen, so a palm setting can be tried while drawing: SAI's
 * touch view listens to the preferences and uses a change at once.
 */
public final class PalmSettings {
    private PalmSettings() {}

    /** Fills `body`; `changed` runs after a change. */
    public static void build(Activity a, LinearLayout body, SharedPreferences prefs, Runnable changed) {
        float dp = a.getResources().getDisplayMetrics().density;
        TypedValue tv = new TypedValue();
        int textColor = a.getTheme().resolveAttribute(R.attr.colorPrimaryText, tv, true) ? tv.data : Color.WHITE;
        body.removeAllViews();

        body.addView(palmSwitch(a, dp, textColor, prefs, R.string.saipen_palm_android,
            PalmFilter.PREF_PALM_ANDROID, FirstRun.PALM_ANDROID, changed));
        body.addView(palmSwitch(a, dp, textColor, prefs, R.string.saipen_palm_big,
            PalmFilter.PREF_PALM_BIG, FirstRun.PALM_BIG, changed));
        Switch penNear = palmSwitch(a, dp, textColor, prefs, R.string.saipen_palm_pen_near,
            PalmFilter.PREF_PALM_PEN_NEAR, FirstRun.PALM_PEN_NEAR, changed);
        body.addView(penNear);

        /* how long after the pen, and the warning: while pen-near is on */
        LinearLayout quiet = new LinearLayout(a);
        quiet.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView title = new TextView(a, null, 0, R.style.SaiPenBody);
        title.setText(R.string.saipen_palm_pen_quiet);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView value = new TextView(a, null, 0, R.style.SaiPenRowValue);
        row.addView(value);
        quiet.addView(row);
        SeekBar bar = new SeekBar(a);
        bar.setMax(PalmFilter.PEN_QUIET_STEPS);
        bar.setProgress(PalmFilter.quietMsToStep(
            prefs.getInt(PalmFilter.PREF_PALM_PEN_QUIET_MS, (int) PalmFilter.PEN_QUIET_MS)));
        value.setText(quietText(a, PalmFilter.quietStepToMs(bar.getProgress())));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                value.setText(quietText(a, PalmFilter.quietStepToMs(v)));
                if (!user) return;
                prefs.edit().putInt(PalmFilter.PREF_PALM_PEN_QUIET_MS, (int) PalmFilter.quietStepToMs(v)).apply();
                changed.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        quiet.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * dp)));
        TextView warn = new TextView(a, null, 0, R.style.SaiPenNote);
        warn.setTextColor(0xFFFFB74D);
        warn.setText(R.string.saipen_palm_pen_near_warn);
        quiet.addView(warn);
        body.addView(quiet);

        quiet.setVisibility(penNear.isChecked() ? View.VISIBLE : View.GONE);
        penNear.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(PalmFilter.PREF_PALM_PEN_NEAR, on).apply();
            quiet.setVisibility(on ? View.VISIBLE : View.GONE);
            changed.run();
        });
    }

    private static Switch palmSwitch(Activity a, float dp, int textColor, SharedPreferences prefs,
                                     int text, String key, boolean byDefault, Runnable changed) {
        Switch s = new Switch(a);
        s.setText(text);
        s.setTextColor(textColor);
        s.setMinHeight((int) (44 * dp));
        s.setChecked(prefs.getBoolean(key, byDefault));
        s.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(key, on).apply();
            changed.run();
        });
        return s;
    }

    /** "0.25 s": the time after the pen, with this language's decimal mark. */
    public static String quietText(Context c, long ms) {
        java.text.DecimalFormat f = new java.text.DecimalFormat("0.0#",
            java.text.DecimalFormatSymbols.getInstance(c.getResources().getConfiguration().getLocales().get(0)));
        return c.getString(R.string.saipen_palm_pen_quiet_value, f.format(ms / 1000.0));
    }
}

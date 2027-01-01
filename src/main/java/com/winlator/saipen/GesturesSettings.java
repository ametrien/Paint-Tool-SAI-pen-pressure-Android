package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.graphics.Color;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.winlator.R;

import java.util.List;

/**
 * The "Gestures" part of SAI Pen's settings (issue #10): for each finger
 * and pen gesture and each turn of a mouse's wheel (Gestures.Input), what
 * it does. A row per gesture with
 * its action; a tap on the row offers the choices, "A key…" the key picker
 * of the on-screen keys. Built in code into an empty container of the
 * launcher's layout. Read again each time SAI starts (GestureActions).
 */
public final class GesturesSettings {
    private GesturesSettings() {}

    /** The short line next to the row's title: "Standard" / "2 changed". */
    public static String summary(Activity a, SharedPreferences prefs) {
        int n = Gestures.changed(Gestures.actions(prefs.getAll()));
        return n == 0 ? a.getString(R.string.saipen_gestures_value_standard)
            : a.getResources().getQuantityString(R.plurals.saipen_gestures_value_changed, n, n);
    }

    /** Fills `body`; `changed` runs after every change (for the summary). */
    public static void build(Activity a, LinearLayout body, SharedPreferences prefs, int dialogTheme,
                             Runnable changed) {
        build(a, body, body, prefs, dialogTheme, changed);
    }

    /** As above, with the pen's part in `penBody` (the Pen page) instead of
     *  under the fingers; a reset on either side refills both. */
    public static void build(Activity a, LinearLayout body, LinearLayout penBody, SharedPreferences prefs,
                             int dialogTheme, Runnable changed) {
        final float dp = a.getResources().getDisplayMetrics().density;
        final int textColor = attrColor(a, R.attr.colorPrimaryText, Color.WHITE);
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            body.removeAllViews();
            if (penBody != body) penBody.removeAllViews();
            body.addView(note(a, a.getString(R.string.saipen_gestures_note)));
            body.addView(note(a, a.getString(R.string.saipen_gestures_hold_note)));
            body.addView(heading(a, textColor, R.string.saipen_gestures_fingers));
            Runnable again = () -> {
                fill[0].run();
                changed.run();
            };
            for (Gestures.Input in : Gestures.fingerInputs()) {
                body.addView(row(a, dp, textColor, prefs, dialogTheme, in, again));
            }
            body.addView(note(a, a.getString(R.string.saipen_gestures_edge_note)));
            addReset(a, dp, body, prefs, Gestures.fingerInputs(), again);
            addTwoFingers(a, dp, textColor, body, prefs, dialogTheme, again);
            addHandAndTaps(a, dp, textColor, body, prefs, dialogTheme, again);
            /* the heading with an (i): the notes about the button in the air
               and a Bluetooth S Pen's Air actions live behind it, not under the rows */
            penBody.addView(headingWithInfo(a, dp, textColor, dialogTheme, R.string.saipen_gestures_pen, () -> {
                String text = a.getString(R.string.saipen_gestures_air_note);
                if ("samsung".equalsIgnoreCase(android.os.Build.MANUFACTURER))
                    text += "\n\n" + a.getString(R.string.saipen_gestures_bluetooth_note);
                return text;
            }));
            /* a Bluetooth S Pen's button away from the screen (Samsung's Air
             * actions, AirActionKeys): explained behind the (i) above */
            for (Gestures.Input in : Gestures.penInputs()) {
                penBody.addView(row(a, dp, textColor, prefs, dialogTheme, in, again));
            }
            addReset(a, dp, penBody, prefs, Gestures.penInputs(), again);
            /* a mouse's wheel and a game controller (an 8BitDo Micro): on the
             * Pen page, under the pen's buttons (the owner, 2026-12-04); folded,
             * a row with a picture that opens its rows, so the page stays short */
            penBody.addView(heading(a, textColor, R.string.saipen_gestures_more_devices));
            section(a, dp, textColor, penBody, prefs, dialogTheme, "wheel", R.drawable.ic_saipen_mouse,
                R.string.saipen_gestures_wheel, R.string.saipen_gestures_wheel_note, Gestures.wheelInputs(), again);
            section(a, dp, textColor, penBody, prefs, dialogTheme, "controller", R.drawable.ic_saipen_controller,
                R.string.saipen_gestures_controller, R.string.saipen_gestures_controller_note,
                Gestures.controllerInputs(), again);
            addPenTablet(a, dp, textColor, penBody, dialogTheme);
            /* all of them at once, once anything was changed */
            if (Gestures.changed(Gestures.actions(prefs.getAll())) > 0) {
                TextView reset = link(a, dp, a.getString(R.string.saipen_gestures_reset_all));
                reset.setOnClickListener(v -> {
                    SharedPreferences.Editor e = prefs.edit();
                    for (Gestures.Input in : Gestures.Input.values()) e.remove(in.pref());
                    e.remove(Gestures.OLD_KEYS_HOLD_PREF);
                    e.apply();
                    again.run();
                });
                body.addView(reset);
            }
        };
        fill[0].run();
    }

    /* the folded parts open now; kept while SAI Pen runs, so a change in
       one (which fills the page again) leaves it open */
    private static final java.util.Set<String> OPEN = new java.util.HashSet<>();

    /** A folded part: a row with its picture, name and "Standard" / "2
     *  changed", and an (i) with its note; a tap opens its rows and reset. */
    private static void section(Activity a, float dp, int textColor, LinearLayout body, SharedPreferences prefs,
                                int dialogTheme, String key, int icon, int title, int noteText,
                                List<Gestures.Input> inputs, Runnable changed) {
        int n = Gestures.changed(Gestures.actions(prefs.getAll()), inputs);
        if (!fold(a, dp, textColor, body, dialogTheme, key, icon, title, noteText, n, changed)) return;
        for (Gestures.Input in : inputs) body.addView(row(a, dp, textColor, prefs, dialogTheme, in, changed));
        if ("wheel".equals(key)) addPinchReverse(a, dp, textColor, body, prefs);
        addReset(a, dp, body, prefs, inputs, changed);
    }

    /** A folded part's row: its picture (0: none), its name, "Standard" or how many of
     *  its rows were changed, and its note behind an (i). True: it is open. */
    private static boolean fold(Activity a, float dp, int textColor, LinearLayout body, int dialogTheme, String key,
                                int icon, int title, int noteText, int n, Runnable changed) {
        boolean open = OPEN.contains(key);
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setMinimumHeight((int) (56 * dp));
        line.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));
        if (icon != 0) {
            ImageView pic = new ImageView(a);
            pic.setImageResource(icon);
            pic.setBackgroundResource(R.drawable.saipen_tile_inner);
            int pad = (int) (8 * dp);
            pic.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams((int) (40 * dp), (int) (40 * dp));
            pp.setMarginEnd((int) (12 * dp));
            line.addView(pic, pp);
        }
        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(a);
        name.setText(title);
        name.setTextColor(textColor);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        texts.addView(name);
        TextView value = new TextView(a);
        value.setText(n == 0 ? a.getString(R.string.saipen_gestures_value_standard)
            : a.getResources().getQuantityString(R.plurals.saipen_gestures_value_changed, n, n));
        value.setTextColor(FloatingKeys.COLORS_LIT[0]);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        texts.addView(value);
        line.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        /* what the part is for, behind an (i) rather than under the rows */
        ImageView info = new ImageView(a);
        info.setImageResource(R.drawable.ic_saipen_info);
        int ip = (int) (6 * dp);
        info.setPadding(ip, ip, ip, ip);
        info.setBackgroundResource(R.drawable.saipen_row);
        info.setContentDescription(a.getString(title));
        info.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme).setTitle(title)
            .setMessage(noteText).setPositiveButton(android.R.string.ok, null).show());
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp));
        infoLp.setMarginEnd((int) (4 * dp));
        line.addView(info, infoLp);
        ImageView chevron = new ImageView(a);
        chevron.setImageResource(R.drawable.ic_saipen_chevron);
        chevron.setRotation(open ? 90 : 0);
        line.addView(chevron, new LinearLayout.LayoutParams((int) (24 * dp), (int) (24 * dp)));
        line.setClickable(true);
        line.setFocusable(true);
        TypedValue ripple = new TypedValue();
        if (a.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true))
            line.setBackgroundResource(ripple.resourceId);
        line.setOnClickListener(v -> {
            if (!OPEN.remove(key)) OPEN.add(key);
            changed.run();
        });
        body.addView(line);
        return open;
    }

    /**
     * How two fingers zoom, move and rotate the canvas (TwoFingerWays): other ways to
     * try where one is slow or does nothing, as many as there are (the owner,
     * 2026-12-27). SAI's hand was a switch here from 0.7.3 to 0.7.5.
     */
    private static void addTwoFingers(Activity a, float dp, int textColor, LinearLayout body, SharedPreferences prefs,
                                      int dialogTheme, Runnable changed) {
        body.addView(headingWithInfo(a, dp, textColor, dialogTheme, R.string.saipen_two_title,
            () -> a.getString(R.string.saipen_two_note)));
        TwoFingerWays now = TwoFingerWays.read(prefs.getAll()), standard = TwoFingerWays.STANDARD;
        boolean before = now.feel == TwoFingerWays.Feel.AS_0_7_8;
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_feel, TwoFingerWays.PREF_FEEL,
            TwoFingerWays.Feel.values(), now.feel, standard.feel, w -> a.getString(w == TwoFingerWays.Feel.AS_0_7_8
                ? R.string.saipen_two_feel_078 : R.string.saipen_two_feel_new), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_zoom, TwoFingerWays.PREF_ZOOM,
            TwoFingerWays.Zoom.values(), now.zoom, standard.zoom, w -> a.getString(zoomText(w)), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_zoom_speed, TwoFingerWays.PREF_ZOOM_SPEED,
            TwoFingerWays.Speed.values(), now.zoomSpeed, standard.zoomSpeed, w -> speedText(a, w) + "\n"
                + a.getString(R.string.saipen_two_zoom_per_step, TwoFingerGesture.percentPerStep(w)), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_move, TwoFingerWays.PREF_MOVE,
            TwoFingerWays.Move.values(), now.move, standard.move, w -> a.getString(moveText(w)), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_move_speed, TwoFingerWays.PREF_MOVE_SPEED,
            TwoFingerWays.Speed.values(), now.moveSpeed, standard.moveSpeed, w -> speedText(a, w), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_turn, TwoFingerWays.PREF_TURN,
            TwoFingerWays.Turn.values(), now.turn, standard.turn, w -> turnText(a, w), changed));
        /* the feel of 0.7.8 has the two choices it had then, and no percentages */
        TwoFingerWays.Change stay = TwoFingerWays.Change.STAY, toZoom = TwoFingerWays.Change.TO_ZOOM;
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_two_change, TwoFingerWays.PREF_CHANGE,
            before ? new TwoFingerWays.Change[] {stay, toZoom} : TwoFingerWays.Change.values(),
            !before || now.change == toZoom ? now.change : stay, before ? stay : standard.change, w -> a.getString(w == TwoFingerWays.Change.TO_ZOOM
                ? R.string.saipen_two_change_zoom : w == TwoFingerWays.Change.STAY ? R.string.saipen_two_change_stay
                : R.string.saipen_two_change_any), changed));
        if (!before) addStarts(a, dp, textColor, body, prefs, dialogTheme, now, changed);
        if (!now.isStandard()) addWaysReset(a, dp, body, prefs, TwoFingerWays.PREFS, changed);
    }

    /**
     * How easily two fingers start each of the three, in percent (TwoFingerGesture.decide):
     * for whom the canvas zooms or moves when it should turn, or the other way round (the
     * owner, 2026-12-31). Folded, as most people never need it. "Back to standard" is the
     * whole part's, below.
     */
    private static void addStarts(Activity a, float dp, int textColor, LinearLayout body, SharedPreferences prefs,
                                  int dialogTheme, TwoFingerWays now, Runnable changed) {
        if (!fold(a, dp, textColor, body, dialogTheme, "starts", 0, R.string.saipen_two_start,
            R.string.saipen_two_start_note, now.startsChanged(), changed)) return;
        body.addView(percentRow(a, dp, R.string.saipen_two_zoom, prefs, TwoFingerWays.PREF_ZOOM_EASE,
            now.zoomEase, TwoFingerWays.EASE_MIN, TwoFingerWays.EASE_MAX, changed));
        body.addView(percentRow(a, dp, R.string.saipen_two_move, prefs, TwoFingerWays.PREF_MOVE_EASE,
            now.moveEase, TwoFingerWays.EASE_MIN, TwoFingerWays.EASE_MAX, changed));
        body.addView(percentRow(a, dp, R.string.saipen_two_turn, prefs, TwoFingerWays.PREF_TURN_EASE,
            now.turnEase, TwoFingerWays.EASE_MIN, TwoFingerWays.EASE_MAX, changed));
        body.addView(percentRow(a, dp, R.string.saipen_two_wait, prefs, TwoFingerWays.PREF_WAIT,
            now.wait, TwoFingerWays.WAIT_MIN, TwoFingerWays.WAIT_MAX, changed));
    }

    /** A percentage: its name, the percent and a slider in steps of PERCENT_STEP. Saved when
     *  the finger lets go, as the page is filled again then; from a keyboard or TalkBack at
     *  once, and the page stays as it is, so the slider keeps the focus. */
    private static LinearLayout percentRow(Activity a, float dp, int title, SharedPreferences prefs, String pref,
                                           int now, int min, int max, Runnable changed) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        TextView name = new TextView(a, null, 0, R.style.SaiPenBody);
        name.setText(title);
        line.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView value = new TextView(a, null, 0, R.style.SaiPenRowValue);
        value.setText(percentText(a, now));
        line.addView(value);
        box.addView(line);
        SeekBar bar = new SeekBar(a);
        bar.setMax((max - min) / TwoFingerWays.PERCENT_STEP);
        bar.setProgress((now - min) / TwoFingerWays.PERCENT_STEP);
        bar.setContentDescription(a.getString(title));
        describe(bar, percentText(a, now));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean held;

            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                value.setText(percentText(a, percent()));
                describe(bar, percentText(a, percent()));
                if (user && !held) save();
            }

            @Override public void onStartTrackingTouch(SeekBar s) {
                held = true;
            }

            @Override public void onStopTrackingTouch(SeekBar s) {
                held = false;
                save();
                changed.run();
            }

            private int percent() {
                return min + bar.getProgress() * TwoFingerWays.PERCENT_STEP;
            }

            private void save() {
                if (percent() == TwoFingerWays.PERCENT) prefs.edit().remove(pref).apply();
                else prefs.edit().putInt(pref, percent()).apply();
            }
        });
        box.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * dp)));
        return box;
    }

    /** TalkBack would read how far along the slider is, "29 percent" where 100 is chosen. */
    private static void describe(SeekBar bar, String value) {
        if (Build.VERSION.SDK_INT >= 30) bar.setStateDescription(value);
    }

    private static String percentText(Activity a, int percent) {
        String p = percent + "%";
        return percent == TwoFingerWays.PERCENT ? a.getString(R.string.saipen_two_percent_standard, p) : p;
    }

    /** What a hand resting on the glass and a finger's short touch are taken for (TwoFingerWays.Hand, Tap). */
    private static void addHandAndTaps(Activity a, float dp, int textColor, LinearLayout body, SharedPreferences prefs,
                                       int dialogTheme, Runnable changed) {
        body.addView(headingWithInfo(a, dp, textColor, dialogTheme, R.string.saipen_touch_title,
            () -> a.getString(R.string.saipen_touch_note)));
        TwoFingerWays now = TwoFingerWays.read(prefs.getAll()), standard = TwoFingerWays.STANDARD;
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_touch_hand, TwoFingerWays.PREF_HAND,
            TwoFingerWays.Hand.values(), now.hand, standard.hand, w -> a.getString(w == TwoFingerWays.Hand.COUNTS
                ? R.string.saipen_touch_hand_counts : R.string.saipen_touch_hand_ignored), changed));
        body.addView(wayRow(a, dp, textColor, prefs, dialogTheme, R.string.saipen_touch_tap, TwoFingerWays.PREF_TAP,
            TwoFingerWays.Tap.values(), now.tap, standard.tap, w -> a.getString(w == TwoFingerWays.Tap.EASY
                ? R.string.saipen_touch_tap_easy : R.string.saipen_touch_tap_short), changed));
        addSwitch(a, dp, textColor, body, prefs, Gestures.CANVAS_TAP_PREF,
            R.string.saipen_touch_canvas, R.string.saipen_touch_canvas_note);
        if (!now.isTouchStandard()) addWaysReset(a, dp, body, prefs, TwoFingerWays.TOUCH_PREFS, changed);
    }

    private static void addWaysReset(Activity a, float dp, LinearLayout body, SharedPreferences prefs,
                                     java.util.List<String> ways, Runnable changed) {
        TextView reset = link(a, dp, a.getString(R.string.saipen_gestures_reset));
        reset.setOnClickListener(v -> {
            SharedPreferences.Editor e = prefs.edit();
            for (String p : ways) e.remove(p);
            e.apply();
            changed.run();
        });
        body.addView(reset);
    }

    /** One of them: its name and what is chosen; a tap offers all its ways. A way's text is
     *  its name and, on a second line, what it is for: that one only in the list. */
    private static <W extends TwoFingerWays.Way> LinearLayout wayRow(Activity a, float dp, int textColor, SharedPreferences prefs,
                                                                     int dialogTheme, int title, String pref, W[] ways, W now,
                                                                     W standard, java.util.function.Function<W, String> text,
                                                                     Runnable changed) {
        CharSequence[] labels = new CharSequence[ways.length];
        int at = 0;
        for (int i = 0; i < ways.length; i++) {
            labels[i] = smallerSecondLine(text.apply(ways[i]));
            if (ways[i] == now) at = i;
        }
        final int checked = at;
        LinearLayout row = textRow(a, dp, textColor, a.getString(title), text.apply(now).split("\n", 2)[0]);
        row.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setTitle(title)
            .setSingleChoiceItems(labels, checked, (d, which) -> {
                d.dismiss();
                SharedPreferences.Editor e = prefs.edit();
                if (ways[which] == standard) e.remove(pref);
                else e.putString(pref, ways[which].id());
                /* the old switch gives way to what is chosen here */
                if (TwoFingerWays.PREF_MOVE.equals(pref)) e.remove(Gestures.TWO_FINGER_DRAG_PREF);
                e.apply();
                changed.run();
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show());
        return row;
    }

    private static CharSequence smallerSecondLine(String text) {
        int end = text.indexOf('\n');
        if (end < 0) return text;
        android.text.SpannableString s = new android.text.SpannableString(text);
        s.setSpan(new android.text.style.RelativeSizeSpan(0.8f), end + 1, text.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    private static int zoomText(TwoFingerWays.Zoom way) {
        switch (way) {
            case MIXED: return R.string.saipen_two_zoom_mixed;
            case OLD: return R.string.saipen_two_zoom_old;
            case AT_ONCE: return R.string.saipen_two_zoom_at_once;
            case STEADY: return R.string.saipen_two_zoom_steady;
            case WHEEL: return R.string.saipen_two_zoom_wheel;
            case LIFT: return R.string.saipen_two_zoom_lift;
            case OFF: return R.string.saipen_two_off;
            case NEW:
            default: return R.string.saipen_two_zoom_new;
        }
    }

    private static int moveText(TwoFingerWays.Move way) {
        switch (way) {
            case FINE: return R.string.saipen_two_move_fine;
            case KEYS: return R.string.saipen_two_move_keys;
            case HAND: return R.string.saipen_two_move_hand;
            case HOPS: return R.string.saipen_two_move_hops;
            case LIFT: return R.string.saipen_two_move_lift;
            case OFF: return R.string.saipen_two_off;
            case STEPS:
            default: return R.string.saipen_two_move_steps;
        }
    }

    private static String turnText(Activity a, TwoFingerWays.Turn way) {
        if (way.degrees > 0) return a.getString(R.string.saipen_two_turn_steps, way.degrees);
        switch (way) {
            case CLEAR: return a.getString(R.string.saipen_two_turn_clear);
            case LIFT: return a.getString(R.string.saipen_two_turn_lift);
            case OFF: return a.getString(R.string.saipen_two_off);
            case FOLLOW:
            default: return a.getString(R.string.saipen_two_turn_follow);
        }
    }

    private static String speedText(Activity a, TwoFingerWays.Speed speed) {
        String x = speed.id() + "\u00d7";
        return speed == TwoFingerWays.Speed.X1 ? a.getString(R.string.saipen_two_speed_standard, x) : x;
    }

    /* under the wheel's rows, as it belongs to SAI's "reverse the wheel's
       zoom" option, which SAI applies to the pinch too (the owner: not
       among the finger gestures) */
    private static void addPinchReverse(Activity a, float dp, int textColor, LinearLayout body,
                                        SharedPreferences prefs) {
        addSwitch(a, dp, textColor, body, prefs, Gestures.PINCH_REVERSE_PREF,
            R.string.saipen_gestures_pinch_reverse, R.string.saipen_gestures_pinch_reverse_note);
    }

    /** A switch that is off unless turned on, with its note under it. */
    private static void addSwitch(Activity a, float dp, int textColor, LinearLayout body, SharedPreferences prefs,
                                  String pref, int text, int noteText) {
        body.addView(toggle(a, dp, textColor, prefs, pref, text));
        body.addView(note(a, a.getString(noteText)));
    }

    /** A switch that is off unless turned on, alone. */
    private static android.widget.Switch toggle(Activity a, float dp, int textColor, SharedPreferences prefs,
                                                String pref, int text) {
        android.widget.Switch s = new android.widget.Switch(a);
        s.setText(text);
        s.setTextColor(textColor);
        s.setMinHeight((int) (48 * dp));
        s.setChecked(prefs.getBoolean(pref, false));
        s.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(pref, on).apply());
        return s;
    }

    /** An (i) that opens `text` in a window named `title`. */
    static ImageView infoButton(Activity a, float dp, int dialogTheme, int title,
                                        java.util.function.Supplier<String> text) {
        ImageView info = new ImageView(a);
        info.setImageResource(R.drawable.ic_saipen_info);
        int ip = (int) (6 * dp);
        info.setPadding(ip, ip, ip, ip);
        info.setBackgroundResource(R.drawable.saipen_row);
        info.setContentDescription(a.getString(title));
        info.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme).setTitle(title)
            .setMessage(text.get()).setPositiveButton(android.R.string.ok, null).show());
        return info;
    }

    /** Winlator's own "Capture pointer on external mouse" (its settings,
     *  XServerDisplayActivity), shown the other way round: on for an external
     *  pen tablet, which then works 1:1 (Wacom Intuos by USB, 2026-12-04; XP-Pen
     *  Magic Drawing Pad, #17). The same setting, not a copy: Winlator's
     *  checkbox follows. Read when SAI starts, so it takes effect the next time. */
    static final String CAPTURE_POINTER_PREF = "capture_pointer_on_external_mouse";

    private static void addPenTablet(Activity a, float dp, int textColor, LinearLayout body, int dialogTheme) {
        SharedPreferences wp = PreferenceManager.getDefaultSharedPreferences(a);
        android.widget.Switch tablet = new android.widget.Switch(a);
        tablet.setText(R.string.saipen_gestures_pen_tablet);
        tablet.setTextColor(textColor);
        tablet.setMinHeight((int) (48 * dp));
        tablet.setChecked(!wp.getBoolean(CAPTURE_POINTER_PREF, true));
        tablet.setOnCheckedChangeListener((b, on) -> wp.edit().putBoolean(CAPTURE_POINTER_PREF, !on).apply());
        /* the long note behind an (i), as the pen's heading has it (owner, 2026-12-15) */
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView info = new ImageView(a);
        info.setImageResource(R.drawable.ic_saipen_info);
        int ip = (int) (6 * dp);
        info.setPadding(ip, ip, ip, ip);
        info.setBackgroundResource(R.drawable.saipen_row);
        info.setContentDescription(a.getString(R.string.saipen_gestures_pen_tablet));
        info.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setTitle(R.string.saipen_gestures_pen_tablet)
            .setMessage(R.string.saipen_gestures_pen_tablet_note)
            .setPositiveButton(android.R.string.ok, null).show());
        line.addView(tablet, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp));
        ilp.setMarginStart((int) (8 * dp));
        line.addView(info, ilp);
        body.addView(line);
    }

    /** "Back to standard" under a part's rows, only when one of them was changed. */
    private static void addReset(Activity a, float dp, LinearLayout body, SharedPreferences prefs,
                                 List<Gestures.Input> inputs, Runnable changed) {
        if (Gestures.changed(Gestures.actions(prefs.getAll()), inputs) == 0) return;
        TextView reset = link(a, dp, a.getString(R.string.saipen_gestures_reset));
        reset.setOnClickListener(v -> {
            SharedPreferences.Editor e = prefs.edit();
            for (Gestures.Input in : inputs) e.remove(in.pref());
            if (inputs.contains(Gestures.Input.THREE_HOLD)) e.remove(Gestures.OLD_KEYS_HOLD_PREF);
            e.apply();
            changed.run();
        });
        body.addView(reset);
    }

    /** One gesture: its name, and what it does now in the accent colour. */
    private static LinearLayout row(Activity a, float dp, int textColor, SharedPreferences prefs, int dialogTheme,
                                    Gestures.Input in, Runnable changed) {
        Gestures.Action now = Gestures.actions(prefs.getAll())[in.ordinal()];
        LinearLayout row = textRow(a, dp, textColor, a.getString(inputName(in)), label(a, in, now));
        row.setOnClickListener(v -> pick(a, prefs, dialogTheme, in, changed));
        int icon = penIcon(in);
        if (icon == 0) return row;
        /* the pen's rows: a picture of what the pen does, in the light
           square of the start screen's buttons */
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView pic = new ImageView(a);
        pic.setImageResource(icon);
        pic.setBackgroundResource(R.drawable.saipen_tile_inner);
        int pad = (int) (8 * dp);
        pic.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams((int) (40 * dp), (int) (40 * dp));
        pp.setMarginEnd((int) (12 * dp));
        line.addView(pic, pp);
        row.setBackground(null);
        row.setClickable(false);
        line.addView(row, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        line.setClickable(true);
        line.setFocusable(true);
        TypedValue ripple = new TypedValue();
        if (a.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true))
            line.setBackgroundResource(ripple.resourceId);
        line.setOnClickListener(v -> pick(a, prefs, dialogTheme, in, changed));
        return line;
    }

    /** A row to tap: a name, and what it is set to in the accent colour. */
    private static LinearLayout textRow(Activity a, float dp, int textColor, String nameText, String valueText) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setMinimumHeight((int) (48 * dp));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, (int) (4 * dp), 0, (int) (4 * dp));
        TextView name = new TextView(a);
        name.setText(nameText);
        name.setTextColor(textColor);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(name);
        TextView value = new TextView(a);
        value.setText(valueText);
        value.setTextColor(FloatingKeys.COLORS_LIT[0]);
        value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        row.addView(value);
        row.setClickable(true);
        row.setFocusable(true);
        TypedValue ripple = new TypedValue();
        if (a.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            row.setBackgroundResource(ripple.resourceId);
        }
        return row;
    }

    private static int penIcon(Gestures.Input in) {
        switch (in) {
            case PEN_BUTTON: return R.drawable.ic_saipen_pen_button;
            case PEN_ERASER: return R.drawable.ic_saipen_pen_eraser;
            case PEN_HOVER_BUTTON: return R.drawable.ic_saipen_pen_hover;
            case PEN_BUTTON2: return R.drawable.ic_saipen_pen_button2;
            case PEN_HOVER_BUTTON2: return R.drawable.ic_saipen_pen_hover2;
            default: return 0;
        }
    }

    /** The choices for one gesture; "A key…" goes on to the key picker. */
    private static void pick(Activity a, SharedPreferences prefs, int dialogTheme, Gestures.Input in,
                             Runnable changed) {
        final List<Gestures.Type> types = Gestures.choices(in);
        Gestures.Action now = Gestures.actions(prefs.getAll())[in.ordinal()];
        String[] labels = new String[types.size()];
        int checked = -1;
        for (int i = 0; i < types.size(); i++) {
            Gestures.Type t = types.get(i);
            if (t == Gestures.Type.KEY) {
                labels[i] = now.type == Gestures.Type.KEY
                    ? a.getString(R.string.saipen_action_key) + "  " + label(a, in, now)
                    : a.getString(R.string.saipen_action_key);
            }
            else labels[i] = typeName(a, t);
            if (t == now.type) checked = i;
        }
        new AlertDialog.Builder(a, dialogTheme)
            .setTitle(inputName(in))
            .setSingleChoiceItems(labels, checked, (d, which) -> {
                d.dismiss();
                Gestures.Type t = types.get(which);
                if (t != Gestures.Type.KEY) {
                    save(prefs, in, Gestures.Action.of(t));
                    changed.run();
                    return;
                }
                boolean hold = Gestures.canHold(in);
                FloatingKeysSettings.askKeys(a, dialogTheme, R.string.saipen_action_key_title,
                    R.string.saipen_action_key_ok,
                    hold ? R.string.saipen_action_kind_once_pen : 0,
                    hold ? R.string.saipen_action_kind_held_pen : 0,
                    in.kind == Gestures.Kind.CONTROLLER, "Z", s -> {
                        save(prefs, in, Gestures.Action.key(s));
                        changed.run();
                    });
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    private static void save(SharedPreferences prefs, Gestures.Input in, Gestures.Action action) {
        SharedPreferences.Editor e = prefs.edit();
        /* the hold's old switch (Gestures.actions) gives way to what is set here */
        if (in == Gestures.Input.THREE_HOLD) e.remove(Gestures.OLD_KEYS_HOLD_PREF);
        if (action.equals(in.byDefault)) e.remove(in.pref());
        else e.putString(in.pref(), action.toString());
        e.apply();
    }

    /**
     * What an action reads as: "Right click (picks a colour)", "Ctrl+Z".
     * "held while drawing" only where the pen holds it: a controller's
     * Shift alone is held as long as its button is, and read "Shift, held
     * while drawing" when it could first be set (2026-12-05).
     */
    public static String label(Activity a, Gestures.Input in, Gestures.Action action) {
        if (action.type != Gestures.Type.KEY) return typeName(a, action.type);
        return action.keys.held && Gestures.canHold(in)
            ? a.getString(R.string.saipen_action_key_held, action.keys.label())
            : action.keys.label();
    }

    private static String typeName(Activity a, Gestures.Type t) {
        switch (t) {
            case DRAW: return a.getString(R.string.saipen_action_draw);
            case LEFT_CLICK: return a.getString(R.string.saipen_action_left);
            case RIGHT_CLICK: return a.getString(R.string.saipen_action_right);
            case KEYBOARD: return a.getString(R.string.saipen_action_keyboard);
            case PAD_KEYBOARD: return a.getString(R.string.saipen_action_pad_keyboard);
            case ON_SCREEN_KEYS: return a.getString(R.string.saipen_action_keys);
            case MENU: return a.getString(R.string.saipen_action_menu);
            case BRING_BACK: return a.getString(R.string.saipen_action_bring_back);
            case SETTINGS: return a.getString(R.string.saipen_action_settings);
            case PEN_PANEL: return a.getString(R.string.saipen_action_pen_panel);
            case REFERENCE: return a.getString(R.string.saipen_action_reference);
            case SAI_WHEEL: return a.getString(R.string.saipen_action_sai_wheel);
            case ZOOM: return a.getString(R.string.saipen_action_zoom);
            case MOVE_CANVAS: return a.getString(R.string.saipen_action_move_canvas);
            case KEY: return a.getString(R.string.saipen_action_key);
            case NONE:
            default: return a.getString(R.string.saipen_action_none);
        }
    }

    static int inputName(Gestures.Input in) {
        switch (in) {
            case TWO_TAP: return R.string.saipen_gesture_two_tap;
            case TWO_DOUBLE_TAP: return R.string.saipen_gesture_two_double_tap;
            case THREE_TAP: return R.string.saipen_gesture_three_tap;
            case THREE_DOUBLE_TAP: return R.string.saipen_gesture_three_double_tap;
            case THREE_HOLD: return R.string.saipen_gesture_three_hold;
            case LONG_PRESS: return R.string.saipen_gesture_long_press;
            case EDGE_LEFT: return R.string.saipen_gesture_edge_left;
            case EDGE_RIGHT: return R.string.saipen_gesture_edge_right;
            case PEN_BUTTON: return R.string.saipen_gesture_pen_button;
            case PEN_ERASER: return R.string.saipen_gesture_pen_eraser;
            case WHEEL_UP: return R.string.saipen_gesture_wheel_up;
            case WHEEL_DOWN: return R.string.saipen_gesture_wheel_down;
            case CTRL_WHEEL_UP: return R.string.saipen_gesture_ctrl_wheel_up;
            case CTRL_WHEEL_DOWN: return R.string.saipen_gesture_ctrl_wheel_down;
            case SHIFT_WHEEL_UP: return R.string.saipen_gesture_shift_wheel_up;
            case SHIFT_WHEEL_DOWN: return R.string.saipen_gesture_shift_wheel_down;
            case ALT_WHEEL_UP: return R.string.saipen_gesture_alt_wheel_up;
            case ALT_WHEEL_DOWN: return R.string.saipen_gesture_alt_wheel_down;
            case PAD_UP: return R.string.saipen_gesture_pad_up;
            case PAD_DOWN: return R.string.saipen_gesture_pad_down;
            case PAD_LEFT: return R.string.saipen_gesture_pad_left;
            case PAD_RIGHT: return R.string.saipen_gesture_pad_right;
            case PAD_A: return R.string.saipen_gesture_pad_a;
            case PAD_B: return R.string.saipen_gesture_pad_b;
            case PAD_X: return R.string.saipen_gesture_pad_x;
            case PAD_Y: return R.string.saipen_gesture_pad_y;
            case PAD_L: return R.string.saipen_gesture_pad_l;
            case PAD_R: return R.string.saipen_gesture_pad_r;
            case PAD_L2: return R.string.saipen_gesture_pad_l2;
            case PAD_R2: return R.string.saipen_gesture_pad_r2;
            case PAD_SELECT: return R.string.saipen_gesture_pad_select;
            case PAD_START: return R.string.saipen_gesture_pad_start;
            case PAD_HOME: return R.string.saipen_gesture_pad_home;
            case PEN_BUTTON2: return R.string.saipen_gesture_pen_button2;
            case PEN_HOVER_BUTTON2: return R.string.saipen_gesture_pen_hover_button2;
            case PEN_HOVER_BUTTON:
            default: return R.string.saipen_gesture_pen_hover_button;
        }
    }

    private static TextView heading(Activity a, int textColor, int text) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextColor(textColor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setAllCaps(true);
        t.setLetterSpacing(0.05f);
        float dp = a.getResources().getDisplayMetrics().density;
        t.setPadding(0, (int) (14 * dp), 0, (int) (2 * dp));
        return t;
    }

    /** A part's heading with an (i) that opens `text`. */
    private static LinearLayout headingWithInfo(Activity a, float dp, int textColor, int dialogTheme, int title,
                                                java.util.function.Supplier<String> text) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.BOTTOM);
        head.addView(heading(a, textColor, title),
            new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(infoButton(a, dp, dialogTheme, title, text),
            new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp)));
        return head;
    }

    private static TextView note(Activity a, String text) {
        TextView t = new TextView(a, null, 0, R.style.SaiPenNote);
        t.setText(text);
        return t;
    }

    private static TextView link(Activity a, float dp, String text) {
        TextView t = new TextView(a, null, 0, R.style.SaiPenNote);
        t.setText(text);
        t.setTextColor(FloatingKeys.COLORS_LIT[0]);
        t.setMinHeight((int) (40 * dp));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private static int attrColor(Activity a, int attr, int fallback) {
        TypedValue v = new TypedValue();
        if (!a.getTheme().resolveAttribute(attr, v, true)) return fallback;
        if (v.resourceId != 0) return a.getResources().getColor(v.resourceId, a.getTheme());
        return v.data;
    }
}

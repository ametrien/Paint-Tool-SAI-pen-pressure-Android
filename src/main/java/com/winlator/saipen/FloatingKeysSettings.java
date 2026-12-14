package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.winlator.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The "On-screen keys" part of SAI Pen's settings: what FloatingKeys shows
 * over SAI. Whether it shows at the start, the three-finger hold, the
 * buttons (up to Shortcut.MAX, each pressed once or held) and the colour.
 * Built in code into an empty container of the launcher's layout.
 */
public final class FloatingKeysSettings {
    private FloatingKeysSettings() {}

    /** The short line next to the row's title: "On" / "Off". */
    public static String summary(Activity a, SharedPreferences prefs) {
        boolean on = prefs.getBoolean(FloatingKeys.PREF_ON, FloatingKeys.ON_BY_DEFAULT)
            || Gestures.usesOnScreenKeys(Gestures.actions(prefs.getAll()));
        return a.getString(on ? R.string.saipen_keys_value_on : R.string.saipen_keys_value_off);
    }

    /** Fills `body`; `changed` runs after every change (for the summary). */
    public static void build(Activity a, LinearLayout body, SharedPreferences prefs, int dialogTheme,
                             Runnable changed) {
        final float dp = a.getResources().getDisplayMetrics().density;
        final int textColor = attrColor(a, R.attr.colorPrimaryText, Color.WHITE);
        final int dimColor = attrColor(a, R.attr.colorSecondaryText, Color.GRAY);
        body.removeAllViews();

        /* a switch, not an eye: it is about the start, for everything that
         * floats over SAI at once (off: hidden until a gesture shows it);
         * the eyes below hide one thing each, now (owner, 2026-11-30) */
        final Runnable[] keysGrey = new Runnable[1];
        Switch atStart = new Switch(a);
        atStart.setText(R.string.saipen_keys_switch);
        atStart.setTextColor(textColor);
        atStart.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        atStart.setMinHeight((int) (44 * dp));
        atStart.setChecked(prefs.getBoolean(FloatingKeys.PREF_ON, FloatingKeys.ON_BY_DEFAULT));
        atStart.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            prefs.edit().putBoolean(FloatingKeys.PREF_ON, on).apply();
            changed.run();
        });
        body.addView(withInfo(a, dp, dialogTheme, atStart, R.string.saipen_keys_switch, R.string.saipen_keys_switch_info));
        /* which gestures show or hide them: set under Gestures, named here */
        body.addView(note(a, gesturesLine(a, prefs)));

        /* the dot and its row's own eye: hidden, their buttons kept, while
         * the ⌨, the ⚙, Exit SAI and the groups still float */
        final Eye mainEye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_keys_main_eye),
            !prefs.getBoolean(FloatingKeys.PREF_MAIN_HIDDEN, false), true, on -> {
                prefs.edit().putBoolean(FloatingKeys.PREF_MAIN_HIDDEN, !on).apply();
                keysGrey[0].run();
                changed.run();
            });
        addInfo(a, dp, dialogTheme, mainEye, R.string.saipen_keys_main_info);
        body.addView(mainEye.row);
        final Runnable[] fill = new Runnable[1];
        final Runnable[] fillGroups = new Runnable[1];
        /* the shortcut names below: built again when buttons come and go */
        final Runnable[] fillNames = new Runnable[1];
        final Runnable renamed = () -> {
            fill[0].run();
            fillGroups[0].run();
            changed.run();
        };
        /* the buttons */
        body.addView(note(a, a.getString(R.string.saipen_keys_buttons_note, Shortcut.MAX)));
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        final TextView add = link(a, dp, R.string.saipen_keys_add);
        TextView reset = link(a, dp, R.string.saipen_keys_reset);
        actions.addView(add);
        actions.addView(reset);
        body.addView(actions);
        /* Exit SAI: a button of its own kind, so a link of its own */
        final TextView addExit = link(a, dp, R.string.saipen_keys_add_exit);
        body.addView(addExit);
        /* SAI Pen's keyboard: a button of its own kind too */
        final TextView addKeyboard = link(a, dp, R.string.saipen_keys_add_keyboard);
        body.addView(addKeyboard);
        /* Tab, which shows or hides all of SAI's panels: a link of its own,
         * as it is easy to miss in the key list of "Add a button" */
        final TextView addTab = link(a, dp, R.string.saipen_keys_add_tab);
        body.addView(addTab);
        /* Bring SAI back: SAI's window minimized, made smaller or moved */
        final TextView addBringBack = link(a, dp, R.string.saipen_keys_add_bring_back);
        body.addView(addBringBack);
        /* the reference picture window (ReferencePanel) */
        final TextView addReference = link(a, dp, R.string.saipen_keys_add_reference);
        body.addView(addReference);
        /* grey while the keys are hidden, still to be changed */
        keysGrey[0] = () -> {
            float alpha = mainEye.shown ? 1f : DIM_ALPHA;
            for (View v : new View[] {list, actions, addExit, addKeyboard, addTab, addBringBack, addReference}) v.setAlpha(alpha);
        };
        keysGrey[0].run();
        /* SAI Pen's keyboard as a button of its own, to reach it in one tap:
         * its width, narrower to wider, then its eye (the width grey while it is hidden) */
        final LinearLayout kbdWidth = new LinearLayout(a);
        kbdWidth.setOrientation(LinearLayout.VERTICAL);
        kbdWidth.addView(note(a, R.string.saipen_keys_kbd_width));
        android.widget.SeekBar width = new android.widget.SeekBar(a);
        width.setMax(FloatingKeys.KBD_MAX_WIDTH - FloatingKeys.KBD_MIN_WIDTH);
        width.setProgress(FloatingKeys.keyboardWidth(prefs) - FloatingKeys.KBD_MIN_WIDTH);
        width.setOnSeekBarChangeListener(saveOnRelease(v -> {
            prefs.edit().putInt(FloatingKeys.PREF_KBD_WIDTH, v + FloatingKeys.KBD_MIN_WIDTH).apply();
            changed.run();
        }));
        kbdWidth.addView(width, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * dp)));
        final Eye kbdEye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_keys_kbd_own),
            prefs.getBoolean(FloatingKeys.PREF_KBD_OWN, FloatingKeys.KBD_OWN_BY_DEFAULT), true, on -> {
                prefs.edit().putBoolean(FloatingKeys.PREF_KBD_OWN, on).apply();
                kbdWidth.setAlpha(on ? 1f : DIM_ALPHA);
                changed.run();
            });
        addInfo(a, dp, dialogTheme, kbdEye, R.string.saipen_keys_kbd_info);
        body.addView(kbdEye.row);
        body.addView(kbdWidth);
        kbdWidth.setAlpha(kbdEye.shown ? 1f : DIM_ALPHA);
        /* the ⚙ of its own: these settings in one tap, the dot hidden or not */
        final Eye setEye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_keys_set_own),
            prefs.getBoolean(FloatingKeys.PREF_SET_OWN, FloatingKeys.SET_OWN_BY_DEFAULT), true, on -> {
                prefs.edit().putBoolean(FloatingKeys.PREF_SET_OWN, on).apply();
                changed.run();
            });
        addInfo(a, dp, dialogTheme, setEye, R.string.saipen_keys_set_info);
        body.addView(setEye.row);
        /* the reference window's own Ref button, apart from the keys (ReferencePanel) */
        final Eye refEye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_ref_own),
            prefs.getBoolean(ReferencePanel.PREF_OWN, ReferencePanel.OWN_BY_DEFAULT), true, on -> {
                prefs.edit().putBoolean(ReferencePanel.PREF_OWN, on).apply();
                ReferencePanel.ownButtonChanged();
            });
        addInfo(a, dp, dialogTheme, refEye, R.string.saipen_ref_own_info);
        body.addView(refEye.row);
        /* groups of keys of their own, each floating apart (KeyGroups) */
        body.addView(withInfo(a, dp, dialogTheme, heading(a, textColor, R.string.saipen_keys_groups_title),
            R.string.saipen_keys_groups_title, R.string.saipen_keys_groups_info));
        final LinearLayout groupsBox = new LinearLayout(a);
        groupsBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(groupsBox);
        final TextView newGroup = link(a, dp, R.string.saipen_keys_group_new);
        body.addView(newGroup);
        fillGroups[0] = () -> {
            groupsBox.removeAllViews();
            final List<KeyGroups.Group> now = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
            for (int gi = 0; gi < now.size(); gi++) {
                final int group = gi;
                final KeyGroups.Group g = now.get(gi);
                /* each group in a frame of its own, so it is clear which
                 * group the + links below its name add to */
                LinearLayout card = new LinearLayout(a);
                card.setOrientation(LinearLayout.VERTICAL);
                GradientDrawable frame = new GradientDrawable();
                frame.setCornerRadius(10 * dp);
                frame.setStroke(Math.max(1, (int) dp), dimColor);
                card.setBackground(frame);
                int cardPad = (int) (8 * dp);
                card.setPadding(cardPad, (int) (2 * dp), cardPad, (int) (2 * dp));
                LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cardLp.topMargin = (int) (8 * dp);
                groupsBox.addView(card, cardLp);

                /* its name and the eye: shown over SAI or hidden, its buttons
                 * and place kept. Only the eye flips it, not a tap on the name */
                final Eye eye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_keys_group_name, gi + 1),
                    !g.hidden, false, on -> {
                        List<KeyGroups.Group> l = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
                        if (group >= l.size()) return;
                        l.get(group).hidden = !on;
                        prefs.edit().putString(KeyGroups.PREF, KeyGroups.join(l)).apply();
                        fillGroups[0].run();
                        changed.run();
                    });
                eye.label.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                LinearLayout head = eye.row;
                TextView delete = link(a, dp, R.string.saipen_keys_group_delete);
                delete.setOnClickListener(v -> {
                    List<KeyGroups.Group> l = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
                    if (group >= l.size()) return;
                    l.remove(group);
                    /* the groups after it keep their places */
                    SharedPreferences.Editor e = prefs.edit();
                    for (int k = group; k < l.size(); k++) {
                        String x = KeyGroups.prefX(k + 1), y = KeyGroups.prefY(k + 1);
                        if (prefs.contains(x)) e.putFloat(KeyGroups.prefX(k), prefs.getFloat(x, 0f));
                        else e.remove(KeyGroups.prefX(k));
                        if (prefs.contains(y)) e.putFloat(KeyGroups.prefY(k), prefs.getFloat(y, 0f));
                        else e.remove(KeyGroups.prefY(k));
                    }
                    e.remove(KeyGroups.prefX(l.size())).remove(KeyGroups.prefY(l.size()));
                    e.putString(KeyGroups.PREF, KeyGroups.join(l)).apply();
                    fillGroups[0].run();
                    changed.run();
                });
                /* a row or a column over SAI: the link says what a tap makes it */
                TextView shape = link(a, dp, g.column ? R.string.saipen_keys_group_to_row
                    : R.string.saipen_keys_group_to_column);
                shape.setOnClickListener(v -> editGroupShape(prefs, group, fillGroups[0], changed));
                head.addView(shape);
                head.addView(delete);
                card.addView(head);

                for (int bi = 0; bi < g.buttons.size(); bi++) {
                    final int index = bi;
                    final Shortcut b = g.buttons.get(bi);
                    LinearLayout row = new LinearLayout(a);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding((int) (12 * dp), 0, 0, 0);
                    TextView label = new TextView(a);
                    label.setText(rowName(a, prefs, b, dimColor, buttonName(a, b)
                        + (b.held ? "  · " + a.getString(R.string.saipen_keys_kind_held) : "")));
                    label.setTextColor(g.hidden ? dimColor : textColor);
                    label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                    row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                    /* a tap on it names its keys (Shortcut names, below) */
                    if (KeyNames.canBeNamed(b))
                        label.setOnClickListener(v -> rename(a, dialogTheme, prefs, b, renamed));
                    TextView remove = link(a, dp, R.string.saipen_keys_remove);
                    remove.setOnClickListener(v -> editGroup(prefs, group, l -> {
                        if (index < l.size()) l.remove(index);
                    }, fillGroups[0], changed));
                    row.addView(remove);
                    card.addView(row);
                }
                if (g.buttons.isEmpty()) {
                    TextView none = note(a, R.string.saipen_keys_group_empty);
                    none.setPadding((int) (12 * dp), 0, 0, 0);
                    if (g.hidden) none.setAlpha(DIM_ALPHA);
                    card.addView(none);
                }
                if (g.buttons.size() < KeyGroups.MAX_IN_GROUP) {
                    /* ready-made pairs and singles, and any key */
                    android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(a);
                    scroll.setHorizontalScrollBarEnabled(false);
                    LinearLayout adds = new LinearLayout(a);
                    adds.setOrientation(LinearLayout.HORIZONTAL);
                    adds.setPadding((int) (8 * dp), 0, 0, 0);
                    scroll.addView(adds);
                    TextView any = link(a, dp, R.string.saipen_keys_group_add);
                    any.setOnClickListener(v -> askKeys(a, dialogTheme, R.string.saipen_keys_add_title,
                        R.string.saipen_keys_add_ok, R.string.saipen_keys_kind_once_long,
                        R.string.saipen_keys_kind_held_long, "T",
                        picked -> editGroup(prefs, group, l -> addOnce(l, picked), fillGroups[0], changed)));
                    adds.addView(any);
                    addQuick(a, dp, adds, R.string.saipen_keys_group_add_undo, prefs, group, fillGroups, changed,
                        Shortcut.parse("Ctrl+Z"), Shortcut.parse("Ctrl+Y"));
                    addQuick(a, dp, adds, R.string.saipen_keys_group_add_copy, prefs, group, fillGroups, changed,
                        Shortcut.parse("Ctrl+C"), Shortcut.parse("Ctrl+V"));
                    addQuick(a, dp, adds, R.string.saipen_keys_group_add_tab, prefs, group, fillGroups, changed, TAB);
                    addQuick(a, dp, adds, R.string.saipen_keys_group_add_keyboard, prefs, group, fillGroups, changed,
                        Shortcut.keyboard());
                    addQuick(a, dp, adds, R.string.saipen_keys_group_add_hold_ctrl, prefs, group, fillGroups, changed,
                        Shortcut.parse("hold Ctrl"));
                    if (g.hidden) scroll.setAlpha(DIM_ALPHA);
                    card.addView(scroll);
                }
            }
            boolean room = now.size() < KeyGroups.MAX_GROUPS;
            newGroup.setEnabled(room);
            newGroup.setAlpha(room ? 1f : 0.4f);
            if (fillNames[0] != null) fillNames[0].run();
        };
        newGroup.setOnClickListener(v -> {
            List<KeyGroups.Group> l = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
            if (l.size() >= KeyGroups.MAX_GROUPS) return;
            l.add(new KeyGroups.Group());
            prefs.edit().putString(KeyGroups.PREF, KeyGroups.join(l)).apply();
            fillGroups[0].run();
        });
        fillGroups[0].run();

        /* Shortcut names (the owner, 2026-12-06): what each key combination
         * is for, one name on every button with it, in every group (KeyNames),
         * and what the buttons show, keys, names or both (KeyLabels): the
         * three choices as they look, "Ctrl+Z", "Undo", and both */
        body.addView(withInfo(a, dp, dialogTheme, heading(a, textColor, R.string.saipen_keys_names_title),
            R.string.saipen_keys_names_title, R.string.saipen_keys_labels_info));
        body.addView(note(a, R.string.saipen_keys_labels_note));
        final RadioGroup labelsChoice = new RadioGroup(a);
        labelsChoice.setOrientation(RadioGroup.HORIZONTAL);
        String[] labelsText = {"Ctrl+Z", a.getString(R.string.saipen_keys_meaning_undo),
            a.getString(R.string.saipen_keys_labels_both)};
        int chosenLabels = labels(prefs);
        for (int i = 0; i < labelsText.length; i++) {
            final int mode = i;   /* KeyLabels.KEYS, NAMES, BOTH */
            RadioButton r = new RadioButton(a);
            r.setText(labelsText[i]);
            r.setTextColor(textColor);
            r.setId(View.generateViewId());
            r.setMinHeight((int) (40 * dp));
            r.setPadding(r.getPaddingLeft(), 0, (int) (16 * dp), 0);
            labelsChoice.addView(r);
            if (i == chosenLabels) labelsChoice.check(r.getId());
            r.setOnCheckedChangeListener((b, on) -> {
                if (!on) return;
                prefs.edit().putInt(KeyLabels.PREF, mode).apply();
                /* the rows show SAI's names only when the buttons do */
                renamed.run();
            });
        }
        body.addView(labelsChoice);
        final LinearLayout namesBox = new LinearLayout(a);
        namesBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(namesBox);
        final TextView nameOther = link(a, dp, R.string.saipen_keys_names_add);
        body.addView(nameOther);
        nameOther.setOnClickListener(v -> askKeys(a, dialogTheme, R.string.saipen_keys_names_add_title,
            R.string.saipen_keys_names_add_ok, 0, 0, true, "T", picked -> rename(a, dialogTheme, prefs, picked, renamed)));
        fillNames[0] = () -> {
            namesBox.removeAllViews();
            java.util.Map<String, String> own = names(prefs);
            for (Shortcut s : KeyNames.listed(FloatingKeys.buttons(prefs),
                    KeyGroups.parse(prefs.getString(KeyGroups.PREF, null)), own)) {
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight((int) (40 * dp));
                TextView keys = new TextView(a);
                keys.setText(buttonName(a, s));
                keys.setTextColor(textColor);
                keys.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                row.addView(keys, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                /* the artist's name, else SAI's in grey */
                String mine = KeyNames.of(own, s), name = FloatingKeys.nameOf(a, own, s);
                TextView shown = new TextView(a);
                shown.setText(name == null ? "" : name);
                shown.setTextColor(mine != null ? textColor : dimColor);
                shown.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                row.addView(shown);
                row.addView(renameLink(a, dp, dialogTheme, prefs, s, renamed));
                row.setOnClickListener(v -> rename(a, dialogTheme, prefs, s, renamed));
                namesBox.addView(row);
            }
        };
        fillNames[0].run();

        /* Exit SAI as a red button of its own: its eye, then its size and
         * look, grey while it is hidden */
        final Runnable[] exitGrey = new Runnable[1];
        final Eye exitEye = eye(a, dp, textColor, dimColor, a.getString(R.string.saipen_keys_exit_own),
            prefs.getBoolean(FloatingKeys.PREF_EXIT_OWN, FloatingKeys.EXIT_OWN_BY_DEFAULT), true, on -> {
                prefs.edit().putBoolean(FloatingKeys.PREF_EXIT_OWN, on).apply();
                exitGrey[0].run();
                changed.run();
            });
        addInfo(a, dp, dialogTheme, exitEye, R.string.saipen_keys_exit_info);
        body.addView(exitEye.row);
        /* its size */
        final RadioGroup exitSize = new RadioGroup(a);
        exitSize.setOrientation(RadioGroup.HORIZONTAL);
        int[] sizeText = {R.string.saipen_keys_exit_small, R.string.saipen_keys_exit_medium,
            R.string.saipen_keys_exit_large};
        int chosenSize = ExitButtonSize.of(prefs.getInt(FloatingKeys.PREF_EXIT_SIZE, ExitButtonSize.BY_DEFAULT));
        for (int i = 0; i < sizeText.length; i++) {
            final int size = i;
            RadioButton r = new RadioButton(a);
            r.setText(sizeText[i]);
            r.setTextColor(textColor);
            r.setId(View.generateViewId());
            r.setMinHeight((int) (40 * dp));
            r.setPadding(r.getPaddingLeft(), 0, (int) (16 * dp), 0);
            exitSize.addView(r);
            if (i == chosenSize) exitSize.check(r.getId());
            r.setOnCheckedChangeListener((b, on) -> {
                if (!on) return;
                prefs.edit().putInt(FloatingKeys.PREF_EXIT_SIZE, size).apply();
                changed.run();
            });
        }
        body.addView(exitSize);
        /* darker, towards black, and its own opacity or the keys' (ExitLook) */
        final LinearLayout exitLook = new LinearLayout(a);
        exitLook.setOrientation(LinearLayout.VERTICAL);
        exitLook.addView(note(a, R.string.saipen_keys_exit_dark));
        /* the slider, and at its end the red as it will be: shown, not told */
        LinearLayout darkRow = new LinearLayout(a);
        darkRow.setOrientation(LinearLayout.HORIZONTAL);
        darkRow.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.SeekBar dark = new android.widget.SeekBar(a);
        dark.setMax(ExitLook.MAX_DARK);
        dark.setProgress(ExitLook.dark(prefs.getInt(ExitLook.PREF_DARK, 0)));
        final View darkSwatch = new View(a);
        final GradientDrawable darkPaint = new GradientDrawable();
        darkPaint.setCornerRadius(8 * dp);
        darkPaint.setStroke(Math.max(1, (int) dp), dimColor);
        darkPaint.setColor(ExitLook.color(FloatingKeys.EXIT_RED, dark.getProgress(), 100));
        darkSwatch.setBackground(darkPaint);
        dark.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) {
                darkPaint.setColor(ExitLook.color(FloatingKeys.EXIT_RED, v, 100));
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) {
                prefs.edit().putInt(ExitLook.PREF_DARK, s.getProgress()).apply();
                changed.run();
            }
        });
        darkRow.addView(dark, new LinearLayout.LayoutParams(0, (int) (40 * dp), 1));
        LinearLayout.LayoutParams swatchLp = new LinearLayout.LayoutParams((int) (48 * dp), (int) (28 * dp));
        swatchLp.setMarginStart((int) (8 * dp));
        darkRow.addView(darkSwatch, swatchLp);
        exitLook.addView(darkRow);
        int savedOwn = prefs.getInt(ExitLook.PREF_OPACITY, ExitLook.SAME_AS_KEYS);
        final android.widget.SeekBar own = new android.widget.SeekBar(a);
        own.setMax(100 - ExitLook.MIN_OPACITY);
        own.setProgress(ExitLook.opacity(savedOwn, KeysOpacity.BY_DEFAULT) - ExitLook.MIN_OPACITY);
        own.setOnSeekBarChangeListener(saveOnRelease(v -> {
            prefs.edit().putInt(ExitLook.PREF_OPACITY, v + ExitLook.MIN_OPACITY).apply();
            changed.run();
        }));
        Switch same = new Switch(a);
        same.setText(R.string.saipen_keys_exit_same_opacity);
        same.setTextColor(textColor);
        same.setMinHeight((int) (44 * dp));
        same.setChecked(savedOwn == ExitLook.SAME_AS_KEYS);
        own.setVisibility(same.isChecked() ? View.GONE : View.VISIBLE);
        same.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            prefs.edit().putInt(ExitLook.PREF_OPACITY,
                on ? ExitLook.SAME_AS_KEYS : own.getProgress() + ExitLook.MIN_OPACITY).apply();
            own.setVisibility(on ? View.GONE : View.VISIBLE);
            changed.run();
        });
        exitLook.addView(same);
        exitLook.addView(own, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (40 * dp)));
        body.addView(exitLook);
        exitGrey[0] = () -> {
            float alpha = exitEye.shown ? 1f : DIM_ALPHA;
            exitSize.setAlpha(alpha);
            exitLook.setAlpha(alpha);
        };
        exitGrey[0].run();

        fill[0] = () -> {
            list.removeAllViews();
            List<Shortcut> now = FloatingKeys.buttons(prefs);
            for (int i = 0; i < now.size(); i++) {
                final int index = i;
                final Shortcut s = now.get(i);
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setMinimumHeight((int) (40 * dp));
                /* ≡: hold and drag to put the button elsewhere (RowDrag) */
                TextView handle = new TextView(a);
                handle.setText("≡");
                handle.setTextColor(dimColor);
                handle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
                handle.setGravity(Gravity.CENTER);
                handle.setContentDescription(a.getString(R.string.saipen_keys_drag_long));
                handle.setPadding(0, 0, (int) (10 * dp), 0);
                row.addView(handle, new LinearLayout.LayoutParams((int) (36 * dp), (int) (40 * dp)));
                if (now.size() > 1) handle.setOnTouchListener(new View.OnTouchListener() {
                    float startY;
                    int to = index;
                    @Override public boolean onTouch(View v, MotionEvent e) {
                        int step = row.getHeight();
                        switch (e.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                /* the page must not scroll while dragging */
                                row.getParent().requestDisallowInterceptTouchEvent(true);
                                startY = e.getRawY();
                                to = index;
                                row.setAlpha(0.8f);
                                row.setElevation(8 * dp);
                                row.setBackgroundColor(0x33808080);   /* lifted: a light grey under it */
                                return true;
                            case MotionEvent.ACTION_MOVE: {
                                float dy = e.getRawY() - startY;
                                row.setTranslationY(dy);
                                to = RowDrag.target(index, dy, step, list.getChildCount());
                                for (int j = 0; j < list.getChildCount(); j++)
                                    if (j != index) list.getChildAt(j).setTranslationY(RowDrag.shift(j, index, to, step));
                                return true;
                            }
                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL: {
                                row.getParent().requestDisallowInterceptTouchEvent(false);
                                for (int j = 0; j < list.getChildCount(); j++) list.getChildAt(j).setTranslationY(0);
                                row.setAlpha(1f);
                                row.setElevation(0);
                                row.setBackground(null);
                                if (e.getActionMasked() == MotionEvent.ACTION_UP && to != index) {
                                    List<Shortcut> l = FloatingKeys.buttons(prefs);
                                    RowDrag.move(l, index, to);
                                    save(prefs, l);
                                    /* after this touch is over: fill removes this row */
                                    list.post(() -> {
                                        fill[0].run();
                                        changed.run();
                                    });
                                }
                                return true;
                            }
                        }
                        return false;
                    }
                });
                TextView name = new TextView(a);
                name.setText(rowName(a, prefs, s, dimColor, buttonName(a, s)));
                name.setTextColor(textColor);
                name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                /* a tap on it names its keys (Shortcut names, below) */
                if (KeyNames.canBeNamed(s)) name.setOnClickListener(v -> rename(a, dialogTheme, prefs, s, renamed));
                /* ↑ ↓: the order on the panel, top to bottom */
                for (final int step : new int[]{-1, 1}) {
                    TextView move = link(a, dp, step < 0 ? R.string.saipen_keys_up : R.string.saipen_keys_down);
                    move.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
                    move.setPadding((int) (10 * dp), 0, (int) (10 * dp), 0);
                    move.setContentDescription(a.getString(step < 0 ? R.string.saipen_keys_up_long
                        : R.string.saipen_keys_down_long));
                    final int to = index + step;
                    if (to < 0 || to >= now.size()) {
                        move.setEnabled(false);
                        move.setAlpha(0.25f);
                    } else move.setOnClickListener(v -> {
                        List<Shortcut> l = FloatingKeys.buttons(prefs);
                        if (index < l.size() && to < l.size()) java.util.Collections.swap(l, index, to);
                        save(prefs, l);
                        fill[0].run();
                        changed.run();
                    });
                    row.addView(move);
                }
                /* once / held: a tap switches, unless it can only be held */
                TextView kind = link(a, dp, s.held ? R.string.saipen_keys_kind_held : R.string.saipen_keys_kind_once);
                if (s.special()) kind.setVisibility(View.INVISIBLE);   /* neither once nor held */
                else if (s.key == null) kind.setTextColor(dimColor);
                else kind.setOnClickListener(v -> {
                    List<Shortcut> l = FloatingKeys.buttons(prefs);
                    if (index < l.size()) l.set(index, new Shortcut(s.modifiers, s.key, !s.held));
                    save(prefs, l);
                    fill[0].run();
                    changed.run();
                });
                row.addView(kind);
                TextView remove = link(a, dp, R.string.saipen_keys_remove);
                remove.setOnClickListener(v -> {
                    List<Shortcut> l = FloatingKeys.buttons(prefs);
                    if (index < l.size()) l.remove(index);
                    save(prefs, l);
                    fill[0].run();
                    changed.run();
                });
                row.addView(remove);
                list.addView(row);
            }
            if (now.isEmpty()) list.addView(note(a, R.string.saipen_keys_none));
            boolean room = now.size() < Shortcut.MAX;
            add.setEnabled(room);
            add.setAlpha(room ? 1f : 0.4f);
            boolean hasExit = false;
            for (Shortcut s : now) hasExit |= s.exitSai;
            addExit.setVisibility(hasExit ? View.GONE : View.VISIBLE);
            addExit.setEnabled(room);
            addExit.setAlpha(room ? 1f : 0.4f);
            boolean hasKeyboard = false;
            for (Shortcut s : now) hasKeyboard |= s.keyboard;
            addKeyboard.setVisibility(hasKeyboard ? View.GONE : View.VISIBLE);
            addKeyboard.setEnabled(room);
            addKeyboard.setAlpha(room ? 1f : 0.4f);
            boolean hasTab = false;
            for (Shortcut s : now) hasTab |= s.sameKeys(TAB);
            addTab.setVisibility(hasTab ? View.GONE : View.VISIBLE);
            addTab.setEnabled(room);
            addTab.setAlpha(room ? 1f : 0.4f);
            boolean hasBringBack = false;
            for (Shortcut s : now) hasBringBack |= s.bringBack;
            addBringBack.setVisibility(hasBringBack ? View.GONE : View.VISIBLE);
            addBringBack.setEnabled(room);
            addBringBack.setAlpha(room ? 1f : 0.4f);
            boolean hasReference = false;
            for (Shortcut s : now) hasReference |= s.reference;
            addReference.setVisibility(hasReference ? View.GONE : View.VISIBLE);
            addReference.setEnabled(room);
            addReference.setAlpha(room ? 1f : 0.4f);
            if (fillNames[0] != null) fillNames[0].run();
        };
        fill[0].run();

        add.setOnClickListener(v -> askKeys(a, dialogTheme, R.string.saipen_keys_add_title, R.string.saipen_keys_add_ok,
                R.string.saipen_keys_kind_once_long, R.string.saipen_keys_kind_held_long, "T", s -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.sameKeys(s);
            if (!repeat && l.size() < Shortcut.MAX) l.add(s);
            save(prefs, l);
            fill[0].run();
            changed.run();
        }));
        addExit.setOnClickListener(v -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.exitSai;
            if (!repeat && l.size() < Shortcut.MAX) l.add(Shortcut.exitSai());
            save(prefs, l);
            fill[0].run();
            changed.run();
        });
        addKeyboard.setOnClickListener(v -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.keyboard;
            if (!repeat && l.size() < Shortcut.MAX) l.add(Shortcut.keyboard());
            save(prefs, l);
            fill[0].run();
            changed.run();
        });
        addBringBack.setOnClickListener(v -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.bringBack;
            if (!repeat && l.size() < Shortcut.MAX) l.add(Shortcut.bringBack());
            save(prefs, l);
            fill[0].run();
            changed.run();
        });
        addReference.setOnClickListener(v -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.reference;
            if (!repeat && l.size() < Shortcut.MAX) l.add(Shortcut.reference());
            save(prefs, l);
            fill[0].run();
            changed.run();
        });
        addTab.setOnClickListener(v -> {
            List<Shortcut> l = FloatingKeys.buttons(prefs);
            boolean repeat = false;
            for (Shortcut o : l) repeat |= o.sameKeys(TAB);
            if (!repeat && l.size() < Shortcut.MAX) l.add(TAB);
            save(prefs, l);
            fill[0].run();
            changed.run();
        });
        reset.setOnClickListener(v -> {
            prefs.edit().remove(FloatingKeys.PREF_BUTTONS).apply();
            fill[0].run();
            changed.run();
        });

        /* how big the keys are, the dot's buttons and the groups (KeysSize) */
        body.addView(note(a, R.string.saipen_keys_size_note));
        final RadioGroup keysSize = new RadioGroup(a);
        keysSize.setOrientation(RadioGroup.HORIZONTAL);
        int[] keysSizeText = {R.string.saipen_keys_exit_small, R.string.saipen_keys_exit_medium,
            R.string.saipen_keys_exit_large};
        int chosenKeysSize = KeysSize.of(prefs.getInt(KeysSize.PREF, KeysSize.BY_DEFAULT));
        for (int i = 0; i < keysSizeText.length; i++) {
            final int size = i;
            RadioButton r = new RadioButton(a);
            r.setText(keysSizeText[i]);
            r.setTextColor(textColor);
            r.setId(View.generateViewId());
            r.setMinHeight((int) (40 * dp));
            r.setPadding(r.getPaddingLeft(), 0, (int) (16 * dp), 0);
            keysSize.addView(r);
            if (i == chosenKeysSize) keysSize.check(r.getId());
            r.setOnCheckedChangeListener((b, on) -> {
                if (!on) return;
                prefs.edit().putInt(KeysSize.PREF, size).apply();
                changed.run();
            });
        }
        body.addView(keysSize);

        /* the colour */
        body.addView(note(a, R.string.saipen_keys_color_note));
        final LinearLayout swatches = new LinearLayout(a);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(swatches);
        final Runnable[] paint = new Runnable[1];
        paint[0] = () -> {
            int chosen = FloatingKeys.colorIndex(prefs);
            for (int i = 0; i < swatches.getChildCount(); i++) {
                GradientDrawable d = new GradientDrawable();
                d.setShape(GradientDrawable.OVAL);
                d.setColor(FloatingKeys.COLORS_LIT[i]);
                if (i == chosen) d.setStroke((int) (3 * dp), textColor);
                swatches.getChildAt(i).setBackground(d);
            }
        };
        for (int i = 0; i < FloatingKeys.COLORS_LIT.length; i++) {
            final int index = i;
            View s = new View(a);
            s.setOnClickListener(v -> {
                prefs.edit().putInt(FloatingKeys.PREF_COLOR, index).apply();
                paint[0].run();
                changed.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp));
            lp.setMargins(0, (int) (6 * dp), (int) (12 * dp), (int) (6 * dp));
            swatches.addView(s, lp);
        }
        paint[0].run();

        /* how solid: the panel and the red Exit SAI together */
        body.addView(note(a, R.string.saipen_keys_opacity_note));
        body.addView(percentSlider(a, dp, textColor, KeysOpacity.MIN,
            KeysOpacity.of(prefs.getInt(KeysOpacity.PREF, KeysOpacity.BY_DEFAULT)), v -> {
                prefs.edit().putInt(KeysOpacity.PREF, v).apply();
                changed.run();
            }));
    }

    /** Tab alone, pressed once: SAI's show / hide all panels. */
    static final Shortcut TAB = new Shortcut(0, "Tab", false);

    interface OnButton { void picked(Shortcut s); }

    /** "Three fingers held still shows or hides them. Change this under
     *  Gestures." — the gestures as set now. */
    static String gesturesLine(Activity a, SharedPreferences prefs) {
        List<Gestures.Input> l = Gestures.inputsDoing(Gestures.actions(prefs.getAll()), Gestures.Type.ON_SCREEN_KEYS);
        if (l.isEmpty()) return a.getString(R.string.saipen_keys_by_no_gesture);
        List<String> names = new ArrayList<>();
        for (Gestures.Input in : l) names.add(a.getString(GesturesSettings.inputName(in)));
        String joined = names.size() == 1 ? names.get(0)
            : a.getString(R.string.saipen_keys_by_gesture_or,
                String.join(", ", names.subList(0, names.size() - 1)), names.get(names.size() - 1));
        return a.getString(R.string.saipen_keys_by_gesture, joined);
    }

    /**
     * A slider from `min` to 100 percent with the percent beside it, which
     * follows the finger; `save` gets the percent once the finger lets go.
     */
    private static LinearLayout percentSlider(Activity a, float dp, int textColor, int min, int now,
                                              java.util.function.IntConsumer save) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.SeekBar bar = new android.widget.SeekBar(a);
        bar.setMax(100 - min);
        bar.setProgress(now - min);
        final TextView shown = new TextView(a);
        shown.setTextColor(textColor);
        shown.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        shown.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        shown.setText(now + "%");
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) {
                shown.setText((v + min) + "%");
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { save.accept(s.getProgress() + min); }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, (int) (40 * dp), 1));
        row.addView(shown, new LinearLayout.LayoutParams((int) (56 * dp), ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** A slider that saves once the finger lets go, not on every step. */
    private static android.widget.SeekBar.OnSeekBarChangeListener saveOnRelease(java.util.function.IntConsumer save) {
        return new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) {}
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { save.accept(s.getProgress()); }
        };
    }

    /**
     * Ctrl, Alt, Shift, a key (or none) and once / held: a new button, or a
     * gesture's key (GesturesSettings). onceText, heldText: the two choices'
     * texts, or 0 for none (always once, and a key is needed then).
     */
    static void askKeys(Activity activity, int dialogTheme, int title, int ok, int onceText, int heldText,
                        String firstKey, OnButton picked) {
        askKeys(activity, dialogTheme, title, ok, onceText, heldText, false, firstKey, picked);
    }

    /**
     * As above; modsAlone: Ctrl, Alt or Shift alone is fine without the held
     * choice too, for an input that holds its keys as long as it is held
     * anyway (a controller's button, ControllerButtons). Without it the
     * dialog dropped "none, only Ctrl / Alt / Shift" without a word, and a
     * button could not be Shift alone (8BitDo Micro, 2026-12-05).
     */
    static void askKeys(Activity activity, int dialogTheme, int title, int ok, int onceText, int heldText,
                        boolean modsAlone, String firstKey, OnButton picked) {
        /* the dialog is light whatever the screen's theme: its views made
         * with the dark screen's context had white text on the white dialog
         * (0.4.28, 0.4.29). Made in the dialog's own theme, they match it. */
        android.content.Context a = new android.view.ContextThemeWrapper(activity, dialogTheme);
        float dp = a.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * dp);
        box.setPadding(pad, (int) (8 * dp), pad, 0);

        LinearLayout mods = new LinearLayout(a);
        mods.setOrientation(LinearLayout.HORIZONTAL);
        CheckBox ctrl = new CheckBox(a), alt = new CheckBox(a), shift = new CheckBox(a);
        ctrl.setText("Ctrl");
        alt.setText("Alt");
        shift.setText("Shift");
        ctrl.setChecked(true);
        for (CheckBox c : new CheckBox[]{ctrl, alt, shift}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (12 * dp));
            mods.addView(c, lp);
        }
        box.addView(mods);

        /* the key list is a spinner, which looked like a note: named */
        TextView keyLabel = new TextView(a);
        keyLabel.setText(R.string.saipen_keys_key_label);
        keyLabel.setPadding(0, (int) (8 * dp), 0, 0);
        box.addView(keyLabel);

        final String none = a.getString(R.string.saipen_keys_no_key);
        List<String> choices = new ArrayList<>();
        choices.add(none);
        choices.addAll(Shortcut.KEYS);
        Spinner key = new Spinner(a);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        key.setAdapter(adapter);
        key.setSelection(Math.max(0, choices.indexOf(firstKey)));
        box.addView(key);

        final boolean canHold = onceText != 0 && heldText != 0;
        RadioGroup kind = new RadioGroup(a);
        RadioButton once = new RadioButton(a), held = new RadioButton(a);
        if (canHold) {
            once.setText(onceText);
            held.setText(heldText);
            once.setId(View.generateViewId());
            held.setId(View.generateViewId());
            kind.addView(once);
            kind.addView(held);
            kind.check(once.getId());
            box.addView(kind);
        }

        new AlertDialog.Builder(activity, dialogTheme)
            .setTitle(title)
            .setView(box)
            .setPositiveButton(ok, (d, w) -> {
                int m = (ctrl.isChecked() ? Shortcut.CTRL : 0) | (alt.isChecked() ? Shortcut.ALT : 0)
                    | (shift.isChecked() ? Shortcut.SHIFT : 0);
                String k = (String) key.getSelectedItem();
                if (none.equals(k)) k = null;
                if (k == null && m == 0) return;   /* nothing to press */
                /* a modifier alone is always held (Shortcut): with no
                 * held choice offered, a key is needed */
                if (k == null && !canHold && !modsAlone) return;
                picked.picked(new Shortcut(m, k, canHold && held.isChecked()));
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** The name a button goes by in the settings. */
    private static String buttonName(Activity a, Shortcut s) {
        return s.exitSai ? a.getString(R.string.saipen_keys_exit)
            : s.keyboard ? a.getString(R.string.saipen_keys_keyboard_long)
            : s.bringBack ? a.getString(R.string.saipen_keys_bring_back_long)
            : s.reference ? a.getString(R.string.saipen_keys_reference_long) : s.label();
    }

    /** The symbols under a name, to tap in: undo, redo, cut, copy, paste,
     *  select all, deselect, transform, size, hue, flip, Enter, Tab, OK, zoom
     *  in and out, turn, delete, panels and two marks. */
    static final String[] NAME_SYMBOLS = {"↶", "↷", "✂", "⧉", "⎘", "⬚", "✕", "✥", "⤢", "◐", "⇄", "↵", "⇥",
        "✓", "⊕", "⊖", "↺", "↻", "⌫", "☰", "★", "●"};

    /** What the buttons show over SAI: KeyLabels.KEYS, NAMES or BOTH. */
    private static int labels(SharedPreferences prefs) {
        return KeyLabels.of(prefs.getInt(KeyLabels.PREF, KeyLabels.BY_DEFAULT));
    }

    /** The artist's names for keys (KeyNames). */
    private static java.util.Map<String, String> names(SharedPreferences prefs) {
        return KeyNames.parse(prefs.getString(KeyNames.PREF, null));
    }

    /** A button's row text: `first`, then its name in grey when its keys have
     *  one of the artist's, or SAI's when the buttons show names. */
    private static CharSequence rowName(Activity a, SharedPreferences prefs, Shortcut s, int dimColor, String first) {
        java.util.Map<String, String> names = names(prefs);
        String name = KeyNames.of(names, s) != null || labels(prefs) != KeyLabels.KEYS
            ? FloatingKeys.nameOf(a, names, s) : null;
        if (name == null) return first;
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(first).append("   ");
        int start = b.length();
        b.append(name);
        b.setSpan(new android.text.style.ForegroundColorSpan(dimColor), start, b.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    /** ✎ for button `s`: asks the name of its keys (askName), saves it for
     *  every button with them and runs `named`; invisible for the ⌨, which
     *  keeps its place in the row. */
    private static TextView renameLink(Activity a, float dp, int dialogTheme, SharedPreferences prefs, Shortcut s,
                                       Runnable named) {
        TextView t = link(a, dp, R.string.saipen_keys_rename);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        t.setPadding((int) (10 * dp), 0, (int) (10 * dp), 0);
        t.setContentDescription(a.getString(R.string.saipen_keys_rename_long));
        if (!KeyNames.canBeNamed(s)) t.setVisibility(View.INVISIBLE);
        else t.setOnClickListener(v -> rename(a, dialogTheme, prefs, s, named));
        return t;
    }

    /** Asks the name of `s`'s keys (askName), saves it for every button with
     *  them, then runs `named`. Not for the ⌨. */
    private static void rename(Activity a, int dialogTheme, SharedPreferences prefs, Shortcut s, Runnable named) {
        if (!KeyNames.canBeNamed(s)) return;
        askName(a, dialogTheme, s, labels(prefs), KeyNames.of(names(prefs), s), name -> {
            prefs.edit().putString(KeyNames.PREF, KeyNames.join(KeyNames.with(names(prefs), s, name))).apply();
            named.run();
        });
    }

    /**
     * The name of button `s`'s keys, `now` until changed: one line, up to
     * KeyNames.MAX_NAME, for every button with these keys, in every group.
     * Empty: none, the buttons go back to SAI's name for the keys (the hint)
     * or to the keys. With the keys shown on the buttons, a line says how to
     * see the name over SAI.
     */
    private static void askName(Activity activity, int dialogTheme, Shortcut s, int labels, String now,
                                java.util.function.Consumer<String> named) {
        /* views in the dialog's own theme (askKeys: white on white otherwise) */
        android.content.Context a = new android.view.ContextThemeWrapper(activity, dialogTheme);
        float dp = a.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * dp);
        box.setPadding(pad, (int) (8 * dp), pad, 0);
        final EditText edit = new EditText(a);
        edit.setSingleLine(true);
        edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(KeyNames.MAX_NAME)});
        edit.setText(now == null ? "" : now);
        edit.setSelection(edit.length());
        KeyLabels.Meaning m = KeyLabels.meaning(s);
        edit.setHint(m != null ? activity.getString(FloatingKeys.meaningText(m)) : FloatingKeys.keysText(activity, s));
        box.addView(edit);
        /* symbols to tap in, for narrow buttons (the owner, 2026-12-06):
         * each one in the tablet's own fonts, checked on the Tab S6 Lite */
        android.widget.HorizontalScrollView symbolsScroll = new android.widget.HorizontalScrollView(a);
        symbolsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout symbols = new LinearLayout(a);
        symbols.setOrientation(LinearLayout.HORIZONTAL);
        symbolsScroll.addView(symbols);
        int chipGrey = Color.argb(0x66, 0x80, 0x80, 0x80);
        for (String sym : NAME_SYMBOLS) {
            TextView chip = new TextView(a);
            chip.setText(sym);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            chip.setGravity(Gravity.CENTER);
            GradientDrawable frame = new GradientDrawable();
            frame.setCornerRadius(8 * dp);
            frame.setStroke(Math.max(1, (int) dp), chipGrey);
            chip.setBackground(frame);
            chip.setOnClickListener(v -> {
                /* in at the cursor, in place of what is selected */
                int from = Math.max(0, Math.min(edit.getSelectionStart(), edit.getSelectionEnd()));
                int to = Math.max(0, Math.max(edit.getSelectionStart(), edit.getSelectionEnd()));
                edit.getText().replace(from, to, sym);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (40 * dp), (int) (40 * dp));
            lp.setMargins(0, (int) (6 * dp), (int) (6 * dp), 0);
            symbols.addView(chip, lp);
        }
        box.addView(symbolsScroll);
        /* one name for the keys: say so, so it is no surprise in a group
         * (Exit SAI and Bring SAI back are on the dot's buttons only) */
        if (!s.exitSai && !s.bringBack) {
            TextView everywhere = new TextView(a);
            everywhere.setText(activity.getString(R.string.saipen_keys_rename_everywhere, buttonName(activity, s)));
            everywhere.setPadding(0, (int) (8 * dp), 0, 0);
            box.addView(everywhere);
        }
        if (labels == KeyLabels.KEYS && !s.exitSai && !s.bringBack) {
            TextView keysShown = new TextView(a);
            keysShown.setText(activity.getString(R.string.saipen_keys_rename_keys_shown,
                activity.getString(R.string.saipen_keys_meaning_undo), activity.getString(R.string.saipen_keys_labels_both)));
            keysShown.setPadding(0, (int) (8 * dp), 0, 0);
            box.addView(keysShown);
        }
        AlertDialog d = new AlertDialog.Builder(activity, dialogTheme)
            .setTitle(activity.getString(R.string.saipen_keys_rename_title, buttonName(activity, s)))
            .setView(box)
            .setPositiveButton(android.R.string.ok, (di, w) -> named.accept(edit.getText().toString()))
            .setNegativeButton(android.R.string.cancel, null)
            .create();
        if (d.getWindow() != null)
            d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        d.show();
        edit.requestFocus();
    }

    /** `s` at the end of `l`, unless it is there already or `l` is full. */
    private static void addOnce(List<Shortcut> l, Shortcut s) {
        if (s == null || l.size() >= KeyGroups.MAX_IN_GROUP) return;
        for (Shortcut o : l) if (o.sameKeys(s)) return;
        l.add(s);
    }

    /** Changes group `group`'s buttons with `how` and saves them. */
    private static void editGroup(SharedPreferences prefs, int group,
                                  java.util.function.Consumer<List<Shortcut>> how,
                                  Runnable fill, Runnable changed) {
        List<KeyGroups.Group> groups = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
        if (group >= groups.size()) return;
        how.accept(groups.get(group).buttons);
        prefs.edit().putString(KeyGroups.PREF, KeyGroups.join(groups)).apply();
        fill.run();
        changed.run();
    }

    /** Group `group` from a row to a column, or back. */
    private static void editGroupShape(SharedPreferences prefs, int group, Runnable fill, Runnable changed) {
        List<KeyGroups.Group> groups = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
        if (group >= groups.size()) return;
        groups.get(group).column = !groups.get(group).column;
        prefs.edit().putString(KeyGroups.PREF, KeyGroups.join(groups)).apply();
        fill.run();
        changed.run();
    }

    /** A link that adds these buttons to group `group` at once. */
    private static void addQuick(Activity a, float dp, LinearLayout into, int text, SharedPreferences prefs,
                                 int group, Runnable[] fill, Runnable changed, Shortcut... add) {
        TextView t = link(a, dp, text);
        t.setOnClickListener(v -> editGroup(prefs, group, l -> {
            for (Shortcut s : add) addOnce(l, s);
        }, fill[0], changed));
        into.addView(t);
    }

    /** How see-through the settings of a thing hidden over SAI are: grey, and still to be changed. */
    private static final float DIM_ALPHA = 0.45f;

    /**
     * The eye at the end of a row (Lucide's eye and eye-off, LICENSES.txt),
     * the same for each thing that floats over SAI: the on-screen keys, Exit
     * SAI, the ⌨ and each group of keys. Blue while it is shown, grey and
     * crossed out while it is hidden, the row's text grey too. No words: the
     * eye says it (the owner, 2026-11-28).
     */
    static final class Eye {
        LinearLayout row;
        TextView label;
        android.widget.ImageView icon;
        boolean shown;
        int blue, grey, text;
        String showIt, hideIt;

        void paint() {
            icon.setImageResource(shown ? R.drawable.ic_saipen_eye : R.drawable.ic_saipen_eye_off);
            icon.setColorFilter(shown ? blue : grey);
            icon.setContentDescription(shown ? hideIt : showIt);
            label.setTextColor(shown ? text : grey);
        }
    }

    /** A row: `text`, then the eye. A tap on the eye flips it, a tap anywhere
     *  on the row too when `wholeRow`; `flipped` gets whether it is shown now. */
    private static Eye eye(Activity a, float dp, int textColor, int dimColor, CharSequence text, boolean shown,
                           boolean wholeRow, java.util.function.Consumer<Boolean> flipped) {
        final Eye e = new Eye();
        e.shown = shown;
        /* the blue of the app's switches */
        e.blue = attrColor(a, android.R.attr.colorAccent, Color.rgb(0x42, 0xA5, 0xF5));
        e.grey = dimColor;
        e.text = textColor;
        e.showIt = a.getString(R.string.saipen_keys_eye_show);
        e.hideIt = a.getString(R.string.saipen_keys_eye_hide);
        e.row = new LinearLayout(a);
        e.row.setOrientation(LinearLayout.HORIZONTAL);
        e.row.setGravity(Gravity.CENTER_VERTICAL);
        e.row.setMinimumHeight((int) (44 * dp));
        e.label = new TextView(a);
        e.label.setText(text);
        e.label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.row.addView(e.label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        e.icon = new android.widget.ImageView(a);
        int pad = (int) (10 * dp);
        e.icon.setPadding(pad, pad, pad, pad);
        e.icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        TypedValue ripple = new TypedValue();
        if (a.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true))
            e.icon.setBackgroundResource(ripple.resourceId);
        e.row.addView(e.icon, new LinearLayout.LayoutParams((int) (44 * dp), (int) (44 * dp)));
        View.OnClickListener flip = v -> {
            e.shown = !e.shown;
            e.paint();
            flipped.accept(e.shown);
        };
        e.icon.setOnClickListener(flip);
        if (wholeRow) e.row.setOnClickListener(flip);
        e.paint();
        return e;
    }

    /**
     * ⓘ: the longer words about a row in a small window of their own, so the
     * settings read as short names (owner, 2026-11-30: too much text, unclear).
     */
    private static TextView info(Activity a, float dp, int dialogTheme, int title, int text) {
        TextView t = new TextView(a);
        t.setText("ⓘ");
        t.setContentDescription(a.getString(R.string.saipen_keys_info));
        t.setTextColor(FloatingKeys.COLORS_LIT[0]);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        t.setGravity(Gravity.CENTER);
        TypedValue ripple = new TypedValue();
        if (a.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true))
            t.setBackgroundResource(ripple.resourceId);
        t.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setTitle(title).setMessage(text).setPositiveButton(android.R.string.ok, null).show());
        return t;
    }

    /** `v` with its ⓘ after it, in one row. */
    private static LinearLayout withInfo(Activity a, float dp, int dialogTheme, View v, int title, int text) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(info(a, dp, dialogTheme, title, text), new LinearLayout.LayoutParams((int) (44 * dp), (int) (44 * dp)));
        return row;
    }

    /** The eye's row with its ⓘ just before the eye; the label is the window's title. */
    private static void addInfo(Activity a, float dp, int dialogTheme, Eye e, int text) {
        TextView t = info(a, dp, dialogTheme, 0, text);
        final CharSequence title = e.label.getText();
        t.setOnClickListener(v -> new AlertDialog.Builder(a, dialogTheme)
            .setTitle(title).setMessage(text).setPositiveButton(android.R.string.ok, null).show());
        e.row.addView(t, e.row.indexOfChild(e.icon), new LinearLayout.LayoutParams((int) (44 * dp), (int) (44 * dp)));
    }

    /** A small title over a part of the settings. */
    private static TextView heading(Activity a, int textColor, int text) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextColor(textColor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(0, (int) (16 * a.getResources().getDisplayMetrics().density), 0, 0);
        return t;
    }

    private static void save(SharedPreferences prefs, List<Shortcut> l) {
        prefs.edit().putString(FloatingKeys.PREF_BUTTONS, Shortcut.joinList(l)).apply();
    }

    private static TextView note(Activity a, int text) {
        return note(a, a.getString(text));
    }

    private static TextView note(Activity a, String text) {
        TextView t = new TextView(a, null, 0, R.style.SaiPenNote);
        t.setText(text);
        return t;
    }

    private static TextView link(Activity a, float dp, int text) {
        TextView t = new TextView(a, null, 0, R.style.SaiPenNote);
        t.setText(text);
        t.setTextColor(FloatingKeys.COLORS_LIT[0]);
        t.setMinHeight((int) (40 * dp));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding((int) (4 * dp), 0, (int) (16 * dp), 0);
        return t;
    }

    private static int attrColor(Activity a, int attr, int fallback) {
        TypedValue v = new TypedValue();
        if (!a.getTheme().resolveAttribute(attr, v, true)) return fallback;
        if (v.resourceId != 0) return a.getResources().getColor(v.resourceId, a.getTheme());
        return v.data;
    }
}

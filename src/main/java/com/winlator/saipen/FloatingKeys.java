package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.winhandler.SaiPenRequests;
import com.winlator.xserver.XKeycode;
import com.winlator.xserver.XServer;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Keys on the screen, for SAI without a keyboard.
 *
 * A small dot floats over SAI. Drag it anywhere; tap it and it opens into
 * the buttons each person picked on SAI Pen's screen (FloatingKeysSettings,
 * Shortcut), up to Shortcut.MAX (14), of two kinds:
 * - pressed once per tap: Ctrl+Z, Ctrl+T…;
 * - held: a tap keeps the keys down (the button lit) for the pen until the
 *   next tap, or they stay down while a finger is on the button
 *   (ModifierKeys). Ctrl held moves a perspective ruler's handles.
 * An Exit SAI button may be among them (Shortcut.EXIT_SAI), and, if the
 * artist switches it on (PREF_EXIT_OWN), a big red one of its own, floating
 * apart from the dot (top right at first, dragged like the dot, hidden and
 * shown with it). Either one: two taps (ExitTaps) close SAI the way its red
 * cross does (SaiPenRequests.closeSai).
 * A Keyboard button (Shortcut.KEYBOARD) shows or hides SAI Pen's own
 * keyboard (PadKeyboard), lit while it is shown.
 * Open, the grip on the left drags the buttons, ⚙ opens their settings over
 * SAI (GesturesOverlay, On-screen keys tab) and × in the top corner closes
 * them back into the dot; a key still down keeps the dot lit. A long press
 * on the dot hides it; any gesture set to the keys shows or hides them
 * (Gestures.Type.ON_SCREEN_KEYS), three fingers held still at first.
 * Changed in their settings over SAI, they are built again at once (attach).
 *
 * Why not another tap: two fingers are the right click, three the keyboard,
 * four the menu. Why not Winlator's own on-screen controls
 * (InputControlsView): every touch, the pen's too, then goes through that
 * view first, and its two-finger moves reach the canvas once per finger, so
 * scroll and zoom would run double.
 *
 * The buttons sit beside the canvas, not over it: touches outside them reach
 * the canvas as before.
 */
public final class FloatingKeys {
    /** Show the dot when SAI starts. */
    public static final String PREF_ON = "saipen_keys_on";
    public static final boolean ON_BY_DEFAULT = true;
    /** The buttons, one per line (Shortcut.joinList). */
    public static final String PREF_BUTTONS = "saipen_keys_buttons";
    /** An index into COLORS_BACK / COLORS_LIT. */
    public static final String PREF_COLOR = "saipen_keys_color";
    /* Three fingers held still showing or hiding the dot was a switch here
     * until 0.5.2 ("saipen_keys_gesture"); it is a gesture now
     * (Gestures.Input.THREE_HOLD, Gestures.OLD_KEYS_HOLD_PREF). */

    /** Exit SAI as a red button of its own, apart from the dot. */
    public static final String PREF_EXIT_OWN = "saipen_keys_exit_own";
    public static final boolean EXIT_OWN_BY_DEFAULT = false;
    /** Its size: an ExitButtonSize index. */
    public static final String PREF_EXIT_SIZE = "saipen_keys_exit_size";
    /** SAI Pen's keyboard (⌨) as a button of its own, apart from the dot:
     *  one tap shows or hides the keyboard, without opening the keys. */
    public static final String PREF_KBD_OWN = "saipen_keys_kbd_own";
    public static final boolean KBD_OWN_BY_DEFAULT = false;
    /** The dot and its row hidden over SAI, its buttons kept, while the ⌨,
     *  the ⚙ and Exit SAI of their own and the groups still float (owner,
     *  2026-11-30: no way to hide only the keys and keep the rest). */
    public static final String PREF_MAIN_HIDDEN = "saipen_keys_main_hidden";
    /** SAI Pen's settings over SAI (⚙) as a button of its own: one tap opens
     *  them, so they are there with the dot hidden. */
    public static final String PREF_SET_OWN = "saipen_keys_set_own";
    public static final boolean SET_OWN_BY_DEFAULT = false;
    /** Its width in dp, a slider from KBD_MIN_WIDTH to KBD_MAX_WIDTH; it is
     *  always KBD_HEIGHT tall. 44 (square) was a little small (owner, 2026-11-28). */
    public static final String PREF_KBD_WIDTH = "saipen_keys_kbd_width";
    public static final int KBD_MIN_WIDTH = 44, KBD_MAX_WIDTH = 200, KBD_WIDTH_BY_DEFAULT = 88;
    static final int KBD_HEIGHT = 48;

    /** The saved width, inside the slider's range. */
    public static int keyboardWidth(SharedPreferences prefs) {
        int w = prefs.getInt(PREF_KBD_WIDTH, KBD_WIDTH_BY_DEFAULT);
        return Math.max(KBD_MIN_WIDTH, Math.min(KBD_MAX_WIDTH, w));
    }

    private static final String PREF_X = "saipen_keys_x", PREF_Y = "saipen_keys_y";
    private static final String PREF_EXIT_X = "saipen_keys_exit_x", PREF_EXIT_Y = "saipen_keys_exit_y";
    private static final String PREF_KBD_X = "saipen_keys_kbd_x", PREF_KBD_Y = "saipen_keys_kbd_y";
    private static final String PREF_SET_X = "saipen_keys_set_x", PREF_SET_Y = "saipen_keys_set_y";
    /* where the ⚙ of its own is the first time: the right edge, under the ⌨ */
    private static final float DEFAULT_SET_X = 1f, DEFAULT_SET_Y = 0.75f;
    /* where the ⌨ of its own is the first time: the right edge, under the dot */
    private static final float DEFAULT_KBD_X = 1f, DEFAULT_KBD_Y = 0.6f;
    /* where the red Exit SAI is the first time: top right, under SAI's own
     * title bar and menu */
    private static final float DEFAULT_EXIT_X = 1f, DEFAULT_EXIT_Y = 0.1f;
    /* SAI's own close button: #A00040 behind a white cross (from a tablet screenshot, 2026-11-26) */
    /* as see-through as the keys' panel: both follow KeysOpacity; the cross stays solid */
    static final int EXIT_RED = Color.rgb(0xA0, 0x00, 0x40);
    private static final int EXIT_RED_ASKING = Color.rgb(0xD8, 0x1B, 0x60);
    /* where the dot is the first time: the right edge, a third down */
    private static final float DEFAULT_X = 1f, DEFAULT_Y = 0.35f;
    /* a press on the dot this long, without moving, hides it */
    private static final long HIDE_MS = 700;

    /** The colours to choose from: the buttons' background (a little
     *  see-through) and a button that is down. The first, lilac, is the one
     *  before anyone chooses. */
    public static final int[] COLORS_BACK = {
        Color.argb(0xD8, 0x3D, 0x2C, 0x5A),   /* lilac */
        Color.argb(0xD8, 0x2A, 0x2A, 0x2A),   /* graphite */
        Color.argb(0xD8, 0x1C, 0x3A, 0x37),   /* teal */
        Color.argb(0xD8, 0x4A, 0x22, 0x33),   /* rose */
        Color.argb(0xD8, 0x4A, 0x33, 0x14),   /* amber */
        Color.argb(0xD8, 0x1A, 0x33, 0x50),   /* sky */
    };
    public static final int[] COLORS_LIT = {
        Color.rgb(0xB3, 0x9D, 0xDB),
        Color.rgb(0x9E, 0x9E, 0x9E),
        Color.rgb(0x4D, 0xB6, 0xAC),
        Color.rgb(0xF0, 0x62, 0x92),
        Color.rgb(0xFF, 0xB7, 0x4D),
        Color.rgb(0x64, 0xB5, 0xF6),
    };
    private static final int TEXT = Color.rgb(0xF5, 0xF4, 0xFD);
    private static final int TEXT_DIM = Color.argb(0x99, 0xF5, 0xF4, 0xFD);
    private static final float TEXT_SP = 14;

    private FloatingKeys() {}

    public static int colorIndex(SharedPreferences prefs) {
        int i = prefs.getInt(PREF_COLOR, 0);
        return i >= 0 && i < COLORS_BACK.length ? i : 0;
    }

    public static List<Shortcut> buttons(SharedPreferences prefs) {
        return Shortcut.buttonsOf(prefs.getString(PREF_BUTTONS, null));
    }

    /* shows or hides the keys over SAI now; null when there are none */
    private static Runnable toggle;

    /** Shows the on-screen keys if they are hidden, else hides them (a
     *  gesture's ON_SCREEN_KEYS). Nothing if SAI has none. */
    public static void toggle() {
        if (toggle != null) toggle.run();
    }

    /* hides the keys while SAI closes, and brings them back if SAI does not
     * close after all (SaiSession's closing cover); null when there are none */
    private static Runnable hideClosing, showClosing;
    /* no key held down any more, the buttons closed into the dot */
    private static Runnable letGo;
    private static boolean hiddenForClosing;

    /** SAI is closing (its window went): the keys go at once, so none is
     *  left on the screen on the way out. */
    public static void hideForClosing() {
        if (hideClosing != null) hideClosing.run();
    }

    /** SAI is asked to close from the side menu: no key left down under its question. */
    static void letGo() {
        if (letGo != null) letGo.run();
    }

    /** SAI did not close after all: the keys back as they were. */
    public static void showAfterClosing() {
        if (showClosing != null) showClosing.run();
    }

    /* what show() put over SAI, to take it away before building again */
    private static Runnable teardown;
    /* how the keys were when they were taken away: open or the dot, and
     * where, so the new ones come back the same (the owner, 2026-11-28:
     * changing the colour over SAI closed them into the dot) */
    private static boolean lastOpen;
    private static float lastX = -1, lastY = -1;
    /* kept: SharedPreferences holds its listeners weakly */
    private static SharedPreferences.OnSharedPreferenceChangeListener rebuild;
    /* the keyboard button's light, when PadKeyboard shows or hides */
    private static Runnable repaint;

    /** Repaints the buttons (the keyboard button follows PadKeyboard). */
    static void repaint() {
        if (repaint != null) repaint.run();
    }

    /**
     * Once per SAI session, when SAI is up (StartupCover): the keys as set,
     * and built again whenever their settings change, so a change over SAI
     * (GesturesOverlay) shows at once. Where they were dragged to is no
     * change of settings.
     */
    public static void attach(Activity activity, FrameLayout root, XServer xServer) {
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        final Handler ui = new Handler(Looper.getMainLooper());
        final Runnable again = () -> {
            boolean restore = teardown != null;
            if (teardown != null) teardown.run();
            teardown = null;
            /* being set up: shown, whether they were shown or not; open if
             * they were open, where they were */
            show(activity, root, xServer, true, restore);
        };
        rebuild = (p, key) -> {
            if (key == null) return;
            boolean keys = key.startsWith("saipen_keys_") && !key.equals(PREF_X) && !key.equals(PREF_Y)
                && !key.equals(PREF_EXIT_X) && !key.equals(PREF_EXIT_Y)
                && !key.equals(PREF_KBD_X) && !key.equals(PREF_KBD_Y)
                && !key.equals(PREF_SET_X) && !key.equals(PREF_SET_Y) && !KeyGroups.isPosition(key)
                /* about the next start only: nothing changes over SAI now */
                && !key.equals(PREF_ON)
                && !key.equals(Gestures.OLD_KEYS_HOLD_PREF);
            if (!keys && !key.equals(KeysOpacity.PREF) && !key.equals(ExitLook.PREF_DARK)
                && !key.equals(ExitLook.PREF_OPACITY)) return;
            /* a few changes at once (a reset): built once */
            ui.removeCallbacks(again);
            ui.postDelayed(again, 100);
        };
        prefs.registerOnSharedPreferenceChangeListener(rebuild);
        show(activity, root, xServer, prefs.getBoolean(PREF_ON, ON_BY_DEFAULT), false);
    }

    /** The keys over SAI; `onAtStart`: shown now, else hidden until a gesture. */
    @SuppressLint("ClickableViewAccessibility")
    private static void show(Activity activity, FrameLayout root, XServer xServer, boolean onAtStart,
                             boolean restore) {
        final float dp = activity.getResources().getDisplayMetrics().density;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        final List<Shortcut> buttons = buttons(prefs);
        /* a finger or pen gesture may show them (Gestures): three fingers
         * held still, at first */
        final boolean byGesture = Gestures.usesOnScreenKeys(Gestures.actions(prefs.getAll()));
        final boolean ownExit = prefs.getBoolean(PREF_EXIT_OWN, EXIT_OWN_BY_DEFAULT);
        final boolean ownKbd = prefs.getBoolean(PREF_KBD_OWN, KBD_OWN_BY_DEFAULT);
        final boolean ownSet = prefs.getBoolean(PREF_SET_OWN, SET_OWN_BY_DEFAULT);
        /* the dot and its row hidden with their eye: their buttons kept */
        final boolean mainShown = !buttons.isEmpty() && !prefs.getBoolean(PREF_MAIN_HIDDEN, false);
        /* groups of keys of their own (KeyGroups); an empty or hidden one shows nothing */
        final List<KeyGroups.Group> groups = KeyGroups.parse(prefs.getString(KeyGroups.PREF, null));
        boolean anyGroup = false;
        for (KeyGroups.Group g : groups) anyGroup |= g.showsOverSai();
        if ((!onAtStart && !byGesture) || (!mainShown && !ownExit && !ownKbd && !ownSet && !anyGroup)) return;
        /* no buttons, or hidden with their eye: the dot stays away */
        final boolean hasKeys = mainShown;
        final int color = colorIndex(prefs);
        final int lit = COLORS_LIT[color];
        final int pressed = blend(lit, Color.WHITE, 0.45f);
        final Handler ui = new Handler(Looper.getMainLooper());

        /* each X key counts its presses (KeyPresses), so a once-button's
         * Ctrl does not let go of a held Ctrl, nor a gesture's */
        final KeyPress keyPress = new KeyPress() {
            @Override public void press(XKeycode k) { KeyPresses.press(xServer, k); }
            @Override public void release(XKeycode k) { KeyPresses.release(xServer, k); }
        };
        final List<List<XKeycode>> xkeys = new ArrayList<>();
        for (Shortcut s : buttons) {
            List<XKeycode> l = new ArrayList<>();
            for (String name : s.xKeys()) l.add(XKeycode.valueOf(name));
            xkeys.add(l);
        }
        final ModifierKeys held = new ModifierKeys(buttons.size(), new ModifierKeys.Sink() {
            @Override public void press(int i) { for (XKeycode k : xkeys.get(i)) keyPress.press(k); }
            @Override public void release(int i) {
                List<XKeycode> l = xkeys.get(i);
                for (int j = l.size() - 1; j >= 0; j--) keyPress.release(l.get(j));
            }
        });

        final LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        /* how solid the keys and the red Exit SAI are: one choice for both */
        final int opacity = KeysOpacity.of(prefs.getInt(KeysOpacity.PREF, KeysOpacity.BY_DEFAULT));
        panel.setBackground(rounded(KeysOpacity.apply(COLORS_BACK[color], opacity), 12 * dp));
        int pad = (int) (3 * dp);
        panel.setPadding(pad, pad, pad, pad);

        /* closed: the dot, named after the first held button */
        final int labels = KeyLabels.of(prefs.getInt(KeyLabels.PREF, KeyLabels.BY_DEFAULT));
        final Map<String, String> names = KeyNames.parse(prefs.getString(KeyNames.PREF, null));
        /* small, medium or large (KeysSize): the buttons, the ⋮, the corner */
        final float k = KeysSize.scale(prefs.getInt(KeysSize.PREF, KeysSize.BY_DEFAULT));
        String dotLabel = activity.getString(R.string.saipen_keys_dot);
        for (Shortcut s : buttons) {
            String word = KeyLabels.dotWord(labels, s.label(), nameOf(activity, names, s));
            if (s.held && word.length() <= 5) { dotLabel = word; break; }
        }
        final TextView dot = button(activity, dp, k, dotLabel, 0);
        panel.addView(dot);

        /* open: the grip, the buttons in even columns, × in the top corner */
        final LinearLayout open = new LinearLayout(activity);
        open.setOrientation(LinearLayout.HORIZONTAL);
        open.setBaselineAligned(false);
        panel.addView(open);
        final TextView grip = new TextView(activity);
        grip.setText("⋮");
        grip.setTextColor(TEXT_DIM);
        grip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20 * k);
        grip.setGravity(Gravity.CENTER);
        open.addView(grip, new LinearLayout.LayoutParams((int) (24 * dp * k), ViewGroup.LayoutParams.MATCH_PARENT));

        TextPaint paintText = buttonPaint(activity, k);
        final String exitLabel = activity.getString(R.string.saipen_keys_exit);
        final String exitAsk = activity.getString(R.string.saipen_keys_exit_ask);
        /* each button's words: keys, name or both (KeyLabels) */
        final List<CharSequence> faces = new ArrayList<>();
        for (Shortcut s : buttons) faces.add(face(activity, s, labels, names));
        float widest = 0;
        for (CharSequence f : faces) widest = Math.max(widest, Layout.getDesiredWidth(f, paintText));
        final int cellWidth = (int) Math.max(44 * dp * k, widest + 16 * dp * k);
        final int cellHeight = cellHeight(faces, paintText, dp * k);
        /* the buttons may take half the screen's width */
        int screenW = activity.getResources().getDisplayMetrics().widthPixels;
        int cols = Shortcut.columns(buttons.size(), (int) ((screenW * 0.5f - 56 * dp) / cellWidth));
        LinearLayout grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        open.addView(grid);
        LinearLayout row = null;
        final List<TextView> views = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                /* not by the words' first line: a name over its keys next
                 * to a one-line button went down and lost its keys line */
                row.setBaselineAligned(false);
                grid.addView(row);
            }
            TextView t = button(activity, dp, k, faces.get(i), cellWidth);
            row.addView(t, new LinearLayout.LayoutParams(cellWidth, cellHeight));
            views.add(t);
        }
        /* Aa, ⚙ and × side by side in the top corner. Aa: keys, names, both
         * (KeyLabels), one tap to the next, for these buttons and every group */
        final TextView labelsSwitch = new TextView(activity);
        labelsSwitch.setText(R.string.saipen_keys_labels_switch);
        labelsSwitch.setContentDescription(activity.getString(R.string.saipen_keys_labels_switch_long));
        labelsSwitch.setTextColor(TEXT_DIM);
        labelsSwitch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * k);
        labelsSwitch.setGravity(Gravity.CENTER);
        open.addView(labelsSwitch, new LinearLayout.LayoutParams((int) (32 * dp * k), (int) (40 * dp * k)));
        final TextView settings = new TextView(activity);
        settings.setText("⚙");
        settings.setContentDescription(activity.getString(R.string.saipen_keys_settings_over_sai));
        settings.setTextColor(TEXT_DIM);
        settings.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * k);
        settings.setGravity(Gravity.CENTER);
        open.addView(settings, new LinearLayout.LayoutParams((int) (32 * dp * k), (int) (40 * dp * k)));
        final TextView close = new TextView(activity);
        close.setText("×");
        close.setTextColor(TEXT_DIM);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18 * k);
        close.setGravity(Gravity.CENTER);
        open.addView(close, new LinearLayout.LayoutParams((int) (32 * dp * k), (int) (40 * dp * k)));

        final ExitTaps exitTaps = new ExitTaps();
        final Runnable paint = () -> {
            for (int i = 0; i < views.size(); i++) {
                if (buttons.get(i).exitSai) {
                    boolean asking = exitTaps.asking(SystemClock.uptimeMillis());
                    views.get(i).setBackground(rounded(asking ? lit : Color.TRANSPARENT, 9 * dp));
                    continue;
                }
                if (buttons.get(i).keyboard) {
                    views.get(i).setBackground(rounded(PadKeyboard.isShown() ? lit : Color.TRANSPARENT, 9 * dp));
                    continue;
                }
                if (buttons.get(i).bringBack) {
                    views.get(i).setBackground(rounded(Color.TRANSPARENT, 9 * dp));
                    continue;
                }
                if (buttons.get(i).reference) {
                    views.get(i).setBackground(rounded(ReferencePanel.isShown() ? lit : Color.TRANSPARENT, 9 * dp));
                    continue;
                }
                int c = !held.isDown(i) ? Color.TRANSPARENT : held.isLatched(i) ? lit : pressed;
                views.get(i).setBackground(rounded(c, 9 * dp));
            }
            dot.setBackground(rounded(held.anyDown() ? lit : Color.TRANSPARENT, 9 * dp));
        };
        final Runnable keepInside = () -> {
            float maxX = Math.max(0, root.getWidth() - panel.getWidth());
            float maxY = Math.max(0, root.getHeight() - panel.getHeight());
            panel.setX(Math.max(0, Math.min(panel.getX(), maxX)));
            panel.setY(Math.max(0, Math.min(panel.getY(), maxY)));
        };
        final boolean[] isOpen = {false};
        final Runnable unaskExit = () -> {
            exitTaps.reset();
            for (int i = 0; i < views.size(); i++) {
                if (buttons.get(i).exitSai) {
                    views.get(i).setText(faces.get(i));
                    views.get(i).setBackground(rounded(Color.TRANSPARENT, 9 * dp));
                }
            }
        };
        final Runnable closeButtons = () -> {
            unaskExit.run();
            /* the dot appears where the × was, so it stays under the finger */
            float right = panel.getX() + panel.getWidth();
            isOpen[0] = false;
            dot.setVisibility(View.VISIBLE);
            open.setVisibility(View.GONE);
            paint.run();
            panel.post(() -> {
                if (right > 0) panel.setX(right - panel.getWidth());
                keepInside.run();
            });
        };
        final Runnable openButtons = () -> {
            isOpen[0] = true;
            dot.setVisibility(View.GONE);
            open.setVisibility(View.VISIBLE);
            paint.run();
            panel.post(keepInside);
        };
        /* the red Exit SAI of its own, if switched on */
        final float exitScale = ExitButtonSize.scale(prefs.getInt(PREF_EXIT_SIZE, ExitButtonSize.BY_DEFAULT));
        final TextView exitOwn = ownExit ? exitButton(activity, dp, exitScale, exitLabel) : null;
        final Runnable keepExitInside = () -> {
            if (exitOwn != null) keepInside(root, exitOwn);
        };
        /* the ⌨ of its own, if switched on: the keys' colour, lit while the keyboard is shown */
        final TextView kbdOwn = ownKbd
            ? keyboardButton(activity, dp, keyboardWidth(prefs),
                activity.getString(R.string.saipen_keys_keyboard_long)) : null;
        final Runnable keepKbdInside = () -> {
            if (kbdOwn != null) keepInside(root, kbdOwn);
        };
        final Runnable paintKbd = () -> {
            if (kbdOwn == null) return;
            boolean on = PadKeyboard.isShown();
            kbdOwn.setBackground(rounded(on ? lit : KeysOpacity.apply(COLORS_BACK[color], opacity), 10 * dp));
            kbdOwn.setTextColor(on ? Color.BLACK : TEXT);
        };
        /* the ⚙ of its own, if switched on: the keys' colour, like the ⌨ */
        final TextView setOwn = ownSet ? settingsButton(activity, dp,
            activity.getString(R.string.saipen_keys_settings_over_sai)) : null;
        final Runnable keepSetInside = () -> {
            if (setOwn != null) keepInside(root, setOwn);
        };
        /* the groups as built, at the end of show() */
        final List<Group> built = new ArrayList<>();
        final boolean[] shown = {onAtStart};
        final Runnable hide = () -> {
            shown[0] = false;
            held.releaseAll();
            if (isOpen[0]) closeButtons.run();
            panel.setVisibility(View.GONE);
            if (exitOwn != null) exitOwn.setVisibility(View.GONE);
            if (kbdOwn != null) kbdOwn.setVisibility(View.GONE);
            if (setOwn != null) setOwn.setVisibility(View.GONE);
            for (Group g : built) {
                g.held.releaseAll();
                g.view.setVisibility(View.GONE);
            }
            /* the processor meter and the Ref button go and come with them */
            CpuMeter.setHidden(true);
            ReferencePanel.setOwnHidden(true);
        };
        final Runnable unhide = () -> {
            shown[0] = true;
            CpuMeter.setHidden(false);
            ReferencePanel.setOwnHidden(false);
            if (hasKeys) {
                panel.setVisibility(View.VISIBLE);
                panel.post(keepInside);
            }
            if (exitOwn != null) {
                exitOwn.setVisibility(View.VISIBLE);
                exitOwn.post(keepExitInside);
            }
            if (kbdOwn != null) {
                kbdOwn.setVisibility(View.VISIBLE);
                kbdOwn.post(keepKbdInside);
            }
            if (setOwn != null) {
                setOwn.setVisibility(View.VISIBLE);
                setOwn.post(keepSetInside);
            }
            for (Group g : built) {
                g.view.setVisibility(View.VISIBLE);
                g.view.post(g.keepInside);
            }
        };
        final Runnable flip = () -> {
            if (shown[0]) hide.run();
            else unhide.run();
        };
        toggle = flip;
        /* the Ref button hidden with the keys from the start */
        ReferencePanel.setOwnHidden(!shown[0]);
        hiddenForClosing = false;
        hideClosing = () -> {
            if (!shown[0]) return;
            hide.run();
            hiddenForClosing = true;
        };
        showClosing = () -> {
            if (!hiddenForClosing) return;
            hiddenForClosing = false;
            unhide.run();
        };
        /* Exit SAI's second tap, in the row or on its own: no key left down
         * under SAI's own Save dialog, the buttons out of its way */
        final Runnable letAllGo = () -> {
            held.releaseAll();
            for (Group g : built) g.held.releaseAll();
            if (isOpen[0]) closeButtons.run();
        };
        letGo = letAllGo;
        final Runnable closeSai = () -> {
            letAllGo.run();
            if (activity instanceof XServerDisplayActivity)
                SaiPenRequests.closeSai(((XServerDisplayActivity) activity).getWinHandler());
        };

        /* the dot drags, opens on a tap and hides on a long press; the grip drags */
        dot.setOnTouchListener(dragger(activity, root, panel, prefs, keepInside, openButtons, () -> {
            hide.run();
            /* how to bring them back, as the gestures are set now */
            List<Gestures.Input> back = Gestures.inputsDoing(Gestures.actions(prefs.getAll()),
                Gestures.Type.ON_SCREEN_KEYS);
            Toast.makeText(activity, back.isEmpty() ? activity.getString(R.string.saipen_keys_hidden)
                : activity.getString(R.string.saipen_keys_hidden_by,
                    activity.getString(GesturesSettings.inputName(back.get(0)))), Toast.LENGTH_LONG).show();
        }));
        grip.setOnTouchListener(dragger(activity, root, panel, prefs, keepInside, null, null));
        close.setOnClickListener(v -> closeButtons.run());
        settings.setOnClickListener(v -> GesturesOverlay.show(activity, GesturesOverlay.TAB_KEYS));
        /* the keys are built again on the change, open, where they were */
        labelsSwitch.setOnClickListener(v -> prefs.edit().putInt(KeyLabels.PREF, KeyLabels.next(labels)).apply());

        for (int i = 0; i < buttons.size(); i++) {
            final int index = i;
            final TextView t = views.get(i);
            if (buttons.get(i).keyboard) {
                t.setOnClickListener(v -> {
                    PadKeyboard.toggle();
                    paint.run();
                });
            } else if (buttons.get(i).reference) {
                t.setOnClickListener(v -> {
                    ReferencePanel.toggle();
                    paint.run();
                });
            } else if (buttons.get(i).bringBack) {
                t.setOnClickListener(v -> {
                    if (activity instanceof XServerDisplayActivity)
                        SaiPenRequests.bringBackSai(((XServerDisplayActivity) activity).getWinHandler());
                });
            } else if (buttons.get(i).exitSai) {
                Runnable tap = exitTap(ui, exitTaps, t, faces.get(i), exitAsk,
                    rounded(Color.TRANSPARENT, 9 * dp), rounded(lit, 9 * dp), closeSai);
                t.setOnClickListener(v -> tap.run());
            } else if (buttons.get(i).held) {
                /* down on touch, then a tap latches and a hold lets go */
                t.setOnTouchListener((v, e) -> {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            held.down(index, SystemClock.uptimeMillis());
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            held.up(index, SystemClock.uptimeMillis());
                            break;
                        default:
                            return true;
                    }
                    paint.run();
                    return true;
                });
            } else {
                /* the whole combination once per tap, again and again while held */
                onceAndRepeat(t, ui, keyPress, xkeys.get(index),
                    () -> t.setBackground(rounded(pressed, 9 * dp)),
                    () -> t.setBackground(rounded(Color.TRANSPARENT, 9 * dp)));
            }
        }

        /* the row's ⌨ and the ⌨ of its own both follow PadKeyboard */
        final Runnable paintAll = () -> {
            paint.run();
            paintKbd.run();
            for (Group g : built) g.paint.run();
        };
        /* no key stays down in SAI once the buttons are gone */
        panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                held.releaseAll();
                if (toggle == flip) { toggle = null; ReferencePanel.setOwnHidden(false); }
                hideClosing = null;
                showClosing = null;
                if (letGo == letAllGo) letGo = null;
                if (repaint == paintAll) repaint = null;
            }
        });
        repaint = paintAll;
        teardown = () -> {
            lastOpen = isOpen[0] && panel.getVisibility() == View.VISIBLE;
            lastX = panel.getX();
            lastY = panel.getY();
            held.releaseAll();
            root.removeView(panel);
            if (exitOwn != null) root.removeView(exitOwn);
            if (kbdOwn != null) root.removeView(kbdOwn);
            if (setOwn != null) root.removeView(setOwn);
            for (Group g : built) {
                g.held.releaseAll();
                root.removeView(g.view);
            }
        };

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        root.addView(panel, lp);
        open.setVisibility(View.GONE);
        paint.run();
        if (!onAtStart || !hasKeys) panel.setVisibility(View.GONE);
        if (restore && lastOpen && hasKeys) {
            /* built again after a change: open, where they were */
            openButtons.run();
            panel.post(() -> {
                panel.setX(lastX);
                panel.setY(lastY);
                keepInside.run();
            });
        } else panel.post(() -> {
            panel.setX(prefs.getFloat(PREF_X, DEFAULT_X) * Math.max(0, root.getWidth() - panel.getWidth()));
            panel.setY(prefs.getFloat(PREF_Y, DEFAULT_Y) * Math.max(0, root.getHeight() - panel.getHeight()));
            keepInside.run();
        });

        if (exitOwn != null) {
            /* its own two taps, its own place; a drag moves it, a long press does nothing */
            final ExitTaps ownTaps = new ExitTaps();
            /* idle: SAI's cross, no words; asking: "Exit?" */
            /* the artist's darker and see-through choices (ExitLook) */
            int exitDark = ExitLook.dark(prefs.getInt(ExitLook.PREF_DARK, 0));
            int exitOpacity = ExitLook.opacity(prefs.getInt(ExitLook.PREF_OPACITY, ExitLook.SAME_AS_KEYS), opacity);
            android.graphics.drawable.Drawable idle = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[] {rounded(ExitLook.color(EXIT_RED, exitDark, exitOpacity), 8 * dp * exitScale),
                    new Cross(2.2f * dp * exitScale)});
            exitOwn.setBackground(idle);
            Runnable tap = exitTap(ui, ownTaps, exitOwn, "", exitAsk,
                idle, rounded(ExitLook.color(EXIT_RED_ASKING, exitDark / 2, Math.max(exitOpacity, 70)), 8 * dp * exitScale), closeSai);
            exitOwn.setOnTouchListener(dragger(activity, root, exitOwn, prefs, PREF_EXIT_X, PREF_EXIT_Y,
                keepExitInside, tap, null));
            root.addView(exitOwn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
            if (!onAtStart) exitOwn.setVisibility(View.GONE);
            exitOwn.post(() -> {
                exitOwn.setX(prefs.getFloat(PREF_EXIT_X, DEFAULT_EXIT_X) * Math.max(0, root.getWidth() - exitOwn.getWidth()));
                exitOwn.setY(prefs.getFloat(PREF_EXIT_Y, DEFAULT_EXIT_Y) * Math.max(0, root.getHeight() - exitOwn.getHeight()));
                keepExitInside.run();
            });
        }

        if (kbdOwn != null) {
            /* a tap shows or hides the keyboard, a drag moves it, a long press does nothing */
            paintKbd.run();
            kbdOwn.setOnTouchListener(dragger(activity, root, kbdOwn, prefs, PREF_KBD_X, PREF_KBD_Y,
                keepKbdInside, PadKeyboard::toggle, null));
            root.addView(kbdOwn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
            if (!onAtStart) kbdOwn.setVisibility(View.GONE);
            kbdOwn.post(() -> {
                kbdOwn.setX(prefs.getFloat(PREF_KBD_X, DEFAULT_KBD_X) * Math.max(0, root.getWidth() - kbdOwn.getWidth()));
                kbdOwn.setY(prefs.getFloat(PREF_KBD_Y, DEFAULT_KBD_Y) * Math.max(0, root.getHeight() - kbdOwn.getHeight()));
                keepKbdInside.run();
            });
        }

        if (setOwn != null) {
            /* a tap opens the settings over SAI, a drag moves it, a long press does nothing */
            setOwn.setBackground(rounded(KeysOpacity.apply(COLORS_BACK[color], opacity), 10 * dp));
            setOwn.setOnTouchListener(dragger(activity, root, setOwn, prefs, PREF_SET_X, PREF_SET_Y,
                keepSetInside, () -> GesturesOverlay.show(activity, GesturesOverlay.TAB_KEYS), null));
            root.addView(setOwn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
            if (!onAtStart) setOwn.setVisibility(View.GONE);
            setOwn.post(() -> {
                setOwn.setX(prefs.getFloat(PREF_SET_X, DEFAULT_SET_X) * Math.max(0, root.getWidth() - setOwn.getWidth()));
                setOwn.setY(prefs.getFloat(PREF_SET_Y, DEFAULT_SET_Y) * Math.max(0, root.getHeight() - setOwn.getHeight()));
                keepSetInside.run();
            });
        }

        /* each group of its own where it was dragged to, the left edge at first */
        final int groupBack = KeysOpacity.apply(COLORS_BACK[color], opacity);
        for (int gi = 0; gi < groups.size(); gi++) {
            /* hidden with the eye in the settings, or no buttons yet */
            if (!groups.get(gi).showsOverSai()) continue;
            final int index = gi;
            final Group g = buildGroup(activity, root, prefs, dp, index, groups.get(gi).buttons,
                groups.get(gi).column, groupBack, lit, pressed, keyPress, ui, closeSai);
            built.add(g);
            root.addView(g.view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
            g.paint.run();
            if (!onAtStart) g.view.setVisibility(View.GONE);
            g.view.post(() -> {
                g.view.setX(prefs.getFloat(KeyGroups.prefX(index), 0f) * Math.max(0, root.getWidth() - g.view.getWidth()));
                g.view.setY(prefs.getFloat(KeyGroups.prefY(index), KeyGroups.defaultY(index))
                    * Math.max(0, root.getHeight() - g.view.getHeight()));
                g.keepInside.run();
            });
        }
    }

    /**
     * What a tap on an Exit SAI button does (ExitTaps): the first lights it
     * and asks `ask`, going back to `label` if no second tap comes; the second
     * runs `close`.
     */
    private static Runnable exitTap(Handler ui, ExitTaps taps, TextView t, CharSequence label, String ask,
                                    android.graphics.drawable.Drawable idle,
                                    android.graphics.drawable.Drawable asking, Runnable close) {
        return () -> {
            if (taps.tap(SystemClock.uptimeMillis())) {
                t.setText(label);
                t.setBackground(idle);
                close.run();
                return;
            }
            t.setText(ask);
            t.setBackground(asking);
            ui.postDelayed(() -> {
                if (!taps.asking(SystemClock.uptimeMillis())) {
                    t.setText(label);
                    t.setBackground(idle);
                }
            }, ExitTaps.CONFIRM_MS + 50);
        };
    }

    /** The red Exit SAI of its own: a rounded square like SAI's close
     *  button, a white cross on it (its background, set by the caller) and no
     *  words until it asks "Exit?". `scale`: ExitButtonSize, 1 for medium. */
    private static TextView exitButton(Activity activity, float dp, float scale, String label) {
        TextView t = new TextView(activity);
        t.setText("");
        t.setContentDescription(label);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12 * scale);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        /* 42 dp: a quarter smaller than the first 56 (owner, 2026-11-26); no
           shadow, like the keys' panel, so the see-through red stays clean */
        int side = (int) (42 * dp * scale);
        t.setWidth(side);
        t.setHeight(side);
        return t;
    }

    /** A group of keys of its own over SAI (KeyGroups). */
    private static final class Group {
        LinearLayout view;
        ModifierKeys held;
        Runnable paint, keepInside;
    }

    /**
     * Group `index`: ⋮ to drag it, then its buttons in one row, each doing
     * what it does among the keys (once, held, ⌨, Bring SAI back, Exit SAI).
     * `column`: one under another instead, ⋯ on top to drag it, a strip for
     * the screen's edge (the owner, 2026-12-06).
     */
    @SuppressLint("ClickableViewAccessibility")
    private static Group buildGroup(Activity activity, FrameLayout root, SharedPreferences prefs, float dp,
                                    int index, List<Shortcut> buttons, boolean column, int back, int lit, int pressed,
                                    KeyPress keyPress, Handler ui, Runnable closeSai) {
        final Group g = new Group();
        final String exitAsk = activity.getString(R.string.saipen_keys_exit_ask);
        final int labels = KeyLabels.of(prefs.getInt(KeyLabels.PREF, KeyLabels.BY_DEFAULT));
        final Map<String, String> names = KeyNames.parse(prefs.getString(KeyNames.PREF, null));
        final float k = KeysSize.scale(prefs.getInt(KeysSize.PREF, KeysSize.BY_DEFAULT));
        final List<List<XKeycode>> xkeys = new ArrayList<>();
        for (Shortcut s : buttons) {
            List<XKeycode> l = new ArrayList<>();
            for (String name : s.xKeys()) l.add(XKeycode.valueOf(name));
            xkeys.add(l);
        }
        final ModifierKeys held = new ModifierKeys(buttons.size(), new ModifierKeys.Sink() {
            @Override public void press(int i) { for (XKeycode k : xkeys.get(i)) keyPress.press(k); }
            @Override public void release(int i) {
                List<XKeycode> l = xkeys.get(i);
                for (int j = l.size() - 1; j >= 0; j--) keyPress.release(l.get(j));
            }
        });
        g.held = held;

        final LinearLayout view = new LinearLayout(activity);
        view.setOrientation(column ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        /* not by the words' first line (the dot's rows say why) */
        view.setBaselineAligned(false);
        view.setBackground(rounded(back, 12 * dp));
        int pad = (int) (3 * dp);
        view.setPadding(pad, pad, pad, pad);
        g.view = view;
        final TextView grip = new TextView(activity);
        grip.setText(column ? "⋯" : "⋮");
        grip.setTextColor(TEXT_DIM);
        grip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20 * k);
        grip.setGravity(Gravity.CENTER);
        view.addView(grip, column
            ? new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (24 * dp * k))
            : new LinearLayout.LayoutParams((int) (24 * dp * k), ViewGroup.LayoutParams.MATCH_PARENT));

        TextPaint paintText = buttonPaint(activity, k);
        final List<CharSequence> faces = new ArrayList<>();
        for (Shortcut s : buttons) faces.add(face(activity, s, labels, names));
        float widest = 0;
        for (CharSequence f : faces) widest = Math.max(widest, Layout.getDesiredWidth(f, paintText));
        final int cellWidth = (int) Math.max(44 * dp * k, widest + 16 * dp * k);
        final int cellHeight = cellHeight(faces, paintText, dp * k);
        final List<TextView> views = new ArrayList<>();
        for (CharSequence f : faces) {
            TextView t = button(activity, dp, k, f, cellWidth);
            view.addView(t, new LinearLayout.LayoutParams(cellWidth, cellHeight));
            views.add(t);
        }

        final ExitTaps exitTaps = new ExitTaps();
        g.paint = () -> {
            for (int i = 0; i < views.size(); i++) {
                Shortcut s = buttons.get(i);
                int c;
                if (s.exitSai) c = exitTaps.asking(SystemClock.uptimeMillis()) ? lit : Color.TRANSPARENT;
                else if (s.keyboard) c = PadKeyboard.isShown() ? lit : Color.TRANSPARENT;
                else if (s.bringBack) c = Color.TRANSPARENT;
                else if (s.reference) c = ReferencePanel.isShown() ? lit : Color.TRANSPARENT;
                else c = !held.isDown(i) ? Color.TRANSPARENT : held.isLatched(i) ? lit : pressed;
                views.get(i).setBackground(rounded(c, 9 * dp));
            }
        };
        g.keepInside = () -> keepInside(root, view);

        for (int i = 0; i < buttons.size(); i++) {
            final int b = i;
            final Shortcut s = buttons.get(i);
            final TextView t = views.get(i);
            if (s.keyboard) {
                t.setOnClickListener(v -> PadKeyboard.toggle());
            } else if (s.reference) {
                t.setOnClickListener(v -> {
                    ReferencePanel.toggle();
                    g.paint.run();
                });
            } else if (s.bringBack) {
                t.setOnClickListener(v -> {
                    if (activity instanceof XServerDisplayActivity)
                        SaiPenRequests.bringBackSai(((XServerDisplayActivity) activity).getWinHandler());
                });
            } else if (s.exitSai) {
                Runnable tap = exitTap(ui, exitTaps, t, faces.get(b), exitAsk,
                    rounded(Color.TRANSPARENT, 9 * dp), rounded(lit, 9 * dp), closeSai);
                t.setOnClickListener(v -> tap.run());
            } else if (s.held) {
                t.setOnTouchListener((v, e) -> {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            held.down(b, SystemClock.uptimeMillis());
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            held.up(b, SystemClock.uptimeMillis());
                            break;
                        default:
                            return true;
                    }
                    g.paint.run();
                    return true;
                });
            } else {
                onceAndRepeat(t, ui, keyPress, xkeys.get(b),
                    () -> t.setBackground(rounded(pressed, 9 * dp)),
                    () -> t.setBackground(rounded(Color.TRANSPARENT, 9 * dp)));
            }
        }
        grip.setOnTouchListener(dragger(activity, root, view, prefs, KeyGroups.prefX(index), KeyGroups.prefY(index),
            g.keepInside, null, null));
        /* no key stays down in SAI once the group is gone */
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) { held.releaseAll(); }
        });
        return g;
    }

    /** The ⌨ of its own: a rounded box `widthDp` wide (PREF_KBD_WIDTH),
     *  KBD_HEIGHT tall, its colours set by the caller (the keys' own, lit while shown). */
    private static TextView keyboardButton(Activity activity, float dp, int widthDp, String label) {
        TextView t = new TextView(activity);
        t.setText(R.string.saipen_keys_keyboard);
        t.setContentDescription(label);
        t.setTextColor(TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        t.setWidth((int) (widthDp * dp));
        t.setHeight((int) (KBD_HEIGHT * dp));
        return t;
    }

    /** The ⚙ of its own: a square KBD_HEIGHT box, the keys' colour. */
    private static TextView settingsButton(Activity activity, float dp, String label) {
        TextView t = new TextView(activity);
        t.setText("⚙");
        t.setContentDescription(label);
        t.setTextColor(TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        t.setWidth((int) (KBD_HEIGHT * dp));
        t.setHeight((int) (KBD_HEIGHT * dp));
        return t;
    }

    /** A white cross with round ends, a third of the way in from each side. */
    private static final class Cross extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Cross(float stroke) {
            p.setColor(Color.WHITE);
            p.setStrokeWidth(stroke);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        }

        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float in = Math.min(b.width(), b.height()) / 3f;
            float l = b.left + in, t = b.top + in, r = b.right - in, bo = b.bottom - in;
            c.drawLine(l, t, r, bo, p);
            c.drawLine(r, t, l, bo, p);
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(android.graphics.ColorFilter f) { p.setColorFilter(f); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Keeps `v` inside `root`. */
    private static void keepInside(FrameLayout root, View v) {
        float maxX = Math.max(0, root.getWidth() - v.getWidth());
        float maxY = Math.max(0, root.getHeight() - v.getHeight());
        v.setX(Math.max(0, Math.min(v.getX(), maxX)));
        v.setY(Math.max(0, Math.min(v.getY(), maxY)));
    }

    interface KeyPress {
        void press(XKeycode k);
        void release(XKeycode k);
    }

    /**
     * A drag moves the whole panel and remembers where; without a drag, a
     * short touch runs `onTap` and a long one `onLongPress` (either may be null).
     */
    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener dragger(Activity activity, FrameLayout root, View panel,
                                                SharedPreferences prefs, Runnable keepInside,
                                                Runnable onTap, Runnable onLongPress) {
        return dragger(activity, root, panel, prefs, PREF_X, PREF_Y, keepInside, onTap, onLongPress);
    }

    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener dragger(Activity activity, FrameLayout root, View panel,
                                                SharedPreferences prefs, String prefX, String prefY,
                                                Runnable keepInside,
                                                Runnable onTap, Runnable onLongPress) {
        final int slop = ViewConfiguration.get(activity).getScaledTouchSlop();
        return new View.OnTouchListener() {
            float startRawX, startRawY, startX, startY;
            long downAt;
            boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = e.getRawX();
                        startRawY = e.getRawY();
                        startX = panel.getX();
                        startY = panel.getY();
                        downAt = SystemClock.uptimeMillis();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - startRawX, dy = e.getRawY() - startRawY;
                        if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                        if (dragging) {
                            panel.setX(startX + dx);
                            panel.setY(startY + dy);
                            keepInside.run();
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (dragging) savePosition(prefs, prefX, prefY, root, panel);
                        else if (SystemClock.uptimeMillis() - downAt >= HIDE_MS) {
                            if (onLongPress != null) onLongPress.run();
                        } else if (onTap != null) onTap.run();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        };
    }

    /**
     * One press of a combination: modifiers and key down, a moment apart so
     * Wine sees each, then up in the other order.
     */
    /**
     * A single-press button: its keys once at the touch, then again and again
     * while the finger stays on it (KeyRepeat), lit until the last press has
     * let go. Stops when the finger lifts or the button is gone (the keys
     * built again).
     */
    @SuppressLint("ClickableViewAccessibility")
    private static void onceAndRepeat(TextView t, Handler ui, KeyPress keyPress, List<XKeycode> keys,
                                      Runnable lit, Runnable unlit) {
        final boolean[] down = {false};
        final int[] going = {0};   /* presses not let go yet */
        final Runnable done = () -> {
            going[0] = Math.max(0, going[0] - 1);
            if (!down[0] && going[0] == 0) unlit.run();
        };
        final Runnable press = () -> {
            going[0]++;
            pressOnce(ui, keyPress, keys, done);
        };
        final Runnable[] again = new Runnable[1];
        again[0] = () -> {
            if (!down[0] || !t.isAttachedToWindow()) return;
            press.run();
            ui.postDelayed(again[0], KeyRepeat.everyMs(keys.size()));
        };
        t.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = true;
                    lit.run();
                    press.run();
                    ui.postDelayed(again[0], KeyRepeat.FIRST_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    down[0] = false;
                    ui.removeCallbacks(again[0]);
                    if (going[0] == 0) unlit.run();
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) v.performClick();
                    return true;
                default:
                    return true;
            }
        });
    }

    private static void pressOnce(Handler ui, KeyPress keyPress, List<XKeycode> keys, Runnable done) {
        long t = 0;
        for (XKeycode k : keys) {
            ui.postDelayed(() -> keyPress.press(k), t);
            t += 20;
        }
        t += 30;
        for (int i = keys.size() - 1; i >= 0; i--) {
            final XKeycode k = keys.get(i);
            ui.postDelayed(() -> keyPress.release(k), t);
            t += 20;
        }
        ui.postDelayed(done, t);
    }

    interface TouchWatcher { void onTouch(MotionEvent e); }

    /**
     * Sees every touch on SAI's screen before the screen's own views get it,
     * and changes nothing: the activity's window callback is wrapped, and each
     * call goes on to the one it had.
     */
    static void watchTouches(Activity activity, TouchWatcher watcher) {
        Window window = activity.getWindow();
        final Window.Callback inner = window.getCallback();
        Window.Callback outer = (Window.Callback) Proxy.newProxyInstance(
            Window.Callback.class.getClassLoader(), new Class<?>[]{Window.Callback.class},
            (proxy, method, args) -> {
                if ("dispatchTouchEvent".equals(method.getName()) && args != null && args[0] instanceof MotionEvent) {
                    try {
                        watcher.onTouch((MotionEvent) args[0]);
                    } catch (RuntimeException ignored) {
                        /* a watcher's mistake must never cost a touch */
                    }
                }
                try {
                    return method.invoke(inner, args);
                } catch (InvocationTargetException ite) {
                    throw ite.getCause();
                }
            });
        window.setCallback(outer);
    }

    /** The keys' second line under a name (KeyLabels.BOTH), this much of TEXT_SP. */
    private static final float KEYS_UNDER_NAME = 0.72f;

    /** A button's keys as written, or Exit SAI's, ⌨'s, Bring SAI back's own words. */
    static String keysText(Context c, Shortcut s) {
        return s.exitSai ? c.getString(R.string.saipen_keys_exit)
            : s.keyboard ? c.getString(R.string.saipen_keys_keyboard)
            : s.bringBack ? c.getString(R.string.saipen_keys_bring_back)
            : s.reference ? c.getString(R.string.saipen_keys_reference) : s.label();
    }

    /** A button's name: the artist's for its keys (KeyNames), else SAI's
     *  (KeyLabels.Meaning) in the app's language; null for none. */
    static String nameOf(Context c, Map<String, String> names, Shortcut s) {
        String own = KeyNames.of(names, s);
        if (own != null) return own;
        KeyLabels.Meaning m = KeyLabels.meaning(s);
        return m == null ? null : c.getString(meaningText(m));
    }

    static int meaningText(KeyLabels.Meaning m) {
        switch (m) {
            case UNDO: return R.string.saipen_keys_meaning_undo;
            case REDO: return R.string.saipen_keys_meaning_redo;
            case COPY: return R.string.saipen_keys_meaning_copy;
            case PASTE: return R.string.saipen_keys_meaning_paste;
            case CUT: return R.string.saipen_keys_meaning_cut;
            case TRANSFORM: return R.string.saipen_keys_meaning_transform;
            case SELECT_ALL: return R.string.saipen_keys_meaning_select_all;
            case DESELECT: return R.string.saipen_keys_meaning_deselect;
            case HUE_SATURATION: return R.string.saipen_keys_meaning_hue;
            case SAVE: return R.string.saipen_keys_meaning_save;
            default: return R.string.saipen_keys_meaning_panels;
        }
    }

    /** What button `s` shows under `labels` (KeyLabels): one line, or its
     *  name over its keys, these smaller and dimmer. */
    static CharSequence face(Context c, Shortcut s, int labels, Map<String, String> names) {
        List<String> l = KeyLabels.lines(labels, s.exitSai || s.bringBack, keysText(c, s), nameOf(c, names, s));
        if (l.size() == 1) return l.get(0);
        SpannableStringBuilder b = new SpannableStringBuilder(l.get(0)).append('\n');
        int start = b.length();
        b.append(l.get(1));
        b.setSpan(new RelativeSizeSpan(KEYS_UNDER_NAME), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new ForegroundColorSpan(TEXT_DIM), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    private static boolean twoLines(CharSequence label) {
        return label != null && label.toString().indexOf('\n') >= 0;
    }

    /** The paint a button's text is drawn with, to measure it: a TextView's
     *  own, so Android's font size (non-linear since Android 14) is counted
     *  as on the button. */
    private static TextPaint buttonPaint(Activity activity, float k) {
        TextView probe = new TextView(activity);
        probe.setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP * k);
        return new TextPaint(probe.getPaint());
    }

    /** The two-line faces' line spacing (button()). */
    private static final float TWO_LINE_SPACING = 0.95f;

    /**
     * The buttons' height, in pixels (`dp` already times KeysSize): 40 dp, or the tallest face as the
     * button lays it out with a little room around it. Measured, not fixed:
     * with a large font size in Android's settings the keys under a name
     * were cut off at 46 dp (the owner's Tab S6 Lite, 2026-12-06: "Tab"
     * under "Панели" half gone).
     */
    private static int cellHeight(List<CharSequence> faces, TextPaint paint, float dp) {
        int tallest = 0;
        for (CharSequence f : faces) {
            boolean two = twoLines(f);
            android.text.StaticLayout l = android.text.StaticLayout.Builder
                .obtain(f, 0, f.length(), paint, Math.max(1, (int) Math.ceil(Layout.getDesiredWidth(f, paint)) + 1))
                .setIncludePad(!two)
                .setLineSpacing(0, two ? TWO_LINE_SPACING : 1f)
                .build();
            tallest = Math.max(tallest, l.getHeight());
        }
        return (int) Math.max(40 * dp, tallest + 8 * dp);
    }

    /** Where the panel is, as a share of the room it has, so it stays at the
     *  same edge when the screen turns. */
    private static void savePosition(SharedPreferences prefs, String prefX, String prefY,
                                     FrameLayout root, View panel) {
        float roomX = Math.max(1, root.getWidth() - panel.getWidth());
        float roomY = Math.max(1, root.getHeight() - panel.getHeight());
        prefs.edit()
            .putFloat(prefX, Math.max(0f, Math.min(1f, panel.getX() / roomX)))
            .putFloat(prefY, Math.max(0f, Math.min(1f, panel.getY() / roomY)))
            .apply();
    }

    /** A button: `label` in TEXT_SP times `k` (KeysSize); `width` 0: as
     *  wide as its words, at least 44 x 40 dp times `k` (the dot). */
    private static TextView button(Activity activity, float dp, float k, CharSequence label, int width) {
        TextView t = new TextView(activity);
        t.setText(label);
        t.setTextColor(TEXT);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP * k);
        t.setGravity(Gravity.CENTER);
        if (twoLines(label)) {
            /* the name over its keys (KeyLabels.BOTH): the newline kept */
            t.setMaxLines(2);
            t.setIncludeFontPadding(false);
            t.setLineSpacing(0, TWO_LINE_SPACING);
        } else {
            t.setSingleLine(true);
        }
        if (width == 0) {
            t.setMinWidth((int) (44 * dp * k));
            t.setMinHeight((int) (40 * dp * k));
            int side = (int) (8 * dp * k);
            t.setPadding(side, 0, side, 0);
        }
        return t;
    }

    static GradientDrawable rounded(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private static int blend(int a, int b, float t) {
        return Color.rgb(
            (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
            (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
            (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
}

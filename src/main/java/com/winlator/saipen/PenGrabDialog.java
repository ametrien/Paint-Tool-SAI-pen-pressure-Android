package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.hardware.input.InputManager;
import android.util.Log;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The screens of PenGrab: one pen touch before SAI starts, the offer to
 * untick Winlator's "Capture pointer on external mouse", and the card over
 * SAI when a pen is taken away while drawing.
 */
public final class PenGrabDialog {
    private static final String TAG = "SaiPen";

    private static boolean noticed = false;

    private PenGrabDialog() {}

    /** The key of the pen + mouse devices connected now, or null when there are none. */
    public static String grabbableKey(Context context) {
        InputManager im = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
        if (im == null) return null;
        List<String> found = new ArrayList<>();
        for (int id : im.getInputDeviceIds()) {
            InputDevice d = im.getInputDevice(id);
            if (d == null || d.isVirtual() || !d.isEnabled()) continue;
            if (PenGrab.grabbable(d.getSources())) found.add(d.getDescriptor());
        }
        return found.isEmpty() ? null : PenGrab.devicesKey(found);
    }

    /**
     * A touch or hover on Pen's own screen: a pen tells whether it comes on
     * the screen or as pen + mouse, so the question before SAI is not needed.
     */
    public static void notice(Context context, SharedPreferences prefs, MotionEvent e) {
        if (noticed || e.getPointerCount() == 0) return;
        int tool = e.getToolType(0);
        if (!PenInput.isPenTool(tool)) return;
        PenGrab.Answer seen = PenGrab.fromEvent(e.getSource(), tool);
        if (seen == null) return;
        /* once per run of the app: the device list is not read for every pen event */
        noticed = true;
        String key = grabbableKey(context);
        if (key == null) return;
        String stored = prefs.getString(PenGrab.PREF_ANSWER, null);
        if (!PenGrab.keep(seen, PenGrab.answerFor(stored, key))) return;
        prefs.edit().putString(PenGrab.PREF_ANSWER, PenGrab.store(key, seen)).apply();
        Log.i(TAG, "pen grab: a pen touch on Pen's screen came " + (seen == PenGrab.Answer.GRABBED ? "as pen + mouse" : "on the screen"));
    }

    /**
     * Before SAI starts. Returns false when SAI may start now; true when a
     * question is up, and start runs once it is answered (never on Back).
     */
    public static boolean beforeStart(Activity a, SharedPreferences prefs, int theme, Runnable start) {
        String key = grabbableKey(a);
        PenGrab.Before b = PenGrab.beforeStart(prefs.getBoolean(PenGrab.PREF_CAPTURE, true), key,
                                               prefs.getString(PenGrab.PREF_ANSWER, null));
        if (b == PenGrab.Before.START) return false;
        Log.i(TAG, "pen grab: a pen + mouse device is connected and the capture is on: " + b);
        if (b == PenGrab.Before.ASK_FOR_A_TOUCH) askForATouch(a, prefs, theme, key, start);
        else offerTheFix(a, prefs, theme, key, start);
        return true;
    }

    private static void askForATouch(Activity a, SharedPreferences prefs, int theme, String key, Runnable start) {
        float dp = a.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (22 * dp);
        box.setPadding(pad, (int) (8 * dp), pad, 0);
        TextView text = new TextView(a);
        text.setText(R.string.saipen_pengrab_check_text);
        text.setTextSize(15);
        box.addView(text);

        TextView square = new TextView(a);
        square.setText(R.string.saipen_pengrab_square);
        square.setGravity(Gravity.CENTER);
        square.setTextSize(15);
        square.setTextColor(0xFF2B8CE6);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x142B8CE6);
        bg.setStroke((int) (2 * dp), 0xFF2B8CE6, 8 * dp, 6 * dp);
        bg.setCornerRadius(10 * dp);
        square.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (170 * dp));
        lp.topMargin = (int) (16 * dp);
        box.addView(square, lp);

        TextView hint = new TextView(a);
        hint.setTextSize(14);
        hint.setTextColor(0xFFC4524C);
        hint.setPadding(0, (int) (8 * dp), 0, 0);
        box.addView(hint);

        AlertDialog d = new AlertDialog.Builder(a, theme)
            .setTitle(R.string.saipen_pengrab_check_title)
            .setView(box)
            .setNegativeButton(R.string.saipen_pengrab_fingers_only, (x, w) -> {
                prefs.edit().putString(PenGrab.PREF_ANSWER, PenGrab.store(key, PenGrab.Answer.FINGERS)).apply();
                Log.i(TAG, "pen grab: only fingers");
                start.run();
            })
            .create();
        boolean[] done = {false};
        java.util.function.Predicate<MotionEvent> look = e -> {
            if (done[0] || e.getPointerCount() == 0) return true;
            PenGrab.Answer seen = PenGrab.fromEvent(e.getSource(), e.getToolType(0));
            if (seen == null) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !PenInput.isPenTool(e.getToolType(0))) {
                    hint.setText(R.string.saipen_pengrab_finger);
                }
                return true;
            }
            done[0] = true;
            prefs.edit().putString(PenGrab.PREF_ANSWER, PenGrab.store(key, seen)).apply();
            Log.i(TAG, "pen grab: the pen touch came " + (seen == PenGrab.Answer.GRABBED ? "as pen + mouse" : "on the screen"));
            d.dismiss();
            if (seen == PenGrab.Answer.GRABBED) offerTheFix(a, prefs, theme, key, start);
            else start.run();
            return true;
        };
        square.setOnTouchListener((v, e) -> look.test(e));
        /* the pen in the air near the square says it as well */
        square.setOnHoverListener((v, e) -> look.test(e));
        square.setOnGenericMotionListener((v, e) -> look.test(e));
        d.show();
    }

    private static void offerTheFix(Activity a, SharedPreferences prefs, int theme, String key, Runnable start) {
        new AlertDialog.Builder(a, theme)
            .setTitle(R.string.saipen_pengrab_fix_title)
            .setMessage(R.string.saipen_pengrab_fix_text)
            .setPositiveButton(R.string.saipen_pengrab_fix_start, (x, w) -> {
                captureOff(prefs);
                start.run();
            })
            .setNeutralButton(R.string.saipen_pengrab_how, (x, w) -> showHow(a, theme))
            .setNegativeButton(R.string.saipen_pengrab_anyway, (x, w) -> {
                prefs.edit().putString(PenGrab.PREF_ANSWER, PenGrab.store(key, PenGrab.Answer.ANYWAY)).apply();
                Log.i(TAG, "pen grab: started anyway, the capture stays on");
                start.run();
            })
            .show();
    }

    /** The steps to untick it by hand. */
    public static void showHow(Activity a, int theme) {
        new AlertDialog.Builder(a, theme)
            .setTitle(R.string.saipen_pengrab_how_title)
            .setMessage(R.string.saipen_pengrab_how_steps)
            .setPositiveButton(android.R.string.ok, null)
            .show();
    }

    /** Winlator's setting off: SettingsFragment and XServerDisplayActivity read this key. */
    public static void captureOff(SharedPreferences prefs) {
        prefs.edit().putBoolean(PenGrab.PREF_CAPTURE, false).apply();
        Log.i(TAG, "pen grab: Capture pointer on external mouse turned off");
    }

    /**
     * Over SAI: a pen came through the captured pointer, so it does nothing
     * there. fixNow lets go of the capture at once (XServerDisplayActivity).
     */
    public static void showOverSai(Activity a, SharedPreferences prefs, Runnable fixNow) {
        int theme = SaiLauncherActivity.DIALOG_THEME;
        String key = grabbableKey(a);
        if (key != null) prefs.edit().putString(PenGrab.PREF_ANSWER, PenGrab.store(key, PenGrab.Answer.GRABBED)).apply();
        new AlertDialog.Builder(a, theme)
            .setTitle(R.string.saipen_pengrab_sai_title)
            .setMessage(R.string.saipen_pengrab_sai_text)
            .setPositiveButton(R.string.saipen_pengrab_fix, (x, w) -> {
                captureOff(prefs);
                fixNow.run();
                new AlertDialog.Builder(a, theme)
                    .setMessage(R.string.saipen_pengrab_fixed)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            })
            .setNeutralButton(R.string.saipen_pengrab_how, (x, w) -> showHow(a, theme))
            .setNegativeButton(R.string.saipen_pengrab_not_now, null)
            .show();
    }
}

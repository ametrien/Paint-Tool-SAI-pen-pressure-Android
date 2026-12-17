package com.winlator.saipen;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.inputcontrols.ExternalController;

import java.util.ArrayList;
import java.util.List;

/**
 * More, "Test a device": the screen around DeviceTest. A pad on the left
 * takes touches; hovers, wheels, sticks and keys are caught for the whole
 * screen; the right side shows what came in and where Pen would send it in
 * SAI. Copy or Share hands the text on; nothing is sent by itself and
 * nothing is kept after the screen closes.
 *
 * Every key is caught here (it would otherwise press this screen's
 * buttons), except Back, which closes the screen as everywhere else.
 */
public final class DeviceTestDialog extends Dialog implements InputManager.InputDeviceListener {
    private static final int[] STEP_TEXT = {
        R.string.saipen_devtest_step_draw, R.string.saipen_devtest_step_hover, R.string.saipen_devtest_step_buttons,
        R.string.saipen_devtest_step_eraser, R.string.saipen_devtest_step_finger, R.string.saipen_devtest_step_keys,
        R.string.saipen_devtest_step_free};
    private static final int[] STEP_TAB = {
        R.string.saipen_devtest_tab_draw, R.string.saipen_devtest_tab_hover, R.string.saipen_devtest_tab_buttons,
        R.string.saipen_devtest_tab_eraser, R.string.saipen_devtest_tab_finger, R.string.saipen_devtest_tab_keys,
        R.string.saipen_devtest_tab_free};
    private static final int ACCENT = 0xFF2B8CE6;

    private final DeviceTest test = new DeviceTest();
    private final long opened = SystemClock.uptimeMillis();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<String> header;
    /** Pen's usual report (Report a problem), added under the device lines; may be null. */
    private String report;
    private InputManager inputManager;
    private TextView stepView, devicesView, logView, nextButton, backButton;
    private final TextView[] tabs = new TextView[DeviceTest.Step.values().length];
    /* the steps seen and left: their tabs get a tick */
    private final boolean[] visited = new boolean[DeviceTest.Step.values().length];
    private ScrollView logScroll;
    private Pad touchPad;
    private boolean refreshPosted = false;

    /** header: the lines that say which Pen this is (version and device). */
    public DeviceTestDialog(Context context, List<String> header) {
        super(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        this.header = header;
        boolean capture = prefs().getBoolean(PenGrab.PREF_CAPTURE, true);
        test.setCaptureOn(capture);
        header.add("Capture pointer on external mouse: " + (capture ? "on" : "off"));
    }

    /** Opened from Report a problem: its usual text goes at the end of this one, one text to send. */
    public DeviceTestDialog withReport(String text) {
        report = text;
        return this;
    }

    @Override
    protected void onCreate(android.os.Bundle saved) {
        super.onCreate(saved);
        Context c = getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dp);

        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF15171A);
        root.setPadding(pad, pad, pad, pad);

        TextView title = text(c, R.string.saipen_report, 20, 0xFFFFFFFF);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView intro = text(c, R.string.saipen_devtest_intro, 13, 0xFF9AA3AD);
        root.addView(intro);
        /* the steps as tabs: tap one to go there */
        LinearLayout tabRow = new LinearLayout(c);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        for (DeviceTest.Step s : DeviceTest.Step.values()) {
            TextView tab = text(c, 0, 14, 0xFFFFFFFF);
            tab.setPadding((int) (12 * dp), (int) (8 * dp), (int) (12 * dp), (int) (8 * dp));
            tab.setFocusable(false);
            tab.setOnClickListener(v -> moveTo(s));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = (int) (6 * dp);
            tabRow.addView(tab, lp);
            tabs[s.ordinal()] = tab;
        }
        android.widget.HorizontalScrollView tabScroll = new android.widget.HorizontalScrollView(c);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.addView(tabRow);
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabLp.topMargin = pad;
        root.addView(tabScroll, tabLp);

        /* what to do now, big, with Back and Next right beside it */
        LinearLayout stepRow = new LinearLayout(c);
        stepRow.setOrientation(LinearLayout.HORIZONTAL);
        stepRow.setGravity(Gravity.CENTER_VERTICAL);
        stepView = text(c, 0, 19, 0xFFFFFFFF);
        stepRow.addView(stepView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        backButton = button(c, R.string.saipen_devtest_back, v -> {
            if (test.step().ordinal() > 0) moveTo(DeviceTest.Step.values()[test.step().ordinal() - 1]);
        });
        stepRow.addView(backButton);
        nextButton = button(c, R.string.saipen_devtest_next, v -> {
            DeviceTest.Step[] all = DeviceTest.Step.values();
            if (test.step().ordinal() + 1 < all.length) moveTo(all[test.step().ordinal() + 1]);
            else copy();   /* the last step's Next is Copy */
        });
        nextButton.setBackground(rounded(ACCENT, dp));
        nextButton.setTextSize(16);
        nextButton.setTypeface(Typeface.DEFAULT_BOLD);
        nextButton.setPadding((int) (22 * dp), (int) (12 * dp), (int) (22 * dp), (int) (12 * dp));
        stepRow.addView(nextButton);
        LinearLayout.LayoutParams stepLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stepLp.topMargin = pad;
        root.addView(stepRow, stepLp);

        /* the rest of the buttons */
        LinearLayout buttons = new LinearLayout(c);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.addView(button(c, R.string.saipen_devtest_clear, v -> touchPad.clear()));
        buttons.addView(button(c, R.string.saipen_devtest_nothing, v -> {
            test.nothingShowed(SystemClock.uptimeMillis() - opened);
            refresh();
        }));
        buttons.addView(button(c, R.string.saipen_report_copy, v -> copy()));
        buttons.addView(button(c, R.string.saipen_devtest_share, v -> share()));
        buttons.addView(button(c, R.string.saipen_devtest_close, v -> dismiss()));
        android.widget.HorizontalScrollView buttonScroll = new android.widget.HorizontalScrollView(c);
        buttonScroll.addView(buttons);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = pad / 2;
        root.addView(buttonScroll, buttonsLp);

        /* the pad and what came in, side by side */
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        bodyLp.topMargin = pad / 2;
        root.addView(body, bodyLp);

        touchPad = new Pad(c);
        touchPad.setBackgroundColor(0xFF22262B);
        touchPad.setGravity(Gravity.CENTER);
        touchPad.setText(R.string.saipen_devtest_pad);
        touchPad.setTextColor(0xFF5C6570);
        touchPad.setTextSize(15);
        touchPad.setPadding(pad, pad, pad, pad);
        LinearLayout left = new LinearLayout(c);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(touchPad, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        /* the colour key: blue pen, purple pen button, red eraser end... */
        TextView legend = text(c, 0, 13, 0xFF9AA3AD);
        legend.setText(legendText(c));
        legend.setPadding(0, pad / 3, 0, 0);
        left.addView(legend);
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        padLp.rightMargin = pad / 2;
        body.addView(left, padLp);

        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        body.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f));
        devicesView = text(c, 0, 13, 0xFFCFD6DD);
        ScrollView devicesScroll = new ScrollView(c);
        devicesScroll.addView(devicesView);
        right.addView(devicesScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.6f));
        TextView logTitle = text(c, R.string.saipen_devtest_log, 13, 0xFF9AA3AD);
        logTitle.setPadding(0, pad / 2, 0, pad / 4);
        right.addView(logTitle);
        logView = text(c, 0, 11, 0xFFFFFFFF);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(false);
        logScroll = new ScrollView(c);
        logScroll.addView(logView);
        right.addView(logScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        Window w = getWindow();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);

        inputManager = (InputManager) c.getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) inputManager.registerInputDeviceListener(this, ui);
        test.start();
        showStep();
        showDevices();
    }

    @Override
    protected void onStop() {
        if (inputManager != null) inputManager.unregisterInputDeviceListener(this);
        ui.removeCallbacksAndMessages(null);
        super.onStop();
    }

    /* ---- what comes in ---- */

    /**
     * The touch pad: every touch on it goes into the record, and is drawn,
     * as thick as it is pressed and in the colour of what touched (pen
     * blue, eraser end red, finger grey, mouse yellow); a ring follows a
     * pen in the air. Seeing the line tells at once whether the pen came
     * through, and with how much pressure (owner, 2026-12-14).
     */
    private final class Pad extends TextView {
        private android.graphics.Bitmap ink;
        private android.graphics.Canvas inkCanvas;
        private final android.graphics.Paint line = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint ring = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.util.SparseArray<float[]> last = new android.util.SparseArray<>();
        private final float dp;
        private float hoverX, hoverY;
        private boolean hovering = false, hoverButton = false;
        private int hoverColor;
        /* what touches or hovers right now, in the top left corner */
        private String label = null;
        private int labelColor;
        private final android.graphics.Paint labelPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Pad(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            line.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            line.setStyle(android.graphics.Paint.Style.STROKE);
            ring.setStyle(android.graphics.Paint.Style.STROKE);
            ring.setStrokeWidth(2 * dp);
            labelPaint.setTextSize(16 * dp);
            labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0) return;
            android.graphics.Bitmap old = ink;
            ink = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            inkCanvas = new android.graphics.Canvas(ink);
            if (old != null) inkCanvas.drawBitmap(old, 0, 0, null);
        }

        void clear() {
            if (ink != null) ink.eraseColor(0);
            last.clear();
            label = null;
            invalidate();
        }

        /** A pen with a side button held draws purple: the button shows. */
        private int color(int tool, int buttons) {
            if (tool == MotionEvent.TOOL_TYPE_STYLUS
                && (PenInput.sideButtonIn(buttons) || PenInput.secondButtonIn(buttons))) return 0xFFC58AF9;
            switch (tool) {
                case MotionEvent.TOOL_TYPE_STYLUS: return 0xFF6EA8FE;
                case MotionEvent.TOOL_TYPE_ERASER: return 0xFFFF6B6B;
                case MotionEvent.TOOL_TYPE_FINGER: return 0xFFB0B8C0;
                case MotionEvent.TOOL_TYPE_MOUSE: return 0xFFFFC857;
                default: return 0xFFFFFFFF;
            }
        }

        /** "Pen \u00b7 button 1", "Eraser end", "Finger": what the corner says. */
        private void say(int tool, int buttons, boolean air) {
            Context c = getContext();
            String what;
            switch (tool) {
                case MotionEvent.TOOL_TYPE_STYLUS: what = c.getString(R.string.saipen_devtest_kind_pen); break;
                case MotionEvent.TOOL_TYPE_ERASER: what = c.getString(R.string.saipen_devtest_eraser_end); break;
                case MotionEvent.TOOL_TYPE_FINGER: what = c.getString(R.string.saipen_devtest_finger); break;
                case MotionEvent.TOOL_TYPE_MOUSE: what = c.getString(R.string.saipen_devtest_kind_mouse); break;
                default: what = "?"; break;
            }
            if (air) what += " \u00b7 " + c.getString(R.string.saipen_devtest_in_air);
            /* one colour and one word for any pen button (owner, 2026-12-14) */
            if (PenInput.sideButtonIn(buttons) || PenInput.secondButtonIn(buttons))
                what += " \u00b7 " + c.getString(R.string.saipen_devtest_pen_button);
            label = what.substring(0, 1).toUpperCase(java.util.Locale.getDefault()) + what.substring(1);
            labelColor = color(tool, buttons);
        }

        private void segment(float[] from, float x, float y, float pressure, int tool, int buttons) {
            if (inkCanvas == null) return;
            line.setColor(color(tool, buttons));
            line.setStrokeWidth(dp * (1f + 10f * Math.max(0f, Math.min(1f, pressure))));
            if (from == null) inkCanvas.drawPoint(x, y, line);
            else inkCanvas.drawLine(from[0], from[1], x, y, line);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            record(e, true);
            hovering = false;
            int action = e.getActionMasked();
            int index = e.getActionIndex();
            say(e.getToolType(index), e.getButtonState(), false);
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                float x = e.getX(index), y = e.getY(index);
                segment(null, x, y, e.getPressure(index), e.getToolType(index), e.getButtonState());
                last.put(e.getPointerId(index), new float[]{x, y});
            } else if (action == MotionEvent.ACTION_MOVE) {
                for (int p = 0; p < e.getPointerCount(); p++) {
                    int id = e.getPointerId(p);
                    float[] from = last.get(id);
                    for (int h = 0; h < e.getHistorySize(); h++) {
                        float x = e.getHistoricalX(p, h), y = e.getHistoricalY(p, h);
                        segment(from, x, y, e.getHistoricalPressure(p, h), e.getToolType(p), e.getButtonState());
                        from = new float[]{x, y};
                    }
                    float x = e.getX(p), y = e.getY(p);
                    segment(from, x, y, e.getPressure(p), e.getToolType(p), e.getButtonState());
                    last.put(id, new float[]{x, y});
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
                last.remove(e.getPointerId(index));
            } else if (action == MotionEvent.ACTION_CANCEL) {
                last.clear();
            }
            invalidate();
            return true;
        }

        /** A hover from the whole screen, in window coordinates. */
        void hover(MotionEvent e) {
            int action = e.getActionMasked();
            boolean over = action == MotionEvent.ACTION_HOVER_ENTER || action == MotionEvent.ACTION_HOVER_MOVE;
            if (action != MotionEvent.ACTION_HOVER_EXIT && !over) return;
            int[] at = new int[2];
            getLocationInWindow(at);
            hoverX = e.getX() - at[0];
            hoverY = e.getY() - at[1];
            hovering = over && hoverX >= 0 && hoverY >= 0 && hoverX < getWidth() && hoverY < getHeight();
            hoverColor = color(e.getToolType(0), e.getButtonState());
            hoverButton = PenInput.sideButtonIn(e.getButtonState()) || PenInput.secondButtonIn(e.getButtonState());
            if (hovering) say(e.getToolType(0), e.getButtonState(), true);
            invalidate();
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            if (ink != null) canvas.drawBitmap(ink, 0, 0, null);
            if (hovering) {
                ring.setColor(hoverColor);
                /* filled while a pen button is held in the air */
                ring.setStyle(hoverButton ? android.graphics.Paint.Style.FILL_AND_STROKE : android.graphics.Paint.Style.STROKE);
                canvas.drawCircle(hoverX, hoverY, 10 * dp, ring);
            }
            if (label != null) {
                labelPaint.setColor(labelColor);
                canvas.drawText(label, 12 * dp, 26 * dp, labelPaint);
            }
        }
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        record(e, false);
        if (touchPad != null) touchPad.hover(e);
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        InputDevice d = e.getDevice();
        if (e.getAction() == KeyEvent.ACTION_DOWN || e.getAction() == KeyEvent.ACTION_UP) {
            DeviceTest.Key k = new DeviceTest.Key();
            k.ms = e.getEventTime() - opened;
            k.deviceId = e.getDeviceId();
            k.device = d != null ? d.getName() : null;
            k.keyCode = e.getKeyCode();
            String name = KeyEvent.keyCodeToString(e.getKeyCode());
            k.keyName = name.startsWith("KEYCODE_") ? name.substring(8) : name;
            k.scanCode = e.getScanCode();
            k.action = e.getAction();
            k.repeat = e.getRepeatCount();
            k.keyboardType = d != null ? d.getKeyboardType() : 0;
            k.gamepad = ExternalController.isGameController(d);
            k.mappedToX = com.winlator.xserver.Keyboard.isMappedKey(e.getKeyCode());
            test.key(k);
            refresh();
        }
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
        return true;
    }

    private void record(MotionEvent e, boolean touch) {
        int i = e.getActionIndex();
        DeviceTest.Motion m = new DeviceTest.Motion();
        m.ms = e.getEventTime() - opened;
        m.deviceId = e.getDeviceId();
        InputDevice d = e.getDevice();
        m.device = d != null ? d.getName() : null;
        m.source = e.getSource();
        /* the pen path looks for a stylus anywhere in the event
         * (TouchpadView.findPenPointer): so does this */
        int tool = e.getToolType(i);
        for (int p = 0; p < e.getPointerCount(); p++) {
            if (PenInput.isPenTool(e.getToolType(p))) {
                tool = e.getToolType(p);
                i = p;
                break;
            }
        }
        m.toolType = tool;
        m.action = e.getActionMasked();
        m.actionButton = e.getActionButton();
        m.buttons = e.getButtonState();
        m.pressure = e.getPressure(i);
        m.tilt = e.getAxisValue(MotionEvent.AXIS_TILT, i);
        m.pointers = e.getPointerCount();
        m.touch = touch;
        test.motion(m);
        PenGrabDialog.notice(getContext(), prefs(), e);
        refresh();
    }

    private android.content.SharedPreferences prefs() {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(getContext());
    }

    /* ---- the screen ---- */

    /** To a step: a heading in the text, a clean pad, the tabs updated. */
    private void moveTo(DeviceTest.Step to) {
        DeviceTest.Step from = test.step();
        if (!test.goTo(to)) return;
        visited[from.ordinal()] = true;
        showStep();
    }

    private void showStep() {
        Context c = getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        DeviceTest.Step s = test.step();
        int n = DeviceTest.Step.values().length;
        stepView.setText(c.getString(R.string.saipen_devtest_step_n, s.ordinal() + 1, n, c.getString(STEP_TEXT[s.ordinal()])));
        for (int i = 0; i < n; i++) {
            String label = (i + 1) + " " + c.getString(STEP_TAB[i]);
            if (visited[i] && i != s.ordinal()) label = "✓ " + label;
            tabs[i].setText(label);
            boolean now = i == s.ordinal();
            tabs[i].setBackground(rounded(now ? ACCENT : 0xFF2A2F35, dp));
            tabs[i].setTextColor(now ? 0xFFFFFFFF : visited[i] ? 0xFFB8E0B0 : 0xFF9AA3AD);
            tabs[i].setTypeface(now ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
        boolean first = s.ordinal() == 0, last = s.ordinal() == n - 1;
        backButton.setVisibility(first ? View.GONE : View.VISIBLE);
        nextButton.setText(last ? R.string.saipen_devtest_copy_report : R.string.saipen_devtest_next);
        refresh();
    }

    private static CharSequence legendText(Context c) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        int[] colors = {0xFF6EA8FE, 0xFFC58AF9, 0xFFFF6B6B, 0xFFB0B8C0, 0xFFFFC857};
        int[] names = {R.string.saipen_devtest_kind_pen, R.string.saipen_devtest_pen_button, R.string.saipen_devtest_eraser_end,
            R.string.saipen_devtest_finger, R.string.saipen_devtest_kind_mouse};
        for (int i = 0; i < colors.length; i++) {
            if (i > 0) b.append("   ");
            int at = b.length();
            b.append("\u25cf ");
            b.setSpan(new android.text.style.ForegroundColorSpan(colors[i]), at, b.length(), 0);
            b.append(c.getString(names[i]));
        }
        return b;
    }

    private static android.graphics.drawable.GradientDrawable rounded(int color, float dp) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(10 * dp);
        return g;
    }

    /** One device as Android sees it, for the list and the text. */
    private static final class Seen {
        String name, report;
        DeviceTest.Connection connection;
        List<DeviceTest.Kind> kinds;
        boolean pressure;
    }

    private List<Seen> seen() {
        List<Seen> all = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null) continue;
            Seen s = new Seen();
            List<String> axes = new ArrayList<>();
            for (InputDevice.MotionRange r : d.getMotionRanges()) {
                String name = MotionEvent.axisToString(r.getAxis());
                if (name.startsWith("AXIS_")) name = name.substring(5);
                String a = DeviceTest.axis(name, r.getMin(), r.getMax());
                if (!axes.contains(a)) axes.add(a);
                if (r.getAxis() == MotionEvent.AXIS_PRESSURE && r.getMax() > r.getMin()) s.pressure = true;
            }
            boolean external = android.os.Build.VERSION.SDK_INT >= 29 && d.isExternal();
            boolean bluetooth = false;
            if (external) {
                /* only whether there is one: the address itself is never
                 * kept. Hidden in the SDK (Android 14+), so asked by name;
                 * where Android refuses, the device stays "plugged in or
                 * wireless", which is still true. */
                try {
                    bluetooth = InputDevice.class.getMethod("getBluetoothAddress").invoke(d) != null;
                } catch (Throwable ignored) {
                }
            }
            boolean gamepad = ExternalController.isGameController(d);
            s.name = DeviceTest.cleanName(d.getName());
            s.connection = DeviceTest.connection(d.isVirtual(), external, bluetooth);
            s.kinds = DeviceTest.kinds(d.getSources(), d.getKeyboardType(), gamepad);
            s.report = DeviceTest.describeDevice(d.getName(), d.getVendorId(), d.getProductId(), d.getSources(),
                d.getKeyboardType(), s.connection, gamepad, axes);
            all.add(s);
        }
        /* plugged in and Bluetooth first: the device a report is about */
        java.util.Collections.sort(all, (a, b) -> Integer.compare(order(a.connection), order(b.connection)));
        return all;
    }

    private static int order(DeviceTest.Connection c) {
        switch (c) {
            case BLUETOOTH: return 0;
            case PLUGGED_IN: return 1;
            case BUILT_IN: return 2;
            default: return 3;
        }
    }

    private String word(DeviceTest.Connection c) {
        switch (c) {
            case BLUETOOTH: return getContext().getString(R.string.saipen_devtest_conn_bluetooth);
            case PLUGGED_IN: return getContext().getString(R.string.saipen_devtest_conn_plugged);
            case BUILT_IN: return getContext().getString(R.string.saipen_devtest_conn_builtin);
            default: return getContext().getString(R.string.saipen_devtest_conn_virtual);
        }
    }

    private String word(DeviceTest.Kind k) {
        int[] res = {R.string.saipen_devtest_kind_pen, R.string.saipen_devtest_kind_touchscreen, R.string.saipen_devtest_kind_mouse,
            R.string.saipen_devtest_kind_touchpad, R.string.saipen_devtest_kind_keyboard, R.string.saipen_devtest_kind_controller,
            R.string.saipen_devtest_kind_buttons};
        return getContext().getString(res[k.ordinal()]);
    }

    /** The list: what each device is, where it is connected, whether it
     *  has pressure. The tablet's own sensors and buttons (nothing to
     *  draw or type with) are only counted here; the text keeps them all. */
    private void showDevices() {
        Context c = getContext();
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        b.append(c.getString(R.string.saipen_devtest_devices));
        int hidden = 0;
        for (Seen s : seen()) {
            if (s.kinds.isEmpty() || (s.connection == DeviceTest.Connection.BUILT_IN && s.kinds.equals(
                    java.util.Collections.singletonList(DeviceTest.Kind.BUTTONS)))) {
                hidden++;
                continue;
            }
            b.append("\n\n");
            int at = b.length();
            b.append(s.name);
            b.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), at, b.length(), 0);
            b.setSpan(new android.text.style.ForegroundColorSpan(0xFFFFFFFF), at, b.length(), 0);
            List<String> kinds = new ArrayList<>();
            for (DeviceTest.Kind k : s.kinds) kinds.add(word(k));
            b.append("\n").append(word(s.connection)).append(" · ")
             .append(c.getString(R.string.saipen_devtest_seen_as, String.join(" + ", kinds)));
            /* a finger's "pressure" is only how much skin touches: pens only */
            if (s.kinds.contains(DeviceTest.Kind.PEN)) {
                b.append(" · ").append(c.getString(s.pressure ? R.string.saipen_devtest_pressure_yes : R.string.saipen_devtest_pressure_no));
            }
        }
        if (hidden > 0) b.append("\n\n").append(c.getResources().getQuantityString(R.plurals.saipen_devtest_hidden, hidden, hidden));
        devicesView.setText(b);
    }

    /** At most ten times a second: a pen sends a hundred events or more. */
    private void refresh() {
        if (refreshPosted) return;
        refreshPosted = true;
        ui.postDelayed(() -> {
            refreshPosted = false;
            /* the newest at the bottom, as the text reads */
            StringBuilder b = new StringBuilder();
            for (String l : test.lines()) b.append(l).append('\n');
            logView.setText(b.toString());
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        }, 100);
    }

    private String fullText() {
        List<String> lines = new ArrayList<>();
        for (Seen s : seen()) lines.add(s.report);
        String text = test.text(header, lines);
        return report == null ? text : text + "\n\n" + report;
    }

    private void copy() {
        ClipboardManager cb = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("Pen", fullText()));
        Toast.makeText(getContext(), R.string.saipen_report_copied, Toast.LENGTH_LONG).show();
    }

    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Pen: Report a problem");
        send.putExtra(Intent.EXTRA_TEXT, fullText());
        try {
            getContext().startActivity(Intent.createChooser(send, getContext().getString(R.string.saipen_devtest_share)));
        } catch (android.content.ActivityNotFoundException ignored) {
            copy();
        }
    }

    /* ---- devices coming and going ---- */

    @Override
    public void onInputDeviceAdded(int deviceId) {
        noteDevice("connected", deviceId);
    }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        noteDevice("disconnected", deviceId);
    }

    @Override
    public void onInputDeviceChanged(int deviceId) {
        showDevices();
    }

    private void noteDevice(String what, int deviceId) {
        InputDevice d = InputDevice.getDevice(deviceId);
        test.deviceNote(SystemClock.uptimeMillis() - opened, d != null ? d.getName() : "device " + deviceId, what);
        showDevices();
        refresh();
    }

    /* ---- small views ---- */

    private static TextView text(Context c, int res, float size, int color) {
        TextView t = new TextView(c);
        if (res != 0) t.setText(res);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private static TextView button(Context c, int res, View.OnClickListener click) {
        float dp = c.getResources().getDisplayMetrics().density;
        TextView b = text(c, res, 14, 0xFFFFFFFF);
        b.setBackgroundResource(R.drawable.saipen_row);
        b.setPadding((int) (14 * dp), (int) (10 * dp), (int) (14 * dp), (int) (10 * dp));
        b.setOnClickListener(click);
        /* not focusable: a keyboard's Space or Enter must not press it */
        b.setFocusable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = (int) (8 * dp);
        b.setLayoutParams(lp);
        return b;
    }
}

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

    private final DeviceTest test = new DeviceTest();
    private final long opened = SystemClock.uptimeMillis();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<String> header;
    private InputManager inputManager;
    private TextView stepView, devicesView, logView, nextButton;
    private ScrollView logScroll;
    private boolean refreshPosted = false;

    /** header: the lines that say which Pen this is (version and device). */
    public DeviceTestDialog(Context context, List<String> header) {
        super(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        this.header = header;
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

        TextView title = text(c, R.string.saipen_devtest, 20, 0xFFFFFFFF);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView intro = text(c, R.string.saipen_devtest_intro, 13, 0xFF9AA3AD);
        root.addView(intro);
        stepView = text(c, 0, 16, 0xFF6EA8FE);
        stepView.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(stepView);

        /* the buttons */
        LinearLayout buttons = new LinearLayout(c);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        nextButton = button(c, R.string.saipen_devtest_next, v -> {
            if (test.nextStep()) showStep();
        });
        buttons.addView(nextButton);
        buttons.addView(button(c, R.string.saipen_devtest_nothing, v -> {
            test.nothingShowed(SystemClock.uptimeMillis() - opened);
            refresh();
        }));
        buttons.addView(button(c, R.string.saipen_report_copy, v -> copy()));
        buttons.addView(button(c, R.string.saipen_devtest_share, v -> share()));
        buttons.addView(button(c, R.string.saipen_devtest_close, v -> dismiss()));
        android.widget.HorizontalScrollView buttonScroll = new android.widget.HorizontalScrollView(c);
        buttonScroll.addView(buttons);
        root.addView(buttonScroll);

        /* the pad and what came in, side by side */
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        bodyLp.topMargin = pad / 2;
        root.addView(body, bodyLp);

        Pad touchPad = new Pad(c);
        touchPad.setBackgroundColor(0xFF22262B);
        touchPad.setGravity(Gravity.CENTER);
        touchPad.setText(R.string.saipen_devtest_pad);
        touchPad.setTextColor(0xFF5C6570);
        touchPad.setTextSize(15);
        touchPad.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        padLp.rightMargin = pad / 2;
        body.addView(touchPad, padLp);

        LinearLayout right = new LinearLayout(c);
        right.setOrientation(LinearLayout.VERTICAL);
        body.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f));
        devicesView = text(c, 0, 11, 0xFFCFD6DD);
        devicesView.setTypeface(Typeface.MONOSPACE);
        ScrollView devicesScroll = new ScrollView(c);
        devicesScroll.addView(devicesView);
        right.addView(devicesScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.35f));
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

    /** The touch pad: every touch on it goes into the record. */
    private final class Pad extends TextView {
        Pad(Context c) {
            super(c);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            record(e, true);
            return true;
        }
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        record(e, false);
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
        refresh();
    }

    /* ---- the screen ---- */

    private void showStep() {
        DeviceTest.Step s = test.step();
        stepView.setText(getContext().getString(R.string.saipen_devtest_step_n, s.ordinal() + 1,
            DeviceTest.Step.values().length, getContext().getString(STEP_TEXT[s.ordinal()])));
        boolean last = s.ordinal() == DeviceTest.Step.values().length - 1;
        nextButton.setEnabled(!last);
        nextButton.setAlpha(last ? 0.4f : 1f);
        refresh();
    }

    private void showDevices() {
        StringBuilder b = new StringBuilder(getContext().getString(R.string.saipen_devtest_devices)).append('\n');
        for (String d : devices()) b.append("• ").append(d).append('\n');
        devicesView.setText(b.toString().trim());
    }

    /** At most ten times a second: a pen sends a hundred events or more. */
    private void refresh() {
        if (refreshPosted) return;
        refreshPosted = true;
        ui.postDelayed(() -> {
            refreshPosted = false;
            List<String> lines = test.lines();
            /* the newest at the bottom, as the text reads */
            StringBuilder b = new StringBuilder();
            for (String l : lines) b.append(l).append('\n');
            logView.setText(b.toString());
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        }, 100);
    }

    /** Every input device, real ones first. */
    private List<String> devices() {
        List<String> real = new ArrayList<>(), virtual = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null) continue;
            List<String> axes = new ArrayList<>();
            for (InputDevice.MotionRange r : d.getMotionRanges()) {
                String name = MotionEvent.axisToString(r.getAxis());
                if (name.startsWith("AXIS_")) name = name.substring(5);
                String a = DeviceTest.axis(name, r.getMin(), r.getMax());
                if (!axes.contains(a)) axes.add(a);
            }
            String line = DeviceTest.describeDevice(d.getName(), d.getVendorId(), d.getProductId(), d.getSources(),
                d.getKeyboardType(), d.isVirtual(), ExternalController.isGameController(d), axes);
            (d.isVirtual() ? virtual : real).add(line);
        }
        real.addAll(virtual);
        return real;
    }

    private String fullText() {
        return test.text(header, devices());
    }

    private void copy() {
        ClipboardManager cb = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("Pen", fullText()));
        Toast.makeText(getContext(), R.string.saipen_report_copied, Toast.LENGTH_LONG).show();
    }

    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Pen: Test a device");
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

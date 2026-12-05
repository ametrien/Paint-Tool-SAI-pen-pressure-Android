package com.winlator.saipen;

import android.util.Log;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import com.winlator.xserver.XKeycode;
import com.winlator.xserver.XServer;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A game controller's buttons over SAI, as set under Gestures: a small pad
 * such as the 8BitDo Micro as a shortcut remote. A key goes down with the
 * button and up with it, so a button can hold Space (the hand) or Ctrl as
 * long as it is held; every other action runs when the button goes down,
 * a click where the cursor is.
 *
 * A button set to Nothing is not taken: it goes on to Winlator's gamepad
 * code, as every button did before.
 *
 * Main thread only, like the key and motion events.
 */
public final class ControllerButtons {
    private static final String TAG = "SaiPen";

    private final XServer xServer;
    /* the keys each button holds down now */
    private final Map<Gestures.Input, List<XKeycode>> held = new EnumMap<>(Gestures.Input.class);
    /* the D-pad's last position, per controller (device id) */
    private final SparseArray<ControllerKeys.HatState> hats = new SparseArray<>();
    /* the analog triggers' last position, per controller */
    private final SparseArray<ControllerKeys.TriggerState> triggers = new SparseArray<>();
    /* controllers that send L2 and R2 as keys: their trigger axes are left alone */
    private final android.util.SparseBooleanArray triggerKeys = new android.util.SparseBooleanArray();

    /**
     * window: a view of SAI's window. Once another window has the focus (a
     * dialog such as the settings over SAI, the notification shade, another
     * app beside it), the controller's events go there: a button let go
     * meanwhile never reached us, and a D-pad direction set to Shift stayed
     * down in SAI. So everything is let go when SAI's window loses the focus.
     */
    public ControllerButtons(XServer xServer, android.view.View window) {
        this.xServer = xServer;
        window.getViewTreeObserver().addOnWindowFocusChangeListener(hasFocus -> {
            if (!hasFocus) releaseAll();
        });
    }

    /** A key event from a game controller; true if it was taken. */
    public boolean onKey(KeyEvent event) {
        if (ControllerKeys.isTriggerKey(event.getKeyCode())) triggerKeys.put(event.getDeviceId(), true);
        Gestures.Input in = ControllerKeys.input(event.getKeyCode());
        if (in == null) return false;
        int action = event.getAction();
        if (action == KeyEvent.ACTION_UP) {
            if (held.containsKey(in)) {
                up(in);
                return true;
            }
            return isSet(in);
        }
        if (action != KeyEvent.ACTION_DOWN || !isSet(in)) return false;
        if (event.getRepeatCount() == 0) down(in);
        return true;
    }

    /**
     * True: this D-pad key from a game controller is for a set D-pad row,
     * so it must not go to SAI's keyboard first. A pad that Android also
     * calls a typing keyboard (KeyboardKeys) had its D-pad keys sent to SAI
     * as arrows, past the rows, while its other buttons (gamepad buttons)
     * reached them: the 8BitDo Micro's D-pad did nothing (2026-12-05). A row
     * left at Nothing changes nothing: the arrows still go to SAI.
     */
    public boolean takesFirst(KeyEvent event) {
        int code = event.getKeyCode();
        if (!ControllerKeys.isDpad(code)) return false;
        InputDevice device = event.getDevice();
        if (device == null || !com.winlator.inputcontrols.ExternalController.isGameController(device)) return false;
        Gestures.Input in = ControllerKeys.input(code);
        return isSet(in) || held.containsKey(in);
    }

    /** A motion event: the D-pad of a pad that sends it as a hat; true if taken. */
    public boolean onMotion(MotionEvent event) {
        if (!event.isFromSource(InputDevice.SOURCE_JOYSTICK) || event.getActionMasked() != MotionEvent.ACTION_MOVE)
            return false;
        boolean anySet = isSet(Gestures.Input.PAD_UP) || isSet(Gestures.Input.PAD_DOWN)
            || isSet(Gestures.Input.PAD_LEFT) || isSet(Gestures.Input.PAD_RIGHT);
        ControllerKeys.HatState hat = hats.get(event.getDeviceId());
        if (hat == null) {
            hat = new ControllerKeys.HatState();
            hats.put(event.getDeviceId(), hat);
        }
        apply(hat.move(
            ControllerKeys.padAxis(event.getAxisValue(MotionEvent.AXIS_HAT_X), event.getAxisValue(MotionEvent.AXIS_X)),
            ControllerKeys.padAxis(event.getAxisValue(MotionEvent.AXIS_HAT_Y), event.getAxisValue(MotionEvent.AXIS_Y))));
        /* L2 and R2 of a pad that sends them only as axes; the event still
           goes on to Winlator's gamepad code unless a D-pad row is set */
        if (!triggerKeys.get(event.getDeviceId())) {
            ControllerKeys.TriggerState t = triggers.get(event.getDeviceId());
            if (t == null) {
                t = new ControllerKeys.TriggerState();
                triggers.put(event.getDeviceId(), t);
            }
            apply(t.move(
                Math.max(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE)),
                Math.max(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))));
        }
        return anySet;
    }

    private void apply(List<ControllerKeys.Change> changes) {
        for (ControllerKeys.Change c : changes) {
            if (!c.down) {
                if (held.containsKey(c.input)) up(c.input);
            }
            else if (isSet(c.input)) down(c.input);
        }
    }

    /**
     * Lets go of every key a button holds (SAI's view going away), and
     * forgets where each D-pad was: a direction let go while SAI Pen was
     * away never reaches it, and the first press of that direction after
     * coming back looked like no change and did nothing.
     */
    public void releaseAll() {
        for (Gestures.Input in : new java.util.ArrayList<>(held.keySet())) up(in);
        hats.clear();
        triggers.clear();
    }

    private static Gestures.Action action(Gestures.Input in) {
        GestureActions g = GestureActions.current();
        return g == null ? null : g.action(in);
    }

    private static boolean isSet(Gestures.Input in) {
        Gestures.Action a = action(in);
        return a != null && a.type != Gestures.Type.NONE;
    }

    /*
     * Each button counts as down once until it goes up, whatever it does: a
     * pad that sends its D-pad both as keys and as the hat would otherwise
     * run a toggle (on-screen keys, SAI Pen's keyboard) twice per press,
     * showing and hiding it at once, as if nothing happened.
     */
    private void down(Gestures.Input in) {
        if (held.containsKey(in)) return;
        Gestures.Action a = action(in);
        if (a == null) return;
        Log.i(TAG, "controller " + in.id + ": " + a);
        if (a.type == Gestures.Type.KEY) {
            List<XKeycode> keys = KeyPresses.keys(a.keys);
            KeyPresses.pressAll(xServer, keys);
            held.put(in, keys);
            return;
        }
        held.put(in, java.util.Collections.emptyList());
        GestureActions g = GestureActions.current();
        if (g != null) g.run(in, xServer.pointer.getX(), xServer.pointer.getY(), true, true);
    }

    private void up(Gestures.Input in) {
        List<XKeycode> keys = held.remove(in);
        if (keys != null) KeyPresses.releaseAll(xServer, keys);
    }
}

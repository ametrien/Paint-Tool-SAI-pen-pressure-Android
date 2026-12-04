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

    public ControllerButtons(XServer xServer) {
        this.xServer = xServer;
    }

    /** A key event from a game controller; true if it was taken. */
    public boolean onKey(KeyEvent event) {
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
        List<ControllerKeys.Change> changes = hat.move(event.getAxisValue(MotionEvent.AXIS_HAT_X),
                                                       event.getAxisValue(MotionEvent.AXIS_HAT_Y));
        for (ControllerKeys.Change c : changes) {
            if (!c.down) {
                if (held.containsKey(c.input)) up(c.input);
            }
            else if (isSet(c.input)) down(c.input);
        }
        return anySet;
    }

    /** Lets go of every key a button holds (SAI's view going away). */
    public void releaseAll() {
        for (Gestures.Input in : new java.util.ArrayList<>(held.keySet())) up(in);
    }

    private static Gestures.Action action(Gestures.Input in) {
        GestureActions g = GestureActions.current();
        return g == null ? null : g.action(in);
    }

    private static boolean isSet(Gestures.Input in) {
        Gestures.Action a = action(in);
        return a != null && a.type != Gestures.Type.NONE;
    }

    private void down(Gestures.Input in) {
        Gestures.Action a = action(in);
        if (a == null) return;
        Log.i(TAG, "controller " + in.id + ": " + a);
        if (a.type == Gestures.Type.KEY) {
            if (held.containsKey(in)) return;
            List<XKeycode> keys = KeyPresses.keys(a.keys);
            KeyPresses.pressAll(xServer, keys);
            held.put(in, keys);
            return;
        }
        GestureActions g = GestureActions.current();
        if (g != null) g.run(in, xServer.pointer.getX(), xServer.pointer.getY(), true, true);
    }

    private void up(Gestures.Input in) {
        List<XKeycode> keys = held.remove(in);
        if (keys != null) KeyPresses.releaseAll(xServer, keys);
    }
}

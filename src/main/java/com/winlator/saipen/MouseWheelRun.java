package com.winlator.saipen;

import android.util.Log;

import com.winlator.xserver.Pointer;
import com.winlator.xserver.XKeycode;
import com.winlator.xserver.XServer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One notch of a mouse's wheel over SAI, done as set under Gestures
 * (MouseWheel picks the input): to SAI as it is, SAI's zoom, the canvas
 * moved, nothing, or a key combination.
 *
 * A key for Ctrl+wheel must reach SAI without the Ctrl that is held for
 * the wheel, or "]" would be Ctrl+]. So the held modifier is let go in X
 * while the keys go down and up, and pressed again after, if it is still
 * held then: on the tablet's keyboard (hardwareKey, from Winlator's
 * Keyboard) or as one of SAI Pen's held keys (KeyPresses). Notches that
 * come meanwhile wait their turn, at most MouseWheel.QUEUE_MAX, and still
 * count as the modifier's row.
 *
 * Main thread only, like the mouse events and KeyPresses.
 */
public final class MouseWheelRun {
    private static final String TAG = "SaiPen";

    /** Where a control line for our DLL goes (PenSampleSender.sendControl). */
    public interface Control {
        void send(String line);
    }

    /* modifier keys held on the tablet's own keyboard, by X keycode id */
    private static final Set<Byte> HARDWARE = new HashSet<>();

    /** Winlator's Keyboard: a key of the tablet's keyboard went down or up. */
    public static void hardwareKey(byte xKeycode, boolean down) {
        if (down) HARDWARE.add(xKeycode);
        else HARDWARE.remove(xKeycode);
    }

    private final XServer xServer;
    private final Control control;
    /* the keys of notches waiting for their turn */
    private final ArrayDeque<List<XKeycode>> waiting = new ArrayDeque<>();
    private boolean pressing;
    /* the modifier of the notches being pressed (MouseWheel.CTRL...), 0 for
       none: let go in X for their keys, or let go by the keys themselves */
    private int letGo;

    public MouseWheelRun(XServer xServer, Control control) {
        this.xServer = xServer;
        this.control = control;
    }

    private final MouseWheel.Notches notches = new MouseWheel.Notches();

    /** One scroll event's AXIS_VSCROLL: as many notches as it makes. */
    public void scroll(float amount) {
        int n = notches.add(amount);
        for (int i = 0; i < Math.abs(n); i++) notch(n > 0);
    }

    /** One notch, up (away from the person) or down. */
    public void notch(boolean up) {
        int mods = xServer.keyboard.getModifiersMask().getBits();
        if (letGo != 0 && stillHeld(letGo)) mods |= letGo;
        Gestures.Input in = MouseWheel.input(up, mods);
        GestureActions g = GestureActions.current();
        Gestures.Action a = in == null || g == null ? null : g.action(in);
        if (a == null || a.type == Gestures.Type.SAI_WHEEL) {
            Pointer.Button b = up ? Pointer.Button.BUTTON_SCROLL_UP : Pointer.Button.BUTTON_SCROLL_DOWN;
            xServer.injectPointerButtonPress(b);
            xServer.injectPointerButtonRelease(b);
            return;
        }
        switch (a.type) {
            case ZOOM:
                control.send(PenWire.zoomLine(up ? 1 : -1));
                break;
            case MOVE_CANVAS:
                control.send(PenWire.scrollLine(0, up ? PenWire.NOTCH : -PenWire.NOTCH));
                break;
            case KEY:
                Log.i(TAG, "wheel " + in.id + ": " + a);
                keys(MouseWheel.modifier(in), KeyPresses.keys(a.keys));
                break;
            case NONE:
            default:
                break;
        }
    }

    private void keys(int modifier, List<XKeycode> keys) {
        if (pressing) {
            if (waiting.size() < MouseWheel.QUEUE_MAX) waiting.add(keys);
            return;
        }
        letGo = modifier;
        /* a combination with that modifier in it (Ctrl+wheel -> Ctrl+Z)
           presses and lets go of it itself */
        if (modifier != 0 && !keys.contains(modifierKeys(modifier).get(0))) {
            for (XKeycode k : modifierKeys(modifier)) xServer.injectKeyRelease(k);
        }
        waiting.add(keys);
        next();
    }

    private void next() {
        List<XKeycode> keys = waiting.poll();
        if (keys == null) {
            pressing = false;
            pressAgain();
            return;
        }
        pressing = true;
        KeyPresses.pressOnce(xServer, keys, this::next);
    }

    /* the modifier let go for the keys, down again if it is still held */
    private void pressAgain() {
        if (letGo == 0) return;
        for (XKeycode k : modifierKeys(letGo)) {
            if (HARDWARE.contains(k.id) || KeyPresses.isDown(k)) xServer.injectKeyPress(k);
        }
        letGo = 0;
    }

    private static boolean stillHeld(int modifier) {
        for (XKeycode k : modifierKeys(modifier)) if (HARDWARE.contains(k.id) || KeyPresses.isDown(k)) return true;
        return false;
    }

    private static List<XKeycode> modifierKeys(int modifier) {
        List<XKeycode> l = new ArrayList<>(2);
        switch (modifier) {
            case MouseWheel.CTRL: l.add(XKeycode.KEY_CTRL_L); l.add(XKeycode.KEY_CTRL_R); break;
            case MouseWheel.SHIFT: l.add(XKeycode.KEY_SHIFT_L); l.add(XKeycode.KEY_SHIFT_R); break;
            case MouseWheel.ALT: l.add(XKeycode.KEY_ALT_L); l.add(XKeycode.KEY_ALT_R); break;
            default: break;
        }
        return l;
    }
}

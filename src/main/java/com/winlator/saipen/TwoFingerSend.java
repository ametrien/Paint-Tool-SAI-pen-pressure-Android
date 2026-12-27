package com.winlator.saipen;

import com.winlator.xserver.Pointer;
import com.winlator.xserver.XKeycode;
import com.winlator.xserver.XServer;

/**
 * Two fingers' zoom as a mouse's wheel and move as arrow keys, for the ways that do not go
 * through our DLL (TwoFingerWays): if its lines do not arrive, these still do.
 *
 * Main thread only, and never while holding ZoomPacer. THE TRAP: a wheel or a key takes
 * the X server's window lock, and the X server's thread can hold that lock while it waits
 * for ZoomPacer (TouchpadView, onUpdateWindowContent): Pen would stand still for good.
 */
public final class TwoFingerSend {
    private TwoFingerSend() {}

    /** A pinch's steps (+ in, - out) as a mouse's wheel. */
    public static void wheel(XServer xServer, int steps) {
        /* SAI's "reverse the wheel's zoom" option turns these round too */
        int n = GestureActions.pinchSteps(steps);
        Pointer.Button b = n > 0 ? Pointer.Button.BUTTON_SCROLL_UP : Pointer.Button.BUTTON_SCROLL_DOWN;
        for (int i = 0; i < Math.abs(n); i++) {
            xServer.injectPointerButtonPress(b);
            xServer.injectPointerButtonRelease(b);
        }
    }

    /** One press of the arrow key our DLL would press for this X wheel button (TwoFingerGesture.WHEEL_...). */
    public static void arrow(XServer xServer, int button) {
        switch (button) {
            case TwoFingerGesture.WHEEL_UP: tap(xServer, XKeycode.KEY_UP); break;
            case TwoFingerGesture.WHEEL_DOWN: tap(xServer, XKeycode.KEY_DOWN); break;
            case TwoFingerGesture.WHEEL_LEFT: tap(xServer, XKeycode.KEY_LEFT); break;
            case TwoFingerGesture.WHEEL_RIGHT: tap(xServer, XKeycode.KEY_RIGHT); break;
            default: break;
        }
    }

    private static void tap(XServer xServer, XKeycode key) {
        KeyPresses.press(xServer, key);
        KeyPresses.release(xServer, key);
    }
}

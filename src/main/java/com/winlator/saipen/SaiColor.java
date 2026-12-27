package com.winlator.saipen;

import android.os.SystemClock;
import android.util.Log;

import com.winlator.xserver.Drawable;
import com.winlator.xserver.Pointer;
import com.winlator.xserver.Window;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import com.winlator.saipen.SaiColorHand.Result;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Gives SAI a colour the way a hand does: a click on the hue in SAI's colour
 * wheel, then one on the shade in its square (SaiColorHand; SaiColorWheel
 * finds both in the picture of SAI's window, which Pen draws anyway). For the
 * pipette of the reference window (ReferencePanel). Nothing of SAI's memory
 * or code is read or changed.
 *
 * The wheel is often scrolled out of SAI's column of panels while one draws.
 * Then the column's scroll bar (SaiScrollBar) is dragged up, and back
 * afterwards; SAI does not scroll this column with the mouse wheel.
 *
 * A click never lands on the canvas: where to click is read from the screen
 * just before, the window there must be the one the wheel is in, and the
 * pointer moves and presses in one go, so that a pen moving over SAI at the
 * same time cannot come between.
 */
final class SaiColor {
    private static final String TAG = "SaiPen";

    private static final int PRESS_MS = 40, LOOK_MS = SaiColorHand.LOOK_MS;
    /** Dragging the scroll bar: steps, the time for each, and how long SAI
     *  may take to follow. */
    private static final int DRAG_STEPS = 4, STEP_MS = 16, FOLLOW_MS = 800;

    private static final ExecutorService worker = Guard.worker("SaiPenColor", 1, Thread.NORM_PRIORITY, null);
    private static final AtomicInteger asked = new AtomicInteger();

    private SaiColor() {}

    /** SAI's colour becomes `rgb`; `done` hears how it went, on another
     *  thread. Of several asked for at once, only the last is done. */
    static void set(XServer x, int rgb, Consumer<Result> done) {
        final int mine = asked.incrementAndGet();
        worker.execute(() -> {
            if (mine != asked.get()) return;
            long t0 = SystemClock.uptimeMillis();
            Result r = Result.NOT_TAKEN;
            try {
                r = work(x, rgb & 0xFFFFFF);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            finally {
                Log.i(TAG, String.format("colour %06x for SAI: %s in %d ms", rgb & 0xFFFFFF, r, SystemClock.uptimeMillis() - t0));
                done.accept(r);
            }
        });
    }

    private static Result work(XServer x, int rgb) throws InterruptedException {
        Shot s = find(x);
        if (s != null && s.wheel.whole) return take(s, rgb);
        /* scrolled away: SAI's column is on the right, or on the left (its Window menu) */
        for (boolean right : new boolean[] {true, false}) {
            Column c = Column.up(x, right);
            if (c == null) continue;
            try {
                s = find(x);
                if (s != null && s.wheel.whole) return take(s, rgb);
            }
            finally {
                c.back(x);
            }
        }
        return s == null ? Result.NO_WHEEL : take(s, rgb);
    }

    private static Result take(Shot s, int rgb) throws InterruptedException {
        return SaiColorHand.take(s.wheel, s.w, s.h, rgb, s);
    }

    // ---- SAI's windows ------------------------------------------------------

    /** The part of a window with the colour wheel in it. */
    private static final class Shot implements SaiColorHand.Screen {
        final XServer server;
        final Window window;
        final int x, y, w, h;
        final SaiColorWheel wheel;

        Shot(XServer server, Window window, int x, int y, int w, int h, SaiColorWheel wheel) {
            this.server = server;
            this.window = window;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.wheel = wheel;
        }

        @Override public int[] look() {
            return pixels(server, window, x, y, w, h);
        }

        @Override public boolean click(SaiColorWheel.Spot at) throws InterruptedException {
            return SaiColor.click(server, window, x + at.x, y + at.y);
        }

        @Override public long now() {
            return SystemClock.uptimeMillis();
        }

        @Override public void pause(int ms) throws InterruptedException {
            Thread.sleep(ms);
        }
    }

    /** The wheel in SAI's windows, the front ones first. */
    private static Shot find(XServer x) {
        for (Window win : windows(x)) {
            int w = win.getWidth(), h = win.getHeight();
            int[] px = pixels(x, win, 0, 0, w, h);
            SaiColorWheel k = px == null ? null : SaiColorWheel.find(px, w, h);
            if (k == null) continue;
            int x0 = Math.max(0, (int) (k.cx - k.radius) - 2), y0 = Math.max(0, (int) (k.cy - k.radius) - 2);
            int x1 = Math.min(w, (int) (k.cx + k.radius) + 3), y1 = Math.min(h, (int) (k.cy + k.radius) + 3);
            return new Shot(x, win, x0, y0, x1 - x0, y1 - y0, k.in(x0, y0));
        }
        return null;
    }

    /** Every window on the screen that has a picture, the front ones first. */
    private static List<Window> windows(XServer x) {
        List<Window> l = new ArrayList<>();
        try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER)) {
            collect(x.windowManager.rootWindow, l);
        }
        return l;
    }

    private static void collect(Window parent, List<Window> into) {
        List<Window> c = parent.getChildren();
        for (int i = c.size() - 1; i >= 0; i--) {
            Window w = c.get(i);
            if (!w.attributes.isMapped()) continue;
            collect(w, into);
            if (w.getContent() != null && w.getWidth() >= 2 * SaiColorWheel.RADIUS_MIN && w.getHeight() >= 2 * SaiColorWheel.RADIUS_MIN) into.add(w);
        }
    }

    /** A part of the window's picture, 0xRRGGBB; null when it has none now
     *  or is no longer that large. */
    private static int[] pixels(XServer x, Window win, int px, int py, int w, int h) {
        if (w <= 0 || h <= 0) return null;
        int[] out = new int[w * h];
        try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.DRAWABLE_MANAGER)) {
            Drawable d = win.getContent();
            if (d == null || px + w > d.width || py + h > d.height) return null;
            synchronized (d.renderLock) {
                ByteBuffer data = d.getData();
                if (data == null) return null;
                int stride = Math.max(d.width, data.capacity() / 4 / d.height);
                IntBuffer ib = data.duplicate().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
                for (int y = 0; y < h; y++) {
                    ib.position((py + y) * stride + px);
                    ib.get(out, y * w, w);
                }
            }
        }
        for (int i = 0; i < out.length; i++) out[i] &= 0xFFFFFF;
        return out;
    }

    // ---- clicks -------------------------------------------------------------

    /** A left click at (px, py) in this window; false if something else is
     *  there or the pen is down: then nothing is pressed. */
    private static boolean click(XServer x, Window win, int px, int py) throws InterruptedException {
        int rx, ry;
        try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.INPUT_DEVICE)) {
            rx = win.getRootX() + px;
            ry = win.getRootY() + py;
            if (x.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT) || !isAt(x, win, rx, ry)) return false;
            x.injectPointerMove(rx, ry);
            x.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
        }
        try {
            Thread.sleep(PRESS_MS);
        }
        finally {
            /* let go on the same spot, wherever the pen has moved the pointer */
            try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.INPUT_DEVICE)) {
                x.injectPointerMove(rx, ry);
                x.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
            }
        }
        return true;
    }

    /** Whether this window, or a part of it, is what the pointer would hit. */
    private static boolean isAt(XServer x, Window win, int rx, int ry) {
        for (Window w = x.windowManager.findPointWindow((short) rx, (short) ry); w != null; w = w.getParent()) if (w == win) return true;
        return false;
    }

    // ---- SAI's column of panels ---------------------------------------------

    /** SAI's column of colour and tool panels, scrolled up to its start. */
    private static final class Column {
        final Window window;
        final boolean right;
        final int thumbTop;

        private Column(Window window, boolean right, int thumbTop) {
            this.window = window;
            this.right = right;
            this.thumbTop = thumbTop;
        }

        /** Scrolled up as far as it goes; null when there is nothing to scroll. */
        static Column up(XServer server, boolean right) throws InterruptedException {
            /* not the largest: Wine's desktop behind SAI is as large */
            for (Window w : windows(server)) {
                SaiScrollBar b = bar(server, w, right);
                if (b == null || b.thumbTop <= b.trackTop) continue;
                Column c = new Column(w, right, b.thumbTop);
                /* there or not quite: back() puts it right either way */
                c.to(server, b.trackTop);
                return c;
            }
            return null;
        }

        /** Where the artist had it. */
        void back(XServer server) throws InterruptedException {
            /* a second time if the first was a pixel beside */
            for (int i = 0; i < 2; i++) if (to(server, thumbTop)) return;
        }

        /** The thumb dragged until its first row is `top`; whether it is there. */
        private boolean to(XServer server, int top) throws InterruptedException {
            SaiScrollBar b = bar(server, window, right);
            if (b == null) return false;
            if (b.thumbTop == top) return true;
            int y = (b.thumbTop + b.thumbBottom) / 2, by = top - b.thumbTop, start = b.trackTop, height = b.thumbBottom - b.thumbTop;
            if (!drag(server, window, b.x, y, by)) return false;
            long end = SystemClock.uptimeMillis() + FOLLOW_MS;
            do {
                Thread.sleep(LOOK_MS);
                b = bar(server, window, right);
            }
            while (!isThere(b, top, start, height) && SystemClock.uptimeMillis() < end);
            Log.i(TAG, "colour: SAI's panels moved by " + by + ", bar at " + (b == null ? "?" : b.thumbTop) + ", wanted " + top);
            return isThere(b, top, start, height);
        }

        /** The thumb under the pointer is lit up. At the top of the track it
         *  is then taken for the track, and the rest for the thumb. */
        private static boolean isThere(SaiScrollBar b, int top, int start, int height) {
            return b != null && (b.thumbTop == top || top == start && b.trackTop == top && Math.abs(b.thumbTop - top - height) <= 4);
        }

        private static SaiScrollBar bar(XServer server, Window win, boolean right) {
            int w = Math.min(64, win.getWidth()), h = win.getHeight();
            int left = right ? win.getWidth() - w : 0;
            int[] px = pixels(server, win, left, 0, w, h);
            SaiScrollBar b = px == null ? null : SaiScrollBar.find(px, w, h, right);
            return b == null ? null : b.in(-left);
        }
    }

    /** The left button held from (px, py) for `by` pixels down (or up). */
    private static boolean drag(XServer x, Window win, int px, int py, int by) throws InterruptedException {
        int rx, ry;
        try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.INPUT_DEVICE)) {
            rx = win.getRootX() + px;
            ry = win.getRootY() + py;
            if (x.pointer.isButtonPressed(Pointer.Button.BUTTON_LEFT) || !isAt(x, win, rx, ry)) return false;
            x.injectPointerMove(rx, ry);
            x.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
        }
        try {
            for (int i = 1; i <= DRAG_STEPS; i++) {
                Thread.sleep(STEP_MS);
                x.injectPointerMove(rx, ry + by * i / DRAG_STEPS);
            }
            Thread.sleep(PRESS_MS);
        }
        finally {
            try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.INPUT_DEVICE)) {
                x.injectPointerMove(rx, ry + by);
                x.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
            }
        }
        return true;
    }
}

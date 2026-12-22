package com.winlator.saipen;

import android.app.Activity;
import android.app.Application;
import android.app.Presentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.View;

import com.winlator.winhandler.SaiPenRequests;
import com.winlator.xserver.Drawable;
import com.winlator.xserver.ScreenInfo;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/**
 * A second screen (PROTOTYPE): a TV or monitor shows a copy of the canvas while
 * the artist draws on the tablet as always.
 *
 * Winlator's X screen (= Wine's desktop) gets a strip on the right of the part
 * the tablet shows. The tablet still shows only its own part, and the pen and
 * fingers stay there. winhandler.exe acts as a window manager (SAI_LAYOUT): it
 * keeps SAI's main window and dialogs in the tablet's part and moves SAI's own
 * floating view (View > New Floating View) of the canvas in front into the strip,
 * once the artist is back in the main window. Nothing covers the view there, so
 * SAI keeps drawing it: the canvas at the view's own zoom, without the brush
 * circle (SAI draws that only in the view under the pen). This class copies that
 * view's pixels, which the app's own X server already holds, onto an Android
 * {@link Presentation} on the second display: an HDMI or USB-C monitor, a
 * Smart View (Miracast) TV, or Android's "Simulate secondary displays".
 *
 * Nothing of SAI's memory or code is read: only window positions, and pixels SAI
 * has already shown. Turned on only by the file Documents/SAI Pen logs/second-screen
 * when SAI starts (the X screen's size cannot change while Wine runs). Without that
 * file nothing here runs and the app is exactly as before.
 */
public final class SecondScreen {
    static final String TAG = "SaiPen";
    /** the prototype's switch: this file in Documents/SAI Pen logs */
    static final String TRIGGER = "second-screen";
    /** at most this often a new picture on the second screen */
    static final long FRAME_MS = 66;
    /** SAI_LAYOUT this often */
    static final long LAYOUT_MS = 500;

    /**
     * The strip's width for a second display of displayW x displayH beside a
     * tablet part of shownW x shownH: the display's shape at the tablet's height,
     * even, at least half and at most twice the tablet's width (a very wide or
     * very narrow display must not make the X screen huge); 0 if a size is unusable.
     */
    static int stripWidth(int shownW, int shownH, int displayW, int displayH) {
        if (shownW <= 0 || shownH <= 0 || displayW <= 0 || displayH <= 0) return 0;
        long w = Math.round((double) shownH * displayW / displayH);
        w = Math.max(w, shownW / 2);
        w = Math.min(w, 2L * shownW);
        w -= w % 2;
        return w > 0 ? (int) w : 0;
    }

    /**
     * The X screen: the tablet's part, plus the strip if the prototype is turned on.
     * The strip has the shape of a second display already there, else 16:9 (a TV).
     */
    public static ScreenInfo widen(Context context, ScreenInfo shown) {
        if (!turnedOn()) return shown;
        int dw = 16, dh = 9;
        Display d = presentationDisplay(context);
        if (d != null) {
            Point p = new Point();
            d.getRealSize(p);
            if (p.x > 0 && p.y > 0) { dw = p.x; dh = p.y; }
        }
        int strip = stripWidth(shown.width, shown.height, dw, dh);
        if (strip <= 0 || shown.width + strip > Short.MAX_VALUE) return shown;
        Log.i(TAG, "second screen: strip " + strip + "x" + shown.height + " right of " + shown.width + "x" + shown.height
                   + (d != null ? ", a " + dw + "x" + dh + " display is there" : ", no display yet (16:9)"));
        return new ScreenInfo(shown.width, shown.height, shown.width + strip, shown.height);
    }

    static boolean turnedOn() {
        File logs = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                             SpeedSession.FOLDER);
        return new File(logs, TRIGGER).exists();
    }

    static Display presentationDisplay(Context context) {
        DisplayManager dm = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        if (dm == null) return null;
        Display[] all = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION);
        return all.length > 0 ? all[0] : null;
    }

    /** From SaiSession when SAI starts: nothing happens unless the X screen has a strip. */
    public static void attach(Activity activity, XServer xServer) {
        if (xServer.screenInfo.fullWidth <= xServer.screenInfo.width) return;
        new SecondScreen(activity, xServer).start();
    }

    private final Activity activity;
    private final XServer xServer;
    private final int shownW, shownH, stripX, stripW;
    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread copyThread;
    private Handler copier;
    private DisplayManager displays;
    private volatile StripPresentation presentation;
    private volatile boolean stopped;
    private volatile boolean dirty = true;
    private boolean copyQueued;
    private long lastCopyAt;
    private int frames;
    private int[] pixels = new int[0];
    private Bitmap front, back;

    private SecondScreen(Activity activity, XServer xServer) {
        this.activity = activity;
        this.xServer = xServer;
        shownW = xServer.screenInfo.width;
        shownH = xServer.screenInfo.height;
        stripX = shownW;
        stripW = xServer.screenInfo.fullWidth - shownW;
    }

    private void start() {
        copyThread = new HandlerThread("SaiPen second screen");
        copyThread.start();
        copier = new Handler(copyThread.getLooper());
        try (XLock l = xServer.lock(XServer.Lockable.WINDOW_MANAGER)) {
            xServer.windowManager.addOnWindowModificationListener(windowEvents);
        }
        displays = (DisplayManager) activity.getSystemService(Context.DISPLAY_SERVICE);
        displays.registerDisplayListener(displayEvents, main);
        activity.getApplication().registerActivityLifecycleCallbacks(lifecycle);
        refreshDisplay();
        main.post(layoutTick);
    }

    private void stop() {
        if (stopped) return;
        stopped = true;
        main.removeCallbacks(layoutTick);
        displays.unregisterDisplayListener(displayEvents);
        activity.getApplication().unregisterActivityLifecycleCallbacks(lifecycle);
        try (XLock l = xServer.lock(XServer.Lockable.WINDOW_MANAGER)) {
            xServer.windowManager.removeOnWindowModificationListener(windowEvents);
        }
        dismiss();
        copyThread.quitSafely();
    }

    /** SAI_LAYOUT once a second: winhandler.exe moves windows that need it, nothing else. */
    private final Runnable layoutTick = new Runnable() {
        @Override
        public void run() {
            if (stopped) return;
            SaiPenRequests.layout(shownW, shownH, stripX, stripW, presentation != null ? 1 : 0);
            main.postDelayed(this, LAYOUT_MS);
        }
    };

    // ---- the second display -------------------------------------------------

    private final DisplayManager.DisplayListener displayEvents = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) { refreshDisplay(); }
        @Override public void onDisplayRemoved(int id) { refreshDisplay(); }
        @Override public void onDisplayChanged(int id) { refreshDisplay(); }
    };

    private void refreshDisplay() {
        if (stopped) return;
        Display d = presentationDisplay(activity);
        if (presentation != null && (d == null || presentation.getDisplay().getDisplayId() != d.getDisplayId())) {
            Log.i(TAG, "second screen: display gone");
            dismiss();
        }
        if (d != null && presentation == null && !activity.isFinishing() && !activity.isDestroyed()) {
            try {
                presentation = new StripPresentation(activity, d);
                presentation.setOnDismissListener(x -> { if (presentation != null && !presentation.isShowing()) presentation = null; });
                presentation.show();
                Point p = new Point();
                d.getRealSize(p);
                Log.i(TAG, "second screen: showing on a " + p.x + "x" + p.y + " display");
                dirty = true;
                queueCopy();
            } catch (RuntimeException e) {   /* WindowManager.InvalidDisplayException and the like */
                Guard.caught("second screen: cannot show on that display", e);
                presentation = null;
            }
        }
    }

    private void dismiss() {
        if (presentation == null) return;
        try {
            presentation.dismiss();
        } catch (RuntimeException ignored) {
        }
        presentation = null;
    }

    private final Application.ActivityLifecycleCallbacks lifecycle = new Application.ActivityLifecycleCallbacks() {
        @Override public void onActivityDestroyed(Activity a) { if (a == activity) stop(); }
        @Override public void onActivityCreated(Activity a, Bundle b) {}
        @Override public void onActivityStarted(Activity a) {}
        @Override public void onActivityResumed(Activity a) {}
        @Override public void onActivityPaused(Activity a) {}
        @Override public void onActivityStopped(Activity a) {}
        @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    };

    // ---- copying the view in the strip --------------------------------------

    private final WindowManager.OnWindowModificationListener windowEvents = SessionGuard.windows("the second screen's window events", new WindowManager.OnWindowModificationListener() {
        @Override public void onUpdateWindowContent(Window w) { if (inStrip(w) || isPartOf(w, following)) changed(); }
        @Override public void onMapWindow(Window w) { changed(); }
        @Override public void onUnmapWindow(Window w) { changed(); }
        @Override public void onUpdateWindowGeometry(Window w, boolean resized) { changed(); }
        @Override public void onChangeWindowZOrder(Window w) { changed(); }
    });

    /** The window the TV shows. When the artist switches to the view (its tab),
     *  winhandler brings it onto the tablet to set its zoom: the TV keeps showing
     *  it there, until a window is in the strip again. */
    private volatile Window following;

    /** w is win or one of its children */
    private static boolean isPartOf(Window w, Window win) {
        for (; win != null && w != null; w = w.getParent()) if (w == win) return true;
        return false;
    }

    /** Still shown and still in the window tree (not destroyed). */
    private boolean stillShown(Window w) {
        if (w == null) return false;
        Window root = xServer.windowManager.rootWindow;
        for (Window p = w; p != null; p = p.getParent()) {
            if (!p.attributes.isMapped() && p != root) return false;
            if (p == root) return true;
        }
        return false;
    }

    private boolean inStrip(Window w) {
        int x = w.getRootX();
        return x >= stripX && x < stripX + stripW;
    }

    private void changed() {
        dirty = true;
        if (presentation != null) queueCopy();
    }

    /** At most one copy waiting, and not more often than FRAME_MS. */
    private void queueCopy() {
        synchronized (this) {
            if (copyQueued || stopped) return;
            copyQueued = true;
        }
        long wait = Math.max(0, lastCopyAt + FRAME_MS - SystemClock.uptimeMillis());
        copier.postDelayed(Guard.wrap("copying to the second screen", this::copy), wait);
    }

    /** The biggest shown window whose left edge is in the strip: SAI's floating view. */
    private Window stripWindow(Window parent) {
        Window best = null;
        for (Window w : parent.getChildren()) {
            if (!w.attributes.isMapped()) continue;
            Window found = inStrip(w) ? w : stripWindow(w);
            if (found != null && found.getContent() != null
                && (best == null || found.getWidth() * found.getHeight() > best.getWidth() * best.getHeight())) best = found;
        }
        return best;
    }

    private void copy() {
        synchronized (this) { copyQueued = false; }
        if (stopped || presentation == null || !dirty) return;
        dirty = false;
        lastCopyAt = SystemClock.uptimeMillis();
        long t0 = SystemClock.uptimeMillis();
        int w = 0, h = 0;
        try (XLock l = xServer.lock(XServer.Lockable.WINDOW_MANAGER, XServer.Lockable.DRAWABLE_MANAGER)) {
            Window win = stripWindow(xServer.windowManager.rootWindow);
            if (win == null && stillShown(following)) win = following;
            following = win;
            Drawable d = win != null ? win.getContent() : null;
            if (d != null) {
                synchronized (d.renderLock) {
                    ByteBuffer data = d.getData();
                    if (data != null && d.width > 0 && d.height > 0) {
                        w = d.width;
                        h = d.height;
                        int stride = Math.max(w, data.capacity() / 4 / h);
                        if (pixels.length < w * h) pixels = new int[w * h];
                        IntBuffer ib = data.duplicate().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
                        for (int y = 0; y < h; y++) {
                            ib.position(y * stride);
                            ib.get(pixels, y * w, w);
                        }
                    }
                }
            }
        }
        if (w == 0) {
            show(null);
            return;
        }
        long t1 = SystemClock.uptimeMillis();
        /* X's pixels are B, G, R, X: as a little-endian int that is Android's
         * 0xAARRGGBB, with an alpha that may be 0 */
        for (int i = 0, n = w * h; i < n; i++) pixels[i] |= 0xFF000000;
        Bitmap b = back;
        if (b == null || b.getWidth() != w || b.getHeight() != h) b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.setPixels(pixels, 0, w, 0, 0, w, h);
        back = front;
        front = b;
        show(b);
        if (frames++ % 200 == 0)
            Log.i(TAG, "second screen: frame " + frames + " " + w + "x" + h + ", copy " + (t1 - t0) + " ms, to bitmap "
                       + (SystemClock.uptimeMillis() - t1) + " ms");
    }

    private void show(Bitmap b) {
        main.post(() -> {
            if (presentation != null) presentation.view.setPicture(b);
        });
    }

    // ---- what the second display shows --------------------------------------

    private static final class StripPresentation extends Presentation {
        final StripView view;

        StripPresentation(Context outer, Display display) {
            super(outer, display);
            view = new StripView(getContext());
        }

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(view);
        }
    }

    /** The view's picture, as big as fits, in the middle, on black. */
    private static final class StripView extends View {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Rect dst = new Rect();
        private Bitmap picture;

        StripView(Context context) {
            super(context);
            setBackgroundColor(Color.BLACK);
            setKeepScreenOn(true);
        }

        void setPicture(Bitmap b) {
            picture = b;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            Bitmap b = picture;
            if (b == null) return;
            int vw = getWidth(), vh = getHeight(), bw = b.getWidth(), bh = b.getHeight();
            float s = Math.min((float) vw / bw, (float) vh / bh);
            int w = Math.round(bw * s), h = Math.round(bh * s);
            dst.set((vw - w) / 2, (vh - h) / 2, (vw - w) / 2 + w, (vh - h) / 2 + h);
            canvas.drawBitmap(b, null, dst, paint);
        }
    }
}

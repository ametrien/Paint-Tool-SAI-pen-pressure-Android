package com.winlator.saipen;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.winlator.renderer.GLRenderer;
import com.winlator.widget.XServerView;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * SAI's last picture, as a still image, from the moment SAI Pen goes into the
 * background (screen off, another app) until SAI's GL view has drawn again.
 *
 * Why: Winlator pauses its GL thread in onPause() and Android takes the GL
 * view's surface away when the app is stopped (screen off). Coming back, the
 * window (with the floating keys, ordinary views) can be on the glass before
 * the GL thread has a new surface and a frame on it: for a moment the screen
 * was black with only the keys (2026-12-02, Galaxy Tab S6 Lite). With this
 * picture just above the GL view and under the keys, the window's first frame
 * already shows SAI as it was left; the picture goes once the GL view has
 * drawn the same thing again. Nothing new is drawn over SAI: it is the very
 * frame that was on the screen.
 *
 * The picture is read on the GL thread (GLRenderer.readFrame) before Winlator
 * pauses that thread. If it cannot be read (no surface), the app behaves as
 * before.
 */
public final class ResumeCover {
    private static final String TAG = "SaiPen";
    /** How long onPause() waits for the GL thread to read the picture. */
    private static final long READ_WAIT_MS = 300;
    /** The picture goes after this even if the GL view never says it drew. */
    static final long GIVE_UP_MS = 2000;

    private final XServerView view;
    private final GLRenderer renderer;
    private final ImageView picture;
    private final State state = new State();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Bitmap bitmap;

    private ResumeCover(XServerView view, GLRenderer renderer, ImageView picture) {
        this.view = view;
        this.renderer = renderer;
        this.picture = picture;
    }

    /** Puts the (hidden) picture just above `view` in its parent: under the
     *  touch view and the floating keys. On the UI thread, after the GL view
     *  is in the layout. */
    public static ResumeCover attach(XServerView view) {
        ViewGroup parent = (ViewGroup) view.getParent();
        ImageView picture = new ImageView(view.getContext());
        picture.setScaleType(ImageView.ScaleType.FIT_XY);   /* the surface's own size: 1:1 */
        picture.setVisibility(View.GONE);
        picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        parent.addView(picture, parent.indexOfChild(view) + 1, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return new ResumeCover(view, view.getRenderer(), picture);
    }

    /** Activity.onPause(), before the GL view's onPause(): the picture up. */
    public void onPause() {
        AppSwitch.left(view.getContext());   /* the speed log: what the app ran on (#19) */
        /* read[0]: the picture; gaveUp[0]: onPause stopped waiting, so a
         * picture read after that is thrown away at once (under `lock`) */
        final Object lock = new Object();
        final Bitmap[] read = {null};
        final boolean[] gaveUp = {false};
        final CountDownLatch done = new CountDownLatch(1);
        view.queueEvent(() -> {
            Bitmap b = null;
            try {
                GLRenderer.Frame f = renderer.readFrame();
                if (f != null) {
                    /* turned in place: no second full-screen array */
                    int[] argb = glToArgb(f.pixels, f.width, f.height);
                    b = Bitmap.createBitmap(argb, f.width, f.height, Bitmap.Config.ARGB_8888);
                    b.setHasAlpha(false);
                }
            }
            catch (Throwable t) {
                Guard.caught("resume cover: the picture could not be read", t);
            }
            finally {
                synchronized (lock) {
                    if (gaveUp[0]) {
                        if (b != null) b.recycle();
                    }
                    else read[0] = b;
                }
                done.countDown();
            }
        });
        long start = android.os.SystemClock.uptimeMillis();
        boolean inTime;
        try {
            inTime = done.await(READ_WAIT_MS, TimeUnit.MILLISECONDS);
        }
        catch (InterruptedException e) {
            inTime = false;
        }
        Bitmap b;
        synchronized (lock) {
            /* ready just after the wait ran out: still used */
            b = read[0];
            if (b == null && !inTime) gaveUp[0] = true;
        }
        inTime = inTime || b != null;
        if (state.onPause(b != null)) {
            if (b != null) {
                Bitmap old = bitmap;
                bitmap = b;
                picture.setImageBitmap(b);
                if (old != null) old.recycle();
            }
            picture.setVisibility(View.VISIBLE);
        }
        Log.i(TAG, "resume cover: " + (b != null ? "SAI's picture up (" + b.getWidth() + "x" + b.getHeight() + ", "
            + (android.os.SystemClock.uptimeMillis() - start) + " ms)" : inTime ? "no picture (no surface)" : "no picture (GL thread late)")
            + (state.isUp() && b == null ? ", the earlier one stays" : ""));
    }

    /** Activity.onResume(), after the GL view's onResume(): the picture goes
     *  once the GL view has drawn and that frame has had time to reach the glass. */
    public void onResume() {
        AppSwitch.back(view.getContext());   /* the speed log: what the app runs on now (#19) */
        final int resume = state.onResume();
        if (!state.isUp()) return;
        final long start = android.os.SystemClock.uptimeMillis();
        renderer.afterNextFrame(() -> ui.post(() ->
            /* the GL frame swapped; two display refreshes for it to be shown
             * before the picture over it goes */
            Choreographer.getInstance().postFrameCallback(t1 ->
                Choreographer.getInstance().postFrameCallback(t2 -> {
                    if (state.onFrameShown(resume)) {
                        hide();
                        Log.i(TAG, "resume cover: SAI drawn again, picture down after "
                            + (android.os.SystemClock.uptimeMillis() - start) + " ms");
                    }
                }))));
        ui.postDelayed(() -> {
            if (state.onFrameShown(resume)) {
                hide();
                Log.i(TAG, "resume cover: no GL frame in " + GIVE_UP_MS + " ms, picture down");
            }
        }, GIVE_UP_MS);
    }

    private void hide() {
        picture.setVisibility(View.GONE);
        picture.setImageDrawable(null);
        if (bitmap != null) {
            bitmap.recycle();
            bitmap = null;
        }
    }

    /**
     * glReadPixels' RGBA bytes, read as little-endian ints (R in the low
     * byte), rows from the bottom up: to Android's ARGB ints, rows from the
     * top down, every pixel opaque (the GL frame's alpha is whatever the X
     * windows held, often 0: SAI would be see-through). In place: `gl` is
     * turned and returned (a full screen is ~10 MB; no second copy).
     */
    static int[] glToArgb(int[] gl, int width, int height) {
        for (int y = 0; y < (height + 1) / 2; y++) {
            int top = y * width, bottom = (height - 1 - y) * width;
            for (int x = 0; x < width; x++) {
                int a = gl[top + x], b = gl[bottom + x];
                gl[top + x] = argb(b);
                if (top != bottom) gl[bottom + x] = argb(a);
            }
        }
        return gl;
    }

    private static int argb(int v) {
        return 0xFF000000 | ((v & 0xFF) << 16) | (v & 0xFF00) | ((v >>> 16) & 0xFF);
    }

    /**
     * When the picture is up. Every pause and resume starts a new turn; a
     * "drawn" note counts only for the turn it was asked in, so a late one
     * from before a quick off-on-off cannot take the picture away while the
     * GL view has nothing. On the UI thread.
     */
    static final class State {
        private boolean up, resumed;
        private int turn;

        /** Paused; `pictureRead`: a new picture was read. True if one shows now
         *  (a new one, or the earlier one if the GL view had nothing to read). */
        boolean onPause(boolean pictureRead) {
            resumed = false;
            turn++;
            if (pictureRead) up = true;
            return up;
        }

        /** Resumed: this turn's number, for onFrameShown. */
        int onResume() {
            resumed = true;
            return ++turn;
        }

        /** The GL view drew after resume `turn` (or the wait ran out): true if
         *  the picture goes now. */
        boolean onFrameShown(int turn) {
            if (!up || !resumed || turn != this.turn) return false;
            up = false;
            return true;
        }

        boolean isUp() {
            return up;
        }
    }
}

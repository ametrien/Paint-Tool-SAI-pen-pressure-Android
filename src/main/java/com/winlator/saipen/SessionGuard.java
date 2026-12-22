package com.winlator.saipen;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.xserver.Property;
import com.winlator.xserver.Window;
import com.winlator.xserver.WindowManager;

/**
 * Guard on the device: where the errors are written, the UI thread while SAI
 * is open, and the X server's window events.
 */
public final class SessionGuard {
    private static final String TAG = "SaiPen";
    /** "Something in Pen did not work" at most this often. */
    private static final long TELL_EVERY_MS = 60_000;

    private static boolean loopOn;
    private static long toldAt = -TELL_EVERY_MS;

    private SessionGuard() {}

    /** Caught errors go to Pen's folder and Android's log. Pen's screen and SAI's both call it. */
    public static void start(Context context) {
        String version = "?";
        try {
            version = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        }
        catch (Exception ignored) {}
        Guard.start(context.getFilesDir(), version + " (" + SaiEndedNotice.versionCode(context) + ")", (what, e) -> Log.e(TAG, "caught, going on: " + what, e));
    }

    /**
     * SAI is opening: from now on an error in a click or a posted task of
     * Pen's (the floating keys, the keyboard, the reference window...) ends
     * that click only, not the app with SAI and the drawing in it. Which
     * errors may be left behind: Guard.mayGoOn; the rest end the app as
     * before, and are in the report as a crash. For the rest of the process:
     * Pen starts anew after SAI. On the UI thread.
     */
    public static void sessionStarts(Context context) {
        start(context);
        if (loopOn) return;
        loopOn = true;
        final Context app = context.getApplicationContext();
        new Handler(Looper.getMainLooper()).post(() -> {
            while (true) {
                try {
                    Looper.loop();
                    return;    /* the main loop does not end while the app lives */
                }
                catch (RuntimeException | Error e) {
                    if (!Guard.mayGoOn(e)) throw e;
                    Guard.caught("a click or a task on the screen's thread", e);
                    tell(app);
                }
            }
        });
    }

    /** Says that something did not work and where the details are, now and then. On any thread. */
    public static void tell(Context context) {
        final Context app = context.getApplicationContext();
        new Handler(Looper.getMainLooper()).post(() -> Guard.run("telling about an error", () -> {
            long now = SystemClock.uptimeMillis();
            if (now - toldAt < TELL_EVERY_MS) return;
            toldAt = now;
            Toast.makeText(app, R.string.saipen_caught, Toast.LENGTH_LONG).show();
        }));
    }

    /** `l` that never throws: its events come on the X server's thread, and
     *  an error there ended the app. */
    public static WindowManager.OnWindowModificationListener windows(String what, WindowManager.OnWindowModificationListener l) {
        return new WindowManager.OnWindowModificationListener() {
            @Override
            public void onMapWindow(Window window) {
                try { l.onMapWindow(window); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onUnmapWindow(Window window) {
                try { l.onUnmapWindow(window); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onChangeWindowZOrder(Window window) {
                try { l.onChangeWindowZOrder(window); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onUpdateWindowContent(Window window) {
                try { l.onUpdateWindowContent(window); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onUpdateWindowGeometry(Window window, boolean resized) {
                try { l.onUpdateWindowGeometry(window, resized); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onUpdateWindowAttributes(Window window, com.winlator.core.Bitmask mask) {
                try { l.onUpdateWindowAttributes(window, mask); } catch (Throwable e) { Guard.caught(what, e); }
            }

            @Override
            public void onModifyWindowProperty(Window window, Property property) {
                try { l.onModifyWindowProperty(window, property); } catch (Throwable e) { Guard.caught(what, e); }
            }
        };
    }
}

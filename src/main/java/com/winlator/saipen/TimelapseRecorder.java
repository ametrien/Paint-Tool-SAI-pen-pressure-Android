package com.winlator.saipen;

import android.os.SystemClock;
import android.util.Log;

import com.winlator.xserver.Keyboard;
import com.winlator.xserver.Pointer;
import com.winlator.xserver.XServer;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * While SAI runs: packs each frame the DLL writes (TimelapsePack) into this
 * SAI start's own folder, about once a second, so the DLL's folder holds a
 * frame or two at most and nothing in it is ever thinned or replaced. A
 * canvas with enough frames gets a piece of its video on the way
 * (TimelapseLive).
 *
 * THE TRAP: SAI's folder is known only once the container has been set up
 * (SaiPenSetup), on another thread and after this has started. Up to 0.7.3 it
 * was asked for once, at the start: always null, so nothing was packed while
 * SAI ran, and 259 frames, 750 MB, waited for Pen's next start (2026-12-22).
 * It is asked for until it is known.
 *
 * It must not slow the drawing (the owner, 2026-11-23): one thread at the
 * lowest priority, kept on the slow cores when the device has any (FastCores;
 * SAI's drawing threads are on the fast ones), and it works in the pauses,
 * one frame at a time: when nothing is pressed over SAI, and SAI got nothing
 * to do for half a second (given). Nor may it hold up the end: once SAI has
 * gone, a video being made is dropped, its frames stay for the one after SAI.
 *
 * What only the device has is in Device: the JVM tests run the rest.
 */
public final class TimelapseRecorder {
    private static final String TAG = "SaiPen";
    private static final long POLL_MS = 1000;
    /** Speed tests, from a computer only: "off", "always" or "pauses" (When),
     *  and a number for a stand-in frame every so many ms (TimelapseStandIn),
     *  as in: adb shell setprop debug.saipen.timelapse "always 1000". With
     *  stand-in frames the word may change while SAI runs. */
    public static final String PROP = "debug.saipen.timelapse";

    /** When there is work on the frames while SAI runs. */
    enum When {
        OFF, PAUSES, ALWAYS;

        static When of(String prop) {
            List<String> words = Arrays.asList(prop.trim().split("\\s+"));
            return words.contains("off") ? OFF : words.contains("always") ? ALWAYS : PAUSES;
        }
    }

    /** A pause: SAI got nothing to do for this long. The DLL takes a frame
     *  once the pen has rested a second, so most are packed in that same rest. */
    static final long REST_MS = 500;
    /** With more raw frames waiting than this (up to 4 MB each) they are packed without a pause. */
    static final int MAX_WAITING = 60;
    /** How often a video that waits for a pause looks for one. */
    private static final long NAP_MS = 250;
    /** The encoder failed, another app may have it: no new try for this long. */
    static final long ENCODER_WAIT_MS = 5 * 60_000;
    /** How often the room is looked at: that takes a look at every packed frame. */
    static final long ROOM_EVERY_MS = 60_000;
    /** SAI has gone, and the closing cover waits: packing goes on for this
     *  long at most, the rest is packed before the video is made. */
    static final long FINISH_MS = 2000;

    /** Packed frames on the device before the longest session gets
     *  coarser: the artist's "Room for frames" (TimelapseBudget), set by
     *  SaiLauncherActivity before SAI starts; 2 GB until then. It was a fixed
     *  1 GB, which a 30-minute drawing went past (furisode, 2026-11-26). */
    public static volatile long budgetBytes = TimelapseBudget.MIN_MB << 20;

    /** What only the device has. */
    interface Device {
        /** ms, a clock that only goes on. */
        long now();
        void sleep(long ms);
        void log(String text);
        /** The video encoder; `afterFrame` runs after each frame (TimelapseVideo.live). */
        TimelapseLive.Encoder encoder(Runnable afterFrame);
    }

    private static final class OnDevice implements Device {
        @Override public long now() { return SystemClock.uptimeMillis(); }
        @Override public void sleep(long ms) { SystemClock.sleep(ms); }
        @Override public void log(String text) { Log.i(TAG, text); }
        @Override public TimelapseLive.Encoder encoder(Runnable afterFrame) { return TimelapseVideo.live(afterFrame); }
    }

    /** SAI has gone while a piece of video was being made: it is dropped. */
    private static final class Closing extends RuntimeException {}

    private final Supplier<File> container;
    private final Supplier<When> when;
    private final Device device;
    private final TimelapseLive.Encoder encoder;
    private final ScheduledExecutorService thread = Guard.timer("sai-timelapse-pack", Thread.MIN_PRIORITY);
    private TimelapseStandIn standIn;   /* speed tests only (PROP), else null */
    /* known once the container is (ready) */
    private File frames, sessionDir, packedRoot, docs;

    private volatile boolean pressed, closing;
    /** When SAI last got something to do. */
    private volatile long lastGiven;

    /** This SAI start's, for words() and given(). */
    static volatile TimelapseRecorder current;
    private volatile long lastPictureAt = -1;

    /* for the log at the end: what it was, and what it took */
    private final TimelapsePack.Result total = new TimelapsePack.Result();
    private long packMs, packMsMax, videoMs;
    private int videoFrames, mostWaiting;

    private boolean lookForVideo, lookForRoom;
    private long nextVideo = Long.MIN_VALUE, nextRoom = Long.MIN_VALUE;

    TimelapseRecorder(Supplier<File> container, Supplier<When> when, Device device) {
        this.container = container;
        this.when = when;
        this.device = device;
        encoder = device.encoder(this::afterFrame);
    }

    /**
     * Starts for one SAI start. `container`: SAI's container folder, null for
     * as long as it is not known. `xServer`: what is pressed over SAI.
     */
    public static TimelapseRecorder start(Supplier<File> container, XServer xServer, File filesDir) {
        String test = PenInput.systemProperty(PROP);
        When when = When.of(test);
        int every = TimelapseStandIn.every(test);
        TimelapseStandIn standIn = every > 0 ? new TimelapseStandIn(new File(filesDir, TimelapseStandIn.FOLDER)) : null;
        TimelapseRecorder r = current = standIn == null ? new TimelapseRecorder(container, () -> when, new OnDevice())
            : new TimelapseRecorder(standIn::root, () -> When.of(PenInput.systemProperty(PROP)), new OnDevice());
        r.watch(xServer.pointer);
        xServer.keyboard.addOnKeyboardListener(r.keys());
        r.standIn = standIn;
        r.thread.execute(r::onSlowCores);
        r.begin(POLL_MS);
        if (standIn != null) standIn.start(every);
        return r;
    }

    void begin(long everyMs) {
        thread.scheduleWithFixedDelay(this::tick, everyMs, everyMs, TimeUnit.MILLISECONDS);
    }

    /** Every press and release over SAI, by pen, finger or mouse. */
    void watch(Pointer pointer) {
        pointer.addOnPointerMotionListener(new Pointer.OnPointerMotionListener() {
            @Override public void onPointerButtonPress(Pointer.Button b) { changed(); }
            @Override public void onPointerButtonRelease(Pointer.Button b) { changed(); }

            private void changed() {
                pressed = !pointer.getButtonMask().isEmpty();
                lastGiven = device.now();
            }
        });
    }

    /** Every key SAI gets. Only the moment counts: one of the floating keys
     *  may be held down for a whole drawing. */
    Keyboard.OnKeyboardListener keys() {
        return new Keyboard.OnKeyboardListener() {
            @Override public void onKeyPress(byte keycode, int keysym) { lastGiven = device.now(); }
            @Override public void onKeyRelease(byte keycode) { lastGiven = device.now(); }
        };
    }

    /**
     * SAI got something to do through the DLL: two fingers zoom or move the
     * canvas, or the mouse's wheel turns (PenSampleSender.sendControl).
     *
     * THE TRAP: these press no button of the pointer. Not every touch counts
     * either: a hand that rests on the glass (PalmFilter) would leave no
     * pause in a whole drawing.
     */
    static void given() {
        TimelapseRecorder r = current;
        if (r != null) r.lastGiven = r.device.now();
    }

    private void onSlowCores() {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_LOWEST);
            FastCores fc = FastCores.find(new File("/sys/devices/system/cpu"));
            if (fc == null || fc.fast == null || fc.fast.length == 0 || fc.fast.length >= fc.cores.length) return;
            int[] slow = new int[fc.cores.length - fc.fast.length];
            int n = 0;
            for (int c : fc.cores) {
                boolean isFast = false;
                for (int f : fc.fast) isFast |= f == c;
                if (!isFast) slow[n++] = c;
            }
            boolean ok = SaiCores.taskset(android.os.Process.myTid(), FastCores.mask(slow));
            Log.i(TAG, "timelapse: packing on the slow cores " + Arrays.toString(slow) + (ok ? "" : " (taskset failed)"));
        }
        catch (Throwable t) {
            Guard.caught("timelapse: packing thread left on any core", t);
        }
    }

    /** Is there time for a frame now, or is SAI at work for somebody? */
    private boolean mayWork() {
        When w = when.get();
        return w == When.ALWAYS || w == When.PAUSES && !pressed && device.now() - lastGiven >= REST_MS;
    }

    /** Once a second, on this recorder's thread. */
    void tick() {
        if (when.get() == When.OFF || !ready()) return;
        try {
            packWaiting();
            video();
            room();
        }
        catch (Closing e) {
            /* finish() does the rest */
        }
        catch (Throwable t) {
            /* the frames stay in the DLL's folder: packLeftovers takes them later */
            Guard.caught("timelapse: packing the frames", t);
        }
    }

    /** Is SAI's folder known yet? Then everything is in its place. */
    private boolean ready() {
        if (frames != null) return true;
        File root = container.get();
        if (root == null) return false;
        Date now = new Date();
        try {
            /* SAI is only starting: a frame that is there already is from an
             * earlier SAI start (Android brought SAI's screen back without Pen's) */
            TimelapsePack.Result old = TimelapsePack.packLeftovers(root, now);
            if (old.frames > 0) device.log("timelapse: packed frames left from before: " + old);
        }
        catch (IOException | RuntimeException e) {
            Guard.caught("timelapse: packing the frames left from before", e);
        }
        packedRoot = TimelapsePack.packedDir(root);
        sessionDir = TimelapsePack.newSessionDir(packedRoot, now);
        docs = TimelapseDocs.source(root);
        frames = TimelapseVideo.framesDir(root);
        device.log("timelapse: packing frames into " + sessionDir.getName());
        return true;
    }

    /** Packs the frames in the DLL's folder, oldest first, while there is time. */
    private void packWaiting() throws IOException {
        List<TimelapseFrames.Frame> waiting = TimelapseFrames.list(frames);
        mostWaiting = Math.max(mostWaiting, waiting.size());
        for (int i = 0; i < waiting.size() && !closing; i++) {
            if (!mayWork() && waiting.size() - i <= MAX_WAITING) break;
            pack(waiting.get(i));
        }
        documents();
    }

    private void pack(TimelapseFrames.Frame f) throws IOException {
        long from = device.now(), raw = f.file.length();
        File p = TimelapsePack.packOne(f, sessionDir);
        if (p == null) return;
        long ms = device.now() - from;
        packMs += ms;
        packMsMax = Math.max(packMsMax, ms);
        total.frames++;
        total.rawBytes += raw;
        total.packedBytes += p.length();
        lastPictureAt = System.currentTimeMillis();
        lookForVideo = lookForRoom = true;
        if (standIn != null) device.log("timelapse: a frame packed in " + ms + " ms");
    }

    /** Which file each document is, kept with this SAI start's frames. */
    private void documents() {
        if (!sessionDir.isDirectory()) return;
        try {
            TimelapseDocs.copyInto(docs, sessionDir);
        }
        catch (IOException e) {
            Guard.caught("timelapse: keeping documents.txt", e);
        }
    }

    /** The video as it goes, like the Mac's encoder: a canvas with enough
     *  frames gets a piece of video now, and they go. */
    private void video() {
        if (!lookForVideo || !mayWork() || device.now() < nextVideo) return;
        lookForVideo = false;
        String[] packed = sessionDir.list((d, n) -> n.endsWith(TimelapsePack.PACKED));
        if (packed == null || packed.length <= TimelapseLive.CHUNK) return;
        long from = device.now();
        try {
            int encoded = TimelapseLive.encodeReady(sessionDir, encoder);
            if (encoded == 0) return;
            long ms = device.now() - from;
            videoFrames += encoded;
            videoMs += ms;
            device.log("timelapse: " + encoded + " frame(s) into video while drawing, " + ms + " ms");
        }
        catch (Closing e) {
            throw e;
        }
        catch (Throwable t) {
            /* the encoder busy or failing: the frames wait for the video after SAI */
            nextVideo = device.now() + ENCODER_WAIT_MS;
            lookForVideo = true;
            Guard.caught("timelapse: no video while drawing this time", t);
        }
    }

    /** After each frame of a video: while somebody draws, it waits here for
     *  the next pause. New frames are packed meanwhile. */
    private void afterFrame() {
        for (;;) {
            if (closing) throw new Closing();
            try {
                packWaiting();
            }
            catch (IOException e) {
                Guard.caught("timelapse: packing the frames", e);
            }
            if (mayWork()) return;
            device.sleep(NAP_MS);
        }
    }

    private void room() {
        long now = device.now(), budget = budgetBytes;
        if (!lookForRoom || !mayWork() || now < nextRoom) return;
        lookForRoom = false;
        nextRoom = now + ROOM_EVERY_MS;
        int thinned = TimelapsePack.enforceBudget(packedRoot, budget);
        if (thinned > 0) device.log("timelapse: over " + (budget >> 20) + " MB packed, " + thinned + " frame(s) thinned");
    }

    /**
     * What the timelapse is doing, for a SAI that has stopped answering
     * (FreezeLog). Its pictures are taken inside SAI, by our DLL, so its
     * folder is looked at, whether or not they are packed meanwhile.
     */
    static String words(File containerRoot) {
        if (containerRoot == null) return "timelapse: ?";
        TimelapseRecorder r = current;
        return words(TimelapseVideo.framesDir(containerRoot).listFiles(), r == null ? -1 : r.lastPictureAt, System.currentTimeMillis());
    }

    /** files: the DLL's folder. packedAt: when a picture was last taken from it, -1 for never. */
    static String words(File[] files, long packedAt, long now) {
        int waiting = 0;
        long newest = packedAt, half = -1;
        for (File f : files == null ? new File[0] : files) {
            if (f.getName().endsWith(".frame")) {
                waiting++;
                newest = Math.max(newest, f.lastModified());
            }
            /* the DLL writes a picture as .tmp and renames it when it is whole */
            else if (f.getName().endsWith(".tmp")) half = Math.max(half, f.lastModified());
        }
        return "timelapse: " + (newest < 0 ? "no picture yet" : "last picture " + ago(now - newest))
            + (half < 0 ? "" : ", one half written " + ago(now - half)) + (waiting > 0 ? ", " + waiting + " in its folder" : "");
    }

    private static String ago(long ms) {
        return Math.max(0, ms) / 1000 + " s ago";
    }

    /** SAI has gone: the last frames are packed here, before the app
     *  restarts, so they stay in this SAI start's folder. */
    public void finish() {
        closing = true;
        thread.shutdown();
        boolean ended = false;
        try {
            ended = thread.awaitTermination(5, TimeUnit.SECONDS);
        }
        catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        /* a thread that hangs in the encoder keeps its folder: what is left
         * is packed before the video is made, as after a crash */
        if (ended) Guard.run("timelapse: packing the last frames", this::packLast);
        device.log("timelapse: this SAI start, " + summary() + (ended ? "" : "; still busy at the end"));
        if (standIn != null) standIn.stop();
    }

    private void packLast() {
        if (frames == null) return;
        long until = device.now() + FINISH_MS;
        try {
            for (TimelapseFrames.Frame f : TimelapseFrames.list(frames)) {
                if (device.now() >= until) break;
                pack(f);
            }
        }
        catch (IOException e) {
            Guard.caught("timelapse: packing the last frames", e);
        }
        documents();
        TimelapsePack.removeEmptySessions(packedRoot);
    }

    private String summary() {
        return total + (total.frames == 0 ? "" : ", " + packMs / total.frames + " ms each, " + packMsMax + " at most")
            + "; " + videoFrames + " into video" + (videoFrames == 0 ? "" : " in " + videoMs / 1000 + " s")
            + "; at most " + mostWaiting + " waiting";
    }
}

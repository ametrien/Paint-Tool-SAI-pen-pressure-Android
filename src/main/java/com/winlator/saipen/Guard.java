package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * An error in a part of Pen must not end the drawing. Two ways it did:
 *
 *   - an uncaught error on any thread ends the whole app, and Wine and SAI
 *     are the app's processes, so SAI went with it;
 *   - a repeating task (scheduleWithFixedDelay) that throws once is never run
 *     again, without a word: after one bad read of /proc the watch for a
 *     frozen SAI, the time per drawing and the cores were off until the next
 *     start.
 *
 * Here an error stops only the piece that made it. It is never hidden: every
 * one is written down with where it happened and how often, for "Report a
 * problem" (saipen-caught.txt), and in the log.
 *
 * They stay there for good (the owner, 2026-12-22): none is dropped to make
 * room. One kind of error (the same part of Pen, the same error from the same
 * line) is one entry with a count, also over many starts, so there can only
 * be as many as there are places in the code that fail.
 *
 * It must not make things worse itself: nothing here throws, and an error
 * that comes many times a second is written to the file only the 1st, 2nd,
 * 4th, 8th... time of this start.
 *
 * No Android types: SessionGuard has those, the JVM tests check the rules.
 */
public final class Guard {
    public static final String FILE = "saipen-caught.txt";
    private static final String SEPARATOR = "--";

    /** One kind of error, ever. */
    private static final class Caught {
        final String key, what, text, firstVersion;
        final long firstMs;
        String lastVersion;
        long lastMs, times;
        /* in this start of the app: when to write (caught()) */
        long timesNow;

        Caught(String key, String what, String text, String version, long nowMs) {
            this.key = key;
            this.what = what;
            this.text = text;
            firstVersion = version;
            firstMs = nowMs;
        }

        /** For the report: "2026-12-22 19:52:47: the floating keys, 3 times
         *  since 2026-12-20 10:01:12, Pen 0.7.3 (102)", then where. */
        String entry() {
            String v = lastVersion.isEmpty() ? "" : ", Pen " + (firstVersion.isEmpty() || firstVersion.equals(lastVersion)
                ? lastVersion : firstVersion + " to " + lastVersion);
            return CrashLog.entry(CrashLog.when(lastMs) + ": " + what
                + (times == 1 ? "" : ", " + times + " times since " + CrashLog.when(firstMs)) + v, text);
        }

        /** For the file: the fields, one or more a line, then the text, then "--". */
        void write(StringBuilder b) {
            b.append(key).append('\n').append(what).append('\n')
             .append(times).append(' ').append(firstMs).append(' ').append(lastMs).append('\n')
             .append(firstVersion).append('\n').append(lastVersion).append('\n')
             .append(text).append('\n').append(SEPARATOR).append('\n');
        }

        /** The other way; null for a piece that is not whole. */
        static Caught read(List<String> l) {
            if (l.size() < 6) return null;
            try {
                String[] n = l.get(2).split(" ");
                Caught c = new Caught(l.get(0), l.get(1), String.join("\n", l.subList(5, l.size())), l.get(3), Long.parseLong(n[1]));
                c.times = Long.parseLong(n[0]);
                c.lastMs = Long.parseLong(n[2]);
                c.lastVersion = l.get(4);
                return c;
            }
            catch (RuntimeException e) {
                return null;
            }
        }
    }

    private static final Object LOCK = new Object();
    /* the one that came last is last */
    private static final Map<String, Caught> kinds = new LinkedHashMap<>();
    private static File dir;
    private static String version = "";
    /** Where the errors also go: Android's log (SessionGuard). */
    private static volatile BiConsumer<String, Throwable> log = (what, e) -> {};

    private Guard() {}

    /** From now on the errors go to `filesDir`'s file too, with the ones of
     *  earlier starts; those caught before are written now. `penVersion`:
     *  "0.7.3 (102)". Once per start of the app, again does nothing. */
    public static void start(File filesDir, String penVersion, BiConsumer<String, Throwable> logTo) {
        synchronized (LOCK) {
            if (dir != null) return;
            dir = filesDir;
            if (penVersion != null) version = SaiEnded.oneLine(penVersion);
            if (logTo != null) log = logTo;
            List<Caught> early = new ArrayList<>(kinds.values());
            kinds.clear();
            for (Caught c : read(new File(filesDir, FILE))) kinds.put(c.key, c);
            for (Caught c : early) {
                Caught old = kinds.remove(c.key);
                if (old == null) {
                    kinds.put(c.key, c);
                    continue;
                }
                old.times += c.times;
                old.timesNow = c.timesNow;
                old.lastMs = c.lastMs;
                old.lastVersion = version;
                kinds.put(old.key, old);
            }
            if (!early.isEmpty()) write();
        }
    }

    /** Runs `r`; false if it threw, which is noted under `what`. */
    public static boolean run(String what, Runnable r) {
        try {
            r.run();
            return true;
        }
        catch (Throwable e) {
            caught(what, e);
            return false;
        }
    }

    /** `r` that never throws. */
    public static Runnable wrap(String what, Runnable r) {
        return wrap(what, r, null);
    }

    private static Runnable wrap(String what, Runnable r, Consumer<Throwable> failed) {
        if (r == null || r instanceof Guarded) return r;
        return new Guarded(what, r, failed);
    }

    private static final class Guarded implements Runnable {
        private final String what;
        private final Runnable r;
        private final Consumer<Throwable> failed;

        Guarded(String what, Runnable r, Consumer<Throwable> failed) {
            this.what = what;
            this.r = r;
            this.failed = failed;
        }

        @Override
        public void run() {
            try {
                r.run();
            }
            catch (Throwable e) {
                caught(what, e);
                if (failed == null) return;
                try {
                    failed.accept(e);
                }
                catch (Throwable again) {
                    caught(what + ", after an error", again);
                }
            }
        }
    }

    /** An error that was caught: written down, never thrown on. On any thread. */
    public static void caught(String what, Throwable e) {
        try {
            long now = System.currentTimeMillis();
            boolean tell;
            synchronized (LOCK) {
                String key = key(what, e);
                Caught c = kinds.remove(key);
                if (c == null) c = new Caught(key, SaiEnded.oneLine(what), text(e), version, now);
                kinds.put(key, c);
                c.times++;
                c.timesNow++;
                c.lastMs = now;
                c.lastVersion = version;
                tell = Long.bitCount(c.timesNow) == 1;
                if (tell && dir != null) write();
            }
            if (tell) log.accept(what, e);
        }
        catch (Throwable ignored) {
            /* no room on the disk, no memory: the work still goes on */
        }
    }

    /** Every error ever caught, newest first: a headline, then indented lines. */
    public static List<String> entries(File filesDir) {
        synchronized (LOCK) {
            List<String> out = new ArrayList<>();
            for (Caught c : dir != null && dir.equals(filesDir) ? kinds.values() : read(new File(filesDir, FILE)))
                out.add(0, c.entry());
            return out;
        }
    }

    /** The same kind: the same part of Pen, the same class of error, from the same place. */
    private static String key(String what, Throwable e) {
        StackTraceElement[] s = e.getStackTrace();
        return SaiEnded.oneLine(what) + "|" + e.getClass().getName() + "|" + (s.length > 0 ? s[0] : "");
    }

    /** The error and where it happened, without the time and thread (those are in the headline). */
    private static String text(Throwable e) {
        String t = CrashLog.errorText(Thread.currentThread().getName(), e, 0);
        int nl = t.indexOf('\n');
        StringBuilder b = new StringBuilder("thread ").append(Thread.currentThread().getName());
        return b.append('\n').append(t.substring(nl + 1)).toString().trim();
    }

    /** Whole or not at all: Pen may be ended at any moment, and this file is kept for good. */
    private static void write() {
        StringBuilder b = new StringBuilder();
        for (Caught c : kinds.values()) c.write(b);
        try {
            File f = new File(dir, FILE), part = new File(dir, FILE + ".part");
            Files.write(part.toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(part.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (IOException ignored) {
            /* the next error writes them all again */
        }
    }

    private static List<Caught> read(File f) {
        List<Caught> out = new ArrayList<>();
        if (!f.isFile()) return out;
        try {
            List<String> piece = new ArrayList<>();
            for (String line : new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n")) {
                if (!line.equals(SEPARATOR)) {
                    piece.add(line);
                    continue;
                }
                Caught c = Caught.read(piece);
                if (c != null) out.add(c);
                piece.clear();
            }
        }
        catch (IOException ignored) {}
        return out;
    }

    /** For the tests: as after a new start of the app. */
    static void forgetForTests() {
        synchronized (LOCK) {
            kinds.clear();
            dir = null;
            version = "";
            log = (what, e) -> {};
        }
    }

    /* ---- threads ---- */

    private static ThreadFactory threads(String name, boolean daemon, int priority) {
        return r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(daemon);
            t.setPriority(priority);
            return t;
        };
    }

    /** One thread for repeating and later tasks, as Executors.newSingleThreadScheduledExecutor:
     *  a task that throws is noted, and a repeating one is run again next time. */
    public static ScheduledThreadPoolExecutor timer(String name) {
        return timer(name, Thread.NORM_PRIORITY);
    }

    public static ScheduledThreadPoolExecutor timer(String name, int priority) {
        return new Timer(name, threads(name, true, priority));
    }

    private static final class Timer extends ScheduledThreadPoolExecutor {
        private final String name;

        Timer(String name, ThreadFactory f) {
            super(1, f);
            this.name = name;
        }

        /* a lambda that returns nothing but always throws lands here too: noted, and its future says so */
        @Override
        public <V> ScheduledFuture<V> schedule(Callable<V> c, long delay, TimeUnit unit) {
            return super.schedule(() -> {
                try {
                    return c.call();
                }
                catch (Throwable e) {
                    caught(name, e);
                    throw e;
                }
            }, delay, unit);
        }

        /* execute() and submit() come here too */
        @Override
        public ScheduledFuture<?> schedule(Runnable r, long delay, TimeUnit unit) {
            return super.schedule(wrap(name, r), delay, unit);
        }

        @Override
        public ScheduledFuture<?> scheduleWithFixedDelay(Runnable r, long first, long every, TimeUnit unit) {
            return super.scheduleWithFixedDelay(wrap(name, r), first, every, unit);
        }

        @Override
        public ScheduledFuture<?> scheduleAtFixedRate(Runnable r, long first, long every, TimeUnit unit) {
            return super.scheduleAtFixedRate(wrap(name, r), first, every, unit);
        }
    }

    /** One thread that takes tasks in turn, as Executors.newSingleThreadExecutor:
     *  a task that throws is noted, the next ones are run as usual. */
    public static ThreadPoolExecutor worker(String name) {
        return worker(name, 1, Thread.NORM_PRIORITY, null);
    }

    /** `failed` (may be null) hears of a task that threw, on the worker's
     *  thread: whoever waits for that task must not wait for ever. */
    public static ThreadPoolExecutor worker(String name, int count, int priority, Consumer<Throwable> failed) {
        return new Worker(name, count, threads(name, true, priority), failed);
    }

    private static final class Worker extends ThreadPoolExecutor {
        private final String name;
        private final Consumer<Throwable> failed;

        Worker(String name, int count, ThreadFactory f, Consumer<Throwable> failed) {
            super(count, count, 0, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), f);
            this.name = name;
            this.failed = failed;
        }

        @Override
        public void execute(Runnable r) {
            super.execute(wrap(name, r, failed));
        }
    }

    /* ---- the picture (GL thread) ---- */

    /** So many frames in a row that cannot be drawn: not a hiccup, SAI's
     *  picture would stand still for good, so the app ends and says why. */
    static final int BAD_FRAMES_MAX = 30;
    private static int badFrames;

    /** A frame was drawn (GLRenderer). */
    public static void frameDrawn() {
        badFrames = 0;
    }

    /** A frame could not be drawn: noted, and thrown on once BAD_FRAMES_MAX came in a row. */
    public static void frameFailed(Throwable e) {
        caught("drawing SAI's picture", e);
        if (++badFrames < BAD_FRAMES_MAX) return;
        if (e instanceof Error) throw (Error) e;
        throw (RuntimeException) e;
    }

    /* ---- the UI thread ---- */

    private static final String OURS = "com.winlator.";

    /**
     * May an error that came out of the UI thread's message loop be left
     * behind, and the loop go on? Only when a click or a posted task of
     * Pen's (or Winlator's) own code threw: then Android had handed the
     * message over completely, and nothing of its own is half done.
     *
     * Not when Android was in the middle of its own work:
     *   Choreographer    a frame (measure, layout, draw, animations). After
     *                    an error there the window is never laid out again:
     *                    a frozen screen, worse than a crash;
     *   ActivityThread   opening, pausing or ending a screen: half open.
     *
     * Only the frames above the innermost Looper count: below it every stack
     * has ActivityThread.main.
     */
    static boolean mayGoOn(Throwable e) {
        boolean ours = false;
        for (StackTraceElement f : e.getStackTrace()) {
            String c = f.getClassName();
            if (c.equals("android.os.Looper") || c.equals("android.os.MessageQueue")) return ours;
            if (c.startsWith("android.view.Choreographer") || c.startsWith("android.app.ActivityThread")
                || c.startsWith("android.app.servertransaction.")
                || c.startsWith("android.view.ViewRootImpl") && f.getMethodName().contains("Traversal")) return false;
            if (c.startsWith(OURS)) ours = true;
        }
        /* no loop in the stack: cut short or not from there, not ours to judge */
        return false;
    }
}

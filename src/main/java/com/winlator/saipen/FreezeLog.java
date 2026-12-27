package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * What went on inside SAI each time it stopped answering (StuckSai), for
 * "Report a problem": the newest MAX, kept through every update of Pen.
 *
 * Why: SAI froze on 2026-11-29 and 2026-12-22, and nothing was left to say of
 * what. SAI had not crashed, so its own error log is empty; which of its
 * threads went round, whether the others had a core, and what the timelapse
 * was doing, was gone with the process.
 *
 * It must not slow the drawing (the owner, 2026-12-22): this class does
 * nothing at all until SAI has stopped answering, and then it works on a
 * thread of its own, at the lowest priority.
 *
 * Written down at once and again after every look: a frozen SAI is mostly
 * ended by swiping Pen away, and then nothing of Pen's runs any more.
 *
 * No Android types: the JVM tests give it the looks.
 */
final class FreezeLog {
    static final String FILE = "saipen-freezes.txt";
    static final int MAX = 10;
    /** Looked at again this many seconds later: still the same thread? Did every core for SAI help? */
    static final int[] AGAIN_S = {10, 60};
    private static final String BY_ITSELF = "over by itself";

    /** FreezeProbe.watch */
    interface Looks {
        List<String> watch(int tid, boolean brief);
    }

    private static final class Freeze {
        final int tid;
        final List<String> lines = new ArrayList<>();
        List<String> older;

        Freeze(int tid, String headline) {
            this.tid = tid;
            lines.add(headline);
        }
    }

    private final File file;
    private final Looks looks;
    private final Supplier<String> around;
    private final int msPerSecond;
    private ScheduledExecutorService thread;
    private Freeze now;

    /** around: the pen and the timelapse at this moment, in words. */
    FreezeLog(File filesDir, Looks looks, Supplier<String> around) {
        this(filesDir, looks, around, 1000);
    }

    /** msPerSecond: a test's shorter seconds between the looks. */
    FreezeLog(File filesDir, Looks looks, Supplier<String> around, int msPerSecond) {
        file = new File(filesDir, FILE);
        this.looks = looks;
        this.around = around;
        this.msPerSecond = msPerSecond;
    }

    /** SAI has stopped answering: its thread `tid` goes round. */
    void begun(int tid, String headline, String... lines) {
        begun(tid, headline, (Supplier<List<String>>) null, lines);
    }

    /**
     * where: where in its code SAI is, asked at once. A frozen SAI is mostly
     * ended by swiping Pen away, and then nobody can ask any more. Asking
     * stops SAI's threads for a moment some twenty times, so null for a SAI
     * that may only be drawing something heavy.
     */
    synchronized void begun(int tid, String headline, Supplier<List<String>> where, String... lines) {
        Freeze f = now = new Freeze(tid, headline);
        Collections.addAll(f.lines, lines);
        if (thread == null) thread = Guard.timer("sai-freeze-log", Thread.MIN_PRIORITY);
        thread.execute(() -> {
            note(f, Collections.emptyList());
            /* before the look, which takes a second; not if SAI went on meanwhile */
            if (where != null && f == current()) Guard.run("where in its code SAI is", () -> note(f, where.get()));
            look(f, 0);
        });
        for (int s : AGAIN_S) thread.schedule(() -> look(f, s), (long) s * msPerSecond, TimeUnit.MILLISECONDS);
    }

    /** SAI goes on: it was only busy. */
    void over(String words) {
        Freeze f = current();
        if (f == null) return;
        note(f, Collections.singletonList(BY_ITSELF + words));
        done(f);
    }

    /**
     * SAI is about to be ended by hand. headline: if no freeze was noticed
     * before (its threads wait for each other, or it was only slow). where:
     * where in its code SAI is, asked now, for there is nothing left to lose.
     * Takes a second or two.
     */
    void closing(String headline, Supplier<List<String>> where, String... closed) {
        Freeze f;
        Future<?> first = null;
        synchronized (this) {
            f = now;
            if (f == null) {
                Freeze unnoticed = f = now = new Freeze(-1, headline);
                if (thread == null) thread = Guard.timer("sai-freeze-log", Thread.MIN_PRIORITY);
                first = thread.submit(() -> look(unnoticed, 0));
            }
        }
        List<String> places = where.get();
        try {
            if (first != null) first.get(3, TimeUnit.SECONDS);
        }
        catch (Exception e) {
            Guard.caught("the look at SAI before closing it", e);
        }
        List<String> last = new ArrayList<>();
        Collections.addAll(last, closed);
        last.addAll(places);
        note(f, last);
        done(f);
    }

    void stop() {
        ScheduledExecutorService t;
        synchronized (this) {
            now = null;
            t = thread;
        }
        if (t != null) t.shutdownNow();
    }

    private synchronized Freeze current() {
        return now;
    }

    private synchronized void done(Freeze f) {
        if (now == f) now = null;
    }

    private void look(Freeze f, int later) {
        if (f != current()) return;
        List<String> l = new ArrayList<>(looks.watch(f.tid, later > 0));
        l.add(around.get());
        note(f, later == 0 ? l : Collections.singletonList(later + " s later: " + String.join("; ", l)));
    }

    /** More about the freeze `f`, unless it is over; written down at once. */
    private synchronized void note(Freeze f, List<String> lines) {
        if (f != now) return;
        f.lines.addAll(lines);
        if (f.older == null) f.older = entries(file.getParentFile());
        List<String> all = new ArrayList<>(f.older);
        all.add(0, CrashLog.entry(f.lines.get(0), f.lines.subList(1, f.lines.size()).toArray(new String[0])));
        /* the ones that were over by themselves go first: a long save, mostly */
        while (all.size() > MAX) {
            int out = all.size() - 1;
            for (int i = out; i > 0; i--) {
                if (all.get(i).contains("\n  " + BY_ITSELF)) {
                    out = i;
                    break;
                }
            }
            all.remove(out);
        }
        try {
            /* whole or not at all: Pen may be ended at any moment now */
            File part = new File(file.getPath() + ".part");
            Files.write(part.toPath(), CrashLog.join(all).getBytes(StandardCharsets.UTF_8));
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
        catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Pen up to 0.7.5 also noted the place in a program. Nobody needs it, so it is neither shown nor kept. */
    private static final Pattern PLACE_IN_A_PROGRAM = Pattern.compile("(?i)(\\.exe)\\+0x[0-9a-f]+");

    /** Every freeze noted, newest first: a headline, then indented lines. */
    static List<String> entries(File filesDir) {
        String text = CrashLog.readText(new File(filesDir, FILE));
        return CrashLog.split(text == null ? null : PLACE_IN_A_PROGRAM.matcher(text).replaceAll("$1"));
    }

    static final int WHERE_LINES = 10, WHERE_LINE = 1000;

    /**
     * winhandler.exe's answer to `ask`, which it writes to `answer`
     * (WHERE_SAI in winhandler/protocol.h), or that there was none within
     * waitMs. Only a few short lines of plain letters are taken from it.
     * One at a time: Close SAI may ask while the question asked at the start
     * of the freeze is still open, and both have the one answer file.
     */
    static synchronized List<String> where(File answer, Runnable ask, long waitMs) {
        answer.delete();
        ask.run();
        long until = System.nanoTime() + waitMs * 1_000_000;
        while (!answer.isFile() && System.nanoTime() < until) {
            try {
                Thread.sleep(20);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        String text = CrashLog.readText(answer);
        if (text == null) return Collections.singletonList("where in its code: no answer from winhandler.exe");
        List<String> out = new ArrayList<>();
        for (String l : text.split("\n")) {
            String clean = l.replaceAll("[^\\x20-\\x7e]", "").trim();
            if (clean.isEmpty() || out.size() >= WHERE_LINES) continue;
            out.add("in its code: " + clean.substring(0, Math.min(WHERE_LINE, clean.length())));
        }
        return out;
    }
}

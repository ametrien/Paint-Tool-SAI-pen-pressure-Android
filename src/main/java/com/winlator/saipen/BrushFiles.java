package com.winlator.saipen;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The small .ini files beside SAI's brush shapes, read by Pen before SAI does.
 *
 * When SAI starts it looks into every one of them for a section [Orders], three
 * times each, one after the other. Hardly any file has it (none of the 450 on the
 * owner's tablet, 2026-12-25), but each look is several requests to Android's
 * service for shared files, about 20 ms per file in all: 10 s of SAI's start.
 * Pen reads them while Wine still starts, a few at a time, and gives saistart.dll
 * the names of those without that section (StartHelp). Only reading: the files
 * stay as they are.
 */
final class BrushFiles {
    static final int THREADS = 4;
    /** Longer ones are left to Wine; SAI's own are 1 to 4 KB. */
    static final int MAX_BYTES = 64 * 1024;
    private static final int DEPTH = 4;

    private BrushFiles() {}

    /** Every .ini in the folders of SAI's settings folder, named from there as in
     *  Windows: "scatter\Stars.ini". */
    static List<String> inis(File settings) {
        List<String> out = new ArrayList<>();
        String[] top = settings.list();
        if (top != null) for (String name : top) if (maybeFolder(name)) add(out, new File(settings, name), name, 1);
        return out;
    }

    /* THE TRAP: no isDirectory() here. That is a request of its own for each of
     * some thousand files; list() alone gives all names with a few. */
    private static void add(List<String> out, File folder, String path, int depth) {
        String[] names = folder.list();              /* null: not a folder */
        if (names == null) return;
        for (String name : names) {
            if (name.toLowerCase(Locale.ROOT).endsWith(".ini")) out.add(path + '\\' + name);
            else if (depth < DEPTH && maybeFolder(name)) add(out, new File(folder, name), path + '\\' + name, depth + 1);
        }
    }

    /** A name without an ending like .bmp; a folder that has one is left to Wine. */
    private static boolean maybeFolder(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 || name.length() - dot > 5;
    }

    /** Might Windows find a section [Orders] in this text? The word itself is
     *  looked for, in any case, in 8-bit and in 16-bit text (its zero bytes are
     *  passed over): rather once too often, then Wine answers as always. */
    static boolean mayHaveOrders(byte[] text, int length) {
        final String word = "orders";
        int at = 0;
        for (int i = 0; i < length; i++) {
            int c = text[i];
            if (c == 0) continue;
            if (c >= 'A' && c <= 'Z') c += 32;
            if (c == word.charAt(at)) {
                if (++at == word.length()) return true;
            }
            else at = c == word.charAt(0) ? 1 : 0;
        }
        return false;
    }

    /** Those of the files that surely have no [Orders]. A file that cannot be read is not among them. */
    static List<String> withoutOrders(File settings, List<String> inis, int threads) throws InterruptedException {
        boolean[] without = new boolean[inis.size()];
        AtomicInteger next = new AtomicInteger();
        Runnable some = () -> {
            byte[] text = new byte[MAX_BYTES];
            for (int i; (i = next.getAndIncrement()) < without.length && !Thread.currentThread().isInterrupted(); )
                without[i] = !mayHaveOrders(new File(settings, inis.get(i).replace('\\', '/')), text);
        };
        List<Thread> others = new ArrayList<>();
        for (int t = 1; t < threads; t++) {
            Thread other = new Thread(Guard.wrap("reading brush files", some), "saipen-brush-files-" + t);
            other.setDaemon(true);
            other.start();
            others.add(other);
        }
        some.run();
        for (Thread other : others) other.join();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < without.length; i++) if (without[i]) out.add(inis.get(i));
        return out;
    }

    private static boolean mayHaveOrders(File f, byte[] text) {
        int n = 0;
        try (FileInputStream in = new FileInputStream(f)) {
            for (int r; n < text.length && (r = in.read(text, n, text.length - n)) > 0; ) n += r;
        }
        catch (IOException e) {
            return true;
        }
        return n == text.length || mayHaveOrders(text, n);
    }
}

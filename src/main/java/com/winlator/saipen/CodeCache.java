package com.winlator.saipen;

import android.util.Log;

import com.winlator.core.EnvVars;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SAI's start: Box64 keeps what it translated of Wine for the next start.
 *
 * Wine is x86-64 code, and Box64 translates it for ARM while it runs, in every
 * program of every start anew. It can write that down (its "DynaCache") and take
 * it from there. Winlator has this off. On a Galaxy Tab S6 Lite a start that reads
 * it is about 0.7 s shorter; one that writes it is not shorter at all. So one start
 * FILLs it and the ones after it only READ it.
 *
 * SAI's own code is not in it: Box64 keeps only what a program maps straight from
 * its file, and SAI's file is not laid out for that.
 *
 * THE TRAP: Box64 takes what it kept if the program's file still has the same SIZE.
 * Pen changes Wine's win32u.so in place (WineLookup, WineWindows) and brings its
 * own DLLs, which a new Pen may well have in the same size: then old code would run
 * in a new file. So Pen notes size and time of all these files before a start that
 * fills, and if one that something was kept of is not the same any more, all goes.
 * All goes too with another Pen, another SAI, and when SAI did not come up.
 *
 * It lies in the container, where Box64 puts it by itself, and goes with it.
 */
public final class CodeCache {
    /** Speed tests only, no switch in the app: 0 Box64 keeps nothing, as before.
     *      adb shell setprop debug.saipen.code_cache 0 */
    static final String PROP = "debug.saipen.code_cache";

    enum Way { OFF, FILL, READ }

    /* in the container, and in the app's Linux files (RootFS) */
    static final String FOLDER = ".cache/box64";
    static final String NOTE = "saipen-note.txt";
    static final String[] IN_CONTAINER = {".wine/drive_c/windows", ".wine/drive_c/windows/system32"};
    static final String[] IN_ROOT = {"opt/wine/bin", "opt/wine/lib/wine/x86_64-unix", "opt/wine/lib/wine/x86_64-windows",
        "lib/x86_64-linux-gnu", "usr/local/bin"};
    static final String BOX64 = "box64";

    /** Pen writes these anew before every start: their time says nothing. Another Pen is another `who`. */
    private static final Set<String> PENS = new HashSet<>(Arrays.asList("wintab32.dll", "winhandler.exe", "saistart.dll"));
    /** Without these two it is not filled: every program has them. */
    private static final String[] NEEDED = {"win32u.so", "ntdll.dll"};
    /** One Pen and one SAI: so many starts fill it at most, and so many that read it may fail in a row. Then it stays off. */
    static final int FILLS = 5, FAILS = 2;

    private static volatile boolean use, drop, cameUp;
    private static volatile String who = "";
    private static volatile File container;

    private CodeCache() {}

    /** Before SAI starts. who: this Pen and this SAI; drop: this start goes the old way (StartHelp.oldWay);
     *  cameUp: SAI came up in the start before. */
    static void prepare(File containerRoot, String who, boolean use, boolean drop, boolean cameUp) {
        container = containerRoot;
        CodeCache.who = who.replace('\n', ' ');
        CodeCache.use = use;
        CodeCache.drop = drop;
        CodeCache.cameUp = cameUp;
    }

    /** Right before Wine starts, when all its files are as they will be (GuestProgramLauncherComponent). */
    public static void apply(File rootDir, EnvVars env) {
        try {
            Way way = tell(rootDir, env);
            if (way != null) Log.i("SaiPen", "Box64's kept code: " + way);
        }
        catch (IOException | RuntimeException e) {
            Log.w("SaiPen", "Box64's kept code: not used: " + e);
        }
    }

    /** null: it is not for this start. */
    static Way tell(File rootDir, EnvVars env) throws IOException {
        File home = container;
        container = null;                /* for this start only */
        if (home == null || env == null || env.has("BOX64_DYNACACHE")) return null;   /* a speed test, or the person's own */
        File folder = new File(home, FOLDER);
        if (drop) clear(folder);
        if (drop || !use) return null;
        Way way = next(folder, home, rootDir, who, cameUp);
        if (way == Way.OFF) return way;
        env.put("BOX64_DYNACACHE", way == Way.FILL ? "1" : "2");
        env.put("BOX64_DYNACACHE_FOLDER", folder.getPath());
        env.put("BOX64_DYNACACHE_MIN", "1");        /* KB: small programs too */
        env.put("BOX64_DYNACACHE_COMPRESS", "0");   /* sooner read */
        return way;
    }

    /** What this start does with it. The note is written here, before Wine runs. */
    static Way next(File folder, File home, File rootDir, String who, boolean cameUp) throws IOException {
        Note was = Note.read(new File(folder, NOTE));
        Map<String, String> files = files(home, rootDir);
        if (was == null || !was.who.equals(who)) {
            clear(folder);
            was = new Note(who);
        }
        else if (was.way == Way.READ) was.fails = cameUp ? 0 : was.fails + 1;
        boolean kept = was.fills > 0 && was.way != Way.OFF && cameUp && same(folder, was.files, files);
        if (kept && (was.way == Way.READ || filled(folder))) was.way = Way.READ;
        else {
            if (!kept) {
                clear(folder);
                was.files = files;
            }
            was.way = was.way == Way.OFF || was.fails >= FAILS || was.fills >= FILLS ? Way.OFF : Way.FILL;
            if (was.way == Way.FILL) was.fills++;
        }
        was.write(folder);
        return was.way;
    }

    /** Is every file that something was kept of as it was then? What Pen cannot say that of goes. */
    static boolean same(File folder, Map<String, String> then, Map<String, String> now) {
        boolean same = String.valueOf(then.get(BOX64)).equals(now.get(BOX64));
        String[] all = folder.list();
        if (all == null) return false;
        for (String f : all) {
            if (!f.endsWith(".box64")) continue;
            String was = then.get(program(f)), is = now.get(program(f));
            if (was == null && is == null) same &= new File(folder, f).delete();
            else same &= was != null && was.equals(is);
        }
        return same;
    }

    private static boolean filled(File folder) {
        return kept(folder).containsAll(Arrays.asList(NEEDED));
    }

    /** The programs something was kept of. */
    static Set<String> kept(File folder) {
        Set<String> out = new HashSet<>();
        String[] all = folder.list();
        if (all != null) for (String f : all) if (f.endsWith(".box64")) out.add(program(f));
        return out;
    }

    /** "win32u.so-b2905096c39-1092066842.box64" is of win32u.so. */
    static String program(String kept) {
        int end = kept.lastIndexOf('-');
        if (end > 0) end = kept.lastIndexOf('-', end - 1);
        return end > 0 ? kept.substring(0, end) : kept;
    }

    /** Name to size and time, of every file with that name in Wine's folders. */
    static Map<String, String> files(File home, File rootDir) {
        List<File> folders = new ArrayList<>();
        for (String f : IN_CONTAINER) folders.add(new File(home, f));
        for (String f : IN_ROOT) folders.add(new File(rootDir, f));
        Map<String, String> out = new HashMap<>();
        for (int i = 0; i < folders.size(); i++) {
            File[] files = folders.get(i).listFiles();
            if (files == null) continue;
            for (File f : files) {
                if (!f.isFile()) continue;
                String name = f.getName().toLowerCase(java.util.Locale.ROOT);   /* as Box64 names them */
                String mark = i + ":" + f.length() + (PENS.contains(name) ? "" : "@" + f.lastModified());
                String before = out.get(name);
                out.put(name, before == null ? mark : before + " " + mark);
            }
        }
        return out;
    }

    /** All of it, but nothing else that may lie there. */
    static void clear(File folder) {
        File[] files = folder.listFiles();
        if (files == null) return;
        for (File f : files) {
            String n = f.getName();
            if (n.endsWith(".box64") || n.contains(".box64.tmp.") || n.equals(NOTE)) f.delete();
        }
    }

    /** What Pen knows about it from the start before. */
    static final class Note {
        String who;
        Way way = Way.FILL;
        int fills, fails;
        Map<String, String> files = new HashMap<>();

        Note(String who) {
            this.who = who;
        }

        /** null: there is none, or it was cut off. */
        static Note read(File file) throws IOException {
            if (!file.isFile()) return null;
            String[] lines = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).split("\n", -1);
            if (lines.length < 3 || !lines[lines.length - 1].equals("end")) return null;
            try {
                Note n = new Note(lines[0]);
                String[] state = lines[1].split(" ");
                n.way = Way.valueOf(state[0]);
                n.fills = Integer.parseInt(state[1]);
                n.fails = Integer.parseInt(state[2]);
                for (int i = 2; i < lines.length - 1; i++) {
                    int tab = lines[i].indexOf('\t');
                    n.files.put(lines[i].substring(0, tab), lines[i].substring(tab + 1));
                }
                return n;
            }
            catch (RuntimeException e) {
                return null;
            }
        }

        void write(File folder) throws IOException {
            if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("cannot create " + folder);
            StringBuilder b = new StringBuilder(who).append('\n').append(way).append(' ').append(fills).append(' ').append(fails).append('\n');
            for (Map.Entry<String, String> f : files.entrySet()) b.append(f.getKey()).append('\t').append(f.getValue()).append('\n');
            Files.write(new File(folder, NOTE).toPath(), b.append("end").toString().getBytes(StandardCharsets.UTF_8));
        }
    }
}

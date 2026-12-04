package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Pattern;

/**
 * SAI's recovery data: hisdata, one folder per SAI session (20261204.192730.1),
 * in C: users/xuser/AppData/Local/SYSTEMAX Software Development/SAIv2. SAI
 * keeps each drawing's history there while it runs, and after a session that
 * did not end with SAI closing itself (Winlator's Exit, an app update, a
 * frozen SAI stopped) it is what SAI's Recover Work brings unsaved work back
 * from ("Aborted Works are detected...").
 *
 * The folders pile up, and SAI goes through all of them each time it closes
 * ("SAI is deleting expired recovery data"): 163 of them, 911 MB, made closing
 * SAI take 7 to 8 seconds instead of 1 to 2 (2026-12-04, Tab S6 Lite).
 *
 * THE TRAP: this is not junk. Deleting it is ONLY ever done by hand, from the
 * button under Speed, after two warnings (the owner, 2026-12-04). An earlier
 * try cleared it by itself at every start and lost the owner's recovery data.
 *
 * No Android types: the JVM tests use a fake folder and a fake /proc.
 */
public final class SaiHistory {
    private SaiHistory() {}

    /** hisdata, under Wine's prefix (.wine). No backslash before "users"
     *  here: javac reads a backslash-u as a character code, even in a comment. */
    static final String HISDATA =
        "drive_c/users/xuser/AppData/Local/SYSTEMAX Software Development/SAIv2/hisdata";

    /** A session's folder: date.time.number, as SAI names them. Anything
     *  else in hisdata is left alone. */
    private static final Pattern SESSION = Pattern.compile("\\d{8}\\.\\d{6}\\.\\d{1,6}");

    static boolean isSessionFolder(String name) {
        return name != null && SESSION.matcher(name).matches();
    }

    /** Session folders, and the bytes in them. */
    public static final class Size {
        public final int folders;
        public final long bytes;
        Size(int folders, long bytes) { this.folders = folders; this.bytes = bytes; }
        public long megabytes() { return (bytes + 512 * 1024) / (1024 * 1024); }
        @Override public String toString() { return folders + " folders, " + megabytes() + " MB"; }
    }

    /** What SAI keeps in `prefix`'s hisdata now; nothing is changed. */
    public static Size measure(File prefix) {
        File[] entries = new File(prefix, HISDATA).listFiles();
        if (entries == null) return new Size(0, 0);
        int folders = 0;
        long bytes = 0;
        for (File e : entries) {
            if (!isSession(e)) continue;
            folders++;
            bytes += sizeOf(e);
        }
        return new Size(folders, bytes);
    }

    /**
     * Deletes the session folders in `prefix`'s hisdata and returns what went.
     * Null, and nothing touched, while a Wine program runs (wineRunning): one
     * of the folders may be a running SAI's.
     */
    public static Size clear(File prefix, File proc) {
        if (wineRunning(proc)) return null;
        File[] entries = new File(prefix, HISDATA).listFiles();
        if (entries == null) return new Size(0, 0);
        int folders = 0;
        long[] bytes = {0};
        for (File e : entries) {
            if (!isSession(e)) continue;
            if (deleteTree(e, bytes)) folders++;
        }
        return new Size(folders, bytes[0]);
    }

    private static boolean isSession(File e) {
        return isSessionFolder(e.getName()) && !Files.isSymbolicLink(e.toPath()) && e.isDirectory();
    }

    private static long sizeOf(File f) {
        if (Files.isSymbolicLink(f.toPath())) return 0;
        if (!f.isDirectory()) return f.length();
        long n = 0;
        File[] inside = f.listFiles();
        if (inside != null) for (File i : inside) n += sizeOf(i);
        return n;
    }

    /** Deletes `f` and all in it. A link is deleted itself, never followed. */
    private static boolean deleteTree(File f, long[] bytes) {
        if (!Files.isSymbolicLink(f.toPath()) && f.isDirectory()) {
            File[] inside = f.listFiles();
            if (inside != null) for (File i : inside) deleteTree(i, bytes);
        }
        else bytes[0] += f.length();
        return f.delete();
    }

    /**
     * Does a Wine program run in the app (wineserver, or a Windows program,
     * whose name Box64 puts in proc/<pid>/comm)?
     */
    static boolean wineRunning(File proc) {
        File[] entries = proc.listFiles();
        if (entries == null) return false;
        for (File e : entries) {
            if (!isPid(e.getName())) continue;
            try {
                String comm = new String(Files.readAllBytes(new File(e, "comm").toPath()),
                                         StandardCharsets.UTF_8).trim().toLowerCase(java.util.Locale.ROOT);
                if (comm.equals("wineserver") || comm.endsWith(".exe")) return true;
            }
            catch (IOException ignored) {
                /* the process ended while we looked */
            }
        }
        return false;
    }

    private static boolean isPid(String name) {
        if (name.isEmpty()) return false;
        for (int i = 0; i < name.length(); i++) if (!Character.isDigit(name.charAt(i))) return false;
        return true;
    }
}

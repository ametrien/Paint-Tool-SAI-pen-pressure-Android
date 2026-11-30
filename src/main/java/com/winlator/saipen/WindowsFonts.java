package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The device's fonts as files of C:\windows\Fonts, for SAI's Text tool.
 *
 * What is known (2026-11-30): SAI Alpha.2026.10.19's Text tool reads font
 * FILES with its own engine and only lists Tahoma, which then draws empty
 * squares. Wine already loads Android's fonts (fontconfig reads
 * /system/fonts), but the registry names them by an outside path
 * (?? unix /system/fonts/..., spelled with backslashes; none here: javac reads backslash-u as a character code), the kind of "temporarily installed" font
 * only SAI 11.20 learned to read. And C:\windows\Fonts is empty in SAI Pen:
 * Winlator's Microsoft fonts are left out (licence), and Wine's own
 * tahoma.ttf sits in Wine's data folder, not there.
 *
 * So each start, before Wine runs, that folder gets a symbolic link per
 * device font (and one to Wine's own Tahoma). To Wine and SAI they are
 * ordinary files in C:\windows\Fonts; nothing is copied or shipped.
 *
 * THE TRAPS:
 *
 *   1. Only TrueType outlines (a 'glyf' table, no 'CFF '): 10.19 cannot
 *      read CFF (Noto Sans CJK is CFF), and 11.20 throws on some fonts
 *      (issue #11). Told by the font's tables, not by the file ending.
 *   2. Never touch a real file: a font the person put there stays, and no
 *      link is made over it. Only links pointing into the folders we link
 *      from are ours to remove.
 *   3. Fonts change with Android updates: links whose target is gone or no
 *      longer qualifies are removed.
 *
 * No Android types: the JVM tests make real links on the Mac.
 */
public final class WindowsFonts {
    private WindowsFonts() {}

    /** What sync() did, for the log. */
    public static final class Result {
        public int linked, kept, removed, skipped;

        @Override
        public String toString() {
            return linked + " new, " + kept + " kept, " + removed + " removed, " + skipped + " skipped";
        }
    }

    /**
     * Links every TrueType font of `deviceFonts` (and `wineTahoma`, if it
     * exists) into `fontsDir`.
     */
    public static Result sync(File fontsDir, File deviceFonts, File wineTahoma) throws IOException {
        Result r = new Result();
        fontsDir.mkdirs();
        Set<String> wanted = new HashSet<>();

        if (wineTahoma != null && wineTahoma.isFile()) {
            link(fontsDir, "tahoma.ttf", wineTahoma, r, wanted);
        }
        File[] files = deviceFonts.listFiles();
        if (files != null) {
            java.util.Arrays.sort(files);
            for (File f : files) {
                if (!f.isFile()) continue;
                if (!isTrueType(f)) { r.skipped++; continue; }
                link(fontsDir, f.getName(), f, r, wanted);
            }
        }

        /* THE TRAP 3: our old links that are no longer wanted */
        File[] inside = fontsDir.listFiles();
        if (inside != null) {
            for (File f : inside) {
                Path p = f.toPath();
                if (!Files.isSymbolicLink(p)) continue;
                if (wanted.contains(f.getName().toLowerCase(Locale.ROOT))) continue;
                if (isOurs(Files.readSymbolicLink(p), deviceFonts, wineTahoma)) {
                    Files.delete(p);
                    r.removed++;
                }
            }
        }
        return r;
    }

    private static void link(File fontsDir, String name, File target, Result r, Set<String> wanted)
            throws IOException {
        String key = name.toLowerCase(Locale.ROOT);
        if (wanted.contains(key)) return;           /* same name twice (case aside): first wins */
        Path link = new File(fontsDir, name).toPath();
        Path to = target.toPath();
        File existing = find(fontsDir, key);
        if (existing != null) {
            Path e = existing.toPath();
            if (!Files.isSymbolicLink(e)) { r.skipped++; return; }   /* THE TRAP 2 */
            if (existing.getName().equals(name) && Files.readSymbolicLink(e).equals(to)) {
                wanted.add(key);
                r.kept++;
                return;
            }
            Files.delete(e);
        }
        Files.createSymbolicLink(link, to);
        wanted.add(key);
        r.linked++;
    }

    /** The entry of `dir` named `lowerName`, case aside (Windows ignores case). */
    private static File find(File dir, String lowerName) {
        File[] inside = dir.listFiles();
        if (inside == null) return null;
        for (File f : inside) {
            if (f.getName().toLowerCase(Locale.ROOT).equals(lowerName)
                && (Files.exists(f.toPath(), LinkOption.NOFOLLOW_LINKS))) return f;
        }
        return null;
    }

    private static boolean isOurs(Path target, File deviceFonts, File wineTahoma) {
        if (wineTahoma != null && target.equals(wineTahoma.toPath())) return true;
        Path parent = target.getParent();
        return parent != null && parent.equals(deviceFonts.toPath());
    }

    /**
     * True for a TrueType font (or collection, judged by its first font)
     * with 'glyf' outlines and no CFF. False for anything else or unreadable.
     */
    public static boolean isTrueType(File f) {
        try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
            long start = 0;
            int tag = in.readInt();
            if (tag == 0x74746366) {                /* "ttcf": its first font */
                in.seek(12);
                start = in.readInt() & 0xffffffffL;
                in.seek(start);
                tag = in.readInt();
            }
            if (tag != 0x00010000 && tag != 0x74727565) return false;   /* 1.0 or "true"; "OTTO" is CFF */
            int n = in.readUnsignedShort();
            if (n <= 0 || n > 200) return false;
            boolean glyf = false;
            for (int i = 0; i < n; i++) {
                in.seek(start + 12 + 16L * i);
                int t = in.readInt();
                if (t == 0x676c7966) glyf = true;                       /* "glyf" */
                if (t == 0x43464620 || t == 0x43464632) return false;   /* "CFF ", "CFF2" */
            }
            return glyf;
        }
        catch (IOException | RuntimeException e) {
            return false;
        }
    }
}

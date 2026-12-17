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
 *      And only fonts with Latin letters (A and a in the cmap): on a Galaxy
 *      Tab S6 Lite 179 of the 200 TrueType fonts are for one other script
 *      (Arabic, Bengali...), emoji or digits only, and every letter typed
 *      with them was an empty square in SAI (tested 2026-11-30).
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
        /** Own fonts (SAI Drawings/Fonts) linked or kept, and ones left out (not TrueType). */
        public int own, ownSkipped;

        @Override
        public String toString() {
            return linked + " new, " + kept + " kept, " + removed + " removed, " + skipped + " skipped"
                + "; own fonts: " + own + " in, " + ownSkipped + " not TrueType";
        }
    }

    /**
     * Links every TrueType font of `deviceFonts` (and `wineTahoma`, if it
     * exists) into `fontsDir`.
     */
    public static Result sync(File fontsDir, File deviceFonts, File wineTahoma) throws IOException {
        return sync(fontsDir, deviceFonts, wineTahoma, java.util.Collections.<String>emptyList());
    }

    /**
     * The same, also with the fonts for the person's `languages` (codes such
     * as "el", "ja": the device's languages, its keyboards' languages, SAI's
     * menu language). Latin fonts stay either way: every language's text
     * has Latin letters at times. On a Galaxy Tab S6 Lite every Japanese
     * font (Noto Sans and Serif CJK, Samsung's SEC CJK) is CFF, so none
     * qualifies there: SAI 10.19 cannot draw Japanese with them at all.
     */
    public static Result sync(File fontsDir, File deviceFonts, File wineTahoma,
                              java.util.Collection<String> languages) throws IOException {
        return sync(fontsDir, deviceFonts, wineTahoma, languages, null);
    }

    /** How many folders deep own fonts are looked for: a font pack
     *  unpacked into SAI Drawings/Fonts often sits in a folder or two. */
    static final int OWN_DEPTH = 3;

    /**
     * The same, also with the person's own fonts: every TrueType font under
     * `ownFonts` (Documents/SAI Drawings/Fonts, F:\Fonts in SAI; #20),
     * OWN_DEPTH folders deep. They were picked on purpose, so no letter
     * check (a Japanese-only or symbol font is wanted there), only the
     * TrueType one: CFF fonts (most .otf) SAI 10.19 cannot read and 11.20
     * may throw on (THE TRAP 1). They come first, so an own font wins over
     * a device font of the same file name. Wine reads fonts when it starts:
     * a new one shows up after SAI is started again.
     */
    public static Result sync(File fontsDir, File deviceFonts, File wineTahoma,
                              java.util.Collection<String> languages, File ownFonts) throws IOException {
        java.util.List<int[]> scripts = scriptsFor(languages);
        Result r = new Result();
        fontsDir.mkdirs();
        Set<String> wanted = new HashSet<>();

        if (ownFonts != null) linkOwn(fontsDir, ownFonts, 0, r, wanted);
        if (wineTahoma != null && wineTahoma.isFile()) {
            link(fontsDir, "tahoma.ttf", wineTahoma, r, wanted);
        }
        File[] files = deviceFonts.listFiles();
        if (files != null) {
            java.util.Arrays.sort(files);
            for (File f : files) {
                if (!f.isFile()) continue;
                if (!isTrueType(f, scripts)) { r.skipped++; continue; }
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
                if (isOurs(Files.readSymbolicLink(p), deviceFonts, wineTahoma, ownFonts)) {
                    Files.delete(p);
                    r.removed++;
                }
            }
        }
        return r;
    }

    private static void linkOwn(File fontsDir, File dir, int depth, Result r, Set<String> wanted)
            throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;
        java.util.Arrays.sort(files);
        for (File f : files) {
            if (f.getName().startsWith(".")) continue;
            if (f.isDirectory()) {
                if (depth + 1 < OWN_DEPTH) linkOwn(fontsDir, f, depth + 1, r, wanted);
                continue;
            }
            if (!f.isFile()) continue;
            if (!isTrueType(f, null)) { r.ownSkipped++; continue; }
            int before = r.linked + r.kept;
            link(fontsDir, f.getName(), f, r, wanted);
            if (r.linked + r.kept > before) r.own++;
        }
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

    private static boolean isOurs(Path target, File deviceFonts, File wineTahoma, File ownFonts) {
        if (wineTahoma != null && target.equals(wineTahoma.toPath())) return true;
        if (ownFonts != null && target.startsWith(ownFonts.toPath())) return true;
        Path parent = target.getParent();
        return parent != null && parent.equals(deviceFonts.toPath());
    }

    /**
     * True for a TrueType font (or collection, judged by its first font)
     * with 'glyf' outlines, no CFF, and the letters A and a (THE TRAP 1).
     * False for anything else or unreadable.
     */
    public static boolean isTrueType(File f) {
        return isTrueType(f, java.util.Collections.<int[]>emptyList());
    }

    /** isTrueType(), where a font with every letter of one of `scripts`
     *  (scriptsFor()) counts too; with `scripts` null, any letters do
     *  (an own font, picked on purpose). */
    public static boolean isTrueType(File f, java.util.List<int[]> scripts) {
        try (RandomAccessFile in = new RandomAccessFile(f, "r")) {
            return isTrueType(in, scripts);
        }
        catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static boolean isTrueType(RandomAccessFile in, java.util.List<int[]> scripts) throws IOException {
        {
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
            long cmap = -1, cmapLength = 0;
            for (int i = 0; i < n; i++) {
                in.seek(start + 12 + 16L * i);
                int t = in.readInt();
                if (t == 0x676c7966) glyf = true;                       /* "glyf" */
                if (t == 0x43464620 || t == 0x43464632) return false;   /* "CFF ", "CFF2" */
                if (t == 0x636d6170) {                                  /* "cmap" */
                    in.readInt();                                       /* checksum */
                    cmap = in.readInt() & 0xffffffffL;
                    cmapLength = in.readInt() & 0xffffffffL;
                }
            }
            if (!glyf || cmap < 0 || cmapLength < 4 || cmapLength > 8 << 20) return false;
            if (scripts == null) return true;
            byte[] table = new byte[(int) cmapLength];
            in.seek(cmap);
            in.readFully(table);
            if (hasChar(table, 'A') && hasChar(table, 'a')) return true;
            for (int[] letters : scripts) {
                boolean all = true;
                for (int c : letters) all &= hasChar(table, c);
                if (all) return true;
            }
            return false;
        }
    }

    /**
     * Sample letters of each language's script that a font must have to be
     * taken for it. Languages written in Latin letters need nothing more.
     * Old codes (iw, in, ji) as Android's Locale may still give them.
     */
    private static final java.util.Map<String, int[]> SCRIPT = new java.util.HashMap<>();
    static {
        int[] cyrillic = {0x0436, 0x044F};          /* ж я */
        for (String l : new String[] {"ru", "uk", "be", "bg", "sr", "mk", "kk", "ky", "mn", "tg", "tt", "ba", "cv"})
            SCRIPT.put(l, cyrillic);
        SCRIPT.put("el", new int[] {0x03B1, 0x03C9});
        for (String l : new String[] {"he", "iw", "yi", "ji"}) SCRIPT.put(l, new int[] {0x05D0});
        for (String l : new String[] {"ar", "fa", "ur", "ps", "ckb", "sd", "ug"}) SCRIPT.put(l, new int[] {0x0627, 0x0628});
        SCRIPT.put("ja", new int[] {0x3042, 0x30A2, 0x65E5});   /* あ ア 日 */
        SCRIPT.put("zh", new int[] {0x4E2D, 0x6587});           /* 中 文 */
        SCRIPT.put("ko", new int[] {0xD55C, 0xAE00});           /* 한 글 */
        SCRIPT.put("th", new int[] {0x0E01});
        SCRIPT.put("lo", new int[] {0x0E81});
        for (String l : new String[] {"hi", "mr", "ne", "sa", "kok", "mai"}) SCRIPT.put(l, new int[] {0x0915});
        for (String l : new String[] {"bn", "as"}) SCRIPT.put(l, new int[] {0x0995});
        SCRIPT.put("ta", new int[] {0x0B95});
        SCRIPT.put("te", new int[] {0x0C15});
        SCRIPT.put("kn", new int[] {0x0C95});
        SCRIPT.put("ml", new int[] {0x0D15});
        SCRIPT.put("gu", new int[] {0x0A95});
        SCRIPT.put("pa", new int[] {0x0A15});
        SCRIPT.put("or", new int[] {0x0B15});
        SCRIPT.put("si", new int[] {0x0D9A});
        SCRIPT.put("my", new int[] {0x1000});
        SCRIPT.put("km", new int[] {0x1780});
        SCRIPT.put("ka", new int[] {0x10D0});
        SCRIPT.put("hy", new int[] {0x0561});
        for (String l : new String[] {"am", "ti"}) SCRIPT.put(l, new int[] {0x1200});
        SCRIPT.put("bo", new int[] {0x0F40});
    }

    /** The sample letters for `languages` (language codes or tags such as
     *  "el", "ja-JP", "zh_TW"); Latin-script and unknown ones give nothing. */
    public static java.util.List<int[]> scriptsFor(java.util.Collection<String> languages) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (String tag : languages) {
            if (tag == null) continue;
            String lang = tag.trim().toLowerCase(Locale.ROOT).split("[-_]", 2)[0];
            int[] letters = SCRIPT.get(lang);
            if (letters != null && !out.contains(letters)) out.add(letters);
        }
        return out;
    }

    /** Whether a cmap table maps `c`, by any of its format 4 or 12 subtables. */
    static boolean hasChar(byte[] cmap, int c) {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(cmap);
        int count = b.getShort(2) & 0xffff;
        for (int i = 0; i < count; i++) {
            int at = b.getInt(4 + 8 * i + 4);
            if (at < 0 || at + 4 > cmap.length) continue;
            int format = b.getShort(at) & 0xffff;
            if (format == 4) {
                int segs = (b.getShort(at + 6) & 0xffff) / 2;
                int ends = at + 14, starts = ends + 2 * segs + 2;
                if (starts + 2 * segs > cmap.length) continue;
                for (int s = 0; s < segs; s++) {
                    int end = b.getShort(ends + 2 * s) & 0xffff;
                    int first = b.getShort(starts + 2 * s) & 0xffff;
                    if (first <= c && c <= end && first != 0xffff) return true;
                }
            }
            else if (format == 12) {
                long groups = b.getInt(at + 12) & 0xffffffffL;
                for (long g = 0; g < groups && at + 16 + 12 * (g + 1) <= cmap.length; g++) {
                    long first = b.getInt((int) (at + 16 + 12 * g)) & 0xffffffffL;
                    long end = b.getInt((int) (at + 20 + 12 * g)) & 0xffffffffL;
                    if (first <= c && c <= end) return true;
                }
            }
        }
        return false;
    }
}

package com.winlator.saipen;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * The person's own fonts for SAI's Text tool (#20): Documents/SAI Drawings/Fonts,
 * F:\Fonts in SAI. WindowsFonts links them into C:\windows\Fonts when SAI
 * starts; this counts them and adds picked files (a font, or a zip of fonts)
 * for the Brushes page's Fonts card.
 *
 * Only TrueType fonts are kept (WindowsFonts.isTrueType with no letter check):
 * a CFF font (most .otf) is not copied, and its name is given back so the
 * person can be told to convert it.
 *
 * No Android types: the JVM tests use real folders.
 */
public final class OwnFonts {
    private OwnFonts() {}

    /** File endings taken from a zip (other files in a font pack: licences, pictures). */
    private static final String[] FONT_ENDINGS = {".ttf", ".ttc", ".otf", ".otc"};

    /** What add() did. */
    public static final class Added {
        /** Fonts now in the folder (new or replaced). */
        public final List<String> added = new ArrayList<>();
        /** Fonts left out: not TrueType inside (CFF), or unreadable. */
        public final List<String> notTrueType = new ArrayList<>();
    }

    /** How many fonts under `dir` SAI will get (TrueType, WindowsFonts.OWN_DEPTH deep). */
    public static int count(File dir) {
        return count(dir, 0);
    }

    private static int count(File dir, int depth) {
        File[] files = dir.listFiles();
        if (files == null) return 0;
        int n = 0;
        for (File f : files) {
            if (f.getName().startsWith(".")) continue;
            if (f.isDirectory()) {
                if (depth + 1 < WindowsFonts.OWN_DEPTH) n += count(f, depth + 1);
            }
            else if (f.isFile() && WindowsFonts.isTrueType(f, null)) n++;
        }
        return n;
    }

    /** Whether `name` ends like a font file. */
    static boolean looksLikeFont(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        for (String e : FONT_ENDINGS) if (n.endsWith(e)) return true;
        return false;
    }

    /**
     * Adds one picked file, `name` read from `in`: a zip gives every font
     * file inside it (folders flattened), anything else is taken as a font.
     * A font of the same name is replaced.
     */
    public static void add(File dir, String name, InputStream in, Added out) throws IOException {
        dir.mkdirs();
        if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            ZipInputStream zip = new ZipInputStream(in);
            ZipEntry e;
            while ((e = zip.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                String inner = baseName(e.getName());
                if (inner.isEmpty() || inner.startsWith(".") || !looksLikeFont(inner)) continue;
                addOne(dir, inner, zip, out);
            }
            return;
        }
        addOne(dir, baseName(name), in, out);
    }

    private static void addOne(File dir, String name, InputStream in, Added out) throws IOException {
        if (name.isEmpty()) name = "font.ttf";
        File tmp = new File(dir, ".adding-" + name);
        try (OutputStream o = new FileOutputStream(tmp)) {
            byte[] buf = new byte[64 * 1024];
            int r;
            while ((r = in.read(buf)) > 0) o.write(buf, 0, r);
        }
        if (!WindowsFonts.isTrueType(tmp, null)) {
            tmp.delete();
            out.notTrueType.add(name);
            return;
        }
        File to = new File(dir, name);
        if (to.exists() && !to.delete()) {
            tmp.delete();
            throw new IOException("could not replace " + name);
        }
        if (!tmp.renameTo(to)) {
            tmp.delete();
            throw new IOException("could not write " + name);
        }
        if (!out.added.contains(name)) out.added.add(name);
    }

    /** The last part of a path in a zip or a picked name, with nothing that leaves the folder. */
    static String baseName(String path) {
        String n = path.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).trim();
        if (n.equals(".") || n.equals("..")) return "";
        return n;
    }
}

package com.winlator.saipen;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

/**
 * A picture chosen, dropped or shared goes into F:\References (RefStore) as
 * a copy under its own name: the original is only read.
 *
 * The copy is written next to the others under a hidden name first and gets
 * its real name when it is whole, so a copy that broke off is never shown.
 * PNG, JPEG and BMP are kept byte for byte: SAI opens those. Which kind a
 * file is, its first bytes say, not its name (a browser saves a WebP as .jpg).
 *
 * Only java.io: the JVM tests check the names and the copies. Reading the
 * picture and turning the other kinds into one SAI opens is RefPictures.
 */
public final class RefAdd {
    /** The kinds kept as they are, with the name's end for each. */
    public enum Kind {
        PNG(".png"), JPEG(".jpg"), BMP(".bmp"), OTHER("");

        public final String end;

        Kind(String end) {
            this.end = end;
        }
    }

    static final String PART = ".adding-", PART_END = ".part";
    /** A copy that broke off (Pen was ended) is cleared away after this. */
    static final long STALE_MS = 60 * 60 * 1000;
    /** The longest name, in bytes (Android's limit is 255), with room for
     *  " (12)" and the end. */
    static final int NAME_BYTES = 200;

    private RefAdd() {}

    /** What the first bytes say the file is. */
    public static Kind kind(byte[] b, int n) {
        if (n >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
            && b[4] == 13 && b[5] == 10 && b[6] == 26 && b[7] == 10) return Kind.PNG;
        if (n >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return Kind.JPEG;
        if (n >= 18 && b[0] == 'B' && b[1] == 'M') {
            /* the size of the header after the first 14 bytes */
            int h = (b[14] & 0xFF) | (b[15] & 0xFF) << 8 | (b[16] & 0xFF) << 16 | (b[17] & 0xFF) << 24;
            if (h == 12 || h >= 40 && h <= 124) return Kind.BMP;
        }
        return Kind.OTHER;
    }

    public static Kind kind(File f) throws IOException {
        byte[] b = new byte[18];
        int n = 0;
        try (InputStream in = new FileInputStream(f)) {
            for (int r; n < b.length && (r = in.read(b, n, b.length - n)) > 0; ) n += r;
        }
        return kind(b, n);
    }

    /**
     * The name for the copy: the picture's own, as near as Windows allows,
     * with the end that fits what it is. "Апельсины.JPG" stays, "a/b:c?.webp"
     * turned into a PNG is "b_c_.png". Never empty, never hidden.
     */
    public static String fileName(String given, String end) {
        String n = given == null ? "" : given;
        n = n.substring(Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\')) + 1);
        n = Normalizer.normalize(n, Normalizer.Form.NFC);
        StringBuilder b = new StringBuilder();
        for (int i = 0, c; i < n.length(); i += Character.charCount(c)) {
            c = n.codePointAt(i);
            int type = Character.getType(c);
            /* joiners stay, letters and emoji need them; other marks that are
             * not seen go: one of them can turn a name round (exe.gpj) */
            if (c != 0x200C && c != 0x200D && (type == Character.CONTROL || type == Character.FORMAT
                || type == Character.SURROGATE || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR)) continue;
            b.appendCodePoint("*?\"<>|:".indexOf(c) >= 0 ? '_' : c);
        }
        String base = b.toString(), kept = end;
        int dot = base.lastIndexOf('.');
        if (dot >= 0 && RefStore.isPicture("x" + base.substring(dot))) {
            /* .JPG or .jpeg is right for a JPEG: left as it is */
            if (sameKind(base.substring(dot), end)) kept = base.substring(dot);
            base = base.substring(0, dot);
        }
        base = trim(base);
        if (base.isEmpty()) base = "picture";
        if (base.matches("(?i)(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?")) base = "_" + base;
        return trim(cut(base, NAME_BYTES)) + kept;
    }

    private static boolean sameKind(String a, String end) {
        String l = a.toLowerCase(Locale.ROOT);
        return l.equals(end) || l.equals(".jpeg") && end.equals(Kind.JPEG.end);
    }

    /** No dot or space at either end: hidden here, refused by Windows. */
    private static String trim(String s) {
        int a = 0, z = s.length();
        while (a < z && (s.charAt(a) == '.' || Character.isWhitespace(s.charAt(a)))) a++;
        while (z > a && (s.charAt(z - 1) == '.' || Character.isWhitespace(s.charAt(z - 1)))) z--;
        return s.substring(a, z);
    }

    /** At most `max` bytes in UTF-8, no letter cut in half. */
    private static String cut(String s, int max) {
        int bytes = 0, i = 0;
        while (i < s.length()) {
            int c = s.codePointAt(i);
            bytes += c < 0x80 ? 1 : c < 0x800 ? 2 : c < 0x10000 ? 3 : 4;
            if (bytes > max) break;
            i += Character.charCount(c);
        }
        return s.substring(0, i);
    }

    /**
     * Whether a link from another app may be read for a copy: only what an
     * app offers (content:), and nothing of Pen's own. Without this, another
     * app could name one of Pen's private files (SAI's licence is among
     * them) and have Pen itself copy it to a folder everyone can read.
     */
    public static boolean mayRead(String scheme, String authority, String ownPackage) {
        if (!"content".equalsIgnoreCase(scheme) || authority == null || authority.isEmpty()) return false;
        /* "10@..." names another user of the device */
        String a = authority.substring(authority.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
        String own = ownPackage.toLowerCase(Locale.ROOT);
        return !a.isEmpty() && !a.equals(own) && !a.startsWith(own + ".");
    }

    /** A new hidden file to write into; the folder is made if needed. */
    public static File part(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) throw new IOException("no folder " + dir);
        return new File(dir, PART + UUID.randomUUID() + PART_END);
    }

    /** Copies that broke off long ago: ours by their name, no picture is one. */
    public static void clearOld(File dir, long now) {
        File[] old = dir.listFiles((d, n) -> n.startsWith(PART) && n.endsWith(PART_END));
        if (old != null) for (File f : old) if (now - f.lastModified() > STALE_MS) f.delete();
    }

    /** All of `in` into `to`. Anything that goes wrong leaves no file behind. */
    public static void copy(InputStream in, File to) throws IOException {
        boolean whole = false;
        try (OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[256 * 1024];
            for (int n; (n = in.read(buf)) >= 0; ) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("stopped");
                out.write(buf, 0, n);
            }
            whole = true;
        }
        finally {
            if (!whole) to.delete();
        }
    }

    /**
     * The whole copy gets its name: `name`, or "name (2)" if another picture
     * has that one. The very same picture there already is not kept twice:
     * it comes to the front instead. `at`: its place in the order.
     */
    public static File place(File dir, String name, File part, long at) throws IOException {
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name, end = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; ; i++) {
            File to = new File(dir, i == 1 ? name : base + " (" + i + ")" + end);
            if (to.exists()) {
                if (!to.isFile() || !same(to, part)) continue;
                part.delete();
                to.setLastModified(at);
                return to;
            }
            if (!part.renameTo(to)) throw new IOException("could not write " + to.getName());
            to.setLastModified(at);
            return to;
        }
    }

    static boolean same(File a, File b) throws IOException {
        if (a.length() != b.length()) return false;
        try (InputStream x = new BufferedInputStream(new FileInputStream(a), 64 * 1024);
             InputStream y = new BufferedInputStream(new FileInputStream(b), 64 * 1024)) {
            for (int c; (c = x.read()) >= 0; ) if (c != y.read()) return false;
        }
        return true;
    }

    /** The time for the i-th of several added together: the first chosen is
     *  the newest, so it is shown first and the arrow › goes to the next. */
    public static long at(long now, int i) {
        return now - i * 1000L;
    }

    /** For the tests: how long a name is on the disk. */
    static int bytes(String name) {
        return name.getBytes(StandardCharsets.UTF_8).length;
    }
}

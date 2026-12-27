package com.winlator.saipen;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The reference pictures (ReferencePanel): the artist's own folder
 * F:\References, on the tablet Documents/SAI Drawings/References. Whatever
 * is in it can be shown, newest first; the arrows step through them. A
 * picture pasted, dropped or opened is saved there too, so it is there next
 * time and SAI can open it as well. Nothing is ever deleted by itself: it
 * is the artist's folder.
 *
 * downloads(): the tablet's Download folder shown the same way (the owner,
 * 2026-12-26: "the whole downloads as a source for references"), with the
 * folders in it (Telegram's, an unpacked zip). Only looked at: nothing in it
 * is ever written, moved or deleted, and SAI's own folders in it are left
 * out, their brush textures are no references.
 *
 * Only java.io: the JVM tests check the order and the steps.
 */
public final class RefStore {
    /** What can be shown: what Android can read. */
    private static final String[] KINDS = {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif", ".heic", ".heif"};
    /** Pictures kept inside the app by the first test builds (files/reference). */
    static final String OLD_PREFIX = "ref-";

    /** SAI's folders for brush pictures (BrushImport), also in a copy of its
     *  settings that has no sai2.exe next to them. */
    private static final Set<String> SAIS_FOLDERS = new HashSet<>(Arrays.asList(
        "brushtex", "papertex", "scatter", "brushfom", "blotmap", "bristle", "brshape"));
    /** How deep downloads() looks, and at how many files at most. */
    static final int DEPTH = 4, FILES_MAX = 20_000;
    /** One look through Downloads serves an arrow and the counter after it. */
    static final long LOOK_MS = 4_000;

    private final File dir;
    /** Someone else's folder (Downloads): looked at, never changed. */
    private final boolean onlyLook;
    private List<File> seen;
    private long seenAt;

    public RefStore(File dir) {
        this(dir, false);
    }

    private RefStore(File dir, boolean onlyLook) {
        this.dir = dir;
        this.onlyLook = onlyLook;
    }

    /** The pictures in the tablet's Download folder and the folders in it. */
    public static RefStore downloads(File download) {
        return new RefStore(download, true);
    }

    public File dir() {
        return dir;
    }

    /** Whether its pictures may be deleted here: the artist's own folder
     *  only, never Downloads. */
    public boolean mayRemove() {
        return !onlyLook;
    }

    public static boolean isPicture(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.startsWith(".")) return false;
        for (String k : KINDS) if (n.endsWith(k)) return true;
        return false;
    }

    /** A new file for a pasted picture, not there yet: "pasted 2026-12-14 23-10-05.png". */
    public File newFile(long now) {
        if (onlyLook) throw new IllegalStateException("only looked at: " + dir);
        dir.mkdirs();
        String at = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.ROOT).format(new Date(now));
        File f = new File(dir, "pasted " + at + ".png");
        for (int i = 2; f.exists(); i++) f = new File(dir, "pasted " + at + " (" + i + ").png");
        return f;
    }

    /** The pictures, newest first (by when the file was last written). */
    public synchronized List<File> pictures() {
        if (!onlyLook) {
            File[] all = dir.listFiles((d, n) -> isPicture(n));
            List<File> l = new ArrayList<>();
            if (all != null) for (File f : all) if (f.isFile()) l.add(f);
            return newestFirst(l);
        }
        long now = System.nanoTime() / 1_000_000;
        if (seen == null || now - seenAt > LOOK_MS) {
            List<File> l = new ArrayList<>();
            look(dir, 0, l, new int[] {FILES_MAX});
            seen = newestFirst(l);
            seenAt = System.nanoTime() / 1_000_000;
        }
        return new ArrayList<>(seen);
    }

    /** Downloads may have changed (the artist was in the browser): the next
     *  question looks again. */
    public synchronized void lookAgain() {
        seen = null;
    }

    /** Each file's time read once: one written while this sorts must not
     *  change under the sort. */
    private static List<File> newestFirst(List<File> l) {
        Map<File, Long> time = new HashMap<>();
        for (File f : l) time.put(f, f.lastModified());
        l.sort((a, b) -> {
            int c = Long.compare(time.get(b), time.get(a));
            if (c == 0) c = a.getName().compareToIgnoreCase(b.getName());
            return c != 0 ? c : a.getPath().compareTo(b.getPath());
        });
        return l;
    }

    private static void look(File folder, int depth, List<File> into, int[] left) {
        File[] all = folder.listFiles();
        /* SAI unpacked straight into Downloads must not hide what else is
         * there: then only its folders of brush pictures are left out */
        if (all == null || depth > 0 && isSais(all)) return;
        for (File f : all) {
            if (--left[0] < 0) return;
            String n = f.getName();
            /* hidden: a download still running is .pending-..., thumbnails */
            if (n.startsWith(".")) continue;
            if (isPicture(n) && f.isFile()) into.add(f);
            else if (depth < DEPTH && !SAIS_FOLDERS.contains(n.toLowerCase(Locale.ROOT)) && f.isDirectory())
                look(f, depth + 1, into, left);
        }
    }

    /** SAI itself is in this folder: what is in it is SAI's. */
    private static boolean isSais(File[] all) {
        for (File f : all) if (f.getName().equalsIgnoreCase("sai2.exe")) return true;
        return false;
    }

    /** What a picture is remembered by: its path in the folder (in
     *  References, its name). */
    public String key(File f) {
        if (f == null) return null;
        String path = f.getPath(), root = dir.getPath() + File.separator;
        return path.startsWith(root) ? path.substring(root.length()) : f.getName();
    }

    /** The one to show: the one shown last time (its key) if it is still
     *  there, else the newest; null for an empty folder. */
    public File shown(String last) {
        List<File> l = pictures();
        if (l.isEmpty()) return null;
        if (last != null) for (File f : l) if (key(f).equals(last)) return f;
        return l.get(0);
    }

    /** The newest; null for an empty folder. */
    public File newest() {
        List<File> l = pictures();
        return l.isEmpty() ? null : l.get(0);
    }

    /** The one to show in Downloads: the newest if it came after
     *  `newestThen` (the newest when last looked at), else the one shown last. */
    public File shownOrNew(String last, String newestThen) {
        File n = newest();
        return n == null || !key(n).equals(newestThen) ? n : shown(last);
    }

    /** The picture one step from `from`: +1 older (right arrow), -1 newer
     *  (left arrow); null past either end. */
    public File step(File from, int by) {
        List<File> l = pictures();
        int i = from == null ? -1 : l.indexOf(from);
        if (i < 0) return l.isEmpty() ? null : l.get(0);
        int j = i + by;
        return j >= 0 && j < l.size() ? l.get(j) : null;
    }

    /** The arrows: one step from `from`, round the ends (past the oldest
     *  comes the newest again, and the other way); null for an empty folder. */
    public File around(File from, int by) {
        List<File> l = pictures();
        if (l.isEmpty()) return null;
        int i = from == null ? -1 : l.indexOf(from);
        if (i < 0) return l.get(0);
        int n = l.size();
        return l.get(((i + by) % n + n) % n);
    }

    /** Where `f` is, 1 = newest, and how many there are. */
    public int[] place(File f) {
        List<File> l = pictures();
        return new int[] {l.indexOf(f) + 1, l.size()};
    }

    /** Deleted from the folder: only when the artist says so, and never
     *  from Downloads. */
    public void remove(File f) {
        if (!onlyLook && f != null && dir.equals(f.getParentFile())) f.delete();
    }

    /** The pictures the first test builds kept inside the app go to the
     *  folder, keeping their dates; the old folder goes. */
    public void takeOld(File oldDir) {
        if (onlyLook) return;
        File[] old = oldDir.listFiles((d, n) -> n.startsWith(OLD_PREFIX) && n.endsWith(".png"));
        if (old == null) return;
        dir.mkdirs();
        for (File f : old) {
            long at = f.lastModified();
            File to = newFile(at);
            if (f.renameTo(to) || copy(f, to)) to.setLastModified(at);
        }
        oldDir.delete();
    }

    private static boolean copy(File from, File to) {
        try (java.io.InputStream in = new java.io.FileInputStream(from);
             java.io.OutputStream out = new java.io.FileOutputStream(to)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        } catch (java.io.IOException e) {
            to.delete();
            return false;
        }
        return from.delete();
    }
}

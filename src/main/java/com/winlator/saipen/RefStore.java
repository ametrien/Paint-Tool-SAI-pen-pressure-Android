package com.winlator.saipen;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The reference pictures (ReferencePanel): the artist's own folder
 * F:\References, on the tablet Documents/SAI Drawings/References. Whatever
 * is in it can be shown, newest first; the arrows step through them. A
 * picture pasted, dropped or opened is saved there too, so it is there next
 * time and SAI can open it as well. Nothing is ever deleted by itself: it
 * is the artist's folder.
 *
 * Only java.io: the JVM tests check the order and the steps.
 */
public final class RefStore {
    /** What can be shown: what Android can read. */
    private static final String[] KINDS = {".png", ".jpg", ".jpeg", ".webp", ".bmp", ".gif", ".heic", ".heif"};
    /** Pictures kept inside the app by the first test builds (files/reference). */
    static final String OLD_PREFIX = "ref-";

    private final File dir;

    public RefStore(File dir) {
        this.dir = dir;
    }

    public File dir() {
        return dir;
    }

    public static boolean isPicture(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.startsWith(".")) return false;
        for (String k : KINDS) if (n.endsWith(k)) return true;
        return false;
    }

    /** A new file for a pasted picture, not there yet: "pasted 2026-12-14 23-10-05.png". */
    public File newFile(long now) {
        dir.mkdirs();
        String at = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.ROOT).format(new Date(now));
        File f = new File(dir, "pasted " + at + ".png");
        for (int i = 2; f.exists(); i++) f = new File(dir, "pasted " + at + " (" + i + ").png");
        return f;
    }

    /** The pictures, newest first (by when the file was last written). */
    public List<File> pictures() {
        File[] all = dir.listFiles((d, n) -> isPicture(n));
        if (all == null) return new ArrayList<>();
        List<File> l = new ArrayList<>();
        for (File f : all) if (f.isFile()) l.add(f);
        l.sort((a, b) -> {
            int c = Long.compare(b.lastModified(), a.lastModified());
            return c != 0 ? c : a.getName().compareToIgnoreCase(b.getName());
        });
        return l;
    }

    /** The one to show: the one shown last time if it is still there,
     *  else the newest; null for an empty folder. */
    public File shown(String lastName) {
        List<File> l = pictures();
        if (l.isEmpty()) return null;
        if (lastName != null) for (File f : l) if (f.getName().equals(lastName)) return f;
        return l.get(0);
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

    /** Deleted from the folder: only when the artist says so. */
    public void remove(File f) {
        if (f != null && dir.equals(f.getParentFile())) f.delete();
    }

    /** The pictures the first test builds kept inside the app go to the
     *  folder, keeping their dates; the old folder goes. */
    public void takeOld(File oldDir) {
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

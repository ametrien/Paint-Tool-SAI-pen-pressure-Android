package com.winlator.saipen;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The reference pictures kept on the tablet (ReferencePanel), in SAI Pen's
 * own folder (files/reference): never shared, never in a bug report. The
 * newest is the one shown; the few before it are under Recent, one tap to
 * go back to one. A picture picked again becomes the newest.
 *
 * Only java.io: the JVM tests check the order and the trimming.
 */
public final class RefStore {
    /** How many pictures are kept, the one shown included. */
    public static final int KEEP = 8;
    static final String PREFIX = "ref-", SUFFIX = ".png";

    private final File dir;

    public RefStore(File filesDir) {
        this.dir = new File(filesDir, "reference");
    }

    public File dir() {
        return dir;
    }

    /** A new file for a picture, not there yet. */
    public File newFile(long now) {
        dir.mkdirs();
        File f = new File(dir, PREFIX + now + SUFFIX);
        for (int i = 1; f.exists(); i++) f = new File(dir, PREFIX + now + "-" + i + SUFFIX);
        return f;
    }

    /** The pictures, newest (the one shown) first. */
    public List<File> pictures() {
        File[] all = dir.listFiles((d, n) -> n.startsWith(PREFIX) && n.endsWith(SUFFIX));
        if (all == null) return new ArrayList<>();
        List<File> l = new ArrayList<>(Arrays.asList(all));
        l.sort((a, b) -> {
            int c = Long.compare(b.lastModified(), a.lastModified());
            return c != 0 ? c : b.getName().compareTo(a.getName());
        });
        return l;
    }

    /** The one shown, or null for none yet. */
    public File current() {
        List<File> l = pictures();
        return l.isEmpty() ? null : l.get(0);
    }

    /** `f` picked again: it becomes the newest. */
    public void pick(File f, long now) {
        List<File> l = pictures();
        long newest = l.isEmpty() ? 0 : l.get(0).lastModified();
        /* past the newest even if the clock is coarse or went back */
        f.setLastModified(Math.max(now, newest + 1000));
    }

    /** The oldest gone past KEEP. */
    public void trim() {
        List<File> l = pictures();
        for (int i = KEEP; i < l.size(); i++) l.get(i).delete();
    }

    public void remove(File f) {
        if (f != null && dir.equals(f.getParentFile())) f.delete();
    }
}

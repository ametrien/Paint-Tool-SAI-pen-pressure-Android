package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * The recaps kept for watching again (Stats > Your recaps), in the app's own
 * folder: recaps/<id>.txt with the numbers (Recap.write) and
 * recaps/<id>-pic-<first>.jpg with its drawings' pictures, only when the
 * person said yes to pictures (PictureDiary); recaps/<id>-cover.png is the
 * top drawing's picture from before that was asked. Nothing goes to the
 * device's shared storage; uninstalling removes them, like the stats.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class RecapStore {
    public static final String DIR = "recaps";
    private final File dir;

    public RecapStore(File filesDir) {
        dir = new File(filesDir, DIR);
    }

    public File dir() {
        return dir;
    }

    public File cover(String id) {
        return new File(dir, id + "-cover.png");
    }

    /** A kept recap's picture of the drawing whose first stroke was `first`. */
    public File pic(String id, long first) {
        return new File(dir, id + "-pic-" + first + ".jpg");
    }

    /** "Hide this picture": its copies in every kept recap go. */
    public void deletePics(long first) {
        String end = "-pic-" + first + ".jpg";
        File[] f = dir.listFiles((d, n) -> n.endsWith(end));
        if (f != null) for (File x : f) x.delete();
    }

    /** Pictures turned off: every kept recap's pictures go, the numbers stay. */
    public void deleteAllPics() {
        File[] f = dir.listFiles((d, n) -> n.contains("-pic-") || n.endsWith("-cover.png"));
        if (f != null) for (File x : f) x.delete();
    }

    public boolean has(String id) {
        return new File(dir, id + ".txt").isFile();
    }

    public boolean save(Recap r) {
        if (!dir.isDirectory() && !dir.mkdirs()) return false;
        File out = new File(dir, r.id() + ".txt"), tmp = new File(dir, r.id() + ".txt.new");
        try {
            Files.write(tmp.toPath(), r.write().getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        }
        catch (IOException e) {
            tmp.delete();
            return false;
        }
    }

    public Recap load(String id) {
        try {
            return Recap.read(new String(Files.readAllBytes(new File(dir, id + ".txt").toPath()), StandardCharsets.UTF_8));
        }
        catch (IOException e) {
            return null;
        }
    }

    public void delete(String id) {
        new File(dir, id + ".txt").delete();
        cover(id).delete();
        String start = id + "-pic-";
        File[] f = dir.listFiles((d, n) -> n.startsWith(start));
        if (f != null) for (File x : f) x.delete();
    }

    /** Every kept recap, the newest days first; a year before a month that ends with it. */
    public List<Recap> list() {
        List<Recap> out = new ArrayList<>();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".txt"));
        if (files == null) return out;
        for (File f : files) {
            Recap r = load(f.getName().substring(0, f.getName().length() - 4));
            if (r != null) out.add(r);
        }
        out.sort((a, b) -> {
            int c = b.to.compareTo(a.to);
            if (c != 0) return c;
            c = Long.compare(b.length(), a.length());
            return c != 0 ? c : Long.compare(b.madeAt, a.madeAt);
        });
        return out;
    }
}

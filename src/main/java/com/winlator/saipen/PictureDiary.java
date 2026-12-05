package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Small pictures of the drawings someone worked on, so a recap can still
 * show a drawing after its file was moved or deleted. Only when the person
 * said yes (Recaps.askPictures, More > Recaps): off by default, and turning
 * it off deletes them all (owner, 2026-12-04).
 *
 * In the app's own folder, picture-diary/<first>.jpg: named by the time of
 * the drawing's first stroke (CanvasTime.Canvas.first), which stays the same
 * when CanvasTime follows a rename or move, so the picture follows too.
 * Nothing goes to shared storage or anywhere else; uninstalling removes them.
 *
 * picture-diary/hidden.txt lists the drawings whose picture someone hid from
 * recaps ("Hide this picture"): never kept again, even after a clear.
 *
 * No Android types: the JVM tests run it as it is. The pictures themselves
 * are made in Recaps.updateDiary.
 */
public final class PictureDiary {
    public static final String DIR = "picture-diary", HIDDEN = "hidden.txt";
    /** Pictures made each time SAI Pen's screen opens, the newest drawings
     *  first: the first run after a yes catches up over a few opens. */
    public static final int PER_RUN = 30;
    private final File dir;

    public PictureDiary(File filesDir) {
        dir = new File(filesDir, DIR);
    }

    public File picture(long first) {
        return new File(dir, first + ".jpg");
    }

    public boolean has(long first) {
        return first > 0 && picture(first).isFile();
    }

    /** Where a new picture is written before it takes the place of the old one. */
    public File temp(long first) {
        if (!dir.isDirectory()) dir.mkdirs();
        return new File(dir, first + ".jpg.new");
    }

    public java.util.Set<Long> hidden() {
        java.util.Set<Long> out = new TreeSet<>();
        File f = new File(dir, HIDDEN);
        if (!f.isFile()) return out;
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                try {
                    out.add(Long.parseLong(line.trim()));
                }
                catch (NumberFormatException ignored) {}
            }
        }
        catch (IOException ignored) {}
        return out;
    }

    /** "Hide this picture": its picture goes, and it is never kept again. */
    public void hide(long first) {
        if (first <= 0) return;
        picture(first).delete();
        java.util.Set<Long> h = hidden();
        if (!h.add(first)) return;
        if (!dir.isDirectory()) dir.mkdirs();
        StringBuilder b = new StringBuilder();
        for (long x : h) b.append(x).append('\n');
        try {
            Files.write(new File(dir, HIDDEN).toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
        }
        catch (IOException ignored) {}
    }

    public int count() {
        File[] f = dir.listFiles((d, n) -> n.endsWith(".jpg"));
        return f == null ? 0 : f.length;
    }

    /** Turned off: every picture goes (the hidden list stays). */
    public void clear() {
        File[] f = dir.listFiles((d, n) -> !n.equals(HIDDEN));
        if (f != null) for (File x : f) x.delete();
    }

    /**
     * The drawings whose picture is missing or older than their last stroke,
     * the most recently drawn first, at most `max`: not unsaved canvases
     * (":NewCanvas1"), not ones without a first stroke time, not hidden ones.
     * Whether the file is still there to make one from is for the caller.
     */
    public List<String> due(Map<String, CanvasTime.Canvas> canvases, int max) {
        java.util.Set<Long> hidden = hidden();
        List<Map.Entry<String, CanvasTime.Canvas>> out = new ArrayList<>();
        for (Map.Entry<String, CanvasTime.Canvas> e : canvases.entrySet()) {
            String key = e.getKey();
            CanvasTime.Canvas c = e.getValue();
            if (key == null || key.startsWith(":") || RecapBuilder.isReference(key) || c.first <= 0 || c.strokes <= 0 || hidden.contains(c.first)) continue;
            File p = picture(c.first);
            if (p.isFile() && p.lastModified() >= c.last) continue;
            out.add(e);
        }
        out.sort((x, y) -> Long.compare(y.getValue().last, x.getValue().last));
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < Math.min(max, out.size()); i++) keys.add(out.get(i).getKey());
        return keys;
    }
}

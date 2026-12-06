package com.winlator.saipen;

import com.winlator.saipen.DrawingIndex.Entry;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The flat pictures an artist saves next to a drawing: "cat.sai2" and
 * "cat.png" (or .jpg, .webp ...) in the same folder are one drawing, the
 * .png its exported picture (owner, 2026-12-02). All drawings shows the
 * pictures on the drawing's page, with a Share for each, and keeps them off
 * the cards: one card per drawing, not two.
 *
 * Exact base name only, any case ("Cat.PNG" goes with "cat.sai2"; also
 * "cat.sai2.png", the name some tools make). No near matches:
 * "redrawdemetra2pn.png" stays its own card next to "redrawdemetra2.sai2".
 * A prefix rule would weld "cat.sai2" to "cat2.png" and "catface.png" too,
 * and a wrong link on the page is worse than a missing one. A lone picture
 * stays what it was: a card of its own (SAI opens .png, .jpg, .bmp).
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class ExportedImages {
    private ExportedImages() {}

    /** The picture kinds, in the order they are listed (the usual export first). */
    public static final List<String> KINDS = Collections.unmodifiableList(
        Arrays.asList("png", "jpg", "jpeg", "webp", "bmp", "gif"));

    /** The kinds that are drawings with layers, which a picture is exported from. */
    public static final List<String> SOURCES = Collections.unmodifiableList(
        Arrays.asList("sai2", "sai", "psd", "psb"));

    private static String ext(String name) {
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isImage(File f) {
        return KINDS.contains(ext(f.getName()));
    }

    public static boolean isSource(File f) {
        return SOURCES.contains(ext(f.getName()));
    }

    /** The name both files share, lower case: "Cat.sai2" and "cat.PNG" and
     *  "cat.sai2.png" are all "cat". "" for a name that is only a dot-name. */
    static String base(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        if (dot <= 0) return "";
        String b = n.substring(0, dot);
        if (isImage(f)) {
            int d2 = b.lastIndexOf('.');
            if (d2 > 0 && SOURCES.contains(b.substring(d2 + 1).toLowerCase(Locale.ROOT))) b = b.substring(0, d2);
        }
        return b.trim().toLowerCase(Locale.ROOT);
    }

    private static String slot(File f) {
        File p = f.getAbsoluteFile().getParentFile();
        return (p == null ? "" : p.getPath()) + "/" + base(f);
    }

    /** Its kind, "jpeg" as "jpg"; "" when not a picture. */
    public static String kind(File f) {
        String e = ext(f.getName());
        if (e.equals("jpeg")) e = "jpg";
        return KINDS.contains(e) ? e : "";
    }

    /** What the share sheet is told the picture is. */
    public static String mime(File f) {
        switch (kind(f)) {
            case "png": return "image/png";
            case "jpg": return "image/jpeg";
            case "webp": return "image/webp";
            case "bmp": return "image/bmp";
            case "gif": return "image/gif";
            default: return "application/octet-stream";
        }
    }

    /**
     * Each drawing's pictures: for every source in `sources`, the pictures
     * among `files` in its folder with its base name, .png first then by
     * KINDS, then by name. Drawings with none are left out. `files` may hold
     * anything (a folder's listing): what is not a picture is skipped.
     */
    public static Map<File, List<File>> pair(Collection<File> sources, Collection<File> files) {
        Map<String, List<File>> bySlot = new HashMap<>();
        for (File f : files) {
            if (!isImage(f) || base(f).isEmpty()) continue;
            bySlot.computeIfAbsent(slot(f), k -> new ArrayList<>()).add(f);
        }
        Map<File, List<File>> out = new LinkedHashMap<>();
        for (File s : sources) {
            if (!isSource(s) || base(s).isEmpty()) continue;
            List<File> pics = bySlot.get(slot(s));
            if (pics == null) continue;
            List<File> l = new ArrayList<>(pics);
            l.sort((a, b) -> {
                int k = Integer.compare(KINDS.indexOf(ext(a.getName())), KINDS.indexOf(ext(b.getName())));
                return k != 0 ? k : a.getName().compareToIgnoreCase(b.getName());
            });
            out.put(s, l);
        }
        return out;
    }

    /**
     * The cards: `all` without the pictures that belong to a drawing shown
     * there. A picture whose drawing's kind is hidden (DrawingFormats) keeps
     * its own card, so hiding .sai2 does not hide the .png with it.
     */
    public static List<Entry> cards(List<Entry> all, Map<File, List<File>> pictures, Set<String> hidden) {
        if (pictures.isEmpty()) return all;
        Set<File> folded = new HashSet<>();
        for (Map.Entry<File, List<File>> m : pictures.entrySet()) {
            if (hidden.contains(DrawingFormats.of(m.getKey()))) continue;
            folded.addAll(m.getValue());
        }
        if (folded.isEmpty()) return all;
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) if (!folded.contains(e.file)) out.add(e);
        return out;
    }

    /** Saved more than a minute before the drawing's last save: it may not
     *  show the latest strokes. */
    public static boolean older(long pictureModified, long drawingModified) {
        return pictureModified > 0 && drawingModified - pictureModified > 60_000;
    }

    /* ---- time: the picture's keys in CanvasTime ---- */

    /**
     * The keys in CanvasTime a picture's time may be under. Exporting a PNG
     * turns SAI's title to "x.png", so CanvasTime takes it for a Save As: it
     * COPIES the drawing's history to "x.png" and counts the strokes after
     * that there too (owner's canvas-time.txt, 2026-12-02). SAI sometimes
     * shows "x.png (!)", which makes a key of its own.
     */
    public static List<String> timeKeys(String pictureKey) {
        return Arrays.asList(pictureKey, pictureKey + " (!)");
    }

    /**
     * The drawing's time with its pictures' time folded in, counted once:
     * the sittings of all of them, where sittings that began at the same
     * moment are one sitting (the copy made at the export, maybe drawn on
     * further under either name) and the bigger one is kept. Time from
     * before sittings were kept is copied whole by a Save As, so the
     * largest is taken, not the sum. Null when none has any time.
     * May count a little short when a copied sitting went on under BOTH
     * names; never twice.
     */
    public static CanvasTime.Canvas mergedTime(CanvasTime.Canvas drawing, List<CanvasTime.Canvas> pictures) {
        List<CanvasTime.Canvas> all = new ArrayList<>();
        if (drawing != null) all.add(drawing);
        for (CanvasTime.Canvas c : pictures) if (c != null) all.add(c);
        if (all.isEmpty()) return null;
        if (all.size() == 1) return all.get(0);
        Map<Long, CanvasTime.Session> byStart = new java.util.TreeMap<>();
        int earlierStrokes = 0;
        double earlierSeconds = 0;
        CanvasTime.Canvas out = new CanvasTime.Canvas();
        for (CanvasTime.Canvas c : all) {
            int ss = 0;
            double sec = 0;
            for (CanvasTime.Session s : c.sessions) {
                ss += s.strokes;
                sec += s.seconds;
                CanvasTime.Session had = byStart.get(s.start);
                if (had == null || s.strokes > had.strokes || (s.strokes == had.strokes && s.seconds > had.seconds)) {
                    byStart.put(s.start, s.copy());
                }
            }
            earlierStrokes = Math.max(earlierStrokes, Math.max(0, c.strokes - ss));
            earlierSeconds = Math.max(earlierSeconds, Math.max(0, c.seconds - sec));
            if (c.first > 0) out.first = out.first == 0 ? c.first : Math.min(out.first, c.first);
            out.last = Math.max(out.last, c.last);
        }
        out.strokes = earlierStrokes;
        out.seconds = earlierSeconds;
        for (CanvasTime.Session s : byStart.values()) {
            out.sessions.add(s);
            out.strokes += s.strokes;
            out.seconds += s.seconds;
        }
        return out;
    }

    /**
     * Each picture's own time, under its own key (its " (!)" key added in):
     * for its card when its drawing's kind is hidden and the picture shows
     * as a card of its own (cards). Pictures with no time are left out.
     */
    public static Map<String, CanvasTime.Canvas> pictureTime(Map<String, CanvasTime.Canvas> spent,
                                                             Map<File, List<File>> pictures,
                                                             java.util.function.Function<File, String> keyOf) {
        Map<String, CanvasTime.Canvas> out = new java.util.TreeMap<>();
        for (List<File> pics : pictures.values()) {
            for (File pic : pics) {
                String key = keyOf.apply(pic);
                List<CanvasTime.Canvas> its = new ArrayList<>();
                for (String k : timeKeys(key)) {
                    CanvasTime.Canvas c = spent.get(k);
                    if (c != null) its.add(c);
                }
                CanvasTime.Canvas t = mergedTime(null, its);
                if (t != null) out.put(key, t);
            }
        }
        return out;
    }

    /**
     * `spent` (CanvasTime's keys) as All drawings shows it: each drawing
     * with a picture gets the picture's time too (mergedTime), and the
     * picture's keys go, so the time is not shown twice nor listed as lost.
     * `keyOf` gives a file's key. A new map; `spent` is not changed.
     *
     * A picture next to two drawings of its name ("cat.sai2" and "cat.psd",
     * 2026-12-06) goes to the one whose time it was copied from (a sitting
     * that began at the same moment), not to both: both would show the
     * same strokes. Copied from neither: to neither; its time stays its own.
     */
    public static Map<String, CanvasTime.Canvas> foldTime(Map<String, CanvasTime.Canvas> spent,
                                                          Map<File, List<File>> pictures,
                                                          java.util.function.Function<File, String> keyOf) {
        if (pictures.isEmpty()) return spent;
        Map<File, Integer> owners = new HashMap<>();
        for (List<File> pics : pictures.values()) for (File pic : pics) owners.merge(pic, 1, Integer::sum);
        Map<String, CanvasTime.Canvas> out = new java.util.TreeMap<>(spent);
        for (Map.Entry<File, List<File>> m : pictures.entrySet()) {
            String own = keyOf.apply(m.getKey());
            CanvasTime.Canvas mine = spent.get(own);
            List<CanvasTime.Canvas> theirs = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            for (File pic : m.getValue()) {
                boolean shared = owners.get(pic) > 1;
                for (String k : timeKeys(keyOf.apply(pic))) {
                    CanvasTime.Canvas c = spent.get(k);
                    if (c == null || (shared && !copiedFrom(c, mine))) continue;
                    theirs.add(c);
                    keys.add(k);
                }
            }
            if (theirs.isEmpty()) continue;
            CanvasTime.Canvas merged = mergedTime(mine, theirs);
            for (String k : keys) out.remove(k);
            if (merged != null) out.put(own, merged);
        }
        return out;
    }

    /** `picture`'s time began as a copy of `drawing`'s (CanvasTime copies
     *  the sittings when SAI's title turns to the picture): they share a
     *  sitting's start. */
    static boolean copiedFrom(CanvasTime.Canvas picture, CanvasTime.Canvas drawing) {
        if (picture == null || drawing == null) return false;
        Set<Long> starts = new HashSet<>();
        for (CanvasTime.Session s : drawing.sessions) starts.add(s.start);
        for (CanvasTime.Session s : picture.sessions) if (starts.contains(s.start)) return true;
        return false;
    }
}

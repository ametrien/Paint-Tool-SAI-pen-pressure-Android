package com.winlator.saipen;

import com.winlator.saipen.DrawingLibrary.Drawing;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Every drawing in Documents/SAI Drawings (each kind SAI opens, DrawingFormats), for the Drawings window
 * (DrawingsDialog): search by name, a folder, three orders, and the timelapse
 * a drawing has, if any. RecentDrawings finds the files.
 *
 * Only what the file system says (name, folder, date, size) and the file's
 * small picture (Sai2Thumb, PsdThumb): nothing else of a drawing is read.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class DrawingIndex {
    private DrawingIndex() {}

    /** STROKES and TIME go by the time counted on each drawing (CanvasTime). */
    public enum Sort { NEWEST, NAME, SIZE, STROKES, TIME }

    public static final class Entry {
        public final File file;
        /** The folder under SAI Drawings, "/" between levels; "" for SAI Drawings itself. */
        public final String folder;
        public final String title;
        public final long modified, size;

        Entry(File file, String folder, String title, long modified, long size) {
            this.file = file;
            this.folder = folder;
            this.title = title;
            this.modified = modified;
            this.size = size;
        }
    }

    /** Every drawing under `root`, newest first. */
    /** Every drawing under `root`, newest first. Reference pictures (the
     *  References folder) are the artist's, not drawings: they stay out,
     *  like the Timelapses folder (owner, 2026-11-26). */
    public static List<Entry> all(File root) {
        List<Entry> out = new ArrayList<>();
        for (File f : RecentDrawings.newest(root, Integer.MAX_VALUE)) {
            if (!RecentDrawings.isReference(f, root)) out.add(entry(f, root));
        }
        return out;
    }

    static Entry entry(File f, File root) {
        String rootPath = root.getAbsolutePath();
        String parent = f.getAbsoluteFile().getParent();
        String folder = parent == null || parent.equals(rootPath) || !parent.startsWith(rootPath + "/")
            ? "" : parent.substring(rootPath.length() + 1);
        return new Entry(f, folder, RecentDrawings.title(f), f.lastModified(), f.length());
    }

    /** The folders that hold drawings, sorted, "" (SAI Drawings itself)
     *  first. "Cats" and "cats" stay two folders. */
    public static List<String> folders(List<Entry> all) {
        TreeSet<String> s = new TreeSet<>(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()));
        for (Entry e : all) s.add(e.folder);
        return new ArrayList<>(s);
    }

    /**
     * What the window shows: the drawings in `folder` (null for every folder;
     * a folder's subfolders count as in it) whose name holds `query` (any
     * case; blank for all), in `sort` order.
     */
    public static List<Entry> view(List<Entry> all, String query, String folder, Sort sort) {
        return view(all, query, folder, sort, false);
    }

    /** As above; `reversed` flips the order: oldest first, Z to A, smallest first. */
    public static List<Entry> view(List<Entry> all, String query, String folder, Sort sort, boolean reversed) {
        return view(all, query, folder, sort, reversed, java.util.Collections.emptySet());
    }

    /** As above, leaving out the kinds in `hidden` (DrawingFormats). */
    public static List<Entry> view(List<Entry> all, String query, String folder, Sort sort, boolean reversed,
                                   java.util.Set<String> hidden) {
        return view(all, query, folder, sort, reversed, hidden, e -> null);
    }

    /**
     * As above; `spent` gives a drawing's counted time and strokes (null for
     * none), for STROKES and TIME. Drawings with nothing counted come last
     * either way, newest first among themselves.
     */
    public static List<Entry> view(List<Entry> all, String query, String folder, Sort sort, boolean reversed,
                                   java.util.Set<String> hidden,
                                   java.util.function.Function<Entry, CanvasTime.Canvas> spent) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) {
            if (hidden.contains(DrawingFormats.of(e.file))) continue;
            if (folder != null && !inFolder(e.folder, folder)) continue;
            if (!q.isEmpty() && !e.title.toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(e);
        }
        Comparator<Entry> byPath = (a, b) -> a.file.getPath().compareTo(b.file.getPath());
        Comparator<Entry> c;
        switch (sort) {
            case NAME:
                c = Comparator.comparing((Entry e) -> e.title, String.CASE_INSENSITIVE_ORDER);
                break;
            case SIZE:
                c = (a, b) -> Long.compare(b.size, a.size);
                break;
            case STROKES:
            case TIME: {
                java.util.Map<Entry, Double> amount = new java.util.HashMap<>();
                for (Entry e : out) {
                    CanvasTime.Canvas t = spent.apply(e);
                    if (t != null && t.strokes > 0) amount.put(e, sort == Sort.STROKES ? (double) t.strokes : t.seconds);
                }
                Comparator<Entry> most = (a, b) -> Double.compare(amount.get(b), amount.get(a));
                if (reversed) most = most.reversed();
                Comparator<Entry> counted = (a, b) -> Boolean.compare(!amount.containsKey(a), !amount.containsKey(b));
                Comparator<Entry> newest = (a, b) -> Long.compare(b.modified, a.modified);
                final Comparator<Entry> m = most;
                out.sort(counted.thenComparing((a, b) -> amount.containsKey(a) ? m.compare(a, b) : 0)
                                .thenComparing(newest).thenComparing(byPath));
                return out;
            }
            default:
                c = (a, b) -> Long.compare(b.modified, a.modified);
        }
        if (reversed) c = c.reversed();
        out.sort(c.thenComparing(byPath));
        return out;
    }

    static boolean inFolder(String entryFolder, String folder) {
        if (folder.isEmpty()) return entryFolder.isEmpty();
        return entryFolder.equals(folder) || entryFolder.startsWith(folder + "/");
    }

    public static long totalSize(List<Entry> entries) {
        long n = 0;
        for (Entry e : entries) n += e.size;
        return n;
    }

    /**
     * The timelapse of this drawing, if there is one: a timelapse drawing
     * with the same name (SAI's canvas title, with or without ".sai2"; any
     * case). A timelapse is filed by how the canvas looks, not by its file,
     * so the name is the only link; two with the same name give the one drawn
     * last. Null for none.
     */
    public static Drawing timelapseFor(Entry e, List<Drawing> drawings) {
        String want = bare(e.title);
        if (want.isEmpty()) return null;
        Drawing best = null;
        for (Drawing d : drawings) {
            if (d.pieces.isEmpty() || !bare(d.title).equals(want)) continue;
            if (best == null || DrawingLibrary.lastDrawn(d) > DrawingLibrary.lastDrawn(best)) best = d;
        }
        return best;
    }

    /** Past the time a timelapse's video was made, a file may still count
     *  as saved in its session: file times are coarse on some storage. */
    static final long LOOK_GRACE_MS = 2 * 60_000;

    /**
     * The second link between a drawing and its timelapse, by look, for when
     * the names no longer agree: the drawing was renamed (in SAI or a file
     * manager), or a new canvas was saved under a name nothing saw. A
     * timelapse that no drawing claims by name ("orphan") goes to the
     * unclaimed drawing whose picture looks like the timelapse's last frame
     * (SavedAsMatch, the same test as "The same drawing?"), saved while one
     * of the timelapse's sessions could have been saving it: no earlier than
     * a minute before that session began, and no later than its video was
     * made (`madeAt`, ms, 0 if unknown; the video is made once SAI has
     * closed, so every save of the session is before it). Each drawing at
     * most once. `look` reads a drawing's picture; only called for possible
     * pairs.
     *
     * THE TRAP (owner, 2026-12-08: "I put a new file into SAI Drawings folder
     * and it got attached to a timelapse that has nothing to do with it"):
     * SavedAsMatch is lenient because its candidates are meant to be only
     * the files saved in that session. Without the upper bound every file put
     * into the folder later was a candidate for every orphan, an unsaved
     * NewCanvas above all, and any sketch on white paper looks enough alike.
     * The link also renames the timelapse after the file, so it stuck.
     * A session whose video time is unknown vouches for no file.
     */
    public static java.util.Map<Drawing, Entry> linkByLook(List<Entry> unclaimed, List<Drawing> orphans,
                                                           java.util.function.Function<Entry, DrawingLibrary.Signature> look,
                                                           java.util.function.ToLongBiFunction<Drawing, DrawingLibrary.Piece> madeAt) {
        java.util.Map<Drawing, Entry> out = new java.util.LinkedHashMap<>();
        java.util.Map<Entry, DrawingLibrary.Signature> seen = new java.util.HashMap<>();
        java.util.Set<Entry> taken = new java.util.HashSet<>();
        for (Drawing d : orphans) {
            if (d.pieces.isEmpty()) continue;
            long[] began = new long[d.pieces.size()], made = new long[began.length];
            for (int i = 0; i < began.length; i++) {
                began[i] = d.pieces.get(i).startedAt;
                made[i] = madeAt.applyAsLong(d, d.pieces.get(i));
            }
            List<SavedAsMatch.Candidate> cands = new ArrayList<>();
            java.util.Map<String, Entry> byKey = new java.util.HashMap<>();
            for (Entry e : unclaimed) {
                if (taken.contains(e) || !savedDuring(e.modified, began, made)) continue;
                DrawingLibrary.Signature sig = seen.containsKey(e) ? seen.get(e) : look.apply(e);
                seen.put(e, sig);
                if (sig == null) continue;
                String key = e.file.getPath();
                byKey.put(key, e);
                cands.add(new SavedAsMatch.Candidate(key, sig));
            }
            String hit = SavedAsMatch.pick(d.closing(), cands);
            if (hit != null) {
                Entry e = byKey.get(hit);
                taken.add(e);
                out.put(d, e);
            }
        }
        return out;
    }

    /** Whether a file last written at `modified` can have been saved by one
     *  of the sessions that began at `began[i]` and whose video was made at
     *  `made[i]` (0: unknown, that session vouches for nothing). */
    static boolean savedDuring(long modified, long[] began, long[] made) {
        for (int i = 0; i < began.length; i++) {
            if (made[i] > 0 && modified >= began[i] - 60_000 && modified <= made[i] + LOOK_GRACE_MS) return true;
        }
        return false;
    }

    /**
     * Something that belongs to a drawing whose file is not under SAI Drawings
     * any more (renamed or moved in a way nothing could follow, or deleted):
     * its time (CanvasTime), its timelapse, or both when their names agree.
     * All drawings lists them, so the artist can say which file it is now,
     * or forget it (DrawingLinks).
     */
    public static final class Lost {
        /** Its name as last known: the file's, or the timelapse's. */
        public final String name;
        /** Its key in CanvasTime ("comics/page.sai2"), or null when only a timelapse. */
        public String timeKey;
        public CanvasTime.Canvas time;
        /** Its timelapse, or null when only time. */
        public Drawing video;

        Lost(String name) {
            this.name = name;
        }
    }

    /**
     * What has lost its file: time on a key no file has now, and timelapses
     * no file claims (`unclaimed`, the matching's leftovers, those forgotten
     * by hand already left out). A timelapse goes with the time of the same
     * name. Newest first, by the last stroke or session.
     */
    public static List<Lost> lost(java.util.Set<String> fileKeys, java.util.Map<String, CanvasTime.Canvas> time,
                                  List<Drawing> unclaimed) {
        List<Lost> out = new ArrayList<>();
        java.util.Map<String, Lost> byName = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, CanvasTime.Canvas> e : time.entrySet()) {
            String k = e.getKey();
            CanvasTime.Canvas c = e.getValue();
            /* an unsaved canvas, or one on another drive: not lost, never on F: */
            if (k.startsWith(":") || CanvasTime.isOutside(k) || c == null || c.strokes <= 0 || fileKeys.contains(k)) continue;
            int slash = k.lastIndexOf('/');
            Lost l = new Lost(slash < 0 ? k : k.substring(slash + 1));
            l.timeKey = k;
            l.time = c;
            out.add(l);
            byName.putIfAbsent(bare(l.name), l);
        }
        for (Drawing d : unclaimed) {
            if (d.pieces.isEmpty()) continue;
            Lost l = byName.get(bare(d.title));
            if (l != null && l.video == null) {
                l.video = d;
                continue;
            }
            l = new Lost(d.title == null || d.title.isEmpty() ? d.folder : d.title);
            l.video = d;
            out.add(l);
        }
        out.sort((a, b) -> Long.compare(lastOf(b), lastOf(a)));
        return out;
    }

    private static long lastOf(Lost l) {
        long t = l.time == null ? 0 : l.time.last;
        if (l.video != null) t = Math.max(t, DrawingLibrary.lastDrawn(l.video));
        return t;
    }

    static String bare(String title) {
        String t = title == null ? "" : title.trim();
        if (t.toLowerCase(Locale.ROOT).endsWith(".sai2")) t = t.substring(0, t.length() - 5).trim();
        return t.toLowerCase(Locale.ROOT);
    }
}

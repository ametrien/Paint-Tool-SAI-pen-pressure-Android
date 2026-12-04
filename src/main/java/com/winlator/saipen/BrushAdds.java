package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * When brushes and textures were added (Brushes > Add textures and brush
 * shapes), for the recaps: "you added 120 brush textures this year". SAI's
 * folders only say what is there now, not when it came, so each add writes
 * one line here: the day and how many of each kind.
 *
 *   2027-03-05 12 0 4 0
 *   (day, brush textures, paper textures, brush shapes, scatter shapes)
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class BrushAdds {
    private BrushAdds() {}

    public static final String FILE = "brush-adds.txt";
    public static final int KINDS = 4;
    public static final int BRUSH_TEXTURES = 0, PAPER_TEXTURES = 1, BRUSH_SHAPES = 2, SCATTER = 3;

    public static final class Entry {
        public final LocalDate day;
        public final int[] added;

        public Entry(LocalDate day, int[] added) {
            this.day = day;
            this.added = added;
        }
    }

    /** The four kinds out of BrushImport's six folders (the three brush shape folders together). */
    public static int[] fromFolders(int[] perFolder) {
        int[] k = new int[KINDS];
        k[BRUSH_TEXTURES] = at(perFolder, BrushImport.BRUSH_TEXTURES);
        k[PAPER_TEXTURES] = at(perFolder, BrushImport.PAPER_TEXTURES);
        k[SCATTER] = at(perFolder, BrushImport.SCATTER);
        k[BRUSH_SHAPES] = at(perFolder, 3) + at(perFolder, 4) + at(perFolder, 5);
        return k;
    }

    private static int at(int[] a, int i) {
        return a != null && i < a.length ? a[i] : 0;
    }

    /** Adds a line; nothing when nothing was added. False if it could not be written. */
    public static boolean append(File file, LocalDate day, int[] added) {
        int sum = 0;
        for (int n : added) sum += n;
        if (sum <= 0) return true;
        StringBuilder line = new StringBuilder(day.toString());
        for (int i = 0; i < KINDS; i++) line.append(' ').append(i < added.length ? added[i] : 0);
        line.append('\n');
        try {
            Files.write(file.toPath(), line.toString().getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        }
        catch (IOException e) {
            return false;
        }
    }

    /** Every line; null when there is no file yet (nothing was ever logged). */
    public static List<Entry> load(File file) {
        if (!file.isFile()) return null;
        List<Entry> out = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                Entry e = parse(line);
                if (e != null) out.add(e);
            }
        }
        catch (IOException e) {
            return null;
        }
        return out;
    }

    static Entry parse(String line) {
        String[] p = line.trim().split("\\s+");
        if (p.length < 2 || p[0].startsWith("#")) return null;
        try {
            LocalDate day = LocalDate.parse(p[0]);
            int[] added = new int[KINDS];
            for (int i = 0; i < KINDS && i + 1 < p.length; i++) added[i] = Math.max(0, Integer.parseInt(p[i + 1]));
            return new Entry(day, added);
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    /** What was added from `from` to `to` (both included); null when nothing. */
    public static int[] between(List<Entry> entries, LocalDate from, LocalDate to) {
        if (entries == null) return null;
        int[] sum = new int[KINDS];
        int all = 0;
        for (Entry e : entries) {
            if (e.day.isBefore(from) || e.day.isAfter(to)) continue;
            for (int i = 0; i < KINDS; i++) {
                sum[i] += e.added[i];
                all += e.added[i];
            }
        }
        return all > 0 ? sum : null;
    }
}

package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * "My poses" of the 3D body: a pose, the view (camera, lens) and the light,
 * kept by the person to pick again later, in the reference window over SAI or
 * on the start screen's 3D page (owner, 2026-12-17).
 *
 * One file per pose in Documents/SAI Drawings/3D models/My poses, named
 * "<name>.json", holding the page's own state as it gave it (the same JSON the
 * window keeps between openings). One file each, not one list: nothing here has
 * to read the JSON, a pose is renamed or deleted as a file, and people can copy
 * them to another device in the Files app. Oldest first, as they were made.
 *
 * Only the two bodies (Woman, Man) can be posed; for an own model a pose keeps
 * the view and the light.
 *
 * No Android types: the JVM tests use real folders.
 */
public final class Pose3dPresets {
    private Pose3dPresets() {}

    static final String FOLDER = "My poses";
    static final String ENDING = ".json";
    /** The page's state is a few KB; anything far bigger is not one of ours. */
    static final int MAX_BYTES = 200_000;
    static final int MAX_NAME = 60;

    /** Documents/SAI Drawings/3D models/My poses. */
    static File folder() {
        return new File(Pose3dView.ownFolder(), FOLDER);
    }

    /** The poses' names, oldest first. */
    public static List<String> names(File dir) {
        File[] files = dir.listFiles();
        List<File> ok = new ArrayList<>();
        if (files != null) for (File f : files) {
            String n = f.getName();
            if (f.isFile() && !n.startsWith(".") && n.toLowerCase(Locale.ROOT).endsWith(ENDING)
                && f.length() <= MAX_BYTES) ok.add(f);
        }
        final java.util.Map<File, Long> time = new java.util.HashMap<>();
        for (File f : ok) time.put(f, f.lastModified());
        ok.sort((a, b) -> {
            int t = Long.compare(time.get(a), time.get(b));
            return t != 0 ? t : a.getName().compareToIgnoreCase(b.getName());
        });
        List<String> out = new ArrayList<>();
        for (File f : ok) out.add(f.getName().substring(0, f.getName().length() - ENDING.length()));
        return out;
    }

    /** A pose's JSON, or null. */
    public static String read(File dir, String name) {
        File f = file(dir, name);
        if (f == null || !f.isFile() || f.length() > MAX_BYTES) return null;
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** Keeps `json` as a new pose named "`base` 1", "`base` 2"...; its name, or null. */
    public static String save(File dir, String json, String base) {
        String name = nextName(dir, base);
        return name == null ? null : saveAs(dir, json, name);
    }

    /** The first free "`base` 1", "`base` 2"...: offered as the name of a new pose. */
    public static String nextName(File dir, String base) {
        String b = clean(base);
        if (b == null) b = "Pose";
        for (int i = 1; i < 10_000; i++) {
            String name = b + " " + i;
            File f = file(dir, name);
            if (f != null && !f.exists()) return name;
        }
        return null;
    }

    /** Keeps `json` under the name given; null if that name is taken or can't be one. */
    public static String saveAs(File dir, String json, String name) {
        if (json == null || json.isEmpty() || json.length() > MAX_BYTES) return null;
        String n = clean(name);
        File f = n == null ? null : file(dir, n);
        if (f == null || f.exists()) return null;
        dir.mkdirs();
        try {
            Files.write(f.toPath(), json.getBytes(StandardCharsets.UTF_8));
            return n;
        } catch (IOException e) {
            return null;
        }
    }

    public static boolean delete(File dir, String name) {
        File f = file(dir, name);
        return f != null && f.isFile() && f.delete();
    }

    /** Renames a pose; false if the new name is taken or not a name. */
    public static boolean rename(File dir, String name, String to) {
        File from = file(dir, name);
        String t = clean(to);
        File dest = t == null ? null : file(dir, t);
        if (from == null || !from.isFile() || dest == null) return false;
        if (dest.exists() && !dest.getName().equalsIgnoreCase(from.getName())) return false;
        long when = from.lastModified();
        if (!from.renameTo(dest)) return false;
        dest.setLastModified(when);     /* keeps its place in the list */
        return true;
    }

    /** A name a file can have: trimmed, no folders, no leading dot, not too long; or null. */
    static String clean(String name) {
        if (name == null) return null;
        StringBuilder b = new StringBuilder();
        for (char c : name.trim().toCharArray()) {
            if (c < 0x20 || "/\\:*?\"<>|".indexOf(c) >= 0) continue;
            b.append(c);
        }
        String n = b.toString().trim();
        while (n.startsWith(".")) n = n.substring(1).trim();
        if (n.length() > MAX_NAME) n = n.substring(0, MAX_NAME).trim();
        return n.isEmpty() ? null : n;
    }

    private static File file(File dir, String name) {
        String n = clean(name);
        return n == null || !n.equals(name == null ? null : name.trim()) ? null : new File(dir, n + ENDING);
    }

    /** Names as a JSON array of strings, for the page. */
    public static String json(List<String> names) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) b.append(',');
            b.append('"');
            for (char c : names.get(i).toCharArray()) {
                if (c == '"' || c == '\\') b.append('\\').append(c);
                else if (c < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                else b.append(c);
            }
            b.append('"');
        }
        return b.append(']').toString();
    }

    static List<String> list(String... names) {
        return Arrays.asList(names);
    }
}

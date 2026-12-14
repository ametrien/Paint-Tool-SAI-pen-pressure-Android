package com.winlator.saipen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The artist's own names for key combinations (the owner, 2026-12-06): what
 * each one is for, "Ctrl+Z" is "Undo", "Ctrl+Shift+N" is "New layer". A name
 * belongs to the keys, not to one button: every button with those keys shows
 * it, among the dot's buttons and in every group, also in a group made later.
 * Held or pressed once, the keys are the same. Exit SAI and Bring SAI back
 * can be named too; the keyboard button can't, it stays ⌨.
 *
 * What the buttons show, keys, names or both: KeyLabels. A combination with
 * no name of its own may still have SAI's (KeyLabels.Meaning).
 *
 * Kept in PREF one per line, the keys as written, then " | " and the name:
 * "Ctrl+Z | Undo". No key is written with "|", so the first one ends the
 * keys and the name may have more. Kept apart from the buttons' own list, so
 * an older SAI Pen reads that list as before.
 *
 * No Android types: the JVM tests check reading, writing and the keys.
 */
public final class KeyNames {
    private KeyNames() {}

    public static final String PREF = "saipen_keys_names";
    /** A name at most this long (in characters): every button of a panel is
     *  as wide as its widest one. */
    public static final int MAX_NAME = 16;
    private static final String SEP = " | ";

    /** What a name is kept under: the keys as written ("Ctrl+Z", held or
     *  not), Shortcut.EXIT_SAI, Shortcut.BRING_BACK; null for the keyboard,
     *  which has no name. */
    public static String keyOf(Shortcut s) {
        if (s == null || s.keyboard || s.reference) return null;
        if (s.exitSai) return Shortcut.EXIT_SAI;
        if (s.bringBack) return Shortcut.BRING_BACK;
        return s.label();
    }

    /** Whether button `s` can have a name of its own: all but the keyboard. */
    public static boolean canBeNamed(Shortcut s) {
        return keyOf(s) != null;
    }

    /** The saved names -> keys to names, in the order kept. Lines that are
     *  no keys, or the keyboard's, or with no name are left out. */
    public static Map<String, String> parse(String saved) {
        Map<String, String> out = new LinkedHashMap<>();
        if (saved == null) return out;
        for (String line : saved.split("\n")) {
            int bar = line.indexOf('|');
            if (bar < 0) continue;
            String keys = line.substring(0, bar).trim();
            Shortcut s = keys.equalsIgnoreCase(Shortcut.EXIT_SAI) ? Shortcut.exitSai()
                : keys.equalsIgnoreCase(Shortcut.BRING_BACK) ? Shortcut.bringBack() : Shortcut.parse(keys);
            String k = keyOf(s), name = clean(line.substring(bar + 1));
            if (k != null && name != null) out.put(k, name);
        }
        return out;
    }

    public static String join(Map<String, String> names) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : names.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.getKey()).append(SEP).append(e.getValue());
        }
        return sb.toString();
    }

    /** Button `s`'s own name, or null. */
    public static String of(Map<String, String> names, Shortcut s) {
        String k = keyOf(s);
        return k == null ? null : names.get(k);
    }

    /** `names` with `s`'s keys named `name`; a blank name takes it away. */
    public static Map<String, String> with(Map<String, String> names, Shortcut s, String name) {
        Map<String, String> out = new LinkedHashMap<>(names);
        String k = keyOf(s), n = clean(name);
        if (k == null) return out;
        if (n == null) out.remove(k);
        else out.put(k, n);
        return out;
    }

    /** The button a kept key stands for: Exit SAI, Bring SAI back or the
     *  keys (pressed once); null if it is none. */
    static Shortcut buttonOf(String key) {
        if (Shortcut.EXIT_SAI.equals(key)) return Shortcut.exitSai();
        if (Shortcut.BRING_BACK.equals(key)) return Shortcut.bringBack();
        return Shortcut.parse(key);
    }

    /**
     * What the Shortcut names list shows (FloatingKeysSettings): each key
     * combination once, the dot's buttons first, then each group's, then
     * those named but on no button now (to be renamed or cleared). Not the ⌨.
     */
    public static List<Shortcut> listed(List<Shortcut> buttons, List<KeyGroups.Group> groups,
                                        Map<String, String> names) {
        List<Shortcut> all = new ArrayList<>(buttons);
        for (KeyGroups.Group g : groups) all.addAll(g.buttons);
        for (String k : names.keySet()) {
            Shortcut s = buttonOf(k);
            if (s != null) all.add(s);
        }
        List<Shortcut> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Shortcut s : all) {
            String k = keyOf(s);
            if (k != null && seen.add(k)) out.add(s);
        }
        return out;
    }

    /** A name as kept: one line, no spaces around it, at most MAX_NAME
     *  characters (a character outside the BMP is not cut in two); null if
     *  nothing is left. */
    static String clean(String name) {
        if (name == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < name.length(); ) {
            int c = name.codePointAt(i);
            sb.appendCodePoint(Character.isISOControl(c) ? ' ' : c);
            i += Character.charCount(c);
        }
        String t = sb.toString().trim();
        if (t.codePointCount(0, t.length()) > MAX_NAME) t = t.substring(0, t.offsetByCodePoints(0, MAX_NAME)).trim();
        return t.isEmpty() ? null : t;
    }
}

package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;

/**
 * Groups of on-screen keys of their own, apart from the dot (the owner,
 * 2026-11-28): Tab alone, Ctrl+Z and Ctrl+Y as a pair, Ctrl+C and Ctrl+V,
 * whatever the artist puts together. Each group floats over SAI on its own,
 * dragged by its ⋮, and shows and hides with the keys (FloatingKeys). A group
 * can be hidden in the settings (the eye) and keeps its buttons and its place.
 *
 * Saved in PREF as each group's list (Shortcut.joinList, one button a line),
 * each group ended by a line: SEP for a shown group, SEP_HIDDEN for a hidden
 * one. A group shown as a column (one button under another, the owner,
 * 2026-12-06) has a COLUMN line just before its end line: no button reads as
 * it, so an older SAI Pen skips it and shows the group as a row. An empty group is kept, so a new group can be filled in the settings;
 * over SAI it shows nothing.
 *
 * THE TRAP: with SEP only between groups, one new empty group was saved as
 * "", read back as no group at all, and New group seemed to do nothing (the
 * owner, 2026-11-28). With an end line after every group it is saved as "--".
 *
 * Where a group was dragged to: prefX(i), prefY(i), by its place in the list
 * (a deleted group moves the places of those after it, FloatingKeysSettings).
 *
 * No Android types: the JVM tests call it.
 */
public final class KeyGroups {
    public static final String PREF = "saipen_keys_groups";
    public static final int MAX_GROUPS = 8;
    public static final int MAX_IN_GROUP = 6;
    /** The end of a shown group, and of a hidden one: no button reads as
     *  either (Shortcut.parse; the minus key is "-"). */
    static final String SEP = "--";
    static final String SEP_HIDDEN = "-- hidden";
    /** A group's buttons one under another (Group.column). */
    static final String COLUMN = "column";
    /* the positions' own prefix: not "saipen_keys_groups", so a drag is no
     * change of settings (FloatingKeys rebuilds on those) */
    static final String POS_PREFIX = "saipen_keys_grouppos_";

    /** One group: its buttons, and whether it is hidden over SAI. */
    public static final class Group {
        public final List<Shortcut> buttons;
        public boolean hidden;
        /** One button under another over SAI, not in a row. */
        public boolean column;

        public Group(List<Shortcut> buttons, boolean hidden) {
            this.buttons = new ArrayList<>(buttons);
            this.hidden = hidden;
        }

        public Group() {
            this(new ArrayList<>(), false);
        }

        /** Over SAI: a group with buttons that is not hidden. */
        public boolean showsOverSai() {
            return !hidden && !buttons.isEmpty();
        }
    }

    private KeyGroups() {}

    public static List<Group> parse(String saved) {
        List<Group> out = new ArrayList<>();
        if (saved == null || saved.isEmpty()) return out;
        StringBuilder cur = new StringBuilder();
        boolean column = false;
        for (String line : saved.split("\n", -1)) {
            String t = line.trim();
            boolean end = t.equals(SEP), endHidden = t.equalsIgnoreCase(SEP_HIDDEN);
            if (end || endHidden) {
                add(out, cur.toString(), endHidden, column);
                cur = new StringBuilder();
                column = false;
                continue;
            }
            if (t.equalsIgnoreCase(COLUMN)) {
                column = true;
                continue;
            }
            if (cur.length() > 0) cur.append('\n');
            cur.append(line);
        }
        /* buttons after the last end line: a shown group too */
        if (cur.toString().trim().length() > 0) add(out, cur.toString(), false, column);
        return out;
    }

    private static void add(List<Group> out, String lines, boolean hidden, boolean column) {
        if (out.size() >= MAX_GROUPS) return;
        List<Shortcut> b = Shortcut.parseList(lines);
        while (b.size() > MAX_IN_GROUP) b.remove(b.size() - 1);
        Group g = new Group(b, hidden);
        g.column = column;
        out.add(g);
    }

    public static String join(List<Group> groups) {
        StringBuilder sb = new StringBuilder();
        for (Group g : groups) {
            if (sb.length() > 0) sb.append('\n');
            if (!g.buttons.isEmpty()) sb.append(Shortcut.joinList(g.buttons)).append('\n');
            if (g.column) sb.append(COLUMN).append('\n');
            sb.append(g.hidden ? SEP_HIDDEN : SEP);
        }
        return sb.toString();
    }

    public static String prefX(int group) {
        return POS_PREFIX + group + "_x";
    }

    public static String prefY(int group) {
        return POS_PREFIX + group + "_y";
    }

    /** Where group `i` is the first time: the left edge, one under another. */
    public static float defaultY(int group) {
        return Math.min(0.95f, 0.2f + 0.12f * group);
    }

    /** True if `pref` only says where a group was dragged to. */
    public static boolean isPosition(String pref) {
        return pref != null && pref.startsWith(POS_PREFIX);
    }
}

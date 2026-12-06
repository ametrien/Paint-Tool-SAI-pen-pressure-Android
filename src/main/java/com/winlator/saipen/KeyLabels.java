package com.winlator.saipen;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * What the on-screen keys' buttons show over SAI (the owner, 2026-12-06):
 * - KEYS: their keys, "Ctrl+Z" (as before, the first choice);
 * - NAMES: their name, "Undo";
 * - BOTH: the name, and the keys under it, smaller.
 * One choice for the dot's buttons and every group (FloatingKeys): in the
 * settings, or the Aa on the open keys over SAI, one tap to the next.
 *
 * A button's name is the artist's for its keys (KeyNames, given with ✎ in
 * the settings), else SAI's name for a few well-known combinations
 * (Meaning, in the app's language), else there is none and the button shows
 * its keys whatever the choice. Exit SAI and Bring SAI back have no keys:
 * their own words count as their keys, and a name of their own shows even
 * under KEYS, as there are no keys to show instead. The keyboard button is
 * always ⌨.
 *
 * No Android types: the JVM tests check the meanings and the lines.
 */
public final class KeyLabels {
    private KeyLabels() {}

    public static final String PREF = "saipen_keys_labels";
    public static final int KEYS = 0, NAMES = 1, BOTH = 2;
    public static final int BY_DEFAULT = KEYS;

    /** The saved choice, anything unknown read as KEYS. */
    public static int of(int saved) {
        return saved == NAMES || saved == BOTH ? saved : KEYS;
    }

    /** The choice after `mode`, as the Aa on the open keys goes round:
     *  keys, names, both, keys. */
    public static int next(int mode) {
        return (of(mode) + 1) % 3;
    }

    /** SAI's own names for the combinations most people put on the keys
     *  (the first buttons, the groups' ready-made ones). */
    public enum Meaning { UNDO, REDO, COPY, PASTE, CUT, TRANSFORM, SELECT_ALL, DESELECT, HUE_SATURATION, SAVE, PANELS }

    /** What these keys do in SAI, held or pressed once; null: not one of
     *  the well-known ones, or no keys (Exit SAI, ⌨, Bring SAI back). */
    public static Meaning meaning(Shortcut s) {
        if (s == null || s.special() || s.key == null) return null;
        if (s.modifiers == 0) return s.key.equals("Tab") ? Meaning.PANELS : null;
        if (s.modifiers != Shortcut.CTRL) return null;
        switch (s.key) {
            case "Z": return Meaning.UNDO;
            case "Y": return Meaning.REDO;
            case "C": return Meaning.COPY;
            case "V": return Meaning.PASTE;
            case "X": return Meaning.CUT;
            case "T": return Meaning.TRANSFORM;
            case "A": return Meaning.SELECT_ALL;
            case "D": return Meaning.DESELECT;
            case "U": return Meaning.HUE_SATURATION;
            case "S": return Meaning.SAVE;
            default: return null;
        }
    }

    /**
     * The lines on a button: one, or for BOTH the name over the keys.
     * keys: its keys as written ("Ctrl+Z"), or for Exit SAI and Bring SAI
     * back their own words; name: its own name or SAI's (null: none);
     * noKeys: Exit SAI or Bring SAI back.
     */
    public static List<String> lines(int mode, boolean noKeys, String keys, String name) {
        if (name == null || name.equals(keys)) return Collections.singletonList(keys);
        switch (of(mode)) {
            case NAMES: return Collections.singletonList(name);
            case BOTH: return Arrays.asList(name, keys);
            default: return Collections.singletonList(noKeys ? name : keys);
        }
    }

    /** The closed dot's word from its first held button: the name under
     *  NAMES, else the keys (BOTH's two lines don't fit the dot). */
    public static String dotWord(int mode, String keys, String name) {
        return of(mode) == NAMES && name != null ? name : keys;
    }
}

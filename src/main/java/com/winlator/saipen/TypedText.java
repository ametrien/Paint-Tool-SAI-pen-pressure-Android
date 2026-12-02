package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;

/**
 * Text the tablet's keyboard has finished, on its way to SAI.
 *
 * Plain keyboard characters (a to z, digits, space, the US punctuation)
 * still go as key presses, the way they always did: SAI's shortcuts listen
 * for keys, not for characters. Anything else (Japanese, Chinese, Korean,
 * accented letters, emoji) has no key to press, so winhandler.exe types it
 * into SAI as Unicode characters (SaiPenRequests.typeText).
 *
 * No Android types: the JVM tests call it with plain strings.
 */
public final class TypedText {
    /** protocol.h WH_TEXT_MAX: UTF-16 units in one TYPE_TEXT request */
    public static final int MAX_UNITS = 125;

    private TypedText() {}

    /** True: every character has a key on a US keyboard (or is a new line). */
    public static boolean asKeys(CharSequence s) {
        if (s == null || s.length() == 0) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\n' && (c < 0x20 || c > 0x7e)) return false;
        }
        return true;
    }

    /**
     * The text in pieces of at most max UTF-16 units, never splitting a
     * surrogate pair (an emoji, a rare kanji) between two pieces.
     */
    public static List<String> pieces(String s, int max) {
        List<String> out = new ArrayList<>();
        if (s == null || max < 2) return out;
        int i = 0;
        while (i < s.length()) {
            int end = Math.min(s.length(), i + max);
            if (end < s.length() && Character.isHighSurrogate(s.charAt(end - 1))) end--;
            out.add(s.substring(i, end));
            i = end;
        }
        return out;
    }
}

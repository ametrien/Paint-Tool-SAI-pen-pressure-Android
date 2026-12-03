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
    /** protocol.h WH_TEXT_BACKSPACE: in typed text, a Backspace key press */
    public static final char BACKSPACE = '\b';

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
     * Backspaces that take what is already in SAI (shown) back to where it
     * and target first differ. Counted in characters, not UTF-16 units: one
     * Backspace removes an emoji or a rare kanji whole.
     */
    public static int backspaces(String shown, String target) {
        shown = shown == null ? "" : shown;
        int same = sharedPrefix(shown, target == null ? "" : target);
        return shown.codePointCount(same, shown.length());
    }

    /** What to type after those backspaces, so SAI shows target. */
    public static String added(String shown, String target) {
        target = target == null ? "" : target;
        return target.substring(sharedPrefix(shown == null ? "" : shown, target));
    }

    /**
     * True while the word is plain keys before and after (English): it goes
     * as key presses. Otherwise (kana, kanji, the romaji on the way to them)
     * the change goes as one piece of typed text, Backspaces first
     * (asTyping), because key presses and typed text reach SAI by different
     * ways and a Backspace sent as a key came after the kana typed after it.
     */
    public static boolean keysWillDo(String shown, String target) {
        return plain(shown) && plain(target);
    }

    /** The change from shown to target as typed text: Backspaces, then what is added. */
    public static String asTyping(String shown, String target) {
        StringBuilder b = new StringBuilder();
        for (int i = backspaces(shown, target); i > 0; i--) b.append(BACKSPACE);
        return b.append(added(shown, target)).toString();
    }

    private static boolean plain(String s) {
        return s == null || s.isEmpty() || asKeys(s);
    }

    /** UTF-16 units both start with, never ending inside a surrogate pair. */
    private static int sharedPrefix(String a, String b) {
        int n = Math.min(a.length(), b.length()), i = 0;
        while (i < n && a.charAt(i) == b.charAt(i)) i++;
        if (i > 0 && Character.isHighSurrogate(a.charAt(i - 1))) i--;
        return i;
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

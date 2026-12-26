package com.winlator.saipen;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * What Pen wants in Wine's system.reg (FontLink, WineParts, WineTimeZone), and a
 * quick look whether it is there already. It nearly always is, and the file has 3 MB: going
 * through all its lines at every start took 0.15 to 0.2 s of a Galaxy Tab S6
 * Lite's time before Wine could begin (2026-12-26).
 *
 * The quick look takes the three sections Pen may change out of the file and
 * gives them to the same rules as the whole file; the time zone is a section that
 * is there or not. THE TRAP: it may only ever say
 * "nothing to do" when the rules would say so of the whole file. A section it
 * does not find written as Wine writes it, or one with other than ASCII in it
 * (Wine writes \x3042 there), means it does not know, and the whole file is read.
 *
 * The loops over the file are String's own, which Android has compiled; a loop
 * here would be interpreted in a freshly installed app, letter by letter.
 *
 * No Android types: the JVM tests run it on the Mac.
 */
final class SystemReg {
    private static final String[] SECTIONS = {
        "[" + FontLink.SECTION.replace("\\", "\\\\") + "]", WineParts.RUN_SERVICES, WineParts.WINEBUS,
    };

    private SystemReg() {}

    /** The whole file as Pen wants it; an equal string when there is nothing to change. */
    static String apply(String systemReg, List<String> fonts, int without, boolean zoneFirst) {
        return WineTimeZone.apply(WineParts.apply(FontLink.apply(systemReg, fonts, Collections.emptyList()), without), zoneFirst);
    }

    /** true: apply() would change nothing. false: it would, or the quick look cannot tell. */
    static boolean isSo(byte[] systemReg, List<String> fonts, int without, boolean zoneFirst) {
        String reg = new String(systemReg, StandardCharsets.ISO_8859_1);
        if (WineTimeZone.isFirst(reg) != zoneFirst) return false;
        String ours = ourSections(reg);
        return ours != null && apply(ours, fonts, without, zoneFirst).equals(ours);
    }

    /** The three sections, one after another, or null. */
    static String ourSections(String reg) {
        StringBuilder out = new StringBuilder();
        for (String s : SECTIONS) {
            int at = reg.startsWith(s) ? 0 : reg.indexOf("\n" + s) + 1;
            if (at == 0 && !reg.startsWith(s)) return null;
            int end = reg.indexOf("\n[", at);
            out.append(reg, at, end < 0 ? reg.length() : end + 1);
            if (end < 0) out.append('\n');
        }
        for (int i = 0; i < out.length(); i++) if (out.charAt(i) > 0x7e) return null;
        return out.toString();
    }
}

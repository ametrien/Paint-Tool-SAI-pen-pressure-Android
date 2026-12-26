package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.TreeSet;

/**
 * How big SAI's buttons, text and panels are: SAI's own Window > Scaling of
 * User Interface, but chosen on SAI Pen's screen, and by itself on a new
 * install (the owner, 2026-12-24: at 100% everything is small on a tablet,
 * and people forget that SAI can change it).
 *
 * How: a new SAI is on Auto there, and on Auto it asks Windows for the
 * screen's dpi each time it starts. Here Wine answers, with the number
 * LogPixels of Control Panel, Desktop in its user.reg: 96 is 100%, 144 is
 * 150%. SaiPenSetup writes it before SAI starts. Nothing of SAI's is changed.
 *
 * A size picked in SAI itself wins, until Auto is picked there again. SAI
 * keeps that pick in its encrypted settings2.ssd: we can't see or change it.
 *
 * Tried with real SAI in a computer's Wine, 2026-12-24: with 192 and 240 all
 * 113 parts of the Alpha 2026-11-20's window are exactly where its own 200%
 * and 250% put them, and with 120 all 108 of the Preview 2026-07-02b's where
 * its own 125% does.
 *
 * Which sizes: the ones the SAI in use has (offered). The Preview goes up to
 * 200%, the Alphas up to 400%.
 *
 * THE TRAP: Wine divides every position and size by this for a program that
 * doesn't say it knows about dpi. winhandler.exe says so since this setting;
 * a sai2.exe that doesn't stays at 100%, or the pen would miss.
 *
 * No Android types: the JVM tests check the numbers.
 */
public final class SaiSize {
    private SaiSize() {}

    /** The choice: a percentage, FIT or UNSET. */
    public static final String PREF = "saipen_sai_size";
    /** What SAI starts with, in percent: from the launcher to SaiPenSetup. */
    static final String PREF_START = "saipen_sai_size_start";
    /** What suits this screen (suggested). */
    public static final int FIT = -1;
    /** Never chosen, on an install older than this setting: nothing is
     *  written, SAI stays as big as it was. */
    public static final int UNSET = 0;

    /** What every SAI with the menu has: until its own list is read, or if it can't be. */
    private static final int[] COMMON = {100, 125, 150, 200};

    /** The best size per pixel in an inch, from what people settled on: 150%
     *  at 224 (Tab S6 Lite) and at 243 (Tab S9 FE+), 200% at 376 (S26 Ultra
     *  at sharpness 1080). */
    private static final double PER_PPI = 0.58 / 96;
    /** At 100% a new SAI's canvas starts here, right of its panels (measured). */
    private static final int PANELS = 412;
    /** The height SAI should have left at 100%; the S26 Ultra's 1080 at 200% is just that. */
    private static final int HEIGHT = 540;
    /** How much of the width the panels may take: lying, and standing, where
     *  it is all the tighter but buttons too small to hit help nobody. */
    private static final double LYING = 0.45, STANDING = 0.6;

    static int[] common() {
        return COMMON.clone();
    }

    /** Wine's LogPixels for a size. */
    public static int dpi(int percent) {
        return percent * 96 / 100;
    }

    /** The display's pixels in an inch: what it says of itself, unless that
     *  can't be right (some devices fill in anything), then Android's own
     *  rough number. */
    public static float ppi(float xdpi, float ydpi, int densityDpi) {
        float own = (xdpi + ydpi) / 2;
        return own >= 0.7f * densityDpi && own <= 1.5f * densityDpi ? own : densityDpi;
    }

    /**
     * The size that suits a SAI screen of w x h pixels, ppi of them in an
     * inch. It goes by the sharpness too, so SAI's buttons stay about the
     * same size when that changes. 125% only where 150% has no room.
     */
    public static int suggested(int w, int h, float ppi, int[] offered) {
        int size = offered[0];
        double least = Double.MAX_VALUE;
        for (int s : offered) {
            double off = Math.abs(Math.log(s / 100.0 / (ppi * PER_PPI)));
            if (s % 50 == 0 && off < least) {
                least = off;
                size = s;
            }
        }
        size = withRoom(size, Math.max(w, h), Math.min(w, h), LYING, offered);
        /* standing: the same, or smaller if the panels would leave too little */
        return w >= h ? size : withRoom(size, w, w, STANDING, offered);
    }

    /** size, or the next smaller one that leaves the canvas its room. */
    private static int withRoom(int size, int width, int shortSide, double panels, int[] offered) {
        int fits = offered[0];
        for (int s : offered) {
            if (s <= size && s * HEIGHT <= shortSide * 100 && s * PANELS <= width * 100 * panels) fits = s;
        }
        return fits;
    }

    /** What a stored choice means for this SAI: one of its sizes, or UNSET. */
    public static int resolve(int stored, int suggested, int[] offered) {
        if (stored == UNSET) return UNSET;
        if (stored == FIT) return suggested;
        int size = offered[0];
        for (int s : offered) if (s <= stored) size = s;
        return size;
    }

    /** The file last read, by path, size and time, and what it said: Pen's screen asks, and the tap on Start again. */
    private static volatile Object[] known;

    /** The sizes this SAI has, smallest first. Reads the whole file (5 MB), once. */
    public static int[] offered(File exe) {
        String file = exe.getPath() + "|" + exe.length() + "|" + exe.lastModified();
        Object[] k = known;
        if (k != null && k[0].equals(file)) return ((int[]) k[1]).clone();
        try {
            int[] sizes = offered(Files.readAllBytes(exe.toPath()));
            known = new Object[] {file, sizes.clone()};
            return sizes;
        }
        catch (IOException e) {
            return new int[] {100};
        }
    }

    /**
     * The sizes in SAI's own menu. Its texts ("100%", "125%", ...) lie next to
     * each other in sai2.exe, in the menu's order or backwards. The list with
     * 125% is the one: SAI's lists for zooming have no 125%. Checked against
     * the menu itself: the Preview 2026-07-02b has 4 and Auto, the Alpha
     * 2026-11-20 has 8 and Auto. The Alphas 2026-10-19, 12-01 and 12-06 read
     * the same as 11-20.
     */
    static int[] offered(byte[] exe) {
        if (!knowsDpi(exe)) return new int[] {100};
        TreeSet<Integer> list = new TreeSet<>();
        int last = 0;
        for (int i = 4; i + 3 < exe.length; i++) {
            /* a "%" that ends a UTF-16 text */
            if (exe[i] != '%' || exe[i + 1] != 0 || exe[i + 2] != 0 || exe[i + 3] != 0) continue;
            int n = 0, unit = 1, k = i - 2;
            for (; k >= 0 && exe[k + 1] == 0 && exe[k] >= '0' && exe[k] <= '9' && unit <= 1000; k -= 2) {
                n += (exe[k] - '0') * unit;
                unit *= 10;
            }
            /* two or three digits, and nothing before them */
            if (unit < 100 || unit > 1000 || k >= 0 && (exe[k] != 0 || exe[k + 1] != 0)) continue;
            if (i - last > 64) {
                if (list.contains(125)) break;
                list.clear();
            }
            list.add(n);
            last = i;
        }
        if (!list.contains(100) || !list.contains(125)) return common();
        int[] out = new int[list.size()];
        int i = 0;
        for (int n : list) out[i++] = n;
        return out;
    }

    /** Whether the program's manifest says it knows about dpi:
     *  {@code <dpiAware ...>true/PM</dpiAware>} in every SAI seen so far. */
    private static boolean knowsDpi(byte[] exe) {
        byte[] name = "dpiAware".getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i + name.length < exe.length; i++) {
            int k = 0;
            while (k < name.length && exe[i + k] == name[k]) k++;
            if (k < name.length) continue;
            String tag = new String(exe, i, Math.min(200, exe.length - i), StandardCharsets.ISO_8859_1);
            int value = tag.indexOf('>') + 1;
            if (value > 0 && tag.substring(value).trim().toLowerCase(Locale.ROOT).matches("(?s)(true|per|system).*")) return true;
        }
        return false;
    }
}

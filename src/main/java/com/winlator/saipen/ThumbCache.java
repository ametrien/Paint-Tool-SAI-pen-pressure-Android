package com.winlator.saipen;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * SAI's own store of small pictures for its Open window (thumbcache in its
 * AppData): a file SAI cannot read any more is removed, so that SAI makes a
 * new one.
 *
 * Seen on a Galaxy Tab S6 Lite, 2026-12-24: the first 4 bytes of one file, the
 * sector size, were 0 instead of 4096. SAI does not repair it: at every
 * opening of the window it says "Internal state incoherence has occurred"
 * twice ("[Vdisk] Bad sector size" and "Unsupported image format" in its
 * error log). With the file gone it said nothing. What damaged the file is
 * not known.
 *
 * Only pictures made from the drawings are in there, never a drawing. Only
 * while SAI is closed: SAI keeps these files open.
 */
public final class ThumbCache {
    private ThumbCache() {}

    static final String PATH = "users/xuser/AppData/Local/SYSTEMAX Software Development/SAIv2/thumbcache";

    /** How many files were removed. */
    public static int removeUnreadable(File driveC) {
        int removed = 0;
        File[] sizes = new File(driveC, PATH).listFiles(File::isDirectory);   /* 48x48, 144x144... */
        if (sizes == null) return 0;
        for (File size : sizes) {
            File[] files = size.listFiles((dir, name) -> name.endsWith(".ssd"));
            if (files == null) continue;
            for (File f : files) if (sectorSizeIsZero(f) && f.delete()) removed++;
        }
        return removed;
    }

    /** False too for a file that is shorter or cannot be read: nothing is known about it. */
    static boolean sectorSizeIsZero(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            for (int i = 0; i < 4; i++) if (in.read() != 0) return false;
            return true;
        }
        catch (IOException e) {
            return false;
        }
    }
}

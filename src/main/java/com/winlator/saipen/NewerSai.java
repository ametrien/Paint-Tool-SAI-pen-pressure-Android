package com.winlator.saipen;

import java.io.File;

/**
 * Is there a newer SAI right next to the one in use? People download a new
 * one and wonder why Pen still opens the old one (a user on Reddit,
 * 2026-11-23), and some leave it zipped.
 *
 * Looks only into the folder that holds SAI's folder, and never changes
 * anything: the start screen says what is there and the person decides. The
 * owner wants no search of the device that nobody asked for, and agreed to
 * this one folder (2026-12-28).
 *
 * No Android types: the JVM tests use real folders.
 */
public final class NewerSai {
    /** SAI's folder, or its zip */
    public final File file;
    public final boolean zipped;
    /** the day it was built, 20261228 */
    public final int day;

    private NewerSai(File file, boolean zipped, int day) {
        this.file = file;
        this.zipped = zipped;
        this.day = day;
    }

    /**
     * The newest whole 64bit SAI next to `current`, or null. By the day it was
     * built, not by the file's time: an old SAI copied today is not newer. One
     * from before 2026 is never offered (SaiVersion), and nothing up to
     * `declined`, the day of the one that got a "Not now".
     */
    public static NewerSai find(File current, int declined) {
        File parent = current == null ? null : current.getAbsoluteFile().getParentFile();
        File exe = current == null ? null : SaiLocator.child(current, SaiLocator.EXE);
        int inUse = exe == null ? 0 : SaiLocator.buildDay(exe);
        if (parent == null || inUse == 0) return null;
        int than = Math.max(inUse, declined);
        NewerSai best = null;
        for (SaiLocator.Found f : SaiLocator.scan(parent, 1)) {
            if (f.complete && SaiLocator.exeBits(f.exe()) == 64) best = newer(best, new NewerSai(f.dir, false, SaiLocator.buildDay(f.exe())), than);
        }
        /* after the folders: of the same SAI, unpacked and zipped, the unpacked one is taken */
        for (File z : SaiLocator.zips(parent, 0)) {
            SaiLocator.Zipped s = SaiLocator.inZip(z);
            if (s != null && s.bits == 64) best = newer(best, new NewerSai(z, true, s.day), than);
        }
        return best;
    }

    private static NewerSai newer(NewerSai best, NewerSai one, int than) {
        if (one.day <= than || SaiVersion.state(one.day) == SaiVersion.State.OLD) return best;
        return best == null || one.day > best.day ? one : best;
    }
}

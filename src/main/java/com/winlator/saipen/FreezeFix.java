package com.winlator.saipen;

import java.io.File;

/**
 * "Freeze fix": no thread of SAI's goes on with an old value.
 *
 * SAI's drawing threads wait for each other before they go on together. An ARM
 * processor may read ahead, so since SAI 2026.10.19 one of them can go on with
 * a value from before. It then waits for the others for good, and SAI is frozen
 * (issues #12 and #21). The cure is in Box64, which turns SAI's code into ARM
 * code while it runs: in a loop that waits, every read keeps its place now
 * (box64/spin-wait.c). SAI itself stays as it is.
 *
 * Measured on a Galaxy Tab S6 Lite (2026-12-26) with a test program of our own
 * (box64/freeze-test), 4 threads, 10 s each: on Winlator's Box64 it froze 7
 * times and read 17 old values, on ours neither happened once. That this is
 * what froze SAI for the people who reported it is likely, not proven.
 *
 * Winlator unpacks Box64 only when its version is another one than before. Ours
 * has the same version as Winlator's, so it is noted under a name of its own:
 * that way an update of Pen brings it to people who have Winlator's.
 *
 * The words are for the speed log, the freeze record and "Report a problem": a
 * freeze WITH the fix has another cause.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class FreezeFix {
    /** Winlator's note of which Box64 is unpacked (GuestProgramLauncherComponent). */
    public static final String PREF = "current_box64_version";
    /** THE TRAP: whoever changes box64/spin-wait.c changes this too, or nobody gets it with an update. */
    private static final String OURS = "+spin-wait";
    private static final String PLACE = "/usr/local/bin/box64", ASIDE = ".new";

    private static volatile String running;

    private FreezeFix() {}

    /** Unpacks an archive and asks for every file where to put it. */
    public interface Archive {
        void unpack(Where where);
    }

    public interface Where {
        File put(File file, long size);
    }

    /** What the unpacked Box64 is noted as. builtIn: the version that comes with Pen, the only one that has the fix. */
    public static String name(String version, String builtIn) {
        return builtIn.equals(version) ? version + OURS : version;
    }

    /**
     * Unpacks Box64 beside the one in place, and swaps the two only when the new one is whole. If the
     * storage is full, SAI still starts with the one from before, and the next start tries again (false).
     */
    public static boolean unpack(Archive archive) {
        File[] place = new File[1];
        long[] size = new long[1];
        archive.unpack((file, bytes) -> {
            if (!file.getPath().endsWith(PLACE)) return file;
            place[0] = file;
            size[0] = bytes;
            return new File(file.getPath() + ASIDE);
        });
        if (place[0] == null) return false;
        File fresh = new File(place[0].getPath() + ASIDE);
        if (size[0] > 0 && fresh.length() == size[0] && fresh.renameTo(place[0])) return true;
        fresh.delete();
        return false;
    }

    /** At every start: the Box64 that runs SAI now, as it is noted. */
    public static void started(String unpacked) {
        running = unpacked;
    }

    /** "; freeze fix: in Box64" for the speed log and the freeze record, "" before SAI's first start. */
    static String note() {
        String name = running;
        return name == null ? "" : "; freeze fix: " + words(name);
    }

    /** For the report, as SAI's last start left it (PREF). */
    static String words(String unpacked) {
        if (unpacked == null || unpacked.isEmpty()) return "not known yet (SAI has not run)";
        return unpacked.endsWith(OURS) ? "in Box64" : "NOT in this Box64 (" + unpacked + ")";
    }
}

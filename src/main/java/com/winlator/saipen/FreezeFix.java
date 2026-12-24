package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * "Freeze fix": did our DLL put right how SAI's threads wait for each other?
 *
 * SAI's drawing threads meet in one small function and then read shared
 * flags. Since SAI 2026.10.19 nothing there keeps an ARM processor from
 * reading a flag too early. The thread then goes to wait for the others at
 * the wrong place, for good, and SAI is frozen (issues #12 and #21). Our DLL
 * adds the one instruction that keeps the order, in the memory of the running
 * SAI only (how and why: wintab_core.h, wtc_find_barrier), and says in
 * C:\wt_status.txt what became of it: "barrier=fixed".
 *
 * Measured on a Galaxy Tab S6 Lite (2026-12-23): SAI 2026.12.01's own
 * function, through Pen's Box64, in a loop like SAI's, froze 3 times in 50 s
 * on the two fast cores and 20 times in 35 s on all eight. Never with the
 * instruction, and never with SAI 2026.07.02b's function. That this is what
 * froze SAI for the people who reported it is likely, not proven.
 *
 * Here are only the words, for the speed log, the freeze record and "Report a
 * problem": a freeze WITH the fix in place has another cause.
 *
 * To compare, off for the next start:
 * adb shell setprop debug.saipen.env "WT_NO_BARRIER_FIX=1"
 *
 * No Android types: the JVM tests run it as it is.
 */
final class FreezeFix {
    private static final String KEY = "barrier=";

    private FreezeFix() {}

    /** C:\wt_status.txt's line in words; null when the DLL says nothing of it (an older one). */
    static String words(String status) {
        if (status == null) return null;
        for (String line : status.split("\n")) {
            String l = line.trim();
            if (!l.startsWith(KEY)) continue;
            switch (l.substring(KEY.length())) {
                case "fixed": return "in place";
                case "fine": return "not needed for this SAI";
                case "unknown": return "NOT in place, this SAI build is not known";
                case "failed": return "NOT in place, SAI's code could not be changed";
                case "off": return "switched off";
                default: return "?";
            }
        }
        return null;
    }

    /** The same for the report, as SAI's last start left it. `driveC`: Wine's C:. */
    static String lastStart(File driveC) {
        String said;
        try {
            said = words(new String(Files.readAllBytes(new File(driveC, "wt_status.txt").toPath()), StandardCharsets.UTF_8));
        }
        catch (IOException | RuntimeException e) {
            return "not known yet (SAI has not run)";
        }
        return said != null ? said : "not known yet (SAI has not run with this Pen)";
    }
}

package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Memory for the meter (CpuMeter): a process's resident memory and what
 *  the device has left, read from /proc once a second. */
final class MemoryUse {
    private MemoryUse() {}

    /** VmRSS of a /proc/<pid>/status, in kB, or -1. */
    static long rssKb(File status) {
        return field(read(status), "VmRSS:");
    }

    /** MemAvailable of /proc/meminfo in MB, or -1. */
    static int availableMb(File meminfo) {
        long kb = field(read(meminfo), "MemAvailable:");
        return kb < 0 ? -1 : (int) (kb / 1024);
    }

    /** The number after `name` in a "Name:   1234 kB" list, or -1. */
    static long field(String text, String name) {
        if (text == null) return -1;
        for (String line : text.split("\n")) {
            if (!line.startsWith(name)) continue;
            String rest = line.substring(name.length()).trim();
            int sp = rest.indexOf(' ');
            try {
                return Long.parseLong(sp < 0 ? rest : rest.substring(0, sp));
            }
            catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    private static String read(File f) {
        try {
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        catch (IOException | RuntimeException e) {
            return null;
        }
    }
}

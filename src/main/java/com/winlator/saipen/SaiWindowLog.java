package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * The window log winhandler.exe keeps in C:\saipen_windows.txt (wh_sai_state_of
 * in winhandler/protocol.h): a line each time SAI's windows change, how many
 * there are, whether SAI's window takes input or waits for an answer, where
 * the question is (in front, or hidden behind SAI's window), which window has
 * the focus; and a line for each question it brought to the front. Report a
 * problem shows the last lines, so a "SAI doesn't react" report says which of
 * the known causes it was: a question hidden behind SAI's window (2026-12-11,
 * "Aborted Works" after SAI had been swiped away) or SAI without the focus
 * (#18). No drawing names: winhandler writes only SAI's question titles.
 */
public final class SaiWindowLog {
    /** In Wine's C: drive. */
    public static final String FILE = "saipen_windows.txt";
    /** lines shown in the report */
    public static final int REPORT_LINES = 12;

    private SaiWindowLog() {}

    /** The last n lines of the file in driveC, oldest first; none if there is no file. */
    public static List<String> last(File driveC, int n) {
        List<String> out = new ArrayList<>();
        if (driveC == null || n <= 0) return out;
        File f = new File(driveC, FILE);
        if (!f.isFile()) return out;
        try {
            List<String> all = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            for (int i = Math.max(0, all.size() - n); i < all.size(); i++) {
                String line = all.get(i).trim();
                if (!line.isEmpty()) out.add(line);
            }
        } catch (IOException | RuntimeException e) {
            out.clear();
        }
        return out;
    }
}

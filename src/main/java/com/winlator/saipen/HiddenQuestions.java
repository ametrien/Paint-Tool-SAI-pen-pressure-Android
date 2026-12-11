package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * SAI's questions that winhandler.exe found behind SAI's own window and brought
 * to the front (wh_hidden_question in winhandler/protocol.h). While a question
 * is open SAI takes no taps, so a hidden one makes SAI look frozen
 * (2026-12-11: "Aborted Works" after SAI had been swiped away). winhandler
 * notes each one in C:\saipen_questions.txt; Report a problem shows the last
 * ones, so a "SAI doesn't react" report says whether this was it.
 */
public final class HiddenQuestions {
    /** In Wine's C: drive. */
    public static final String FILE = "saipen_questions.txt";
    /** lines shown in the report */
    public static final int REPORT_LINES = 5;

    private HiddenQuestions() {}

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

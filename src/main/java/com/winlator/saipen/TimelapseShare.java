package com.winlator.saipen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Share the timelapse (All drawings): which of a drawing's videos go to the
 * share sheet and under what names. A drawing has one video per canvas size
 * (DrawingLibrary.sizeRuns: "Title.mp4", "Title (2).mp4" after a resize);
 * all of them are shared, in order. When no video is there yet but the
 * sessions are (joining failed or was cut short), the videos are joined
 * again first (TimelapseShelf.rebuild). Frames SAI has not packed into a
 * session yet are not a timelapse yet: they show after the next start.
 */
final class TimelapseShare {
    private TimelapseShare() {}

    static final String TYPE = "video/mp4";

    /** The runs whose joined video is there, in order. */
    static List<Integer> ready(int runs, IntPredicate videoIsThere) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < runs; i++) if (videoIsThere.test(i)) out.add(i);
        return out;
    }

    /** Join again before sharing: some run has no video while the drawing
     *  still has session files to make it from. */
    static boolean needsJoin(int runs, IntPredicate videoIsThere, boolean hasPieceFiles) {
        return hasPieceFiles && ready(runs, videoIsThere).size() < runs;
    }

    /** The shared copy's name: the drawing's title, numbered only when
     *  there is more than one video. */
    static String name(String title, int nth, int count) {
        String t = title == null ? "" : title.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f]", "_").trim();
        if (t.isEmpty()) t = "timelapse";
        return t + (count > 1 ? " (" + (nth + 1) + ")" : "") + ".mp4";
    }
}

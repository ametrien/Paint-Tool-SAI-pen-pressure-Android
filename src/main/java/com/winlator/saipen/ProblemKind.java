package com.winlator.saipen;

/**
 * What kind of problem a report is about: Help lists them as rows, so a
 * person picks theirs on a page instead of in a pop-up (owner, 2026-12-17),
 * and the report says it on its first lines, with their own words if they
 * wrote some. A pen, keyboard or controller goes through the device check.
 *
 * The report is read by the author: the kind is in English whatever the app's
 * language. No Android types, so the JVM tests check the text.
 */
public enum ProblemKind {
    PEN("Pen doesn't draw right", true),
    KEYS("Keyboard or controller", true),
    NOT_REACTING("SAI doesn't react to taps", false),
    CRASH("SAI crashes or closes", false),
    WONT_START("SAI won't start", false),
    SLOW("Slow or laggy", false),
    OTHER("Something else", false);

    /** Their own words, at most this long. */
    static final int MAX_WORDS = 1500;

    public final String english;
    /** The short device check first (DeviceTestDialog). */
    public final boolean deviceCheck;

    ProblemKind(String english, boolean deviceCheck) {
        this.english = english;
        this.deviceCheck = deviceCheck;
    }

    /** "Problem: ..." and, when written, "In their words: ..." (cleaned as the
     *  report is: no licence numbers or file names), then a blank line. */
    public String head(String words) {
        StringBuilder b = new StringBuilder("Problem: ").append(english).append('\n');
        String w = words == null ? "" : words.trim().replaceAll("\\s*\\n\\s*", " / ");
        if (w.length() > MAX_WORDS) w = w.substring(0, MAX_WORDS) + "…";
        if (!w.isEmpty()) b.append("In their words: ").append(BugReport.safe(w)).append('\n');
        return b.append('\n').toString();
    }
}

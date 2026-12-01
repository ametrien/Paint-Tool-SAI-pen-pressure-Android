package com.winlator.saipen;

/**
 * "What's new in <version>" (WhatsNewDialog): after an update, SAI Pen's
 * screen opens it once by itself, in the cheat sheet's style.
 *
 * FOR EACH RELEASE: put that release's lines into the string-array
 * saipen_whats_new (values and values-ru), nothing else. An empty array
 * shows nothing for that release. Only the newest release's lines are kept:
 * someone updating over several versions sees the newest one's.
 *
 * Who sees it: whoever had an older SAI Pen. A new install gets the cheat
 * sheet (which explains everything) and not this. Updates from before
 * 0.5.6 had no PREF_WHATS_NEW_SEEN: a cheat sheet already seen tells them
 * apart from a new install.
 *
 * No Android types: WhatsNewTest checks step().
 */
public final class WhatsNew {
    private WhatsNew() {}

    /** The versionCode whose What's new was last shown (or skipped). */
    public static final String PREF_WHATS_NEW_SEEN = "saipen_whats_new_seen";

    public enum Step {
        /** Open it; once closed, the current versionCode counts as seen. */
        SHOW,
        /** Do not open it, but note the current versionCode as seen. */
        SEEN,
        /** Nothing to do. */
        NOTHING
    }

    /**
     * @param seen            PREF_WHATS_NEW_SEEN, 0 when never set
     * @param cheatSheetSeen  CheatSheet.PREF_CHEAT_SHEET_SEEN
     * @param current         this APK's versionCode
     * @param lines           how many lines saipen_whats_new has
     */
    public static Step step(long seen, boolean cheatSheetSeen, long current, int lines) {
        if (current <= 0 || seen >= current) return Step.NOTHING;
        if (seen == 0 && !cheatSheetSeen) return Step.SEEN;   /* a new install */
        if (lines <= 0) return Step.SEEN;
        return Step.SHOW;
    }
}

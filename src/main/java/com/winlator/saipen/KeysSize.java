package com.winlator.saipen;

/**
 * How big the on-screen keys are (the owner, 2026-12-06): small, medium
 * (as before, the first) or large, for the dot's buttons and every group:
 * their words, their least width and height, the ⋮ and the Aa ⚙ × corner.
 * Small leaves more of the canvas on a phone, large is easier for a finger
 * on a big tablet. The red Exit SAI has a size of its own (ExitButtonSize),
 * the ⌨ a width of its own.
 *
 * Kept as an index; anything else reads as medium.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class KeysSize {
    public static final String PREF = "saipen_keys_size";
    public static final int SMALL = 0, MEDIUM = 1, LARGE = 2;
    public static final int BY_DEFAULT = MEDIUM;

    /** Against medium: 14 sp words, buttons at least 44 x 40 dp. */
    private static final float[] SCALES = {0.8f, 1f, 1.3f};

    private KeysSize() {}

    /** A saved index as one of SMALL, MEDIUM, LARGE. */
    public static int of(int saved) {
        return saved >= SMALL && saved <= LARGE ? saved : BY_DEFAULT;
    }

    public static float scale(int saved) {
        return SCALES[of(saved)];
    }
}

package com.winlator.saipen;

/**
 * A single-press on-screen key held down repeats, like a keyboard's key
 * (the owner, 2026-12-06): hold Undo to go back many steps, or [ and ] to
 * change the brush size smoothly. The first press goes at the touch, the
 * repeats start after FIRST_MS, then one every everyMs(keys).
 *
 * A press is its keys down one after another, then up in the other order
 * (FloatingKeys.pressOnce: 20 ms apart, 30 ms held, 40 ms a key in all and
 * 30 ms more); the next one waits until the last has let go, so SAI never
 * sees two presses overlap.
 *
 * No Android types: the JVM tests check the timing.
 */
public final class KeyRepeat {
    private KeyRepeat() {}

    /** From the touch to the first repeat: longer than a quick tap. */
    public static final long FIRST_MS = 450;
    /** Never faster than this, whatever the keys: about 8 a second. */
    static final long MIN_EVERY_MS = 120;

    /** How long one press of `keys` keys takes, down to the last one up (pressOnce). */
    static long pressMs(int keys) {
        return 40L * Math.max(1, keys) + 30;
    }

    /** From one repeat to the next: the press done, and a little room. */
    public static long everyMs(int keys) {
        return Math.max(MIN_EVERY_MS, pressMs(keys) + 20);
    }
}

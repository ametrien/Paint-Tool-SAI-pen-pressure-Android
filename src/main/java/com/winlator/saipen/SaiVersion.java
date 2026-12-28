package com.winlator.saipen;

import java.util.Locale;

/**
 * Is this SAI one that Pen was tested with? From the day it was built
 * (SaiLocator.buildDay), not from its folder's name: people rename folders,
 * and some start a SAI from 2019 or 2020 and wonder why the pen has no
 * pressure.
 *
 * Only tells: SAI starts all the same (the owner, 2026-12-28).
 *
 * No Android types: the JVM tests check the rules.
 */
public final class SaiVersion {
    /** TESTED: in the README's table and works; NOT_TESTED: from 2026 or
     *  later, but not in the table, so most likely fine; OLD: from before
     *  2026, draws without pressure; UNKNOWN: the file doesn't say. */
    public enum State { TESTED, NOT_TESTED, OLD, UNKNOWN }

    /** The first day of the SAIs Pen is for. 2024.11.23 and 2019.08.12 were
     *  tried: they start but draw without pressure. */
    static final int FIRST_DAY = 20260101;

    /** The README's "SAI versions" table, the ones that work. A new row there
     *  goes in here and into SaiVersionTest too. */
    static final int[] TESTED = {20260702, 20261019, 20261120, 20261201, 20261206, 20261216, 20261228};

    private SaiVersion() {}

    /** @param day 20261019, or 0 if not known (SaiLocator.buildDay) */
    public static State state(int day) {
        if (day <= 0) return State.UNKNOWN;
        if (day < FIRST_DAY) return State.OLD;
        for (int t : TESTED) if (t == day) return State.TESTED;
        return State.NOT_TESTED;
    }

    /** "2026.10.19", the way SAI's title bar writes it; "" if not known. */
    public static String words(int day) {
        if (day <= 0) return "";
        return String.format(Locale.ROOT, "%04d.%02d.%02d", day / 10000, day / 100 % 100, day % 100);
    }
}

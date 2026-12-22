package com.winlator.saipen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * When SAI has finished loading: the moment its processor use drops sharply
 * from the level it was loading at.
 *
 * On the Galaxy Tab S6 Lite SAI loads at 55 to 70 % of a core for 5 to 7 s
 * after its window appears, then falls to 8 to 10 % in one step (speed logs
 * of 2026-11-19). A fixed line such as "under 25 %" fits only this tablet:
 * a faster device may load at 20 % (and pass the line while still loading),
 * a slower one may idle above 25 % (and never pass it). So the line is
 * SAI's own: DROP_TO of the median of what it used so far. The median, not
 * the peak, so one busy spike does not lift the line into the loading level.
 * And it must stay down for HOLD_MS: a short rest in the middle of loading
 * is not the end of it.
 *
 * Readings are percent of one core over the last second, all taken after
 * SAI's window appeared. No Android: the JVM tests drive it.
 */
public final class SaiCalm {
    /** Settled under this share of the loading level: about a third. On the
     *  tablet it dropped to a sixth. */
    public static final double DROP_TO = 0.35;
    /** This little is calm on any device, whatever came before. */
    public static final int FLOOR = 5;
    /** Readings of the loading level needed before a drop can count. */
    public static final int MIN_LOADING_READINGS = 3;
    /** The drop must last this long. THE TRAP (Tab S6 Lite, 2026-11-28): SAI
     *  rested at 15 % for 10 s after its window, then loaded its panels at
     *  55-65 % again; a single calm reading may be such a pause, so every
     *  reading for HOLD_MS must stay calm, and one that does not starts it again. */
    public static final long HOLD_MS = 1500;

    private final List<Integer> loading = new ArrayList<>();
    private long calmSince = -1;
    private long settledAt = -1;

    /** One reading, -1 when unknown. True the moment SAI has settled (once). */
    public synchronized boolean onReading(int percent, long now) {
        if (settledAt >= 0) return false;
        if (percent < 0) {
            calmSince = -1;     /* not known to have stayed calm */
            return false;
        }
        boolean calm = percent < FLOOR
            || (loading.size() >= MIN_LOADING_READINGS && percent < loadingLevel() * DROP_TO);
        if (!calm) {
            calmSince = -1;
            loading.add(percent);
            return false;
        }
        if (calmSince < 0) calmSince = now;
        if (now - calmSince < HOLD_MS) return false;
        settledAt = now;
        return true;
    }

    public synchronized boolean settled() {
        return settledAt >= 0;
    }

    public synchronized long settledAt() {
        return settledAt;
    }

    /** The median reading so far, -1 before any. */
    public synchronized int loadingLevel() {
        if (loading.isEmpty()) return -1;
        List<Integer> s = new ArrayList<>(loading);
        Collections.sort(s);
        return s.get(s.size() / 2);
    }
}

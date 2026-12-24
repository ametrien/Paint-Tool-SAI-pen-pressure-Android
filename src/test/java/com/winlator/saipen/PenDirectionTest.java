package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PenDirectionTest {
    private static final float LEANING = (float) Math.toRadians(40);

    private static int at(double degrees) {
        return PenDirection.azimuth((float) Math.toRadians(degrees), LEANING, -1);
    }

    /**
     * Android's TouchInputMapper: orientation = atan2(-sin(tiltX), sin(tiltY)),
     * tilt X and Y positive when the pen's body leans right and to the bottom.
     * WinTab's azimuth for the same pen: 0 top, 900 right, 1800 bottom, 2700 left.
     */
    @Test
    public void theBodysSideNotTheTips() {
        double s = Math.sin(LEANING);
        assertEquals("right", 900, at(Math.toDegrees(Math.atan2(-s, 0))));
        assertEquals("bottom", 1800, at(Math.toDegrees(Math.atan2(-0.0, s))));
        assertEquals("left", 2700, at(Math.toDegrees(Math.atan2(s, 0))));
        assertEquals("top", 0, at(Math.toDegrees(Math.atan2(-0.0, -s))));
        assertEquals("top, the other sign of the half turn", 0, at(Math.toDegrees(Math.atan2(0.0, -s))));
        assertEquals("bottom right", 1350, at(-45));
    }

    @Test
    public void alwaysInsideOneTurn() {
        for (double d = -180; d <= 180; d += 0.01) {
            int a = at(d);
            assertTrue(d + " gave " + a, a >= 0 && a < PenDirection.TURN);
        }
    }

    @Test
    public void uprightOrUnknownKeepsTheLast() {
        assertEquals(1234, PenDirection.azimuth(1f, 0f, 1234));
        assertEquals(1234, PenDirection.azimuth(1f, (float) Math.toRadians(4.9), 1234));
        assertEquals(1234, PenDirection.azimuth(Float.NaN, LEANING, 1234));
        assertEquals(1234, PenDirection.azimuth(1f, Float.NaN, 1234));
    }

    @Test
    public void cancelOverSaiPutsTheSwitchBack() {
        assertTrue(SettingsUndo.covers(PenDirection.PREF));
    }

    @Test
    public void onByDefault() {
        assertTrue(PenDirection.isOn());
    }
}

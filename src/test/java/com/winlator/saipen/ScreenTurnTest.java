package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ScreenTurnTest {
    @Test
    public void landscapeIsAsBefore() {
        assertEquals("1200x720", ScreenTurn.wineScreenSize(2000, 1200, 720, false));
        assertEquals(SaiLocator.wineScreenSize(1930, 1200, 900), ScreenTurn.wineScreenSize(1930, 1200, 900, false));
    }

    @Test
    public void portraitStandsUpWithTheSameSharpness() {
        /* Galaxy Tab S6 Lite: the chosen sharpness is the short side either way */
        assertEquals("720x1200", ScreenTurn.wineScreenSize(2000, 1200, 720, true));
        assertEquals("720x1200", ScreenTurn.wineScreenSize(1200, 2000, 720, true));   /* held either way */
        assertEquals("1200x1930", ScreenTurn.wineScreenSize(1930, 1200, 1200, true));
        assertEquals("720x1280", ScreenTurn.wineScreenSize(0, 0, 720, true));         /* unknown: 9:16 */
    }
}

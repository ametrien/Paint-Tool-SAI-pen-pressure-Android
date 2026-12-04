package com.winlator.saipen;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CloseFadeTest {
    @Test
    public void onByDefault() {
        assertTrue(CloseFade.BY_DEFAULT);
    }

    @Test
    public void fadesOnlyRightAfterSaiClosed() {
        assertTrue(CloseFade.onReturn(true, false, true));
        assertFalse("SAI Pen opened from the launcher, no session before", CloseFade.onReturn(false, false, true));
        assertFalse("the screen rebuilt after a turn of the tablet", CloseFade.onReturn(true, true, true));
        assertFalse("the switch off", CloseFade.onReturn(true, false, false));
    }

    @Test
    public void theWaitForTheDrawingsHasAnEnd() {
        assertTrue(CloseFade.HOME_WAIT_MAX_MS > CloseFade.HOME_DELAY_MS);
        assertTrue(CloseFade.HOME_WAIT_MAX_MS <= 3000);
    }

    @Test
    public void theStartPrefIsAnotherSwitch() {
        assertFalse(CloseFade.PREF.equals(StartupCover.PREF_FADE));
    }
}

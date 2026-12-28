package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BackupReminderTest {
    private static final long DAY = 86_400_000L, NOW = 1_800_000_000_000L;

    @Test
    public void onceAMonthAndNotOnTheFirstDay() {
        assertFalse("first seen now", BackupReminder.due(NOW, 0));
        assertEquals("the month starts now", NOW, BackupReminder.since(NOW, 0));
        assertFalse(BackupReminder.due(NOW, NOW - 29 * DAY));
        assertTrue(BackupReminder.due(NOW, NOW - 30 * DAY));
    }

    @Test
    public void aClockPutBackStartsTheMonthAgain() {
        assertEquals(NOW, BackupReminder.since(NOW, NOW + 400 * DAY));
        assertFalse(BackupReminder.due(NOW, NOW + 400 * DAY));
        assertEquals(NOW - DAY, BackupReminder.since(NOW, NOW - DAY));
    }

    @Test
    public void beforeAnotherSaiUnlessTheCopyIsFresh() {
        assertTrue("never saved", BackupReminder.beforeChange(NOW, 0));
        assertFalse(BackupReminder.beforeChange(NOW, NOW - DAY));
        assertFalse(BackupReminder.beforeChange(NOW, NOW - 6 * DAY));
        assertTrue(BackupReminder.beforeChange(NOW, NOW - 7 * DAY));
        assertTrue("saved in the future: the clock was wrong", BackupReminder.beforeChange(NOW, NOW + DAY));
    }
}

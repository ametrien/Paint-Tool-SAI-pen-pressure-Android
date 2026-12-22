package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LastSecondsTest {
    @Test
    public void whatCameBeforeAndSince() {
        LastSeconds l = new LastSeconds();
        assertEquals("", l.useBefore(1000, 10));
        assertEquals("", l.since(0));
        for (int i = 1; i <= 20; i++) l.add(i * 1000, 40 + i, i % 2 == 0 ? 50 : 4, i % 2 == 0);
        for (int i = 21; i <= 50; i++) l.add(i * 1000, 105, 4, i % 3 == 0);
        assertEquals("56 57 58 59 60", l.useBefore(20_000, 5));
        assertEquals("the pen touched in 10 of 30 seconds, SAI's picture changed 4 times a second (50 while drawing before that)",
            l.since(20_000));
    }

    @Test
    public void onlyTheLastTwoMinutesAreKept() {
        LastSeconds l = new LastSeconds();
        for (int i = 1; i <= 1000; i++) l.add(i * 1000, i, 4, true);
        assertEquals("999 1000", l.useBefore(1_000_000, 2));
        assertEquals("nothing older than two minutes", "881 882", l.useBefore(882_000, 10));
        assertEquals("the pen touched in 120 of 120 seconds, SAI's picture changed 4 times a second", l.since(0));
        assertEquals("", l.useBefore(500_000, 10));
    }

    @Test
    public void whatIsNotKnownIsSaidSo() {
        LastSeconds l = new LastSeconds();
        l.add(1000, -1, 0, false);
        l.add(2000, 30, 0, false);
        assertEquals("? 30", l.useBefore(2000, 10));
        assertEquals("the pen touched in 0 of 1 seconds, SAI's picture changed 0 times a second", l.since(1000));
    }
}

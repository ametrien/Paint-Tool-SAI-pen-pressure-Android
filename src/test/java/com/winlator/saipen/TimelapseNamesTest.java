package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimelapseNamesTest {
    @Test public void aGoodTitleStays() {
        assertEquals("ichiban", TimelapseNames.shown("ichiban", "f", "x/y.sai2", "u"));
    }

    @Test public void questionMarksGiveWayToTheLinkedFile() {
        assertEquals("桜の木", TimelapseNames.shown("???1", "???1", "comics/桜の木.sai2", "u"));
    }

    @Test public void noLinkNoGoodFolder_unnamed() {
        assertEquals("u", TimelapseNames.shown("????????1", "????????1", null, "u"));
        assertEquals("u", TimelapseNames.shown("", "", null, "u"));
    }

    @Test public void aGarbledTitleNeverTakesTheFolder() {
        assertEquals("u", TimelapseNames.shown("????????1", "1 2026-12-03 12-40", null, "u"));
    }

    @Test public void anEmptyTitleTakesTheFolder() {
        assertEquals("NewCanvas1", TimelapseNames.shown("", "NewCanvas1", null, "u"));
    }
}

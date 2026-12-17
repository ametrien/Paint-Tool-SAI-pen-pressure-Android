package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProblemKindTest {
    @Test
    public void theReportSaysWhatKindAndTheirWords() {
        assertEquals("Problem: SAI won't start\n\n", ProblemKind.WONT_START.head("  "));
        assertEquals("Problem: Slow or laggy\nIn their words: lines come late / only on big canvases\n\n",
            ProblemKind.SLOW.head(" lines come late\n\n only on big canvases "));
    }

    @Test
    public void theirWordsAreCleanedLikeTheRestOfTheReport() {
        String h = ProblemKind.OTHER.head("my licence sai-000123456789 and furisode.sai2 broke");
        assertFalse(h.contains("000123456789"));
        assertFalse(h.contains("furisode"));
        assertTrue(h.startsWith("Problem: Something else\nIn their words: "));
    }

    @Test
    public void onlyPenAndKeysGoThroughTheDeviceCheck() {
        for (ProblemKind k : ProblemKind.values())
            assertEquals(k == ProblemKind.PEN || k == ProblemKind.KEYS, k.deviceCheck);
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class TimelapseShareTest {
    @Test
    public void sharesEveryVideoThatIsThereInOrder() {
        assertEquals(Arrays.asList(0), TimelapseShare.ready(1, i -> true));
        assertEquals(Arrays.asList(0, 1, 2), TimelapseShare.ready(3, i -> true));
        assertEquals(Arrays.asList(0, 2), TimelapseShare.ready(3, i -> i != 1));
        assertEquals(Collections.emptyList(), TimelapseShare.ready(2, i -> false));
        assertEquals(Collections.emptyList(), TimelapseShare.ready(0, i -> true));
    }

    @Test
    public void joinsAgainOnlyWhenAVideoIsMissingAndSessionsAreThere() {
        assertFalse(TimelapseShare.needsJoin(1, i -> true, true));
        assertTrue(TimelapseShare.needsJoin(1, i -> false, true));
        assertTrue(TimelapseShare.needsJoin(2, i -> i == 0, true));
        /* nothing to make it from: no join, the artist is told instead */
        assertFalse(TimelapseShare.needsJoin(1, i -> false, false));
        assertFalse(TimelapseShare.needsJoin(0, i -> false, true));
    }

    @Test
    public void namedAfterTheDrawing() {
        assertEquals("Cat.mp4", TimelapseShare.name("Cat", 0, 1));
        assertEquals("Cat (1).mp4", TimelapseShare.name("Cat", 0, 2));
        assertEquals("Cat (2).mp4", TimelapseShare.name("Cat", 1, 2));
        assertEquals("a_b_c.mp4", TimelapseShare.name("a/b:c", 0, 1));
        assertEquals("timelapse.mp4", TimelapseShare.name("  ", 0, 1));
        assertEquals("timelapse.mp4", TimelapseShare.name(null, 0, 1));
        assertEquals("Кот 2026.mp4", TimelapseShare.name("Кот 2026", 0, 1));
    }

    @Test
    public void sharedAsMp4() {
        assertEquals("video/mp4", TimelapseShare.TYPE);
    }
}

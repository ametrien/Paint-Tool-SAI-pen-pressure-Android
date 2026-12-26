package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class PinchLogTest {
    private final List<String> lines = new ArrayList<>();
    private final PinchLog log = new PinchLog(lines::add);

    @Test
    public void aPinchIsWrittenOnceSaiHasDrawnItsLastStep() {
        log.begin(1000);
        log.move(1010, 1004, 300_000, 1);
        log.decided("zoom");
        log.move(1020, 1012, 500_000, 1);
        log.zoomWanted(1020, 1);
        log.zoomSent(1020, 1);
        log.update();
        log.frame(1030, 1034);
        log.upload(2500, 4 << 20);
        log.zoomWanted(1050, 1);                      /* waits in ZoomPacer */
        log.stepDone(1120, 10, 60, false, 3);         /* the first is drawn */
        log.zoomSent(1120, 1);
        log.end(1200, false);                         /* fingers up, SAI still drawing */
        assertTrue("not before SAI is done", lines.isEmpty());
        log.stepDone(1230, 12, 70, false, 2);
        assertEquals(1, lines.size());
        String l = lines.get(0);
        assertTrue(l, l.startsWith("zoom 0.2 s: +2 steps in 2 sends; SAI drew a step in 70 ms (max 70)"));
        assertTrue(l, l.contains("next step free after 110 ms (max 110)"));
        assertTrue(l, l.contains("0 timeouts, 2.5 updates a step"));
        assertTrue("1120 + 70 drawn, 1050 the last finger step", l.contains("last picture 140 ms after the last finger step"));
        assertTrue(l, l.contains("fingers: 2 moves (10/s, +2 in between), 8 ms (max 8) late, handled in 0.5 ms (max 0.5)"));
        assertTrue(l, l.contains("app: 1 frames, 4 ms (max 4) each, 1 uploads 2.5 ms (max 2.5), 4 MB"));
        assertFalse(log.isOpen());
    }

    @Test
    public void timeoutsAreCounted() {
        log.begin(0);
        log.decided("zoom");
        log.zoomWanted(10, 1);
        log.zoomSent(10, 1);
        log.end(20, false);
        log.stepDone(610, -1, -1, true, 0);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0), lines.get(0).contains("1 timeout,"));
    }

    @Test
    public void aTwoFingerTapIsNotWritten() {
        log.begin(0);
        log.move(10, 5, 1000, 0);
        log.end(50, false);
        assertTrue(lines.isEmpty());
        assertFalse(log.isOpen());
    }

    @Test
    public void scrollAndTurnSayWhatTheySent() {
        log.begin(0);
        log.decided("scroll");
        log.wheel();
        log.wheel();
        log.end(500, false);
        assertTrue("waits for SAI's tail", lines.isEmpty());
        log.tick(500 + PinchLog.TAIL_QUIET_MS);
        log.begin(1000);
        log.decided("rotate");
        log.rotateDrag();
        log.end(1200, true);
        log.tick(1200 + PinchLog.TAIL_QUIET_MS);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0), lines.get(0).startsWith("scroll 0.5 s: 2 notches (4/s)"));
        assertTrue(lines.get(1), lines.get(1).startsWith("rotate 0.2 s (taken for a palm): 1 drag points;"));
    }

    @Test
    public void aGestureSaiNeverFinishesIsWrittenAnyway() {
        log.begin(0);
        log.decided("zoom");
        log.zoomWanted(10, 1);
        log.zoomSent(10, 1);
        log.end(20, false);
        log.tick(20 + PinchLog.FINISH_AFTER_MS - 1);
        assertTrue(lines.isEmpty());
        log.tick(20 + PinchLog.FINISH_AFTER_MS);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0), lines.get(0).contains("[written early: SAI not done 3 s later]"));
    }

    @Test
    public void theNextGestureWritesTheOneBefore() {
        log.begin(0);
        log.decided("zoom");
        log.zoomWanted(10, 1);
        log.zoomSent(10, 1);
        log.end(20, false);
        log.begin(100);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0), lines.get(0).endsWith("[written early: the next gesture began]"));
        /* the old step finishing now is not the new gesture's */
        log.stepDone(150, 5, 40, false, 1);
        log.decided("scroll");
        log.end(300, false);
        log.tick(300 + PinchLog.TAIL_QUIET_MS);
        assertEquals(2, lines.size());
        assertTrue(lines.get(1), lines.get(1).startsWith("scroll"));
    }

    @Test
    public void stepsStillWaitingInThePacerKeepItOpen() {
        log.begin(0);
        log.decided("zoom");
        log.zoomWanted(10, 1);
        log.zoomSent(10, 1);
        log.zoomWanted(30, 2);             /* not sent yet */
        log.end(40, false);
        log.stepDone(80, 5, 30, false, 1);
        assertTrue("two steps still owed", lines.isEmpty());
        log.zoomSent(80, 2);
        log.stepDone(150, 5, 50, false, 1);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0), lines.get(0).contains("+3 steps in 2 sends"));
    }

    @Test
    public void aScrollSaysHowLongSaiKeptDrawingAfterTheLastNotch() {
        log.update(7, 1200, 800, 100);          /* before the gesture: background */
        log.update(7, 1200, 800, 900);
        log.begin(1000);
        log.decided("scroll", 2, 40, 1);
        log.wheel(1100);
        log.update(5, 1532, 1083, 1150);
        log.wheel(1200);
        log.update(5, 1532, 1083, 1260);
        log.update(5, 1532, 1083, 1450);
        log.update(9, 300, 200, 1455);
        log.frame(1460, 1466);
        log.glass(1460, 1490);
        log.end(1250, false);
        log.tick(1600);
        assertTrue("SAI still drawing", lines.isEmpty());
        log.tick(1455 + PinchLog.TAIL_QUIET_MS);
        assertEquals(1, lines.size());
        String l = lines.get(0);
        assertTrue(l, l.contains("2 notches (8/s), 2.0 updates a notch"));
        assertTrue(l, l.contains("SAI's last picture 255 ms after the last notch"));
        assertTrue(l, l.contains("that picture in a frame 11 ms later, on the glass 35 ms later"));
        assertTrue(l, l.contains("window updates 4 (1532x1083 x3, 300x200 x1), 1/s before the gesture"));
        assertTrue(l, l.contains("decided by spread 2, travel 40, arc 1 px"));
        assertTrue(l, l.contains("gesture 1,"));
    }

    @Test
    public void palmsPenAndLateTicksAreTold() {
        log.palm(500);
        log.pen(900);
        log.begin(1000);
        log.decided("zoom");
        log.tickLate(3);
        log.tickLate(30);
        log.pen(1010);
        log.zoomWanted(1020, 1);
        log.zoomSent(1020, 1);
        log.end(1100, false);
        log.stepDone(1150, 5, 50, false, 1);
        String l = lines.get(0);
        assertTrue(l, l.contains("ticks 30 ms (max 30) late"));
        assertTrue(l, l.contains("palms dropped: 1 in the 5 s before, 0 during"));
        assertTrue(l, l.contains("pen seen during the gesture"));
    }

    @Test
    public void spreadIsMedianAndMax() {
        assertEquals("-", PinchLog.spread(new ArrayList<>()));
        assertEquals("20 ms (max 90)", PinchLog.spread(Arrays.asList(90L, 10L, 20L)));
        assertEquals("1.5 ms (max 3.0)", PinchLog.spreadTenths(Arrays.asList(3000L, 1500L, 200L)));
    }

    @Test
    public void theFileKeepsTheNewestLines() {
        List<String> l = new ArrayList<>(Arrays.asList("a", "b", "c"));
        assertEquals(Arrays.asList("b", "c", "d"), PinchLog.appended(l, "d", 3));
        assertEquals(Arrays.asList("a", "b", "c", "d"), PinchLog.appended(l, "d", 5));
    }

    @Test
    public void oneUiFromSamsungsNumber() {
        assertEquals("6.1", PinchLogs.oneUiOf(150100));
        assertEquals("8.0", PinchLogs.oneUiOf(170000));
        assertNull(PinchLogs.oneUiOf(0));
    }

    @Test
    public void theCanvasIsToldApartFromThePanels() {
        /* the old way: two steps are two messages, and SAI draws its canvas twice */
        log.update(1, 2000, 1200, 500, 40);           /* SAI has drawn it 40 times before */
        log.begin(1000);
        log.decided("zoom");
        log.way(ZoomSignal.words(false, false));
        log.zoomWanted(1000, 2);
        log.zoomSent(1000, 2);
        log.update(1, 2000, 1200, 1010, 40);          /* scroll bars */
        log.update(1, 2000, 1200, 1060, 41);          /* the first step alone */
        log.update(1, 2000, 1200, 1115, 42);          /* both */
        log.update(1, 2000, 1200, 1120, 42);          /* the zoom slider */
        log.zoomWanted(1130, 1);
        log.stepDone(1170, 10, 120, false, 4);
        log.zoomSent(1170, 1);
        log.end(1180, false);
        log.update(1, 2000, 1200, 1230, 43);
        log.stepDone(1280, 60, 60, false, 1);
        assertEquals("without the count nothing is waited for", 1, lines.size());
        String l = lines.get(0);
        assertTrue(l, l.contains("; canvas after 115 ms (max 115), drawn 1.5 times a send, the last 100 ms after the last finger step"));
        assertTrue(l, l.contains("; old way: a message for each step, then quiet"));
    }

    @Test
    public void aCountedStepsLineStillWaitsForThePanels() {
        /* THE TRAP: else the new way would seem to cost SAI less than it does */
        log.update(1, 2000, 1200, 500, 5);
        log.begin(1000);
        log.decided("zoom");
        log.way(ZoomSignal.words(true, true));
        log.zoomWanted(1000, 3);
        log.zoomSent(1000, 3);
        log.end(1010, false);
        log.update(1, 2000, 1200, 1062, 6);
        log.stepDone(1062, 62, 62, false, 1, true);
        assertTrue("SAI's panels are to come", lines.isEmpty());
        log.update(1, 2000, 1200, 1080, 6);
        log.tick(1100);
        assertTrue(lines.isEmpty());
        log.tick(1080 + ZoomPacer.QUIET_MS);
        assertEquals(1, lines.size());
        String l = lines.get(0);
        assertTrue(l, l.startsWith("zoom 0.0 s: +3 steps in 1 send; SAI drew a step in 62 ms (max 62), began after 62 ms (max 62), next step free after 62 ms (max 62), 0 timeouts"));
        assertTrue(l, l.contains("; canvas after 62 ms (max 62), drawn 1.0 times a send, the last 62 ms after the last finger step"));
        assertTrue(l, l.contains("; window updates 2 (2000x1200 x2)"));
        assertTrue(l, l.contains("; new way: one message, SAI says when it has drawn"));
        assertFalse(l, l.contains("written early"));
    }

    @Test
    public void aCountedStepsLineDoesNotWaitForeverOrLookCutShort() {
        /* a selection's dashes: SAI draws on and on */
        log.begin(1000);
        log.decided("zoom");
        log.zoomWanted(1000, 1);
        log.zoomSent(1000, 1);
        log.end(1010, false);
        log.stepDone(1060, 60, 60, false, 1, true);
        long t = 1060;
        for (; t < 1060 + PinchLog.TAIL_QUIET_MS; t += 20) {
            log.update(1, 2000, 1200, t, 9);
            log.tick(t);
            assertTrue(lines.isEmpty());
        }
        log.update(1, 2000, 1200, t, 9);
        log.tick(t);
        assertEquals(1, lines.size());
        /* and the next pinch right after it: all was drawn, nothing is missing */
        log.begin(2000);
        log.decided("zoom");
        log.zoomWanted(2000, 1);
        log.zoomSent(2000, 1);
        log.end(2010, false);
        log.stepDone(2060, 60, 60, false, 1, true);
        log.begin(2070);
        assertEquals(2, lines.size());
        assertFalse(lines.get(1), lines.get(1).contains("written early"));
    }

    @Test
    public void picturesOfTheCanvasBeforeAPinchOrFromAnotherSaiDoNotCount() {
        log.update(1, 2000, 1200, 100, 900);
        log.begin(1000);
        log.decided("zoom");
        log.update(1, 2000, 1200, 1005, 901);         /* ink that was still under way */
        log.zoomWanted(1010, 1);
        log.zoomSent(1010, 1);
        log.update(1, 2000, 1200, 1020, 3);           /* SAI was started again: it counts from 0 */
        log.update(1, 2000, 1200, 1070, 4);
        log.end(1080, false);
        log.stepDone(1110, 10, 60, false, 2);
        assertTrue(lines.get(0), lines.get(0).contains("; canvas after 60 ms (max 60), drawn 1.0 times a send"));
        /* and where nobody counts, not a word about it */
        log.begin(3000);
        log.decided("zoom");
        log.zoomWanted(3000, 1);
        log.zoomSent(3000, 1);
        log.update(1, 2000, 1200, 3060, ZoomPacer.UNKNOWN);
        log.end(3070, false);
        log.stepDone(3100, 60, 60, false, 1);
        assertFalse(lines.get(1), lines.get(1).contains("canvas"));
    }
}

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
}

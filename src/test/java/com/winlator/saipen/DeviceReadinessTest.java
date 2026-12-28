package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import com.winlator.saipen.DeviceReadiness.Check;
import com.winlator.saipen.DeviceReadiness.Kind;
import com.winlator.saipen.DeviceReadiness.Level;

import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class DeviceReadinessTest {
    private static DeviceReadiness.Input fine() {
        DeviceReadiness.Input in = new DeviceReadiness.Input();
        in.availMb = 4000;
        in.totalMb = 8000;
        in.thermal = 0;
        in.freeDiskMb = 50_000;
        in.sharpness = 1200;
        in.pastMs = 30;
        in.winTab = WinTabCheck.State.OPEN;
        in.saiDay = 20261216;
        return in;
    }

    private static Level level(DeviceReadiness.Input in, Kind kind) {
        for (Check c : DeviceReadiness.checks(in)) if (c.kind == kind) return c.level;
        throw new AssertionError(kind);
    }

    private static CoresCompare.Result result(int sessions, int ms) {
        CoresCompare.Result r = new CoresCompare.Result();
        r.sessions = sessions;
        for (int i = 0; i < CoresCompare.MIN_STROKES; i++) r.toScreen.add(ms);
        return r;
    }

    @Test
    public void aReadyDeviceIsAllGreen() {
        List<Check> c = DeviceReadiness.checks(fine());
        assertEquals("[VERSION OK, WINTAB OK, MEMORY OK, BATTERY OK, BACKGROUND OK, TEMPERATURE OK, STORAGE OK, SHARPNESS OK, PAST OK]", c.toString());
        assertEquals(Level.OK, DeviceReadiness.overall(c));
        assertEquals(0, DeviceReadiness.toImprove(c));
    }

    @Test
    public void aSaiFromBefore2026IsRed() {
        DeviceReadiness.Input in = fine();
        in.saiDay = 20200512;
        List<Check> c = DeviceReadiness.checks(in);
        assertEquals(Level.LAG, level(in, Kind.VERSION));
        assertEquals(Level.LAG, DeviceReadiness.overall(c));
        assertEquals("the card's own title", true, DeviceReadiness.saiTooOld(c));
        in = fine();
        in.winTab = WinTabCheck.State.NOT_OPEN;
        assertEquals("red for another reason", false, DeviceReadiness.saiTooOld(DeviceReadiness.checks(in)));
    }

    @Test
    public void aNewSaiNobodyTriedYetIsNoAlarm() {
        DeviceReadiness.Input in = fine();
        in.saiDay = 20270115;
        assertEquals(Level.BETTER, level(in, Kind.VERSION));
        assertEquals(false, DeviceReadiness.saiTooOld(DeviceReadiness.checks(in)));
        in.saiDay = 0;
        assertEquals("the file doesn't say: no warning", Level.UNKNOWN, level(in, Kind.VERSION));
        assertEquals(Level.OK, DeviceReadiness.overall(DeviceReadiness.checks(in)));
    }

    @Test
    public void saiWithoutWinTabIsRedButNoLag() {
        DeviceReadiness.Input in = fine();
        in.winTab = WinTabCheck.State.NOT_OPEN;
        List<Check> c = DeviceReadiness.checks(in);
        assertEquals(Level.LAG, level(in, Kind.WINTAB));
        assertEquals(Level.LAG, DeviceReadiness.overall(c));
        assertEquals(1, DeviceReadiness.toImprove(c));
        assertEquals("the card's own title", true, DeviceReadiness.winTabOff(c));
        in = fine();
        in.lowMemory = true;
        assertEquals("a real lag keeps its title", false, DeviceReadiness.winTabOff(DeviceReadiness.checks(in)));
    }

    @Test
    public void ver1CompatibleMethodIsRedToo() {
        DeviceReadiness.Input in = fine();
        in.winTab = WinTabCheck.State.VER1;
        assertEquals(Level.LAG, level(in, Kind.WINTAB));
        assertEquals(true, DeviceReadiness.winTabOff(DeviceReadiness.checks(in)));
    }

    @Test
    public void winTabNotKnownYetIsNoWarning() {
        DeviceReadiness.Input in = fine();
        in.winTab = WinTabCheck.State.UNKNOWN;
        List<Check> c = DeviceReadiness.checks(in);
        assertEquals(Level.UNKNOWN, level(in, Kind.WINTAB));
        assertEquals(Level.OK, DeviceReadiness.overall(c));
        assertEquals(0, DeviceReadiness.toImprove(c));
    }

    @Test
    public void background() {
        DeviceReadiness.Input in = fine();
        assertEquals(Level.OK, level(in, Kind.BACKGROUND));
        in.backgroundRestricted = true;
        assertEquals("Android may end SAI when you switch apps", Level.BETTER, level(in, Kind.BACKGROUND));
        assertEquals(1, DeviceReadiness.toImprove(DeviceReadiness.checks(in)));
    }

    @Test
    public void memory() {
        DeviceReadiness.Input in = fine();
        in.availMb = 1100;                         /* an idle 4 GB tablet (Tab S6 Lite) */
        assertEquals(Level.OK, level(in, Kind.MEMORY));
        in.availMb = 600;
        assertEquals(Level.BETTER, level(in, Kind.MEMORY));
        in.availMb = 300;
        assertEquals(Level.LAG, level(in, Kind.MEMORY));
        in.availMb = 3000;
        in.lowMemory = true;
        assertEquals("Android says so", Level.LAG, level(in, Kind.MEMORY));
        in = fine();
        in.availMb = -1;
        assertEquals(Level.UNKNOWN, level(in, Kind.MEMORY));
    }

    @Test
    public void batteryHeatAndStorage() {
        DeviceReadiness.Input in = fine();
        in.powerSave = true;
        in.thermal = DeviceReadiness.THERMAL_MODERATE;
        in.freeDiskMb = 2000;
        assertEquals(Level.BETTER, level(in, Kind.BATTERY));
        assertEquals(Level.BETTER, level(in, Kind.TEMPERATURE));
        assertEquals(Level.BETTER, level(in, Kind.STORAGE));
        in.thermal = DeviceReadiness.THERMAL_SEVERE;
        in.freeDiskMb = 500;
        assertEquals(Level.LAG, level(in, Kind.TEMPERATURE));
        assertEquals(Level.LAG, level(in, Kind.STORAGE));
        in.thermal = 1;                             /* light warmth is fine */
        assertEquals(Level.OK, level(in, Kind.TEMPERATURE));
        in.thermal = -1;
        assertEquals(Level.UNKNOWN, level(in, Kind.TEMPERATURE));
    }

    @Test
    public void pastSessions() {
        DeviceReadiness.Input in = fine();
        in.pastMs = DeviceReadiness.PAST_OK_MS;
        assertEquals(Level.OK, level(in, Kind.PAST));
        in.pastMs = DeviceReadiness.PAST_OK_MS + 1;
        assertEquals(Level.BETTER, level(in, Kind.PAST));
        in.pastMs = DeviceReadiness.PAST_BETTER_MS + 1;
        assertEquals(Level.LAG, level(in, Kind.PAST));
        in.pastMs = -1;
        assertEquals("a new install", Level.UNKNOWN, level(in, Kind.PAST));
    }

    @Test
    public void sharpnessIsAdvisedOnlyFromThisDevicesLogs() {
        DeviceReadiness.Input in = fine();
        in.totalMb = 3400;                          /* the old guess: 4 GB at 1200 lags */
        assertEquals("no logs: no advice", Level.OK, level(in, Kind.SHARPNESS));

        Map<Integer, CoresCompare.Result> by = new TreeMap<>();
        by.put(1200, result(3, 40));
        by.put(900, result(3, 30));                 /* clearly faster */
        in.bySharpness = by;
        Check c = DeviceReadiness.sharpness(in);
        assertEquals(Level.BETTER, c.level);
        assertEquals(900, c.fasterSharpness);
        assertEquals(30, c.fasterMs);
        assertEquals(40, c.currentMs);

        by.put(900, result(3, 37));                 /* within 15 %: not worth it */
        assertEquals(Level.OK, DeviceReadiness.sharpness(in).level);

        by.put(900, result(1, 20));                 /* one session only: not enough */
        assertEquals(Level.OK, DeviceReadiness.sharpness(in).level);

        by.put(900, result(3, 30));
        by.put(1200, result(1, 40));                /* the current one with too few sessions */
        assertEquals(Level.OK, DeviceReadiness.sharpness(in).level);
    }

    @Test
    public void theSummaryIsTheWorstLevel() {
        DeviceReadiness.Input in = fine();
        in.powerSave = true;
        List<Check> c = DeviceReadiness.checks(in);
        assertEquals(Level.BETTER, DeviceReadiness.overall(c));
        assertEquals(1, DeviceReadiness.toImprove(c));
        in.availMb = 300;
        c = DeviceReadiness.checks(in);
        assertEquals(Level.LAG, DeviceReadiness.overall(c));
        assertEquals(2, DeviceReadiness.toImprove(c));
        in = fine();
        in.pastMs = -1;
        assertEquals("unknown counts as fine", Level.OK, DeviceReadiness.overall(DeviceReadiness.checks(in)));
    }
}

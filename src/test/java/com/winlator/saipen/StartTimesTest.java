package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class StartTimesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static String log(String version, String lifted) {
        return "SAI Pen " + version + " speed log, 2026-11-23 13-23-10\nSAI's screen 2000x1200, display 60 Hz\n"
            + "   6.7s  SAI's window is up\n" + (lifted == null ? "" : "  " + lifted + "s  start-up cover lifted\n");
    }

    @Test
    public void eachVersionHasItsOwnAverage() throws Exception {
        File dir = tmp.newFolder(), logs = tmp.newFolder();
        Files.write(new File(logs, "speed 2026-12-01 10-00-00 a.txt").toPath(), log("0.7.4", "24.0").getBytes(StandardCharsets.UTF_8));
        Files.write(new File(logs, "speed 2026-12-02 10-00-00 a.txt").toPath(), log("0.7.4", "25.0").getBytes(StandardCharsets.UTF_8));
        StartTimes.add(dir, "0.7.5", 19_000, 9_000, false, false, false);
        StartTimes.add(dir, "0.7.5", 10_000, 6_000, false, false, false);
        StartTimes.add(dir, "0.7.5", 11_000, 6_400, false, false, false);
        assertEquals(Arrays.asList(
            "0.7.4: 24.5 s on average (24.0 to 25.0 s, 2 starts) (from the speed logs)",
            "0.7.5: 10.5 s on average (10.0 to 11.0 s, 2 starts), SAI's window after 6.2 s; the first start of this version 19.0 s (1 start)"),
            StartTimes.report(dir, logs));
    }

    @Test
    public void firstAndOldWayStartsStayOutOfTheAverage() throws Exception {
        File dir = tmp.newFolder();
        StartTimes.add(dir, "0.7.5", 20_000, -1, true, false, false);
        assertEquals(Collections.singletonList("0.7.5: no usual start yet; a SAI's first start 20.0 s (1 start)"),
            StartTimes.report(dir, new File(dir, "none")));
        StartTimes.add(dir, "0.7.5", 10_000, -1, false, false, false);
        StartTimes.add(dir, "0.7.5", 24_000, -1, true, true, false);
        assertEquals(Collections.singletonList(
            "0.7.5: 10.0 s (1 start); a SAI's first start 20.0 s (1 start); the old way 24.0 s (1 start)"),
            StartTimes.report(dir, new File(dir, "none")));
    }

    @Test
    public void aVersionWithItsOwnTimesIsNotCountedTwice() {
        assertEquals(Collections.singletonList("0.7.5: 10.0 s (1 start)"),
            StartTimes.report(Collections.singletonList("0.7.5 10000 -1 usual"), Collections.singletonList(log("0.7.5", "10.0"))));
    }

    @Test
    public void logsWithoutAStartAndBrokenLinesSayNothing() {
        assertTrue(StartTimes.report(Arrays.asList("rubbish", "0.7.5 x 1 usual"),
            Arrays.asList(log("0.7.4", null), "", "something else")).isEmpty());
    }

    @Test
    public void theFileStaysSmallAndKeepsTheNewest() throws Exception {
        File dir = tmp.newFolder();
        for (int i = 0; i < StartTimes.PER_VERSION + 5; i++) StartTimes.add(dir, "a", i < 5 ? 90_000 : 10_000, -1, false, false, false);
        List<String> r = StartTimes.report(dir, new File(dir, "none"));
        assertEquals(Collections.singletonList("a: 10.0 s on average (10.0 to 10.0 s, " + StartTimes.PER_VERSION + " starts)"), r);
        for (int v = 1; v <= StartTimes.VERSIONS; v++) StartTimes.add(dir, "v" + v, 9_000, -1, false, false, false);
        r = StartTimes.report(dir, new File(dir, "none"));
        assertEquals(StartTimes.VERSIONS, r.size());
        assertTrue("the oldest version went", r.get(0).startsWith("v1:"));
    }

    @Test
    public void theNextStartTakesAsLongAsThisVersionsNewestOnes() throws Exception {
        File dir = tmp.newFolder();
        assertEquals("nothing to go by", 0, StartTimes.expected(dir, "0.7.5", false, false, false));
        StartTimes.add(dir, "0.7.4", 26_000, -1, false, false, false);
        StartTimes.add(dir, "0.7.4", 24_000, -1, false, false, false);
        assertEquals("an update's first start goes by the last update's", 26_000, StartTimes.expected(dir, "0.7.5", false, false, false));
        StartTimes.add(dir, "0.7.5", 9_500, -1, false, false, false);
        assertEquals("this version's first start does not count", 24_000, StartTimes.expected(dir, "0.7.5", false, false, false));
        StartTimes.add(dir, "0.7.5", 8_000, -1, false, false, false);
        assertEquals(8_000, StartTimes.expected(dir, "0.7.5", false, false, false));
        for (int i = 0; i < StartTimes.EXPECT_FROM; i++) StartTimes.add(dir, "0.7.5", 7_000, -1, false, false, false);
        assertEquals("only the newest", 7_000, StartTimes.expected(dir, "0.7.5", false, false, false));
    }

    @Test
    public void theFirstStartOfAVersionThatFollowsUntimedUpdates() throws Exception {
        File dir = tmp.newFolder();
        Files.write(new File(dir, StartTimes.FILE).toPath(), "0.7.4 8000 -1 usual\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(8_000, StartTimes.expected(dir, "0.7.5", false, false, false));
        StartTimes.add(dir, "0.7.5", 24_000, -1, false, true, false);
        StartTimes.add(dir, "0.7.5", 9_500, -1, false, false, false);
        assertEquals("one the old way came before: still the first that fills the cache", 8_000, StartTimes.expected(dir, "0.7.5", false, false, false));
    }

    @Test
    public void aFirstStartAndTheOldWayGoByTheirOwnTimes() throws Exception {
        File dir = tmp.newFolder();
        StartTimes.add(dir, "0.7.5", 9_500, -1, false, false, false);
        StartTimes.add(dir, "0.7.5", 8_000, -1, false, false, false);
        assertEquals(0, StartTimes.expected(dir, "0.7.5", true, false, false));
        assertEquals(0, StartTimes.expected(dir, "0.7.5", false, true, false));
        StartTimes.add(dir, "0.7.5", 20_000, -1, true, false, false);
        StartTimes.add(dir, "0.7.5", 24_000, -1, false, true, false);
        assertEquals(20_000, StartTimes.expected(dir, "0.7.5", true, false, false));
        assertEquals(24_000, StartTimes.expected(dir, "0.7.5", true, true, false));
        assertEquals(8_000, StartTimes.expected(dir, "0.7.5", false, false, false));
    }

    @Test
    public void theFirstStartAfterARestartIsAKindOfItsOwn() throws Exception {
        File dir = tmp.newFolder();
        StartTimes.add(dir, "a", 10_000, -1, false, false, false);
        StartTimes.add(dir, "a", 9_000, -1, false, false, false);
        assertEquals("none timed yet", 9_000, StartTimes.expected(dir, "a", false, false, true));
        StartTimes.add(dir, "a", 27_000, -1, false, false, true);
        assertEquals(27_000, StartTimes.expected(dir, "a", false, false, true));
        assertEquals("the usual ones keep theirs", 9_000, StartTimes.expected(dir, "a", false, false, false));
        assertEquals(Collections.singletonList("a: 9.0 s (1 start); the first start of this version 10.0 s (1 start)"
            + "; the first start after the device was restarted 27.0 s (1 start)"), StartTimes.report(dir, new File(dir, "none")));
    }
}

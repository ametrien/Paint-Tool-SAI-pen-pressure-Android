package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class BusiestThreadTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File proc;
    private BusiestThread b;
    private final long[] ticks = new long[10];
    private int second;

    @Before
    public void sai() throws IOException {
        proc = tmp.newFolder("proc");
        write("1/comm", "init\n");
        write("4242/comm", "sai2.exe\n");
        b = new BusiestThread(proc, "sai2.exe", 100);
    }

    private void write(String path, String text) throws IOException {
        File f = new File(proc, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    /** One second in which SAI's threads 4242, 4243... used so many percent of a core each. */
    private void second(char state, int... percent) throws IOException {
        for (int i = 0; i < percent.length; i++) {
            ticks[i] += percent[i];
            write("4242/task/" + (4242 + i) + "/stat", (4242 + i) + " (sai2.exe) " + state + " 1 1 1 0 -1 0 0 0 0 0 "
                + (ticks[i] - ticks[i] / 5) + " " + ticks[i] / 5 + " 0 0 20 0 30 0\n");
        }
        b.tick(++second * 1000L);
    }

    @Test
    public void theThreadThatGoesRoundAndSinceWhen() throws IOException {
        for (int i = 0; i < 5; i++) second('S', 40, 10, 5);
        assertNull(b.full());
        for (int i = 0; i < 30; i++) second('S', 5, 100, 3);
        BusiestThread.Full f = b.full();
        assertEquals(4243, f.tid);
        assertEquals(5000, f.since);
        assertEquals(100, f.percent);
    }

    @Test
    public void aMomentOfLessDoesNotStartItAgain() throws IOException {
        /* it gives way for a moment to another thread on its core */
        second('S', 0, 0);
        for (int i = 0; i < 30; i++) second('S', i == 12 ? 85 : 99, i == 20 ? 100 : 2);
        BusiestThread.Full f = b.full();
        assertEquals("not the one that was busiest for a second", 4242, f.tid);
        assertEquals(1000, f.since);
        assertEquals(98, f.percent);
    }

    @Test
    public void aRestEndsIt() throws IOException {
        second('S', 0);
        for (int i = 0; i < 20; i++) second('S', 100);
        second('S', 60);
        assertNull(b.full());
        for (int i = 0; i < 10; i++) second('S', 100);
        assertEquals("since the rest", 22_000, b.full().since);
    }

    @Test
    public void muchWorkIsNotAFullCore() throws IOException {
        /* 88% of a core all the time: SAI draws hard, but it rests in between */
        second('S', 0);
        for (int i = 0; i < 60; i++) second('S', 88);
        assertNull(b.full());
    }

    @Test
    public void ofTwoFullThreadsTheOneThatIsSoLonger() throws IOException {
        second('S', 0, 0);
        for (int i = 0; i < 10; i++) second('S', 100, 10);
        for (int i = 0; i < 10; i++) second('S', 97, 100);
        assertEquals(4242, b.full().tid);
        for (int i = 0; i < 2; i++) second('S', 0, 100);
        assertEquals(4243, b.full().tid);
        assertEquals(11_000, b.full().since);
    }

    @Test
    public void saiStoppedAsAWhole() throws IOException {
        second('S', 0);
        assertFalse(b.stopped());
        second('R', 100);
        assertFalse(b.stopped());
        second('T', 0);
        assertTrue(b.stopped());
        second('S', 50);
        assertFalse(b.stopped());
    }

    @Test
    public void noSaiAndASaiThatEnds() throws IOException {
        assertNull(new BusiestThread(tmp.newFolder("empty"), "sai2.exe", 100).full());
        second('S', 0);
        for (int i = 0; i < 3; i++) second('S', 100);
        assertEquals(4242, b.full().tid);
        new File(proc, "4242").renameTo(tmp.newFile("gone-" + second).getParentFile().toPath().resolve("ended").toFile());
        b.tick(++second * 1000L);
        assertNull("its thread is not full any more", b.full());
        assertFalse(b.stopped());
    }

    @Test
    public void theTestsLowerLimit() throws IOException {
        b = new BusiestThread(proc, "sai2.exe", 100, 20);
        second('S', 0);
        for (int i = 0; i < 5; i++) second('S', 25);
        assertEquals(25, b.full().percent);
        second('S', 10);
        assertNull(b.full());
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FreezeLogTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private File dir;
    private FreezeLog log;

    @Before
    public void folder() throws IOException {
        dir = tmp.newFolder("files");
        /* a "second" between the looks is 5 ms here */
        log = new FreezeLog(dir, (tid, brief) -> brief ? Collections.singletonList("thread " + tid + ": 99%")
            : Arrays.asList("thread " + tid + ": 99% of a core", "SAI's other threads: 2%"), () -> "pen: tablet open", 5);
    }

    @After
    public void end() {
        log.stop();
    }

    private String newest() {
        List<String> l = FreezeLog.entries(dir);
        return l.isEmpty() ? "" : l.get(0);
    }

    private void until(String words) throws InterruptedException {
        for (int i = 0; i < 400 && !newest().contains(words); i++) Thread.sleep(5);
        assertTrue("\"" + words + "\" in " + newest(), newest().contains(words));
    }

    @Test
    public void aFreezeAndTheLooksAfterIt() throws InterruptedException {
        log.begun(14106, "2026-12-22 20:49:12, Pen 0.7.3 (103): one SAI thread went round without an end", "SAI does not answer", "");
        until("60 s later");
        assertEquals("2026-12-22 20:49:12, Pen 0.7.3 (103): one SAI thread went round without an end\n"
            + "  SAI does not answer\n"
            + "  thread 14106: 99% of a core\n"
            + "  SAI's other threads: 2%\n"
            + "  pen: tablet open\n"
            + "  10 s later: thread 14106: 99%; pen: tablet open\n"
            + "  60 s later: thread 14106: 99%; pen: tablet open", newest());
        assertFalse("nothing half written is left", new File(dir, FreezeLog.FILE + ".part").exists());
    }

    @Test
    public void whatIsKnownAtOnceIsKeptEvenIfPenIsSwipedAway() throws InterruptedException {
        /* the looks take a second; nothing may wait for them */
        log = new FreezeLog(dir, (tid, brief) -> {
            try { Thread.sleep(60_000); } catch (InterruptedException e) { return Collections.emptyList(); }
            return Collections.emptyList();
        }, () -> "", 5);
        log.begun(1, "headline", "SAI does not answer");
        until("SAI does not answer");
    }

    @Test
    public void whereItIsIsAskedAtOnceNotOnlyWhenSaiIsClosed() throws InterruptedException {
        /* Pen swiped away: the looks never come to an end, the place is there all the same */
        log = new FreezeLog(dir, (tid, brief) -> {
            try { Thread.sleep(60_000); } catch (InterruptedException e) { return Collections.emptyList(); }
            return Collections.emptyList();
        }, () -> "", 5);
        log.begun(1, "headline", () -> Collections.singletonList("in its code: it was at sai2.exe"), "SAI does not answer");
        until("it was at sai2.exe");
        assertEquals("headline\n  SAI does not answer\n  in its code: it was at sai2.exe", newest());
    }

    @Test
    public void withThePlaceTheLooksComeToo() throws InterruptedException {
        log.begun(7, "headline", () -> Collections.singletonList("in its code: a"));
        until("60 s later");
        assertTrue(newest(), newest().startsWith("headline\n  in its code: a\n  thread 7: 99% of a core\n"));
        /* no answer to the question, or an error in it: the looks all the same */
        log.begun(8, "second", () -> { throw new IllegalStateException("made up"); });
        until("60 s later: thread 8");
        assertTrue(newest(), newest().startsWith("second\n  thread 8: 99% of a core\n"));
    }

    @Test
    public void aSaiThatWentOnIsNotStoppedToAsk() throws InterruptedException {
        /* the question stops its threads: not once the freeze is over */
        java.util.concurrent.CountDownLatch over = new java.util.concurrent.CountDownLatch(1);
        int[] asked = {0};
        log = new FreezeLog(dir, (tid, brief) -> {
            try { over.await(); } catch (InterruptedException e) { return Collections.emptyList(); }
            return Collections.singletonList("look");
        }, () -> "", 5);
        log.begun(1, "first");              /* its look keeps the thread busy */
        log.begun(2, "second", () -> { asked[0]++; return Collections.singletonList("in its code: a"); });
        log.over(" after 31 s");
        over.countDown();
        Thread.sleep(200);
        assertEquals(0, asked[0]);
    }

    @Test
    public void twoQuestionsDoNotTakeEachOthersAnswer() throws Exception {
        File answer = new File(dir, "saipen_stuck.txt");
        java.util.concurrent.atomic.AtomicInteger open = new java.util.concurrent.atomic.AtomicInteger(), most = new java.util.concurrent.atomic.AtomicInteger();
        Runnable ask = () -> {
            most.accumulateAndGet(open.incrementAndGet(), Math::max);
            try {
                Thread.sleep(60);
                open.decrementAndGet();
                Files.write(answer.toPath(), "a place\n".getBytes(StandardCharsets.UTF_8));
            }
            catch (IOException | InterruptedException e) {
                throw new AssertionError(e);
            }
        };
        List<List<String>> got = Collections.synchronizedList(new java.util.ArrayList<>());
        Thread a = new Thread(() -> got.add(FreezeLog.where(answer, ask, 1000))), b = new Thread(() -> got.add(FreezeLog.where(answer, ask, 1000)));
        a.start();
        b.start();
        a.join();
        b.join();
        assertEquals(1, most.get());
        assertEquals("[[in its code: a place], [in its code: a place]]", got.toString());
    }

    @Test
    public void saiGoesOn() throws InterruptedException {
        log.begun(1, "first");
        until("99% of a core");
        log.over(" after 45 s, SAI goes on");
        assertTrue(newest(), newest().endsWith("\n  over by itself after 45 s, SAI goes on"));
        String was = newest();
        Thread.sleep(400);
        assertEquals("no look any more", was, newest());
        log.over(" again");
        assertEquals("nothing without a freeze", was, newest());
    }

    @Test
    public void closedByHand() throws InterruptedException {
        log.begun(1, "first");
        until("99% of a core");
        log.closing("not this headline", () -> Arrays.asList("in its code: a", "in its code: b"), "closed by hand at 20:50:46");
        assertTrue(newest(), newest().startsWith("first\n"));
        assertTrue(newest(), newest().endsWith("\n  closed by hand at 20:50:46\n  in its code: a\n  in its code: b"));
        assertEquals(1, FreezeLog.entries(dir).size());
    }

    @Test
    public void closedByHandWithNoFreezeNoticed() {
        /* every thread waits for another one: none is busy, so nobody noticed */
        log.closing("no freeze noticed before", () -> Collections.singletonList("in its code: a"), "closed at 20:50:46", "its last seconds: 3 2");
        assertEquals("no freeze noticed before\n  thread -1: 99% of a core\n  SAI's other threads: 2%\n"
            + "  pen: tablet open\n  closed at 20:50:46\n  its last seconds: 3 2\n  in its code: a", newest());
    }

    @Test
    public void theNewestTenAreKeptAndRealFreezesLongest() throws InterruptedException {
        for (int i = 1; i <= 12; i++) {
            log.begun(i, "freeze " + i);
            until("thread " + i + ": 99% of a core");
            /* 3 and 5 were only long saves */
            if (i == 3 || i == 5) log.over(" after 45 s");
        }
        StringBuilder kept = new StringBuilder();
        for (String e : FreezeLog.entries(dir)) kept.append(e.split("\n")[0].substring(7)).append(' ');
        assertEquals("12 11 10 9 8 7 6 4 2 1 ", kept.toString());
        log.begun(13, "freeze 13");
        until("thread 13: 99% of a core");
        List<String> l = FreezeLog.entries(dir);
        assertEquals(FreezeLog.MAX, l.size());
        assertTrue("then the oldest one goes", l.get(9).startsWith("freeze 2\n"));
    }

    @Test
    public void theOnesOfEarlierStartsStay() throws InterruptedException {
        log.begun(1, "yesterday");
        until("99% of a core");
        log.stop();
        log = new FreezeLog(dir, (tid, brief) -> Collections.singletonList("look"), () -> "pen", 5);
        assertEquals(1, FreezeLog.entries(dir).size());
        log.begun(2, "today");
        until("look");
        assertEquals(2, FreezeLog.entries(dir).size());
        assertTrue(FreezeLog.entries(dir).get(1).startsWith("yesterday\n"));
    }

    /** Pen up to 0.7.5 noted places in SAI's program; an update must not go on showing them. */
    @Test
    public void placesInSaiThatAnOlderPenNotedAreDropped() throws Exception {
        String old = CrashLog.entry("an old freeze", "in its code: it was at sai2.exe+0x1a2B3c (3 of 5 looks), ntdll.dll+0xe6f4 (2)",
                "in its code: called from SAI2.EXE+0x10, sai2.exe+0x20");
        File file = new File(dir, FreezeLog.FILE);
        Files.write(file.toPath(), CrashLog.join(Collections.singletonList(old)).getBytes(StandardCharsets.UTF_8));
        String shown = FreezeLog.entries(dir).get(0);
        assertTrue(shown, shown.contains("it was at sai2.exe (3 of 5 looks), ntdll.dll+0xe6f4 (2)"));
        assertTrue(shown, shown.contains("called from SAI2.EXE, sai2.exe"));
        log.begun(1, "today");
        until("99% of a core");
        String kept = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        assertTrue(kept, kept.contains("an old freeze"));
        assertFalse("the file itself is cleaned too", kept.toLowerCase().contains(".exe+0x"));
    }

    @Test
    public void anErrorInALookDoesNotEndTheRecord() throws InterruptedException {
        int[] n = {0};
        log = new FreezeLog(dir, (tid, brief) -> {
            if (n[0]++ == 0) throw new IllegalStateException("made up");
            return Collections.singletonList("look " + n[0]);
        }, () -> "pen", 5);
        log.begun(1, "headline", "what is known");
        until("60 s later: look 3; pen");
        assertTrue(newest(), newest().contains("what is known"));
    }

    @Test
    public void nothingAtAllUntilSaiStops() throws InterruptedException {
        /* it must not slow the drawing: no look, no question, no file */
        int[] asked = {0};
        log = new FreezeLog(dir, (tid, brief) -> { asked[0]++; return Collections.emptyList(); }, () -> { asked[0]++; return ""; }, 1);
        log.over("nothing began");
        Thread.sleep(150);
        assertEquals(0, asked[0]);
        assertTrue(FreezeLog.entries(dir).isEmpty());
        assertEquals(0, dir.list().length);
    }

    @Test
    public void whereInItsCode() throws IOException {
        File answer = new File(dir, "saipen_stuck.txt");
        Files.write(answer.toPath(), "an old answer\n".getBytes(StandardCharsets.UTF_8));
        List<String> l = FreezeLog.where(answer, () -> {
            assertFalse("an old one is not taken for the new one", answer.exists());
            try {
                Files.write(answer.toPath(), "SAI's window answers\n\nit was at sai2.exe (20 of 20 looks)\n".getBytes(StandardCharsets.UTF_8));
            }
            catch (IOException e) {
                throw new AssertionError(e);
            }
        }, 1000);
        assertEquals("[in its code: SAI's window answers, in its code: it was at sai2.exe (20 of 20 looks)]", l.toString());
        assertEquals("[where in its code: no answer from winhandler.exe]", FreezeLog.where(answer, () -> {}, 50).toString());
    }

    @Test
    public void ofAnAnswerOnlyAFewShortPlainLinesAreTaken() throws IOException {
        File answer = new File(dir, "saipen_stuck.txt");
        StringBuilder b = new StringBuilder("\u0007bell \u0416\n");
        for (int i = 0; i < 3 * FreezeLog.WHERE_LINE; i++) b.append('x');
        b.append('\n');
        for (int i = 0; i < 50; i++) b.append("line ").append(i).append('\n');
        List<String> l = FreezeLog.where(answer, () -> {
            try { Files.write(answer.toPath(), b.toString().getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { throw new AssertionError(e); }
        }, 1000);
        assertEquals(FreezeLog.WHERE_LINES, l.size());
        assertEquals("in its code: bell", l.get(0));
        assertEquals("in its code: ".length() + FreezeLog.WHERE_LINE, l.get(1).length());
    }
}

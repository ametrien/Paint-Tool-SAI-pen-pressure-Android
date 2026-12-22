package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class GuardTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private Thread.UncaughtExceptionHandler handlerBefore;
    /** what would have ended the app */
    private final AtomicReference<Throwable> uncaught = new AtomicReference<>();

    @Before
    public void asAfterAStart() {
        Guard.forgetForTests();
        handlerBefore = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> uncaught.set(e));
    }

    @After
    public void handlerBack() {
        Thread.setDefaultUncaughtExceptionHandler(handlerBefore);
        Guard.frameDrawn();
        Guard.forgetForTests();
    }

    private static void waitFor(CountDownLatch l) throws InterruptedException {
        assertTrue("in time", l.await(5, TimeUnit.SECONDS));
    }

    /* ---- threads ---- */

    @Test
    public void aRepeatingTaskGoesOnAfterAnError() throws Exception {
        ScheduledExecutorService t = Guard.timer("test-timer");
        CountDownLatch three = new CountDownLatch(3);
        t.scheduleWithFixedDelay(() -> {
            three.countDown();
            throw new IllegalStateException("every time");
        }, 1, 1, TimeUnit.MILLISECONDS);
        waitFor(three);
        t.shutdownNow();
        assertNull("the app lives", uncaught.get());
    }

    @Test
    public void oneShotTasksOfATimerAreGuardedToo() throws Exception {
        ScheduledExecutorService t = Guard.timer("test-timer");
        File dir = tmp.newFolder();
        Guard.start(dir, "1.0 (1)", null);
        CountDownLatch after = new CountDownLatch(1);
        t.execute(() -> { throw new IllegalStateException("execute"); });
        t.schedule(() -> { throw new NoSuchMethodError("schedule"); }, 1, TimeUnit.MILLISECONDS);
        t.schedule(after::countDown, 20, TimeUnit.MILLISECONDS);
        waitFor(after);
        t.shutdownNow();
        assertNull("the app lives", uncaught.get());
        String all = String.join("\n", Guard.entries(dir));
        assertTrue(all, all.contains("java.lang.IllegalStateException: execute"));
        assertTrue(all, all.contains("java.lang.NoSuchMethodError: schedule"));
    }

    @Test
    public void aWorkerTakesTheNextTaskAndTellsWhoWaited() throws Exception {
        AtomicReference<Throwable> told = new AtomicReference<>();
        ThreadPoolExecutor w = Guard.worker("test-worker", 1, Thread.NORM_PRIORITY, told::set);
        CountDownLatch next = new CountDownLatch(1);
        AtomicReference<String> thread = new AtomicReference<>();
        OutOfMemoryError e = new OutOfMemoryError("a big picture");
        w.execute(() -> {
            thread.set(Thread.currentThread().getName());
            throw e;
        });
        w.execute(next::countDown);
        waitFor(next);
        w.shutdown();
        assertNull("the app lives", uncaught.get());
        assertSame(e, told.get());
        assertEquals("test-worker", thread.get());
    }

    @Test
    public void anErrorInTheOneWhoIsToldIsCaughtToo() throws Exception {
        ThreadPoolExecutor w = Guard.worker("test-worker", 1, Thread.NORM_PRIORITY, x -> { throw new IllegalStateException("again"); });
        CountDownLatch next = new CountDownLatch(1);
        w.execute(() -> { throw new IllegalStateException("first"); });
        w.execute(next::countDown);
        waitFor(next);
        w.shutdown();
        assertNull(uncaught.get());
    }

    @Test
    public void runSaysWhetherItWorked() {
        assertTrue(Guard.run("fine", () -> {}));
        assertFalse(Guard.run("not fine", () -> { throw new IllegalArgumentException(); }));
    }

    /* ---- the note ---- */

    @Test
    public void anErrorIsKeptWithWhereItHappened() throws Exception {
        File dir = tmp.newFolder();
        Guard.start(dir, "1.0 (1)", null);
        Guard.run("the floating keys", () -> { throw new IllegalStateException("no\nview"); });
        List<String> e = Guard.entries(dir);
        assertEquals(1, e.size());
        String[] l = e.get(0).split("\n");
        assertTrue(l[0], l[0].startsWith("20") && l[0].endsWith(": the floating keys, Pen 1.0 (1)"));
        assertTrue(e.get(0), e.get(0).contains("java.lang.IllegalStateException: no view"));
        assertTrue(e.get(0), e.get(0).contains("at com.winlator.saipen.GuardTest"));
        assertTrue(e.get(0), l[1].startsWith("  thread "));
        Guard.forgetForTests();
        assertEquals("the file says the same", e, Guard.entries(dir));
        assertFalse("nothing half written is left", new File(dir, Guard.FILE + ".part").exists());
    }

    @Test
    public void theSameErrorIsOneEntryWithACount() throws Exception {
        File dir = tmp.newFolder();
        AtomicInteger logged = new AtomicInteger();
        Guard.start(dir, "1.0 (1)", (what, x) -> logged.incrementAndGet());
        for (int i = 0; i < 1000; i++) Guard.run("each frame", () -> { throw new IllegalStateException("x"); });
        List<String> e = Guard.entries(dir);
        assertEquals(1, e.size());
        assertTrue(e.get(0), e.get(0).split("\n")[0].contains(": each frame, 1000 times since 20"));
        assertEquals("1, 2, 4 ... 512: not a thousand writes", 10, logged.get());
    }

    @Test
    public void noneIsEverDroppedAndTheNewestAreFirst() throws Exception {
        File dir = tmp.newFolder();
        Guard.start(dir, "1.0 (1)", null);
        for (int i = 1; i <= 200; i++) Guard.run("part " + i, () -> { throw new IllegalStateException(); });
        Guard.run("part 1", () -> { throw new java.io.UncheckedIOException(new java.io.IOException()); });
        for (int start = 0; start < 2; start++) {
            List<String> e = Guard.entries(dir);
            assertEquals(201, e.size());
            assertTrue(e.get(0), e.get(0).contains(": part 1,") && e.get(0).contains("UncheckedIOException"));
            assertTrue(e.get(1), e.get(1).contains(": part 200,"));
            assertTrue("the oldest is still there", e.get(200).contains(": part 1,"));
            Guard.forgetForTests();    /* and after the app starts anew */
        }
    }

    private static void theSamePlace(String what) {
        Guard.run(what, () -> { throw new IllegalStateException("in the same line"); });
    }

    @Test
    public void overManyStartsTheSameErrorIsOneEntry() throws Exception {
        File dir = tmp.newFolder();
        /* Pen starts anew after every SAI, and the report is read then */
        for (int start = 1; start <= 5; start++) {
            Guard.forgetForTests();
            if (start == 5) Guard.start(dir, "1.1 (2)", null);
            else Guard.start(dir, "1.0 (1)", null);
            theSamePlace("the drawings list");
        }
        Guard.run("something else", () -> { throw new IllegalStateException(); });
        Guard.forgetForTests();
        List<String> e = Guard.entries(dir);
        assertEquals(2, e.size());
        assertTrue(e.get(0), e.get(0).contains(": something else, Pen 1.1 (2)"));
        String head = e.get(1).split("\n")[0];
        assertTrue(head, head.contains(": the drawings list, 5 times since 20"));
        assertTrue(head, head.endsWith(", Pen 1.0 (1) to 1.1 (2)"));
    }

    @Test
    public void aDamagedPieceOfTheFileDoesNotTakeTheOthers() throws Exception {
        File dir = tmp.newFolder();
        Guard.start(dir, "1.0 (1)", null);
        theSamePlace("before");
        File f = new File(dir, Guard.FILE);
        String good = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        Files.write(f.toPath(), ("half\n--\na\nb\nnot numbers\nc\nd\ne\n--\n" + good + "cut sho").getBytes(StandardCharsets.UTF_8));
        Guard.forgetForTests();
        Guard.start(dir, "1.0 (1)", null);
        theSamePlace("after");
        List<String> e = Guard.entries(dir);
        assertEquals(2, e.size());
        assertTrue(e.get(1), e.get(1).contains(": before"));
    }

    @Test
    public void anErrorBeforeStartIsNotLost() throws Exception {
        File dir = tmp.newFolder();
        Guard.run("early", () -> { throw new IllegalStateException(); });
        Guard.start(dir, "1.0 (1)", null);
        assertTrue(new File(dir, Guard.FILE).isFile());
        assertTrue(Guard.entries(dir).get(0).contains(": early"));
    }

    @Test
    public void nothingToWriteToIsNoError() throws Exception {
        File notAFolder = tmp.newFile();
        Guard.start(notAFolder, "1.0 (1)", (what, e) -> { throw new IllegalStateException("the log too"); });
        assertFalse(Guard.run("anything", () -> { throw new IllegalStateException(); }));
        assertEquals(1, Guard.entries(notAFolder).size());
    }

    /* ---- the UI thread ---- */

    private static Throwable from(String... frames) {
        IllegalStateException e = new IllegalStateException();
        StackTraceElement[] s = new StackTraceElement[frames.length];
        for (int i = 0; i < s.length; i++) {
            int dot = frames[i].lastIndexOf('.');
            s[i] = new StackTraceElement(frames[i].substring(0, dot), frames[i].substring(dot + 1), "X.java", 1);
        }
        e.setStackTrace(s);
        return e;
    }

    @Test
    public void aClickOrAPostedTaskOfPensMayBeLeftBehind() {
        assertTrue("a click", Guard.mayGoOn(from("com.winlator.saipen.PenPanel.pick", "android.view.View.performClick",
            "android.view.View$PerformClick.run", "android.os.Handler.handleCallback", "android.os.Handler.dispatchMessage",
            "android.os.Looper.loop", "com.winlator.saipen.SessionGuard.sessionStarts", "android.os.Handler.handleCallback",
            "android.os.Looper.loop", "android.app.ActivityThread.main")));
        assertTrue("Android threw, Pen's code called it", Guard.mayGoOn(from("android.view.ViewRootImpl.setView",
            "android.app.Dialog.show", "com.winlator.saipen.FloatingKeys.show", "android.os.Handler.handleCallback",
            "android.os.Looper.loopOnce", "android.os.Looper.loop", "android.app.ActivityThread.main")));
    }

    @Test
    public void notWhenAndroidWasInTheMiddleOfItsOwnWork() {
        assertFalse("a layout: the window would never be laid out again", Guard.mayGoOn(from("com.winlator.saipen.PenPanel.onLayout",
            "android.view.View.layout", "android.view.ViewRootImpl.performTraversals", "android.view.Choreographer.doFrame",
            "android.os.Handler.handleCallback", "android.os.Looper.loop", "android.app.ActivityThread.main")));
        assertFalse("a frame's callback", Guard.mayGoOn(from("com.winlator.saipen.ResumeCover.hide",
            "android.view.Choreographer$CallbackRecord.run", "android.os.Looper.loop", "android.app.ActivityThread.main")));
        assertFalse("a screen being opened", Guard.mayGoOn(from("com.winlator.XServerDisplayActivity.onCreate",
            "android.app.Activity.performCreate", "android.app.ActivityThread.performLaunchActivity",
            "android.os.Handler.dispatchMessage", "android.os.Looper.loop", "android.app.ActivityThread.main")));
    }

    @Test
    public void notWhenItIsNotPensCodeOrNotKnown() {
        assertFalse("Android's own", Guard.mayGoOn(from("android.widget.Toast.x", "android.os.Handler.handleCallback",
            "android.os.Looper.loop", "com.winlator.saipen.SessionGuard.sessionStarts", "android.app.ActivityThread.main")));
        assertFalse("a stack cut short", Guard.mayGoOn(from("com.winlator.saipen.PenPanel.a", "com.winlator.saipen.PenPanel.a")));
        assertFalse("no stack", Guard.mayGoOn(from()));
    }

    /* ---- the picture ---- */

    @Test
    public void aBadFrameIsLeftBehindButNotForEver() {
        IllegalStateException e = new IllegalStateException("a window went");
        for (int i = 1; i < Guard.BAD_FRAMES_MAX; i++) Guard.frameFailed(e);
        Guard.frameDrawn();
        for (int i = 1; i < Guard.BAD_FRAMES_MAX; i++) Guard.frameFailed(e);
        try {
            Guard.frameFailed(e);
            fail("so many in a row: the app ends, as before");
        }
        catch (IllegalStateException thrown) {
            assertSame(e, thrown);
        }
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.winlator.xserver.Pointer;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * What TimelapseRecorder does with the DLL's frames while SAI runs: real
 * files, the pointer SAI's screen really has, and a clock and a video encoder
 * of the test's own.
 */
public class TimelapseWhileSaiRunsTest {
    private static final int CHUNK = TimelapseLive.CHUNK;
    private static final Pointer.Button PEN = Pointer.Button.BUTTON_LEFT;

    @Rule public final TemporaryFolder tmp = new TemporaryFolder();
    private final long budget = TimelapseRecorder.budgetBytes;
    private final Pointer pointer = new Pointer(null);
    private final Fake device = new Fake();
    private File root, frames, packed;

    private static class Fake implements TimelapseRecorder.Device {
        long now = 1_000_000;
        /** ms that go by each time somebody looks at the clock. */
        long step;
        Runnable asleep = () -> { }, inVideo = () -> { };
        boolean encoderFails;
        int tries;
        final List<String> log = new ArrayList<>();
        /** The frame numbers of each whole piece of video. */
        final List<List<Long>> videos = new ArrayList<>();

        @Override public long now() { return now += step; }
        @Override public void log(String text) { log.add(text); }

        @Override public void sleep(long ms) {
            now += ms;
            asleep.run();
        }

        @Override public TimelapseLive.Encoder encoder(Runnable afterFrame) {
            return (frames, w, h, out) -> {
                tries++;
                if (encoderFails) throw new IOException("the encoder is busy");
                List<Long> seqs = new ArrayList<>();
                for (TimelapseFrames.Frame f : frames) {
                    seqs.add(f.header.seq);
                    inVideo.run();
                    afterFrame.run();
                }
                Files.write(out.toPath(), new byte[] {1});
                videos.add(seqs);
            };
        }
    }

    @Before
    public void container() throws IOException {
        root = tmp.newFolder("container");
        frames = TimelapseVideo.framesDir(root);
        packed = TimelapsePack.packedDir(root);
        assertTrue(frames.mkdirs());
    }

    @After
    public void theArtistsRoom() {
        TimelapseRecorder.budgetBytes = budget;
    }

    private TimelapseRecorder recorder(TimelapseRecorder.When when) {
        TimelapseRecorder r = new TimelapseRecorder(() -> root, () -> when, device);
        r.watch(pointer);
        return r;
    }

    /** One frame as the DLL leaves it, 4x2 pixels, all of them `seq`. */
    private void frame(long seq) {
        ByteBuffer b = ByteBuffer.allocate(TimelapseFrames.HEADER_BYTES + 32).order(ByteOrder.LITTLE_ENDIAN);
        b.put("SAITLF2".getBytes(StandardCharsets.US_ASCII));
        b.position(8);
        b.putInt(4).putInt(2).putInt(16).putInt(0).putLong(seq).putLong(1000 * seq).putLong(7);
        Arrays.fill(b.array(), TimelapseFrames.HEADER_BYTES, b.capacity(), (byte) seq);
        try {
            Files.write(new File(frames, String.format("%08d.frame", seq)).toPath(), b.array());
        }
        catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private void frames(long from, long to) {
        for (long seq = from; seq <= to; seq++) frame(seq);
    }

    private int raw() {
        return TimelapseVideo.countFrames(frames);
    }

    private int packed() {
        return TimelapsePack.count(packed);
    }

    private static List<Long> seqs(File session) {
        List<Long> out = new ArrayList<>();
        for (TimelapseFrames.Frame f : TimelapsePack.listSession(session)) out.add(f.header.seq);
        return out;
    }

    private void documents(String text) throws IOException {
        Files.write(TimelapseDocs.source(root).toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String documentsOf(File session) throws IOException {
        return new String(Files.readAllBytes(new File(session, TimelapseDocs.FILE).toPath()), StandardCharsets.UTF_8);
    }

    /** 2026-12-22: 259 frames, 750 MB, lay in the DLL's folder until Pen's
     *  next start. SAI's folder was asked for once, before it was known. */
    @Test
    public void framesArePackedThoughSaisFolderIsKnownOnlyAfterTheStart() throws Exception {
        File[] known = {null};
        TimelapseRecorder r = new TimelapseRecorder(() -> known[0], () -> TimelapseRecorder.When.PAUSES, device);
        r.tick();
        known[0] = root;
        r.tick();
        for (int seq = 1; seq <= 3; seq++) {
            frame(seq);
            r.tick();
            assertEquals("frame " + seq + " left in the DLL's folder", 0, raw());
        }
        List<File> sessions = TimelapsePack.sessions(packed);
        assertEquals("one folder for one SAI start", 1, sessions.size());
        assertEquals(Arrays.asList(1L, 2L, 3L), seqs(sessions.get(0)));
        assertEquals(Arrays.asList("timelapse: packing frames into " + sessions.get(0).getName()), device.log);

        TimelapseFrames.Frame second = TimelapsePack.listSession(sessions.get(0)).get(1);
        byte[] px = new byte[32], want = new byte[32];
        TimelapsePack.readPixels(second, px);
        Arrays.fill(want, (byte) 2);
        assertArrayEquals(want, px);
    }

    /** Android can bring SAI's screen back without Pen's own, which packs them. */
    @Test
    public void framesOfAnEarlierSaiStartGetAFolderOfTheirOwn() throws Exception {
        frames(1, 2);
        documents("start\t5\nthe earlier one");
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        documents("start\t9\nthis one");
        frame(1);
        r.tick();
        List<File> sessions = TimelapsePack.sessions(packed);
        assertEquals(2, sessions.size());
        assertEquals(Arrays.asList(1L, 2L), seqs(sessions.get(0)));
        assertEquals(Arrays.asList(1L), seqs(sessions.get(1)));
        assertTrue(documentsOf(sessions.get(0)).endsWith("the earlier one"));
        assertTrue(documentsOf(sessions.get(1)).endsWith("this one"));
    }

    @Test
    public void aDocumentSavedLaterIsNotedWithTheFrames() throws Exception {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        documents("start\t5\n");
        frame(1);
        r.tick();
        documents("start\t5\nsaved as art.sai2");
        r.tick();
        assertTrue(documentsOf(TimelapsePack.sessions(packed).get(0)).endsWith("saved as art.sai2"));
    }

    /* ---- not while somebody draws ---- */

    @Test
    public void nothingIsPackedDuringAStrokeNorRightAfterIt() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        pointer.setButton(PEN, true);
        frame(1);
        device.now += 60_000;
        r.tick();
        assertEquals("a long stroke", 1, raw());
        pointer.setButton(PEN, false);
        device.now += TimelapseRecorder.REST_MS - 1;
        r.tick();
        assertEquals("the next stroke may come at once", 1, raw());
        device.now += 1;
        r.tick();
        assertEquals(0, raw());
        assertEquals(1, packed());
    }

    /** A two-finger zoom presses no button of the pointer: it goes through
     *  the DLL, and so do the canvas moved by two fingers and a mouse's wheel. */
    @Test
    public void zoomingOrMovingTheCanvasIsNoPauseEither() throws Exception {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        TimelapseRecorder.current = r;
        /* a port of our own: SAI on this computer may listen on the real one */
        try (DatagramSocket dll = new DatagramSocket(new InetSocketAddress(PenSampleSender.DLL_ADDRESS, 0))) {
            PenSampleSender sender = new PenSampleSender(dll.getLocalPort(), 1920, 1080);
            r.tick();
            for (String line : new String[] {PenWire.zoomLine(1), PenWire.zoomLine(-2), PenWire.scrollLine(0, 3)}) {
                frame(1);
                sender.sendControl(line);
                device.now += TimelapseRecorder.REST_MS - 1;
                r.tick();
                assertEquals("right after " + line, 1, raw());
                device.now += 1;
                r.tick();
                assertEquals(0, raw());
            }
            /* a pen in the air near the glass is a pause: SAI draws nothing */
            frame(2);
            sender.send(0, 100, 100, 0, 0);
            r.tick();
            assertEquals(0, raw());
            sender.close();
        }
        finally {
            TimelapseRecorder.current = null;
        }
    }

    /** A slow gesture sends SAI a step only now and then: no pause in between. */
    @Test
    public void aSlowTwoFingerGestureIsNoPauseBetweenItsSteps() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        TimelapseRecorder.current = r;
        try {
            r.tick();
            int[] sent = {0};
            TwoFingerGesture.Sink sink = (TwoFingerGesture.Sink) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {TwoFingerGesture.Sink.class}, (p, m, a) -> {
                    sent[0]++;
                    Class<?> t = m.getReturnType();
                    return t == boolean.class ? (Object) false : t == int.class ? (Object) 0 : null;
                });
            TwoFingerGesture g = new TwoFingerGesture(sink);
            g.move(400, 500, 800, 500);
            g.move(350, 500, 850, 500);   /* a zoom */
            int before = sent[0];
            frame(1);
            for (int i = 1; i <= 5; i++) {
                device.now += TimelapseRecorder.REST_MS - 1;
                g.move(350 - i * 0.1f, 500, 850 + i * 0.1f, 500);
                device.now += 1;
                r.tick();
                assertEquals("move " + i, 1, raw());
            }
            assertEquals("SAI got no step meanwhile", before, sent[0]);
            g.end();
            device.now += TimelapseRecorder.REST_MS;
            r.tick();
            assertEquals(0, raw());
        }
        finally {
            TimelapseRecorder.current = null;
        }
    }

    @Test
    public void aKeyIsNoPauseButAKeyHeldDownIs() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        frame(1);
        r.keys().onKeyPress((byte) 52, 0);
        device.now += TimelapseRecorder.REST_MS - 1;
        r.tick();
        assertEquals("an undo", 1, raw());
        device.now += 1;
        r.tick();
        assertEquals("Shift held by a floating key for a whole drawing", 0, raw());
        frame(2);
        r.keys().onKeyRelease((byte) 52);
        r.tick();
        assertEquals(1, raw());
    }

    @Test
    public void whenTooManyWaitTheOldestArePackedAllTheSame() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        pointer.setButton(PEN, true);
        frames(1, TimelapseRecorder.MAX_WAITING);
        r.tick();
        assertEquals(TimelapseRecorder.MAX_WAITING, raw());
        frames(TimelapseRecorder.MAX_WAITING + 1, TimelapseRecorder.MAX_WAITING + 3);
        r.tick();
        assertEquals(TimelapseRecorder.MAX_WAITING, raw());
        assertEquals(Arrays.asList(1L, 2L, 3L), seqs(TimelapsePack.sessions(packed).get(0)));
    }

    @Test
    public void aVideoWaitsForThePauseAndNewFramesArePackedThen() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        frames(1, CHUNK + 1);
        int[] done = {0}, naps = {0};
        device.inVideo = () -> {
            if (++done[0] == 50) pointer.setButton(PEN, true);
        };
        device.asleep = () -> {
            assertEquals("the video stands still while the pen is down", 50, done[0]);
            if (++naps[0] < 20) return;
            if (naps[0] == 20) {
                frame(CHUNK + 2);
                pointer.setButton(PEN, false);
            }
        };
        r.tick();
        assertTrue("it waited for the pause too, " + naps[0] + " naps", naps[0] > 20);
        assertEquals(1, device.videos.size());
        assertEquals(CHUNK, device.videos.get(0).size());
        assertEquals(0, raw());
        assertEquals(Arrays.asList(CHUNK + 1L, CHUNK + 2L), seqs(TimelapsePack.sessions(packed).get(0)));
    }

    /* ---- the video ---- */

    @Test
    public void anEncoderThatFailsIsLeftAloneForAWhile() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        device.encoderFails = true;
        frames(1, CHUNK + 1);
        r.tick();
        assertEquals(1, device.tries);
        frame(CHUNK + 2);
        r.tick();
        assertEquals("another app may need it", 1, device.tries);
        assertEquals("no frame is lost", CHUNK + 2, packed());

        device.now += TimelapseRecorder.ENCODER_WAIT_MS;
        r.tick();
        assertEquals(2, device.tries);
        device.encoderFails = false;
        device.now += TimelapseRecorder.ENCODER_WAIT_MS;
        r.tick();
        assertEquals("tried again though no frame came since", 3, device.tries);
        assertEquals(1, device.videos.size());
        assertEquals(2, packed());
    }

    /* ---- the room for frames ---- */

    @Test
    public void theRoomIsKeptWhileSaiRunsLookedAtOnceAMinute() {
        TimelapseRecorder.budgetBytes = 1;
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        frames(1, 9);
        r.tick();
        assertEquals("too little room: the first and the last stay", 2, packed());
        frames(10, 12);
        r.tick();
        assertEquals("not at every frame", 5, packed());
        device.now += TimelapseRecorder.ROOM_EVERY_MS;
        r.tick();
        assertEquals(2, packed());
    }

    /* ---- the end of SAI ---- */

    /** A clock and a pace as on the device: the whole video takes 6 s. */
    private static final class Slow extends Fake {
        final CountDownLatch started = new CountDownLatch(3);

        Slow() {
            inVideo = () -> {
                started.countDown();
                sleep(50);
            };
        }

        @Override public long now() { return System.nanoTime() / 1_000_000; }

        @Override public void sleep(long ms) {
            try {
                Thread.sleep(ms);
            }
            catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }

    @Test(timeout = 30_000)
    public void saisEndDoesNotWaitForAVideoAndLosesNoFrame() throws Exception {
        Slow slow = new Slow();
        TimelapseRecorder r = new TimelapseRecorder(() -> root, () -> TimelapseRecorder.When.PAUSES, slow);
        r.tick();
        frames(1, CHUNK + 1);
        r.begin(5);
        assertTrue(slow.started.await(10, TimeUnit.SECONDS));
        frame(CHUNK + 2);
        long from = slow.now();
        r.finish();
        long took = slow.now() - from;
        assertTrue("the closing cover waited " + took + " ms", took < 2000);
        assertEquals(0, slow.videos.size());
        assertEquals(0, raw());
        assertEquals(CHUNK + 2, packed());
        assertEquals("the video after SAI has them all", CHUNK + 2, TimelapseVideo.countAll(root));
    }

    @Test
    public void theLastFramesArePackedEvenWithThePenDown() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        pointer.setButton(PEN, true);
        frames(1, 2);
        r.tick();
        r.finish();
        assertEquals(0, raw());
        assertEquals(2, packed());
    }

    @Test
    public void aPileOfFramesDoesNotHoldUpTheEnd() {
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        pointer.setButton(PEN, true);
        frames(1, 40);
        device.step = 100;                       /* a frame takes a while */
        long from = device.now;
        r.finish();
        assertTrue("it took " + (device.now - from) + " ms", device.now - from < TimelapseRecorder.FINISH_MS + 1000);
        assertTrue(packed() > 0 && raw() > 0);
        assertEquals("the rest is packed before the video is made", 40, packed() + raw());
    }

    @Test
    public void aSaiStartWithoutAFrameLeavesNoFolderAndNoError() throws Exception {
        File errors = tmp.newFolder("errors");
        Guard.forgetForTests();
        Guard.start(errors, "test", null);
        TimelapseRecorder r = recorder(TimelapseRecorder.When.PAUSES);
        r.tick();
        r.finish();
        assertTrue(TimelapsePack.sessions(packed).isEmpty());
        /* SAI ended before its folder was even known */
        TimelapseRecorder unknown = new TimelapseRecorder(() -> null, () -> TimelapseRecorder.When.PAUSES, device);
        unknown.tick();
        unknown.finish();
        assertEquals(new ArrayList<String>(), Guard.entries(errors));
        Guard.forgetForTests();
    }

    /* ---- speed tests ---- */

    @Test
    public void theTestPropertySaysWhen() {
        assertEquals(TimelapseRecorder.When.PAUSES, TimelapseRecorder.When.of(""));
        assertEquals(TimelapseRecorder.When.PAUSES, TimelapseRecorder.When.of("pauses 1000"));
        assertEquals(TimelapseRecorder.When.ALWAYS, TimelapseRecorder.When.of("always 1000"));
        assertEquals(TimelapseRecorder.When.OFF, TimelapseRecorder.When.of(" 1000 off"));
    }

    @Test
    public void offLeavesTheFramesAloneAndAlwaysAsksNobody() {
        frame(1);
        TimelapseRecorder off = recorder(TimelapseRecorder.When.OFF);
        off.tick();
        off.finish();
        assertEquals(1, raw());

        TimelapseRecorder always = recorder(TimelapseRecorder.When.ALWAYS);
        pointer.setButton(PEN, true);
        always.tick();
        frame(2);
        always.tick();
        assertEquals(0, raw());
    }
}

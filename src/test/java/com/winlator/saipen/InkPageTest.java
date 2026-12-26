package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class InkPageTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** The DLL's side: the same file, mapped a second time. */
    private static ByteBuffer dll(File f) throws Exception {
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            return r.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, InkPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    private static void put(ByteBuffer b, int n, long t, long age) {
        b.putLong(InkPage.AT_RING + 8 * (n % InkPage.RING), (long) (n & 0x7FF) << 53 | age << 31 | t);
    }

    @Test
    public void bothSidesSeeTheSamePage() throws Exception {
        File f = tmp.newFile();
        InkPage p = InkPage.create(f);
        ByteBuffer b = dll(f);
        assertEquals('I', b.get(0));
        assertEquals('1', b.get(3));
        p.want(InkPage.SEND_NOW | InkPage.NEWEST);
        assertEquals(3, b.getInt(InkPage.AT_WANT));      /* WTC_INK_SEND_NOW | WTC_INK_NEWEST */
        p.want(0);
        assertEquals(0, b.getInt(InkPage.AT_WANT));
        assertFalse(p.ready());
        b.putInt(InkPage.AT_STATE, 1);
        assertTrue(p.ready());
        InkPage.create(f);                       /* the next SAI: empty again, the same file */
        assertEquals(0, b.getInt(InkPage.AT_STATE));
    }

    @Test
    public void aStrokeDoesNotTakeThePinchsWishAway() throws Exception {
        File f = tmp.newFile();
        InkPage p = InkPage.create(f);
        ByteBuffer b = dll(f);
        p.wantZoom(true);
        assertEquals(4, b.getInt(InkPage.AT_WANT));                   /* WTC_INK_ZOOM */
        p.want(InkPage.SEND_NOW | InkPage.NEWEST);                    /* the pen touches */
        assertEquals("THE TRAP: one word for both", 7, b.getInt(InkPage.AT_WANT));
        p.want(0);
        assertEquals(4, b.getInt(InkPage.AT_WANT));
        p.want(InkPage.SEND_NOW);
        p.wantZoom(false);
        assertEquals(1, b.getInt(InkPage.AT_WANT));
        /* where the DLL counts (offsetof in tests/test_wintab_core.c, its repository) */
        assertEquals(0, p.zoomed());
        b.putInt(28, 12);
        b.putInt(32, 34);
        assertEquals(12, p.zoomed());
        assertEquals(34, p.views());
    }

    @Test
    public void aStrokeStartsWaitIsReadOnce() throws Exception {
        File f = tmp.newFile();
        InkPage p = InkPage.create(f);
        ByteBuffer b = dll(f);
        List<String> seen = new ArrayList<>();
        p.readStart((why, us) -> seen.add(why + " " + us));
        assertTrue(seen.isEmpty());
        /* the words of tests/test_wintab_core.c, "how a stroke start's wait ended" */
        for (int w : new int[] {0x005017D4, 0x005017D4, 0x00807918, 0x00E00000, 0x005FFFFF}) {
            b.putInt(InkPage.AT_HOLD, w);
            p.readStart((why, us) -> seen.add(why + " " + us));
        }
        assertEquals(java.util.Arrays.asList(InkPage.CLICK + " 6100", InkPage.NO_CLICK + " 31000",
                                             InkPage.LIFTED + " 0", InkPage.CLICK + " 1048575"), seen);
        b.putInt(InkPage.AT_GOT, 960);
        b.putInt(InkPage.AT_TAKEN, 956);
        assertEquals(960, p.got());
        assertEquals(956, p.taken());
    }

    @Test
    public void readsTheWordsTheDllsTestWrites() throws Exception {
        int cases = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                getClass().getClassLoader().getResourceAsStream("android-ink-words.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                cases++;
                String[] v = line.split(" ");
                int n = Integer.parseInt(v[0]);
                long t = Long.parseLong(v[1]), age = Long.parseLong(v[2]);
                ByteBuffer b = ByteBuffer.allocate(InkPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);
                InkPage p = new InkPage(b);
                b.putInt(InkPage.AT_COUNT, n);
                b.putLong(InkPage.AT_RING + 8 * (n % InkPage.RING), Long.parseUnsignedLong(v[3], 16));
                List<Long> got = new ArrayList<>();
                long base = 5L << 31;
                /* a lone new word among old ones: only it is taken */
                for (int i = 0; i < 3 && got.isEmpty(); i++) p.read(base + t + 10, (at, point) -> { got.add(at); got.add(point); });
                if (n > 32) { assertTrue(got.isEmpty() || got.get(0) == base + t); continue; }
                if (n > 1) continue;
                assertEquals(base + t, (long) got.get(0));
                assertEquals(age == 0x3FFFFF ? InkPage.NONE : base + t - age, (long) got.get(1));
            }
        }
        assertEquals(5, cases);
    }

    @Test
    public void everyPictureOnceInOrderAndOnlyTheNewestRing() {
        ByteBuffer b = ByteBuffer.allocate(InkPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        InkPage p = new InkPage(b);
        List<Long> got = new ArrayList<>();
        for (int n = 1; n <= 200; n++) {
            put(b, n, n * 1000, 100);
            b.putInt(InkPage.AT_COUNT, n);
            if (n <= 10) p.read(300_000, (at, point) -> { got.add(at); assertEquals(at - 100, point); });
        }
        assertEquals(10, got.size());
        got.clear();
        p.read(300_000, (at, point) -> got.add(at));
        assertEquals(InkPage.RING, got.size());
        assertEquals(137_000L, (long) got.get(0));
        assertEquals(200_000L, (long) got.get(63));
        p.read(300_000, (at, point) -> got.add(at));
        assertEquals(InkPage.RING, got.size());
    }

    @Test
    public void aCountSeenBeforeItsWordWaits() {
        ByteBuffer b = ByteBuffer.allocate(InkPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        InkPage p = new InkPage(b);
        List<Long> got = new ArrayList<>();
        b.putInt(InkPage.AT_COUNT, 1);
        p.read(9000, (at, point) -> got.add(at));
        assertTrue(got.isEmpty());
        put(b, 1, 5000, InkPageTest.UNKNOWN);
        p.read(9000, (at, point) -> { got.add(at); assertEquals(InkPage.NONE, point); });
        assertEquals(1, got.size());
    }

    private static final long UNKNOWN = 0x3FFFFF;

    @Test
    public void timesAcrossTheWrap() {
        long now = (3L << 31) + 50;
        assertEquals(now - 100, InkPage.back(now, 0x7FFFFFFFL - 49));
        assertEquals(now, InkPage.back(now, 60));      /* the DLL a hair ahead: now */
    }
}

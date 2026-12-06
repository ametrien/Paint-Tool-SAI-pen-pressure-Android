package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Random;

public class FilePrintTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File write(String name, byte[] bytes) throws IOException {
        File f = tmp.newFile(name);
        Files.write(f.toPath(), bytes);
        return f;
    }

    private static byte[] bytes(int n, long seed) {
        byte[] b = new byte[n];
        new Random(seed).nextBytes(b);
        return b;
    }

    @Test
    public void theSameBytesUnderAnotherNameGiveTheSamePrint() throws IOException {
        byte[] b = bytes(1_000_000, 1);
        long a = FilePrint.of(write("a.sai2", b));
        assertNotEquals(0, a);
        assertEquals(a, FilePrint.of(write("b.sai2", b)));
    }

    @Test
    public void otherBytesGiveAnotherPrint() throws IOException {
        byte[] big = bytes(1_000_000, 2);
        long was = FilePrint.of(write("a.sai2", big));
        for (int at : new int[] {0, 500_000, 999_999}) {
            byte[] c = big.clone();
            c[at] ^= 1;
            assertNotEquals("a byte at " + at, was, FilePrint.of(write("c" + at + ".sai2", c)));
        }
        /* one byte longer */
        byte[] longer = java.util.Arrays.copyOf(big, big.length + 1);
        assertNotEquals(was, FilePrint.of(write("longer.sai2", longer)));
        /* a small file is read whole */
        byte[] small = bytes(100_000, 3);
        long s = FilePrint.of(write("s.sai2", small));
        small[70_000] ^= 1;
        assertNotEquals(s, FilePrint.of(write("s2.sai2", small)));
    }

    @Test
    public void onlyTheSlicesAreRead() throws IOException {
        /* the limit, written down: a change between the slices is not seen */
        byte[] big = bytes(1_000_000, 4);
        long was = FilePrint.of(write("a.sai2", big));
        big[200_000] ^= 1;
        assertEquals(was, FilePrint.of(write("b.sai2", big)));
    }

    @Test
    public void noFileNoPrint() throws IOException {
        assertEquals(0, FilePrint.of(new File(tmp.getRoot(), "none.sai2")));
        assertEquals(0, FilePrint.of(tmp.newFolder("folder.sai2")));
        assertEquals(0, FilePrint.of(null));
        assertNotEquals(0, FilePrint.of(write("empty.sai2", new byte[0])));
    }

    @Test
    public void lookIsABitForEachLighterCell() {
        int[] g = new int[64];
        for (int i = 0; i < 64; i++) g[i] = i < 32 ? 10 : 200;
        assertEquals(0xFFFF_FFFF_0000_0000L, FilePrint.look(g));
        /* blank paper: still a look, not "not known" */
        assertEquals(1, FilePrint.look(new int[64]));
        assertEquals(0, FilePrint.look(new int[10]));
        assertEquals(0, FilePrint.look(null));
        /* a few cells drawn on: alike; another picture: not */
        int[] h = g.clone();
        h[3] = 250; h[40] = 0;
        assertTrue(CanvasTime.looksAlike(FilePrint.look(g), FilePrint.look(h)));
        int[] other = new int[64];
        for (int i = 0; i < 64; i++) other[i] = (i % 2) * 255;
        assertTrue(!CanvasTime.looksAlike(FilePrint.look(g), FilePrint.look(other)));
    }
}

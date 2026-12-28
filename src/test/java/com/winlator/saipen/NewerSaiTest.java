package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class NewerSaiTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** The first bytes of a sai2.exe for that machine, built that day. */
    private static byte[] exe(int machine, String day) {
        byte[] b = new byte[0x100];
        b[0] = 'M'; b[1] = 'Z'; b[0x3C] = (byte) 0x80; b[0x80] = 'P'; b[0x81] = 'E';
        b[0x84] = (byte) machine; b[0x85] = (byte) (machine >> 8);
        long s = Instant.parse(day + "T03:00:00Z").getEpochSecond();
        for (int i = 0; i < 4; i++) b[0x88 + i] = (byte) (s >> (8 * i));
        return b;
    }

    private File folder(String rel, int machine, String day) throws IOException {
        File d = new File(tmp.getRoot(), rel);
        assertTrue(new File(d, "init").mkdirs());
        Files.write(new File(d, "sai2.ini").toPath(), new byte[] {1});
        Files.write(new File(d, "sai2.exe").toPath(), exe(machine, day));
        return d;
    }

    private File zip(String rel, int machine, String day) throws IOException {
        File f = new File(tmp.getRoot(), rel);
        f.getParentFile().mkdirs();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            for (String n : new String[] {"sai2.exe", "sai2.ini", "init/a.bmp"}) {
                z.putNextEntry(new ZipEntry(n));
                z.write(n.equals("sai2.exe") ? exe(machine, day) : new byte[] {1});
                z.closeEntry();
            }
        }
        return f;
    }

    @Test
    public void theNewestNextToTheOneInUse() throws IOException {
        File used = folder("Download/my sai", 0x8664, "2026-12-01");
        assertNull("nothing but the one in use", NewerSai.find(used, 0));
        folder("Download/sai2-old", 0x8664, "2026-11-20");
        assertNull("only an older one, whatever its file's time", NewerSai.find(used, 0));
        folder("Download/sai2-b", 0x8664, "2026-12-16");
        File newest = folder("Download/renamed", 0x8664, "2026-12-28");
        NewerSai n = NewerSai.find(used, 0);
        assertEquals(newest, n.file);
        assertEquals(20261228, n.day);
        assertFalse(n.zipped);
    }

    @Test
    public void aZipCountsToo() throws IOException {
        File used = folder("Download/my sai", 0x8664, "2026-12-01");
        File z = zip("Download/sai2-Alpha-20261228-64bit-en.zip", 0x8664, "2026-12-28");
        NewerSai n = NewerSai.find(used, 0);
        assertEquals(z, n.file);
        assertTrue(n.zipped);
        File unpacked = folder("Download/sai2-Alpha-20261228-64bit-en", 0x8664, "2026-12-28");
        n = NewerSai.find(used, 0);
        assertEquals("unpacked already: that one", unpacked, n.file);
        assertFalse(n.zipped);
    }

    @Test
    public void notNowIsForThatOneOnly() throws IOException {
        File used = folder("Download/my sai", 0x8664, "2026-12-01");
        folder("Download/sai2-b", 0x8664, "2026-12-16");
        assertNull(NewerSai.find(used, 20261216));
        zip("Download/sai2-c.zip", 0x8664, "2026-12-28");
        assertEquals("a still newer one is told again", 20261228, NewerSai.find(used, 20261216).day);
    }

    @Test
    public void neverOneThatWouldNotWork() throws IOException {
        File used = folder("Download/my sai", 0x8664, "2019-08-12");
        folder("Download/sai2-32", 0x14C, "2026-12-28");
        zip("Download/sai2-32.zip", 0x14C, "2026-12-28");
        folder("Download/sai2-2024", 0x8664, "2024-11-23");
        File half = folder("Download/sai2-half", 0x8664, "2026-12-28");
        assertTrue(new File(half, "sai2.ini").delete());
        assertNull("32bit, too old, not whole", NewerSai.find(used, 0));
        folder("Download/sai2-good", 0x8664, "2026-07-02");
        assertEquals(20260702, NewerSai.find(used, 0).day);
    }

    @Test
    public void looksIntoThatOneFolderOnly() throws IOException {
        File used = folder("Documents/SAI/my sai", 0x8664, "2026-12-01");
        folder("Download/sai2-new", 0x8664, "2026-12-28");
        folder("Documents/SAI/more/sai2-new", 0x8664, "2026-12-28");
        zip("Documents/SAI/more/sai2-new.zip", 0x8664, "2026-12-28");
        assertNull(NewerSai.find(used, 0));
        assertNull("no SAI in use", NewerSai.find(null, 0));
        assertNull("SAI's folder is gone", NewerSai.find(new File(tmp.getRoot(), "none/sai"), 0));
    }
}

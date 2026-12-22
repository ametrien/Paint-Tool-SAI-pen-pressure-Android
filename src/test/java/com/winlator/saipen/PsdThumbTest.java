package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class PsdThumbTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, 1, 2, 3, (byte) 0xff, (byte) 0xd9};

    /** A .psd up to its image resources: `before` (an odd-sized resource
     *  with a name, to test the padding), then the thumbnail if `thumb`. */
    private static byte[] psd(int version, boolean thumb) throws IOException {
        ByteArrayOutputStream res = new ByteArrayOutputStream();
        DataOutputStream r = new DataOutputStream(res);
        r.writeBytes("8BIM"); r.writeShort(0x03ED);
        r.writeByte(3); r.writeBytes("abc");                 // name: 1 + 3 bytes, already even
        r.writeInt(5); r.write(new byte[]{9, 9, 9, 9, 9}); r.writeByte(0);   // odd size, padded
        r.writeBytes("8BIM"); r.writeShort(0x0409);           // the old BGR thumbnail: skipped
        r.writeByte(0); r.writeByte(0);
        r.writeInt(2); r.writeShort(7);
        if (thumb) {
            r.writeBytes("8BIM"); r.writeShort(0x040C);
            r.writeByte(0); r.writeByte(0);
            r.writeInt(28 + JPEG.length);
            r.writeInt(1); r.writeInt(160); r.writeInt(120); r.writeInt(480);
            r.writeInt(57600); r.writeInt(JPEG.length); r.writeShort(24); r.writeShort(1);
            r.write(JPEG); r.writeByte(0);                    // 35 bytes: padded
        }
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(all);
        o.writeBytes("8BPS"); o.writeShort(version); o.write(new byte[6]);
        o.writeShort(3); o.writeInt(1200); o.writeInt(1600); o.writeShort(8); o.writeShort(3);
        o.writeInt(4); o.writeInt(0);                         // colour mode data
        o.writeInt(res.size()); o.write(res.toByteArray());
        o.writeInt(0); o.write(new byte[64]);                 // layers, image data: not read
        return all.toByteArray();
    }

    private File file(byte[] b) throws IOException {
        File f = tmp.newFile("x.psd");
        Files.write(f.toPath(), b);
        return f;
    }

    @Test
    public void findsTheJpegPastOtherResources() throws Exception {
        assertArrayEquals(JPEG, PsdThumb.jpeg(file(psd(1, true))));
    }

    @Test
    public void psbToo() throws Exception {
        assertArrayEquals(JPEG, PsdThumb.jpeg(file(psd(2, true))));
    }

    @Test
    public void noThumbnail() throws Exception {
        try {
            PsdThumb.jpeg(file(psd(1, false)));
            fail();
        }
        catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("no thumbnail"));
        }
    }

    /* ---- the finished picture, for SAI's .psd without a small one ---- */

    /** A picture file: left half `left`, right half `right` (r, g, b or one grey). */
    private static byte[] picture(int version, int mode, int w, int h, int channels, boolean packed,
                                  int[] left, int[] right) throws IOException {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(all);
        o.writeBytes("8BPS"); o.writeShort(version); o.write(new byte[6]);
        o.writeShort(channels); o.writeInt(h); o.writeInt(w); o.writeShort(8); o.writeShort(mode);
        o.writeInt(0);
        o.writeInt(0);
        if (version == 2) o.writeLong(6); else o.writeInt(6);
        o.write(new byte[]{1, 1, 1, 1, 1, 1});                // the layers: passed over
        o.writeShort(packed ? 1 : 0);
        ByteArrayOutputStream rows = new ByteArrayOutputStream();
        for (int c = 0; c < channels; c++) {
            for (int y = 0; y < h; y++) {
                int l = c < left.length ? left[c] : 77, r = c < right.length ? right[c] : 77;   // alpha: not read
                if (!packed) {
                    for (int x = 0; x < w; x++) rows.write(x < w / 2 ? l : r);
                    continue;
                }
                int before = rows.size();
                rows.write(1 - w / 2); rows.write(l);         // a run
                rows.write(-128);                             // means nothing
                rows.write(w - w / 2 - 1);                    // then byte by byte
                for (int x = w / 2; x < w; x++) rows.write(r);
                if (version == 2) o.writeInt(rows.size() - before); else o.writeShort(rows.size() - before);
            }
        }
        o.write(rows.toByteArray());
        return all.toByteArray();
    }

    private static final int[] RED = {200, 10, 20}, BLUE = {5, 15, 250};

    private void halves(PsdThumb.Picture p, int w, int h, int left, int right) {
        assertEquals(w, p.width);
        assertEquals(h, p.height);
        for (int y = 0; y < h; y++) {
            assertEquals("row " + y, left, p.argb[y * w]);
            assertEquals("row " + y, right, p.argb[y * w + w - 1]);
        }
    }

    @Test
    public void saisPsdGetsAPictureFromItsFinishedOne() throws Exception {
        File f = file(picture(1, 3, 80, 40, 3, true, RED, BLUE));
        halves(PsdThumb.picture(f, 20), 20, 10, 0xffc80a14, 0xff050ffa);
    }

    @Test
    public void notPackedPsbAndGreyToo() throws Exception {
        File f = file(picture(1, 3, 80, 40, 4, false, RED, BLUE));
        halves(PsdThumb.picture(f, 20), 20, 10, 0xffc80a14, 0xff050ffa);
        Files.write(f.toPath(), picture(2, 3, 80, 40, 4, true, RED, BLUE));
        halves(PsdThumb.picture(f, 20), 20, 10, 0xffc80a14, 0xff050ffa);
        Files.write(f.toPath(), picture(1, 1, 80, 40, 1, true, new int[] {9}, new int[] {200}));
        halves(PsdThumb.picture(f, 20), 20, 10, 0xff090909, 0xffc8c8c8);
    }

    @Test
    public void sizesThatDoNotDivideAndSmallPictures() throws Exception {
        File f = file(picture(1, 3, 83, 41, 3, true, RED, BLUE));
        halves(PsdThumb.picture(f, 20), 21, 11, 0xffc80a14, 0xff050ffa);
        halves(PsdThumb.picture(f, 500), 83, 41, 0xffc80a14, 0xff050ffa);
    }

    @Test
    public void aCutOrStrangeFileIsAnErrorAndNoCrash() throws Exception {
        byte[] whole = picture(1, 3, 80, 40, 3, true, RED, BLUE);
        File f = file(whole);
        for (int n = 0; n < whole.length - 1; n += 7) {
            Files.write(f.toPath(), java.util.Arrays.copyOf(whole, n));
            try {
                PsdThumb.picture(f, 20);
                /* cut below the last row that is looked at */
                assertTrue("cut to " + n, n > whole.length * 9 / 10);
            }
            catch (IOException expected) {
            }
        }
        Files.write(f.toPath(), picture(1, 4, 80, 40, 4, true, RED, BLUE));   // CMYK
        try {
            PsdThumb.picture(f, 20);
            fail();
        }
        catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("mode 4"));
        }
    }

    @Test
    public void notAPsd() throws Exception {
        try {
            PsdThumb.jpeg(file("SAI-CANVAS-TYPE0".getBytes()));
            fail();
        }
        catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("not a .psd"));
        }
    }
}

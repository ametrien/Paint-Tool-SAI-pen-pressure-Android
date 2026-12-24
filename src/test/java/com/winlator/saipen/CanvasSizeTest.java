package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Every file is wider or taller than the other way round, so a swapped
 *  width and height shows. */
public class CanvasSizeTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File file(String name, byte[] b) throws IOException {
        File f = new File(tmp.getRoot(), name);
        Files.write(f.toPath(), b);
        return f;
    }

    private void is(int w, int h, String name, byte[] b) throws IOException {
        CanvasSize.Size s = CanvasSize.of(file(name, b));
        assertEquals(name, w + " x " + h, s.width + " x " + s.height);
    }

    private void refused(String name, byte[] b) throws IOException {
        File f = file(name, b);
        try {
            CanvasSize.of(f);
        }
        catch (IOException e) {
            return;
        }
        fail(name + " was read");
    }

    private static ByteBuffer le(int n) {
        return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static byte[] sai2(int w, int h) {
        ByteBuffer b = le(64);
        b.put("SAI-CANVAS-TYPE0".getBytes(StandardCharsets.US_ASCII)).putInt(0x30100).putInt(w).putInt(h);
        return b.array();
    }

    private static byte[] psd(int version, int w, int h) {
        ByteBuffer b = ByteBuffer.allocate(26);
        b.putInt(0x38425053).putShort((short) version).put(new byte[6]).putShort((short) 3).putInt(h).putInt(w);
        return b.array();
    }

    @Test
    public void saiVer2() throws Exception {
        is(2480, 3508, "a.sai2", sai2(2480, 3508));
        is(100000, 70000, "b.SAI2", sai2(100000, 70000));
    }

    @Test
    public void photoshop() throws Exception {
        is(1600, 1200, "a.psd", psd(1, 1600, 1200));
        is(120000, 900, "a.psb", psd(2, 120000, 900));
    }

    @Test
    public void png() throws Exception {
        ByteBuffer b = ByteBuffer.allocate(33);
        b.putLong(0x89504E470D0A1A0AL).putInt(13).putInt(0x49484452).putInt(640).putInt(480);
        is(640, 480, "a.png", b.array());
    }

    @Test
    public void jpgPastItsOtherParts() throws Exception {
        for (int sof : new int[]{0xc0, 0xc2}) {                  // baseline and progressive
            ByteBuffer b = ByteBuffer.allocate(20100);
            b.putShort((short) 0xffd8);
            b.putShort((short) 0xffe1).putShort((short) 20002).put(new byte[20000]);   // bigger than a read buffer
            b.putShort((short) 0xffc4).putShort((short) 5).put(new byte[]{1, 2, 3});   // a table, not a frame
            b.put((byte) 0xff);                                  // a fill byte
            b.putShort((short) (0xff00 | sof)).putShort((short) 17).put((byte) 8).putShort((short) 300).putShort((short) 500);
            is(500, 300, "a.jpeg", b.array());
        }
    }

    @Test
    public void bmp() throws Exception {
        for (int h : new int[]{200, -200}) {
            ByteBuffer b = le(54);
            b.put((byte) 'B').put((byte) 'M');
            b.putInt(14, 40).putInt(18, 320).putInt(22, h);
            is(320, 200, "a.bmp", b.array());
        }
        ByteBuffer old = le(26);
        old.put((byte) 'B').put((byte) 'M');
        old.putInt(14, 12).putShort(18, (short) 40000).putShort(20, (short) 30);
        is(40000, 30, "old.bmp", old.array());
    }

    @Test
    public void tga() throws Exception {
        for (int type : new int[]{2, 10}) {
            ByteBuffer b = le(18);
            b.put(2, (byte) type).putShort(12, (short) 1920).putShort(14, (short) 1080);
            is(1920, 1080, "a.tga", b.array());
        }
    }

    @Test
    public void damagedOrOtherFilesAreRefused() throws Exception {
        for (String k : DrawingFormats.ALL) {
            refused("empty." + k, new byte[0]);
            refused("zeros." + k, new byte[200]);
        }
        refused("nothing.sai2", sai2(0, 0));
        refused("huge.sai2", sai2(-1, 100));
        refused("short.sai2", java.util.Arrays.copyOf(sai2(10, 20), 0x1a));
        refused("cut.jpg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe1, 9, 9, 1});
    }

    @Test
    public void onlySaiVer1HasNone() {
        for (String k : DrawingFormats.ALL) assertEquals(k, !k.equals("sai"), CanvasSize.known(k));
        assertFalse(CanvasSize.known(""));
        assertTrue(CanvasSize.known("sai2"));
    }
}

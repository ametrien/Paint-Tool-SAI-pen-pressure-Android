package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class WindowsFontsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** A font header with these table tags (enough for isTrueType). */
    static byte[] font(int version, String... tables) {
        ByteBuffer b = ByteBuffer.allocate(12 + 16 * tables.length);
        b.putInt(version).putShort((short) tables.length).putShort((short) 0).putInt(0);
        for (String t : tables) b.put(t.getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(0).putInt(0).putInt(0);
        return b.array();
    }

    static final byte[] TRUETYPE = font(0x00010000, "cmap", "glyf", "head", "loca");
    static final byte[] CFF = font(0x4f54544f, "CFF ", "cmap", "head");

    File write(File dir, String name, byte[] data) throws Exception {
        File f = new File(dir, name);
        Files.write(f.toPath(), data);
        return f;
    }

    @Test
    public void tellsTrueTypeFromCff() throws Exception {
        File d = tmp.newFolder();
        assertTrue(WindowsFonts.isTrueType(write(d, "Roboto-Regular.ttf", TRUETYPE)));
        assertFalse(WindowsFonts.isTrueType(write(d, "NotoSerifCJK.otf", CFF)));
        /* CFF under a .ttf name is still CFF */
        assertFalse(WindowsFonts.isTrueType(write(d, "odd.ttf", font(0x00010000, "CFF ", "cmap"))));
        assertFalse(WindowsFonts.isTrueType(write(d, "empty.ttf", new byte[0])));
        assertFalse(WindowsFonts.isTrueType(write(d, "fonts.xml", "<xml/>".getBytes())));
    }

    @Test
    public void aCollectionIsJudgedByItsFirstFont() throws Exception {
        File d = tmp.newFolder();
        byte[] inner = TRUETYPE;
        ByteBuffer ttc = ByteBuffer.allocate(16 + inner.length);
        ttc.putInt(0x74746366).putInt(0x00010000).putInt(1).putInt(16).put(inner);
        assertTrue(WindowsFonts.isTrueType(write(d, "a.ttc", ttc.array())));
        ByteBuffer cffTtc = ByteBuffer.allocate(16 + CFF.length);
        cffTtc.putInt(0x74746366).putInt(0x00010000).putInt(1).putInt(16).put(CFF);
        assertFalse(WindowsFonts.isTrueType(write(d, "NotoSansCJK-Regular.ttc", cffTtc.array())));
    }

    @Test
    public void linksTrueTypeFontsAndWinesTahoma() throws Exception {
        File device = tmp.newFolder("system", "fonts");
        File wine = tmp.newFolder("wine", "fonts");
        File fonts = new File(tmp.getRoot(), "drive_c/windows/Fonts");
        write(device, "Roboto-Regular.ttf", TRUETYPE);
        write(device, "NotoSansCJK-Regular.ttc", CFF);
        File tahoma = write(wine, "tahoma.ttf", TRUETYPE);

        WindowsFonts.Result r = WindowsFonts.sync(fonts, device, tahoma);
        assertEquals(2, r.linked);
        assertEquals(1, r.skipped);
        assertTrue(Files.isSymbolicLink(new File(fonts, "Roboto-Regular.ttf").toPath()));
        assertEquals(tahoma.toPath(), Files.readSymbolicLink(new File(fonts, "tahoma.ttf").toPath()));
        assertFalse(new File(fonts, "NotoSansCJK-Regular.ttc").exists());

        /* the next start changes nothing */
        r = WindowsFonts.sync(fonts, device, tahoma);
        assertEquals(0, r.linked);
        assertEquals(2, r.kept);
    }

    @Test
    public void aRealFileIsNeverTouched() throws Exception {
        File device = tmp.newFolder("system", "fonts");
        File fonts = tmp.newFolder("Fonts");
        write(device, "Roboto-Regular.ttf", TRUETYPE);
        write(fonts, "roboto-regular.ttf", new byte[] {7});   /* the person's own */
        write(fonts, "MyFont.ttf", new byte[] {8});

        WindowsFonts.Result r = WindowsFonts.sync(fonts, device, null);
        assertEquals(0, r.linked);
        assertFalse(Files.isSymbolicLink(new File(fonts, "roboto-regular.ttf").toPath()));
        assertEquals(1, Files.readAllBytes(new File(fonts, "roboto-regular.ttf").toPath()).length);
        assertTrue(new File(fonts, "MyFont.ttf").isFile());
    }

    @Test
    public void goneFontsLoseTheirLinksOthersLinksStay() throws Exception {
        File device = tmp.newFolder("system", "fonts");
        File elsewhere = tmp.newFolder("elsewhere");
        File fonts = tmp.newFolder("Fonts");
        File old = write(device, "Old.ttf", TRUETYPE);
        WindowsFonts.sync(fonts, device, null);
        assertTrue(Files.isSymbolicLink(new File(fonts, "Old.ttf").toPath()));
        Files.createSymbolicLink(new File(fonts, "Theirs.ttf").toPath(), new File(elsewhere, "x.ttf").toPath());

        Files.delete(old.toPath());                 /* an Android update took it away */
        WindowsFonts.Result r = WindowsFonts.sync(fonts, device, null);
        assertEquals(1, r.removed);
        assertFalse(Files.isSymbolicLink(new File(fonts, "Old.ttf").toPath()));
        assertTrue(Files.isSymbolicLink(new File(fonts, "Theirs.ttf").toPath()));
    }
}

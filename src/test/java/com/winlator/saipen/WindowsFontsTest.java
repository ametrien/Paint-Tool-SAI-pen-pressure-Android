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

    /** A cmap with one format 4 subtable mapping first..last (plus the 0xFFFF end segment). */
    static byte[] cmap(int first, int last) {
        ByteBuffer b = ByteBuffer.allocate(4 + 8 + 14 + 4 * 2 + 2 + 4 * 2 + 4 * 2);
        b.putShort((short) 0).putShort((short) 1);
        b.putShort((short) 3).putShort((short) 1).putInt(12);
        b.putShort((short) 4).putShort((short) 0).putShort((short) 0);
        b.putShort((short) 4).putShort((short) 0).putShort((short) 0).putShort((short) 0);   /* 2 segments */
        b.putShort((short) last).putShort((short) 0xffff);                                  /* ends */
        b.putShort((short) 0);
        b.putShort((short) first).putShort((short) 0xffff);                                 /* starts */
        b.putShort((short) 0).putShort((short) 1);                                          /* deltas */
        b.putShort((short) 0).putShort((short) 0);                                          /* range offsets */
        return b.array();
    }

    /** A font header with these table tags; its cmap (if any) maps first..last. */
    static byte[] font(int version, int first, int last, String... tables) {
        byte[] cmap = cmap(first, last);
        int head = 12 + 16 * tables.length;
        ByteBuffer b = ByteBuffer.allocate(head + cmap.length);
        b.putInt(version).putShort((short) tables.length).putShort((short) 0).putInt(0);
        for (String t : tables) {
            b.put(t.getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(0);
            if (t.equals("cmap")) b.putInt(head).putInt(cmap.length);
            else b.putInt(0).putInt(0);
        }
        b.put(cmap);
        return b.array();
    }

    static byte[] font(int version, String... tables) {
        return font(version, 0x20, 0x7e, tables);
    }

    /** The same font with every table offset moved by `by`. */
    static byte[] shifted(byte[] font, int by) {
        ByteBuffer b = ByteBuffer.wrap(font.clone());
        int n = b.getShort(4);
        for (int i = 0; i < n; i++) {
            int at = 12 + 16 * i + 8;
            if (b.getInt(at) != 0) b.putInt(at, b.getInt(at) + by);
        }
        return b.array();
    }

    static final byte[] TRUETYPE = font(0x00010000, "cmap", "glyf", "head", "loca");
    static final byte[] CFF = font(0x4f54544f, "CFF ", "cmap", "head");

    @Test
    public void fontsForThePersonsLanguagesToo() throws Exception {
        File device = tmp.newFolder("system", "fonts");
        File fonts = tmp.newFolder("Fonts");
        write(device, "Roboto-Regular.ttf", TRUETYPE);
        /* kana up to the kanji 日 (U+65E5), no Latin letters */
        write(device, "JapaneseOnly.ttf", font(0x00010000, 0x3000, 0x9fff, "cmap", "glyf"));

        WindowsFonts.Result en = WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en", "es"));
        assertEquals(1, en.linked);
        assertFalse(new File(fonts, "JapaneseOnly.ttf").exists());

        WindowsFonts.Result ja = WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en", "ja-JP"));
        assertEquals(1, ja.linked);                 /* Japanese added, Roboto kept */
        assertEquals(1, ja.kept);
        assertTrue(Files.isSymbolicLink(new File(fonts, "JapaneseOnly.ttf").toPath()));

        /* back to English: the Japanese link goes */
        assertEquals(1, WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en", "es")).removed);
        assertFalse(Files.isSymbolicLink(new File(fonts, "JapaneseOnly.ttf").toPath()));
    }

    @Test
    public void cyrillicOnlyForCyrillicLanguages() throws Exception {
        File d = tmp.newFolder();
        File cyr = write(d, "CyrillicOnly.ttf", font(0x00010000, 0x0400, 0x04ff, "cmap", "glyf"));
        assertFalse(WindowsFonts.isTrueType(cyr, WindowsFonts.scriptsFor(java.util.Arrays.asList("en", "fr"))));
        assertTrue(WindowsFonts.isTrueType(cyr, WindowsFonts.scriptsFor(java.util.Arrays.asList("en", "bg_BG"))));
        /* Japanese wants kana AND kanji: a kana-only font is not enough */
        File kana = write(d, "KanaOnly.ttf", font(0x00010000, 0x3040, 0x30ff, "cmap", "glyf"));
        assertFalse(WindowsFonts.isTrueType(kana, WindowsFonts.scriptsFor(java.util.Arrays.asList("ja"))));
        assertEquals(0, WindowsFonts.scriptsFor(java.util.Arrays.asList("en", "es", "vi", "xx", null)).size());
    }

    @Test
    public void aFontWithoutLatinLettersIsLeftOut() throws Exception {
        /* THE TRAP 1: Arabic, Bengali, emoji or digits only gave squares in SAI */
        File d = tmp.newFolder();
        assertFalse(WindowsFonts.isTrueType(write(d, "NotoNaskhArabic-Regular.ttf",
            font(0x00010000, 0x0600, 0x06ff, "cmap", "glyf"))));
        assertFalse(WindowsFonts.isTrueType(write(d, "AndroidClock.ttf",
            font(0x00010000, 0x30, 0x3a, "cmap", "glyf"))));
        /* capitals only is not enough either */
        assertFalse(WindowsFonts.isTrueType(write(d, "CapsOnly.ttf",
            font(0x00010000, 0x41, 0x5a, "cmap", "glyf"))));
        assertFalse(WindowsFonts.isTrueType(write(d, "NoCmap.ttf", font(0x00010000, "glyf", "head"))));
    }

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
        byte[] inner = shifted(TRUETYPE, 16);   /* a collection's offsets count from the file's start */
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

    @Test
    public void ownFontsFromSaiDrawingsFonts() throws Exception {
        /* #20: Documents/SAI Drawings/Fonts, F:\\Fonts in SAI */
        File device = tmp.newFolder("system", "fonts");
        File own = tmp.newFolder("SAI Drawings", "Fonts");
        File fonts = tmp.newFolder("Fonts");
        write(device, "Roboto-Regular.ttf", font(0x00010000, 0x20, 0x7e, "cmap", "glyf", "head"));
        File mine = write(own, "Roboto-Regular.ttf", TRUETYPE);          /* same name: own wins */
        write(own, "JapaneseOnly.ttf", font(0x00010000, 0x3000, 0x9fff, "cmap", "glyf"));   /* no letter check */
        write(own, "Fancy.otf", CFF);                                     /* SAI can't read CFF */
        write(own, "readme.txt", "free for personal use".getBytes());
        File pack = new File(own, "Pack/ttf");
        pack.mkdirs();
        write(pack, "Deep.ttf", TRUETYPE);                                /* two folders down: in */
        File tooDeep = new File(own, "a/b/c");
        tooDeep.mkdirs();
        write(tooDeep, "TooDeep.ttf", TRUETYPE);

        WindowsFonts.Result r = WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en"), own);
        assertEquals(3, r.own);
        assertEquals(2, r.ownSkipped);
        assertEquals(mine.toPath(), Files.readSymbolicLink(new File(fonts, "Roboto-Regular.ttf").toPath()));
        assertTrue(Files.isSymbolicLink(new File(fonts, "JapaneseOnly.ttf").toPath()));
        assertTrue(Files.isSymbolicLink(new File(fonts, "Deep.ttf").toPath()));
        assertFalse(new File(fonts, "Fancy.otf").exists());
        assertFalse(new File(fonts, "TooDeep.ttf").exists());

        /* a font taken out of the folder loses its link; the device's Roboto comes back */
        Files.delete(mine.toPath());
        r = WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en"), own);
        assertEquals(2, r.own);
        assertEquals(new File(device, "Roboto-Regular.ttf").toPath(),
            Files.readSymbolicLink(new File(fonts, "Roboto-Regular.ttf").toPath()));

        /* the Fonts folder gone (moved away): its links go, the device's fonts as before */
        Files.move(own.toPath(), new File(tmp.getRoot(), "moved away").toPath());
        r = WindowsFonts.sync(fonts, device, null, java.util.Arrays.asList("en"), own);
        assertEquals(0, r.own);
        assertFalse(Files.isSymbolicLink(new File(fonts, "Deep.ttf").toPath()));
    }
}

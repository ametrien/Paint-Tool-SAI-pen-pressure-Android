package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class OwnFontsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    static final byte[] TRUETYPE = WindowsFontsTest.TRUETYPE;
    static final byte[] CFF = WindowsFontsTest.CFF;
    /* no Latin letters: an own font is wanted anyway */
    static final byte[] KANA = WindowsFontsTest.font(0x00010000, 0x3000, 0x9fff, "cmap", "glyf");

    static byte[] zip(Object... nameThenBytes) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            for (int i = 0; i < nameThenBytes.length; i += 2) {
                z.putNextEntry(new ZipEntry((String) nameThenBytes[i]));
                z.write((byte[]) nameThenBytes[i + 1]);
                z.closeEntry();
            }
        }
        return b.toByteArray();
    }

    @Test
    public void addsTrueTypeAndTellsAboutCff() throws Exception {
        File dir = new File(tmp.getRoot(), "SAI Drawings/Fonts");
        OwnFonts.Added a = new OwnFonts.Added();
        OwnFonts.add(dir, "Hand.ttf", new ByteArrayInputStream(TRUETYPE), a);
        OwnFonts.add(dir, "Kana.ttf", new ByteArrayInputStream(KANA), a);
        OwnFonts.add(dir, "Fancy.otf", new ByteArrayInputStream(CFF), a);
        assertEquals(Arrays.asList("Hand.ttf", "Kana.ttf"), a.added);
        assertEquals(Arrays.asList("Fancy.otf"), a.notTrueType);
        assertFalse(new File(dir, "Fancy.otf").exists());
        assertEquals(2, OwnFonts.count(dir));
        /* no half-written leftovers */
        assertEquals(2, dir.listFiles().length);
    }

    @Test
    public void aZipGivesItsFontsFlattened() throws Exception {
        File dir = tmp.newFolder("Fonts");
        OwnFonts.Added a = new OwnFonts.Added();
        OwnFonts.add(dir, "pack.ZIP", new ByteArrayInputStream(zip(
            "Pack/ttf/Pack-Regular.ttf", TRUETYPE,
            "Pack/otf/Pack-Regular.otf", CFF,
            "Pack/OFL.txt", "licence".getBytes(),
            "__MACOSX/Pack/._Pack-Regular.ttf", new byte[] {0},
            "../../evil.ttf", TRUETYPE)), a);
        assertEquals(Arrays.asList("Pack-Regular.ttf", "evil.ttf"), a.added);
        assertEquals(Arrays.asList("Pack-Regular.otf"), a.notTrueType);
        assertTrue(new File(dir, "evil.ttf").isFile());          /* inside the folder, not above it */
        assertFalse(new File(tmp.getRoot(), "evil.ttf").exists());
        assertFalse(new File(dir, "OFL.txt").exists());
    }

    @Test
    public void sameNameIsReplacedAndCountedOnce() throws Exception {
        File dir = tmp.newFolder("Fonts");
        OwnFonts.Added a = new OwnFonts.Added();
        OwnFonts.add(dir, "Hand.ttf", new ByteArrayInputStream(KANA), a);
        OwnFonts.add(dir, "Hand.ttf", new ByteArrayInputStream(TRUETYPE), a);
        assertEquals(1, a.added.size());
        assertEquals(TRUETYPE.length, Files.size(new File(dir, "Hand.ttf").toPath()));
    }

    @Test
    public void countGoesTwoFoldersDeepLikeWindowsFonts() throws Exception {
        File dir = tmp.newFolder("Fonts");
        assertEquals(0, OwnFonts.count(new File(dir, "missing")));
        File deep = new File(dir, "a/b");
        deep.mkdirs();
        Files.write(new File(deep, "Deep.ttf").toPath(), TRUETYPE);
        File tooDeep = new File(dir, "a/b/c");
        tooDeep.mkdirs();
        Files.write(new File(tooDeep, "TooDeep.ttf").toPath(), TRUETYPE);
        Files.write(new File(dir, "Fancy.otf").toPath(), CFF);
        assertEquals(1, OwnFonts.count(dir));
    }

    @Test
    public void names() {
        assertEquals("a.ttf", OwnFonts.baseName("x\\y/a.ttf"));
        assertEquals("", OwnFonts.baseName("x/.."));
        assertTrue(OwnFonts.looksLikeFont("A.TTC"));
        assertFalse(OwnFonts.looksLikeFont("readme.txt"));
    }
}

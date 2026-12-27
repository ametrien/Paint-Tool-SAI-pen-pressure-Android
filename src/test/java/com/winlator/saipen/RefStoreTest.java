package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.List;

public class RefStoreTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File put(File dir, String name, long at) throws Exception {
        dir.mkdirs();
        File f = new File(dir, name);
        assertTrue(f.createNewFile());
        f.setLastModified(at);
        return f;
    }

    @Test
    public void onlyPicturesNewestFirst() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        assertNull(s.shown(null));
        File a = put(dir, "IMG_1.jpg", 1_000_000);
        File b = put(dir, "cat.PNG", 3_000_000);
        File c = put(dir, "pose.webp", 2_000_000);
        put(dir, "notes.txt", 4_000_000);
        put(dir, ".hidden.png", 5_000_000);
        new File(dir, "sub.png").mkdir();
        List<File> l = s.pictures();
        assertEquals(3, l.size());
        assertEquals(b, l.get(0));
        assertEquals(c, l.get(1));
        assertEquals(a, l.get(2));
    }

    @Test
    public void showsTheLastOneShownElseTheNewest() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        File a = put(dir, "a.png", 1_000_000);
        File b = put(dir, "b.png", 2_000_000);
        assertEquals(b, s.shown(null));
        assertEquals(a, s.shown("a.png"));
        assertEquals(b, s.shown("gone.png"));
    }

    @Test
    public void stepsOlderAndNewerAndStopsAtTheEnds() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        File a = put(dir, "a.png", 1_000_000);
        File b = put(dir, "b.png", 2_000_000);
        File c = put(dir, "c.png", 3_000_000);
        assertEquals(b, s.step(c, 1));
        assertEquals(a, s.step(b, 1));
        assertNull(s.step(a, 1));
        assertEquals(c, s.step(b, -1));
        assertNull(s.step(c, -1));
        assertArrayEquals(new int[] {2, 3}, s.place(b));
    }

    @Test
    public void theArrowsGoRoundTheEnds() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        assertNull(s.around(null, 1));
        File a = put(dir, "a.png", 1_000_000);
        File b = put(dir, "b.png", 2_000_000);
        File c = put(dir, "c.png", 3_000_000);
        assertEquals(a, s.around(c, -1));   /* newest, left: to the oldest */
        assertEquals(c, s.around(a, 1));    /* oldest, right: to the newest */
        assertEquals(b, s.around(c, 1));
        assertEquals(c, s.around(c, 0));
    }

    @Test
    public void aPastedPictureGetsItsOwnDatedName() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        File a = s.newFile(5_000_000);
        assertTrue(a.getName().startsWith("pasted ") && a.getName().endsWith(".png"));
        assertTrue(a.createNewFile());
        File b = s.newFile(5_000_000);
        assertFalse(a.equals(b));
        assertTrue(b.getName().endsWith(" (2).png"));
    }

    @Test
    public void removesOnlyFromItsFolder() throws Exception {
        File dir = tmp.newFolder("References");
        RefStore s = new RefStore(dir);
        File other = tmp.newFile("keep.png");
        s.remove(other);
        assertTrue(other.exists());
        File a = put(dir, "a.png", 1_000_000);
        s.remove(a);
        assertFalse(a.exists());
    }

    @Test
    public void takesTheOldInAppPicturesKeepingTheirDates() throws Exception {
        File dir = tmp.newFolder("References");
        File old = tmp.newFolder("reference");
        put(old, "ref-1000000.png", 1_000_000);
        put(old, "ref-2000000.png", 2_000_000);
        RefStore s = new RefStore(dir);
        s.takeOld(old);
        List<File> l = s.pictures();
        assertEquals(2, l.size());
        assertEquals(2_000_000, l.get(0).lastModified());
        assertFalse(old.exists());
    }

    private static String names(RefStore s) {
        StringBuilder b = new StringBuilder();
        for (File f : s.pictures()) b.append(b.length() > 0 ? " " : "").append(f.getName());
        return b.toString();
    }

    @Test
    public void downloadsShowsItsFoldersTooButNotSaisOrHiddenOnes() throws Exception {
        File dl = tmp.newFolder("Download");
        put(dl, "old.jpg", 1_000_000);
        put(new File(dl, "Telegram"), "new.png", 5_000_000);
        put(dl, ".pending-1-half.jpg", 9_000_000);
        put(new File(dl, ".thumbnails"), "t.jpg", 9_000_000);
        put(new File(dl, "brushtex"), "canvas.bmp", 9_000_000);
        put(new File(dl, "sai2/any"), "x.png", 9_000_000);
        put(new File(dl, "sai2"), "SAI2.exe", 9_000_000);
        assertEquals("new.png old.jpg", names(RefStore.downloads(dl)));
        /* SAI unpacked straight into Downloads hides nothing else */
        put(dl, "sai2.exe", 1_000_000);
        assertEquals("new.png old.jpg", names(RefStore.downloads(dl)));
    }

    @Test
    public void downloadsIsNeverChanged() throws Exception {
        File dl = tmp.newFolder("Download");
        File a = put(dl, "a.png", 1_000_000);
        RefStore s = RefStore.downloads(dl);
        assertFalse(s.mayRemove());
        s.remove(a);
        assertTrue(a.exists());
        try {
            s.newFile(1);
            org.junit.Assert.fail();
        }
        catch (IllegalStateException expected) {
            assertEquals(1, dl.list().length);
        }
    }

    @Test
    public void aNewDownloadIsShownElseTheLastOne() throws Exception {
        File dl = tmp.newFolder("Download");
        File a = put(dl, "a.png", 1_000_000), b = put(new File(dl, "in"), "a.png", 2_000_000);
        RefStore s = RefStore.downloads(dl);
        String newest = s.key(s.newest());
        assertEquals("in" + File.separator + "a.png", newest);
        assertEquals(b, s.shownOrNew(null, null));
        assertEquals(a, s.shownOrNew("a.png", newest));
        File c = put(dl, "c.png", 3_000_000);
        s.lookAgain();
        assertEquals(c, s.shownOrNew("a.png", newest));
    }
}

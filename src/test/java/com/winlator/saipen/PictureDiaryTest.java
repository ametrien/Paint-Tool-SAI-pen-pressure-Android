package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class PictureDiaryTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static CanvasTime.Canvas canvas(long first, long last) {
        CanvasTime.Canvas c = new CanvasTime.Canvas();
        c.first = first;
        c.last = last;
        c.strokes = 10;
        c.seconds = 60;
        return c;
    }

    private static void touch(File f, long at) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[] {1});
        assertTrue(f.setLastModified(at));
    }

    @Test
    public void dueSkipsUnsavedHiddenFreshAndUnknown_newestFirst() throws Exception {
        File files = tmp.newFolder();
        PictureDiary d = new PictureDiary(files);
        Map<String, CanvasTime.Canvas> c = new TreeMap<>();
        c.put("old.sai2", canvas(1_000_000, 2_000_000));
        c.put("new.sai2", canvas(3_000_000, 9_000_000));
        c.put("fresh.sai2", canvas(4_000_000, 5_000_000));
        c.put("stale.sai2", canvas(6_000_000, 8_000_000));
        c.put(":NewCanvas1", canvas(7_000_000, 8_000_000));
        c.put("unknown.sai2", canvas(0, 8_000_000));
        c.put("hidden.sai2", canvas(8_000_000, 8_500_000));
        touch(d.picture(4_000_000), 5_000_000);   /* made after the last stroke */
        touch(d.picture(6_000_000), 7_000_000);   /* made before it */
        d.hide(8_000_000);
        assertEquals(Arrays.asList("new.sai2", "stale.sai2", "old.sai2"), d.due(c, 10));
        assertEquals(Arrays.asList("new.sai2"), d.due(c, 1));
    }

    @Test
    public void hideDeletesPictureAndSticksThroughClear() throws Exception {
        File files = tmp.newFolder();
        PictureDiary d = new PictureDiary(files);
        touch(d.picture(5), 1000);
        touch(d.picture(6), 1000);
        d.hide(5);
        assertFalse(d.has(5));
        assertEquals(1, d.count());
        d.clear();
        assertEquals(0, d.count());
        assertTrue(d.hidden().contains(5L));
        d.hide(5);   /* twice is fine */
        assertEquals(1, d.hidden().size());
    }

    @Test
    public void storeDeletesPicsByDrawingAndAll() throws Exception {
        File files = tmp.newFolder();
        RecapStore s = new RecapStore(files);
        touch(s.pic("2027", 123), 1000);
        touch(s.pic("2027-11", 123), 1000);
        touch(s.pic("2027-11", 9123), 1000);
        touch(s.cover("2027-10"), 1000);
        s.deletePics(123);
        assertFalse(s.pic("2027", 123).exists());
        assertFalse(s.pic("2027-11", 123).exists());
        assertTrue(s.pic("2027-11", 9123).exists());
        s.deleteAllPics();
        assertFalse(s.pic("2027-11", 9123).exists());
        assertFalse(s.cover("2027-10").exists());
    }

    @Test
    public void storeDeleteRemovesOnlyThatRecapsPics() throws Exception {
        File files = tmp.newFolder();
        RecapStore s = new RecapStore(files);
        Recap r = new Recap();
        r.kind = Recap.Kind.YEAR;
        r.from = LocalDate.of(2027, 1, 1);
        r.to = LocalDate.of(2027, 11, 30);
        assertTrue(s.save(r));
        touch(s.pic("2027", 1), 1000);
        touch(s.pic("2027-11", 1), 1000);
        s.delete("2027");
        assertFalse(s.pic("2027", 1).exists());
        assertTrue(s.pic("2027-11", 1).exists());
    }

    @Test
    public void picsSurviveWriteAndRead() {
        Recap r = new Recap();
        r.kind = Recap.Kind.MONTH;
        r.from = LocalDate.of(2027, 3, 1);
        r.to = LocalDate.of(2027, 3, 31);
        r.pics.add(new Recap.Pic("a/x.sai2", 111));
        r.pics.add(new Recap.Pic("D:/art/y.sai2", 222));
        Recap back = Recap.read(r.write());
        List<Recap.Pic> p = back.pics;
        assertEquals(2, p.size());
        assertEquals("D:/art/y.sai2", p.get(1).key);
        assertEquals(222, p.get(1).first);
        assertEquals(111, back.firstOf("a/x.sai2"));
        assertEquals(0, back.firstOf("gone.sai2"));
    }
}

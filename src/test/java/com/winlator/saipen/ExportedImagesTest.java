package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.saipen.DrawingIndex.Entry;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class ExportedImagesTest {
    private static final File ROOT = new File("/sd/SAI Drawings");

    private static File f(String path) {
        return new File(ROOT, path);
    }

    private static List<File> files(String... paths) {
        List<File> l = new ArrayList<>();
        for (String p : paths) l.add(f(p));
        return l;
    }

    private static List<String> names(List<File> l) {
        List<String> r = new ArrayList<>();
        for (File x : l) r.add(x.getName());
        return r;
    }

    private static Entry entry(String path) {
        return DrawingIndex.entry(f(path), ROOT);
    }

    @Test
    public void theOwnersPairsMatch() {
        List<File> all = files("sessstace.sai2", "sessstace.png", "whatdidido.sai2", "whatdidido.png",
                               "NewCanvas2noga.sai2", "NewCanvas2noga.png");
        Map<File, List<File>> m = ExportedImages.pair(all, all);
        assertEquals(3, m.size());
        assertEquals(Arrays.asList("sessstace.png"), names(m.get(f("sessstace.sai2"))));
        assertEquals(Arrays.asList("whatdidido.png"), names(m.get(f("whatdidido.sai2"))));
        assertEquals(Arrays.asList("NewCanvas2noga.png"), names(m.get(f("NewCanvas2noga.sai2"))));
    }

    @Test
    public void aNearNameIsNotAMatch() {
        /* the owner's "redrawdemetra2pn.png": not welded on a guess */
        List<File> all = files("redrawdemetra2.sai2", "redrawdemetra2pn.png", "cat.sai2", "cat2.png", "catface.jpg");
        assertTrue(ExportedImages.pair(all, all).isEmpty());
    }

    @Test
    public void anyCaseAndDoubleExtension() {
        List<File> all = files("Cat.sai2", "cat.PNG", "CAT.sai2.jpg");
        Map<File, List<File>> m = ExportedImages.pair(all, all);
        assertEquals(Arrays.asList("cat.PNG", "CAT.sai2.jpg"), names(m.get(f("Cat.sai2"))));
    }

    @Test
    public void severalPicturesPngFirst() {
        List<File> all = files("a.sai2", "a.webp", "a.jpeg", "a.png", "a.bmp", "a.gif", "a.jpg");
        Map<File, List<File>> m = ExportedImages.pair(files("a.sai2"), all);
        assertEquals(Arrays.asList("a.png", "a.jpg", "a.jpeg", "a.webp", "a.bmp", "a.gif"), names(m.get(f("a.sai2"))));
    }

    @Test
    public void onlyTheSameFolder() {
        List<File> all = files("Cats/tom.sai2", "tom.png", "Cats/old/tom.png", "Cats/tom.png");
        Map<File, List<File>> m = ExportedImages.pair(all, all);
        assertEquals(1, m.size());
        assertEquals(Arrays.asList(f("Cats/tom.png")), m.get(f("Cats/tom.sai2")));
    }

    @Test
    public void notPicturesAndNotSources() {
        /* a .tga or .txt is no picture to share; a .png is no source */
        List<File> all = files("a.sai2", "a.tga", "a.txt", "a.mp4", "b.png", "b.jpg");
        assertTrue(ExportedImages.pair(all, all).isEmpty());
    }

    @Test
    public void psdAndSaiAreSourcesToo() {
        List<File> all = files("a.psd", "a.png", "b.sai", "b.jpg");
        Map<File, List<File>> m = ExportedImages.pair(all, all);
        assertEquals(Arrays.asList("a.png"), names(m.get(f("a.psd"))));
        assertEquals(Arrays.asList("b.jpg"), names(m.get(f("b.sai"))));
    }

    @Test
    public void loneSourceHasNoEntry() {
        List<File> all = files("a.sai2", "b.png");
        assertNull(ExportedImages.pair(all, all).get(f("a.sai2")));
    }

    @Test
    public void cardsLeaveOutPairedPicturesOnly() {
        List<Entry> all = Arrays.asList(entry("a.sai2"), entry("a.png"), entry("lone.png"),
                                        entry("redrawdemetra2.sai2"), entry("redrawdemetra2pn.png"));
        List<File> fs = new ArrayList<>();
        for (Entry e : all) fs.add(e.file);
        Map<File, List<File>> m = ExportedImages.pair(fs, fs);
        List<String> shown = new ArrayList<>();
        for (Entry e : ExportedImages.cards(all, m, Collections.emptySet())) shown.add(e.file.getName());
        assertEquals(Arrays.asList("a.sai2", "lone.png", "redrawdemetra2.sai2", "redrawdemetra2pn.png"), shown);
    }

    @Test
    public void hidingTheDrawingKindGivesThePictureItsCardBack() {
        List<Entry> all = Arrays.asList(entry("a.sai2"), entry("a.png"));
        List<File> fs = Arrays.asList(all.get(0).file, all.get(1).file);
        Map<File, List<File>> m = ExportedImages.pair(fs, fs);
        List<Entry> c = ExportedImages.cards(all, m, new HashSet<>(Arrays.asList("sai2")));
        assertEquals(2, c.size());
    }

    @Test
    public void mimeTypes() {
        assertEquals("image/png", ExportedImages.mime(f("a.PNG")));
        assertEquals("image/jpeg", ExportedImages.mime(f("a.jpeg")));
        assertEquals("image/jpeg", ExportedImages.mime(f("a.jpg")));
        assertEquals("image/webp", ExportedImages.mime(f("a.webp")));
        assertEquals("image/bmp", ExportedImages.mime(f("a.bmp")));
        assertEquals("application/octet-stream", ExportedImages.mime(f("a.sai2")));
    }

    @Test
    public void olderThanTheDrawing() {
        assertTrue(ExportedImages.older(1_000_000, 1_000_000 + 61_000));
        assertFalse(ExportedImages.older(1_000_000, 1_000_000 + 30_000));
        assertFalse(ExportedImages.older(2_000_000, 1_000_000));
        assertFalse(ExportedImages.older(0, 1_000_000));
    }

    /* ---- time ---- */

    private static CanvasTime.Session sitting(long start, long end, int strokes, double seconds) {
        CanvasTime.Session s = new CanvasTime.Session();
        s.start = start;
        s.end = end;
        s.strokes = strokes;
        s.seconds = seconds;
        return s;
    }

    private static CanvasTime.Canvas canvas(int earlierStrokes, double earlierSeconds, CanvasTime.Session... ss) {
        CanvasTime.Canvas c = new CanvasTime.Canvas();
        c.strokes = earlierStrokes;
        c.seconds = earlierSeconds;
        for (CanvasTime.Session s : ss) {
            c.sessions.add(s);
            c.strokes += s.strokes;
            c.seconds += s.seconds;
            if (c.first == 0 || s.start < c.first) c.first = s.start;
            c.last = Math.max(c.last, s.end);
        }
        return c;
    }

    @Test
    public void exportCopyIsCountedOnce() {
        /* the drawing: two sittings; the export copied both to x.png, and the
           second went on there (strokes after the export) */
        CanvasTime.Canvas sai2 = canvas(0, 0, sitting(1000, 2000, 10, 60), sitting(5000, 6000, 5, 30));
        CanvasTime.Canvas png = canvas(0, 0, sitting(1000, 2000, 10, 60), sitting(5000, 7000, 8, 50));
        CanvasTime.Canvas m = ExportedImages.mergedTime(sai2, Arrays.asList(png));
        assertEquals(18, m.strokes);
        assertEquals(110, m.seconds, 1e-9);
        assertEquals(2, m.sessions.size());
        assertEquals(1000, m.first);
        assertEquals(7000, m.last);
    }

    @Test
    public void laterSittingsUnderEitherNameAddUp() {
        CanvasTime.Canvas sai2 = canvas(0, 0, sitting(1000, 2000, 10, 60), sitting(9000, 9500, 3, 20));
        CanvasTime.Canvas png = canvas(0, 0, sitting(1000, 2000, 10, 60), sitting(5000, 6000, 4, 25));
        CanvasTime.Canvas m = ExportedImages.mergedTime(sai2, Arrays.asList(png));
        assertEquals(17, m.strokes);
        assertEquals(105, m.seconds, 1e-9);
        assertEquals(3, m.sessions.size());
    }

    @Test
    public void earlierTimeIsCopiedNotAdded() {
        CanvasTime.Canvas sai2 = canvas(7, 100);
        CanvasTime.Canvas png = canvas(7, 100, sitting(5000, 6000, 2, 10));
        CanvasTime.Canvas m = ExportedImages.mergedTime(sai2, Arrays.asList(png));
        assertEquals(9, m.strokes);
        assertEquals(110, m.seconds, 1e-9);
    }

    @Test
    public void foldTimeMovesPngAndBangKeysToTheDrawing() {
        List<File> all = files("Cats/a.sai2", "Cats/a.png", "b.sai2");
        Map<File, List<File>> pics = ExportedImages.pair(all, all);
        Map<String, CanvasTime.Canvas> spent = new java.util.TreeMap<>();
        spent.put("Cats/a.sai2", canvas(0, 0, sitting(1000, 2000, 10, 60)));
        spent.put("Cats/a.png", canvas(0, 0, sitting(1000, 3000, 12, 70)));
        spent.put("Cats/a.png (!)", canvas(0, 0, sitting(8000, 9000, 1, 5)));
        spent.put("b.sai2", canvas(0, 0, sitting(1, 2, 1, 1)));
        Map<String, CanvasTime.Canvas> out = ExportedImages.foldTime(spent, pics,
            x -> DrawingDays.key(DrawingIndex.entry(x, ROOT).folder, x.getName()));
        assertEquals(new HashSet<>(Arrays.asList("Cats/a.sai2", "b.sai2")), out.keySet());
        assertEquals(13, out.get("Cats/a.sai2").strokes);
        assertEquals(75, out.get("Cats/a.sai2").seconds, 1e-9);
        /* the record itself is not changed */
        assertEquals(4, spent.size());
        assertEquals(10, spent.get("Cats/a.sai2").strokes);
    }

    @Test
    public void aPictureNextToTwoDrawingsCountsForTheOneItCameFrom() {
        /* cat.sai2 and cat.psd: the export was made from cat.sai2 (its sitting copied) */
        List<File> all = files("cat.sai2", "cat.psd", "cat.png");
        Map<File, List<File>> pics = ExportedImages.pair(all, all);
        assertEquals(2, pics.size());
        Map<String, CanvasTime.Canvas> spent = new java.util.TreeMap<>();
        spent.put("cat.sai2", canvas(0, 0, sitting(1000, 2000, 10, 60)));
        spent.put("cat.psd", canvas(0, 0, sitting(50_000, 51_000, 4, 20)));
        spent.put("cat.png", canvas(0, 0, sitting(1000, 3000, 12, 70)));
        Map<String, CanvasTime.Canvas> out = ExportedImages.foldTime(spent, pics, x -> x.getName());
        assertEquals(12, out.get("cat.sai2").strokes);
        assertEquals("not the .sai2's strokes too", 4, out.get("cat.psd").strokes);
        assertNull(out.get("cat.png"));
        /* copied from neither: its own */
        spent.put("cat.png", canvas(0, 0, sitting(90_000, 91_000, 2, 5)));
        out = ExportedImages.foldTime(spent, pics, x -> x.getName());
        assertEquals(10, out.get("cat.sai2").strokes);
        assertEquals(4, out.get("cat.psd").strokes);
        assertEquals(2, out.get("cat.png").strokes);
    }

    @Test
    public void pictureTimeWithNoDrawingTime() {
        List<File> all = files("a.sai2", "a.png");
        Map<String, CanvasTime.Canvas> spent = new java.util.TreeMap<>();
        spent.put("a.png", canvas(0, 0, sitting(1000, 2000, 3, 9)));
        Map<String, CanvasTime.Canvas> out = ExportedImages.foldTime(spent, ExportedImages.pair(all, all),
            x -> x.getName());
        assertEquals(3, out.get("a.sai2").strokes);
        assertNull(out.get("a.png"));
    }

    @Test
    public void aPictureKeepsItsOwnTimeForItsCard() {
        /* .sai2 hidden in All drawings: the .png is a card again, with its time */
        List<File> all = files("Cats/a.sai2", "Cats/a.png", "b.png");
        Map<File, List<File>> pics = ExportedImages.pair(all, all);
        Map<String, CanvasTime.Canvas> spent = new java.util.TreeMap<>();
        spent.put("Cats/a.png", canvas(0, 0, sitting(1000, 3000, 12, 70)));
        spent.put("Cats/a.png (!)", canvas(0, 0, sitting(8000, 9000, 1, 5)));
        spent.put("b.png", canvas(0, 0, sitting(1, 2, 1, 1)));
        Map<String, CanvasTime.Canvas> own = ExportedImages.pictureTime(spent, pics,
            x -> DrawingDays.key(DrawingIndex.entry(x, ROOT).folder, x.getName()));
        assertEquals(new HashSet<>(Arrays.asList("Cats/a.png")), own.keySet());
        assertEquals(13, own.get("Cats/a.png").strokes);
    }
}

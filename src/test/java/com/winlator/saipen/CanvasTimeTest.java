package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CanvasTimeTest {
    private static final String SAI = "PaintTool SAI Ver.2 (64bit) Alpha.2026.11.20";

    @Test
    public void keyFromSaisTitle() {
        assertEquals("NewCanvas2noga.sai2", CanvasTime.key(SAI + " - My Computer /  (F:) / NewCanvas2noga.sai2 (*)"));
        assertEquals("NewCanvas2noga.sai2", CanvasTime.key(SAI + " - My Computer /  (F:) / NewCanvas2noga.sai2"));
        assertEquals("comics/page 1/a b.sai2", CanvasTime.key(SAI + " - My Computer / (F:) / comics / page 1 / a b.sai2 (*)"));
        assertEquals(":NewCanvas1", CanvasTime.key(SAI + " - NewCanvas1 (*)"));
        assertNull(CanvasTime.key(SAI));
        assertEquals("C:/x.sai2", CanvasTime.key(SAI + " - My Computer / (C:) / x.sai2"));
        assertEquals("D:/art/x y.sai2", CanvasTime.key(SAI + " - My Computer / Download (D:) / art / x y.sai2 (*)"));
        assertNull("a drive and no file", CanvasTime.key(SAI + " - My Computer / Download (D:)"));
        /* the form the owner's SAI showed (2026-12-02) */
        assertEquals("G:/Pictures/Telegram/sessstace.sai2",
                     CanvasTime.key(SAI + " - G:\\Pictures\\Telegram\\sessstace.sai2 (*)"));
        assertEquals("comics/x.sai2", CanvasTime.key(SAI + " - F:\\comics\\x.sai2"));
        assertNull(CanvasTime.key(SAI + " - G:\\"));
        assertNull(CanvasTime.key("Open"));
        assertNull(CanvasTime.key(null));
    }

    @Test
    public void strokesAndShortPausesCount() {
        CanvasTime t = new CanvasTime();
        t.penDown(100); t.penUp(102, "a.sai2", 1000);        // 2 s
        t.penDown(110); t.penUp(111, "a.sai2", 2000);        // 1 s + 8 s pause
        t.penDown(500); t.penUp(501, "a.sai2", 3000);        // 1 s, the long pause is not drawing
        CanvasTime.Canvas c = t.get("a.sai2");
        assertEquals(3, c.strokes);
        assertEquals(12.0, c.seconds, 0.01);
        assertEquals(1000, c.first);
        assertEquals(3000, c.last);
    }

    @Test
    public void aPauseBetweenTwoDrawingsCountsForNeither() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(1, "a.sai2", 1);
        t.penDown(10); t.penUp(11, "b.sai2", 2);
        assertEquals(1.0, t.get("b.sai2").seconds, 0.01);
    }

    @Test
    public void noDrawingKnownCountsNothing() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(1, null, 1);
        t.penDown(2); t.penUp(3, "a.sai2", 2);
        assertEquals(1.0, t.get("a.sai2").seconds, 0.01);
    }

    @Test
    public void unsavedCanvasMovesToTheFileItIsSavedAs() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, ":NewCanvas1", 1);
        t.titleChanged(":NewCanvas1", "blanket.sai2", 50_000);
        t.fileSaved("blanket.sai2", 52_000);
        assertNull(t.get(":NewCanvas1"));
        assertEquals(10.0, t.get("blanket.sai2").seconds, 0.01);
        /* the next stroke continues the same drawing: its 10 s pause counts, 10 + 10 + 1 */
        t.penDown(20); t.penUp(21, "blanket.sai2", 2);
        assertEquals(21.0, t.get("blanket.sai2").seconds, 0.01);
    }

    @Test
    public void fileWrittenFirstThenTitleMergesToo() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(5, ":NewCanvas1", 1);
        t.fileSaved("x.sai2", 1_000);
        t.titleChanged(":NewCanvas1", "x.sai2", 2_000);
        assertEquals(5.0, t.get("x.sai2").seconds, 0.01);
    }

    @Test
    public void aTabSwitchMovesNothing() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(5, ":NewCanvas1", 1);
        t.titleChanged(":NewCanvas1", "old.sai2", 10_000);   // no file written
        t.fileSaved("old.sai2", 100_000);                     // saved much later
        assertEquals(5.0, t.get(":NewCanvas1").seconds, 0.01);
        assertNull(t.get("old.sai2"));
    }

    @Test
    public void aSavedNewCanvasIsRememberedForTheTimelapse() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(5, ":NewCanvas1", 1);
        t.titleChanged(":NewCanvas1", "hands/hand.sai2", 50_000);
        t.fileSaved("hands/hand.sai2", 51_000);
        assertEquals("hand.sai2", t.savedAs("NewCanvas1", 40_000));
        assertNull(t.savedAs("NewCanvas1", 60_000));      // saved before that session began
        assertNull(t.savedAs("NewCanvas2", 0));
        CanvasTime back = new CanvasTime();
        back.parse(t.serialize());
        assertEquals("hand.sai2", back.savedAs("NewCanvas1", 40_000));
        assertEquals("hand.sai2", TimelapseVideo.titleOf("NewCanvas1", 40_000, back));
        assertEquals("furisode.sai2", TimelapseVideo.titleOf("furisode.sai2", 40_000, back));
        assertEquals("NewCanvas1", TimelapseVideo.titleOf("NewCanvas1", 40_000, null));
    }

    @Test
    public void sessionsSplitOnLongBreaksAndSaiRestarts() {
        CanvasTime t = new CanvasTime();
        long min = 60_000;
        t.penDown(0); t.penUp(2, "a.sai2", 1_000 * min);
        t.penDown(10); t.penUp(11, "a.sai2", 1_005 * min);          // 5 min later: same sitting
        t.penDown(2000); t.penUp(2001, "a.sai2", 1_030 * min);      // 25 min later: a new one
        t.cancel();                                                 // SAI closed
        t.penDown(3000); t.penUp(3001, "a.sai2", 1_032 * min);      // 2 min later, after a restart
        CanvasTime.Canvas c = t.get("a.sai2");
        assertEquals(3, c.sessions.size());
        assertEquals(2, c.sessions.get(0).strokes);
        assertEquals(1_000 * min, c.sessions.get(0).start);
        assertEquals(1_005 * min, c.sessions.get(0).end);
        assertEquals(1, c.sessions.get(2).strokes);
        CanvasTime back = new CanvasTime();
        back.parse(t.serialize());
        CanvasTime.Canvas b = back.get("a.sai2");
        assertEquals(3, b.sessions.size());
        assertEquals(4, b.strokes);
        assertEquals(1_030 * min, b.sessions.get(1).start);
    }

    @Test
    public void aSavedNewCanvasTakesItsSessionsAlong() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(5, ":NewCanvas1", 1_000);
        t.titleChanged(":NewCanvas1", "x.sai2", 50_000);
        t.fileSaved("x.sai2", 51_000);
        assertEquals(1, t.get("x.sai2").sessions.size());
    }

    @Test
    public void fileRoundTrip() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(3, "comics/a b.sai2", 1700000000000L);
        CanvasTime back = new CanvasTime();
        back.parse(t.serialize());
        CanvasTime.Canvas c = back.get("comics/a b.sai2");
        assertEquals(1, c.strokes);
        assertEquals(3.0, c.seconds, 0.01);
        assertEquals(1700000000000L, c.first);
    }

    /* ---- renames (2026-11-27) ---- */

    @Test
    public void saveAsOfASavedDrawingCopiesItsHistory() {
        CanvasTime t = new CanvasTime();
        t.titleChanged(null, "art.sai2", 0);
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        t.titleChanged("art.sai2", "art-v2.sai2", 50_000);
        t.fileSaved("art-v2.sai2", 51_000);
        assertEquals("the new file has the history", 1, t.get("art-v2.sai2").strokes);
        assertEquals("and the old file keeps it", 1, t.get("art.sai2").strokes);
        assertEquals(1, t.get("art-v2.sai2").sessions.size());
        t.penDown(20); t.penUp(21, "art-v2.sai2", 60_000);
        assertEquals(2, t.get("art-v2.sai2").strokes);
        assertEquals(1, t.get("art.sai2").strokes);
    }

    @Test
    public void aSwitchToADocumentOpenBeforeCopiesNothing() {
        CanvasTime t = new CanvasTime();
        t.titleChanged(null, "a.sai2", 0);
        t.titleChanged("a.sai2", "b.sai2", 1_000);      /* b opened */
        t.titleChanged("b.sai2", "a.sai2", 2_000);
        t.fileSaved("b.sai2", 3_000);                   /* not b's Save As: we left it */
        assertEquals(null, t.get("b.sai2"));
        t.penDown(0); t.penUp(10, "a.sai2", 3_000);
        t.titleChanged("a.sai2", "b.sai2", 50_000);     /* back to b, Ctrl+S on it */
        t.fileSaved("b.sai2", 51_000);
        assertEquals(null, t.get("b.sai2"));
        assertEquals(1, t.get("a.sai2").strokes);
    }

    @Test
    public void aSaveAsLongAfterTheSwitchCopiesNothing() {
        CanvasTime t = new CanvasTime();
        t.titleChanged(null, "a.sai2", 0);
        t.penDown(0); t.penUp(10, "a.sai2", 1);
        t.titleChanged("a.sai2", "c.sai2", 50_000);
        t.fileSaved("c.sai2", 50_000 + CanvasTime.MERGE_MS + 1);
        assertEquals(null, t.get("c.sai2"));
    }

    static java.util.Map<String, long[]> files(Object... kv) {
        java.util.Map<String, long[]> m = new java.util.HashMap<>();
        for (int i = 0; i < kv.length; i += 3) m.put((String) kv[i], new long[] {(Long) kv[i + 1], (Long) kv[i + 2]});
        return m;
    }

    @Test
    public void aRenameInAFileManagerIsFollowed() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        assertTrue("its file noted", t.follow(files("art.sai2", 5000L, 777L, "other.sai2", 9000L, 888L)));
        assertTrue(t.follow(files("comics/portrait.sai2", 5000L, 777L, "other.sai2", 9000L, 888L)));
        assertEquals(null, t.get("art.sai2"));
        assertEquals(1, t.get("comics/portrait.sai2").strokes);
        assertFalse("nothing more to do", t.follow(files("comics/portrait.sai2", 5000L, 777L)));
    }

    @Test
    public void aRenameIsOnlyFollowedWhenItIsSure() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        t.penDown(20); t.penUp(21, "busy.sai2", 2000);
        t.follow(files("art.sai2", 5000L, 777L, "busy.sai2", 1L, 2L));
        /* two candidates exactly alike: a copy; nobody guesses */
        t.follow(files("x.sai2", 5000L, 777L, "y.sai2", 5000L, 777L, "busy.sai2", 1L, 2L));
        assertEquals(1, t.get("art.sai2").strokes);
        assertEquals(null, t.get("x.sai2"));
        /* the only match has time of its own: not a rename */
        t.follow(files("busy.sai2", 5000L, 777L));
        assertEquals(1, t.get("art.sai2").strokes);
        assertEquals(1, t.get("busy.sai2").strokes);
        /* saved since (another size): deleted, not renamed */
        t.follow(files("n.sai2", 5100L, 999L, "busy.sai2", 1L, 2L));
        assertEquals(null, t.get("n.sai2"));
    }

    @Test
    public void theFileMarksAreKeptAndOldVersionsSkipThem() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        t.follow(files("art.sai2", 5000L, 777L));
        String text = t.serialize();
        assertTrue(text.contains("@file\tart.sai2\t5000\t777\n"));
        CanvasTime back = new CanvasTime();
        back.parse(text);
        back.follow(files("new.sai2", 5000L, 777L));
        assertEquals(1, back.get("new.sai2").strokes);
        for (String line : text.split("\n"))
            if (line.startsWith("@file")) assertEquals("shorter than a drawing's line", 4, line.split("\t").length);
    }

    /* ---- drawings on another drive (2026-12-02) ---- */

    @Test
    public void otherDrivesAreKeptApartFromF() {
        assertTrue(CanvasTime.isOutside("D:/art/x.sai2"));
        assertFalse(CanvasTime.isOutside("x.sai2"));
        assertFalse(CanvasTime.isOutside(":NewCanvas1"));
        assertFalse(CanvasTime.isOutside("D:/"));
        assertFalse(CanvasTime.isOutside(null));
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        assertEquals(1, t.get("D:/x.sai2").strokes);
        assertEquals(java.util.Collections.singleton("D:/x.sai2"), t.outsideKeys());
        /* survives a save and load */
        CanvasTime back = new CanvasTime();
        back.parse(t.serialize());
        assertEquals(1, back.get("D:/x.sai2").strokes);
    }

    @Test
    public void winlatorsDrivesAndWhereAKeyIs() {
        java.util.Map<Character, String> d = CanvasTime.drives(
            "S:/data/saiD:/storage/emulated/0/DownloadE:/storage/emulated/0F:/storage/emulated/0/Documents/SAI Drawings");
        assertEquals("/storage/emulated/0/Download", d.get('D'));
        assertEquals("/storage/emulated/0", d.get('E'));
        assertEquals("/storage/emulated/0/Documents/SAI Drawings", d.get('F'));
        assertEquals("/storage/emulated/0/Download/art/x.sai2", CanvasTime.pathOf("D:/art/x.sai2", d));
        assertNull("no such drive now", CanvasTime.pathOf("H:/x.sai2", d));
        assertEquals("/storage/emulated/0/Documents/SAI Drawings/comics/x.sai2", CanvasTime.fileOf("comics/x.sai2", d));
        assertEquals("/storage/emulated/0/Download/art/x.sai2", CanvasTime.fileOf("D:/art/x.sai2", d));
        assertNull(CanvasTime.fileOf(":NewCanvas1", d));
        assertTrue(CanvasTime.drives(null).isEmpty());
    }

    @Test
    public void saveAsFromAnotherDriveOntoFMovesTheTime() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        t.titleChanged("D:/x.sai2", "x.sai2", 50_000);
        t.fileSaved("x.sai2", 51_000);
        assertNull("moved, not copied: shown nowhere else", t.get("D:/x.sai2"));
        assertEquals(1, t.get("x.sai2").strokes);
        assertNull("not a new canvas named: nothing for the timelapse", t.savedAs("D:/x.sai2", 0));
        /* the next stroke goes on in the same sitting, on the F: file */
        t.penDown(12); t.penUp(13, "x.sai2", 2000);
        assertEquals(2, t.get("x.sai2").strokes);
        assertEquals(13.0, t.get("x.sai2").seconds, 0.01);
    }

    @Test
    public void switchingToAnFTabThatWasOpenMovesNothing() {
        CanvasTime t = new CanvasTime();
        t.titleChanged(null, "x.sai2", 1);
        t.titleChanged("x.sai2", "D:/x.sai2", 2);
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        t.titleChanged("D:/x.sai2", "x.sai2", 50_000);
        t.fileSaved("x.sai2", 51_000);                         // Ctrl+S on the F: one
        assertEquals(1, t.get("D:/x.sai2").strokes);
        assertNull(t.get("x.sai2"));
    }

    static java.util.Map<String, long[]> gone(String... keys) {
        java.util.Map<String, long[]> m = new java.util.HashMap<>();
        for (String k : keys) m.put(k, new long[0]);
        return m;
    }

    @Test
    public void movedInAFileManagerBySizeAndTime() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        /* noted while still there */
        assertTrue(t.follow(files("a.sai2", 1L, 2L), null, files("D:/x.sai2", 5000L, 777L)));
        java.util.Map<String, String> moved = new java.util.HashMap<>();
        /* now gone; on F: under another name, same size and time */
        assertTrue(t.follow(files("a.sai2", 1L, 2L, "comics/renamed.sai2", 5000L, 777L), moved, gone("D:/x.sai2")));
        assertNull(t.get("D:/x.sai2"));
        assertEquals(1, t.get("comics/renamed.sai2").strokes);
        assertEquals("comics/renamed.sai2", moved.get("D:/x.sai2"));
        assertFalse(t.serialize().contains("D:/x.sai2"));
    }

    @Test
    public void movedInAFileManagerByName() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/art/redraw.sai2", 1000);
        /* never noted (the drive was not known), or the time of change moved */
        t.follow(files("comics/Redraw.sai2", 4000L, 9L, "b.sai2", 1L, 2L), null, gone("D:/art/redraw.sai2"));
        assertNull(t.get("D:/art/redraw.sai2"));
        assertEquals(1, t.get("comics/Redraw.sai2").strokes);
    }

    @Test
    public void movedThenDrawnOnBeforeTheStartScreenSawIt() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        t.penDown(100); t.penUp(101, "x.sai2", 9000);         // drawn on F: after the move
        t.follow(files("x.sai2", 5L, 6L), null, gone("D:/x.sai2"));
        assertNull(t.get("D:/x.sai2"));
        CanvasTime.Canvas c = t.get("x.sai2");
        assertEquals(2, c.strokes);
        assertEquals(1000, c.first);
        assertEquals(9000, c.last);
    }

    @Test
    public void aMoveIsOnlyFollowedWhenItIsSure() {
        CanvasTime t = new CanvasTime();
        /* still there: copied to F:, both are drawings of their own */
        t.penDown(0); t.penUp(10, "D:/kept.sai2", 1000);
        t.follow(files("kept.sai2", 1L, 2L), null, files("D:/kept.sai2", 5L, 6L));
        assertEquals(1, t.get("D:/kept.sai2").strokes);
        assertNull(t.get("kept.sai2"));
        /* the drive not known now (a card taken out): left alone */
        t.penDown(20); t.penUp(21, "H:/card.sai2", 1000);
        t.follow(files("card.sai2", 1L, 2L), null, gone());
        assertEquals(1, t.get("H:/card.sai2").strokes);
        /* two F: files of that name: nobody guesses */
        t.penDown(30); t.penUp(31, "D:/twin.sai2", 1000);
        t.follow(files("a/twin.sai2", 1L, 2L, "b/twin.sai2", 3L, 4L), null, gone("D:/twin.sai2"));
        assertEquals(1, t.get("D:/twin.sai2").strokes);
        /* two gone drawings of one name, one F: file: which one? */
        t.penDown(40); t.penUp(41, "D:/pair.sai2", 1000);
        t.penDown(50); t.penUp(51, "E:/pair.sai2", 1000);
        t.follow(files("pair.sai2", 1L, 2L), null, gone("D:/pair.sai2", "E:/pair.sai2"));
        assertEquals(1, t.get("D:/pair.sai2").strokes);
        assertEquals(1, t.get("E:/pair.sai2").strokes);
        assertNull(t.get("pair.sai2"));
        /* an F: drawing of that name with a past of its own: another drawing */
        t.penDown(60); t.penUp(61, "old.sai2", 500);
        t.penDown(70); t.penUp(71, "D:/old.sai2", 3000);
        t.follow(files("old.sai2", 1L, 2L), null, gone("D:/old.sai2"));
        assertEquals(1, t.get("D:/old.sai2").strokes);
        assertEquals(1, t.get("old.sai2").strokes);
    }

    @Test
    public void otherDrivesAreNotFollowedAsFRenames() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "D:/x.sai2", 1000);
        t.follow(files(), null, files("D:/x.sai2", 5000L, 777L));
        /* the old follow, without other drives: a size-and-time twin on F: takes nothing */
        t.follow(files("y.sai2", 5000L, 777L));
        assertEquals(1, t.get("D:/x.sai2").strokes);
        assertNull(t.get("y.sai2"));
    }

    /* ---- the owner's chain (2026-12-02): new canvas, saved on G:, then onto F: ---- */

    static java.util.function.ToLongFunction<String> times(java.util.Map<String, Long> m) {
        return k -> m.getOrDefault(k, 0L);
    }

    @Test
    public void oldUnsavedLookingKeysOfOtherDrivesAreUpgraded() {
        CanvasTime t = new CanvasTime();
        t.parse(CanvasTime.HEADER + "\n"
            + ":G:\\Pictures\\x.sai2\t3\t30\t1000\t2000\n"
            + "G:/Pictures/x.sai2\t2\t20\t500\t3000\n"
            + ":NewCanvas1\t1\t5\t10\t10\n"
            + "@session\t:G:\\Pictures\\x.sai2\t1000\t2000\t3\t30\n"
            + "@file\t:G:\\Pictures\\x.sai2\t5\t6\n");
        CanvasTime.Canvas c = t.get("G:/Pictures/x.sai2");
        assertEquals(5, c.strokes);
        assertEquals(50.0, c.seconds, 0.01);
        assertEquals(500, c.first);
        assertEquals(3000, c.last);
        assertEquals(1, c.sessions.size());
        assertNull(t.get(":G:\\Pictures\\x.sai2"));
        assertEquals(1, t.get(":NewCanvas1").strokes);
        assertTrue(t.serialize().contains("@file\tG:/Pictures/x.sai2\t5\t6\n"));
    }

    @Test
    public void aNewCanvasSavedOnAnotherDriveThenOntoFKeepsEverything() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.titleChanged(null, ":NewCanvas9", 1);
        t.penDown(0); t.penUp(10, ":NewCanvas9", 1000);
        t.penDown(11); t.penUp(12, ":NewCanvas9", 2000);
        /* Save As onto G:: the title changes, then the file is written */
        t.titleChanged(":NewCanvas9", "G:/Pictures/Telegram/s.sai2", 100_000);
        assertEquals(2, t.get(":NewCanvas9").strokes);
        files.put("G:/Pictures/Telegram/s.sai2", 101_000L);
        t.settle();                                           // SpeedSession's tick: off the pen's path
        t.penDown(20); t.penUp(21, "G:/Pictures/Telegram/s.sai2", 110_000);
        assertNull(t.get(":NewCanvas9"));
        assertEquals(3, t.get("G:/Pictures/Telegram/s.sai2").strokes);
        assertEquals("s.sai2", t.savedAs("NewCanvas9", 0));
        /* then Save As onto F: */
        t.titleChanged("G:/Pictures/Telegram/s.sai2", "s.sai2", 200_000);
        t.fileSaved("s.sai2", 200_500);
        assertNull(t.get("G:/Pictures/Telegram/s.sai2"));
        assertEquals(3, t.get("s.sai2").strokes);
    }

    @Test
    public void aSaveOnAnotherDriveIsSeenWhenSaiCloses() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, ":NewCanvas1", 1000);
        t.titleChanged(":NewCanvas1", "D:/x.sai2", 50_000);
        files.put("D:/x.sai2", 49_000L);                     // written just before the title changed
        t.settle();
        assertEquals(1, t.get("D:/x.sai2").strokes);
    }

    @Test
    public void aPictureOpenedAsAReferenceTakesNothing() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        files.put("G:/DCIM/IMG_1.jpg", 5_000L);              // taken long before
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, ":NewCanvas1", 1000);
        t.titleChanged(":NewCanvas1", "G:/DCIM/IMG_1.jpg", 900_000);
        t.penDown(20); t.penUp(21, "G:/DCIM/IMG_1.jpg", 901_000);
        t.settle();
        assertEquals(1, t.get(":NewCanvas1").strokes);
        assertEquals(1, t.get("G:/DCIM/IMG_1.jpg").strokes);
        /* drawn on the picture, then saved as a drawing onto F:: it comes along */
        t.titleChanged("G:/DCIM/IMG_1.jpg", "redraw.sai2", 950_000);
        t.fileSaved("redraw.sai2", 951_000);
        assertEquals(1, t.get("redraw.sai2").strokes);
        assertNull(t.get("G:/DCIM/IMG_1.jpg"));
    }

    @Test
    public void anFDrawingSavedOnAnotherDriveIsCopied() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        files.put("D:/art.sai2", 60_000L);
        t.titleChanged("art.sai2", "D:/art.sai2", 60_500);
        assertEquals(1, t.get("art.sai2").strokes);
        assertEquals(1, t.get("D:/art.sai2").strokes);
    }

    /* ---- review, 2026-12-02: what must NOT move ---- */

    @Test
    public void aPhotoSavedAMomentAgoAndOpenedTakesNothing() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        files.put("G:/Pictures/Telegram/IMG_2.jpg", 899_000L);   // saved from Telegram just now
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, ":NewCanvas3", 1000);
        t.titleChanged(":NewCanvas3", "G:/Pictures/Telegram/IMG_2.jpg", 900_000);
        t.settle();
        assertEquals(1, t.get(":NewCanvas3").strokes);
        assertNull(t.get("G:/Pictures/Telegram/IMG_2.jpg"));
        assertNull(t.savedAs("NewCanvas3", 0));
    }

    @Test
    public void aDrawingOpenedFromAnotherDriveThenSavedTakesNothing() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        files.put("G:/art/old.sai2", 5_000L);                // there long before
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, ":NewCanvas3", 1000);
        t.titleChanged(":NewCanvas3", "G:/art/old.sai2", 900_000);
        t.settle();
        files.put("G:/art/old.sai2", 905_000L);              // Ctrl+S on it a moment later
        t.settle();
        assertEquals(1, t.get(":NewCanvas3").strokes);
        assertNull(t.get("G:/art/old.sai2"));
    }

    @Test
    public void anFDrawingOpenedAfterOneOnAnotherDriveTakesNothingOnCtrlS() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        files.put("comics/page.sai2", 5_000L);               // an F: drawing from before
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, "G:/art/x.sai2", 1000);
        t.titleChanged("G:/art/x.sai2", "comics/page.sai2", 900_000);
        t.fileSaved("comics/page.sai2", 905_000);           // Ctrl+S on the F: one
        assertEquals(1, t.get("G:/art/x.sai2").strokes);
        assertNull(t.get("comics/page.sai2"));
    }

    @Test
    public void aSaveAsOntoANewFFileStillMovesTheTime() {
        java.util.Map<String, Long> files = new java.util.HashMap<>();
        CanvasTime t = new CanvasTime();
        t.seeFiles(times(files));
        t.penDown(0); t.penUp(10, "G:/art/x.sai2", 1000);
        files.put("x.sai2", 899_500L);                       // written just before the title changed
        t.titleChanged("G:/art/x.sai2", "x.sai2", 900_000);
        t.fileSaved("x.sai2", 900_100);
        assertNull(t.get("G:/art/x.sai2"));
        assertEquals(1, t.get("x.sai2").strokes);
    }

    @Test
    public void aDeletedFileDoesNotJoinAnOlderFDrawingOfTheSameName() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "G:/Download/NewCanvas1.sai2", 100_000);
        /* F: NewCanvas1.sai2 was made long before the G: one was drawn on */
        t.follow(files("NewCanvas1.sai2", 7L, 50_000L), null, gone("G:/Download/NewCanvas1.sai2"));
        assertEquals(1, t.get("G:/Download/NewCanvas1.sai2").strokes);
        assertNull(t.get("NewCanvas1.sai2"));
        /* noted on G: with its time of change; an F: file older than that is another one too */
        CanvasTime u = new CanvasTime();
        u.penDown(0); u.penUp(10, "G:/Download/x.sai2", 100_000);
        u.follow(files(), null, files("G:/Download/x.sai2", 5L, 120_000L));
        u.follow(files("x.sai2", 9L, 110_000L), null, gone("G:/Download/x.sai2"));
        assertEquals(1, u.get("G:/Download/x.sai2").strokes);
        /* moved: the F: file has that time of change or a newer one */
        u.follow(files("x.sai2", 9L, 130_000L), null, gone("G:/Download/x.sai2"));
        assertNull(u.get("G:/Download/x.sai2"));
        assertEquals(1, u.get("x.sai2").strokes);
    }

    /* ---- same names (2026-12-06) ---- */

    @Test
    public void unsavedLeftoversAreNotTheNextNewCanvas() {
        /* drawn on, closed without saving */
        CanvasTime t = new CanvasTime();
        t.titleChanged(null, ":NewCanvas1", 1000);
        t.penDown(0); t.penUp(10, ":NewCanvas1", 1000);
        CanvasTime next = new CanvasTime();
        next.parse(t.serialize());
        assertEquals(1, next.get(":NewCanvas1").strokes);
        /* SAI started again: its new canvas is "NewCanvas1" too */
        next.titleChanged(null, ":NewCanvas1", 500_000);
        assertNull(next.get(":NewCanvas1"));
        next.penDown(100); next.penUp(102, ":NewCanvas1", 500_100);
        next.titleChanged(":NewCanvas1", "cat.sai2", 600_000);
        next.fileSaved("cat.sai2", 600_500);
        assertEquals("only its own stroke", 1, next.get("cat.sai2").strokes);
    }

    @Test
    public void anUnsavedCanvasKeepsItsTimeWithinOneStart() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(1, ":NewCanvas1", 1);
        t.titleChanged(":NewCanvas1", ":NewCanvas2", 2);
        t.titleChanged(":NewCanvas2", ":NewCanvas1", 3);
        t.penDown(5); t.penUp(6, ":NewCanvas1", 4);
        assertEquals(2, t.get(":NewCanvas1").strokes);
        /* SAI closed and started again in the same app run */
        t.cancel();
        t.penDown(10); t.penUp(11, ":NewCanvas1", 100_000);
        assertEquals(1, t.get(":NewCanvas1").strokes);
    }

    private static String detachedOf(CanvasTime t, String key) {
        String hit = null;
        for (String k : t.all().keySet()) {
            if (!CanvasTime.isDetached(k) || !CanvasTime.keyBefore(k).equals(key)) continue;
            assertNull("only one", hit);
            hit = k;
        }
        return hit;
    }

    @Test
    public void aSaveAsOverAnotherDrawingSetsItsTimeApart() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "comics/cat.sai2", 1000);
        CanvasTime s = new CanvasTime();
        s.parse(t.serialize());
        s.penDown(100); s.penUp(101, ":NewCanvas1", 50_000);
        s.penDown(102); s.penUp(103, ":NewCanvas1", 50_100);
        /* SAI asks "replace?", writes the file, then titles it */
        s.fileSaved("comics/cat.sai2", 59_000);
        s.titleChanged(":NewCanvas1", "comics/cat.sai2", 60_000);
        assertEquals("the new drawing's own", 2, s.get("comics/cat.sai2").strokes);
        String apart = detachedOf(s, "comics/cat.sai2");
        assertEquals(1, s.get(apart).strokes);
        /* All drawings lists it as lost, under its name */
        java.util.List<DrawingIndex.Lost> lost = DrawingIndex.lost(
            java.util.Collections.singleton("comics/cat.sai2"), s.all(), java.util.Collections.emptyList());
        assertEquals(1, lost.size());
        assertEquals("cat.sai2", lost.get(0).name);
        assertEquals(apart, lost.get(0).timeKey);
        /* and it lasts: a save and a load, a look at the files */
        CanvasTime back = new CanvasTime();
        back.parse(s.serialize());
        back.follow(files("comics/cat.sai2", 1L, 2L));
        assertEquals(1, back.get(apart).strokes);
        assertFalse(CanvasTime.isOutside(apart));
        assertFalse(CanvasTime.isF(apart));
    }

    @Test
    public void aSaveAsOverAnotherDrawingFromASavedOneSetsItApartToo() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "art-v2.sai2", 1000);
        CanvasTime s = new CanvasTime();
        s.parse(t.serialize());
        /* SAI wrote art-v2.sai2 just before its title named it */
        s.seeFiles(k -> k.equals("art-v2.sai2") ? 59_900L : 0L);
        s.titleChanged(null, "art.sai2", 40_000);
        s.penDown(100); s.penUp(101, "art.sai2", 50_000);
        s.titleChanged("art.sai2", "art-v2.sai2", 60_000);
        s.fileSaved("art-v2.sai2", 60_200);
        assertEquals("a copy of art's history", 1, s.get("art-v2.sai2").strokes);
        assertEquals(1, s.get(detachedOf(s, "art-v2.sai2")).strokes);
    }

    @Test
    public void aDrawingOpenedThenSavedIsNotSetApart() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        CanvasTime s = new CanvasTime();
        s.parse(t.serialize());
        s.seeFiles(k -> k.equals("cat.sai2") ? 1_000L : 0L);
        s.penDown(100); s.penUp(101, ":NewCanvas1", 50_000);
        /* File > Open, then Ctrl+S a moment later: the file was old when opened */
        s.titleChanged(":NewCanvas1", "cat.sai2", 60_000);
        s.fileSaved("cat.sai2", 65_000);
        assertNull(detachedOf(s, "cat.sai2"));
        assertTrue(s.get("cat.sai2").strokes >= 1);
    }

    @Test
    public void aPictureExportedAgainIsNotSetApart() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.titleChanged("cat.sai2", "cat.png", 10_000);
        t.fileSaved("cat.png", 10_500);
        CanvasTime s = new CanvasTime();
        s.parse(t.serialize());
        s.titleChanged(null, "cat.sai2", 100_000);
        s.penDown(100); s.penUp(101, "cat.sai2", 150_000);
        s.titleChanged("cat.sai2", "cat.png", 200_000);
        s.fileSaved("cat.png", 200_100);
        assertNull(detachedOf(s, "cat.png"));
        assertEquals(2, s.get("cat.sai2").strokes);
    }

    /** key, size, time of change, inode */
    static java.util.Map<String, long[]> filesIno(Object... kv) {
        java.util.Map<String, long[]> m = new java.util.HashMap<>();
        for (int i = 0; i < kv.length; i += 4)
            m.put((String) kv[i], new long[] {(Long) kv[i + 1], (Long) kv[i + 2], (Long) kv[i + 3]});
        return m;
    }

    /** key, fingerprint, look */
    static CanvasTime.Reader reader(Object... kv) {
        java.util.Map<String, long[]> m = new java.util.HashMap<>();
        for (int i = 0; i < kv.length; i += 3) m.put((String) kv[i], new long[] {(Long) kv[i + 1], (Long) kv[i + 2]});
        return new CanvasTime.Reader() {
            @Override public long print(String key) {
                long[] v = m.get(key);
                return v == null ? 0 : v[0];
            }
            @Override public long look(String key) {
                long[] v = m.get(key);
                return v == null ? 0 : v[1];
            }
        };
    }

    private static final long LOOK = 0x0F0F_00FF_F0F0_3C3CL;

    @Test
    public void renamedWithANewFileInItsOldPlace() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        java.util.Map<String, String> moved = new java.util.HashMap<>();
        assertTrue(t.follow(filesIno("cat.sai2", 9000L, 888L, 12L, "cat-old.sai2", 5000L, 777L, 11L), moved, null,
                            reader("cat.sai2", 43L, ~LOOK, "cat-old.sai2", 42L, LOOK)));
        assertEquals(1, t.get("cat-old.sai2").strokes);
        assertNull("the new file starts with none", t.get("cat.sai2"));
        assertEquals("cat-old.sai2", moved.get("cat.sai2"));
        /* not known to be the same file (no inode): as before, nothing moves */
        CanvasTime u = new CanvasTime();
        u.penDown(0); u.penUp(10, "cat.sai2", 1000);
        u.follow(files("cat.sai2", 5000L, 777L));
        u.follow(files("cat.sai2", 9000L, 888L, "cat-old.sai2", 5000L, 777L));
        assertEquals(1, u.get("cat.sai2").strokes);
        assertNull(u.get("cat-old.sai2"));
    }

    @Test
    public void twoNamesSwapped() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(1, "a.sai2", 1000);
        t.penDown(10); t.penUp(11, "b.sai2", 2000);
        t.penDown(12); t.penUp(13, "b.sai2", 2001);
        t.follow(filesIno("a.sai2", 100L, 1L, 21L, "b.sai2", 200L, 2L, 22L), null, null, reader());
        t.follow(filesIno("a.sai2", 200L, 2L, 22L, "b.sai2", 100L, 1L, 21L), null, null, reader());
        assertEquals(2, t.get("a.sai2").strokes);
        assertEquals(1, t.get("b.sai2").strokes);
    }

    @Test
    public void copiesAlikeAreToldApartByInode() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "art.sai2", 1000);
        t.follow(filesIno("art.sai2", 5000L, 777L, 31L), null, null, reader());
        /* moved into a folder; a copy that kept the time of change sits next to it */
        t.follow(filesIno("old/art.sai2", 5000L, 777L, 31L, "copy.sai2", 5000L, 777L, 32L), null, null, reader());
        assertEquals(1, t.get("old/art.sai2").strokes);
        assertNull(t.get("copy.sai2"));
    }

    @Test
    public void anotherFileUnderADeletedOnesName() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        /* deleted ... */
        t.follow(filesIno(), null, null, reader());
        assertEquals("still its time, as lost", 1, t.get("cat.sai2").strokes);
        /* ... and another cat.sai2 brought in */
        java.util.Map<String, String> moved = new java.util.HashMap<>();
        t.follow(filesIno("cat.sai2", 6000L, 999L, 11L), moved, null, reader("cat.sai2", 99L, ~LOOK));
        assertNull(t.get("cat.sai2"));
        String apart = detachedOf(t, "cat.sai2");
        assertEquals(1, t.get(apart).strokes);
        assertEquals(apart, moved.get("cat.sai2"));
        /* "Find its file" puts it back by hand */
        assertTrue(t.move(apart, "cat.sai2"));
        assertEquals(1, t.get("cat.sai2").strokes);
    }

    @Test
    public void theSameFileRestoredKeepsItsTime() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        t.follow(filesIno(), null, null, reader());
        /* back from a backup: a new time of change and inode, the same bytes */
        t.follow(filesIno("cat.sai2", 5000L, 123_456L, 77L), null, null, reader("cat.sai2", 42L, LOOK));
        assertEquals(1, t.get("cat.sai2").strokes);
        assertNull(detachedOf(t, "cat.sai2"));
    }

    @Test
    public void drawnOnElsewhereAndBroughtBackKeepsItsTime() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        t.follow(filesIno(), null, null, reader());
        /* other bytes, but it looks almost the same: a few cells changed */
        t.follow(filesIno("cat.sai2", 5600L, 900L, 78L), null, null, reader("cat.sai2", 99L, LOOK ^ 0b1011L));
        assertEquals(1, t.get("cat.sai2").strokes);
        assertNull(detachedOf(t, "cat.sai2"));
        /* noted before fingerprints were kept: as before, it keeps the time */
        CanvasTime u = new CanvasTime();
        u.penDown(0); u.penUp(10, "cat.sai2", 1000);
        u.follow(files("cat.sai2", 5000L, 777L));
        u.follow(files());
        u.follow(filesIno("cat.sai2", 6000L, 999L, 11L), null, null, reader("cat.sai2", 99L, ~LOOK));
        assertEquals(1, u.get("cat.sai2").strokes);
    }

    @Test
    public void changedOutsideSaiWhileThereKeepsItsTime() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        /* edited in place (same inode), then replaced (new inode): nobody can
           tell an edit elsewhere from another file, so as before */
        t.follow(filesIno("cat.sai2", 5100L, 800L, 11L), null, null, reader("cat.sai2", 50L, LOOK));
        t.follow(filesIno("cat.sai2", 9100L, 900L, 12L), null, null, reader("cat.sai2", 60L, ~LOOK));
        assertEquals(1, t.get("cat.sai2").strokes);
        assertNull(detachedOf(t, "cat.sai2"));
    }

    @Test
    public void whatSaiDidIsSaisOwn() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        t.follow(filesIno(), null, null, reader());
        /* SAI saves to that name and draws on it (another SAI start) */
        CanvasTime s = new CanvasTime();
        s.parse(t.serialize());
        s.titleChanged(null, "cat.sai2", 100_000);
        s.penDown(100); s.penUp(101, "cat.sai2", 100_100);
        s.fileSaved("cat.sai2", 100_200);
        s.follow(filesIno("cat.sai2", 7000L, 100_200L, 13L), null, null, reader("cat.sai2", 77L, ~LOOK));
        assertEquals(2, s.get("cat.sai2").strokes);
        assertNull(detachedOf(s, "cat.sai2"));
    }

    @Test
    public void aNameInAnotherCaseJoinsItsFile() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(1, "cat.sai2", 1000);
        t.follow(files("cat.sai2", 5L, 6L));
        /* SAI's title wrote it "Cat.sai2": a key that never had a file */
        t.penDown(10); t.penUp(11, "Cat.sai2", 2000);
        t.follow(files("cat.sai2", 5L, 6L));
        assertNull(t.get("Cat.sai2"));
        assertEquals(2, t.get("cat.sai2").strokes);
        /* a real file "Big.sai2", gone: not into "big.sai2", which has time of its own */
        CanvasTime u = new CanvasTime();
        u.penDown(0); u.penUp(1, "Big.sai2", 1000);
        u.penDown(10); u.penUp(11, "big.sai2", 2000);
        u.follow(files("Big.sai2", 5L, 6L, "big.sai2", 7L, 8L));
        u.follow(files("big.sai2", 7L, 8L));
        assertEquals(1, u.get("Big.sai2").strokes);
        assertEquals(1, u.get("big.sai2").strokes);
    }

    @Test
    public void whatIsKnownOfAFileIsKeptAndOldVersionsSkipIt() {
        CanvasTime t = new CanvasTime();
        t.penDown(0); t.penUp(10, "cat.sai2", 1000);
        t.follow(filesIno("cat.sai2", 5000L, 777L, 11L), null, null, reader("cat.sai2", 42L, LOOK));
        t.follow(filesIno(), null, null, reader());
        String text = t.serialize();
        assertTrue(text, text.contains("@file\tcat.sai2\t5000\t777\n@id\tcat.sai2\t11\t42\n@gone\tcat.sai2\t"));
        assertTrue(text, text.contains("@look\tcat.sai2\t" + LOOK + "\n"));
        for (String line : text.split("\n"))
            if (line.startsWith("@file") || line.startsWith("@id") || line.startsWith("@gone") || line.startsWith("@look"))
                assertTrue(line, line.split("\t").length < 5);
        /* read back, it still knows: another file under the name is set apart */
        CanvasTime back = new CanvasTime();
        back.parse(text);
        back.follow(filesIno("cat.sai2", 6000L, 999L, 12L), null, null, reader("cat.sai2", 99L, ~LOOK));
        assertNull(back.get("cat.sai2"));
        assertEquals(1, back.get(detachedOf(back, "cat.sai2")).strokes);
    }

    @Test
    public void detachedKeys() {
        String k = CanvasTime.detachedKey("comics/cat.sai2", 123);
        assertTrue(CanvasTime.isDetached(k));
        assertEquals("comics/cat.sai2", CanvasTime.keyBefore(k));
        assertEquals("cat.sai2", CanvasTime.nameOf(k));
        assertEquals("x.sai2", CanvasTime.keyBefore("x.sai2"));
        assertFalse(CanvasTime.isDetached(":NewCanvas1"));
        /* SAI's title never makes one: '|' is in no Windows name */
        assertFalse(CanvasTime.isDetached(CanvasTime.key(SAI + " - |1|/x.sai2")));
    }
}

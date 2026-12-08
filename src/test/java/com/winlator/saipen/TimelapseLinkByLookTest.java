package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.saipen.DrawingIndex.Entry;
import com.winlator.saipen.DrawingLibrary.Drawing;
import com.winlator.saipen.DrawingLibrary.Piece;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

/** A drawing and its timelapse stay linked by look when the names part:
 *  the drawing renamed, or a NewCanvas saved under a name nothing saw. But
 *  only a file that was there by the time the timelapse's video was made:
 *  a file put into SAI Drawings later was not drawn in that session
 *  (owner, 2026-12-08: a new file got an unrelated timelapse). */
public class TimelapseLinkByLookTest {
    /** When the timelapses' videos were made: after SAI closed. */
    private static final long MADE = 3_000_000;

    private static DrawingLibrary.Signature look(int shift) {
        int w = 256, h = 256;
        byte[] px = new byte[w * h * 4];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = (y * w + x) * 4;
            boolean ink = Math.abs((x + shift) % w - y) < w / 8;
            px[i] = px[i + 1] = px[i + 2] = (byte) (ink ? 30 : 245);
            px[i + 3] = (byte) 255;
        }
        return DrawingLibrary.Signature.of(px, w, h, w * 4);
    }

    private static Drawing timelapse(String title, long began, DrawingLibrary.Signature end) {
        Drawing d = new Drawing("id-" + title, title, "f-" + title);
        d.pieces.add(new Piece("p.mp4", began, 100, 256, 256, null, end));
        return d;
    }

    private static Entry file(String name, long modified) {
        return new Entry(new File("/d/" + name + ".sai2"), "", name, modified, 1);
    }

    @Test
    public void renamedDrawingFindsItsTimelapseByLook() {
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        Entry pb = file("pb", 2_000_000), other = file("cat", 2_000_000);
        Map<Entry, DrawingLibrary.Signature> looks = new HashMap<>();
        looks.put(pb, look(0));
        looks.put(other, look(128));
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(other, pb), Arrays.asList(tl), looks::get, (d, p) -> MADE);
        assertEquals(pb, m.get(tl));
    }

    @Test
    public void aFileSavedLongBeforeTheTimelapseIsNotIt() {
        Drawing tl = timelapse("NewCanvas2", 10_000_000, look(0));
        Entry old = file("old", 1_000_000);
        boolean[] read = {false};
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(old), Arrays.asList(tl),
            e -> { read[0] = true; return look(0); }, (d, p) -> 20_000_000L);
        assertTrue(m.isEmpty());
        assertEquals(false, read[0]);   // its picture is not even read
    }

    @Test
    public void eachDrawingAtMostOnce() {
        Drawing a = timelapse("NewCanvas1", 1_000_000, look(0));
        Drawing b = timelapse("NewCanvas2", 1_000_000, look(0));
        Entry pb = file("pb", 2_000_000);
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(pb), Arrays.asList(a, b), e -> look(0), (d, p) -> MADE);
        assertEquals(pb, m.get(a));
        assertNull(m.get(b));
    }

    @Test
    public void unreadablePictureLinksNothing() {
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        assertTrue(DrawingIndex.linkByLook(Arrays.asList(file("pb", 2_000_000)), Arrays.asList(tl), e -> null, (d, p) -> MADE).isEmpty());
    }

    @Test
    public void aFileAddedAfterTheVideoWasMadeIsNotIt() {
        // NewCanvas1 was never saved; days later an unrelated file that looks
        // alike (a sketch on white paper) is copied into SAI Drawings
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        long day = 24L * 3600 * 1000;
        Entry added = file("from-pc", MADE + 3 * day);
        boolean[] read = {false};
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(added), Arrays.asList(tl),
            e -> { read[0] = true; return look(0); }, (d, p) -> MADE);
        assertTrue(m.isEmpty());
        assertFalse(read[0]);   // not a candidate at all
    }

    @Test
    public void theNewFileDoesNotTakeItButTheRealOneStillDoes() {
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        Entry real = file("pb", 2_000_000);                 // saved while drawing
        Entry added = file("from-pc", MADE + 60L * 60_000);   // put in an hour later
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(added, real), Arrays.asList(tl),
            e -> look(0), (d, p) -> MADE);
        assertEquals(real, m.get(tl));
    }

    @Test
    public void savedRightAsSaiClosedIsStillIt() {
        // file times are coarse on some storage: a little grace past the video
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        Entry pb = file("pb", MADE + 30_000);
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(pb), Arrays.asList(tl), e -> look(0), (d, p) -> MADE);
        assertEquals(pb, m.get(tl));
    }

    @Test
    public void noKnownVideoTimeLinksNothing() {
        // without knowing when the timelapse ended, any later file could be
        // "it": better no automatic link than a wrong one (Link by hand stays)
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(file("pb", 2_000_000)), Arrays.asList(tl),
            e -> look(0), (d, p) -> 0L);
        assertTrue(m.isEmpty());
    }

    @Test
    public void aFileAddedBetweenTwoSessionsIsNotIt() {
        // drawn on day 1 and on day 5 (unsaved NewCanvas both times); a file
        // put into the folder on day 3 belongs to neither session
        long day = 24L * 3600 * 1000;
        Drawing tl = timelapse("NewCanvas1", 1_000_000, look(0));
        tl.pieces.add(new Piece("p2.mp4", 1_000_000 + 4 * day, 100, 256, 256, null, look(0)));
        Entry added = file("from-pc", 1_000_000 + 2 * day);
        Map<Drawing, Entry> m = DrawingIndex.linkByLook(Arrays.asList(added), Arrays.asList(tl), e -> look(0),
            (d, p) -> p.startedAt + 2 * 3600 * 1000);   // each video made two hours after its session began
        assertTrue(m.isEmpty());
        Entry saved = file("pb", 1_000_000 + 4 * day + 3600 * 1000);   // saved during the day 5 session
        m = DrawingIndex.linkByLook(Arrays.asList(added, saved), Arrays.asList(tl), e -> look(0),
            (d, p) -> p.startedAt + 2 * 3600 * 1000);
        assertEquals(saved, m.get(tl));
    }
}

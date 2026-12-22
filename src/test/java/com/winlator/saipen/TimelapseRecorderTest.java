package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

public class TimelapseRecorderTest {
    private static final long NOW = 1_800_000_000_000L;
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    /** A file of the DLL's folder, written `ago` seconds before NOW. */
    private void file(String name, long ago) throws IOException {
        File f = tmp.newFile(name);
        assertTrue(f.setLastModified(NOW - ago * 1000));
    }

    private String words(long packedAt) {
        return TimelapseRecorder.words(tmp.getRoot().listFiles(), packedAt, NOW);
    }

    @Test
    public void picturesInTheDllsFolder() throws IOException {
        assertEquals("timelapse: no picture yet", words(-1));
        assertEquals("no such folder", "timelapse: no picture yet", TimelapseRecorder.words(null, -1, NOW));
        file("info.txt", 1);
        file("0000000012.frame", 95);
        file("0000000011.frame", 300);
        assertEquals("timelapse: last picture 95 s ago, 2 in its folder", words(-1));
    }

    @Test
    public void onePictureHalfWritten() throws IOException {
        /* the DLL stands still in the middle of one: then the freeze has to do with it.
         * One left from days ago says nothing, so its age is told */
        file("0000000012.frame", 95);
        file("0000000013.tmp", 92);
        assertEquals("timelapse: last picture 95 s ago, one half written 92 s ago, 1 in its folder", words(-1));
    }

    @Test
    public void picturesTakenFromTheFolderCountToo() throws IOException {
        assertEquals("timelapse: last picture 3 s ago", words(NOW - 3999));
        file("0000000012.frame", 1);
        assertEquals("timelapse: last picture 1 s ago, 1 in its folder", words(NOW - 3999));
        assertEquals("a clock set back is no time ago", "timelapse: last picture 0 s ago, 1 in its folder", words(NOW + 5000));
    }

    @Test
    public void inTheRightFolder() throws IOException {
        /* where the DLL writes them, seen from the container */
        File frames = tmp.newFolder(".wine", "drive_c", "sai-timelapse", "frames");
        assertTrue(new File(frames, "0000000001.frame").createNewFile());
        String w = TimelapseRecorder.words(tmp.getRoot());
        assertTrue(w, w.matches("timelapse: last picture \\d s ago, 1 in its folder"));
        assertEquals("before SAI's folder is known", "timelapse: ?", TimelapseRecorder.words(null));
    }
}

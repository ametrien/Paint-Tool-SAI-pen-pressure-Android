package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

/** Stand-in frames say something about speed only if they are like the real ones. */
public class TimelapseStandInTest {
    @Rule public final TemporaryFolder tmp = new TemporaryFolder();

    private TimelapseStandIn standIn(File root) {
        TimelapseStandIn s = new TimelapseStandIn(root);
        s.prepare();
        return s;
    }

    @Test
    public void onlyANumberTurnsThemOn() {
        assertEquals(0, TimelapseStandIn.every(""));
        assertEquals(0, TimelapseStandIn.every("always"));
        assertEquals(0, TimelapseStandIn.every("off -5"));
        assertEquals(1000, TimelapseStandIn.every(" always 1000"));
    }

    @Test
    public void theyReadAndPackLikeAnA4Drawing() throws Exception {
        File root = tmp.newFolder("test");
        TimelapseStandIn s = standIn(root);
        for (int i = 0; i < 4; i++) s.write();
        List<TimelapseFrames.Frame> l = TimelapseFrames.list(TimelapseVideo.framesDir(root));
        assertEquals(4, l.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(i + 1, l.get(i).header.seq);
            assertEquals(1024, l.get(i).header.width);
            assertEquals(724, l.get(i).header.height);
        }
        TimelapsePack.Result r = TimelapsePack.packAll(TimelapseVideo.framesDir(root), tmp.newFolder("packed"));
        double ratio = (double) r.rawBytes / r.packedBytes;
        /* the owner's frames of 2026-12-22: 12.7 to 1 */
        assertTrue("packed " + ratio + " to 1", ratio > 11.5 && ratio < 14);
    }

    @Test
    public void theyNeverPileUpAndNothingStays() throws Exception {
        File root = new File(tmp.getRoot(), "test");
        File old = new File(root, "left/from/before");
        assertTrue(old.mkdirs());
        TimelapseStandIn s = new TimelapseStandIn(root);
        assertNull("not before the pictures are made", s.root());
        s.prepare();
        assertEquals(root, s.root());
        assertFalse(old.exists());
        for (int i = 0; i < TimelapseStandIn.KEEP + 5; i++) s.write();
        assertEquals(TimelapseStandIn.KEEP, TimelapseVideo.countFrames(TimelapseVideo.framesDir(root)));
        Files.write(new File(root, "x").toPath(), new byte[1]);
        s.stop();
        assertFalse(root.exists());
    }
}

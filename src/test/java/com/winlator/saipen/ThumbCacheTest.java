package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;

public class ThumbCacheTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /* the first 8 bytes as on the tablet: a good file, and the damaged one */
    private static final byte[] GOOD = {0, 0x10, 0, 0, 0, 0, 0, 0, (byte) 0xaf, 1};
    private static final byte[] DAMAGED = {0, 0, 0, 0, 0, 0, 0, 0, (byte) 0xb3, 1};

    private File put(File driveC, String name, byte[] bytes) throws Exception {
        File f = new File(driveC, ThumbCache.PATH + "/" + name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), bytes);
        return f;
    }

    @Test public void onlyTheDamagedFileGoes() throws Exception {
        File c = tmp.newFolder();
        File bad = put(c, "144x144/5946.0.ssd", DAMAGED);
        File next = put(c, "144x144/5946.1.ssd", GOOD);
        File other = put(c, "48x48/1CD2.0.ssd", GOOD);
        assertEquals(1, ThumbCache.removeUnreadable(c));
        assertFalse(bad.exists());
        assertTrue(next.exists());
        assertTrue(other.exists());
        assertEquals(0, ThumbCache.removeUnreadable(c));
    }

    @Test public void filesItKnowsNothingAboutStay() throws Exception {
        File c = tmp.newFolder();
        File empty = put(c, "48x48/empty.0.ssd", new byte[0]);
        File cut = put(c, "48x48/cut.0.ssd", new byte[3]);
        File notOurs = put(c, "48x48/notes.txt", DAMAGED);
        assertEquals(0, ThumbCache.removeUnreadable(c));
        assertTrue(empty.exists() && cut.exists() && notOurs.exists());
    }

    @Test public void noCacheYet() throws Exception {
        assertEquals(0, ThumbCache.removeUnreadable(tmp.newFolder()));
    }
}

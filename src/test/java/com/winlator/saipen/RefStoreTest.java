package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.List;

public class RefStoreTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File add(RefStore s, long at) throws Exception {
        File f = s.newFile(at);
        assertTrue(f.createNewFile());
        f.setLastModified(at);
        return f;
    }

    @Test
    public void newestFirstAndAPickedOneComesFirst() throws Exception {
        RefStore s = new RefStore(tmp.getRoot());
        assertNull(s.current());
        File a = add(s, 1_000_000);
        File b = add(s, 2_000_000);
        assertEquals(b, s.current());
        s.pick(a, 1_500_000);   /* a clock behind the newest still wins */
        assertEquals(a, s.current());
        assertEquals(2, s.pictures().size());
    }

    @Test
    public void keepsOnlyTheNewest() throws Exception {
        RefStore s = new RefStore(tmp.getRoot());
        for (int i = 0; i < RefStore.KEEP + 3; i++) add(s, 1_000_000L + i * 1000L);
        s.trim();
        List<File> l = s.pictures();
        assertEquals(RefStore.KEEP, l.size());
        assertEquals(1_000_000L + (RefStore.KEEP + 2) * 1000L, l.get(0).lastModified());
    }

    @Test
    public void sameMomentGetsAnotherName() throws Exception {
        RefStore s = new RefStore(tmp.getRoot());
        File a = add(s, 5_000_000);
        File b = s.newFile(5_000_000);
        assertTrue(!a.equals(b));
    }

    @Test
    public void removesOnlyItsOwn() throws Exception {
        RefStore s = new RefStore(tmp.getRoot());
        File other = tmp.newFile("keep.png");
        s.remove(other);
        assertTrue(other.exists());
        File a = add(s, 1_000_000);
        s.remove(a);
        assertNull(s.current());
    }
}

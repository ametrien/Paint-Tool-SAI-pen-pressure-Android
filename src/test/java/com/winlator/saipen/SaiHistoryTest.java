package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SaiHistoryTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static void write(File f, int size) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[size]);
    }

    private void process(File proc, String pid, String comm) throws Exception {
        File d = new File(proc, pid);
        d.mkdirs();
        Files.write(new File(d, "comm").toPath(), (comm + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private File prefixWithSessions() throws Exception {
        File prefix = tmp.newFolder(".wine");
        File his = new File(prefix, SaiHistory.HISDATA);
        write(new File(his, "20261123.115245.2/a.dat"), 1000);
        write(new File(his, "20261202.204622.2/sub/b.dat"), 500);
        write(new File(his, "notes/keep.txt"), 10);
        write(new File(his, "20261202.204623.2"), 10);      /* a file, not a folder */
        return prefix;
    }

    @Test
    public void namesOfSaisSessionFolders() {
        assertTrue(SaiHistory.isSessionFolder("20261204.192730.1"));
        assertTrue(SaiHistory.isSessionFolder("20261123.115245.2"));
        assertFalse(SaiHistory.isSessionFolder("20261204.192730"));
        assertFalse(SaiHistory.isSessionFolder("settings"));
        assertFalse(SaiHistory.isSessionFolder("2026120.192730.1"));
        assertFalse(SaiHistory.isSessionFolder(null));
    }

    @Test
    public void measuringChangesNothing() throws Exception {
        File prefix = prefixWithSessions();
        File his = new File(prefix, SaiHistory.HISDATA);
        SaiHistory.Size s = SaiHistory.measure(prefix);
        assertEquals(2, s.folders);
        assertEquals(1500, s.bytes);
        assertTrue(new File(his, "20261123.115245.2/a.dat").exists());
        assertTrue(new File(his, "20261202.204622.2/sub/b.dat").exists());
    }

    @Test
    public void clearingTakesOnlySaisSessionFolders() throws Exception {
        File prefix = prefixWithSessions();
        File his = new File(prefix, SaiHistory.HISDATA);
        File proc = tmp.newFolder("proc");
        process(proc, "100", "sai.penpress");

        SaiHistory.Size s = SaiHistory.clear(prefix, proc);

        assertEquals(2, s.folders);
        assertEquals(1500, s.bytes);
        assertFalse(new File(his, "20261123.115245.2").exists());
        assertFalse(new File(his, "20261202.204622.2").exists());
        assertTrue(new File(his, "notes/keep.txt").exists());
        assertTrue(new File(his, "20261202.204623.2").exists());
        assertTrue("hisdata itself stays", his.isDirectory());
        assertEquals(0, SaiHistory.measure(prefix).folders);
    }

    @Test
    public void nothingIsTouchedWhileSaiOrWineRuns() throws Exception {
        File prefix = prefixWithSessions();
        File his = new File(prefix, SaiHistory.HISDATA);
        File proc = tmp.newFolder("proc");
        process(proc, "200", "sai2.exe");
        assertNull(SaiHistory.clear(prefix, proc));
        assertTrue(new File(his, "20261123.115245.2/a.dat").exists());

        File proc2 = tmp.newFolder("proc2");
        process(proc2, "300", "wineserver");
        assertNull(SaiHistory.clear(prefix, proc2));
        assertTrue(new File(his, "20261123.115245.2/a.dat").exists());
    }

    @Test
    public void aLinkInsideIsDeletedNotFollowed() throws Exception {
        File prefix = tmp.newFolder(".wine");
        File his = new File(prefix, SaiHistory.HISDATA);
        File outside = tmp.newFolder("outside");
        write(new File(outside, "precious.sai2"), 10);
        File session = new File(his, "20261130.083744.2");
        session.mkdirs();
        Files.createSymbolicLink(new File(session, "link").toPath(), outside.toPath());

        assertEquals("a link is not counted", 0, SaiHistory.measure(prefix).bytes);
        assertEquals(1, SaiHistory.clear(prefix, tmp.newFolder("proc")).folders);
        assertFalse(session.exists());
        assertTrue(new File(outside, "precious.sai2").exists());
    }

    @Test
    public void noRecoveryDataNothingToDo() throws Exception {
        File prefix = tmp.newFolder(".wine");
        assertEquals(0, SaiHistory.measure(prefix).folders);
        assertEquals(0, SaiHistory.clear(prefix, tmp.newFolder("proc")).folders);
    }

    @Test
    public void megabytesRounded() {
        assertEquals(640, new SaiHistory.Size(120, 640L * 1024 * 1024 + 100).megabytes());
        assertEquals(0, new SaiHistory.Size(1, 0).megabytes());
    }
}

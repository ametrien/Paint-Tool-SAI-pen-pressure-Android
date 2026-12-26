package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.core.EnvVars;
import com.winlator.saipen.CodeCache.Way;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CodeCacheTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final String WHO = "136|1|/sai2.exe|5|7";
    private File root, home, folder, win32u, ntdll, wintab, box64;

    @Before
    public void files() throws IOException {
        root = tmp.newFolder("rootfs");
        home = tmp.newFolder("xuser-1");
        folder = new File(home, CodeCache.FOLDER);
        win32u = file(new File(root, "opt/wine/lib/wine/x86_64-unix/win32u.so"), 100);
        ntdll = file(new File(home, ".wine/drive_c/windows/system32/ntdll.dll"), 200);
        wintab = file(new File(home, ".wine/drive_c/windows/system32/wintab32.dll"), 30);
        box64 = file(new File(root, "usr/local/bin/box64"), 40);
    }

    private static File file(File f, int size) throws IOException {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[size]);
        assertTrue(f.setLastModified(1000000));
        return f;
    }

    private File keep(String program) throws IOException {
        return file(new File(folder, program + "-b2905096c39-1092066842.box64"), 10);
    }

    private Way next(boolean cameUp) throws IOException {
        return CodeCache.next(folder, home, root, WHO, cameUp);
    }

    private void filled() throws IOException {
        assertEquals(Way.FILL, next(true));
        keep("win32u.so");
        keep("ntdll.dll");
        keep("wintab32.dll");
    }

    @Test
    public void filledOnceThenOnlyRead() throws IOException {
        filled();
        for (int i = 0; i < 9; i++) assertEquals(Way.READ, next(true));
        assertEquals(3, CodeCache.kept(folder).size());
    }

    /** win32u.so changed in place: the same size, other bytes. Box64 would not see it. */
    @Test
    public void aChangedFileOfTheSameSize() throws IOException {
        filled();
        assertEquals(Way.READ, next(true));
        assertTrue(win32u.setLastModified(2000000));
        assertEquals(Way.FILL, next(true));
        assertTrue("nothing old is left", CodeCache.kept(folder).isEmpty());
    }

    @Test
    public void changedRightAfterTheStartThatFilled() throws IOException {
        filled();
        assertTrue(ntdll.setLastModified(2000000));
        assertEquals(Way.FILL, next(true));
        assertTrue(CodeCache.kept(folder).isEmpty());
    }

    @Test
    public void anotherBox64() throws IOException {
        filled();
        assertTrue(box64.setLastModified(2000000));
        assertEquals(Way.FILL, next(true));
        assertTrue(CodeCache.kept(folder).isEmpty());
    }

    /** Pen copies its own three before every start; only another Pen brings other ones. */
    @Test
    public void pensOwnFilesAreWrittenAnewEachTime() throws IOException {
        filled();
        assertTrue(wintab.setLastModified(2000000));
        assertEquals(Way.READ, next(true));
        assertEquals("another Pen", Way.FILL, CodeCache.next(folder, home, root, "137|1|/sai2.exe|5|7", true));
        assertTrue(CodeCache.kept(folder).isEmpty());
    }

    @Test
    public void saiDidNotComeUp() throws IOException {
        filled();
        assertEquals(Way.READ, next(true));
        assertEquals(Way.FILL, next(false));
        assertTrue(CodeCache.kept(folder).isEmpty());
    }

    /** Filling works, reading does not: not for ever in turns. */
    @Test
    public void itNeverWorks() throws IOException {
        int fills = 0;
        boolean cameUp = true;
        for (int i = 0; i < 30; i++) {
            Way way = next(cameUp);
            if (way == Way.FILL) {
                fills++;
                keep("win32u.so");
                keep("ntdll.dll");
            }
            cameUp = way != Way.READ;
        }
        assertTrue(fills <= CodeCache.FILLS);
        assertEquals(Way.OFF, next(true));
    }

    @Test
    public void neverFilledForEver() throws IOException {
        int fills = 0;
        for (int i = 0; i < 30; i++) if (next(true) == Way.FILL) fills++;
        assertEquals(CodeCache.FILLS, fills);
        assertEquals(Way.OFF, next(true));
    }

    /** From a folder Pen does not look into: it could not say when that changes. */
    @Test
    public void whatPenDoesNotKnowGoes() throws IOException {
        filled();
        File other = keep("libstranger-2.so.6");
        assertEquals(Way.READ, next(true));
        assertFalse(other.exists());
        assertEquals(3, CodeCache.kept(folder).size());
    }

    @Test
    public void aNoteCutOff() throws IOException {
        filled();
        File note = new File(folder, CodeCache.NOTE);
        byte[] b = Files.readAllBytes(note.toPath());
        Files.write(note.toPath(), java.util.Arrays.copyOf(b, b.length - 5));
        assertNull(CodeCache.Note.read(note));
        assertEquals(Way.FILL, next(true));
        assertTrue(CodeCache.kept(folder).isEmpty());
    }

    @Test
    public void onlyItsOwnFilesAreCleared() throws IOException {
        filled();
        File other = file(new File(folder, "a drawing.sai2"), 5);
        file(new File(folder, "ntdll.dll-1-2.box64.tmp.77.0"), 5);
        CodeCache.clear(folder);
        assertEquals(1, folder.list().length);
        assertTrue(other.exists());
    }

    @Test
    public void whatBox64IsTold() throws IOException {
        EnvVars env = new EnvVars();
        CodeCache.prepare(home, WHO, true, false, true);
        CodeCache.tell(root, env);
        assertEquals("1", env.get("BOX64_DYNACACHE"));
        assertEquals(folder.getPath(), env.get("BOX64_DYNACACHE_FOLDER"));
        keep("win32u.so");
        keep("ntdll.dll");
        env = new EnvVars();
        CodeCache.prepare(home, WHO, true, false, true);
        CodeCache.tell(root, env);
        assertEquals("2", env.get("BOX64_DYNACACHE"));
        env = new EnvVars();
        CodeCache.tell(root, env);
        assertTrue("for one start only", env.isEmpty());
        CodeCache.prepare(home, WHO, false, false, true);
        CodeCache.tell(root, env);
        assertTrue("switched off", env.isEmpty());
        assertEquals(2, CodeCache.kept(folder).size());
        CodeCache.prepare(home, WHO, false, true, true);
        CodeCache.tell(root, env);
        assertTrue("the old way", env.isEmpty());
        assertTrue(CodeCache.kept(folder).isEmpty());
        env.put("BOX64_DYNACACHE", "0");
        CodeCache.prepare(home, WHO, true, false, true);
        CodeCache.tell(root, env);
        assertEquals("the person's own stays", "0", env.get("BOX64_DYNACACHE"));
    }
}

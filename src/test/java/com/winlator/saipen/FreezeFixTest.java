package com.winlator.saipen;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Which Box64 is unpacked, how it gets into place, and what the log says of it. */
public class FreezeFixTest {
    private static final String BUILT_IN = "0.4.4";

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @After public void forget() {
        FreezeFix.started(null);
    }

    /* ---- its name ---- */

    @Test public void oursHasANameOfItsOwn() {
        String ours = FreezeFix.name(BUILT_IN, BUILT_IN);
        assertNotEquals("an update of Pen has to unpack it over Winlator's", BUILT_IN, ours);
        assertTrue(ours, ours.startsWith(BUILT_IN));
        assertEquals("the same every time, or every start unpacks it", ours, FreezeFix.name(BUILT_IN, BUILT_IN));
    }

    @Test public void anotherBox64KeepsItsName() {
        assertEquals("0.3.8", FreezeFix.name("0.3.8", BUILT_IN));
        assertEquals("0.4.5", FreezeFix.name("0.4.5", BUILT_IN));
    }

    /* ---- unpacking ---- */

    private File root() {
        return new File(tmp.getRoot(), "rootfs");
    }

    private File box64() {
        return new File(root(), "usr/local/bin/box64");
    }

    private void old() throws IOException {
        assertTrue(box64().getParentFile().isDirectory() || box64().getParentFile().mkdirs());
        Files.write(box64().toPath(), "the one from before".getBytes(StandardCharsets.UTF_8));
    }

    private static String text(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    /** As TarCompressorUtils unpacks Winlator's archive: folders first, names with "./". `written`: null writes nothing. */
    private FreezeFix.Archive archive(long size, String written) {
        return where -> {
            for (String d : new String[]{"./", "./usr/", "./usr/local/", "./usr/local/bin/"}) {
                File f = new File(root(), d);
                assertEquals("only the program itself goes aside", f, where.put(f, 0));
                assertTrue(f.isDirectory() || f.mkdirs());
            }
            File to = where.put(new File(root(), "./usr/local/bin/box64"), size);
            try {
                if (written != null) Files.write(to.toPath(), written.getBytes(StandardCharsets.UTF_8));
            }
            catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        };
    }

    private void nothingLeft() {
        assertArrayEquals(new String[]{"box64"}, box64().getParentFile().list());
    }

    @Test public void theNewOneTakesThePlaceOfTheOld() throws IOException {
        old();
        assertTrue(FreezeFix.unpack(archive(3, "new")));
        assertEquals("new", text(box64()));
        nothingLeft();
    }

    @Test public void theFirstOneOfAll() throws IOException {
        assertTrue(FreezeFix.unpack(archive(3, "new")));
        assertEquals("new", text(box64()));
        nothingLeft();
    }

    @Test public void theStorageIsFull() throws IOException {
        old();
        for (String written : new String[]{"ne", "", null}) {
            assertFalse(FreezeFix.unpack(archive(3, written)));
            assertEquals("SAI starts with the one from before", "the one from before", text(box64()));
            nothingLeft();
        }
        assertTrue("and the next start gets it", FreezeFix.unpack(archive(3, "new")));
        assertEquals("new", text(box64()));
    }

    @Test public void theOldOneStaysWholeWhileTheNewOneIsWritten() throws IOException {
        old();
        FreezeFix.unpack(where -> {
            File to = where.put(box64(), 3);
            try {
                assertNotEquals(box64(), to);
                assertEquals("the one from before", text(box64()));
                Files.write(to.toPath(), "new".getBytes(StandardCharsets.UTF_8));
                assertEquals("the one from before", text(box64()));
            }
            catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        assertEquals("new", text(box64()));
    }

    @Test public void anArchiveWithoutIt() throws IOException {
        old();
        assertFalse(FreezeFix.unpack(where -> {}));
        File other = new File(root(), "usr/share/box64");
        assertFalse(FreezeFix.unpack(where -> assertEquals(other, where.put(other, 0))));
        assertEquals("the one from before", text(box64()));
        nothingLeft();
    }

    /* ---- the words ---- */

    @Test public void theReport() {
        assertEquals("in Box64", FreezeFix.words(FreezeFix.name(BUILT_IN, BUILT_IN)));
        assertEquals("NOT in this Box64 (0.4.4)", FreezeFix.words("0.4.4"));
        assertEquals("NOT in this Box64 (0.3.8)", FreezeFix.words(FreezeFix.name("0.3.8", BUILT_IN)));
        assertEquals("not known yet (SAI has not run)", FreezeFix.words(null));
        assertEquals("not known yet (SAI has not run)", FreezeFix.words(""));
    }

    @Test public void theLog() {
        assertEquals("", FreezeFix.note());
        FreezeFix.started(FreezeFix.name(BUILT_IN, BUILT_IN));
        assertEquals("; freeze fix: in Box64", FreezeFix.note());
        FreezeFix.started("0.3.8");
        assertEquals("; freeze fix: NOT in this Box64 (0.3.8)", FreezeFix.note());
    }
}

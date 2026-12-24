package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;

public class WineLookupTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** A library with Wine's bytes in the four places and 0x55 everywhere else. */
    private static byte[] winesLibrary() {
        byte[] lib = new byte[0x30000];
        Arrays.fill(lib, (byte) 0x55);
        for (WineLookup.Edit e : WineLookup.EDITS) System.arraycopy(e.from, 0, lib, e.at, e.from.length);
        return lib;
    }

    private File write(byte[] lib) throws Exception {
        File f = new File(tmp.newFolder(), "ntdll.so");
        Files.write(f.toPath(), lib);
        return f;
    }

    @Test public void changesTheFourPlacesAndNothingElse() throws Exception {
        byte[] before = winesLibrary();
        File f = write(before);
        assertEquals(WineLookup.State.WINES, WineLookup.applyTo(f));
        byte[] after = Files.readAllBytes(f.toPath());
        assertEquals(WineLookup.State.OURS, WineLookup.stateOf(after));
        for (WineLookup.Edit e : WineLookup.EDITS) System.arraycopy(e.from, 0, after, e.at, e.from.length);
        assertArrayEquals(before, after);
    }

    @Test public void theSecondStartLeavesTheFileAlone() throws Exception {
        File f = write(winesLibrary());
        WineLookup.applyTo(f);
        byte[] once = Files.readAllBytes(f.toPath());
        assertTrue(f.setLastModified(1_000_000_000_000L));
        assertEquals(WineLookup.State.OURS, WineLookup.applyTo(f));
        assertEquals(1_000_000_000_000L, f.lastModified());
        assertArrayEquals(once, Files.readAllBytes(f.toPath()));
    }

    /** One byte off in any one place: another Wine, and not a byte is written. */
    @Test public void anotherWineIsLeftAlone() throws Exception {
        for (WineLookup.Edit e : WineLookup.EDITS) {
            byte[] lib = winesLibrary();
            lib[e.at + e.from.length - 1] ^= 1;
            File f = write(lib);
            assertEquals(WineLookup.State.UNKNOWN, WineLookup.applyTo(f));
            assertArrayEquals(lib, Files.readAllBytes(f.toPath()));
        }
    }

    @Test public void aShortFileIsLeftAlone() throws Exception {
        File f = write(new byte[100]);
        assertEquals(WineLookup.State.UNKNOWN, WineLookup.applyTo(f));
        assertEquals(100, f.length());
    }

    @Test public void staysExecutableAndLeavesNoTemporaryFile() throws Exception {
        File f = write(winesLibrary());
        Files.setPosixFilePermissions(f.toPath(), PosixFilePermissions.fromString("rwxrwx--x"));
        WineLookup.applyTo(f);
        assertEquals("rwxrwx--x", PosixFilePermissions.toString(Files.getPosixFilePermissions(f.toPath())));
        assertArrayEquals(new String[] {"ntdll.so"}, f.getParentFile().list());
    }

    /** The jumps written by hand land where they should. */
    @Test public void theCallAndTheJumpLandOnTheRightPlaces() {
        WineLookup.Edit check = WineLookup.EDITS[0], call = WineLookup.EDITS[2];
        assertEquals(0x1ba30, call.at + 5 + int32(call.to, 1));
        int jmp = check.to.length - 6;                   /* e9 rel32, then one nop */
        assertEquals((byte) 0xe9, check.to[jmp]);
        assertEquals(0x1b9b0, check.at + jmp + 5 + int32(check.to, jmp + 1));
        /* the same function the call went to before */
        assertEquals(0x1b9b0, call.at + 5 + int32(call.from, 1));
    }

    private static int int32(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | b[at + 3] << 24;
    }

    @Test public void aStorageThatMindsCaseIsNotTakenForOneThatDoesNot() throws Exception {
        File folder = tmp.newFolder("SAI Drawings");
        boolean macIgnoresCase = new File(folder.getParentFile(), "sai drawings").isDirectory();
        assertEquals(macIgnoresCase, WineLookup.ignoresCase(folder));
        assertFalse(WineLookup.ignoresCase(new File(folder, "not there")));
        assertFalse("no letters, nothing to tell by", WineLookup.ignoresCase(tmp.newFolder("2026")));
    }

    /** SAIPEN_NTDLL=the ntdll.so of the shipped Wine: the places are right in the real file. */
    @Test public void theRealLibrary() throws Exception {
        String real = System.getenv("SAIPEN_NTDLL");
        assumeTrue(real != null);
        assertEquals(WineLookup.State.WINES, WineLookup.applyTo(write(Files.readAllBytes(new File(real).toPath()))));
    }
}

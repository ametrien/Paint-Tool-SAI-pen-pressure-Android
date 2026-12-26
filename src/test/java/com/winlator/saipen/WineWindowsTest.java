package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

public class WineWindowsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** A library with Wine's bytes in the places and 0x55 everywhere else. */
    private static byte[] winesLibrary() {
        byte[] lib = new byte[0x110000];
        Arrays.fill(lib, (byte) 0x55);
        for (WineLookup.Edit e : WineWindows.EDITS) System.arraycopy(e.from, 0, lib, e.at, e.from.length);
        return lib;
    }

    private File write(byte[] lib) throws Exception {
        File f = new File(tmp.newFolder(), "win32u.so");
        Files.write(f.toPath(), lib);
        return f;
    }

    private static byte[] read(File f) throws Exception {
        return Files.readAllBytes(f.toPath());
    }

    /** What WineWindows.apply does with the library; the state it was in. */
    private static WineLookup.State apply(File f, boolean fewer) throws Exception {
        return WineLookup.applyTo(f, WineWindows.EDITS, fewer);
    }

    @Test public void changedForTheShortStartAndBackForTheOldWay() throws Exception {
        byte[] before = winesLibrary();
        File f = write(before);
        assertEquals(WineLookup.State.WINES, apply(f, true));
        byte[] after = read(f);
        assertEquals(WineLookup.State.OURS, WineLookup.stateOf(after, WineWindows.EDITS));
        assertEquals("the second start leaves it alone", WineLookup.State.OURS, apply(f, true));
        assertArrayEquals(after, read(f));
        assertEquals(WineLookup.State.OURS, apply(f, false));
        assertArrayEquals("the old way: Wine's own file again", before, read(f));
        assertEquals(WineLookup.State.WINES, apply(f, false));
        assertArrayEquals(before, read(f));
    }

    /** One byte off in any one place: another Wine, and not a byte is written, either way. */
    @Test public void anotherWineIsLeftAlone() throws Exception {
        for (WineLookup.Edit e : WineWindows.EDITS) {
            byte[] lib = winesLibrary();
            lib[e.at] ^= 1;
            File f = write(lib);
            assertEquals(WineLookup.State.UNKNOWN, apply(f, true));
            assertEquals(WineLookup.State.UNKNOWN, apply(f, false));
            assertArrayEquals(lib, read(f));
        }
    }

    @Test public void aShortFileIsLeftAlone() throws Exception {
        File f = write(new byte[100]);
        assertEquals(WineLookup.State.UNKNOWN, apply(f, true));
        assertEquals(100, f.length());
    }

    /** The jumps written by hand land where they should. */
    @Test public void theJumpsLandOnTheRightPlaces() throws Exception {
        byte[] lib = winesLibrary();
        for (WineLookup.Edit e : WineWindows.EDITS) System.arraycopy(e.to, 0, lib, e.at, e.to.length);
        assertEquals("past the trace", 0x10b75b, target(lib, 0x10beef));
        assertEquals("the region: to our check", 0x10bef4, target(lib, 0x10c408));
        assertEquals("hidden: past update_surface_region", 0x10c5af, target(lib, 0x10bf0f));
        assertEquals("else back, behind the changed bytes", 0x10c408 + 5, target(lib, 0x10bf14));
        assertEquals("the children: to our check", 0x10bf19, target(lib, 0x10c6b7));
        assertEquals("the style", 0x106330, target(lib, 0x10bf32));
        assertEquals("else the function that was called before", 0x108bc0, target(lib, 0x10bf42));
        assertEquals("the owner", 0x108700, target(lib, 0x10c956));
        /* and the ones Wine had there went to the same functions */
        byte[] wines = winesLibrary();
        assertEquals(0x108bc0, target(wines, 0x10c6b7));
        assertEquals(0x108700, target(wines, 0x10c953));
        assertEquals(0x10c677, target(wines, 0x10c95f));
        assertEquals(0x10c677, target(lib, 0x10c962));
        assertEquals(0x10c667, target(wines, 0x10c964));
        assertEquals(0x10c667, target(lib, 0x10c967));
    }

    /** Where the jump or call with a 32-bit distance at `at` goes (one byte of opcode; two: `at` is the second). */
    private static int target(byte[] b, int at) {
        int d = (b[at + 1] & 0xff) | (b[at + 2] & 0xff) << 8 | (b[at + 3] & 0xff) << 16 | b[at + 4] << 24;
        return at + 5 + d;
    }

    @Test public void thePlacesDoNotOverlapAndKeepTheirLength() {
        int end = 0;
        for (WineLookup.Edit e : WineWindows.EDITS) {
            assertTrue(e.at >= end);
            assertEquals(e.from.length, e.to.length);
            end = e.at + e.from.length;
        }
    }

    /** SAIPEN_WIN32U=the win32u.so of the shipped Wine: the places are right in the real file. */
    @Test public void theRealLibrary() throws Exception {
        String real = System.getenv("SAIPEN_WIN32U");
        assumeTrue(real != null);
        byte[] before = Files.readAllBytes(new File(real).toPath());
        File f = write(before);
        assertEquals(WineLookup.State.WINES, apply(f, true));
        assertEquals(WineLookup.State.OURS, apply(f, false));
        assertArrayEquals(before, read(f));
    }
}

package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class WineFontsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private static final String WINLATORS = "[steam.exe]\nBOX64_DYNAREC_BIGBLOCK=0\n\n[*ndp48-x86-x64*]\nBOX64_EXIT=1";
    private static final byte[] LIBRARY = {1, 2, 3};

    private File root;
    private Path rules, freetype, other;

    @Before
    public void files() throws IOException {
        root = tmp.newFolder();
        rules = new File(root, WineFonts.RULES).toPath();
        freetype = new File(root, WineFonts.FREETYPE).toPath();
        other = freetype.resolveSibling(WineFonts.NOT_FREETYPE);
        Files.createDirectories(rules.getParent());
        Files.createDirectories(other.getParent());
        Files.write(rules, WINLATORS.getBytes(StandardCharsets.US_ASCII));
        Files.write(other, LIBRARY);
    }

    private String rulesNow() throws IOException {
        return new String(Files.readAllBytes(rules), StandardCharsets.US_ASCII);
    }

    @Test
    public void theDesktopAndTheHelper() throws IOException {
        assertTrue(WineFonts.addRules(root, WineFonts.DEFAULT));
        assertEquals(WINLATORS + "\n[explorer.exe]\nBOX64_EMULATED_LIBS=libfreetype.so.6\n"
            + "\n[winhandler.exe]\nBOX64_EMULATED_LIBS=libfreetype.so.6\n", rulesNow());
        assertEquals("the name leads to the other library", WineFonts.NOT_FREETYPE, Files.readSymbolicLink(freetype).toString());
        assertTrue(Files.isSameFile(freetype, other));
    }

    /** SAI needs its fonts, and wineboot writes the list SAI reads. */
    @Test
    public void neverSai() {
        for (int without = 0; without <= WineFonts.ALL; without++) {
            assertFalse(WineFonts.rules(without).toLowerCase(java.util.Locale.ROOT).contains("sai"));
            assertFalse("no rule for all programs", WineFonts.rules(without).contains("*"));
        }
        assertFalse(WineFonts.rules(WineFonts.DEFAULT).contains("wineboot"));
        assertTrue(WineFonts.rules(WineFonts.ALL).contains("[wineboot.exe]"));
        assertEquals("", WineFonts.rules(0));
    }

    @Test
    public void everyStartAgain() throws IOException {
        for (int start = 0; start < 3; start++) {
            Files.write(rules, WINLATORS.getBytes(StandardCharsets.US_ASCII));     /* Winlator, at every start */
            assertTrue(WineFonts.addRules(root, WineFonts.DESKTOP));
            assertEquals(WINLATORS + WineFonts.rules(WineFonts.DESKTOP), rulesNow());
        }
        assertEquals(WineFonts.NOT_FREETYPE, Files.readSymbolicLink(freetype).toString());
    }

    /** Only the start it was meant for: the next one may be another program's. */
    @Test
    public void onceOnly() throws IOException {
        WineFonts.prepare(WineFonts.DEFAULT);
        WineFonts.apply(root);
        String once = rulesNow();
        assertEquals(WINLATORS + WineFonts.rules(WineFonts.DEFAULT), once);
        WineFonts.apply(root);
        assertEquals(once, rulesNow());
    }

    @Test
    public void theOldWayTouchesNothing() throws IOException {
        assertTrue(WineFonts.addRules(root, 0));
        assertEquals(WINLATORS, rulesNow());
        assertFalse(Files.exists(freetype, LinkOption.NOFOLLOW_LINKS));
    }

    @Test
    public void aRealFreetypeStaysAndIsUsed() throws IOException {
        Files.write(freetype, new byte[] {9});
        assertFalse(WineFonts.addRules(root, WineFonts.DEFAULT));
        assertEquals(WINLATORS, rulesNow());
        assertTrue(Arrays.equals(new byte[] {9}, Files.readAllBytes(freetype)));
        Files.delete(freetype);
        Files.createSymbolicLink(freetype, Paths.get("libfreetype.so.6.20.1"));
        assertFalse("a link to a real one, too", WineFonts.addRules(root, WineFonts.DEFAULT));
        assertEquals(WINLATORS, rulesNow());
    }

    @Test
    public void withoutTheOtherLibraryNothingChanges() throws IOException {
        Files.delete(other);
        assertFalse(WineFonts.addRules(root, WineFonts.DEFAULT));
        assertEquals(WINLATORS, rulesNow());
        assertFalse(Files.exists(freetype, LinkOption.NOFOLLOW_LINKS));
    }

    @Test
    public void noFileOfRulesIsMade() throws IOException {
        Files.delete(rules);
        assertThrows(IOException.class, () -> WineFonts.addRules(root, WineFonts.DEFAULT));
        assertFalse(Files.exists(rules));
    }

    /** Winlator's own rules say nothing about these programs (in a build: its file is there). */
    @Test
    public void winlatorHasNoRulesForThem() throws IOException {
        Path file = Paths.get("src/main/assets/box64/default.box64rc");
        assumeTrue(Files.isRegularFile(file));
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).toLowerCase(java.util.Locale.ROOT);
        for (String p : new String[] {"explorer", "winhandler", "wineboot"}) assertFalse(p, text.contains(p));
    }
}

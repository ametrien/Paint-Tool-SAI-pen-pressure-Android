package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SaiWakeTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void wakeLogLastLines() throws IOException {
        File f = tmp.newFile("wt_wakelog.txt");
        Files.write(f.toPath(), "[1] a\r\n[2] b\n\n[3] c\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(Arrays.asList("[2] b", "[3] c"), SaiWake.lastLines(f, 2));
        assertEquals(Arrays.asList("[1] a", "[2] b", "[3] c"), SaiWake.lastLines(f, 12));
        assertTrue(SaiWake.lastLines(new File(tmp.getRoot(), "none.txt"), 12).isEmpty());
    }

    /** A fake X window: its class, whether it is shown, its children. */
    private static final class W implements SaiWake.Node {
        final String cls;
        final boolean shown;
        W parent;
        final List<W> kids = new ArrayList<>();

        W(String cls, boolean shown, W... kids) {
            this.cls = cls;
            this.shown = shown;
            for (W k : kids) {
                k.parent = this;
                this.kids.add(k);
            }
        }

        @Override public Object id() { return this; }
        @Override public SaiWake.Node parent() { return parent; }
        @Override public String className() { return cls; }
        @Override public boolean shown() { return shown; }
        @Override public List<W> children() { return kids; }
    }

    @Test
    public void onlySaisMainWindowShownMayBeWoken() {
        W main = new W("sai2.exe", true, new W("", true));
        new W("explorer.exe", false, new W("explorer.exe", true), main);
        assertEquals(SaiWake.State.READY, SaiWake.look(main));
    }

    @Test
    public void anotherSaiWindowOpenIsLeftAlone() {
        /* the licence question, a "save changes?" window, a menu */
        W main = new W("sai2.exe", true);
        new W("explorer.exe", false, main, new W("sai2.exe", true));
        assertEquals(SaiWake.State.OTHER_WINDOW, SaiWake.look(main));
    }

    @Test
    public void hiddenSaiWindowsAndOtherProgramsDoNotCount() {
        W main = new W("sai2.exe", true);
        new W("explorer.exe", false, main, new W("sai2.exe", false), new W("winhandler.exe", true));
        assertEquals(SaiWake.State.READY, SaiWake.look(main));
    }

    @Test
    public void notShownOrNoClass() {
        assertEquals(SaiWake.State.GONE, SaiWake.look(null));
        assertEquals(SaiWake.State.GONE, SaiWake.look(new W("sai2.exe", false)));
        assertEquals(SaiWake.State.NO_CLASS, SaiWake.look(new W("", true)));
        assertEquals(SaiWake.State.NO_CLASS, SaiWake.look(new W(null, true)));
    }

    @Test
    public void mainWindowWithoutParentMayBeWoken() {
        assertEquals(SaiWake.State.READY, SaiWake.look(new W("sai2.exe", true)));
    }

    @Test
    public void wakeLineIsWhatTheDllTakes() {
        /* wintab_core.h: "K " then 1..31 letters and digits, a new token each time */
        String a = SaiWake.wakeLine(1765400000000L, 1);
        String b = SaiWake.wakeLine(1765400000000L, 2);
        assertTrue(a, a.matches("K [0-9A-Za-z]{1,31}"));
        assertTrue(b, b.matches("K [0-9A-Za-z]{1,31}"));
        assertNotEquals(a, b);
        assertTrue(SaiWake.wakeLine(Long.MAX_VALUE, Long.MAX_VALUE).length() - 2 <= 31);
    }

    /** What wh_pack_lost makes, after the code: a byte, then 40 of the program's name. */
    private static java.nio.ByteBuffer lost(int somebody, String program) {
        byte[] b = new byte[41];
        b[0] = (byte) somebody;
        byte[] n = program.getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(n, 0, b, 1, n.length);
        return java.nio.ByteBuffer.wrap(b);
    }

    @Test
    public void whoWasActiveInsteadOfSai() {
        assertEquals("SAI was not active, explorer.exe was", SaiWake.lostWords(lost(1, "explorer.exe")));
        assertEquals("SAI was not active, nothing was", SaiWake.lostWords(lost(0, "")));
        assertEquals("SAI was not active, another program was", SaiWake.lostWords(lost(1, "")));
        /* the report's lines are split at line ends: none may come in with a name */
        assertEquals("SAI was not active, ab was", SaiWake.lostWords(lost(1, "a\nb\u00e9")));
        assertEquals("a short message is no error", "SAI was not active, nothing was", SaiWake.lostWords(java.nio.ByteBuffer.allocate(0)));
    }

    @Test
    public void words() {
        /* never "made active" here: that is only for the DLL's own word (WakeAsk) */
        assertEquals("SAI not made active", SaiWake.words(SaiWake.State.READY));
        assertEquals("another SAI window is open, SAI left as it is", SaiWake.words(SaiWake.State.OTHER_WINDOW));
        assertEquals("the DLL's log beside its status file, and in the report", "wt_wakelog.txt", SaiWake.WAKE_LOG_NAME);
    }
}

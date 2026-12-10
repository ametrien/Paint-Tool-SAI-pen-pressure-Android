package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class DesktopInputTest {
    /** A fake X window: its program, its class, its children, and whether it lost its input. */
    private static final class W implements DesktopInput.Node {
        final Object owner;
        final String cls;
        final List<W> kids = new ArrayList<>();
        boolean disabled;

        W(Object owner, String cls, W... kids) {
            this.owner = owner;
            this.cls = cls;
            this.kids.addAll(Arrays.asList(kids));
        }

        @Override
        public Object owner() {
            return owner;
        }

        @Override
        public String className() {
            return cls;
        }

        @Override
        public List<W> children() {
            return kids;
        }

        @Override
        public void disable() {
            disabled = true;
        }
    }

    private final Object explorer = new Object();
    private final Object sai = new Object();

    @Test
    public void usualOrderOnlyTheDesktopsOwnWindowsLoseInput() {
        W tray = new W(explorer, "explorer.exe");
        W desktop = new W(explorer, "explorer.exe", tray);
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertTrue(desktop.disabled);
        assertTrue(tray.disabled);
        assertEquals(2, r.disabled);
        assertEquals(0, r.kept);
        assertEquals("Wine's desktop shown after 0.4 s, nothing else under it yet (the usual order)",
                     DesktopInput.desktopText(400, r));
    }

    /** issue #14: SAI's windows came first and were cut off from the pen, taps and keys */
    @Test
    public void saisWindowsAlreadyThereKeepTheirInput() {
        W canvas = new W(sai, "");
        W panel = new W(sai, "");
        W saiMain = new W(sai, "sai2.exe", canvas, panel);
        W tray = new W(explorer, "explorer.exe");
        W desktop = new W(explorer, "explorer.exe", tray, saiMain);
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertTrue(desktop.disabled);
        assertTrue(tray.disabled);
        assertFalse(saiMain.disabled);
        assertFalse(canvas.disabled);
        assertFalse(panel.disabled);
        assertEquals(2, r.disabled);
        assertEquals(3, r.kept);
        assertEquals(Integer.valueOf(3), r.keptBy.get("sai2.exe"));
        assertEquals("Wine's desktop shown after 6.2 s, after 3 window(s) of other programs were under it"
                     + " (sai2.exe 3): they keep the pen, taps and keys (0.7.0 and older cut them off)",
                     DesktopInput.desktopText(6200, r));
    }

    /** a window of SAI's that has no class yet is still SAI's: told apart by its program, not its name */
    @Test
    public void aWindowWithoutAClassIsToldApartByItsProgram() {
        W saiEarly = new W(sai, "");
        W desktop = new W(explorer, "explorer.exe", saiEarly);
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertFalse(saiEarly.disabled);
        assertEquals(Integer.valueOf(1), r.keptBy.get("?"));
    }

    @Test
    public void severalProgramsAreCountedEachUnderItsName() {
        Object handler = new Object();
        W desktop = new W(explorer, "explorer.exe",
            new W(sai, "sai2.exe", new W(sai, "")),
            new W(handler, "winhandler.exe"));
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertEquals(3, r.kept);
        assertEquals("{sai2.exe=2, winhandler.exe=1}", r.keptBy.toString());
    }

    /** Wine opens an X connection per thread: explorer's windows from another thread are still its own */
    @Test
    public void explorersOtherThreadsWindowsLoseInputToo() {
        Object explorerThread2 = new Object();
        W button = new W(explorerThread2, "");
        W taskbar = new W(explorerThread2, "explorer.exe", button);
        W saiMain = new W(sai, "sai2.exe");
        W desktop = new W(explorer, "explorer.exe", saiMain, taskbar);
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertTrue(taskbar.disabled);
        assertTrue(button.disabled);
        assertFalse(saiMain.disabled);
        assertEquals(3, r.disabled);
        assertEquals(1, r.kept);
    }

    /** no X client known: explorer.exe windows still lose their input, the rest keeps it */
    @Test
    public void unknownOwnersGoByClassAlone() {
        W tray = new W(null, "explorer.exe");
        W other = new W(null, "");
        W desktop = new W(null, "explorer.exe", tray, other);
        DesktopInput.Result r = DesktopInput.desktopShown(desktop);
        assertTrue(desktop.disabled);
        assertTrue(tray.disabled);
        assertFalse(other.disabled);
        assertEquals(2, r.disabled);
        assertEquals(1, r.kept);
    }

    @Test
    public void saisWindowSaysTheOrder() {
        assertEquals("SAI's window shown after 5.9 s, after Wine's desktop, inside it",
                     DesktopInput.saiText(5900, true, 400));
        assertEquals("SAI's window shown after 1.2 s, before Wine's desktop, not inside it",
                     DesktopInput.saiText(1200, false, -1));
    }

    @Test
    public void startsGrowInPlaceAndOnlyTheNewestAreKept() {
        String s = DesktopInput.withStart(null, "a", false, 3);
        assertEquals("a", s);
        s = DesktopInput.withStart(s, "b", false, 3);
        s = DesktopInput.withStart(s, "b2", true, 3);
        assertEquals("a\nb2", s);
        s = DesktopInput.withStart(s, "c", false, 3);
        s = DesktopInput.withStart(s, "d", false, 3);
        assertEquals("b2\nc\nd", s);
        assertEquals("x", DesktopInput.withStart("", "x", true, 3));
    }
}

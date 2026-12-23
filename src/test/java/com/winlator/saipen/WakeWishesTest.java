package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.saipen.SaiWake.State;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Pen's side and the DLL's together: SAI's start as it is on a tablet, a second a tick. */
public class WakeWishesTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private FakeWakeDll dll;
    private WakeWishes wishes;
    private final List<String> notes = new ArrayList<>();
    private int count;

    @Before
    public void setUp() {
        dll = new FakeWakeDll(new File(tmp.getRoot(), "wt_wakelog.txt"));
        wishes = new WakeWishes(dll, () -> SaiWake.wakeLine(1766500000000L, ++count));
    }

    private void begin(String when, boolean patient) {
        wishes.begin(t -> notes.add(when + ": " + t), patient);
    }

    /** Seconds until the wish is over, at most `max`. */
    private int run(int max) {
        int s = 0;
        while (s < max && wishes.tick()) s++;
        return s;
    }

    /**
     * Issues #14 and #18, and why 0.7.2 did not mend them: SAI not active from
     * its start, our DLL in it only 17 s after its window. Asked once, 3 s
     * after the window, nobody hears it.
     */
    @Test
    public void saiNotActiveAtItsStart() {
        dll.front = FakeWakeDll.NOBODY;
        begin("3 s after SAI's window", true);
        run(14);
        assertFalse(dll.active);
        assertEquals("nothing done yet, nothing claimed", Collections.emptyList(), notes);
        dll.loaded = true;
        run(5);
        assertTrue("SAI takes clicks now", dll.active);
        assertEquals("one wake, however often it was asked", 1, dll.wakes);
        assertEquals(Collections.singletonList("3 s after SAI's window: SAI made active 15 s later (no window was in front)"), notes);
        int asked = dll.sent.size();
        run(100);
        assertEquals("over: not one more", asked, dll.sent.size());
    }

    @Test
    public void saisThreadStillBusyWhenTheDllComes() {
        begin("start", true);
        run(5);
        dll.loaded = true;
        dll.answers = false;
        run(3);
        assertFalse(dll.active);
        assertTrue("in front, but not active: not claimed", notes.isEmpty());
        dll.answers = true;
        run(10);
        assertTrue(dll.active);
        assertEquals(1, notes.size());
    }

    @Test
    public void anEarlierSaisWakeIsNoAnswer() {
        dll.loaded = true;
        begin("the SAI before", true);
        run(5);
        assertEquals(1, notes.size());
        notes.clear();
        dll.loaded = dll.active = false;
        begin("start", true);
        run(30);
        assertEquals(Collections.emptyList(), notes);
        assertFalse(dll.active);
    }

    @Test
    public void penLeftDuringTheStart() {
        /* back after ten minutes: SAI was stopped, goes on loading, and is woken then */
        begin("start", true);
        run(4);
        dll.away = true;
        int asked = dll.sent.size();
        assertEquals(600, run(600));
        assertEquals("a stopped SAI is not asked", asked, dll.sent.size());
        dll.away = false;
        run(6);
        dll.loaded = true;
        run(5);
        assertTrue(dll.active);
        assertEquals(1, dll.wakes);
        assertEquals(1, notes.size());
        assertTrue(notes.get(0), notes.get(0).startsWith("start: SAI made active 1"));
    }

    @Test
    public void bringSaiBackDuringTheStart() {
        /* SAI's question is open: Bring SAI back does not wait for it, the start does and must go on */
        dll.state = State.OTHER_WINDOW;
        begin("start", true);
        run(5);
        begin("Bring SAI back", false);
        run(5);
        assertEquals(Arrays.asList(
            "start: another SAI window is open, SAI left as it is until that has closed",
            "start: not made active in 4 s, asked anew",
            "Bring SAI back: another SAI window is open, SAI left as it is until that has closed"), notes);
        dll.state = State.READY;
        dll.loaded = true;
        run(5);
        assertTrue(dll.active);
        assertEquals(1, dll.wakes);
        /* and later it is as impatient as ever */
        dll.state = State.OTHER_WINDOW;
        notes.clear();
        begin("Bring SAI back", false);
        assertEquals(0, run(5));
        assertEquals(Collections.singletonList("Bring SAI back: another SAI window is open, SAI left as it is"), notes);
    }

    @Test
    public void theFocusLostRightAfterAWake() {
        dll.loaded = true;
        begin("start", true);
        wishes.tick();
        /* the DLL has done it, not looked at yet; then the focus goes again */
        dll.active = false;
        dll.front = FakeWakeDll.OTHER;
        begin("SAI was not active, explorer.exe was", false);
        run(5);
        assertTrue("the first wake's lines are no answer to the second wish", dll.active);
        assertEquals("SAI was not active, explorer.exe was: SAI made active (another window was in front)", notes.get(notes.size() - 1));
    }

    @Test
    public void takenBackEveryTime() {
        dll.loaded = dll.thief = true;
        begin("start", true);
        run(30);
        assertEquals(WakeAsk.FIGHTS, dll.wakes);
        assertEquals(Collections.singletonList("start: another window took the front back 3 times: SAI NOT active"), notes);
    }

    @Test
    public void anotherSaiForgetsTheOneBefore() {
        begin("start", true);
        run(3);
        wishes.forget();
        dll.loaded = true;
        assertEquals(0, run(10));
        assertEquals(0, dll.wakes);
        assertTrue(notes.isEmpty());
    }

    @Test
    public void saisWindowsNotToBeRead() {
        dll.noWindows = true;
        begin("start", true);
        try {
            wishes.tick();
            fail("Guard.timer notes the error");
        }
        catch (IllegalStateException expected) {
            assertEquals(Collections.singletonList("start: could not look at SAI's windows"), notes);
        }
        assertFalse("over", wishes.tick());
    }
}

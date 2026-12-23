package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.winlator.saipen.SaiWake.State;
import com.winlator.saipen.WakeAsk.Answer;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class WakeAskTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /* a Galaxy Tab S6 Lite's wake log, 2026-12-23 */
    private static final String ASKED = "[301444239] win32_wake: target=000000000002013A uiThread=220 fg=000000000002013A";
    private static final String HOOK = "[301444368] hook: target=000000000002013A fgBefore=000000000002013A sfw=1 err=0 bypass=0 "
        + "fg=000000000002013A active=000000000002013A focus=000000000002013A (activation msgs sent)";
    private static final String OK = "[301444612] win32_wake: OK, foreground is ours";
    /* the DLL's other lines, from wintab32.c */
    private static final String NEVER = "[1] win32_wake: hook never ticked";
    private static final String NO_HOOK = "[1] win32_wake: SetWindowsHookEx failed (1429)";
    private static final String NO_WINDOW = "[1] win32_wake: no window found";
    private static final String RETRYING = "[1] win32_wake: fg=0000000000010020 ownerPid=56 (we are pid 212) \u00e2\u0080\u0094 retrying";
    private static final String RETRY_OK = "[1] win32_wake: after retry fg=000000000002013A (ok)";
    private static final String RETRY_LOST = "[1] win32_wake: after retry fg=0000000000010020 (STILL LOST)";

    private static Answer answer(String... lines) {
        return WakeAsk.answer(Arrays.asList(lines));
    }

    @Test
    public void theTabletsOwnLog() {
        assertEquals(Answer.DONE, answer(ASKED, HOOK, OK));
        assertEquals(" (its window was in front already)", WakeAsk.front(Arrays.asList(ASKED, HOOK, OK)));
    }

    @Test
    public void nothingHeardYet() {
        assertEquals(Answer.NOTHING, answer());
        assertEquals("the port, not a wake", Answer.NOTHING, answer("[1] producer: pen port free again after 90 ms; SAI is back on the live stream"));
        assertEquals("the end of a request from before", Answer.NOTHING, answer(HOOK, OK));
    }

    @Test
    public void notDoneWithItYet() {
        assertEquals(Answer.RUNNING, answer(ASKED));
        assertEquals(Answer.RUNNING, answer(ASKED, HOOK));
        assertEquals(Answer.RUNNING, answer(ASKED, NEVER));
        assertEquals("it tries once more", Answer.RUNNING, answer(ASKED, HOOK, RETRYING, HOOK));
        assertEquals("only the last request counts", Answer.RUNNING, answer(ASKED, HOOK, OK, ASKED));
    }

    @Test
    public void inFrontWithoutTheActivationMessagesIsNoSuccess() {
        /* SAI's thread did not get to it: its window is in front, and it still eats every click */
        assertEquals(Answer.BUSY, answer(ASKED, NEVER, OK));
        assertEquals(Answer.BUSY, answer(ASKED, NO_HOOK, OK));
        assertEquals(Answer.BUSY, answer(ASKED, NEVER, RETRYING, NEVER, RETRY_LOST));
        assertEquals(Answer.BUSY, answer(ASKED, NEVER, RETRYING, NEVER, RETRY_OK));
        assertEquals("SAI has no window yet", Answer.BUSY, answer(NO_WINDOW));
    }

    @Test
    public void theHooksLineAfterTheEnd() {
        /* SAI repaints for longer than the DLL waits: the line comes when it is done */
        assertEquals(Answer.RUNNING, answer(ASKED, OK));
        assertEquals(Answer.DONE, answer(ASKED, OK, HOOK));
    }

    @Test
    public void anotherWindowInFrontAgain() {
        assertEquals(Answer.TAKEN_BACK, answer(ASKED, HOOK, RETRYING, HOOK, RETRY_LOST));
        assertEquals("the second try held", Answer.DONE, answer(ASKED, HOOK, RETRYING, HOOK, RETRY_OK));
        assertEquals("only the second got through", Answer.DONE, answer(ASKED, NEVER, RETRYING, HOOK, RETRY_OK));
    }

    @Test
    public void whoWasInFront() {
        assertEquals(" (no window was in front)", WakeAsk.front(Arrays.asList("[1] win32_wake: target=000000000002013A uiThread=220 fg=0000000000000000", HOOK, OK)));
        assertEquals(" (another window was in front)", WakeAsk.front(Arrays.asList("[1] win32_wake: target=000000000002013A uiThread=220 fg=0000000000010020", HOOK, OK)));
        assertEquals("", WakeAsk.front(Collections.singletonList(OK)));
    }

    @Test
    public void onlyWholeLinesAfterTheMark() throws IOException {
        File f = tmp.newFile("wt_wakelog.txt");
        assertTrue(WakeAsk.linesSince(f, 0).isEmpty());
        byte[] old = (ASKED + "\n" + HOOK + "\n" + OK + "\n").getBytes(StandardCharsets.UTF_8);
        Files.write(f.toPath(), old);
        assertTrue("an earlier SAI's", WakeAsk.linesSince(f, old.length).isEmpty());
        assertEquals(Arrays.asList(ASKED, HOOK, OK), WakeAsk.linesSince(f, 0));
        Files.write(f.toPath(), (new String(old, StandardCharsets.UTF_8) + "[2] a\r\n[3] half").getBytes(StandardCharsets.UTF_8));
        assertEquals("a line still being written", Collections.singletonList("[2] a"), WakeAsk.linesSince(f, old.length));
        Files.write(f.toPath(), "[4] b\n".getBytes(StandardCharsets.UTF_8));
        assertEquals("a new, shorter file", Collections.singletonList("[4] b"), WakeAsk.linesSince(f, old.length));
        assertTrue(WakeAsk.linesSince(null, 0).isEmpty());
        assertTrue(WakeAsk.linesSince(new File(tmp.getRoot(), "none.txt"), 0).isEmpty());
    }

    /* ---- what is asked, and when ---- */

    private int tokens;

    private WakeAsk ask(boolean patient) {
        return new WakeAsk(() -> SaiWake.wakeLine(1766500000000L, ++tokens), patient);
    }

    private static final List<String> NOTHING = Collections.emptyList();

    @Test
    public void theSameRequestUntilThereIsAnAnswer() {
        WakeAsk a = ask(true);
        WakeAsk.Step first = a.look(State.READY, NOTHING);
        for (int i = 0; i < 20; i++) {
            WakeAsk.Step s = a.look(State.READY, NOTHING);
            assertEquals("a second token would make a second wake", first.send, s.send);
            assertNull(s.note);
            assertFalse(s.over);
        }
        assertEquals(1, tokens);
        WakeAsk.Step s = a.look(State.READY, Arrays.asList(ASKED, HOOK, OK));
        assertTrue(s.over);
        assertNull(s.send);
        assertEquals("SAI made active 21 s later (its window was in front already)", s.note);
    }

    @Test
    public void anAnswerAtOnceNeedsNoTime() {
        WakeAsk a = ask(false);
        a.look(State.READY, NOTHING);
        assertEquals("SAI made active (its window was in front already)", a.look(State.READY, Arrays.asList(ASKED, HOOK, OK)).note);
    }

    @Test
    public void nobodyEverHearsIt() {
        WakeAsk a = ask(true);
        WakeAsk.Step s = null;
        int looks = 0;
        while (s == null || !s.over) {
            s = a.look(State.READY, NOTHING);
            looks++;
            assertTrue(looks <= WakeAsk.LOOKS + 1);
        }
        assertEquals("SAI did not hear it in 180 s: SAI NOT made active", s.note);
    }

    @Test
    public void saisThreadTooBusy() {
        WakeAsk a = ask(true);
        java.util.List<String> log = new java.util.ArrayList<>();
        java.util.Set<String> asked = new java.util.HashSet<>();
        WakeAsk.Step s = null;
        int sends = 0;
        for (int i = 0; i < 60; i++) {
            s = a.look(State.READY, log);
            assertFalse(s.over);
            if (s.send == null) continue;
            sends++;
            assertTrue("a new token, the DLL has done with the last", asked.add(s.send));
            log.addAll(Arrays.asList(ASKED, NEVER, OK));
        }
        assertTrue("quick at first, then seldom: " + sends, sends >= WakeAsk.BUSY_QUICK && sends <= WakeAsk.BUSY_QUICK + 60 / WakeAsk.BUSY_PAUSE);
        do {
            s = a.look(State.READY, log);
            if (s.send != null) log.addAll(Arrays.asList(ASKED, HOOK, OK));
        } while (!s.over);
        assertTrue(s.note, s.note.startsWith("SAI made active "));
    }

    @Test
    public void tooBusyToTheEnd() {
        WakeAsk a = ask(false);
        java.util.List<String> log = new java.util.ArrayList<>();
        WakeAsk.Step s;
        do {
            s = a.look(State.READY, log);
            if (s.send != null) log.addAll(Arrays.asList(ASKED, NEVER, OK));
        } while (!s.over);
        assertTrue(s.note, s.note.matches("SAI too busy for it, asked \\d+ times in 180 s: SAI NOT made active"));
    }

    @Test
    public void aRequestThatNeverEndsIsAskedAnew() {
        WakeAsk a = ask(true);
        String first = a.look(State.READY, NOTHING).send;
        List<String> stuck = Collections.singletonList(ASKED);
        for (int i = 1; i < WakeAsk.RUNNING_LOOKS; i++) assertNull("the DLL is at it", a.look(State.READY, stuck).send);
        String second = a.look(State.READY, stuck).send;
        assertTrue(second, second != null && !second.equals(first));
        assertTrue(a.look(State.READY, Arrays.asList(ASKED, ASKED, HOOK, OK)).over);
    }

    @Test
    public void noFightOverTheFront() {
        WakeAsk a = ask(true);
        java.util.List<String> log = new java.util.ArrayList<>();
        WakeAsk.Step s;
        int sends = 0;
        do {
            s = a.look(State.READY, log);
            if (s.send == null) continue;
            sends++;
            log.addAll(Arrays.asList(ASKED, HOOK, RETRYING, HOOK, RETRY_LOST));
        } while (!s.over);
        assertEquals(WakeAsk.FIGHTS, sends);
        assertEquals("another window took the front back 3 times: SAI NOT active", s.note);
    }

    @Test
    public void saisQuestionIsWaitedForAtTheStart() {
        WakeAsk a = ask(true);
        WakeAsk.Step s = a.look(State.OTHER_WINDOW, NOTHING);
        assertNull("the main window would come over the question", s.send);
        assertEquals("another SAI window is open, SAI left as it is until that has closed", s.note);
        for (int i = 0; i < 30; i++) {
            s = a.look(State.OTHER_WINDOW, NOTHING);
            assertNull(s.send);
            assertNull("said once", s.note);
            assertFalse(s.over);
        }
        assertTrue("closed: asked", a.look(State.READY, NOTHING).send.startsWith("K "));
    }

    @Test
    public void notWaitedForAtAnyOtherTime() {
        /* Bring SAI back with a menu or a floating view open: no wake a minute later, when it closes */
        WakeAsk.Step s = ask(false).look(State.OTHER_WINDOW, NOTHING);
        assertTrue(s.over);
        assertNull(s.send);
        assertEquals("another SAI window is open, SAI left as it is", s.note);
    }

    @Test
    public void aWindowOpenedMeanwhileStopsTheAsking() {
        WakeAsk a = ask(true);
        assertTrue(a.look(State.READY, NOTHING).send != null);
        assertNull(a.look(State.OTHER_WINDOW, NOTHING).send);
        assertTrue(a.look(State.READY, NOTHING).send != null);
    }

    @Test
    public void saiClosedOrMinimized() {
        for (State gone : new State[] {State.GONE, State.NO_CLASS}) {
            WakeAsk a = ask(true);
            WakeAsk.Step s = null;
            for (int i = 0; i < WakeAsk.GONE_LOOKS; i++) {
                s = a.look(gone, NOTHING);
                assertNull(s.send);
                assertEquals(i == WakeAsk.GONE_LOOKS - 1, s.over);
            }
            assertEquals(SaiWake.words(gone), s.note);
        }
        /* shown a moment later: Bring SAI back restores a minimized SAI first */
        WakeAsk a = ask(false);
        assertNull(a.look(State.GONE, NOTHING).send);
        assertTrue(a.look(State.READY, NOTHING).send != null);
    }

    @Test
    public void saiClosedWhileTheDllWasAtIt() {
        WakeAsk a = ask(true);
        a.look(State.READY, NOTHING);
        WakeAsk.Step s = null;
        int looks = 0;
        while (s == null || !s.over) {
            s = a.look(State.GONE, Collections.singletonList(ASKED));
            assertNull(s.send);
            assertTrue(++looks <= WakeAsk.GONE_LOOKS);
        }
        assertEquals("SAI's window not shown", s.note);
    }
}

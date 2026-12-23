package com.winlator.saipen;

import static com.winlator.saipen.SaiExit.ANSWER_MS;
import static com.winlator.saipen.SaiExit.ASKS;
import static com.winlator.saipen.SaiExit.FREE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.winlator.saipen.SaiExit.Step;

import org.junit.Test;

public class SaiExitTest {
    private final SaiExit e = new SaiExit();

    /** Exit over an open SAI. */
    private Step tap(long now) {
        return e.tapped(false, false, true, true, now);
    }

    @Test
    public void saiAsksAboutUnsavedDrawingsItself() {
        assertEquals(Step.CLOSE, tap(1000));
        e.state(FREE);
        assertEquals(Step.NONE, e.look(false, 1250));
        assertTrue(e.waiting());
        e.state(ASKS);
        assertEquals(Step.DONE, e.look(false, 1500));
        assertFalse(e.waiting());
        assertEquals("after SAI's Cancel, Exit works again", Step.CLOSE, tap(9000));
        assertEquals("nothing left of the first time", Step.NONE, e.look(false, 9250));
    }

    @Test
    public void nothingToSaveAndSaiJustCloses() {
        tap(1000);
        e.state(FREE);
        assertEquals(Step.DONE, e.look(true, 1250));
        assertFalse(e.waiting());
    }

    @Test
    public void aWindowThatWasOpenAlreadyIsTold() {
        tap(1000);
        e.state(ASKS);
        e.state(ASKS);
        assertEquals(Step.TELL_WINDOW, e.look(false, 1250));
        assertFalse(e.waiting());
        assertEquals(Step.CLOSE, tap(5000));
    }

    @Test
    public void aSaiThatDoesNotAnswerIsToldOnce() {
        tap(1000);
        e.state(FREE);
        assertEquals(Step.NONE, e.look(false, 1000 + ANSWER_MS - 1));
        assertEquals(Step.TELL_SILENT, e.look(false, 1000 + ANSWER_MS));
        assertEquals(Step.NONE, e.look(false, 1000 + ANSWER_MS * 3));
        assertTrue(e.waiting());
        e.state(ASKS);
        assertEquals("it did answer: the message goes", Step.DONE, e.look(false, 1000 + ANSWER_MS * 4));
        tap(90000);
        assertEquals("told again the next time", Step.TELL_SILENT, e.look(false, 90000 + ANSWER_MS));
    }

    @Test
    public void withoutWinhandlerExitIsNoDeadButton() {
        tap(1000);
        assertEquals(Step.TELL_SILENT, e.look(false, 1000 + ANSWER_MS));
    }

    @Test
    public void aSecondTapWaitsForTheFirst() {
        tap(1000);
        assertEquals(Step.NONE, tap(3000));
        assertEquals("the time counts from the first", Step.TELL_SILENT, e.look(false, 1000 + ANSWER_MS));
        e.stop();
        assertEquals(Step.NONE, e.look(false, 1000 + ANSWER_MS * 2));
        assertEquals(Step.CLOSE, tap(20000));
    }

    @Test
    public void stillStarting() {
        assertEquals(Step.ASK_STARTING, e.tapped(false, true, false, false, 0));
        assertEquals(Step.ASK_STARTING, e.tapped(false, true, true, true, 0));
        assertFalse(e.waiting());
    }

    @Test
    public void alreadyClosing() {
        assertEquals("SAI's window went", Step.ASK_CLOSING, e.tapped(true, false, true, true, 0));
        assertEquals("its process went", Step.ASK_CLOSING, e.tapped(false, false, false, true, 0));
        assertEquals("it ended while starting", Step.ASK_CLOSING, e.tapped(false, true, false, true, 0));
    }

    @Test
    public void noSaiNothingToLose() {
        assertEquals(Step.LEAVE, e.tapped(false, false, false, false, 0));
    }

    @Test
    public void bothAnswersBetweenTwoLooks() {
        tap(1000);
        e.state(FREE);
        e.state(ASKS);
        assertEquals(Step.DONE, e.look(false, 1250));
    }
}

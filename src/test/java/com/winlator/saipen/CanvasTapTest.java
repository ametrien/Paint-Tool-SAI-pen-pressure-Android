package com.winlator.saipen;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class CanvasTapTest {
    private final CanvasTap t = new CanvasTap();

    @Test
    public void onTheCanvasATapIsNoClickAndElsewhereItIs() {
        assertEquals(CanvasTap.Do.NOTHING, t.answered(t.down(), true));
        assertEquals(CanvasTap.Do.CANVAS, t.tapped());
        assertEquals(CanvasTap.Do.NOTHING, t.answered(t.down(), false));
        assertEquals(CanvasTap.Do.CLICK, t.tapped());
    }

    @Test
    public void anAnswerThatComesAfterTheLiftDecidesOnce() {
        int id = t.down();
        assertEquals(CanvasTap.Do.WAIT, t.tapped());
        assertEquals(CanvasTap.Do.CANVAS, t.answered(id, true));
        assertEquals(CanvasTap.Do.NOTHING, t.answered(id, false));
        assertEquals(CanvasTap.Do.NOTHING, t.timeUp());
    }

    @Test
    public void withNoAnswerTheTapClicksSoButtonsWork() {
        int id = t.down();
        assertEquals(CanvasTap.Do.WAIT, t.tapped());
        assertEquals(CanvasTap.Do.CLICK, t.timeUp());
        assertEquals("too late", CanvasTap.Do.NOTHING, t.answered(id, false));
        t.down();
        t.nobody();
        assertEquals(CanvasTap.Do.CLICK, t.tapped());
    }

    @Test
    public void aLateAnswerIsNotTheNextTaps() {
        int old = t.down();
        t.down();
        assertEquals(CanvasTap.Do.WAIT, t.tapped());
        assertEquals(CanvasTap.Do.NOTHING, t.answered(old, false));
        assertEquals("it still waits", CanvasTap.Do.CLICK, t.timeUp());
    }

    @Test
    public void noClickAfterThePenCame() {
        int id = t.down();
        t.tapped();
        t.drop();
        assertEquals(CanvasTap.Do.NOTHING, t.answered(id, false));
        assertEquals(CanvasTap.Do.NOTHING, t.timeUp());
    }

    /** The same bytes as wh_pack_canvas_at in tests/test_winhandler_protocol.c. */
    @Test
    public void theAnswerAsWinhandlerPacksIt() {
        int[] id = new int[1];
        boolean[] canvas = new boolean[1];
        CanvasTap.Listener l = (i, c) -> { id[0] = i; canvas[0] = c; };
        ByteBuffer b = ByteBuffer.wrap(new byte[]{0x6e, 0x70, 0x11, 1, 0, 1}).order(ByteOrder.LITTLE_ENDIAN);
        b.get();
        CanvasTap.listen(l);
        CanvasTap.answer(b);
        CanvasTap.stop(l);
        assertEquals(70000, id[0]);
        assertEquals(true, canvas[0]);
        b.position(1);
        CanvasTap.answer(b);   /* nobody listens: nothing happens */
    }
}

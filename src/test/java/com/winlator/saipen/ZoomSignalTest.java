package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.junit.After;
import org.junit.Test;

public class ZoomSignalTest {
    private final ByteBuffer b = ByteBuffer.allocate(InkPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);

    @After
    public void noPageLeft() {
        FasterInk.page = null;
        ZoomSignal.pinch();
    }

    @Test
    public void theNewWayUnlessTheSpeedTestTakesTurns() {
        for (int n = 0; n < 20; n++) {
            assertTrue(ZoomSignal.isNew(0, n));
            assertEquals("five of each", n / 5 % 2 == 1, ZoomSignal.isNew(1, n));
        }
    }

    @Test
    public void aPinchAsksTheDllAndHearsItsCounts() {
        FasterInk.page = new InkPage(b);
        b.putInt(InkPage.AT_STATE, InkPage.STATE_READY);
        b.putInt(InkPage.AT_ZOOMED, 5);
        b.putInt(InkPage.AT_VIEWS, 6);
        ZoomSignal.pinch();
        assertEquals(InkPage.ZOOM, b.getInt(InkPage.AT_WANT));
        assertEquals(5, ZoomSignal.zoomed());
        assertEquals(6, ZoomSignal.canvases());
        assertTrue(ZoomSignal.words(), ZoomSignal.words().startsWith("new way"));
    }

    @Test
    public void aDllThatCannotSeeSaisPicturesStillSendsOneMessage() {
        FasterInk.page = new InkPage(b);
        b.putInt(InkPage.AT_STATE, InkPage.STATE_NO_HOOK);
        ZoomSignal.pinch();
        assertEquals(InkPage.ZOOM, b.getInt(InkPage.AT_WANT));
        assertEquals("ZoomPacer goes by quiet then", ZoomPacer.UNKNOWN, ZoomSignal.zoomed());
        assertEquals(ZoomPacer.UNKNOWN, ZoomSignal.canvases());
        assertTrue(ZoomSignal.words(), ZoomSignal.words().startsWith("half new way"));
    }

    @Test
    public void withoutThePageItIsAsItWas() {
        FasterInk.page = null;
        ZoomSignal.pinch();
        assertEquals(ZoomPacer.UNKNOWN, ZoomSignal.zoomed());
        assertEquals(ZoomPacer.UNKNOWN, ZoomSignal.canvases());
        assertTrue(ZoomSignal.words(), ZoomSignal.words().startsWith("old way"));
        assertFalse(ZoomSignal.words(true, false).equals(ZoomSignal.words(true, true)));
    }
}

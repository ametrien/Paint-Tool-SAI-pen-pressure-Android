package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;

/**
 * The page this app and our wintab32.dll inside SAI both have in memory: the
 * file C:\saipen_ink.bin, made here before SAI starts and mapped by both
 * ("THE INK PAGE" in wintab_core.h says what for).
 *
 * To the DLL: whether SAI's finished picture is to leave Wine at once,
 * whether a pen point that waits for SAI goes the moment SAI has room, and how a
 * pinch's zoom steps go to SAI. It looks every time, so this can change while SAI
 * runs, and unlike a datagram it cannot get lost.
 *
 * From the DLL: one 64-bit word per picture that SAI's brush finished, with the
 * time and how old the newest pen point in it was then. The times are this
 * app's own clock, in microseconds modulo 2^31 (the DLL works them out from the
 * send time in every pen datagram). Also how long the first points of a stroke
 * waited for SAI to take its click, how many of the pen's points SAI got, and how
 * many zooms SAI has drawn (ZoomSignal).
 *
 * No Android types; the JVM tests run it on a real file, and read the same
 * words as the DLL's test (tests/fixtures/android-ink-words.txt).
 */
public final class InkPage {
    public static final String FILE = "saipen_ink.bin";
    static final int BYTES = 4096, RING = 64;
    static final int MAGIC = 0x314B4E49;             /* the bytes INK1 */
    static final int AT_MAGIC = 0, AT_WANT = 4, AT_STATE = 8, AT_COUNT = 12, AT_HOLD = 16, AT_GOT = 20,
        AT_TAKEN = 24, AT_ZOOMED = 28, AT_VIEWS = 32, AT_RING = 64;
    static final int SEND_NOW = 1, NEWEST = 2, ZOOM = 4;       /* want */
    /** How a stroke start's wait for its click ended. */
    static final int NO_CLICK = 0, CLICK = 1, LIFTED = 2;
    static final int STATE_READY = 1, STATE_NO_HOOK = 2;
    private static final int N_MASK = 0x7FF;
    private static final int AGE_NONE = 0x3FFFFF;
    private static final long MASK = 0x7FFFFFFFL;

    /** One picture of SAI's: when its brush finished it, and the time of the
     *  newest pen point surely in it (NONE if unknown), microseconds. */
    public interface Picture {
        void finished(long at, long point);
    }

    public static final long NONE = -1;

    private final ByteBuffer page;
    /** A stroke's first points were let go to SAI: why (NO_CLICK in time, CLICK,
     *  LIFTED first) and how long they had waited, microseconds. */
    public interface Start {
        void ended(int why, long us);
    }

    /** the number of the newest picture read, and of the newest start */
    private int last, lastStart;
    /** what the pen's strokes asked for last, and what the pinch did */
    private int wantInk, wantZoom;

    InkPage(ByteBuffer page) {
        this.page = page.order(ByteOrder.LITTLE_ENDIAN);
    }

    /** A new, empty page for the next SAI. An older file is written over in
     *  place, never replaced: a new file would not be the one SAI has mapped. */
    public static InkPage create(File file) throws IOException {
        try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
            f.setLength(BYTES);
            InkPage p = new InkPage(f.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, BYTES));
            for (int i = 0; i < BYTES; i += 8) p.page.putLong(i, 0);
            p.page.putInt(AT_MAGIC, MAGIC);
            return p;
        }
    }

    /** SEND_NOW: SAI's finished picture leaves Wine at once, not when Wine gets
     *  to it. NEWEST: a pen point SAI had no room for goes as soon as it has.
     *  THE TRAP: said again at every stroke, and what the pinch asked for (wantZoom)
     *  is in the same word: it has to stay. */
    synchronized void want(int bits) {
        wantInk = bits;
        page.putInt(AT_WANT, wantInk | wantZoom);
    }

    /** ZOOM: the steps of a zoom line go to SAI in one message, and zoomed() says
     *  when SAI has drawn them. */
    synchronized void wantZoom(boolean on) {
        wantZoom = on ? ZOOM : 0;
        page.putInt(AT_WANT, wantInk | wantZoom);
    }

    /** With ZOOM: the zoom lines whose canvas is in SAI's window, since SAI started.
     *  It goes up before the picture leaves SAI, so it is new when the picture is here. */
    int zoomed() {
        return page.getInt(AT_ZOOMED);
    }

    /** Pictures SAI put into the window the last zoom went to, with ZOOM or without. */
    int views() {
        return page.getInt(AT_VIEWS);
    }

    /** The newest stroke start, if it is one more than at the last call. */
    void readStart(Start to) {
        int w = page.getInt(AT_HOLD);
        if (w >>> 22 == lastStart) return;
        lastStart = w >>> 22;
        to.ended(w >>> 20 & 3, w & 0xFFFFF);
    }

    /** The pen's points while it touches, since SAI started: come to the DLL, fetched by SAI. */
    int got() {
        return page.getInt(AT_GOT);
    }

    int taken() {
        return page.getInt(AT_TAKEN);
    }

    /** For the log: did the DLL find the page, and can it do anything? */
    public String words() {
        switch (page.getInt(AT_STATE)) {
            case STATE_READY: return "the DLL is ready";
            case STATE_NO_HOOK: return "the DLL cannot see SAI finish its pictures";
            default: return "no answer from the DLL";
        }
    }

    public boolean ready() {
        return page.getInt(AT_STATE) == STATE_READY;
    }

    /** Every picture finished since the last call, oldest first (only the
     *  newest RING of them). nowUs: System.nanoTime() / 1000. */
    public void read(long nowUs, Picture to) {
        int count = page.getInt(AT_COUNT);
        if (count - last > RING || count - last < 0) last = count - RING;   /* missed some, or another SAI */
        while (last != count) {
            int n = last + 1;
            long w = page.getLong(AT_RING + 8 * (n & (RING - 1)));
            /* THE TRAP: the count may be seen before the word it counts. The
             * number in the word says so: then it is read at the next call. */
            if ((int) (w >>> 53) != (n & N_MASK)) {
                if (count - n >= RING / 2) { last = n; continue; }          /* long overwritten */
                return;
            }
            last = n;
            long at = back(nowUs, w & MASK);
            int age = (int) (w >>> 31) & AGE_NONE;
            to.finished(at, age == AGE_NONE ? NONE : back(nowUs, (w - age) & MASK));
        }
    }

    /** A time modulo 2^31 us as a whole one: the last such moment before now.
     *  The DLL's clock may be a hair ahead of ours: then it is now. */
    static long back(long nowUs, long wire) {
        long gone = (nowUs - wire) & MASK;
        return gone > MASK / 2 ? nowUs : nowUs - gone;
    }
}

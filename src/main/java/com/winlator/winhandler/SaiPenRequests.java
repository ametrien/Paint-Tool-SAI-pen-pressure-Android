package com.winlator.winhandler;

/**
 * SAI Pen's own requests to its winhandler.exe (winhandler/winhandler.c),
 * beside Winlator's in WinHandler. In WinHandler's package for its send
 * queue and buffer, so no line of Winlator's file changes. The codes are
 * winhandler/protocol.h's, far from Winlator's own (0 to 22).
 */
public final class SaiPenRequests {
    /** protocol.h WH_CLOSE_SAI */
    static final byte CLOSE_SAI = 100;
    /** protocol.h WH_RESTORE_SAI */
    static final byte RESTORE_SAI = 101;
    /** protocol.h WH_BRING_BACK_SAI */
    static final byte BRING_BACK_SAI = 103;
    /** protocol.h WH_TYPE_TEXT */
    static final byte TYPE_TEXT = 104;
    /** protocol.h WH_SAI_LAYOUT */
    static final byte SAI_LAYOUT = 105;
    /** protocol.h WH_GATHER_SAI */
    static final byte GATHER_SAI = 106;
    /** protocol.h WH_WHERE_SAI */
    static final byte WHERE_SAI = 107;
    /** protocol.h WH_SAI_STATE */
    static final byte SAI_STATE = 108;
    /** protocol.h WH_CANVAS_AT */
    static final byte CANVAS_AT = 110;
    /** protocol.h WH_WHERE_FILE: the answer to whereSai(), on Wine's C: drive. */
    public static final String WHERE_FILE = "saipen_stuck.txt";
    /** WinHandler.CLIENT_PORT: winhandler.exe listens here */
    private static final int CLIENT_PORT = 7946;

    private SaiPenRequests() {}

    /**
     * Closes SAI the way its red cross does (never a kill): SAI asks about
     * unsaved drawings and stays open on Cancel. Nothing before
     * winhandler.exe has said it is there.
     */
    public static void closeSai(WinHandler h) {
        send(h, CLOSE_SAI);
    }

    /** How is SAI's window now? The answer goes to SaiSession.saiState. */
    public static void askState(WinHandler h) {
        send(h, SAI_STATE);
    }

    /** The same for this SAI session's winhandler.exe (SilentSai). */
    public static void askState() {
        WinHandler h = current.get();
        if (h != null) askState(h);
    }

    /**
     * Brings a minimized SAI back: the Wine desktop has no taskbar, so SAI
     * minimized with its title bar's button had nowhere to come back from.
     * winhandler.exe restores SAI's main window only if it is minimized, so
     * a SAI that is closing is left to close.
     */
    public static void restoreSai(WinHandler h) {
        send(h, RESTORE_SAI);
    }

    /**
     * Bring SAI back: SAI's window to the whole screen, whatever was done to
     * it (minimized, made smaller, moved with its title bar), and in front.
     * winhandler.exe does nothing if it is already so.
     */
    public static void bringBackSai(WinHandler h) {
        send(h, BRING_BACK_SAI);
        /* and active, if Wine left it without the foreground (SaiWake, #14, #18) */
        com.winlator.saipen.SaiWake.later("Bring SAI back", 500, com.winlator.saipen.SpeedSession::note);
    }

    /** The same for this SAI session's winhandler.exe (gestures). */
    public static void bringBackSai() {
        WinHandler h = current.get();
        if (h != null) bringBackSai(h);
    }

    /**
     * Gathers SAI's windows (the Windows tab over SAI): each of SAI's windows
     * back on the screen, none bigger than it, then Bring SAI back, its
     * question in front. For a floating view maximized past the screen or a
     * window nobody can reach.
     */
    public static void gatherSai() {
        WinHandler h = current.get();
        if (h != null) send(h, GATHER_SAI);
    }

    /**
     * Where in its code a SAI that does not answer is: once Pen has noticed
     * it, and just before it is ended by hand (FreezeLog). winhandler.exe stops SAI's busiest thread
     * for a moment some twenty times and writes the places down (WHERE_FILE):
     * nothing for a SAI that is still wanted.
     */
    public static void whereSai() {
        WinHandler h = current.get();
        if (h != null) send(h, WHERE_SAI);
    }

    /**
     * Types text into SAI as Unicode characters (Japanese and other text the
     * tablet's keyboard has finished: saipen.TextInputConnection). In pieces
     * that fit one request, in order: winhandler.exe types each as it comes.
     */
    public static void typeText(String text) {
        WinHandler h = current.get();
        if (h == null || !h.initReceived || text == null) return;
        for (String piece : com.winlator.saipen.TypedText.pieces(text, com.winlator.saipen.TypedText.MAX_UNITS)) {
            h.addAction(() -> {
                h.sendData.rewind();
                h.sendData.put(TYPE_TEXT);
                h.sendData.putInt(piece.length());
                for (int i = 0; i < piece.length(); i++) h.sendData.putShort((short) piece.charAt(i));
                h.sendPacket(CLIENT_PORT);
            });
        }
    }

    /**
     * Where SAI's windows go when the X screen is wider than the tablet
     * (saipen.SecondScreen): the tablet's part, the strip right of it, and
     * whether a second screen shows the strip (mode 1) or not (0).
     * winhandler.exe only moves windows, as a window manager would.
     */
    public static void layout(int shownW, int shownH, int stripX, int stripW, int mode) {
        WinHandler h = current.get();
        if (h == null || !h.initReceived) return;
        h.addAction(() -> {
            h.sendData.rewind();
            h.sendData.put(SAI_LAYOUT);
            h.sendData.putInt(shownW);
            h.sendData.putInt(shownH);
            h.sendData.putInt(stripX);
            h.sendData.putInt(stripW);
            h.sendData.putInt(mode);
            h.sendPacket(CLIENT_PORT);
        });
    }

    /**
     * Is this point of the X screen on one of SAI's canvases? The answer, with
     * the same number, goes to saipen.CanvasTap.answer. False: nobody is there
     * to ask.
     */
    public static boolean canvasAt(int id, int x, int y) {
        WinHandler h = current.get();
        if (h == null || !h.initReceived) return false;
        h.addAction(() -> {
            h.sendData.rewind();
            h.sendData.put(CANVAS_AT);
            h.sendData.putInt(id);
            h.sendData.putInt(x);
            h.sendData.putInt(y);
            h.sendPacket(CLIENT_PORT);
        });
        return true;
    }

    /** This SAI session's: set when the session starts (SaiSession). */
    private static java.lang.ref.WeakReference<WinHandler> current = new java.lang.ref.WeakReference<>(null);

    public static void setCurrent(WinHandler h) {
        current = new java.lang.ref.WeakReference<>(h);
    }

    private static void send(WinHandler h, byte code) {
        if (h == null || !h.initReceived) return;
        h.addAction(() -> {
            h.sendData.rewind();
            h.sendData.put(code);
            h.sendPacket(CLIENT_PORT);
        });
    }
}

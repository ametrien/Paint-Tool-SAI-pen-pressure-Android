package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.List;

/**
 * C:\saipen_start.bin, the page Pen and saistart.dll inside SAI share while SAI
 * starts (THE PAGE in saistart/start_core.h, the same numbers). Pen makes it anew
 * before every start and puts the brush files' names in; the DLL says when SAI is
 * ready, and counts what it answered for the speed log.
 */
public final class StartPage {
    public static final String FILE = "saipen_start.bin";
    static final int BYTES = 1 << 20, NAMES_MAX = 16000;
    static final int MAGIC = 0x31545353;             /* the bytes SST1 */
    static final int AT_MAGIC = 0, AT_LIST = 4, AT_UNITS = 8, AT_NAMES = 12, AT_STATE = 16, AT_READY = 20,
        AT_FILES_HERE = 24, AT_FILES_WINE = 28, AT_WINDOWS_HERE = 32, AT_WINDOWS_WINE = 36, AT_WRONG = 40,
        AT_READY_MS = 44, AT_FILES_FROM_MS = 48, AT_FILES_TO_MS = 52, AT_WANT = 56, AT_ASKED_MS = 60,
        AT_FOLDERS_HERE = 64, AT_FOLDERS_WINE = 68, AT_FOLDERS_MS = 72, AT_TEXT = 96;
    static final int LIST_NONE = 0, LIST_READING = 1, LIST_READY = 2;
    static final int IN = 1, FILES = 2, WINDOWS = 4, WAITS = 8, CHECKS = 16, FOLDERS = 32;
    static final int ASKS = 1, UP = 2;

    private final ByteBuffer page;

    private StartPage(ByteBuffer page) {
        this.page = page.order(ByteOrder.LITTLE_ENDIAN);
    }

    /** Empty, for the next SAI; `want`: what the DLL is to do (FILES, WINDOWS, WAITS).
     *  The last one's is written over in place and never made shorter: a SAI that
     *  still had it mapped would stop with an error. */
    static StartPage create(File file, int want) throws IOException {
        try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
            f.setLength(BYTES);
            StartPage p = new StartPage(f.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, BYTES));
            for (int i = 0; i < AT_TEXT; i += 4) p.page.putInt(i, 0);
            p.page.putInt(AT_WANT, want);
            p.page.putInt(AT_MAGIC, MAGIC);
            return p;
        }
    }

    /** Pen has begun to read the brush files: a SAI that is there already waits a moment. */
    void reading() {
        page.putInt(AT_LIST, LIST_READING);
    }

    /** The names SAI needs no answer from Wine for; those there is no room for are left out.
     *  Returns how many are in. */
    int list(List<String> names) {
        int at = AT_TEXT, n = 0;
        for (String name : names) {
            if (n == NAMES_MAX || at + 2 * (name.length() + 1) > BYTES) break;
            if (name.isEmpty() || name.indexOf('\0') >= 0) continue;
            for (int i = 0; i < name.length(); i++, at += 2) page.putChar(at, name.charAt(i));
            page.putChar(at, '\0');
            at += 2;
            n++;
        }
        page.putInt(AT_UNITS, (at - AT_TEXT) / 2);
        page.putInt(AT_NAMES, n);
        page.putInt(AT_LIST, LIST_READY);            /* last: the DLL reads the rest once it sees this */
        return n;
    }

    /** There will be no list. */
    void noList() {
        page.putInt(AT_LIST, LIST_NONE);
    }

    /** The DLL is inside SAI. */
    boolean in() {
        return (page.getInt(AT_STATE) & IN) != 0;
    }

    /** SAI waits for the person: it is up, or asks something before that (without a licence, its notice). */
    boolean waits() {
        return page.getInt(AT_READY) != 0;
    }

    /** SAI has nothing left to do: everything is read, built and drawn. */
    boolean up() {
        return page.getInt(AT_READY) == UP;
    }

    /** Did SAI come up in the start this page was made for? False too if there is none. */
    static boolean cameUp(File file) {
        try (RandomAccessFile f = new RandomAccessFile(file, "r")) {
            byte[] head = new byte[AT_TEXT];
            f.readFully(head);
            ByteBuffer b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
            return b.getInt(AT_MAGIC) == MAGIC && b.getInt(AT_READY) == UP;
        }
        catch (IOException e) {
            return false;
        }
    }

    int get(int at) {
        return page.getInt(at);
    }

    /** For the speed log. */
    String words() {
        int state = page.getInt(AT_STATE);
        if ((state & IN) == 0) return "saistart.dll did not get into SAI";
        StringBuilder s = new StringBuilder();
        int missing = get(AT_WANT) & ~state;
        s.append((missing & FILES) == 0 ? "" : "brush files NOT answered, ")
            .append((missing & WINDOWS) == 0 ? "" : "windows NOT answered, ")
            .append((missing & WAITS) == 0 ? "" : "SAI's waits NOT seen, ")
            .append((missing & FOLDERS) == 0 ? "" : "folders NOT answered, ");
        s.append("brush files: ").append(get(AT_FILES_HERE)).append(" questions answered by Pen, ")
            .append(get(AT_FILES_WINE)).append(" by Wine, from ").append(get(AT_FILES_FROM_MS)).append(" to ")
            .append(get(AT_FILES_TO_MS)).append(" ms; windows: ").append(get(AT_WINDOWS_HERE)).append(" by Pen, ")
            .append(get(AT_WINDOWS_WINE)).append(" by Wine; ")
            .append((get(AT_WANT) & FOLDERS) == 0 ? "" : "folders: " + get(AT_FOLDERS_HERE) + " listed ahead, "
                + get(AT_FOLDERS_WINE) + " by Wine, read after " + get(AT_FOLDERS_MS) + " ms; ")
            .append(get(AT_ASKED_MS) == 0 ? "" : "it asked something after " + get(AT_ASKED_MS) + " ms; ")
            .append(up() ? "ready after " + get(AT_READY_MS) + " ms" : "not ready yet");
        if ((state & CHECKS) != 0) s.append("; checked against Wine: ").append(get(AT_WRONG)).append(" wrong");
        return s.toString();
    }
}

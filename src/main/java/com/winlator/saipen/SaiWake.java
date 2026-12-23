package com.winlator.saipen;

import android.util.Log;

import com.winlator.xserver.Window;
import com.winlator.xserver.XLock;
import com.winlator.xserver.XServer;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * SAI made active after its start (issues #14 and #18).
 *
 * SAI keeps its own "am I active" flag, set only by activation messages, and
 * while it is not active its WM_MOUSEACTIVATE answer eats every click on the
 * canvas as an "activating click": the cursor follows the pen, but nothing
 * clicks. The macOS project found this (its issue #2): Wine can leave the
 * Windows foreground parked on another process's window, such as Wine's own
 * desktop, and the foreground lock then keeps SAI from taking it back. Our
 * DLL (third_party/wintab) can repair it from inside SAI's process: on a
 * "K <token>" line on the pen port it takes the foreground for SAI's main
 * window on SAI's own thread and sends SAI the activation messages
 * (win32_wake in wintab32.c, ON by default). The Mac app asks for that
 * whenever SAI comes to the front. This app never asked, and from 0.7.2 on it
 * asked at SAI's start only while nobody could hear it: SAI loads our DLL last,
 * long after its window. So it asks until the DLL's own log says it is done
 * (WakeAsk), and only then notes "SAI made active".
 *
 * Why SAI may start inactive here: with a valid licence SAI goes straight to
 * its main window. Without one, or with a wrong one, it first shows a window
 * about the licence (the owner, 2026-12-10), and the tap that closes it
 * activates SAI. So with a licence SAI depends on getting the foreground by
 * itself, and Wine's desktop shown after SAI's window (the start order
 * DesktopWatch notes) can take it. That fits #14 (licence: dead; the same
 * model without a licence: fine) and #18 (dead on 0.7.1, fine on 0.7.0
 * after a reinstall, which leaves the licence file out).
 *
 * When: from 3 s after SAI's main window came, 1 s after a window of Wine's
 * desktop program is shown after SAI's, at "Bring SAI back", and whenever
 * winhandler.exe sees that SAI is not the active window though none of its own
 * windows is open over it (lost(); wh_lost_step in protocol.h says when). Not at every
 * return to the app: a wake also moves the keyboard focus to SAI's main
 * window, which a SAI text field being typed in would lose. (With SAI not
 * active no key goes to such a field, so lost() breaks nothing off.) The X server's
 * input focus cannot tell whether SAI is active: Winlator gives it to every
 * window shown and every window tapped (DesktopHelper), whatever Windows thinks.
 *
 * Never while another of SAI's own windows is shown, such as the licence
 * question or a "save changes?" window: the wake brings the main window to
 * the front and could hide it, and SAI would then really ignore every click.
 *
 * The decisions (look, WakeAsk, WakeWishes) have no Android types: the JVM
 * tests use fake windows and a fake DLL.
 */
public final class SaiWake {
    private static final String TAG = "SaiPen";

    /** Whether SAI may be woken now. */
    public enum State {
        /** only SAI's main window is shown: it may be woken */
        READY,
        /** another of SAI's own windows is shown (a question, a menu): left alone */
        OTHER_WINDOW,
        /** SAI's main window is not shown */
        GONE,
        /** SAI's main window has no X class, so its other windows cannot be told: left alone */
        NO_CLASS
    }

    /** One X window, as much of it as this needs. */
    interface Node {
        /** the same X window, compared by this */
        Object id();
        Node parent();
        String className();
        /** mapped and big enough to be seen (Window.isRenderable) */
        boolean shown();
        List<? extends Node> children();
    }

    private SaiWake() {}

    /** `main`: SAI's main window. Its other top-level windows are its
     *  siblings with the same X class (Wine names the class after the program). */
    static State look(Node main) {
        if (main == null || !main.shown()) return State.GONE;
        String cls = main.className();
        if (cls == null || cls.isEmpty()) return State.NO_CLASS;
        Node top = main.parent();
        if (top != null) {
            for (Node c : top.children()) {
                if (!c.id().equals(main.id()) && c.shown() && cls.equals(c.className())) return State.OTHER_WINDOW;
            }
        }
        return State.READY;
    }

    /** The control line for the DLL: "K " and a token of letters and digits
     *  it has not seen (it ignores a token equal to the last one). */
    static String wakeLine(long nowMs, long count) {
        return "K w" + Long.toString(nowMs, 36) + Long.toString(count, 36);
    }

    /** The DLL's own wake log, C:\\wt_wakelog.txt (it notes the window that had
     *  the foreground before each wake: SAI's, or another, as when it was
     *  inactive). For Report a problem. */
    public static final String WAKE_LOG = ".wine/drive_c/wt_wakelog.txt";
    static final String WAKE_LOG_NAME = new java.io.File(WAKE_LOG).getName();

    /** The last `n` lines of a file, oldest first; none if it cannot be read. */
    public static List<String> lastLines(java.io.File f, int n) {
        List<String> out = new ArrayList<>();
        try {
            for (String l : new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n")) {
                if (!l.trim().isEmpty()) out.add(l.trim());
            }
        }
        catch (java.io.IOException | RuntimeException e) {
            return new ArrayList<>();
        }
        return new ArrayList<>(out.subList(Math.max(0, out.size() - n), out.size()));
    }

    /** Why SAI was not made active. */
    static String words(State s) {
        switch (s) {
            case READY: return "SAI not made active";
            case OTHER_WINDOW: return "another SAI window is open, SAI left as it is";
            case NO_CLASS: return "SAI's window has no class, SAI left as it is";
            default: return "SAI's window not shown";
        }
    }

    /* ---- on the device ---- */

    private static volatile XServer xServer;
    private static volatile Window main;
    /** Where this start's lost() goes: the start order in the report too (DesktopWatch). */
    private static volatile Consumer<String> report;
    private static final ScheduledExecutorService thread = Guard.timer("sai-wake");
    /* only on that thread */
    private static long count;
    private static ScheduledFuture<?> next;
    private static final WakeWishes wishes = new WakeWishes(new Tablet(), () -> wakeLine(System.currentTimeMillis(), ++count));

    /** SAI's main window came (DesktopWatch, on the X server's thread). */
    public static void saiShown(XServer x, Window w, Consumer<String> lost) {
        xServer = x;
        main = w;
        report = lost;
        thread.execute(wishes::forget);
    }

    /** winhandler.exe's SAI_LOST, after its code (WinHandler): SAI is not the
     *  active window. Made active, and noted who was. */
    public static void lost(ByteBuffer message) {
        String when = lostWords(message);
        Consumer<String> to = report;
        later(when, 0, to != null ? to : SpeedSession::note);
    }

    /** "SAI was not active, explorer.exe was"; the message is from protocol.h's wh_pack_lost. */
    static String lostWords(ByteBuffer message) {
        boolean somebody = message.hasRemaining() && message.get() == 1;
        StringBuilder name = new StringBuilder();
        while (message.hasRemaining() && name.length() < LOST_NAME) {
            char c = (char) (message.get() & 0xff);
            if (c == 0) break;
            if (c >= ' ' && c <= '~') name.append(c);
        }
        return "SAI was not active, " + (!somebody ? "nothing was" : name.length() == 0 ? "another program was" : name + " was");
    }

    /** protocol.h WH_LOST_NAME */
    private static final int LOST_NAME = 40;

    /** In `ms`: SAI made active, asked for until its DLL has done it; not if
     *  another of SAI's windows is open. What came of it goes to `note`, after
     *  `when`. Nothing before SAI's window came. */
    public static void later(String when, long ms, Consumer<String> note) {
        later(when, ms, note, false);
    }

    /** `patient`: if another of SAI's windows is open, once that has closed (SAI's start). */
    public static void later(String when, long ms, Consumer<String> note, boolean patient) {
        thread.schedule(() -> {
            if (main == null) return;
            wishes.begin(text -> {
                Log.i(TAG, "wake: " + when + ": " + text);
                note.accept(when + ": " + text);
            }, patient);
            tick();
        }, ms, TimeUnit.MILLISECONDS);
    }

    /** The wish in progress, now and then once a second until it is over. */
    private static void tick() {
        if (next != null) next.cancel(false);
        next = null;
        if (wishes.tick()) next = thread.schedule(SaiWake::tick, WakeAsk.EVERY_MS, TimeUnit.MILLISECONDS);
    }

    /** SAI and its DLL on the tablet. */
    private static final class Tablet implements WakeWishes.World {
        @Override
        public State windows() {
            XServer x = xServer;
            Window m = main;
            if (x == null || m == null) return State.GONE;
            try (XLock lock = x.lock(XServer.Lockable.WINDOW_MANAGER)) {
                return look(new XNode(m));
            }
        }

        @Override
        public java.io.File log() {
            java.io.File sent = PenSampleSender.statusFile;    /* on Wine's C: too */
            return sent == null ? null : new java.io.File(sent.getParentFile(), WAKE_LOG_NAME);
        }

        @Override
        public void send(String line) {
            byte[] b = line.getBytes(StandardCharsets.US_ASCII);
            try (DatagramSocket s = new DatagramSocket()) {
                s.send(new DatagramPacket(b, b.length, PenSampleSender.DLL_ADDRESS, PenSampleSender.SAMPLE_PORT));
            }
            catch (Exception e) {
                Guard.caught("wake: not sent", e);
            }
        }

        @Override
        public boolean away() {
            return AppSwitch.away();
        }
    }

    /** One X window for look(). */
    private static final class XNode implements Node {
        private final Window w;

        XNode(Window w) {
            this.w = w;
        }

        @Override
        public Object id() {
            return w;
        }

        @Override
        public Node parent() {
            Window p = w.getParent();
            return p == null ? null : new XNode(p);
        }

        @Override
        public String className() {
            return w.getClassName();
        }

        @Override
        public boolean shown() {
            return w.isRenderable();
        }

        @Override
        public List<XNode> children() {
            List<XNode> out = new ArrayList<>();
            for (Window c : w.getChildren()) out.add(new XNode(c));
            return out;
        }
    }
}

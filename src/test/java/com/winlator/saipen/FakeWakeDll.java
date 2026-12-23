package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * SAI and our DLL in it, as far as a wake goes, for the tests: what
 * wintab32.c does with a "K <token>" line and what it writes to its wake log
 * (the lines are a Galaxy Tab S6 Lite's, 2026-12-23, and the DLL's own texts).
 */
final class FakeWakeDll implements WakeWishes.World {
    static final String SAI = "000000000002013A", OTHER = "0000000000010020", NOBODY = "0000000000000000";

    final File log;
    /** in SAI already: before that a datagram is lost, as on any port nobody listens on */
    boolean loaded;
    /** SAI's own thread takes its messages (false: "hook never ticked") */
    boolean answers = true;
    /** another window takes the front back at once */
    boolean thief;
    /** the window in front */
    String front = SAI;
    /** SAI's own flag: does the canvas take clicks */
    boolean active;
    int wakes;
    final List<String> sent = new ArrayList<>();
    SaiWake.State state = SaiWake.State.READY;
    boolean away;
    boolean noWindows;
    private String last = "";

    FakeWakeDll(File log) {
        this.log = log;
    }

    @Override
    public SaiWake.State windows() {
        if (noWindows) throw new IllegalStateException("no windows");
        return state;
    }

    @Override public File log() { return log; }
    @Override public boolean away() { return away; }

    @Override
    public void send(String line) {
        sent.add(line);
        if (!loaded || away) return;
        String token = line.substring(2);
        if (token.equals(last)) return;      /* wtc_wake_datagram: each token once */
        last = token;
        wakes++;
        write("win32_wake: target=" + SAI + " uiThread=220 fg=" + front);
        if (answers) hook();
        else write("win32_wake: hook never ticked");
        if (thief) front = OTHER;
        if (front.equals(SAI)) {
            write("win32_wake: OK, foreground is ours");
            return;
        }
        write("win32_wake: fg=" + front + " ownerPid=56 (we are pid 212) \u2014 retrying");
        if (answers) hook();
        else write("win32_wake: hook never ticked");
        if (thief) front = OTHER;
        write("win32_wake: after retry fg=" + front + " (" + (front.equals(SAI) ? "ok" : "STILL LOST") + ")");
        if (thief) active = false;
    }

    private void hook() {
        write("hook: target=" + SAI + " fgBefore=" + front + " sfw=1 err=0 bypass=0 fg=" + SAI
              + " active=" + SAI + " focus=" + SAI + " (activation msgs sent)");
        front = SAI;
        active = true;
    }

    void write(String line) {
        raw("[301444239] " + line + "\n");
    }

    void raw(String text) {
        try {
            Files.write(log.toPath(), text.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}

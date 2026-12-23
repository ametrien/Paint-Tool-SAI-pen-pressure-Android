package com.winlator.saipen;

import java.io.File;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * SaiWake's wishes to have SAI made active, one at a time: the one in progress
 * is looked at once a second (WakeAsk) until it is over, and what came of it is
 * noted once, by the DLL's own word.
 *
 * A newer wish takes the place of the one before, for one wake after both does
 * for both. It is then as patient as that one was: "Bring SAI back" pressed
 * while SAI starts must not end the wish of the start.
 *
 * While Pen is off the screen SAI is stopped and hears nothing: those seconds
 * do not count, or a start left alone for some minutes would never be woken.
 *
 * One thread does it all (SaiWake's). No Android types: the JVM tests play the device.
 */
final class WakeWishes {
    /** What it needs from the device. */
    interface World {
        /** SAI's windows now */
        SaiWake.State windows();
        /** the DLL's wake log, null if not known */
        File log();
        void send(String line);
        /** Pen is off the screen */
        boolean away();
    }

    private final World world;
    private final Supplier<String> newLine;
    private WakeAsk ask;
    private boolean patient;
    private Consumer<String> note;
    private File log;
    private long mark;

    WakeWishes(World world, Supplier<String> newLine) {
        this.world = world;
        this.newLine = newLine;
    }

    /** Its first look is the next tick(). */
    void begin(Consumer<String> note, boolean patient) {
        boolean before = ask != null;
        if (before) this.note.accept(ask.replaced());
        this.patient = patient || before && this.patient;
        this.note = note;
        log = world.log();
        mark = log == null ? 0 : log.length();
        ask = new WakeAsk(newLine, this.patient);
    }

    /** Another SAI starts: nothing of the one before is wanted any more. */
    void forget() {
        ask = null;
    }

    /** One look at the wish in progress. True: once more in WakeAsk.EVERY_MS. */
    boolean tick() {
        if (ask == null) return false;
        if (world.away()) return true;
        WakeAsk.Step s;
        try {
            s = ask.look(world.windows(), WakeAsk.linesSince(log, mark));
        }
        catch (RuntimeException e) {
            ask = null;
            note.accept("could not look at SAI's windows");
            throw e;
        }
        if (s.over) ask = null;
        if (s.send != null) world.send(s.send);
        if (s.note != null) note.accept(s.note);
        return !s.over;
    }
}

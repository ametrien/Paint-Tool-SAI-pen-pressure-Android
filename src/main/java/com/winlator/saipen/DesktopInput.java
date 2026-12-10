package com.winlator.saipen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Wine's desktop window and SAI's input at the start (issue #14).
 *
 * Winlator runs Wine as "explorer /desktop=...". When it starts a program,
 * as SAI Pen always does, it hides the desktop window the first time it is
 * shown and takes its input away, so the empty desktop catches nothing.
 * Winlator took the input away from every window under the desktop at that
 * moment too (Window.disableAllDescendants), and SAI's windows sit under the
 * desktop window. So if SAI's windows were already there when the desktop was
 * first shown, they lost their input for the whole session: the X server sent
 * them no pointer moves, no clicks and no keys, while the cursor, which the X
 * server draws itself, still followed the pen. SAI looked alive but reacted to
 * nothing: no hover on its red X, no clicks, no keys, idle at 0%.
 *
 * Normally the desktop is shown long before SAI makes a window, and only the
 * desktop's own windows are under it. Now only windows of the desktop's own
 * program (class explorer.exe, or made by an X client that made one) lose
 * their input. Another program's window under it, with everything inside that
 * window, keeps it, and the speed log and the report say so (DesktopWatch).
 *
 * No Android types: the JVM tests use fake windows.
 */
public final class DesktopInput {
    /** SAI's main window's title starts with this (winhandler.c finds it the same way). */
    public static final String SAI_TITLE = "PaintTool SAI";
    /** the X class of Wine's desktop program's windows (Winlator's Window.isDesktopWindow) */
    public static final String DESKTOP_CLASS = "explorer.exe";

    private DesktopInput() {}

    /** One X window, as much of it as this needs. */
    public interface Node {
        /** the X client (one program) that made it, compared by identity; null if not known */
        Object owner();

        /** its X class: the program's name for Wine's windows ("sai2.exe"), "" if none */
        String className();

        List<? extends Node> children();

        /** no more pointer moves, clicks or keys from the X server */
        void disable();
    }

    /** What happened when the desktop was first shown. */
    public static final class Result {
        /** the desktop and its own program's windows under it: input taken away */
        public int disabled;
        /** other programs' windows under it, with everything inside them: input kept */
        public int kept;
        /** those windows by program (X class, or "?" without one) */
        public final Map<String, Integer> keptBy = new TreeMap<>();
    }

    /** The desktop was first shown: its own windows lose their input, other programs' keep it. */
    public static Result desktopShown(Node desktop) {
        /* the desktop's program: every X client that made the desktop or an
         * explorer.exe window under it (Wine opens an X connection per thread) */
        Set<Object> explorer = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Node> stack = new ArrayDeque<>();
        stack.push(desktop);
        while (!stack.isEmpty()) {
            Node n = stack.pop();
            if ((n == desktop || DESKTOP_CLASS.equals(n.className())) && n.owner() != null) explorer.add(n.owner());
            for (Node c : n.children()) stack.push(c);
        }
        Result r = new Result();
        stack.push(desktop);
        while (!stack.isEmpty()) {
            Node n = stack.pop();
            boolean own = n == desktop || DESKTOP_CLASS.equals(n.className())
                || (n.owner() != null && explorer.contains(n.owner()));
            if (!own) {
                int count = count(n);
                r.kept += count;
                String name = n.className() == null || n.className().isEmpty() ? "?" : n.className();
                Integer had = r.keptBy.get(name);
                r.keptBy.put(name, (had == null ? 0 : had) + count);
                continue;
            }
            n.disable();
            r.disabled++;
            for (Node c : n.children()) stack.push(c);
        }
        return r;
    }

    private static int count(Node top) {
        int c = 0;
        ArrayDeque<Node> stack = new ArrayDeque<>();
        stack.push(top);
        while (!stack.isEmpty()) {
            Node n = stack.pop();
            c++;
            for (Node ch : n.children()) stack.push(ch);
        }
        return c;
    }

    /** For the log and the report: when the desktop came and what it found under it. */
    public static String desktopText(long afterMs, Result r) {
        String s = "Wine's desktop shown after " + seconds(afterMs);
        if (r.kept == 0) return s + ", nothing else under it yet (the usual order)";
        StringBuilder by = new StringBuilder();
        for (Map.Entry<String, Integer> e : r.keptBy.entrySet()) {
            if (by.length() > 0) by.append(", ");
            by.append(e.getKey()).append(' ').append(e.getValue());
        }
        return s + ", after " + r.kept + " window(s) of other programs were under it (" + by
            + "): they keep the pen, taps and keys (0.7.0 and older cut them off)";
    }

    /** For the log and the report: SAI's main window came. desktopAfterMs -1: no desktop yet. */
    public static String saiText(long afterMs, boolean insideDesktop, long desktopAfterMs) {
        return "SAI's window shown after " + seconds(afterMs) + ", "
            + (desktopAfterMs < 0 ? "before Wine's desktop" : "after Wine's desktop") + ", "
            + (insideDesktop ? "inside it" : "not inside it");
    }

    /**
     * The report's list of starts (one line each, oldest first, "\n" between):
     * this start's line added, or put in place of the last one when this start
     * already has one (it grows as the desktop and SAI's window come), and only
     * the newest keep lines kept.
     */
    public static String withStart(String stored, String line, boolean replaceLast, int keep) {
        List<String> lines = new ArrayList<>();
        if (stored != null && !stored.isEmpty()) lines.addAll(Arrays.asList(stored.split("\n")));
        if (replaceLast && !lines.isEmpty()) lines.set(lines.size() - 1, line);
        else lines.add(line);
        while (lines.size() > keep) lines.remove(0);
        return String.join("\n", lines);
    }

    static String seconds(long ms) {
        return String.format(Locale.ROOT, "%.1f s", ms / 1000.0);
    }
}

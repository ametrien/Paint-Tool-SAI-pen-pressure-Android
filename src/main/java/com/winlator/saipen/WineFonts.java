package com.winlator.saipen;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * SAI's start: Wine's desktop program and Pen's winhandler.exe do without fonts.
 *
 * Every program that can have a window looks into all fonts while it starts,
 * Android's (274 files, 126 MB) and Wine's own, and then asks Wine's server for the
 * names of 247 more. In a start of SAI four programs did that one after another:
 * Wine's boot program, its desktop, winhandler.exe and SAI. The desktop and
 * winhandler.exe never write a letter.
 *
 * Wine goes on without fonts when it does not find the FreeType library. So those
 * two programs do not find it: Box64's file of rules can say, by program, that a
 * library is not to be Android's own but the x86-64 file of that name
 * (BOX64_EMULATED_LIBS), and that name is a link to a library without any of
 * FreeType's functions, one that is there anyway.
 *
 * SAI has all its fonts, as before. The rules go by the program's name, and none is
 * passed on to the programs it starts.
 *
 * THE TRAP: Wine's boot program does read them. The first program of a session
 * writes the list of fonts into the registry, where SAI's Text tool looks
 * (WindowsFonts); if none did before SAI, SAI would have to.
 *
 * THE TRAP: without the link Box64 takes Android's FreeType after all. Then the two
 * programs only start as slowly as before.
 *
 * Winlator writes the file of rules anew at every start, so a start the old way
 * (StartHelp.oldWay), and any program other than SAI, has nothing of this.
 */
public final class WineFonts {
    static final int DESKTOP = 1, HELPER = 2, BOOT = 4, ALL = DESKTOP | HELPER | BOOT;
    static final int DEFAULT = DESKTOP | HELPER;

    /** Speed tests only, no switch in the app: which do without (a sum), 0 all have fonts as before.
     *      adb shell setprop debug.saipen.wine_fonts 0 */
    static final String PROP = "debug.saipen.wine_fonts";

    private static final String[] PROGRAMS = {"explorer.exe", "winhandler.exe", "wineboot.exe"};

    /* in the app's Linux files (RootFS) */
    static final String RULES = "etc/config.box64rc";
    static final String FREETYPE = "usr/lib/x86_64-linux-gnu/libfreetype.so.6";
    static final String NOT_FREETYPE = "libgcc_s.so.1";

    private static volatile int next;

    private WineFonts() {}

    /** Before Wine starts: which programs do without fonts in this start, and in no later one. */
    static void prepare(int without) {
        next = without;
    }

    /** As soon as Winlator has written Box64's file of rules (GuestProgramLauncherComponent). */
    public static void apply(File rootDir) {
        int without = next;
        next = 0;
        try {
            if (!addRules(rootDir, without)) Log.i("SaiPen", "wine fonts: other files, left as they were");
        }
        catch (IOException | RuntimeException e) {
            Log.w("SaiPen", "wine fonts: as before: " + e);
        }
    }

    /** false: the two libraries are not as expected here, and nothing was changed. */
    static boolean addRules(File rootDir, int without) throws IOException {
        String rules = rules(without);
        if (rules.isEmpty()) return true;
        if (!link(new File(rootDir, FREETYPE).toPath())) return false;
        Files.write(new File(rootDir, RULES).toPath(), rules.getBytes(StandardCharsets.US_ASCII), StandardOpenOption.APPEND);
        return true;
    }

    /** In Box64's words. */
    static String rules(int without) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < PROGRAMS.length; i++) {
            if ((without & 1 << i) != 0) b.append("\n[").append(PROGRAMS[i]).append("]\nBOX64_EMULATED_LIBS=libfreetype.so.6\n");
        }
        return b.toString();
    }

    private static boolean link(Path link) throws IOException {
        Path to = Paths.get(NOT_FREETYPE);
        if (!Files.isRegularFile(link.resolveSibling(to))) return false;
        if (Files.isSymbolicLink(link)) return Files.readSymbolicLink(link).equals(to);
        if (Files.exists(link, LinkOption.NOFOLLOW_LINKS)) return false;   /* a real one, from another Winlator */
        Files.createSymbolicLink(link, to);
        return true;
    }
}

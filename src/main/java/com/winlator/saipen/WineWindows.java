package com.winlator.saipen;

import android.util.Log;

import java.io.File;
import java.io.IOException;

/**
 * SAI's start: Wine asks its server fewer things about SAI's many small windows.
 *
 * SAI builds its panels out of about 600 windows inside its own one and moves
 * each of them two or three times before it shows any. After every move Wine
 * 10.10 asked five more questions, each a trip to another process and back:
 *
 *   1. has the window a shape of its own (get_window_surface, for `shaped`)?
 *      Only the window manager's side of a window of its own on the desktop
 *      wants to know; a window inside another has none.
 *   2. and 3. which part of the main window's picture may be drawn
 *      (update_surface_region)? That does not change with a hidden window.
 *   4. which window lies under its corner (NtUserWindowFromPoint, for
 *      owner_hint)? Again only for a window of its own on the desktop:
 *      X11DRV_WindowPosChanged does not look at it otherwise.
 *   5. which windows are inside it (update_children_window_state)? For those
 *      drawn by OpenGL or Vulkan; they are told again when it is shown.
 *
 * Changed in Wine's x86_64-unix/win32u.so, as in this C (dlls/win32u/window.c):
 *
 *   get_window_surface:  if (!is_child) get_window_region( hwnd, FALSE, ... ) for shaped
 *   apply_window_pos:    hidden = !new_surface && !(win->dwStyle & WS_VISIBLE) && !(swp_flags & SWP_HIDEWINDOW);
 *                        if (!hidden) update_surface_region( surface_win );
 *                        if (!owner_hint && new_surface) owner_hint = NtUserWindowFromPoint( ... );
 *                        if (!hidden) update_children_window_state( hwnd );
 *
 * new_surface is NULL for a window inside another; one on the desktop always has
 * one, if only dummy_surface (get_default_window_surface). The two checks of
 * `hidden` have the place of a TRACE that follows a test of Wine's log switch:
 * that line no longer shows up in a +win log.
 *
 * Counted on a Mac, SAI 2026-12-01, up to the panels being there: 1308 of 1500
 * moves were of hidden windows. On a Galaxy Tab S6 Lite SAI is there 0.7 s sooner
 * (SPEED.md), and its screen is the same to the pixel.
 *
 * THE TRAP: these are fixed places in one build of Wine (as in WineLookup). If
 * any of them does not hold exactly the expected bytes, nothing is changed.
 *
 * A start the old way (StartHelp.oldWay: SAI did not come up, or it is another
 * program) gets Wine's own bytes back.
 */
public final class WineWindows {
    private static final String TAG = "SaiPen";

    /** Speed tests only, no switch in the app: 0 Wine asks everything as before.
     *      adb shell setprop debug.saipen.wine_windows 0 */
    public static final String PROP = "debug.saipen.wine_windows";

    /** In the app's Linux files (RootFS). */
    public static final String LIBRARY = "opt/wine/lib/wine/x86_64-unix/win32u.so";

    static final WineLookup.Edit[] EDITS = {
        /* get_window_surface, a window inside another: was get_window_region(); 1 is "not known", so not shaped */
        new WineLookup.Edit(0x10b5e5, "e8e69bffff", "b801000000"),
        /* the TRACE of the surface's size: always past it, whatever the log switch says */
        new WineLookup.Edit(0x10beee, "0f8467f8ffff", "90" + "e967f8ffff"),
        /* and in its place, 0x10bef4, from apply_window_pos: %r13 new_surface, %r15 win */
        new WineLookup.Edit(0x10bef4,
            "4c8d2d05b10000894c243c4189c831c04489d9660f7eca4489e64c89ef44895c2438660f7e4c2434e8ef93ffff"
            + "418b4f28418b57244c89ef418b7720458b472c488944241831c0e8d093ffff418b4f18418b57",
            "488b7c2410"             /* mov 0x10(%rsp),%rdi: surface_win */
            + "4d85ed" + "7516"      /* test %r13,%r13; jne ask */
            + "41f6879b00000010" + "750c"   /* testb $0x10,0x9b(%r15): WS_VISIBLE; jne ask */
            + "f644240c80" + "7505"  /* testb $0x80,0xc(%rsp): SWP_HIDEWINDOW; jne ask */
            + "e99b060000"           /* jmp past update_surface_region */
            + "e9f4040000"           /* ask: jmp back into it */
            /* 0x10bf19, in place of list_window_children: the window is %rdi */
            + "4d85ed" + "7524"      /* test %r13,%r13; jne list */
            + "f644242480" + "751d"  /* testb $0x80,0x24(%rsp): SWP_HIDEWINDOW; jne list */
            + "57" + "31c9" + "ba04000000" + "bef0ffffff"   /* push %rdi; (window, GWL_STYLE, 4 bytes, 0) */
            + "e8f9a3ffff" + "5f"    /* call get_window_long_size; pop %rdi */
            + "a900000010" + "7503"  /* test $WS_VISIBLE,%eax; jne list */
            + "31c0" + "c3"          /* return NULL: none */
            + "e979ccffff"),         /* list: jmp list_window_children */
        /* apply_window_pos: update_surface_region goes through 0x10bef4 */
        new WineLookup.Edit(0x10c408, "488b7c2410", "e9e7faffff"),
        /* apply_window_pos: update_children_window_state goes through 0x10bf19 */
        new WineLookup.Edit(0x10c6b7, "e804c5ffff", "e85df8ffff"),
        /* apply_window_pos: no owner found (%rax is 0); %rbx new_rects */
        new WineLookup.Edit(0x10c948,
            "8b43048b3b8d70ff83ef01e8a8bdffff4889c34885c00f8413fdffffe9fefcffff0f1f8000000000",
            "4d85ed" + "740e"        /* test %r13,%r13; je none */
            + "8b7304" + "ffce" + "8b3b" + "ffcf"           /* (left - 1, top - 1) */
            + "e8a5bdffff"           /* call NtUserWindowFromPoint */
            + "4889c3" + "4885c0"    /* none: owner_hint = %rax */
            + "0f8410fdffff" + "e9fbfcffff"                 /* as before */
            + "90909090"),
    };

    private WineWindows() {}

    /** Before SAI starts; fewer: false gives Wine its own bytes back. */
    public static void apply(File rootDir, boolean fewer) {
        File lib = new File(rootDir, LIBRARY);
        try {
            if (!lib.isFile()) return;
            WineLookup.State was = WineLookup.applyTo(lib, EDITS, fewer);
            if (was == WineLookup.State.UNKNOWN) Log.i(TAG, "wine windows: another Wine, left as it was");
            else if (was != (fewer ? WineLookup.State.OURS : WineLookup.State.WINES))
                Log.i(TAG, "wine windows: " + (fewer ? "changed" : "back to Wine's own"));
        }
        catch (IOException | RuntimeException e) {
            Log.w(TAG, "wine windows: not changed: " + e);
        }
    }
}

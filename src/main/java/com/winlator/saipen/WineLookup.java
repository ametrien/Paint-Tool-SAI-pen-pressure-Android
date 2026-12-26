package com.winlator.saipen;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * SAI's Open window on a folder with hundreds of drawings: a file name that
 * is not there no longer makes Wine read the whole folder.
 *
 * What was measured (Galaxy Tab S6 Lite 2022, Android 14, 235 drawings in
 * SAI Drawings, 2026-12-24, with WINEDEBUG=+file): while the window stood
 * empty for 16 s, Wine looked for F:\desktop.ini once per entry of the
 * folder, about 240 times. The file is not there, so each time Wine read the
 * whole folder to see if it is there in other letters (Desktop.INI), and one
 * reading takes about 60 ms on Android's shared storage. Twice the drawings
 * is four times the wait.
 *
 * Android's shared storage (a FUSE file system) finds a name in any letter
 * case by itself, so that second look can find nothing new. Wine knows such
 * file systems and skips it there (get_dir_case_sensitivity in
 * dlls/ntdll/unix/file.c), but does not know that Android's is one.
 *
 * What is changed, in Wine 10.10's x86_64-unix/ntdll.so, as in this C:
 *
 *   1. get_dir_case_sensitivity_stat: every FUSE file system ignores case,
 *      not only one with a ".ciopfs" file in it.
 *   2. find_file_in_dir: the check of (1) is asked for names that fit in 8.3
 *      too (desktop.ini does), but only when every character of the name is
 *      below '~'. Any other name is looked for the long way, as before:
 *        - Android ignores case for Latin letters only. On that tablet
 *          РУКА.SAI2 does not find рука.sai2, and Wine must;
 *        - a short name (DRAWIN~1.SAI) is made up by Wine, no file has it.
 *   3. read_directory_data_stat: asks for a file by its exact name first, as
 *      it did while (1) said that case matters.
 *
 * Done here, before every start, and not in build.sh: Wine is unpacked only
 * on the first start, so an update of the app would not bring it.
 *
 * THE TRAP: these are fixed places in one build of Wine. If any of them does
 * not hold exactly the expected bytes, nothing at all is changed and SAI
 * opens folders as slowly as before.
 */
public final class WineLookup {
    private static final String TAG = "SaiPen";

    private WineLookup() {}

    /** In the app's Linux files (RootFS). */
    public static final String LIBRARY = "opt/wine/lib/wine/x86_64-unix/ntdll.so";

    /** One place: where, what Wine has there, what goes there. */
    static final class Edit {
        final int at;
        final byte[] from, to;
        Edit(int at, String from, String to) {
            this.at = at;
            this.from = hex(from);
            this.to = hex(to);
            if (this.from.length != this.to.length) throw new IllegalArgumentException("length at " + at);
        }
    }

    static final Edit[] EDITS = {
        /* get_dir_case_sensitivity_stat, the FUSE branch: was fstatat(".ciopfs") */
        new Edit(0x1ba28,
            "488d942490000000" + "b900080000" + "488d3508840500" + "89df" + "e8dd11ffff" + "85c0" + "400f95c5" + "eba7",
            "31ed" + "ebc6"          /* sens = FALSE; close and return */
            + "90909090"
            /* 0x1ba30, called from find_file_in_dir: name is its (%rsp), length its %ebx */
            + "488b442408"           /* mov 8(%rsp),%rax */
            + "89d9"                 /* mov %ebx,%ecx */
            + "ffc9"                 /* next: dec %ecx */
            + "780a"                 /* js plain */
            + "66833c487e"           /* cmpw $'~',(%rax,%rcx,2) */
            + "72f5"                 /* jb next */
            + "b001" + "c3"          /* return TRUE: look the long way */
            + "e966ffffff"           /* plain: jmp get_dir_case_sensitivity_stat */
            + "90"),
        /* find_file_in_dir: a name that fits in 8.3 no longer jumps over the check */
        new Edit(0x214da, "0f8520030000", "660f1f440000"),
        /* find_file_in_dir: the check goes through 0x1ba30 */
        new Edit(0x214e9, "e8c2a4ffff", "e842a5ffff"),
        /* read_directory_data_stat: stat() whatever the check says */
        new Edit(0x20626, "0f846cfeffff", "660f1f440000"),
    };

    enum State { WINES, OURS, UNKNOWN }

    /** Wine's own bytes in every place, ours in every place, or neither. */
    static State stateOf(byte[] lib) {
        return stateOf(lib, EDITS);
    }

    static State stateOf(byte[] lib, Edit[] edits) {
        boolean wines = true, ours = true;
        for (Edit e : edits) {
            wines &= holds(lib, e.at, e.from);
            ours &= holds(lib, e.at, e.to);
        }
        return wines ? State.WINES : ours ? State.OURS : State.UNKNOWN;
    }

    /** Whether the storage under this folder finds a name in other letters. */
    static boolean ignoresCase(File folder) {
        String name = folder.getName();
        String other = name.toUpperCase(java.util.Locale.ROOT);
        if (other.equals(name)) other = name.toLowerCase(java.util.Locale.ROOT);
        return !other.equals(name) && folder.isDirectory() && new File(folder.getParentFile(), other).isDirectory();
    }

    /**
     * Before SAI starts. `drawings` is a folder on the device's shared
     * storage: where letter case matters there, Wine is left alone.
     */
    public static void apply(File rootDir, File drawings) {
        File lib = new File(rootDir, LIBRARY);
        try {
            if (!lib.isFile()) return;
            if (!ignoresCase(drawings)) {
                Log.i(TAG, "wine lookup: the storage minds letter case, left as it was");
                return;
            }
            State was = applyTo(lib);
            if (was != State.OURS) Log.i(TAG, "wine lookup: " + (was == State.WINES ? "changed" : "another Wine, left as it was"));
        }
        catch (IOException | RuntimeException e) {
            Log.w(TAG, "wine lookup: not changed: " + e);
        }
    }

    /** The state the file was in; it is replaced only when that was WINES. */
    static State applyTo(File lib) throws IOException {
        return applyTo(lib, EDITS, true);
    }

    /** ours: to our bytes, else back to Wine's. The state the file was in; one
     *  that is neither stays as it is (WineWindows uses this too). */
    static State applyTo(File lib, Edit[] edits, boolean ours) throws IOException {
        byte[] bytes = Files.readAllBytes(lib.toPath());
        State was = stateOf(bytes, edits);
        if (was != (ours ? State.WINES : State.OURS)) return was;
        for (Edit e : edits) System.arraycopy(ours ? e.to : e.from, 0, bytes, e.at, e.to.length);
        /* a whole new file, then swapped in: a start cut off half way must
         * not leave half a library */
        File tmp = new File(lib.getPath() + ".tmp");
        try {
            Files.write(tmp.toPath(), bytes);
            Files.setPosixFilePermissions(tmp.toPath(), Files.getPosixFilePermissions(lib.toPath()));
            Files.move(tmp.toPath(), lib.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        finally {
            Files.deleteIfExists(tmp.toPath());
        }
        return was;
    }

    private static boolean holds(byte[] lib, int at, byte[] want) {
        if (at + want.length > lib.length) return false;
        for (int i = 0; i < want.length; i++) if (lib[at + i] != want[i]) return false;
        return true;
    }

    private static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}

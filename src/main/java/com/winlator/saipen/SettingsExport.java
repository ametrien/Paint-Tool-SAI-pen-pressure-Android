package com.winlator.saipen;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * "Save all my settings as a zip" (Brushes page): SAI's whole settings folder,
 * tools, presets, brush and paper textures, brush and scatter shapes, swatches,
 * in one zip, under a top folder "settings". That is what Windows makes of a
 * PC's settings folder (Send to > Compressed folder), so the zip goes back in
 * with "Bring my settings from a PC", here or on another device, and onto a PC
 * it unzips into Documents > SYSTEMAX Software Development > SAIv2.
 *
 * Pictures hidden from SAI (BrushVisibility) go in too, in a folder of their
 * own beside "settings", as on the device: SAI doesn't look there, on a PC
 * either, and the import puts them back where they were, still hidden.
 *
 * Left out, as the import leaves them out (BrushImport.isJunk): SAI's own bak
 * folder, a SAI tool's backups, a Mac's extra files. A link is not followed.
 * Nothing in the settings folder is changed.
 *
 * No Android types: the JVM tests use a fake folder.
 */
public final class SettingsExport {
    private SettingsExport() {}

    /** The zip's top folder, as when Windows zips the settings folder. */
    static final String TOP = "settings";

    public static final class Result {
        public final int files;
        public final long bytes;
        Result(int files, long bytes) { this.files = files; this.bytes = bytes; }
    }

    /** The files that go in, as paths inside `folder` (settings, or the one with
     *  the hidden pictures), in a fixed order. */
    static List<String> files(File folder) {
        List<String> out = new ArrayList<>();
        collect(folder, "", out);
        Collections.sort(out);
        return out;
    }

    private static void collect(File dir, String prefix, List<String> out) {
        File[] inside = dir.listFiles();
        if (inside == null) return;
        for (File f : inside) {
            if (Files.isSymbolicLink(f.toPath())) continue;
            String path = prefix + f.getName();
            if (f.isDirectory()) collect(f, path + "/", out);
            else if (f.isFile() && !BrushImport.isJunk(BrushImport.segments(path))) out.add(path);
        }
    }

    /**
     * Writes the zip to `out`, which stays open (the caller closes it).
     * Almost all of it is BMPs: the fastest compression still more than
     * halves them, and a slow tablet is done far sooner than with the
     * default.
     */
    public static Result write(File settings, OutputStream out, BrushImport.Progress progress) throws IOException {
        File hidden = BrushVisibility.hiddenFolder(settings);
        List<String> files = files(settings), away = files(hidden);
        int total = files.size() + away.size();
        if (progress != null) progress.at(0, total);
        ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(out, 1 << 16));
        zip.setLevel(Deflater.BEST_SPEED);
        byte[] buf = new byte[1 << 16];
        long bytes = 0;
        int done = 0;
        for (int i = 0; i < total; i++) {
            boolean seen = i < files.size();
            String path = seen ? files.get(i) : away.get(i - files.size());
            File f = new File(seen ? settings : hidden, path);
            ZipEntry e = new ZipEntry((seen ? TOP : BrushVisibility.HIDDEN) + "/" + path);
            e.setTime(f.lastModified());
            zip.putNextEntry(e);
            try (InputStream in = new FileInputStream(f)) {
                for (int n; (n = in.read(buf)) > 0; ) {
                    zip.write(buf, 0, n);
                    bytes += n;
                }
            }
            zip.closeEntry();
            done++;
            if (progress != null) progress.at(done, total);
        }
        zip.finish();
        zip.flush();
        return new Result(done, bytes);
    }

    /** "SAI settings 2026-12-04.zip". */
    static String fileName(java.util.Date day) {
        return "SAI settings " + new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(day) + ".zip";
    }
}

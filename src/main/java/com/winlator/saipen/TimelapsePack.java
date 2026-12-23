package com.winlator.saipen;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Packs the DLL's raw frames (C:\sai-timelapse\frames\NNNNNNNN.frame, 4 MB
 * for a 1024 x 1024 canvas) into small files, one folder per SAI start:
 * C:\sai-timelapse\packed\2026-11-23 19-24-05\NNNNNNNN.zframe.
 *
 * Why (2026-11-23, PLAN-TIMELAPSE-0.4.31.md):
 * - 4 MB a frame filled the 512 MB budget after 128 frames, and the DLL then
 *   deleted every second frame again and again: a 25 minute drawing kept 79
 *   frames, its sketch was lost. Packed, the owner's frames of that day were
 *   9 to 13 times smaller (measured on frames from her videos, which carry
 *   the video's noise; SAI's own frames are cleaner and pack better).
 * - The DLL numbers frames from 1 at every SAI start and replaced older
 *   frames with the same number. Packed frames are out of its folder at once,
 *   in a folder of their own per SAI start, so nothing is ever replaced.
 *
 * The packing loses nothing: the pixels come back byte for byte.
 *
 * A packed file: the frame's own 112-byte header, unchanged, then the pixels
 * as one deflate stream, each row stored as its difference from the row above
 * (PNG's "up" filter: paper and flat colour become zeros, which pack best).
 *
 * No Android types: the JVM tests check it with real files.
 */
public final class TimelapsePack {
    private TimelapsePack() {}

    public static final String PACKED = ".zframe";
    private static final String WRITING = ".ztmp";

    /** C:\sai-timelapse\packed in the container. */
    public static File packedDir(File containerRoot) {
        return new File(containerRoot, ".wine/drive_c/sai-timelapse/packed");
    }

    /* ---- one frame ---- */

    /** Raw pixels (rows of `stride` bytes) to the packed form. */
    public static byte[] packPixels(byte[] px, int stride, int height) {
        int bytes = stride * height;
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(1024, bytes / 8));
        try {
            packRows(new ByteArrayInputStream(px, 0, bytes), stride, height, out);
        }
        catch (IOException e) {
            throw new IllegalStateException(e);   /* no file here: it cannot */
        }
        return out.toByteArray();
    }

    /** Bytes of a frame in hand at a time. */
    private static final int BLOCK = 64 * 1024;

    /**
     * `height` rows of `stride` bytes from `in` to the packed form in `out`,
     * a few rows at a time. A frame is packed next to SAI: with the whole
     * frame in hand it took 13 MB of memory each time, for the garbage
     * collector to clear while somebody draws. False if `in` ends early.
     */
    static boolean packRows(InputStream in, int stride, int height, OutputStream out) throws IOException {
        int rows = Math.max(1, BLOCK / stride);
        byte[] px = new byte[stride * (rows + 1)];   /* the row above, then the rows in hand */
        byte[] above = new byte[stride], packed = new byte[BLOCK];
        Deflater d = new Deflater(Deflater.BEST_SPEED);
        try {
            for (int row = 0; row < height; row += rows) {
                int bytes = Math.min(rows, height - row) * stride;
                System.arraycopy(above, 0, px, 0, stride);
                if (!readFully(in, px, stride, bytes)) return false;
                System.arraycopy(px, bytes, above, 0, stride);   /* the last one, before it changes */
                for (int i = stride + bytes - 1; i >= stride; i--) px[i] -= px[i - stride];
                d.setInput(px, stride, bytes);
                while (!d.needsInput()) out.write(packed, 0, d.deflate(packed));
            }
            d.finish();
            while (!d.finished()) out.write(packed, 0, d.deflate(packed));
            return true;
        }
        finally {
            d.end();
        }
    }

    /** False if `in` ends before `length` bytes. */
    private static boolean readFully(InputStream in, byte[] into, int offset, int length) throws IOException {
        for (int got = 0; got < length; ) {
            int n = in.read(into, offset + got, length - got);
            if (n < 0) return false;
            got += n;
        }
        return true;
    }

    /** The packed form back to raw pixels, into `into` (stride * height bytes). */
    public static void unpackPixels(byte[] packed, int offset, int length, byte[] into, int stride, int height)
            throws IOException {
        int bytes = stride * height;
        Inflater inf = new Inflater();
        try {
            inf.setInput(packed, offset, length);
            int got = 0;
            while (got < bytes) {
                int n = inf.inflate(into, got, bytes - got);
                if (n == 0 && (inf.finished() || inf.needsInput() || inf.needsDictionary())) break;
                got += n;
            }
            if (got != bytes) throw new IOException("packed frame too short: " + got + " of " + bytes);
        }
        catch (DataFormatException e) {
            throw new IOException("packed frame damaged", e);
        }
        finally {
            inf.end();
        }
        for (int i = stride; i < bytes; i++) into[i] = (byte) (into[i] + into[i - stride]);
    }

    /**
     * Packs one raw frame into `sessionDir` and deletes the raw file, only
     * after the packed one is whole on disk. Never replaces a packed frame.
     * Returns the packed file, or null when the raw one went away meanwhile
     * (the DLL thins its own folder) or could not be read whole.
     */
    public static File packOne(TimelapseFrames.Frame raw, File sessionDir) throws IOException {
        TimelapseFrames.Header h = raw.header;
        File tmp = new File(sessionDir, String.format(Locale.ROOT, "%08d", h.seq) + WRITING);
        boolean whole = false;
        try (InputStream in = new FileInputStream(raw.file)) {
            byte[] header = new byte[TimelapseFrames.HEADER_BYTES];
            if (!readFully(in, header, 0, header.length)) return null;
            if (!sessionDir.isDirectory() && !sessionDir.mkdirs()) throw new IOException("cannot create " + sessionDir);
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(header);
                if (!packRows(in, h.stride, h.height, out)) return null;
                out.getFD().sync();
            }
            whole = true;
        }
        catch (IOException e) {
            if (!raw.file.exists()) return null;
            throw e;
        }
        finally {
            if (!whole) tmp.delete();
        }
        File dest = freeName(sessionDir, h.seq);
        if (!tmp.renameTo(dest)) {
            tmp.delete();
            throw new IOException("cannot rename " + tmp + " to " + dest);
        }
        raw.file.delete();
        return dest;
    }

    /** NNNNNNNN.zframe, or NNNNNNNN-2.zframe if that is taken (it should
     *  never be: a folder is one SAI start, the DLL's numbers only rise). */
    private static File freeName(File dir, long seq) {
        String base = String.format(Locale.ROOT, "%08d", seq);
        File f = new File(dir, base + PACKED);
        for (int i = 2; f.exists(); i++) f = new File(dir, base + "-" + i + PACKED);
        return f;
    }

    /* ---- the frames folder ---- */

    /** What one packing pass did, for the log. */
    public static final class Result {
        public int frames;
        public long rawBytes, packedBytes;

        @Override public String toString() {
            return frames + " frame(s), " + (rawBytes >> 10) + " KB to " + (packedBytes >> 10) + " KB";
        }
    }

    /** Packs every whole raw frame, oldest first. The DLL's own .tmp files
     *  (a frame being written) are left alone. */
    public static Result packAll(File framesDir, File sessionDir) throws IOException {
        Result r = new Result();
        for (TimelapseFrames.Frame f : TimelapseFrames.list(framesDir)) {
            long rawLen = f.file.length();
            File p = packOne(f, sessionDir);
            if (p == null) continue;
            r.frames++;
            r.rawBytes += rawLen;
            r.packedBytes += p.length();
        }
        return r;
    }

    /**
     * Raw frames of an earlier SAI start still in the DLL's folder, packed
     * into a session of their own, so that a new SAI start cannot write over
     * them or be taken for the same one. Never while SAI may be writing.
     */
    public static Result packLeftovers(File containerRoot, Date now) throws IOException {
        File frames = TimelapseVideo.framesDir(containerRoot);
        if (TimelapseVideo.countFrames(frames) == 0) return new Result();
        File session = newSessionDir(packedDir(containerRoot), now);
        Result r = packAll(frames, session);
        /* the DLL's documents.txt is still that SAI start's: it goes along */
        if (r.frames > 0) TimelapseDocs.copyInto(TimelapseDocs.source(containerRoot), session);
        return r;
    }

    /** A new folder for one SAI start: "2026-11-23 19-24-05", the time it
     *  began, so folders sort in drawing order. "(2)" if taken. */
    public static File newSessionDir(File packedRoot, Date start) {
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.ROOT).format(start);
        File f = new File(packedRoot, stamp);
        for (int i = 2; f.exists(); i++) f = new File(packedRoot, stamp + " (" + i + ")");
        return f;
    }

    /** Session folders, oldest first. */
    public static List<File> sessions(File packedRoot) {
        List<File> out = new ArrayList<>();
        File[] dirs = packedRoot.listFiles(File::isDirectory);
        if (dirs == null) return out;
        Collections.addAll(out, dirs);
        Collections.sort(out, (a, b) -> a.getName().compareTo(b.getName()));
        return out;
    }

    /** Every packed frame, per session, each session in frame order. */
    public static List<TimelapseFrames.Frame> list(File packedRoot) {
        List<TimelapseFrames.Frame> out = new ArrayList<>();
        for (File s : sessions(packedRoot)) out.addAll(listSession(s));
        return out;
    }

    public static List<TimelapseFrames.Frame> listSession(File sessionDir) {
        List<TimelapseFrames.Frame> out = new ArrayList<>();
        File[] files = sessionDir.listFiles((d, n) -> n.endsWith(PACKED));
        if (files == null) return out;
        for (File f : files) {
            TimelapseFrames.Header h = TimelapseFrames.readHeaderOnly(f);
            if (h != null) out.add(new TimelapseFrames.Frame(f, h, sessionDir.getName()));
        }
        Collections.sort(out, (a, b) -> Long.compare(a.header.seq, b.header.seq));
        return out;
    }

    public static int count(File packedRoot) {
        int n = 0;
        for (File s : sessions(packedRoot)) {
            String[] names = s.list((d, name) -> name.endsWith(PACKED));
            if (names != null) n += names.length;
        }
        return n;
    }

    public static long bytes(File packedRoot) {
        long n = 0;
        for (File s : sessions(packedRoot)) {
            File[] files = s.listFiles((d, name) -> name.endsWith(PACKED));
            if (files != null) for (File f : files) n += f.length();
        }
        return n;
    }

    /** Session folders with no frames left go (after a video, or thinning). */
    public static void removeEmptySessions(File packedRoot) {
        for (File s : sessions(packedRoot)) {
            File[] left = s.listFiles();
            if (left == null) continue;
            boolean any = false;
            for (File f : left) {
                if (f.getName().endsWith(WRITING)) f.delete();   /* a pack cut short */
                else if (!f.getName().startsWith(TimelapseDocs.FILE)) any = true;   /* it goes with the frames */
            }
            if (!any) {
                for (File f : left) if (f.getName().startsWith(TimelapseDocs.FILE)) f.delete();
                s.delete();
            }
        }
    }

    /* ---- the space they take ---- */

    /**
     * Past `budget` bytes, thins the session with the most frames down to
     * half, keeping frames evenly spread over its TIME (evenKeep), never its
     * first or its last, again until under budget or nothing more can go. A
     * long drawing keeps its whole span, only coarser, and one session never
     * empties another. Returns the frames deleted.
     *
     * "Every second frame" was the rule before: each pass thinned the old
     * frames again while the new ones stayed whole, so after a few passes the
     * video was nearly all the last minutes (furisode, 2026-11-26).
     *
     * The room is the artist's choice, 2 GB at least: this is a safety net,
     * not something a drawing session should meet.
     */
    public static int enforceBudget(File packedRoot, long budget) {
        int deleted = 0;
        long total = bytes(packedRoot);
        while (total > budget) {
            List<TimelapseFrames.Frame> biggest = null;
            for (File s : sessions(packedRoot)) {
                List<TimelapseFrames.Frame> l = listSession(s);
                if (biggest == null || l.size() > biggest.size()) biggest = l;
            }
            if (biggest == null || biggest.size() < 3) break;
            int before = deleted;
            long[] times = new long[biggest.size()];
            for (int i = 0; i < times.length; i++) times[i] = biggest.get(i).header.tickMs;
            boolean[] keep = evenKeep(times, (times.length + 1) / 2);
            for (int i = 0; i < biggest.size(); i++) {
                if (keep[i]) continue;
                File f = biggest.get(i).file;
                long len = f.length();
                if (f.delete()) {
                    deleted++;
                    total -= len;
                }
            }
            if (deleted == before) break;
        }
        return deleted;
    }

    /**
     * Which of the frames taken at `times` (in order) to keep so that `keep`
     * of them stay, evenly spread over the time from the first to the last:
     * for each evenly spaced moment, the nearest frame not yet kept. The first
     * and the last always stay.
     */
    static boolean[] evenKeep(long[] times, int keep) {
        int n = times.length;
        boolean[] out = new boolean[n];
        if (n == 0) return out;
        if (keep >= n) {
            java.util.Arrays.fill(out, true);
            return out;
        }
        keep = Math.max(2, keep);
        out[0] = out[n - 1] = true;
        long t0 = times[0], t1 = times[n - 1];
        int j = 1;
        for (int k = 1; k < keep - 1; k++) {
            double target = t0 + (t1 - t0) * (double) k / (keep - 1);
            while (j < n - 2 && Math.abs(times[j + 1] - target) <= Math.abs(times[j] - target)) j++;
            int pick = j;
            while (pick < n - 1 && out[pick]) pick++;
            if (pick < n - 1) out[pick] = true;
            j = Math.max(j, pick);
        }
        return out;
    }

    /* ---- reading ---- */

    /** A frame's pixels, raw or packed, into `into` (stride * height bytes). */
    public static void readPixels(TimelapseFrames.Frame f, byte[] into) throws IOException {
        TimelapseFrames.Header h = f.header;
        int bytes = h.stride * h.height;
        if (f.file.getName().endsWith(PACKED)) {
            byte[] all = readAll(f.file, -1);
            if (all == null || all.length <= TimelapseFrames.HEADER_BYTES) throw new IOException("short frame " + f.file);
            unpackPixels(all, TimelapseFrames.HEADER_BYTES, all.length - TimelapseFrames.HEADER_BYTES, into, h.stride, h.height);
        }
        else {
            byte[] all = readAll(f.file, TimelapseFrames.HEADER_BYTES + (long) bytes);
            if (all == null) throw new IOException("short frame " + f.file);
            System.arraycopy(all, TimelapseFrames.HEADER_BYTES, into, 0, bytes);
        }
    }

    /** The file's first `length` bytes (all of it for -1); null if shorter. */
    private static byte[] readAll(File f, long length) throws IOException {
        long len = length < 0 ? f.length() : length;
        if (len > Integer.MAX_VALUE - 16) throw new IOException("frame too large " + f);
        byte[] b = new byte[(int) len];
        try (InputStream in = new FileInputStream(f)) {
            int got = 0;
            while (got < b.length) {
                int r = in.read(b, got, b.length - got);
                if (r < 0) return null;
                got += r;
            }
        }
        return b;
    }
}

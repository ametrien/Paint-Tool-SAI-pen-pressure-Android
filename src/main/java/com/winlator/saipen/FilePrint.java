package com.winlator.saipen;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * A drawing file's fingerprint, for CanvasTime to know a file by more than
 * its name (2026-12-06): the same bytes give the same number, other bytes
 * (almost surely) another. Read, never written: nothing is ever added to an
 * artist's file, which is SAI's own format.
 *
 * Only three slices are read (start, middle, end, SLICE bytes each) with the
 * size, so a drawing of hundreds of megabytes costs no more than a small one.
 * Two files alike in all of that and different elsewhere would pass for one;
 * a drawing's layers are compressed all through, so a stroke anywhere moves
 * the bytes after it, the end slice too.
 *
 * No Android types: the JVM tests run it as it is.
 */
public final class FilePrint {
    private FilePrint() {}

    static final int SLICE = 64 * 1024;

    /** The fingerprint, never 0; 0 when the file cannot be read. */
    public static long of(File file) {
        if (file == null || !file.isFile()) return 0;
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            long size = in.length();
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            for (int i = 0; i < 8; i++) sha.update((byte) (size >>> (8 * i)));
            byte[] buf = new byte[SLICE];
            if (size <= 3L * SLICE) {
                /* a small file: all of it */
                read(in, sha, buf, 0, size);
            }
            else {
                read(in, sha, buf, 0, SLICE);
                read(in, sha, buf, size / 2 - SLICE / 2, SLICE);
                read(in, sha, buf, size - SLICE, SLICE);
            }
            byte[] d = sha.digest();
            long v = 0;
            for (int i = 0; i < 8; i++) v = (v << 8) | (d[i] & 0xff);
            return v == 0 ? 1 : v;
        }
        catch (IOException | NoSuchAlgorithmException | RuntimeException e) {
            return 0;
        }
    }

    /**
     * A drawing's look (CanvasTime.Reader.look) from its small picture shrunk
     * to 8 x 8: `grey` is the 64 cells, row by row, 0 to 255. A bit for each
     * cell lighter than their mean; never 0 (0 is "not known").
     */
    public static long look(int[] grey) {
        if (grey == null || grey.length != 64) return 0;
        long sum = 0;
        for (int g : grey) sum += g;
        long v = 0;
        for (int i = 0; i < 64; i++) if ((long) grey[i] * 64 > sum) v |= 1L << i;
        return v == 0 ? 1 : v;
    }

    private static void read(RandomAccessFile in, MessageDigest sha, byte[] buf, long from, long length)
            throws IOException {
        in.seek(from);
        long left = length;
        while (left > 0) {
            int n = in.read(buf, 0, (int) Math.min(buf.length, left));
            if (n < 0) break;
            sha.update(buf, 0, n);
            left -= n;
        }
    }
}

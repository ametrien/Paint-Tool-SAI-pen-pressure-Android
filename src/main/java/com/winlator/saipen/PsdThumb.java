package com.winlator.saipen;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;

/**
 * The small JPEG picture Photoshop and Clip Studio Paint keep in a .psd or
 * .psb, for the Drawings cards. THE TRAP: SAI writes none (seen in files of
 * Alpha.2026.12.01), so its .psd had an empty card; for those there is
 * picture(), made from the finished picture every such file ends with.
 *
 * From Adobe's published file format:
 *
 *   26-byte header: "8BPS", u16 version (1 psd, 2 psb), 6 reserved, u16
 *   channels, u32 height, u32 width, u16 depth, u16 colour mode
 *   colour mode data: u32 length + data
 *   image resources: u32 length, then blocks: "8BIM", u16 id, a Pascal name
 *   padded to an even length (the length byte counts), u32 size, data padded
 *   to an even size
 *   resource 1036 (0x040C), the thumbnail: 28 bytes (u32 format, 1 = JPEG,
 *   then width, height, row bytes, total size, compressed size, u16 bits,
 *   u16 planes), then the JPEG file itself
 *
 *   layers and masks: u32 length (u64 in a .psb) + data
 *   the finished picture: u16 compression (0 none, 1 PackBits), for PackBits
 *   the byte count of every row of every channel (u16, u32 in a .psb), then
 *   the rows, one channel after the other
 *
 * Big-endian. jpeg() reads only the start of the file, picture() also some
 * of the rows at its end. No Android types.
 */
public final class PsdThumb {
    private PsdThumb() {}

    static final int THUMBNAIL = 0x040C;
    /** A thumbnail is a few tens of KB; anything far bigger is not one. */
    static final int MAX_THUMB = 4 << 20;

    /** A whole file without the small picture: picture() can make one. */
    public static final class NoThumbnail extends IOException {
        NoThumbnail() {
            super("no thumbnail in the file");
        }
    }

    /** The thumbnail of `file` as JPEG bytes. */
    public static byte[] jpeg(File file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file), 65536))) {
            return jpeg(in);
        }
    }

    static byte[] jpeg(DataInputStream in) throws IOException {
        if (in.readInt() != 0x38425053) throw new IOException("not a .psd or .psb");   // "8BPS"
        int version = in.readUnsignedShort();
        if (version != 1 && version != 2) throw new IOException("unknown PSD version " + version);
        skip(in, 6 + 2 + 4 + 4 + 2 + 2);
        skip(in, u32(in));                                   // colour mode data
        long left = u32(in);                                 // image resources
        while (left >= 12) {
            if (in.readInt() != 0x3842494D) throw new IOException("broken image resources");  // "8BIM"
            int id = in.readUnsignedShort();
            int nameLen = in.readUnsignedByte();
            int name = (nameLen + 1 + 1) & ~1;               // with its length byte, made even
            skip(in, name - 1);
            long size = u32(in);
            long padded = (size + 1) & ~1L;
            left -= 4 + 2 + name + 4 + padded;
            if (id == THUMBNAIL) {
                if (size < 28 || size > MAX_THUMB) throw new IOException("bad thumbnail size " + size);
                int format = in.readInt();
                skip(in, 24);
                if (format != 1) throw new IOException("thumbnail is not a JPEG");
                byte[] jpeg = new byte[(int) size - 28];
                in.readFully(jpeg);
                return jpeg;
            }
            skip(in, padded);
        }
        throw new NoThumbnail();
    }

    /** A small picture: `argb` row by row, nothing of it see-through. */
    public static final class Picture {
        public final int width, height;
        public final int[] argb;

        Picture(int width, int height, int[] argb) {
            this.width = width;
            this.height = height;
            this.argb = argb;
        }
    }

    /** How many of the file's rows make one row of the small picture. */
    private static final int ROWS = 3;
    /** Photoshop's own limit for a .psb. */
    private static final int MAX_SIDE = 300_000;

    /** The finished picture, no bigger than about twice `maxPx` across. */
    public static Picture picture(File file, int maxPx) throws IOException {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            if (in.readInt() != 0x38425053) throw new IOException("not a .psd or .psb");
            int version = in.readUnsignedShort();
            if (version != 1 && version != 2) throw new IOException("unknown PSD version " + version);
            boolean big = version == 2;
            in.seek(12);
            int channels = in.readUnsignedShort(), height = in.readInt(), width = in.readInt();
            int depth = in.readUnsignedShort(), mode = in.readUnsignedShort();
            if (width <= 0 || height <= 0 || width > MAX_SIDE || height > MAX_SIDE)
                throw new IOException("bad size " + width + " x " + height);
            int colours = mode == 3 ? 3 : mode == 1 ? 1 : 0;   // RGB, grey
            if (depth != 8 || colours == 0 || channels < colours)
                throw new IOException("no small picture for depth " + depth + ", mode " + mode);
            pass(in, in.readInt() & 0xffffffffL);              // colour mode data
            pass(in, in.readInt() & 0xffffffffL);              // image resources
            pass(in, big ? in.readLong() : in.readInt() & 0xffffffffL);   // layers and masks
            int compression = in.readUnsignedShort();
            if (compression != 0 && compression != 1) throw new IOException("compression " + compression);
            long data = in.getFilePointer();

            /* where each row of the colours begins */
            long[] at = null;
            if (compression == 1) {
                int count = Math.multiplyExact(height, colours), each = big ? 4 : 2;
                byte[] sizes = new byte[Math.multiplyExact(count, each)];
                in.readFully(sizes);
                at = new long[count + 1];
                at[0] = data + (long) height * channels * each;
                for (int i = 0; i < count; i++) {
                    long size = 0;
                    for (int b = 0; b < each; b++) size = size << 8 | sizes[i * each + b] & 0xff;
                    at[i + 1] = at[i] + size;
                }
            }

            int step = Math.max(1, Math.max(width, height) / Math.max(1, maxPx));
            int w = (width + step - 1) / step, h = (height + step - 1) / step;
            int[] argb = new int[Math.multiplyExact(w, h)];
            java.util.Arrays.fill(argb, 0xff000000);
            byte[] row = new byte[width];
            int[] sum = new int[w];
            for (int c = 0; c < colours; c++) {
                for (int y = 0; y < h; y++) {
                    java.util.Arrays.fill(sum, 0);
                    int from = y * step, rows = Math.min(ROWS, Math.min(step, height - from));
                    int span = Math.min(step, height - from);
                    for (int r = 0; r < rows; r++) {
                        int line = c * height + from + r * span / rows;
                        if (at == null) {
                            in.seek(data + (long) line * width);
                            in.readFully(row);
                        }
                        else unpack(in, at[line], at[line + 1] - at[line], row);
                        for (int x = 0; x < width; x++) sum[x / step] += row[x] & 0xff;
                    }
                    for (int x = 0; x < w; x++) {
                        int v = sum[x] / (rows * Math.min(step, width - x * step));
                        argb[y * w + x] |= colours == 1 ? v << 16 | v << 8 | v : v << 16 - 8 * c;
                    }
                }
            }
            return new Picture(w, h, argb);
        }
    }

    /** One PackBits row into `row`; what a damaged row does not fill is black. */
    private static void unpack(RandomAccessFile in, long at, long size, byte[] row) throws IOException {
        if (size > row.length * 2L + 16) throw new IOException("bad row of " + size + " bytes");
        byte[] b = new byte[(int) size];
        in.seek(at);
        in.readFully(b);
        int i = 0, x = 0;
        while (i < b.length && x < row.length) {
            int n = b[i++];
            if (n >= 0) {
                int len = Math.min(n + 1, Math.min(b.length - i, row.length - x));
                System.arraycopy(b, i, row, x, len);
                i += n + 1;
                x += len;
            }
            else if (n != -128 && i < b.length) {
                int end = Math.min(row.length, x + 1 - n);
                java.util.Arrays.fill(row, x, end, b[i++]);
                x = end;
            }
        }
        java.util.Arrays.fill(row, x, row.length, (byte) 0);
    }

    private static void pass(RandomAccessFile in, long n) throws IOException {
        long to = in.getFilePointer() + n;
        if (n < 0 || to > in.length()) throw new EOFException();
        in.seek(to);
    }

    private static long u32(DataInputStream in) throws IOException {
        return in.readInt() & 0xffffffffL;
    }

    private static void skip(DataInputStream in, long n) throws IOException {
        while (n > 0) {
            long s = in.skip(n);
            if (s <= 0) {
                if (in.read() < 0) throw new EOFException();
                s = 1;
            }
            n -= s;
        }
    }
}

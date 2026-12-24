package com.winlator.saipen;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * The canvas size of a drawing in pixels, for its page in All drawings. Only
 * the first bytes of the file are read (a .jpg's up to its frame header).
 *
 *   .sai2       u32 width at 0x14, u32 height at 0x18, little-endian. There
 *               is no published description: worked out from 6 real files,
 *               whose small picture (Sai2Thumb) has the same shape, two of
 *               them A4 at 300 dpi (2480 x 3508)
 *   .psd .psb   u32 height at 14, u32 width at 18, big-endian
 *   .png        the IHDR chunk, always first
 *   .jpg        the first frame header (SOF)
 *   .bmp        the info header; a negative height means top row first
 *   .tga        u16 width at 12, u16 height at 14; it has no magic bytes
 *
 * Not .sai (SAI Ver.1): the whole file is scrambled. No Android types: the
 * JVM tests run it as it is.
 */
public final class CanvasSize {
    private CanvasSize() {}

    /** SAI's own limit is 100,000; Photoshop's for a .psb 300,000. */
    private static final int MAX_SIDE = 300_000;

    public static final class Size {
        public final int width, height;

        Size(int width, int height) {
            this.width = width;
            this.height = height;
        }
    }

    /** Whether the size can be read from this kind of file (DrawingFormats.of). */
    public static boolean known(String kind) {
        return !kind.isEmpty() && !kind.equals("sai");
    }

    public static Size of(File file) throws IOException {
        String kind = DrawingFormats.of(file);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            switch (kind) {
                case "sai2": {
                    byte[] h = head(in, 0x1c);
                    for (int i = 0; i < Sai2Thumb.MAGIC.length; i++)
                        if (h[i] != Sai2Thumb.MAGIC[i]) throw new IOException("not a SAI Ver.2 canvas");
                    return size(le32(h, 0x14), le32(h, 0x18));
                }
                case "psd":
                case "psb":
                    if (in.readInt() != 0x38425053) throw new IOException("not a .psd or .psb");   // "8BPS"
                    head(in, 10);
                    int psdHeight = in.readInt();
                    return size(in.readInt(), psdHeight);
                case "png":
                    if (in.readLong() != 0x89504E470D0A1A0AL) throw new IOException("not a .png");
                    in.readInt();
                    if (in.readInt() != 0x49484452) throw new IOException("no IHDR");
                    return size(in.readInt(), in.readInt());
                case "jpg":
                    return jpg(in);
                case "bmp": {
                    byte[] h = head(in, 26);
                    if (h[0] != 'B' || h[1] != 'M') throw new IOException("not a .bmp");
                    if (le32(h, 14) == 12) return size(le16(h, 18), le16(h, 20));   // OS/2's old header
                    return size(le32(h, 18), Math.abs(le32(h, 22)));
                }
                case "tga": {
                    byte[] h = head(in, 18);
                    int type = h[2] & ~8;                        // 8: the same, run-length packed
                    if (type < 1 || type > 3) throw new IOException("not a .tga picture");
                    return size(le16(h, 12), le16(h, 14));
                }
                default:
                    throw new IOException("no canvas size for ." + kind);
            }
        }
    }

    private static Size jpg(DataInputStream in) throws IOException {
        if (in.readUnsignedShort() != 0xffd8) throw new IOException("not a .jpg");
        while (true) {
            if (in.readUnsignedByte() != 0xff) throw new IOException("broken .jpg");
            int m = in.readUnsignedByte();
            while (m == 0xff) m = in.readUnsignedByte();         // fill bytes
            if (m == 0xda || m == 0xd9) throw new IOException("no frame header");
            int length = in.readUnsignedShort() - 2;
            if (length < 0) throw new IOException("broken .jpg");
            /* C0..CF are frame headers, but for C4, C8 and CC */
            if (m >= 0xc0 && m <= 0xcf && m != 0xc4 && m != 0xc8 && m != 0xcc) {
                in.readUnsignedByte();
                int height = in.readUnsignedShort();
                return size(in.readUnsignedShort(), height);
            }
            for (int n; length > 0; length -= n) {
                n = in.skipBytes(length);
                if (n <= 0) throw new EOFException();
            }
        }
    }

    private static Size size(int width, int height) throws IOException {
        if (width <= 0 || height <= 0 || width > MAX_SIDE || height > MAX_SIDE)
            throw new IOException("bad size " + width + " x " + height);
        return new Size(width, height);
    }

    private static byte[] head(DataInputStream in, int n) throws IOException {
        byte[] b = new byte[n];
        in.readFully(b);
        return b;
    }

    private static int le16(byte[] b, int at) {
        return b[at] & 0xff | (b[at + 1] & 0xff) << 8;
    }

    private static int le32(byte[] b, int at) {
        return le16(b, at) | le16(b, at + 2) << 16;
    }
}

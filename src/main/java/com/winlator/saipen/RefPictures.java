package com.winlator.saipen;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Reading pictures for the reference window (ReferencePanel) and copying
 * them into F:\References, from Android's own picker, a drop, or another
 * app's Share (AddReferenceActivity). The rules without Android are in
 * RefAdd, where the JVM tests check them.
 */
final class RefPictures {
    /** The long side of a picture turned into another kind, at most. */
    private static final int TURNED_MAX = 4096;
    /** A PNG or BMP with more pixels than this is kept smaller: the whole of
     *  it would have to be read each time it is shown. A JPEG need not be. */
    private static final long PLAIN_MAX = 40_000_000L;

    private RefPictures() {}

    /** The pictures in an answer of Android's picker, or in a Share. */
    static List<Uri> uris(ClipData clip, Uri one) {
        List<Uri> l = new ArrayList<>();
        for (int i = 0; clip != null && i < clip.getItemCount(); i++) {
            Uri u = clip.getItemAt(i).getUri();
            if (u != null && !l.contains(u)) l.add(u);
        }
        if (l.isEmpty() && one != null) l.add(one);
        return l;
    }

    /** Android's own picker for pictures, several at once: the newest, the
     *  Downloads, the Gallery, any folder. It needs no permission. */
    static Intent picker() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        return i;
    }

    /**
     * One picture copied into `dir`, for good: the new file, or the same
     * picture if it was there already. The original is only read. PNG, JPEG
     * and BMP stay as they are; what SAI cannot open (WebP, GIF, HEIC, AVIF)
     * becomes a PNG, a photo a JPEG. Throws when it is no picture.
     */
    static File add(Context c, File dir, Uri uri, long at) throws IOException {
        String name = displayName(c, uri);
        RefAdd.clearOld(dir, System.currentTimeMillis());
        File part = RefAdd.part(dir), turned = null;
        try {
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException("nothing to read");
                RefAdd.copy(in, part);
            }
            RefAdd.Kind kind = RefAdd.kind(part);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(part.getPath(), o);
            if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("no picture: " + o.outMimeType);
            boolean asItIs = kind == RefAdd.Kind.JPEG || kind != RefAdd.Kind.OTHER && (long) o.outWidth * o.outHeight <= PLAIN_MAX;
            if (asItIs) return RefAdd.place(dir, RefAdd.fileName(name, kind.end), part, at);

            Bitmap b = read(c, Uri.fromFile(part), TURNED_MAX);
            if (b == null) throw new IOException("could not read " + o.outMimeType);
            String mime = String.valueOf(o.outMimeType);
            boolean photo = (mime.contains("heic") || mime.contains("heif") || mime.contains("avif")) && !b.hasAlpha();
            turned = RefAdd.part(dir);
            try (OutputStream out = new FileOutputStream(turned)) {
                if (!b.compress(photo ? Bitmap.CompressFormat.JPEG : Bitmap.CompressFormat.PNG, photo ? 95 : 100, out))
                    throw new IOException("could not write the copy");
            }
            finally {
                b.recycle();
            }
            return RefAdd.place(dir, RefAdd.fileName(name, photo ? RefAdd.Kind.JPEG.end : RefAdd.Kind.PNG.end), turned, at);
        }
        catch (RuntimeException e) {
            /* another app's provider said no, or broke down */
            throw new IOException("could not read it: " + e, e);
        }
        finally {
            part.delete();
            if (turned != null) turned.delete();
        }
    }

    /** The picture's name as its app gives it; its file's name for a file. */
    static String displayName(Context c, Uri uri) {
        if ("content".equals(uri.getScheme())) {
            try (Cursor q = c.getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (q != null && q.moveToFirst() && q.getString(0) != null) return q.getString(0);
            }
            catch (RuntimeException ignored) {
                /* some providers refuse the question: the link's end then */
            }
        }
        return uri.getLastPathSegment();
    }

    /** A picture, at most `max` pixels across, turned the way its camera
     *  said; null when it is none. */
    static Bitmap read(Context c, Uri uri, int max) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inSampleSize = RefLook.sampleSize(o.outWidth, o.outHeight, max);
        Bitmap b;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            b = BitmapFactory.decodeStream(in, null, d);
        }
        if (b == null) return null;
        int degrees = 0;
        boolean mirror = false;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            int turn = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (turn) {
                case ExifInterface.ORIENTATION_ROTATE_90: degrees = 90; break;
                case ExifInterface.ORIENTATION_ROTATE_180: degrees = 180; break;
                case ExifInterface.ORIENTATION_ROTATE_270: degrees = 270; break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: mirror = true; break;
                case ExifInterface.ORIENTATION_TRANSPOSE: degrees = 90; mirror = true; break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: degrees = 180; mirror = true; break;
                case ExifInterface.ORIENTATION_TRANSVERSE: degrees = 270; mirror = true; break;
                default: break;
            }
        } catch (Exception ignored) {
            /* not a JPEG: no camera turn */
        }
        if (degrees != 0 || mirror) {
            Matrix m = new Matrix();
            if (mirror) m.postScale(-1, 1);
            m.postRotate(degrees);
            Bitmap t = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (t != b) b.recycle();
            b = t;
        }
        /* fit inside `max` exactly (inSampleSize only halves) */
        int longSide = Math.max(b.getWidth(), b.getHeight());
        if (longSide > max) {
            float s = max / (float) longSide;
            Bitmap t = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * s)), Math.max(1, Math.round(b.getHeight() * s)), true);
            if (t != b) b.recycle();
            b = t;
        }
        return b;
    }
}

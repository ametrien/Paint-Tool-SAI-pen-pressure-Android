package com.winlator.saipen;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Stand-in timelapse frames, for a speed test from a computer
 * (TimelapseRecorder.PROP): does the work on the frames slow SAI down? Real
 * ones come only when somebody draws, and test strokes would count in the
 * artist's own drawing statistics.
 *
 * They are written as our DLL writes them (aside, then renamed), but into a
 * folder of their own, so the artist's frames are never touched. They are
 * packed and made into video there by the same code, and all of it goes when
 * SAI closes.
 *
 * The picture is an A4 page as the DLL shrinks it, and packs about as well as
 * a real drawing: 13 to 1 (259 frames of 2026-12-22, 750,092 KB to 59,247 KB).
 *
 * No Android types: the JVM tests check it with real files.
 */
final class TimelapseStandIn {
    /** In the app's own files folder. */
    static final String FOLDER = "timelapse-test";
    static final int WIDTH = 1024, HEIGHT = 724, STRIDE = WIDTH * 4;
    /** Different pictures, so that the video has something to do. */
    private static final int PICTURES = 4;
    /** Raw frames kept when nothing packs them ("off"). */
    static final int KEEP = 5;

    private final File root;
    private final ScheduledExecutorService thread = Guard.timer("sai-timelapse-test");
    private volatile byte[][] pictures;   /* made on this thread, asked for on the packer's */
    private long seq;

    TimelapseStandIn(File root) {
        this.root = root;
    }

    /** The number in the property's words, 0 for none. */
    static int every(String prop) {
        for (String w : prop.trim().split("\\s+")) {
            try {
                int ms = Integer.parseInt(w);
                if (ms > 0) return ms;
            }
            catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    /** In place of SAI's container; null until the pictures are made. */
    File root() {
        return pictures == null ? null : root;
    }

    /** A frame every `ms`, from ten seconds on: SAI starts first. */
    void start(int ms) {
        thread.execute(this::prepare);
        thread.scheduleWithFixedDelay(this::write, 10_000, ms, TimeUnit.MILLISECONDS);
    }

    /** An earlier test may have been cut short. */
    void prepare() {
        delete(root);
        TimelapseVideo.framesDir(root).mkdirs();
        byte[][] made = new byte[PICTURES][];
        for (int i = 0; i < PICTURES; i++) made[i] = picture(i);
        pictures = made;
    }

    void write() {
        File frames = TimelapseVideo.framesDir(root);
        String name = String.format(Locale.ROOT, "%08d", ++seq);
        File tmp = new File(frames, name + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(header(seq));
            out.write(pictures[(int) (seq % PICTURES)]);
        }
        catch (IOException e) {
            Guard.caught("timelapse test: a stand-in frame", e);
            return;
        }
        tmp.renameTo(new File(frames, name + ".frame"));
        new File(frames, String.format(Locale.ROOT, "%08d.frame", seq - KEEP)).delete();
    }

    void stop() {
        thread.shutdownNow();
        try {
            thread.awaitTermination(2, TimeUnit.SECONDS);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        delete(root);
    }

    private static void delete(File f) {
        File[] in = f.listFiles();
        if (in != null) for (File x : in) delete(x);
        f.delete();
    }

    /** TL_FRAME_HDR (timelapse_win.h). */
    static byte[] header(long seq) {
        ByteBuffer b = ByteBuffer.allocate(TimelapseFrames.HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        b.put(TimelapseFrames.MAGIC.getBytes(StandardCharsets.US_ASCII));
        b.position(8);
        b.putInt(WIDTH).putInt(HEIGHT).putInt(STRIDE).putInt(0).putLong(seq).putLong(seq * 1000).putLong(1);
        b.put("stand-in".getBytes(StandardCharsets.US_ASCII));
        return b.array();
    }

    /** White paper, soft colour with a little grain, and lines over it. */
    static byte[] picture(int which) {
        Random r = new Random(7 + which);
        byte[] px = new byte[STRIDE * HEIGHT];
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int p = y * STRIDE + x * 4;
                double dx = (x - 420.0) / 180, dy = (y - 380.0) / 140, d = dx * dx + dy * dy;
                double colour = d >= 1 ? 0 : 1 - d;
                int grain = colour > 0.55 ? r.nextInt(5) - 2 : 0;
                px[p] = (byte) (255 - (int) (colour * 90) + (colour > 0 ? grain : 0));
                px[p + 1] = (byte) (255 - (int) (colour * 60) + (colour > 0 ? grain : 0));
                px[p + 2] = (byte) (255 - (int) (colour * 25) - Math.abs(grain));
                px[p + 3] = (byte) 255;
            }
        }
        for (int line = 0; line < 60; line++) {
            double x = r.nextInt(WIDTH), y = r.nextInt(HEIGHT), way = r.nextDouble() * 6.3, wide = 1 + r.nextDouble() * 4;
            for (int step = 0; step < 300; step++) {
                way += (r.nextDouble() - 0.5) * 0.12;
                x += Math.cos(way);
                y += Math.sin(way);
                dab(px, x, y, wide);
            }
        }
        return px;
    }

    /** A dark round dab with a soft edge. */
    private static void dab(byte[] px, double cx, double cy, double wide) {
        int reach = (int) Math.ceil(wide) + 1;
        for (int y = (int) cy - reach; y <= (int) cy + reach; y++) {
            for (int x = (int) cx - reach; x <= (int) cx + reach; x++) {
                if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) continue;
                double ink = Math.min(1, wide + 0.5 - Math.hypot(x - cx, y - cy));
                if (ink <= 0) continue;
                int p = y * STRIDE + x * 4;
                for (int c = 0; c < 3; c++) px[p + c] = (byte) Math.min(px[p + c] & 0xff, (int) (255 - ink * 225));
            }
        }
    }
}

package com.winlator.saipen;

/** SAI's colour wheel for the tests: drawn as SAI does, with its two round
 *  markers, and following clicks. Sizes as measured in SAI at 150 %. */
final class DrawnWheel implements SaiColorHand.Screen {
    enum Mode { HSV, V_HSV, HSL }

    final int w, h, back;
    final float cx, cy, r;
    final Mode mode;
    float hue, s, v;
    int[] shown;
    /** The markers, larger than SAI's own by so much. */
    double larger = 1;
    /** How long SAI takes to draw after a click; a click it refuses. */
    long redrawMs = 60, now, due = Long.MAX_VALUE;
    boolean refuse, gone, deaf;
    int clicks;
    /** Rows above this are scrolled away. */
    int cutTop;

    DrawnWheel(int w, int h, float cx, float cy, float r, Mode mode, int back) {
        this.w = w;
        this.h = h;
        this.cx = cx;
        this.cy = cy;
        this.r = r;
        this.mode = mode;
        this.back = back;
        hue = 200;
        s = 0.3f;
        v = 0.7f;
        shown = draw();
    }

    int half() {
        return Math.round(0.542f * r);
    }

    static int color(Mode m, float hue, float s, float v) {
        float max, min;
        if (m == Mode.HSV) {
            max = 255 * v;
            min = max * (1 - s);
        }
        else if (m == Mode.V_HSV) {
            max = 255 * v;
            min = Math.max(0, max - s * (127.5f + max / 2));
        }
        else {
            float c = (1 - Math.abs(2 * v - 1)) * s;
            max = 255 * (v + c / 2);
            min = 255 * (v - c / 2);
        }
        float[] p = new float[3];
        for (int i = 0; i < 3; i++) {
            float d = Math.abs(SaiColorWheel.turn(i * 120, hue));
            p[i] = min + (max - min) * Math.max(0, Math.min(1, 2 - d / 60));
        }
        return Math.round(p[0]) << 16 | Math.round(p[1]) << 8 | Math.round(p[2]);
    }

    int color() {
        return color(mode, hue, s, v);
    }

    private static float hueAt(double dx, double dy) {
        return (float) ((60 + Math.toDegrees(Math.atan2(dx, -dy)) + 720) % 360);
    }

    int[] draw() {
        int[] px = new int[w * h];
        int half = half();
        double a = Math.toRadians(hue - 60);
        double hx = cx + 0.9 * r * Math.sin(a), hy = cy - 0.9 * r * Math.cos(a);
        double sx = cx - half + s * 2 * half, sy = cy - half + (1 - v) * 2 * half;
        double mark = larger * Math.max(3.5, r * 0.055), thick = larger * Math.max(1, r / 100);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double dx = x - cx, dy = y - cy, d = Math.hypot(dx, dy);
                int c = back;
                boolean ring = d <= r && d >= 0.8 * r, square = Math.abs(dx) <= half && Math.abs(dy) <= half;
                if (ring) c = color(Mode.HSV, hueAt(dx, dy), 1, 1);
                else if (square) c = color(mode, hue, (float) (dx + half) / (2 * half), (float) (half - dy) / (2 * half));
                if (Math.abs(Math.hypot(x - hx, y - hy) - mark) < thick) c = color(Mode.HSV, (hue + 180) % 360, 1, 1);
                if (Math.abs(Math.hypot(x - sx, y - sy) - mark) < thick) c = SaiColorWheel.max(color()) > 140 ? 0x404040 : 0xFFFFFF;
                px[y * w + x] = y < cutTop ? back : c;
            }
        }
        return px;
    }

    @Override public int[] look() {
        if (gone) return null;
        if (now >= due) {
            shown = draw();
            due = Long.MAX_VALUE;
        }
        return shown;
    }

    @Override public boolean click(SaiColorWheel.Spot at) {
        if (refuse) return false;
        clicks++;
        now += 40;
        if (deaf) return true;
        double dx = at.x - cx, dy = at.y - cy, d = Math.hypot(dx, dy);
        int half = half();
        if (Math.abs(dx) <= half && Math.abs(dy) <= half) {
            s = (float) (dx + half) / (2 * half);
            v = (float) (half - dy) / (2 * half);
        }
        else if (d <= r && d >= 0.8 * r) hue = hueAt(dx, dy);
        else throw new AssertionError("a click beside the wheel: " + at.x + "," + at.y);
        due = now + redrawMs;
        return true;
    }

    @Override public long now() {
        return now;
    }

    @Override public void pause(int ms) {
        now += ms;
    }
}

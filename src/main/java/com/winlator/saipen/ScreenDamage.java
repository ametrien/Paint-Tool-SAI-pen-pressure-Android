package com.winlator.saipen;

/**
 * What changed on the X screen since the last frame, so that with the front
 * buffer only that part is copied onto the glass (GLRenderer).
 *
 * With the front buffer the display shows the very buffer we copy into, and
 * it reads it top to bottom without waiting for us. Copying the whole
 * 2000 x 1200 frame (~10 MB) takes long on a weak GPU (Tab S6 Lite), so the
 * display often shows it half done: the top from the new frame, the bottom
 * from the old one. A stroke hides this (its pixels only get added), the
 * brush circle under the cursor does not: it moves, and its halves show up
 * as stripes and trails. Android's own low latency stylus helpers
 * (GLFrontBufferedRenderer) do the same as here: only the small piece that
 * changed goes into the front buffer.
 *
 * The pixels copied are SAI's own frame, as before; only less of it is
 * copied when less changed.
 *
 * One box around everything, as DirtyRect: two far apart changes copy what
 * lies between, never more than the whole screen was.
 */
public final class ScreenDamage {
    private int x0, y0, x1, y1;     // X screen pixels, x1, y1 exclusive; empty when x0 >= x1
    private boolean all;

    public ScreenDamage() {
        clear();
    }

    public void clear() {
        x0 = Integer.MAX_VALUE; y0 = Integer.MAX_VALUE; x1 = Integer.MIN_VALUE; y1 = Integer.MIN_VALUE;
        all = false;
    }

    /** A change at x, y (X screen pixels), w by h. */
    public void add(int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        if (x < x0) x0 = x;
        if (y < y0) y0 = y;
        if (x + w > x1) x1 = x + w;
        if (y + h > y1) y1 = y + h;
    }

    /** Everything changed, or it is not known what did. */
    public void addAll() {
        all = true;
    }

    public boolean isAll() {
        return all;
    }

    public boolean isEmpty() {
        return !all && (x0 >= x1 || y0 >= y1);
    }

    /**
     * The box in surface pixels as {x, y, width, height}, GL's origin at the
     * bottom left, for glScissor and glBlitFramebuffer. The X screen is shown
     * scaled into the view (ViewTransformation: view at viewX, viewY, viewW by
     * viewH inside a surface surfW by surfH); pad surface pixels are added all
     * round for the filtering at the edges of a scaled pixel. Clipped to the
     * surface. False when nothing is left, or when everything changed (copy
     * the whole frame then).
     */
    public boolean toSurface(int screenW, int screenH, int viewX, int viewY, int viewW, int viewH,
                             int surfW, int surfH, int pad, int[] out) {
        if (all || isEmpty() || screenW <= 0 || screenH <= 0) return false;
        double sx = (double) viewW / screenW, sy = (double) viewH / screenH;
        int left = (int) Math.floor(viewX + x0 * sx) - pad;
        int right = (int) Math.ceil(viewX + x1 * sx) + pad;
        /* X's y goes down from the top, GL's goes up from the bottom */
        int bottom = (int) Math.floor(viewY + (screenH - y1) * sy) - pad;
        int top = (int) Math.ceil(viewY + (screenH - y0) * sy) + pad;
        left = Math.max(0, left);
        bottom = Math.max(0, bottom);
        right = Math.min(surfW, right);
        top = Math.min(surfH, top);
        if (left >= right || bottom >= top) return false;
        out[0] = left; out[1] = bottom; out[2] = right - left; out[3] = top - bottom;
        return true;
    }
}

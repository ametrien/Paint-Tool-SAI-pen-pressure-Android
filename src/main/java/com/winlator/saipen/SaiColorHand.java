package com.winlator.saipen;

/**
 * The steps that give SAI a colour with its colour wheel, as a hand does them
 * (SaiColor): the hue in the ring, then the shade in the square, looking at
 * SAI's window before and after each click.
 *
 * No Android types: the JVM tests play SAI with a wheel of their own.
 */
final class SaiColorHand {
    enum Result {
        /** SAI has the colour. */
        SET,
        /** No colour wheel in any of SAI's windows, also after scrolling. */
        NO_WHEEL,
        /** Another window is over the wheel, or the pen is down in SAI. */
        BUSY,
        /** Clicked, but the wheel did not follow. */
        NOT_TAKEN
    }

    /** SAI's wheel on the screen. */
    interface Screen {
        /** The wheel's part of SAI's window as it is now; null when it went. */
        int[] look();
        /** A left click there; false if it may not be made: nothing is
         *  pressed then. */
        boolean click(SaiColorWheel.Spot at) throws InterruptedException;
        long now();
        void pause(int ms) throws InterruptedException;
    }

    /** How often to look, and how long SAI may take to draw the wheel anew
     *  after a click. */
    static final int LOOK_MS = 20, REDRAW_MS = 1200;

    private SaiColorHand() {}

    /** SAI gets the colour `rgb`; `k`: its wheel in a part of w*h pixels. */
    static Result take(SaiColorWheel k, int w, int h, int rgb, Screen sai) throws InterruptedException {
        int[] px = sai.look();
        if (px == null) return Result.NO_WHEEL;
        SaiColorWheel.Spot shade = k.shadeSpot(px, w, h, rgb);
        if (shade == null || shade.off > SaiColorWheel.GOOD) {
            if (!k.showsHue(px, w, h, rgb)) {
                SaiColorWheel.Spot hue = k.hueSpot(px, w, h, rgb);
                if (hue == null) return Result.NO_WHEEL;
                if (!sai.click(hue)) return Result.BUSY;
                for (long end = sai.now() + REDRAW_MS; !k.showsHue(px, w, h, rgb) && sai.now() < end; ) {
                    sai.pause(LOOK_MS);
                    if ((px = sai.look()) == null) return Result.NOT_TAKEN;
                }
                /* a shade of the wrong hue is a wrong colour */
                if (!k.showsHue(px, w, h, rgb)) return Result.NOT_TAKEN;
                shade = k.shadeSpot(px, w, h, rgb);
            }
            if (shade == null) return Result.NOT_TAKEN;
            if (shade.off > k.reach(px, w, h, rgb)) {
                /* it is under SAI's marker: that goes to a corner first */
                SaiColorWheel.Spot away = k.awayFrom(shade);
                if (!sai.click(away)) return Result.BUSY;
                for (long end = sai.now() + REDRAW_MS; !k.markerAt(px, w, h, away) && sai.now() < end; ) {
                    sai.pause(LOOK_MS);
                    if ((px = sai.look()) == null) return Result.NOT_TAKEN;
                }
                shade = k.shadeSpot(px, w, h, rgb);
                if (shade == null) return Result.NOT_TAKEN;
            }
        }
        if (!sai.click(shade)) return Result.BUSY;
        for (long end = sai.now() + REDRAW_MS; ; ) {
            sai.pause(LOOK_MS);
            if ((px = sai.look()) == null) return Result.NOT_TAKEN;
            if (k.markerAt(px, w, h, shade)) return Result.SET;
            if (sai.now() >= end) return Result.NOT_TAKEN;
        }
    }
}

package com.winlator.saipen;

/**
 * The two-finger gestures exactly as they were up to 0.7.8, for whoever likes that feel better
 * (TwoFingerWays.Feel.AS_0_7_8; the owner, 2026-12-31): the first of zoom, move and turn that
 * reaches 30 px is it until the fingers lift, and a turn starts at once, with the cursor on a
 * circle around the fingers. TwoFingerGesture hands the whole gesture over to it.
 *
 * Do not improve it: that it stays as it was is all it is for. Its old faults belong to it
 * (TwoFingerGesture says which they are). TwoFingerGesture078Test compares it with what
 * 0.7.8 did.
 */
final class TwoFingerGesture078 {
    /** The first of the three to go this far, X screen pixels, is what the gesture is. */
    private static final float DECIDE_PX = 30f;
    private static final float MIN_ROTATE_RADIUS = 150f, CHANGE_PX = 60f, MIN_SPREAD = 8f;
    private static final int WHEEL_UP = TwoFingerGesture.WHEEL_UP, WHEEL_DOWN = TwoFingerGesture.WHEEL_DOWN,
        WHEEL_LEFT = TwoFingerGesture.WHEEL_LEFT, WHEEL_RIGHT = TwoFingerGesture.WHEEL_RIGHT, MAX_ZOOM_STEPS = 16;
    private static final float SCROLL_PX_PER_CLICK = 100f,
        SCROLL_PX_PER_KEY = SCROLL_PX_PER_CLICK * TwoFingerGesture.KEY_UNITS / PenWire.NOTCH, HOP_PX = 60f, CLEAR_TURN = 2f;
    private static final double SPREAD_PER_STEP = 1.18, ZOOM_HYSTERESIS = 0.6, TURN_HYSTERESIS = 0.6;

    private enum Mode { NONE, SCROLL, ZOOM, ROTATE }

    private final TwoFingerGesture.Sink sink;
    private TwoFingerGesture.Watch watch;
    private boolean active = false;
    private Mode mode = Mode.NONE;
    private float startMidX, startMidY, lastMidX, lastMidY;
    private double startLogSpread, logScale;
    private float startSpread;
    private float accumX, accumY;
    private boolean cursorPlaced = false;
    private int zoomSent;
    private boolean rotating;
    private int lastRotX, lastRotY;
    private double startAngle, lastAngle, turned;
    /* Turn.CLEAR: turned this far when it was decided. Turn.STEPS_...: the canvas is turned this far */
    private double turnZero, turnedSteps;
    private java.util.function.Supplier<TwoFingerWays> chosen = () -> TwoFingerWays.STANDARD;
    /* how this gesture goes */
    private TwoFingerWays ways = TwoFingerWays.STANDARD;
    /* this gesture scrolls with the hand, and the hand is down */
    private boolean byDrag, panning;
    private int lastPanX, lastPanY;

    TwoFingerGesture078(TwoFingerGesture.Sink sink) {
        this.sink = sink;
    }

    public void setWatch(TwoFingerGesture.Watch watch) {
        this.watch = watch;
    }

    /** Asked as each gesture begins: how it zooms, moves and turns. */
    public void setWays(java.util.function.Supplier<TwoFingerWays> chosen) {
        this.chosen = chosen;
    }

    /** How the gesture going on (or the last one) goes. */
    public TwoFingerWays ways() {
        return ways;
    }

    public boolean isActive() {
        return active;
    }

    /** Zoom, move or turn: is it known which this is? */
    public boolean isDecided() {
        return active && mode != Mode.NONE;
    }

    /** Both fingers' current X screen points. */
    public void move(float x1, float y1, float x2, float y2) {
        float midX = (x1 + x2) / 2f, midY = (y1 + y2) / 2f;
        double logSpread = Math.log(Math.max(MIN_SPREAD, (float) Math.hypot(x2 - x1, y2 - y1)));
        if (!active) {
            active = true;
            mode = Mode.NONE;
            ways = chosen.get();
            startMidX = lastMidX = midX;
            startMidY = lastMidY = midY;
            startLogSpread = logSpread;
            startSpread = (float) Math.hypot(x2 - x1, y2 - y1);
            logScale = 0;
            accumX = accumY = 0;
            cursorPlaced = false;
            zoomSent = 0;
            rotating = false;
            startAngle = lastAngle = Math.atan2(y2 - y1, x2 - x1);
            turned = turnZero = turnedSteps = 0;
            if (watch != null) watch.begun();
            return;
        }

        logScale = logSpread - startLogSpread;
        accumX += midX - lastMidX;
        accumY += midY - lastMidY;
        lastMidX = midX;
        lastMidY = midY;
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double dA = angle - lastAngle;
        /* the line between the fingers has no direction: Android may hand the
         * two fingers over in swapped order, which flips the angle by 180 deg
         * (THE TRAP of the first try: +12/-12 steps per event, and every
         * scroll and pinch was taken for a turn). Wrap into +-90 deg. */
        while (dA > Math.PI / 2) dA -= Math.PI;
        while (dA < -Math.PI / 2) dA += Math.PI;
        turned += dA;
        lastAngle = angle;

        if (mode == Mode.NONE) {
            float spreadChange = Math.abs((float) Math.hypot(x2 - x1, y2 - y1) - startSpread);
            float travel = (float) Math.hypot(midX - startMidX, midY - startMidY);
            /* how far a fingertip moved along the circle around the midpoint */
            float arc = (float) Math.abs(turned) * Math.max(startSpread, MIN_SPREAD) / 2f;
            /* what is switched off decides nothing: the fingers still do the others */
            float zoom = ways.zoom == TwoFingerWays.Zoom.OFF ? 0 : spreadChange;
            float scroll = ways.move == TwoFingerWays.Move.OFF ? 0 : travel;
            float turn = ways.turn == TwoFingerWays.Turn.OFF ? 0
                : ways.turn == TwoFingerWays.Turn.CLEAR ? arc / CLEAR_TURN : arc;
            float most = Math.max(turn, Math.max(zoom, scroll));
            if (most >= DECIDE_PX) {
                mode = most == turn ? Mode.ROTATE : zoom > scroll ? Mode.ZOOM : Mode.SCROLL;
                byDrag = mode == Mode.SCROLL && ways.move.byHand();
                /* a long way for the canvas to jump at once: it turns from here on */
                if (ways.turn == TwoFingerWays.Turn.CLEAR) turnZero = turned;
                if (watch != null)
                    watch.decided(byDrag ? "pan" : mode.name().toLowerCase(java.util.Locale.ROOT), spreadChange, travel, arc);
            }
        }

        if (mode == Mode.SCROLL && ways.change == TwoFingerWays.Change.TO_ZOOM && ways.zoom != TwoFingerWays.Zoom.OFF) {
            float spreadChange = Math.abs((float) Math.hypot(x2 - x1, y2 - y1) - startSpread);
            float travel = (float) Math.hypot(midX - startMidX, midY - startMidY);
            if (spreadChange >= CHANGE_PX && spreadChange > travel) {
                letGo();   /* SAI's hand, if it had the canvas */
                mode = Mode.ZOOM;
                /* zooms where the fingers are now, not where the move began */
                startMidX = midX;
                startMidY = midY;
                cursorPlaced = false;
                if (watch != null)
                    watch.decided("zoom", spreadChange, travel, (float) Math.abs(turned) * Math.max(startSpread, MIN_SPREAD) / 2f);
            }
        }

        /* no pause for the timelapse while two fingers move the canvas: a slow
         * gesture gives SAI a step only now and then (2026-12-23) */
        if (mode != Mode.NONE) TimelapseRecorder.given();

        if (mode == Mode.ZOOM) {
            double diff = stepsShown() - zoomSent;
            /* Zoom.LIFT: all of it in end() */
            if (ways.zoom != TwoFingerWays.Zoom.LIFT && Math.abs(diff) >= ZOOM_HYSTERESIS) sendZoom((int) Math.round(diff));
        }
        else if (mode == Mode.ROTATE) {
            rotateDrag(ways.turn == TwoFingerWays.Turn.LIFT);
        }
        else if (mode == Mode.SCROLL) {
            if (byDrag) pan(midX, midY);
            else scroll(midX, midY);
        }
    }

    /** The gesture is over (a finger went up, or a third came down): the
     *  steps the fingers still owe SAI go out now, and what a way that does
     *  not follow every move has kept back. */
    public void end() {
        if (active && mode == Mode.ZOOM) {
            sendZoom((int) Math.round(stepsShown() - zoomSent));
        }
        try {
            if (rotating) rotateDrag(false);
            if (panning) panTo(lastMidX, lastMidY);
        }
        finally {
            letGo();
        }
        if (active && watch != null) watch.ended(false);
        active = false;
        mode = Mode.NONE;
    }

    /** The gesture is taken back (Android says a palm, PalmFilter): a
     *  drag lets go, but no zoom steps it still owed go out. */
    public void cancel() {
        letGo();
        if (active && watch != null) watch.ended(true);
        active = false;
        mode = Mode.NONE;
    }

    /** No button or key of ours stays down. The flags go first: an error in
     *  the sink must not make the next end() let go a second time. */
    private void letGo() {
        boolean r = rotating, p = panning;
        rotating = panning = false;
        if (r) sink.rotateEnd();
        if (p) sink.panEnd();
    }

    /** The hand goes down where the fingers began, so the canvas also makes
     *  up for the travel that decided the gesture. */
    private void pan(float midX, float midY) {
        if (!panning) {
            lastPanX = Math.round(startMidX);
            lastPanY = Math.round(startMidY);
            panning = true;
            sink.panBegin(lastPanX, lastPanY);
        }
        if (ways.move == TwoFingerWays.Move.LIFT) return;   /* in end() */
        if (ways.move == TwoFingerWays.Move.HOPS
            && Math.hypot(panned(startMidX, midX) - lastPanX, panned(startMidY, midY) - lastPanY) < HOP_PX) return;
        panTo(midX, midY);
    }

    private void panTo(float midX, float midY) {
        int x = panned(startMidX, midX), y = panned(startMidY, midY);
        if (x == lastPanX && y == lastPanY) return;
        sink.panDrag(x, y);
        lastPanX = x;
        lastPanY = y;
    }

    /** Where the hand is for fingers that went from `start` to `now`: with them, unless a speed is chosen. */
    private int panned(float start, float now) {
        double speed = ways.moveSpeed.factor;
        return speed == 1 ? Math.round(now) : (int) Math.round(start + (now - start) * speed);
    }

    /** The spread so far in SAI steps, capped. */
    private double stepsShown() {
        double steps = logScale / Math.log(SPREAD_PER_STEP) * ways.zoomSpeed.factor;
        return Math.max(-MAX_ZOOM_STEPS, Math.min(MAX_ZOOM_STEPS, steps));
    }

    /** The rotate drag's cursor to where it is for the turn so far: on a circle
     *  around the start point, starting at the first finger's side.
     *  onlyBegin: the drag begins, and the canvas waits for end(). */
    private void rotateDrag(boolean onlyBegin) {
        double r = Math.max(MIN_ROTATE_RADIUS, startSpread / 2f);
        double a0 = startAngle + Math.PI;
        if (!rotating) {
            lastRotX = (int) Math.round(startMidX + r * Math.cos(a0));
            lastRotY = (int) Math.round(startMidY + r * Math.sin(a0));
            rotating = true;
            sink.rotateBegin(lastRotX, lastRotY);
        }
        if (onlyBegin) return;
        double a = a0 + turnShown();
        int x = (int) Math.round(startMidX + r * Math.cos(a));
        int y = (int) Math.round(startMidY + r * Math.sin(a));
        if (x == lastRotX && y == lastRotY) return;
        sink.rotateDrag(x, y);
        lastRotX = x;
        lastRotY = y;
    }

    /** How far the canvas is to be turned now: as far as the fingers, or by whole steps. */
    private double turnShown() {
        double t = turned - turnZero;
        if (ways.turn.degrees == 0) return t;
        double step = Math.toRadians(ways.turn.degrees);
        if (Math.abs(t - turnedSteps) >= TURN_HYSTERESIS * step) turnedSteps = Math.round(t / step) * step;
        return turnedSteps;
    }

    private void sendZoom(int steps) {
        if (steps == 0) return;
        /* the DLL zooms at the cursor: where the pinch began */
        if (!cursorPlaced) {
            sink.moveCursor(Math.round(startMidX), Math.round(startMidY));
            cursorPlaced = true;
        }
        sink.zoom(steps);
        zoomSent += steps;
    }

    private void scroll(float midX, float midY) {
        float px = ways.move == TwoFingerWays.Move.FINE || ways.move == TwoFingerWays.Move.KEYS
            ? SCROLL_PX_PER_KEY : SCROLL_PX_PER_CLICK;
        px /= (float) ways.moveSpeed.factor;
        int clicksY = (int) (accumY / px);
        int clicksX = (int) (accumX / px);
        if (clicksX == 0 && clicksY == 0) return;
        /* the wheel goes to the window under the cursor: between the fingers */
        if (!cursorPlaced) {
            sink.moveCursor(Math.round(midX), Math.round(midY));
            cursorPlaced = true;
        }
        accumY -= clicksY * px;
        accumX -= clicksX * px;
        /* fingers down (+y) pull the canvas down: the view scrolls up */
        for (int i = 0; i < Math.abs(clicksY); i++) step(clicksY > 0 ? WHEEL_UP : WHEEL_DOWN);
        /* fingers right (+x) pull the canvas right: the view scrolls left */
        for (int i = 0; i < Math.abs(clicksX); i++) step(clicksX > 0 ? WHEEL_LEFT : WHEEL_RIGHT);
    }

    private void step(int button) {
        if (ways.move == TwoFingerWays.Move.FINE) sink.finer(button);
        else if (ways.move == TwoFingerWays.Move.KEYS) sink.arrow(button);
        else sink.wheel(button);
    }
}

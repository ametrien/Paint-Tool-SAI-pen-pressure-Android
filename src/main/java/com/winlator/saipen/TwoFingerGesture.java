package com.winlator.saipen;

/**
 * Two fingers on the canvas: drag them to scroll the canvas in any
 * direction, spread or pinch them to zoom at the point between them.
 *
 * Winlator's own two-finger handling only scrolled up and down (wheel
 * buttons 4 and 5), and read a pinch as "hold one finger, drag with the
 * other" = a left-button drag. Here a gesture is one of two kinds, decided
 * by what happens first:
 *
 * - SCROLL (the fingers moved together by SCROLL_START_PX first): one
 *   wheel notch per SCROLL_PX_PER_CLICK, both axes, sent to our wintab32.dll
 *   as "S <dx> <dy>" lines (notchMove); the DLL presses SAI's own Scroll View
 *   arrow keys (issue #24 on the Mac). Up to 0.6.2 these were X wheel
 *   buttons, which the DLL rewrote inside SAI; that also caught a real
 *   mouse's wheel, which now goes to SAI untouched (MouseWheel).
 *   Or, if chosen (TwoFingerWays.Move.HAND, HOPS, LIFT): SAI's own hand,
 *   Space + left drag from where the fingers began, so the canvas moves with
 *   the fingers and not in notches. Not unless asked for: the drag starts
 *   with a left press under the fingers, so over a panel it is a press on
 *   that panel, which the notches never are.
 * - ZOOM (the spread changed by ZOOM_START_RATIO first): SAI's own zoom,
 *   through the DLL's "Z <steps>" line at the point where the pinch began.
 *   SAI zooms only its canvas, in fixed steps, and redraws after each.
 * - ROTATE (the fingers turned around each other first, measured as the arc
 *   a fingertip travelled): SAI's own free rotation, Alt+Space + left drag.
 *   The cursor is dragged around the point where the gesture began, as far
 *   as the fingers have turned, so SAI turns the view along with them.
 *   THE TRAP of the first try: SAI2's Rotate View CW/CCW have NO default
 *   keys, and Delete (taken for Rotate Left) is Erase Layer.
 *
 * Each of the three can go another way, or be off (TwoFingerWays, chosen under
 * Gestures): asked once, as a gesture begins, and kept until it ends.
 *
 * How the zoom is paced, and why:
 * - one SAI step per 18 % of finger spread (SPREAD_PER_STEP), the first at
 *   10 %: quick, like the Mac's trackpad pinch. 0.3.1 waited for 30 % and
 *   then sent at most every 200 ms ("very laggy"); 0.3.2's 25 % was
 *   "faster but not fast enough";
 * - a step needs 0.6 of a step's spread change past the last one, so
 *   fingers resting near a half step do not zoom in and out by turns;
 * - how fast the steps then reach SAI is ZoomPacer's job: each as soon as
 *   SAI has drawn the one before.
 *
 * THE TRAP of 0.3.0, which scaled the picture on the tablet while the
 * fingers moved and told SAI at the end: the tablet only has the picture of
 * the WHOLE window, so the panels and menus grew and shrank with the canvas.
 * That looked broken. Only SAI knows where its canvas is.
 *
 * Directions follow the fingers, like any touch screen: fingers moving down
 * pull the canvas down (the view scrolls up).
 *
 * No Android types: the JVM tests drive it with plain coordinates and times.
 */
public final class TwoFingerGesture {
    /* X pointer buttons (com.winlator.xserver.Pointer.Button codes) */
    public static final int WHEEL_UP = 4, WHEEL_DOWN = 5, WHEEL_LEFT = 6, WHEEL_RIGHT = 7;

    /** One notch of `button` as the DLL's move {dx, dy} (PenWire.scrollLine):
     *  up and right are positive, as a wheel counts them in Windows. */
    public static int[] notchMove(int button) {
        switch (button) {
            case WHEEL_UP: return new int[] {0, PenWire.NOTCH};
            case WHEEL_DOWN: return new int[] {0, -PenWire.NOTCH};
            case WHEEL_LEFT: return new int[] {-PenWire.NOTCH, 0};
            case WHEEL_RIGHT: return new int[] {PenWire.NOTCH, 0};
            default: return new int[] {0, 0};
        }
    }

    /** The same for one arrow key's worth (Move.FINE). */
    public static int[] keyMove(int button) {
        int[] d = notchMove(button);
        return new int[] {d[0] * KEY_UNITS / PenWire.NOTCH, d[1] * KEY_UNITS / PenWire.NOTCH};
    }

    /** X screen pixels of finger travel per wheel click. Winlator's own
     *  vertical two-finger scroll used 100. */
    public static final float SCROLL_PX_PER_CLICK = 100f;

    /**
     * A gesture is decided once the fingers have travelled together, or
     * their spread has changed, by this many X screen pixels: whichever of
     * the two is bigger then. A pinch moves the fingers apart while the
     * point between them stays; a scroll moves that point while the spread
     * stays.
     *
     * THE TRAP: deciding by "spread +10 % before 40 px of travel" (0.3.3)
     * took scrolls for zooms: fingers drift apart a little while they move,
     * and +10 % of a 200 px spread is only 20 px.
     */
    public static final float DECIDE_PX = 30f;

    /** One SAI zoom step per this change of the finger spread. */
    public static final double SPREAD_PER_STEP = 1.18;

    /** How far past the last step the spread must go for the next one, in
     *  steps (while moving; at the end half a step is enough). */
    public static final double ZOOM_HYSTERESIS = 0.6;

    /** No more steps than this in one pinch, either way. */
    public static final int MAX_ZOOM_STEPS = 16;

    /** The rotate drag's radius around the gesture's start point, at least
     *  (X screen pixels): a small circle makes SAI's angle jumpy. */
    public static final float MIN_ROTATE_RADIUS = 150f;

    /** Our DLL presses an arrow key for every 70 of a notch's 120 (PAN_UNIT_DEFAULT in
     *  wintab32.c). Move.FINE sends just that. THE TRAP: less, and slow fingers move
     *  nothing, as the DLL forgets what is left over after 250 ms. */
    public static final int KEY_UNITS = 70;

    /** Move.FINE and KEYS: finger travel per press of an arrow key, as far as in notches. */
    public static final float SCROLL_PX_PER_KEY = SCROLL_PX_PER_CLICK * KEY_UNITS / PenWire.NOTCH;

    /** Move.HOPS: SAI's hand moves on after this much travel, X screen pixels. */
    public static final float HOP_PX = 60f;

    /** Turn.CLEAR: a turn has to be this many times the pinch or the move in it. */
    public static final float CLEAR_TURN = 2f;

    /** Turn.STEPS_...: how far past the last angle the fingers must turn for the
     *  next one, in steps, so fingers at rest do not turn the canvas to and fro. */
    public static final double TURN_HYSTERESIS = 0.6;

    /** Change.TO_ZOOM: a move becomes a zoom once the spread has changed by this much
     *  since the gesture began, X screen pixels, and by more than the fingers have
     *  travelled. Twice DECIDE_PX: fingers drift apart a little while they move. */
    public static final float CHANGE_PX = 60f;

    /** Fingers closer than this (X screen pixels) give no usable spread. */
    private static final float MIN_SPREAD = 8f;

    public interface Sink {
        /** Put the cursor at this X screen point. */
        void moveCursor(int x, int y);
        /** One wheel click of this X button. */
        void wheel(int button);
        /** The part of that for one arrow key (keyMove). */
        void finer(int button);
        /** One press of the arrow key that way. */
        void arrow(int button);
        /** Zoom SAI by `steps` (+ in, - out) at the cursor. */
        void zoom(int steps);
        /** Start SAI's rotate drag (Alt+Space, button down) at this point. */
        void rotateBegin(int x, int y);
        /** Move the rotate drag to this point. */
        void rotateDrag(int x, int y);
        /** End the rotate drag (button up, Space and Alt up). */
        void rotateEnd();
        /** Start dragging the canvas with SAI's hand (Space, button down) at this point. */
        void panBegin(int x, int y);
        /** Move the hand to this point. */
        void panDrag(int x, int y);
        /** Let the canvas go (button up, Space up). */
        void panEnd();
    }

    /** Told how each gesture goes, for the pinch log (PinchLog). */
    public interface Watch {
        void begun();
        /** "zoom", "scroll", "pan" (a scroll with SAI's hand) or "rotate", and what decided it: X screen
         *  pixels of spread change, midpoint travel and fingertip arc */
        void decided(String mode, float spread, float travel, float arc);
        /** The fingers are done; cancelled: taken back as a palm. */
        void ended(boolean cancelled);
    }

    private enum Mode { NONE, SCROLL, ZOOM, ROTATE }

    private final Sink sink;
    private Watch watch;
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

    public TwoFingerGesture(Sink sink) {
        this.sink = sink;
    }

    public void setWatch(Watch watch) {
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

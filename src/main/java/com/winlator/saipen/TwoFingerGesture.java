package com.winlator.saipen;

/**
 * Two fingers on the canvas: drag them to scroll the canvas in any
 * direction, spread or pinch them to zoom at the point between them, turn
 * them to turn it.
 *
 * Winlator's own two-finger handling only scrolled up and down (wheel
 * buttons 4 and 5), and read a pinch as "hold one finger, drag with the
 * other" = a left-button drag. Here the canvas does one of three things at a
 * time, the one the fingers do most (Shares):
 *
 * - SCROLL (the fingers move together): one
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
 * - ZOOM (the spread changes): SAI's own zoom,
 *   through the DLL's "Z <steps>" line at the point where the pinch began.
 *   SAI zooms only its canvas, in fixed steps, and redraws after each.
 * - ROTATE (the fingers turn around each other, measured as the arc
 *   the fingertips travelled): SAI's own free rotation, Alt+Space + left drag.
 *   The cursor goes around the middle of SAI's canvas window as far as the
 *   fingers have turned, so SAI turns the view along with them (beginTurn).
 *   THE TRAP of the first try: SAI2's Rotate View CW/CCW have NO default
 *   keys, and Delete (taken for Rotate Left) is Erase Layer.
 *
 * It changes to another of the three in the middle of a gesture (lookAgain):
 * - what so far looked like one thing turns out to be another: what little the
 *   first had done is taken back, and the canvas catches up with the fingers;
 * - or the fingers did one thing and now do the next: the first stays as it is.
 * Up to 0.7.9-pretest1 the first decision was final, so a turn that began a
 * little like a pinch stayed a zoom until the fingers lifted.
 * SAI does only one of them at a time, so the first is always ended before the
 * next begins, and that one waits until SAI is ready for it (mayDrag, zoomBy).
 *
 * Each of the three can go another way, or be off, and the changing can be
 * switched off (TwoFingerWays, chosen under Gestures): asked once, as a gesture
 * begins, and kept until it ends. Whoever wants the feel of 0.7.8 back gets just
 * that: TwoFingerGesture078 has the whole gesture then.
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
     * Nothing is decided before the fingers have gone this far, X screen
     * pixels: apart, together, or around each other (one fingertip's way).
     * A pinch moves the fingers apart while the point between them stays; a
     * scroll moves that point while the spread stays.
     *
     * No hand does only one of the three, so they are compared (Shares), and
     * if nothing is CLEARLY ahead the fingers are watched a little longer, up
     * to LATEST_PX. And as long as nothing has come of it in SAI it is decided
     * anew (look): a hand often grips or opens first and turns a moment later.
     * Nobody sees that, as a zoom's first step comes at +10 % and a scroll's
     * first notch after 100 px. Once SAI has done something: lookAgain.
     *
     * THE TRAPS: deciding by "spread +10 % before 40 px of travel" (0.3.3)
     * took scrolls for zooms: fingers drift apart a little while they move,
     * and +10 % of a 200 px spread is only 20 px.
     * And up to 0.7.8 the first of the three to reach 30 px won, where a pinch
     * counted both fingertips' way and a turn only one's: turning was hard to
     * start (Galaxy Tab S11 Ultra, 2026-12-29), and always a scroll if the hand
     * turned around a point outside the two fingers.
     */
    static final float DECIDE_PX = 30f;

    /** This far, and what is ahead is taken, clearly or not. */
    static final float LATEST_PX = 90f;

    /** Clearly ahead: this many times the next one. */
    static final float CLEARLY = 1.25f;

    /**
     * What a turn and a move count for next to a pinch, and a turn next to a move: the
     * standard, which the percentages under Gestures go on from (TwoFingerWays.turnEase and
     * the others).
     *
     * A pinch is measured by both fingertips' way and a turn by one's, so a turn would
     * count twice. It is less, as every pinch turns the line between the
     * fingers a little: in the three pinches in the reports up to 0.7.1 (issues #15,
     * #16, #18) the fingertips went up to 0.9 times as far around as apart. A move
     * counts a little less, as a thumb that stays behind moves the middle in a pinch
     * and in a turn alike. And whoever only moves the canvas hardly turns the fingers, but
     * a hand that turns from the wrist takes their middle along: TURN_TO_MOVE lets that
     * be a turn as long as it turns around a point less than 1.4 finger spreads away.
     *
     * This and the numbers below were chosen with made-up hands, as untidy as those three
     * pinches, and with 31 real gestures of one person on a Galaxy Tab S6 Lite and variants
     * of them (2026-12-31).
     */
    static final float TURN_COUNTS = 1.4f, MOVE_COUNTS = 0.85f, TURN_TO_MOVE = 2.8f;

    /** Fingers this far apart (about 6 cm on a tablet) hardly open any further to zoom: the wider they
     *  were at the start of the gesture, the less it counts that they open. */
    static final float WIDE_PX = 560f;

    /** Change.ANY: something else has to be ahead by this much since the gesture began, or it would go to
     *  and fro where two are even. */
    static final float SURE = 1.1f;

    /** Change.ANY, one thing and then the next: each is this many times the others in its part of the gesture. */
    static final float ONLY = 3.5f;

    /** And the next one has gone on for so long that it is not just how the first one ends: fingers curl a
     *  little at the end of a pinch, and the hand drifts. X screen pixels, and degrees for a turn. */
    static final float NEXT_ZOOM_PX = 70f, NEXT_MOVE_PX = 230f, NEXT_TURN_PX = 45f, NEXT_DEGREES = 25f;

    /** What the fingers did this far they meant to do, and it stays; less was a wrong start and is taken back. */
    static final float MEANT_PX = 130f, MEANT_DEGREES = 10f;

    /** A turn or SAI's hand that starts late makes up for it in this time, and one that is taken back goes
     *  back in this time, ms: at once, the canvas would jump. */
    static final long CATCH_MS = 150, BACK_MS = 100;

    /** A drag waits this long for notches still on their way through our DLL, ms: SAI must have them first. */
    static final long NOTCH_MS = 50;

    /** A turn waits this long at most to hear where SAI's canvas is, ms (Sink.askView). */
    static final long VIEW_MS = 150;

    /** One SAI zoom step per this change of the finger spread. */
    public static final double SPREAD_PER_STEP = 1.18;

    /** The same in percent at this zoom speed, as shown under Gestures: 18 at 1. */
    public static int percentPerStep(TwoFingerWays.Speed speed) {
        return (int) Math.round((Math.pow(SPREAD_PER_STEP, 1 / speed.factor) - 1) * 100);
    }

    /** How far past the last step the spread must go for the next one, in
     *  steps (while moving; at the end half a step is enough). */
    public static final double ZOOM_HYSTERESIS = 0.6;

    /** No more steps than this in one pinch, either way. */
    public static final int MAX_ZOOM_STEPS = 16;

    /** The rotate drag's circle, at least (X screen pixels): a small one makes SAI's angle jumpy. */
    static final float MIN_ROTATE_RADIUS = 150f;

    /** Our DLL presses an arrow key for every 70 of a notch's 120 (PAN_UNIT_DEFAULT in
     *  wintab32.c). Move.FINE sends just that. THE TRAP: less, and slow fingers move
     *  nothing, as the DLL forgets what is left over after 250 ms. */
    public static final int KEY_UNITS = 70;

    /** Move.FINE and KEYS: finger travel per press of an arrow key, as far as in notches. */
    public static final float SCROLL_PX_PER_KEY = SCROLL_PX_PER_CLICK * KEY_UNITS / PenWire.NOTCH;

    /** Move.HOPS: SAI's hand moves on after this much travel, X screen pixels. */
    public static final float HOP_PX = 60f;

    /** Turn.CLEAR: a turn has to be this many times the pinch or the move in it, as up to
     *  0.7.8: TURN_COUNTS and TURN_TO_MOVE are not for this one. */
    public static final float CLEAR_TURN = 2f;

    /** Turn.STEPS_...: how far past the last angle the fingers must turn for the
     *  next one, in steps, so fingers at rest do not turn the canvas to and fro. */
    public static final double TURN_HYSTERESIS = 0.6;

    /** Change.TO_ZOOM: a move becomes a zoom once the spread has changed by this much
     *  since the gesture began, X screen pixels, and by more than the fingers have
     *  travelled. Twice DECIDE_PX: fingers drift apart a little while they move. */
    static final float CHANGE_PX = 60f;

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
        /** Move the canvas by this much in one line, as our DLL counts (PenWire.scrollLine). */
        default void shift(int dx, int dy) {}
        /** Zoom steps are on their way to SAI, or it has not drawn them yet (ZoomPacer.busy). */
        default boolean zooming() {
            return false;
        }
        /** Where is SAI's canvas at this point? The answer comes to view(). False: nobody to ask. */
        default boolean askView(int x, int y) {
            return false;
        }
    }

    /** Told how each gesture goes, for the pinch log (PinchLog). */
    public interface Watch {
        void begun();
        /** "zoom", "scroll", "pan" (a scroll with SAI's hand) or "rotate", and what decided it: X screen
         *  pixels of spread change, midpoint travel and fingertip arc */
        void decided(String mode, float spread, float travel, float arc);
        /** It is something else from here on, decided() says what. takenBack: what it had done until now is undone. */
        default void changed(boolean takenBack) {}
        /** The fingers are done; cancelled: taken back as a palm. */
        void ended(boolean cancelled);
    }

    enum Mode { NONE, ZOOM, SCROLL, ROTATE }

    /** The two fingers at one moment. */
    private static final class Place {
        /** the point between them, and how far apart they are, X screen pixels */
        float x, y, spread;
        /** how far the line between them has turned since they came down */
        double turned;

        void set(Place p) {
            x = p.x;
            y = p.y;
            spread = p.spread;
            turned = p.turned;
        }

        float apart(Place from) {
            return Math.abs(spread - from.spread);
        }

        float along(Place from) {
            return (float) Math.hypot(x - from.x, y - from.y);
        }

        /** how far a fingertip moved along the circle around the point between them */
        float around(Place from) {
            return (float) Math.abs(turned - from.turned) * Math.max(from.spread, MIN_SPREAD) / 2f;
        }
    }

    /** What the fingers did between two moments, and which of the three they did most. */
    static final class Shares {
        /** how far they went that way, X screen pixels; 0 for one that is switched off: it decides nothing */
        float zoom, move, turn;
        /** the one that is ahead, and how many times the nearer of the other two it counts for */
        Mode most = Mode.NONE;
        float lead;

        /** whole: all of the gesture so far (WIDE_PX) */
        Shares of(TwoFingerWays ways, Place from, Place to, boolean whole) {
            boolean wide = whole && to.spread > from.spread && from.spread > WIDE_PX;
            return of(ways, to.apart(from), to.along(from), to.around(from), wide ? WIDE_PX / from.spread : 1);
        }

        /**
         * spread, travel, arc: how far they went apart, together and (one fingertip) around each
         * other, X screen pixels. zoomCounts: what the spread counts for.
         *
         * Each way's percentage (Gestures, "How easily each one starts") makes it count for more or
         * less against the others. When something is decided depends on how far the fingers went, not
         * on the percentages, or a high one would start by itself as the fingers land.
         */
        Shares of(TwoFingerWays ways, float spread, float travel, float arc, float zoomCounts) {
            boolean clear = ways.turn == TwoFingerWays.Turn.CLEAR;
            zoom = ways.zoom == TwoFingerWays.Zoom.OFF ? 0 : spread;
            move = ways.move == TwoFingerWays.Move.OFF ? 0 : travel;
            turn = ways.turn == TwoFingerWays.Turn.OFF ? 0 : clear ? arc / CLEAR_TURN : arc;
            float z = zoom * zoomCounts * ways.zoomEase, m = move * ways.moveEase, t = turn * ways.turnEase;
            float mz = m * MOVE_COUNTS, tz = clear ? t : t * TURN_COUNTS, tm = clear ? t / MOVE_COUNTS : t * TURN_TO_MOVE;
            float zooms = Math.min(times(z, tz), times(z, mz)), moves = Math.min(times(mz, z), times(m, tm)),
                turns = Math.min(times(tz, z), times(tm, m));
            lead = Math.max(turns, Math.max(moves, zooms));
            most = lead == turns ? Mode.ROTATE : lead == moves ? Mode.SCROLL : Mode.ZOOM;
            return this;
        }

        float px(Mode mode) {
            return mode == Mode.ZOOM ? zoom : mode == Mode.SCROLL ? move : turn;
        }

        private static float times(float a, float b) {
            return a == 0 ? 0 : b == 0 ? Float.MAX_VALUE : a / b;
        }
    }

    /** One axis of the moves sent through our DLL, and what it makes of them: a press of an arrow key for
     *  every KEY_UNITS, and what is left over counts for the next one if that comes within KEEP_MS. */
    private static final class Keys {
        private static final long KEEP_MS = 250;
        private int pressed, left;
        private long at;

        void sent(int units, long now) {
            if (now - at > KEEP_MS) left = 0;
            at = now;
            left += units;
            pressed += left / KEY_UNITS;
            left %= KEY_UNITS;
        }

        /** What makes it press as often the other way. */
        int back() {
            return pressed == 0 ? 0 : -(pressed * KEY_UNITS + left);
        }

        void clear() {
            pressed = left = 0;
        }
    }

    private final Sink sink;
    /** Feel.AS_0_7_8: it does it all */
    private final TwoFingerGesture078 before;
    private Watch watch;
    private java.util.function.LongSupplier clock = () -> System.nanoTime() / 1_000_000;
    private java.util.function.Supplier<TwoFingerWays> chosen = () -> TwoFingerWays.STANDARD;
    /* how this gesture goes */
    private TwoFingerWays ways = TwoFingerWays.STANDARD;

    private boolean active;
    /* the fingers have lifted, and SAI has to finish something before it gets the rest */
    private boolean finishing;
    private Mode mode = Mode.NONE;
    /* the fingers now, and when what the gesture is began */
    private final Place here = new Place(), start = new Place();
    /* and the last of the places they were in since then, PAST_PX apart */
    private final Place[] past = new Place[256];
    private static final float PAST_PX = 3f;
    private int pasts;
    private final Shares whole = new Shares(), part = new Shares();
    private double lastAngle;
    /* gone far enough to be one of the three, though perhaps not clear yet which */
    private boolean underWay;
    /* it has done something in SAI, or will when the fingers lift */
    private boolean settled;
    /* it has been something else before */
    private boolean changed;

    private float aimX, aimY;
    private boolean cursorPlaced;
    private int zoomSent;
    /* a zoom that took over: its first step went alone, and the others are due */
    private boolean stepsDue;
    /* moved by steps: how many, right and down positive */
    private int stepsX, stepsY;
    private final Keys keysX = new Keys(), keysY = new Keys();
    private long notchAt = -KEEP_LONG;
    private static final long KEEP_LONG = 1_000_000;

    /* a drag is held: SAI's rotation or its hand. `returning`: it goes back to where it began */
    private boolean rotating, panning, returning;
    /* one was held in this gesture: what goes to SAI after it must not overtake its end */
    private boolean dragged;
    private int lastX, lastY;
    private long dragAt, backAt, waitsSince = -1;
    /* the turn: the circle the cursor goes around, where on it it began, and how far it is; the hand: where it went down */
    private double centreX, centreY, radius, beganAt, shown;
    private float handX, handY;
    /* what the fingers had done before the drag began: made up for within CATCH_MS */
    private double owedTurn, owedX, owedY, backFrom, backX, backY;
    private double turnZero, turnedSteps;

    /* where SAI's canvas is on the X screen, as last heard */
    private int viewX, viewY, viewWidth, viewHeight;
    private boolean asked;
    private long askedAt;

    public TwoFingerGesture(Sink sink) {
        this.sink = sink;
        before = new TwoFingerGesture078(sink);
        before.setWays(() -> ways);
        for (int i = 0; i < past.length; i++) past[i] = new Place();
    }

    public void setWatch(Watch watch) {
        this.watch = watch;
        before.setWatch(watch);
    }

    /** Asked as each gesture begins: how it zooms, moves and turns. */
    public void setWays(java.util.function.Supplier<TwoFingerWays> chosen) {
        this.chosen = chosen;
    }

    /** Milliseconds that only go on, for the tests. */
    void setClock(java.util.function.LongSupplier clock) {
        this.clock = clock;
    }

    /** How the gesture going on (or the last one) goes. */
    public TwoFingerWays ways() {
        return ways;
    }

    /** How its zoom goes to SAI. After a turn or SAI's hand in the same gesture as a mouse's wheel, which
     *  waits in line behind the end of that drag. THE TRAP: a line to our DLL overtakes it, and SAI
     *  takes no zoom while a drag is held (seen with SAI under Wine on a Mac, 2026-12-31). */
    public TwoFingerWays.Zoom zoomBy() {
        return dragged && !before.isActive() ? TwoFingerWays.Zoom.WHEEL : ways.zoom;
    }

    public boolean isActive() {
        return active || before.isActive();
    }

    /** The fingers have lifted, and SAI still gets the rest (tick). */
    public boolean isFinishing() {
        return finishing;
    }

    /** Two fingers are in the middle of a zoom, a move or a turn, known or not yet clear which. */
    public boolean isUnderWay() {
        return active && !finishing && underWay || before.isDecided();
    }

    /**
     * Where SAI's canvas is on the X screen, the inside of its window: SAI turns it around the
     * middle of that. answer: to Sink.askView, for this gesture; width 0: no canvas there, so the
     * one last heard of stays.
     */
    public void view(int left, int top, int width, int height, boolean answer) {
        if (width > 0 && height > 0) {
            viewX = left;
            viewY = top;
            viewWidth = width;
            viewHeight = height;
        }
        if (answer) asked = false;
    }

    /** Both fingers' current X screen points. */
    public void move(float x1, float y1, float x2, float y2) {
        if (finishing) finish();
        if (!active) {
            if (!before.isActive()) ways = chosen.get();
            if (ways.feel == TwoFingerWays.Feel.AS_0_7_8) {
                before.move(x1, y1, x2, y2);
                return;
            }
        }
        here.x = (x1 + x2) / 2f;
        here.y = (y1 + y2) / 2f;
        here.spread = (float) Math.hypot(x2 - x1, y2 - y1);
        double angle = Math.atan2(y2 - y1, x2 - x1);
        if (!active) {
            active = true;
            mode = Mode.NONE;
            underWay = settled = changed = dragged = false;
            here.turned = 0;
            lastAngle = angle;
            start.set(here);
            pasts = 0;
            remember();
            asked = sink.askView(Math.round(here.x), Math.round(here.y));
            askedAt = clock.getAsLong();
            if (watch != null) watch.begun();
            return;
        }
        double dA = angle - lastAngle;
        /* the line between the fingers has no direction: Android may hand the
         * two fingers over in swapped order, which flips the angle by 180 deg
         * (THE TRAP of the first try: +12/-12 steps per event, and every
         * scroll and pinch was taken for a turn). Wrap into +-90 deg. */
        while (dA > Math.PI / 2) dA -= Math.PI;
        while (dA < -Math.PI / 2) dA += Math.PI;
        here.turned += dA;
        lastAngle = angle;
        remember();

        /* as long as nothing has come of it, it costs nothing to think again */
        if (!settled) look(false);
        else if (ways.change == TwoFingerWays.Change.ANY) lookAgain();
        else if (ways.change == TwoFingerWays.Change.TO_ZOOM && mode == Mode.SCROLL && ways.zoom != TwoFingerWays.Zoom.OFF
            && here.apart(start) >= CHANGE_PX && here.apart(start) > here.along(start)) change(Mode.ZOOM, start);
        follow();
    }

    private void remember() {
        if (pasts > 0) {
            Place last = past[(pasts - 1) % past.length];
            if (here.apart(last) + here.along(last) + here.around(last) < PAST_PX) return;
        }
        past[pasts++ % past.length].set(here);
    }

    /**
     * What the fingers are doing, from what they did since the gesture began;
     * NONE: too early to say, or not clear yet.
     * last: they lift now, so what is ahead is taken, clearly or not.
     */
    static Mode decide(Shares s, TwoFingerWays ways, boolean last) {
        float gone = Math.max(s.turn, Math.max(s.zoom, s.move)), wait = ways.wait / 100f;
        if (gone < DECIDE_PX * wait || !last && s.lead < CLEARLY && gone < LATEST_PX * wait) return Mode.NONE;
        return s.most;
    }

    /** Is it known by now what this gesture is? What it was taken for so far stays, unless
     *  something else is clearly ahead by now. */
    private void look(boolean last) {
        if (Math.max(here.around(start), Math.max(here.apart(start), here.along(start))) >= DECIDE_PX) underWay = true;
        Mode now = decide(whole.of(ways, start, here, true), ways, last);
        if (now != Mode.NONE && now != mode) begin(now, start.x, start.y);
    }

    /** Change.ANY: SAI has been told already. Was that wrong, or are the fingers doing something else by now? */
    private void lookAgain() {
        float wait = ways.wait / 100f;
        /* all of it: something else is ahead of what it was taken for */
        Shares all = whole.of(ways, start, here, !changed);
        if (all.most != mode && all.px(all.most) >= DECIDE_PX * wait && all.lead >= SURE) {
            change(all.most, whereItBegan(all.most, wait));
            return;
        }
        /* lately: back to where they began to do something else, and next to nothing but that */
        Place since = null;
        Mode next = Mode.NONE;
        for (int i = pasts - 1; i >= 0 && i >= pasts - past.length; i--) {
            Place p = past[i % past.length];
            if (since == null && here.apart(p) < NEXT_ZOOM_PX * wait && here.along(p) < NEXT_MOVE_PX * wait
                && here.around(p) < NEXT_TURN_PX * wait) continue;
            Shares s = part.of(ways, p, here, false);
            if (s.most == mode || since != null && s.most != next || s.lead < ONLY) {
                if (since != null) break;
            }
            else if (since != null || isEnough(s, p, wait)) {
                since = p;
                next = s.most;
            }
        }
        if (since != null) change(next, isMeant(part.of(ways, start, since, !changed), since, wait) ? since : null);
    }

    /** They have done that much of the next thing since then. */
    private boolean isEnough(Shares s, Place since, float wait) {
        switch (s.most) {
            case ZOOM: return s.zoom >= NEXT_ZOOM_PX * wait;
            case SCROLL: return s.move >= NEXT_MOVE_PX * wait;
            default: return s.turn >= NEXT_TURN_PX * wait && Math.abs(here.turned - since.turned) >= Math.toRadians(NEXT_DEGREES);
        }
    }

    /** They meant what it was taken for, up to there (MEANT_PX). */
    private boolean isMeant(Shares s, Place until, float wait) {
        return mode == Mode.ROTATE ? Math.abs(until.turned - start.turned) >= Math.toRadians(MEANT_DEGREES)
            : s.px(mode) >= MEANT_PX * wait;
    }

    /** `next` is ahead in all of it. Where it began, if they first did what it was taken for, and meant it;
     *  null: it was `next` from the start. */
    private Place whereItBegan(Mode next, float wait) {
        Place best = null;
        float most = 0;
        for (int i = pasts - 1; i >= 0 && i >= pasts - past.length; i--) {
            Place p = past[i % past.length];
            Shares s = part.of(ways, start, p, !changed);
            float px = s.px(mode);
            if (s.most != mode || s.lead < ONLY || px <= most || !isMeant(s, p, wait)) continue;
            s = part.of(ways, p, here, false);
            if (s.most != next || s.lead < ONLY) continue;
            most = px;
            best = p;
        }
        return best;
    }

    /** From here on it is `to`, since then. null: what it was until now never happened, and the
     *  fingers did `to` all along. Else that stays as it is, and `to` goes on from there. */
    private void change(Mode to, Place since) {
        if (watch != null) watch.changed(since == null);
        if (since == null) takeBack();
        else {
            /* as the fingers are now, not as they were then: `since` reaches back into the end of the first */
            giveAll();
            letGo();
            if (since != start) start.set(since);
        }
        pasts = 0;
        remember();
        changed = true;
        begin(to, here.x, here.y);
    }

    /** It is `now`, for what the fingers have done since `start`; a zoom goes to this point. */
    private void begin(Mode now, float x, float y) {
        mode = now;
        aimX = x;
        aimY = y;
        cursorPlaced = stepsDue = false;
        zoomSent = stepsX = stepsY = 0;
        keysX.clear();
        keysY.clear();
        /* Turn.CLEAR: a long way for the canvas to jump at once, so it turns from here on */
        turnZero = ways.turn == TwoFingerWays.Turn.CLEAR ? here.turned : start.turned;
        turnedSteps = 0;
        waitsSince = -1;
        if (watch != null)
            watch.decided(byHand() ? "pan" : mode.name().toLowerCase(java.util.Locale.ROOT), here.apart(start), here.along(start), here.around(start));
    }

    /** It moves the canvas with SAI's hand. */
    private boolean byHand() {
        return mode == Mode.SCROLL && ways.move.byHand();
    }

    /** What the fingers have done goes to SAI, as far as it is due. */
    private void follow() {
        if (mode == Mode.NONE) return;
        /* no pause for the timelapse while two fingers move the canvas: a slow
         * gesture gives SAI a step only now and then (2026-12-23) */
        TimelapseRecorder.given();
        if (returning && !comeBack(false)) return;
        if (mode == Mode.ZOOM) {
            double diff = stepsShown() - zoomSent;
            if (Math.abs(diff) < ZOOM_HYSTERESIS) return;
            settled = true;
            /* Zoom.LIFT: all of it in end() */
            if (ways.zoom == TwoFingerWays.Zoom.LIFT) return;
            int steps = (int) Math.round(diff);
            /* after a change several may be due: the first alone, and the others when SAI has drawn it (ZoomPacer) */
            stepsDue = changed && zoomSent == 0 && Math.abs(steps) > 1;
            sendZoom(stepsDue ? Integer.signum(steps) : steps);
        }
        else if (mode == Mode.ROTATE) {
            settled = true;
            if (!rotating && !beginTurn()) return;
            if (ways.turn != TwoFingerWays.Turn.LIFT) turnTo(turnGoal() - owedTurn * catching());
        }
        else if (byHand()) {
            settled = true;
            if (!panning && !beginHand()) return;
            if (ways.move == TwoFingerWays.Move.LIFT) return;
            double left = catching();
            handTo(handGoal(handX, here.x) - owedX * left, handGoal(handY, here.y) - owedY * left,
                ways.move == TwoFingerWays.Move.HOPS ? HOP_PX : 0);
        }
        else {
            scroll();
            if (cursorPlaced) settled = true;   /* a notch of it went */
        }
    }

    /** Every 20 ms or so while a gesture goes on: what does not wait for the fingers to move. True: call again. */
    public boolean tick() {
        if (!active) return false;
        if (finishing) endNow(false);
        else if (returning || stepsDue || waitsSince >= 0 || (rotating || panning) && clock.getAsLong() - dragAt <= CATCH_MS + 40) follow();
        return active;
    }

    /** The gesture is over (a finger went up, or a third came down): the
     *  steps the fingers still owe SAI go out now, and what a way that does
     *  not follow every move has kept back. Not clear until now what it was:
     *  then it is what was ahead. What SAI is not ready for yet follows in tick(). */
    public void end() {
        if (before.isActive()) before.end();
        if (!active || finishing) return;
        if (mode == Mode.NONE) look(true);
        endNow(false);
    }

    /** The pen or another finger is there: what still waits for SAI is dropped, and nothing stays held. */
    public void finish() {
        end();
        if (finishing) endNow(true);
    }

    private void endNow(boolean drop) {
        boolean all = false, failed = true;
        try {
            all = giveAll();
            failed = false;
        }
        finally {
            if (all || drop || failed) letGo();
        }
        if (all || drop) over(false);
        else finishing = true;
    }

    /** The gesture is taken back (Android says a palm, PalmFilter): a
     *  drag lets go, but no zoom steps it still owed go out. */
    public void cancel() {
        before.cancel();
        if (returning) comeBack(true);
        else letGo();
        if (active) over(true);
    }

    private void over(boolean cancelled) {
        if (watch != null) watch.ended(cancelled);
        active = finishing = false;
        mode = Mode.NONE;
    }

    /** No button or key of ours stays down. The flags go first: an error in
     *  the sink must not make the next end() let go a second time. */
    private void letGo() {
        boolean r = rotating, p = panning;
        rotating = panning = returning = false;
        if (r || p) dragged = true;
        if (r) sink.rotateEnd();
        if (p) sink.panEnd();
    }

    /** All the fingers still owe SAI. False: it cannot have it yet. */
    private boolean giveAll() {
        if (mode == Mode.NONE) return true;
        TimelapseRecorder.given();
        if (returning) comeBack(true);
        if (mode == Mode.ZOOM) sendZoom((int) Math.round(stepsShown() - zoomSent));
        else if (mode == Mode.ROTATE) {
            if (!rotating && (Math.abs(turnGoal()) < 1e-6 || !beginTurn())) return Math.abs(turnGoal()) < 1e-6;
            turnTo(turnGoal());
        }
        else if (byHand()) {
            if (!panning && !beginHand()) return false;
            handTo(handGoal(handX, here.x), handGoal(handY, here.y), 0);
        }
        else if (mode == Mode.SCROLL) scroll();
        return true;
    }

    /** It was a wrong start: SAI's canvas goes back to where it was. */
    private void takeBack() {
        if (mode == Mode.ZOOM) {
            if (zoomSent != 0) sink.zoom(-zoomSent);
        }
        else if (rotating || panning) {
            returning = true;
            backAt = clock.getAsLong();
            backFrom = shown;
            backX = lastX;
            backY = lastY;
        }
        else if (mode == Mode.SCROLL) {
            if (dragged || ways.move == TwoFingerWays.Move.KEYS) {
                for (int i = 0; i < Math.abs(stepsY); i++) sink.arrow(stepsY > 0 ? WHEEL_DOWN : WHEEL_UP);
                for (int i = 0; i < Math.abs(stepsX); i++) sink.arrow(stepsX > 0 ? WHEEL_RIGHT : WHEEL_LEFT);
            }
            else if (keysX.back() != 0 || keysY.back() != 0) {
                sink.shift(keysX.back(), keysY.back());
                notchAt = clock.getAsLong();
            }
        }
    }

    /** The turn or the hand on its way back, and let go when it is there. True: it is. */
    private boolean comeBack(boolean atOnce) {
        double left = atOnce ? 0 : 1 - (clock.getAsLong() - backAt) / (double) BACK_MS;
        if (rotating) turnTo(backFrom * Math.max(0, left));
        if (panning) handTo(handX + (backX - handX) * Math.max(0, left), handY + (backY - handY) * Math.max(0, left), 0);
        if (left > 0) return false;
        letGo();
        return true;
    }

    /** What the fingers had done before the drag began and SAI has not caught up with yet, 1 to 0. */
    private double catching() {
        return Math.max(0, 1 - (clock.getAsLong() - dragAt) / (double) CATCH_MS);
    }

    /** May a drag begin? Not before SAI has done what it was told before (see zoomBy). */
    private boolean mayDrag() {
        long now = clock.getAsLong();
        if (waitsSince < 0) waitsSince = now;
        if (now - waitsSince < ZoomPacer.MAX_WAIT_MS && sink.zooming() || now - notchAt < NOTCH_MS) return false;
        waitsSince = -1;
        dragAt = now;
        return true;
    }

    /**
     * SAI's rotation takes hold of the canvas: Alt+Space and the left button go down. False: not yet.
     *
     * SAI turns the canvas around the middle of its window, by as much as the cursor goes around
     * that middle (seen with SAI under Wine on a Mac, 2026-12-31). So the cursor goes on a circle
     * around it. THE TRAP up to 0.7.9-pretest1: a circle around the fingers. With the fingers away
     * from the middle the canvas turned too little, or the other way.
     */
    private boolean beginTurn() {
        if (asked && clock.getAsLong() - askedAt < VIEW_MS) {
            if (waitsSince < 0) waitsSince = clock.getAsLong();
            return false;
        }
        if (!mayDrag()) return false;
        beganAt = lastAngle - (here.turned - start.turned) + Math.PI;
        if (viewWidth > 0) {
            /* down under the fingers, or as near as the circle allows: there the canvas is not covered */
            float small = Math.min(viewWidth, viewHeight);
            centreX = viewX + viewWidth / 2.0;
            centreY = viewY + viewHeight / 2.0;
            double dx = here.x - centreX, dy = here.y - centreY, away = Math.hypot(dx, dy);
            if (away > 1) beganAt = Math.atan2(dy, dx);
            radius = Math.min(0.45 * small, Math.max(Math.min(MIN_ROTATE_RADIUS, 0.3 * small), away));
        }
        else {
            /* nobody has said where the canvas is */
            centreX = start.x;
            centreY = start.y;
            radius = Math.max(MIN_ROTATE_RADIUS, start.spread / 2f);
        }
        shown = 0;
        owedTurn = ways.turn.degrees == 0 ? turnGoal() : 0;
        lastX = (int) Math.round(centreX + radius * Math.cos(beganAt));
        lastY = (int) Math.round(centreY + radius * Math.sin(beganAt));
        rotating = true;
        sink.rotateBegin(lastX, lastY);
        return true;
    }

    /** The canvas is turned this far since the drag began. */
    private void turnTo(double angle) {
        shown = angle;
        int x = (int) Math.round(centreX + radius * Math.cos(beganAt + angle));
        int y = (int) Math.round(centreY + radius * Math.sin(beganAt + angle));
        if (x == lastX && y == lastY) return;
        sink.rotateDrag(x, y);
        lastX = x;
        lastY = y;
    }

    /** How far the canvas is to be turned now: as far as the fingers, or by whole steps. */
    private double turnGoal() {
        double t = here.turned - turnZero;
        if (ways.turn.degrees == 0) return t;
        double step = Math.toRadians(ways.turn.degrees);
        if (Math.abs(t - turnedSteps) >= TURN_HYSTERESIS * step) turnedSteps = Math.round(t / step) * step;
        return turnedSteps;
    }

    /** SAI's hand goes down where the fingers began, so the canvas also makes
     *  up for the travel that decided the gesture. False: not yet. */
    private boolean beginHand() {
        if (!mayDrag()) return false;
        handX = start.x;
        handY = start.y;
        owedX = ways.move == TwoFingerWays.Move.HAND ? handGoal(handX, here.x) - handX : 0;
        owedY = ways.move == TwoFingerWays.Move.HAND ? handGoal(handY, here.y) - handY : 0;
        lastX = Math.round(handX);
        lastY = Math.round(handY);
        panning = true;
        sink.panBegin(lastX, lastY);
        return true;
    }

    /** The hand goes there, if that is at least `hop` away. */
    private void handTo(double toX, double toY, float hop) {
        int x = (int) Math.round(toX), y = (int) Math.round(toY);
        if (x == lastX && y == lastY || Math.hypot(x - lastX, y - lastY) < hop) return;
        sink.panDrag(x, y);
        lastX = x;
        lastY = y;
    }

    /** Where the hand is for fingers that went from `from` to `now`: with them, unless a speed is chosen. */
    private double handGoal(float from, float now) {
        return from + (now - from) * ways.moveSpeed.factor;
    }

    /** The spread since `start` in SAI steps, capped. */
    private double stepsShown() {
        double steps = Math.log(Math.max(MIN_SPREAD, here.spread) / Math.max(MIN_SPREAD, start.spread))
            / Math.log(SPREAD_PER_STEP) * ways.zoomSpeed.factor;
        return Math.max(-MAX_ZOOM_STEPS, Math.min(MAX_ZOOM_STEPS, steps));
    }

    private void sendZoom(int steps) {
        if (steps == 0) return;
        /* the DLL zooms at the cursor: where the pinch began */
        if (!cursorPlaced) {
            sink.moveCursor(Math.round(aimX), Math.round(aimY));
            cursorPlaced = true;
        }
        sink.zoom(steps);
        zoomSent += steps;
    }

    private void scroll() {
        boolean byKey = dragged || ways.move == TwoFingerWays.Move.FINE || ways.move == TwoFingerWays.Move.KEYS;
        float px = (byKey ? SCROLL_PX_PER_KEY : SCROLL_PX_PER_CLICK) / (float) ways.moveSpeed.factor;
        /* fingers down (+y) pull the canvas down: the view scrolls up; fingers right (+x) pull it
         * right: the view scrolls left */
        int dy = (int) ((here.y - start.y - stepsY * px) / px), dx = (int) ((here.x - start.x - stepsX * px) / px);
        if (dx == 0 && dy == 0) return;
        /* the wheel goes to the window under the cursor: between the fingers */
        if (!cursorPlaced) {
            sink.moveCursor(Math.round(here.x), Math.round(here.y));
            cursorPlaced = true;
        }
        stepsX += dx;
        stepsY += dy;
        for (int i = 0; i < Math.abs(dy); i++) step(dy > 0 ? WHEEL_UP : WHEEL_DOWN);
        for (int i = 0; i < Math.abs(dx); i++) step(dx > 0 ? WHEEL_LEFT : WHEEL_RIGHT);
    }

    private void step(int button) {
        /* after a drag as from a keyboard, which waits in line behind its end (zoomBy) */
        if (dragged || ways.move == TwoFingerWays.Move.KEYS) {
            sink.arrow(button);
            return;
        }
        boolean fine = ways.move == TwoFingerWays.Move.FINE;
        int[] units = fine ? keyMove(button) : notchMove(button);
        notchAt = clock.getAsLong();
        if (units[0] != 0) keysX.sent(units[0], notchAt);
        if (units[1] != 0) keysY.sent(units[1], notchAt);
        if (fine) sink.finer(button);
        else sink.wheel(button);
    }
}

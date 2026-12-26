package com.winlator.saipen;

/**
 * What the S Pen does to the Windows cursor and to our wintab32.dll.
 *
 * Official Winlator sends a pen down the finger path: the cursor moves by
 * the finger's delta like a laptop touchpad, and a held, moving pen never
 * holds a mouse button, so SAI cannot draw a stroke. Here the pen is a pen:
 *
 * - the cursor goes exactly under the tip (absolute), while touching AND
 *   while hovering;
 * - touching holds the left button until the pen lifts; with the S Pen's
 *   side button held at touch-down it holds the right button instead;
 * - every sample, including the ones Android batched into one event
 *   (the "historical" samples), goes to the DLL with its pressure, so a
 *   quick stroke is not cut down to the screen's frame rate;
 * - the Windows cursor, though, moves once per screen refresh, to the newest
 *   sample. Each cursor move travels Winlator's X server, Wine, wineserver and
 *   SAI's message loop, all but the first emulated, while SAI takes the
 *   stroke's points from the DLL anyway. On the Galaxy Tab S6 Lite (2026-11-18)
 *   a move per sample meant 25 to 30 thousand context switches a second while
 *   drawing, with five busy threads queueing for the two fast cores. Android
 *   hands over an event per refresh by itself; when the samples come one by one
 *   (FasterInk.POINTS), {@link #setCursorEvery} keeps the cursor to the same.
 *
 * No Android types here, so the JVM unit tests run it on the Mac.
 * TouchpadView wraps a MotionEvent in {@link Event} and calls in.
 */
public final class PenInput {
    /* MotionEvent action values (android.view.MotionEvent), copied so this
     * class needs no Android. */
    public static final int ACTION_DOWN = 0;
    public static final int ACTION_UP = 1;
    public static final int ACTION_MOVE = 2;
    public static final int ACTION_CANCEL = 3;
    public static final int ACTION_POINTER_DOWN = 5;
    public static final int ACTION_POINTER_UP = 6;
    public static final int ACTION_HOVER_MOVE = 7;
    public static final int ACTION_HOVER_ENTER = 9;
    public static final int ACTION_HOVER_EXIT = 10;

    /* MotionEvent tool types */
    public static final int TOOL_TYPE_FINGER = 1;
    public static final int TOOL_TYPE_STYLUS = 2;
    public static final int TOOL_TYPE_MOUSE = 3;
    public static final int TOOL_TYPE_ERASER = 4;

    /* X pointer buttons, as com.winlator.xserver.Pointer.Button numbers them */
    public static final int BUTTON_LEFT = 1;
    public static final int BUTTON_RIGHT = 3;

    /**
     * Test only, no switch in the app: ignore the pen's hover, so an S Pen
     * behaves like a pen that has none (issue #1, Ugee UT2). From the Mac,
     * before starting SAI:
     *     adb shell setprop debug.saipen.test_no_hover 1   (0 to turn off)
     */
    public static final String PROP_TEST_NO_HOVER = "debug.saipen.test_no_hover";

    /**
     * Speed test only, no switch in the app: while the pen touches, move the
     * Windows cursor at most once per this many ms (0, unset: once per event,
     * as always). Every sample still goes to the DLL, and the cursor still
     * goes under the tip at touch-down and lift. Fewer moves = less for
     * Wine and emulated SAI to handle while drawing; whether SAI draws the
     * same with them is what the test is for. Read when SAI starts:
     *     adb shell setprop debug.saipen.cursor_ms 33   (0 to turn off)
     */
    public static final String PROP_CURSOR_MS = "debug.saipen.cursor_ms";

    /** A number property for a speed test: def when unset or not a number, clamped to 0..max. */
    public static int intProperty(String name, int def, int max) {
        String v = systemProperty(name).trim();
        if (v.isEmpty()) return def;
        try {
            return Math.max(0, Math.min(max, Integer.parseInt(v)));
        }
        catch (NumberFormatException e) {
            return def;
        }
    }

    /** One pen pointer of one MotionEvent. pos 0..historySize()-1 are the
     *  batched samples, oldest first; pos == historySize() is the current one. */
    public interface Event {
        int historySize();
        float x(int pos);
        float y(int pos);
        float pressure(int pos);
        /** Which way the pen points and how far it leans, in radians
         *  (AXIS_ORIENTATION, AXIS_TILT); 0 on pens without tilt. */
        default float orientation(int pos) { return 0f; }
        default float tilt(int pos) { return 0f; }
        /** event time in microseconds, monotonic clock */
        long timeUs(int pos);
        boolean sideButton();
        /** The pen's second side button, on pens that have two
         *  (BUTTON_STYLUS_SECONDARY; some send BUTTON_TERTIARY). */
        default boolean secondButton() { return false; }
        /** The pen's eraser end (TOOL_TYPE_ERASER), on pens that have one. */
        default boolean eraser() { return false; }
    }

    /**
     * What a touch does with the side button held or the eraser end, and
     * the side button pressed in the air (Gestures, set on SAI Pen's
     * screen). By default: the side button is a right click, the eraser end
     * draws, the button in the air does nothing.
     */
    public interface Buttons {
        /** At touch-down: BUTTON_LEFT (draw), BUTTON_RIGHT, or NO_BUTTON
         *  (the touch draws nothing: its action ran here). */
        int down(boolean sideButton, boolean eraser);
        /** The touch that down() started is over (a held key goes up). */
        void up();
        /** The side button went down while the pen hovers at (x, y). */
        void hoverButton(int x, int y);
        /** At touch-down, with the second side button too. By default the
         *  second button is not there: the touch is as without it, which is
         *  what every pen's second button did before it had its own rows. */
        default int down(boolean sideButton, boolean secondButton, boolean eraser) {
            return down(sideButton, eraser);
        }
        /** The first (second = false) or second side button went down while
         *  the pen hovers. By default only the first does anything. */
        default void hoverButton(int x, int y, boolean second) {
            if (!second) hoverButton(x, y);
        }
    }

    /** Buttons.down(): the touch holds no mouse button and draws nothing. */
    public static final int NO_BUTTON = -1;

    public static final Buttons DEFAULT_BUTTONS = new Buttons() {
        @Override public int down(boolean sideButton, boolean eraser) {
            return sideButton ? BUTTON_RIGHT : BUTTON_LEFT;
        }
        @Override public void up() {}
        @Override public void hoverButton(int x, int y) {}
    };

    public interface Sink {
        void movePointer(int x, int y);
        void pressButton(int button);
        void releaseButton(int button);
        /** p: 0 = hovering, 1..pmax touching; sx, sy: X screen point;
         *  azimuth: which way the pen leans (PenDirection) */
        void sample(int p, float sx, float sy, int azimuth, long evUs);
        void setInRange(boolean inRange);
    }

    /** Runs something later on the thread that calls onTouch/onHover
     *  (TouchpadView: postDelayed / removeCallbacks), for the stroke start
     *  wait. Without one, there is no wait. */
    public interface Scheduler {
        void schedule(Runnable r, long delayMs);
        void cancel(Runnable r);
    }

    /** View coordinates to X screen coordinates (XForm in Winlator). */
    public interface Transform {
        void apply(float vx, float vy, float[] out);
    }

    private final Sink sink;
    private final Transform transform;
    private final int pmax;
    private final int screenW, screenH;
    private final float[] pt = new float[2];
    private int heldButton = 0;          /* 0 = pen not touching, NO_BUTTON = touching, no button */
    private Buttons buttons = DEFAULT_BUTTONS;
    private boolean hoverSide = false;   /* the side button was down at the last hover */
    private boolean hoverSecond = false; /* and the second side button */
    private float lastX, lastY;
    private int lastAzimuth = 0;         /* PenDirection.azimuth of the last point */
    private boolean hoveredSinceLift = false;
    private boolean ignoreHover = false;
    private long cursorMinUs = 0;        /* PROP_CURSOR_MS; 0: a move per event */
    private long cursorAtUs = Long.MIN_VALUE / 2;
    private long cursorEveryUs = 0;      /* setCursorEvery; 0: a move per event */
    private long cursorDueUs = Long.MIN_VALUE / 2;
    private boolean cursorBehind = false;    /* the newest sample has not moved the cursor yet */
    private boolean cursorAsked = false;     /* catchUp is scheduled */
    private final Runnable catchUp = this::cursorCatchesUp;

    /* THE STROKE START WAIT (PenPressure.startWaitMs, Pen pressure > More).
     * While `starting`, the pen touches but the click has not gone out yet:
     * the touch-down and every point after it wait here, in order, and go
     * out together when the wait is over, the click first, exactly as they
     * would have without the wait, only later. See down(). */
    private Scheduler scheduler;
    private boolean starting = false;
    private boolean startSide, startSecond, startEraser;
    private float startX, startY, startPressure;
    private int startAzimuth;
    private long startUs;
    private static final int START_CAP = 512;   /* points kept; later ones replace the newest */
    private final float[] waitX = new float[START_CAP], waitY = new float[START_CAP], waitP = new float[START_CAP];
    private final long[] waitUs = new long[START_CAP];
    private final int[] waitAzimuth = new int[START_CAP];
    private int waitN = 0;
    private boolean startLifted = false;
    private long startLiftUs;
    private final Runnable startNow = this::finishStart;

    public PenInput(Sink sink, Transform transform, int pmax, int screenW, int screenH) {
        this.sink = sink;
        this.transform = transform;
        this.pmax = pmax;
        this.screenW = screenW;
        this.screenH = screenH;
        setCursorInterval(intProperty(PROP_CURSOR_MS, 0, 1000));
    }

    /** PROP_CURSOR_MS: while touching, at most one cursor move per ms (0: one per event). */
    public void setCursorInterval(int ms) {
        cursorMinUs = ms * 1000L;
    }

    /**
     * While touching, move the cursor once per this many microseconds, a screen
     * refresh, also when the samples come one by one (0: once per event). Of the
     * samples in between only the DLL gets to know; when none follows, the last
     * one still moves the cursor, a refresh later.
     */
    public void setCursorEvery(long us) {
        cursorEveryUs = Math.max(0, us);
        cursorDueUs = Long.MIN_VALUE / 2;
    }

    /** An Android system property, "" when unset or unreadable. Reflection,
     *  so this class still needs no Android to compile in the JVM tests. */
    public static String systemProperty(String name) {
        try {
            Object v = Class.forName("android.os.SystemProperties")
                .getMethod("get", String.class).invoke(null, name);
            return v == null ? "" : v.toString();
        }
        catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    public static boolean isPenTool(int toolType) {
        return toolType == TOOL_TYPE_STYLUS || toolType == TOOL_TYPE_ERASER;
    }

    /* MotionEvent.getButtonState() bits (android.view.MotionEvent), copied
     * so the button decisions below run in the JVM tests too */
    public static final int MOTION_BUTTON_SECONDARY = 2;
    public static final int MOTION_BUTTON_TERTIARY = 4;
    public static final int MOTION_BUTTON_STYLUS_PRIMARY = 32;
    public static final int MOTION_BUTTON_STYLUS_SECONDARY = 64;

    /**
     * The pen's other end, on pens that have an eraser end: the Gestures row
     * "the eraser end" (Gestures.Input.PEN_ERASER) acts on it.
     *
     * THE TRAP: this is decided here, not in TouchpadView's MotionEvent
     * wrapper alone. That wrapper is in the Winlator patch, which the JVM
     * tests cannot reach; until 2026-12-14 it never said "eraser", so the
     * eraser end always drew, whatever its Gestures row said, while every
     * test here passed with a made-up event that did.
     */
    public static boolean isEraserTool(int toolType) {
        return toolType == TOOL_TYPE_ERASER;
    }

    /** The pen's (first) side button in a MotionEvent's button state:
     *  Android's own name for it, or the right button some pens send. */
    public static boolean sideButtonIn(int buttonState) {
        return (buttonState & (MOTION_BUTTON_STYLUS_PRIMARY | MOTION_BUTTON_SECONDARY)) != 0;
    }

    /** The pen's second side button: Android's own name for it, or the
     *  middle button that some tablets' drivers send instead. */
    public static boolean secondButtonIn(int buttonState) {
        return (buttonState & (MOTION_BUTTON_STYLUS_SECONDARY | MOTION_BUTTON_TERTIARY)) != 0;
    }

    /** Testing only (PROP_TEST_NO_HOVER): drop every hover event. */
    public void setIgnoreHover(boolean ignoreHover) {
        this.ignoreHover = ignoreHover;
    }

    /** For the stroke start wait; null: no wait, whatever it is set to. */
    public void setScheduler(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    /** What the side button and the eraser end do (null: the defaults). */
    public void setButtons(Buttons buttons) {
        this.buttons = buttons == null ? DEFAULT_BUTTONS : buttons;
    }

    public boolean isTouching() {
        return heldButton != 0 || starting;
    }

    /**
     * The action as the PEN sees it, in an event that may also carry fingers
     * (a palm or the other hand on the glass).
     *
     * THE TRAP: Android reports a finger landing while the pen draws as
     * ACTION_POINTER_DOWN of the whole event. For the pen that is just
     * another move; taking it as a pen-down would press the button a second
     * time, and its pointer-up would end the stroke under the pen.
     */
    public static int penAction(int actionMasked, int actionIndex, int penIndex) {
        switch (actionMasked) {
            case ACTION_POINTER_DOWN:
                return actionIndex == penIndex ? ACTION_DOWN : ACTION_MOVE;
            case ACTION_POINTER_UP:
                return actionIndex == penIndex ? ACTION_UP : ACTION_MOVE;
            default:
                return actionMasked;
        }
    }

    /** A touch event of the pen (penAction() already applied). */
    public void onTouch(int action, Event e) {
        if (starting && waitDuringStart(action, e)) return;
        switch (action) {
            case ACTION_DOWN:
                /* a down with the button still held: the last stroke's lift
                 * never came (Android handed the touch to a palm, or it came
                 * while the view was disabled). That stroke ends where it
                 * was first: pressed on, SAI joined the two strokes with a
                 * straight line. */
                if (heldButton != 0) lift(e.timeUs(e.historySize()));
                down(e);
                break;
            case ACTION_MOVE:
                /* a move without a down (the down went elsewhere, e.g. it
                 * landed while the view was disabled): start the stroke here */
                if (heldButton == 0) {
                    down(e);
                    break;
                }
                for (int pos = 0; pos < e.historySize(); pos++) touchingAt(e, pos, false);
                touchingAt(e, e.historySize(), true);
                break;
            case ACTION_UP:
                if (heldButton == 0) break;
                for (int pos = 0; pos < e.historySize(); pos++) touchingAt(e, pos, false);
                place(e, e.historySize());
                lift(e.timeUs(e.historySize()));
                break;
            case ACTION_CANCEL:
                /* the system took the touch back (palm rejection): end the
                 * stroke where it was, never leave the button held */
                if (heldButton != 0) lift(e.timeUs(e.historySize()));
                break;
            default:
                break;
        }
    }

    /** After an error in the middle of a touch: the stroke ends where it
     *  was, nothing stays held, and what waited for its click is dropped. */
    public void letGo() {
        if (starting) {
            scheduler.cancel(startNow);
            starting = false;
            startLifted = false;
            waitN = 0;
        }
        if (heldButton != 0) lift(0);    /* 0: no event time */
    }

    /** A hover event of the pen (it is near the glass, not touching). */
    public void onHover(int action, Event e) {
        if (ignoreHover) return;
        if (heldButton != 0 || starting) return;
        switch (action) {
            case ACTION_HOVER_ENTER:
            case ACTION_HOVER_MOVE:
                hoveredSinceLift = true;
                for (int pos = 0; pos <= e.historySize(); pos++) {
                    if (pos == e.historySize()) place(e, pos);
                    else locate(e, pos);
                    send(0, e.timeUs(pos));
                }
                sink.setInRange(true);
                /* the side button pressed in the air: once per press */
                boolean side = e.sideButton();
                if (side && !hoverSide) buttons.hoverButton(clampX(), clampY(), false);
                hoverSide = side;
                boolean second = e.secondButton();
                if (second && !hoverSecond) buttons.hoverButton(clampX(), clampY(), true);
                hoverSecond = second;
                break;
            case ACTION_HOVER_EXIT:
                hoveredSinceLift = false;
                hoverSide = false;
                hoverSecond = false;
                sink.setInRange(false);
                break;
            default:
                break;
        }
    }

    private void down(Event e) {
        int pos = e.historySize();
        place(e, pos);
        cursorAtUs = e.timeUs(pos);
        /*
         * A pen with no hover (Ugee UT2, issue #1) touches with nothing sent
         * before. SAI starts the stroke on Wine's click and, with no recent
         * packet saying a pen is here, takes that click as a mouse: a dot at
         * full brush size. Our pen-down packets cannot say it in time: the
         * DLL holds them until SAI has taken the click (the HOLD in
         * wintab_core.h). A hover packet is not held, so one goes out first,
         * exactly what an S Pen sends just before it touches. A pen that did
         * hover sends nothing extra.
         *
         * THE STROKE START WAIT. On some tablets that is not enough: the
         * Huawei MatePad 12 X (LRT-W09) still starts every stroke with a dot
         * at full brush size, and we have none of them to find out why. So
         * the user can set a wait (Pen pressure > More, Off by default):
         * then EVERY touch-down, hover or not, sends that "a pen is here"
         * packet at once and holds the click back this long, so SAI and the
         * DLL have time to take it first. The points drawn meanwhile are not
         * lost: they wait in order and go out right after the click.
         */
        int wait = scheduler == null ? 0 : PenPressure.startWaitMs();
        if (wait > 0) {
            send(0, e.timeUs(pos));
            starting = true;
            startSide = e.sideButton();
            startSecond = e.secondButton();
            startEraser = e.eraser();
            startX = lastX;
            startY = lastY;
            startPressure = e.pressure(pos);
            startAzimuth = lastAzimuth;
            startUs = e.timeUs(pos);
            waitN = 0;
            startLifted = false;
            scheduler.schedule(startNow, wait);
            return;
        }
        if (!hoveredSinceLift) send(0, e.timeUs(pos));
        press(e.sideButton(), e.secondButton(), e.eraser(), e.pressure(pos), e.timeUs(pos));
    }

    /** The click of a touch-down at lastX/lastY, with its first sample. */
    private void press(boolean side, boolean second, boolean eraser, float pressure, long evUs) {
        /* a button still held when the pen lifts is no new press in the air */
        hoverSide = side;
        hoverSecond = second;
        heldButton = buttons.down(side, second, eraser);
        if (heldButton != BUTTON_RIGHT && heldButton != NO_BUTTON) heldButton = BUTTON_LEFT;
        /* the sample goes out BEFORE the button: on the Mac, too, our
         * pen-down datagram reaches the DLL before Wine's click does */
        send(pressureOf(pressure), evUs);
        if (heldButton != NO_BUTTON) sink.pressButton(heldButton);
    }

    /** A touch event while the click waits: true when it was taken care of
     *  here (kept for later, or the touch was taken back). */
    private boolean waitDuringStart(int action, Event e) {
        switch (action) {
            case ACTION_MOVE:
            case ACTION_UP:
                for (int pos = 0; pos <= e.historySize(); pos++) keep(e, pos);
                if (action == ACTION_UP) {
                    startLifted = true;
                    startLiftUs = e.timeUs(e.historySize());
                }
                return true;
            case ACTION_CANCEL:
                /* the system took the touch back (palm rejection) before
                 * the click: nothing was pressed, nothing to end */
                scheduler.cancel(startNow);
                starting = false;
                waitN = 0;
                send(0, e.timeUs(e.historySize()));
                return true;
            default:
                /* a new touch-down: the waiting one goes out first, then
                 * this one as usual */
                finishStart();
                return false;
        }
    }

    /** One point drawn while the click waits. The cursor stays at the
     *  touch-down point, where the click must land. */
    private void keep(Event e, int pos) {
        int i = waitN < START_CAP ? waitN++ : START_CAP - 1;
        transform.apply(e.x(pos), e.y(pos), pt);
        waitX[i] = pt[0];
        waitY[i] = pt[1];
        waitP[i] = e.pressure(pos);
        waitUs[i] = e.timeUs(pos);
        lean(e, pos);
        waitAzimuth[i] = lastAzimuth;
    }

    /** The wait is over: the click, then the points drawn meanwhile, then
     *  the lift if the pen already left the glass. */
    private void finishStart() {
        if (!starting) return;
        scheduler.cancel(startNow);
        starting = false;
        lastX = startX;
        lastY = startY;
        int newest = lastAzimuth;
        lastAzimuth = startAzimuth;
        press(startSide, startSecond, startEraser, startPressure, startUs);
        for (int i = 0; i < waitN; i++) {
            lastX = waitX[i];
            lastY = waitY[i];
            lastAzimuth = waitAzimuth[i];
            send(pressureOf(waitP[i]), waitUs[i]);
        }
        lastAzimuth = newest;
        if (waitN > 0) {
            sink.movePointer(clampX(), clampY());
            cursorAtUs = waitUs[waitN - 1];
        }
        waitN = 0;
        if (startLifted) {
            startLifted = false;
            lift(startLiftUs);
        }
    }

    /** moveCursor: only for the event's newest sample (see the class note) */
    private void touchingAt(Event e, int pos, boolean moveCursor) {
        long t = e.timeUs(pos);
        if (moveCursor && cursorDue(t)) {
            place(e, pos);
            cursorAtUs = t;
        }
        else {
            locate(e, pos);
            if (moveCursor && cursorEveryUs > 0) cursorLater();
        }
        send(pressureAt(e, pos), e.timeUs(pos));
    }

    /** May the cursor move with this sample? Counted from when a move was due,
     *  not from when it came: the pen's samples and the display's refreshes do
     *  not fit, and counted from the move it would fall behind the display. */
    private boolean cursorDue(long t) {
        if (cursorMinUs > 0 && t - cursorAtUs < cursorMinUs) return false;
        if (cursorEveryUs == 0) return true;
        if (t < cursorDueUs) return false;
        cursorDueUs = t - cursorDueUs >= cursorEveryUs ? t + cursorEveryUs : cursorDueUs + cursorEveryUs;
        return true;
    }

    /** The cursor stayed behind this sample: if none follows, it still gets there. */
    private void cursorLater() {
        cursorBehind = true;
        if (cursorAsked || scheduler == null) return;
        cursorAsked = true;
        scheduler.schedule(catchUp, cursorEveryUs / 1000 + 1);
    }

    private void cursorCatchesUp() {
        cursorAsked = false;
        if (cursorBehind && heldButton != 0) sink.movePointer(clampX(), clampY());
        cursorBehind = false;
    }

    private void lift(long evUs) {
        send(0, evUs);
        PenPressure.lifted();
        if (heldButton != NO_BUTTON) sink.releaseButton(heldButton);
        heldButton = 0;
        buttons.up();
        /* a pen with hover reports it again before the next touch */
        hoveredSinceLift = false;
    }

    /** With the side button held the touch is a right click, not a stroke
     *  (or nothing at all): report it as hovering so SAI does not ink. */
    private int pressureAt(Event e, int pos) {
        return pressureOf(e.pressure(pos));
    }

    private int pressureOf(float pressure) {
        if (heldButton != BUTTON_LEFT) return 0;
        return PenWire.pressureLevel(PenPressure.apply(pressure), true, pmax);
    }

    /** One sample at lastX/lastY, leaning lastAzimuth. */
    private void send(int p, long evUs) {
        sink.sample(p, lastX, lastY, PenDirection.isOn() ? lastAzimuth : 0, evUs);
    }

    /** Which way the pen leans at this point, into lastAzimuth. */
    private void lean(Event e, int pos) {
        lastAzimuth = PenDirection.azimuth(e.orientation(pos), e.tilt(pos), lastAzimuth);
    }

    /** The sample's X screen point into lastX/lastY and its lean, cursor untouched. */
    private void locate(Event e, int pos) {
        lean(e, pos);
        transform.apply(e.x(pos), e.y(pos), pt);
        lastX = pt[0];
        lastY = pt[1];
    }

    /** locate() and put the Windows cursor there. */
    private void place(Event e, int pos) {
        locate(e, pos);
        /* THE TRAP: Winlator's XServer.injectPointerMove() does not clamp,
         * and a pen over the letterbox bars maps outside the X screen. */
        cursorBehind = false;
        sink.movePointer(clampX(), clampY());
    }

    private int clampX() {
        return Math.max(0, Math.min((int) lastX, screenW - 1));
    }

    private int clampY() {
        return Math.max(0, Math.min((int) lastY, screenH - 1));
    }
}

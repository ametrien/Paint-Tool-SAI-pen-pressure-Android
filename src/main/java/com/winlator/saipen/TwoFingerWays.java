package com.winlator.saipen;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * How two fingers zoom, move and turn the canvas, each chosen under Gestures, Two
 * fingers (GesturesSettings).
 *
 * Why there is a choice: for some people the zoom is slow or does nothing, for others
 * it is quick, and the reason is not known (reports on 0.7.1 to 0.7.4; both of the
 * author's devices are fine, 2026-12-27). Whoever has the trouble can try the other
 * ways, and the pinch log and Report a problem say which one was in use.
 *
 * Every way reaches SAI from outside, as input: a line to our DLL as before, a mouse's
 * wheel, arrow keys, or a drag while SAI's hand or its rotation is held. Nothing of
 * SAI's is changed, and no way that would may be added.
 *
 * Asked once as each gesture begins (TwoFingerGesture): a change is in use at once, but
 * never in the middle of a gesture.
 *
 * No Android types: the JVM tests check what is read and saved.
 */
public final class TwoFingerWays {
    /** One choice of a row: how it is saved. */
    public interface Way {
        String id();
    }

    /** ZoomPacer: the next step waits for SAI. */
    private static final long FOR_SAI = ZoomPacer.FOR_SAI;
    /** STEADY: about eight steps a second. */
    public static final long STEADY_MS = 120;

    public enum Zoom implements Way {
        /** since 0.7.5: steps that go together are one message, the next goes when the DLL says SAI has drawn */
        NEW("new", true, true, FOR_SAI),
        /** the same message, but the next goes after a short quiet in all windows */
        MIXED("mixed", true, false, FOR_SAI),
        /** up to 0.7.4: a message for each step, the next after that quiet */
        OLD("old", false, false, FOR_SAI),
        /** every step the moment the fingers ask for it */
        AT_ONCE("at_once", true, false, 0),
        /** a step every STEADY_MS, whatever SAI does */
        STEADY("steady", true, false, STEADY_MS),
        /** a mouse's wheel, through Wine and not our DLL */
        WHEEL("wheel", false, false, FOR_SAI),
        /** all of it when the fingers lift: SAI draws its canvas once */
        LIFT("lift", true, true, FOR_SAI),
        OFF("off", false, false, FOR_SAI);

        private final String id;
        /** the steps of a line are one message (InkPage.wantZoom) */
        final boolean oneMessage;
        /** the DLL's count says when SAI has drawn (ZoomSignal.zoomed) */
        final boolean counted;
        /** for ZoomPacer.pace */
        public final long paceMs;

        Zoom(String id, boolean oneMessage, boolean counted, long paceMs) {
            this.id = id;
            this.oneMessage = oneMessage;
            this.counted = counted;
            this.paceMs = paceMs;
        }

        @Override
        public String id() {
            return id;
        }

        /** Through our DLL, or as input from Wine (TwoFingerSend)? */
        public boolean byLine() {
            return this != WHEEL;
        }
    }

    public enum Move implements Way {
        /** a notch for every 100 px: our DLL presses SAI's Scroll View keys */
        STEPS("steps"),
        /** the same, but a line for each press of a key: more, smaller steps */
        FINE("fine"),
        /** the arrow keys, as from a keyboard, not from our DLL */
        KEYS("keys"),
        /** SAI's hand, Space and a drag; from 0.7.3 to 0.7.5 a switch (Gestures.TWO_FINGER_DRAG_PREF) */
        HAND("hand"),
        /** SAI's hand, but only every TwoFingerGesture.HOP_PX: fewer pictures for SAI to draw */
        HOPS("hops"),
        /** SAI's hand, once, when the fingers lift */
        LIFT("lift"),
        OFF("off");

        private final String id;

        Move(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }

        /** Dragged with SAI's hand, or pressed in steps? */
        public boolean byHand() {
            return this == HAND || this == HOPS || this == LIFT;
        }
    }

    public enum Turn implements Way {
        /** SAI's rotation, Alt+Space and a drag, follows the fingers */
        FOLLOW("follow", 0),
        /** the same after a turn that is clearly one: a pinch that twists a little stays a pinch */
        CLEAR("clear", 0),
        STEPS_15("steps_15", 15),
        STEPS_45("steps_45", 45),
        STEPS_90("steps_90", 90),
        /** once, when the fingers lift */
        LIFT("lift", 0),
        OFF("off", 0);

        private final String id;
        /** turns by this much at a time; 0: as far as the fingers */
        public final int degrees;

        Turn(String id, int degrees) {
            this.id = id;
            this.degrees = degrees;
        }

        @Override
        public String id() {
            return id;
        }
    }

    /** Two fingers moving the canvas that spread clearly: a zoom from then on? */
    public enum Change implements Way {
        /** what a gesture began as, it stays */
        STAY("stay"),
        TO_ZOOM("to_zoom");

        private final String id;

        Change(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }
    }

    /** A hand resting on the glass while two fingers of the other one move (RestingHand). */
    public enum Hand implements Way {
        IGNORED("ignored"),
        /** up to 0.7.6: it counts as a finger, and with three nothing zooms or moves */
        COUNTS("counts");

        private final String id;

        Hand(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }
    }

    /** How short and how still a finger's touch must be to be a tap. */
    public enum Tap implements Way {
        /** as Winlator has it, in X screen pixels: about 1 mm */
        SHORT("short", 200, 10, 0),
        /** nearer to Android's own (400 ms, 8 dp). Not the standard: a hand's brief touch is a click more often */
        EASY("easy", 350, 10, 8);

        private final String id;
        public final int maxMs;
        private final float px, dp;

        Tap(String id, int maxMs, float px, float dp) {
            this.id = id;
            this.maxMs = maxMs;
            this.px = px;
            this.dp = dp;
        }

        /** It may travel less than this; pxPerDp: X screen pixels to Android's dp. */
        public float maxTravel(float pxPerDp) {
            return Math.max(px, dp * pxPerDp);
        }

        @Override
        public String id() {
            return id;
        }
    }

    public enum Speed implements Way {
        X05(0.5), X075(0.75), X1(1), X15(1.5), X2(2), X3(3);

        public final double factor;

        Speed(double factor) {
            this.factor = factor;
        }

        /** "0.5", "1", "1.5": saved like this, and shown with an x. */
        @Override
        public String id() {
            return factor == Math.rint(factor) ? String.valueOf((int) factor) : String.valueOf(factor);
        }
    }

    /* under Gestures.PREF_PREFIX: Cancel in the window over SAI covers them (SettingsUndo) */
    public static final String PREF_ZOOM = Gestures.PREF_PREFIX + "two_zoom";
    public static final String PREF_ZOOM_SPEED = Gestures.PREF_PREFIX + "two_zoom_speed";
    public static final String PREF_MOVE = Gestures.PREF_PREFIX + "two_move";
    public static final String PREF_MOVE_SPEED = Gestures.PREF_PREFIX + "two_move_speed";
    public static final String PREF_TURN = Gestures.PREF_PREFIX + "two_turn";

    public static final String PREF_CHANGE = Gestures.PREF_PREFIX + "two_change";
    public static final String PREF_HAND = Gestures.PREF_PREFIX + "touch_hand";
    public static final String PREF_TAP = Gestures.PREF_PREFIX + "touch_tap";

    /** The part "Resting hand and taps", with a "Back to standard" of its own. */
    public static final List<String> TOUCH_PREFS = Collections.unmodifiableList(Arrays.asList(PREF_HAND, PREF_TAP));

    /** The part "Two fingers", the old switch too: "Back to standard" removes these. */
    public static final List<String> PREFS = Collections.unmodifiableList(Arrays.asList(
        PREF_ZOOM, PREF_ZOOM_SPEED, PREF_MOVE, PREF_MOVE_SPEED, PREF_TURN, PREF_CHANGE, Gestures.TWO_FINGER_DRAG_PREF));

    /** Is this preference one of either part? */
    public static boolean covers(String key) {
        return PREFS.contains(key) || TOUCH_PREFS.contains(key);
    }

    /** What Pen does unless something else is chosen: as 0.7.5, but a resting hand is ignored. */
    public static final TwoFingerWays STANDARD =
        new TwoFingerWays(Zoom.NEW, Speed.X1, Move.STEPS, Speed.X1, Turn.FOLLOW);

    public final Zoom zoom;
    public final Speed zoomSpeed;
    public final Move move;
    public final Speed moveSpeed;
    public final Turn turn;
    public final Change change;
    public final Hand hand;
    public final Tap tap;

    public TwoFingerWays(Zoom zoom, Speed zoomSpeed, Move move, Speed moveSpeed, Turn turn) {
        this(zoom, zoomSpeed, move, moveSpeed, turn, Change.STAY, Hand.IGNORED, Tap.SHORT);
    }

    public TwoFingerWays(Zoom zoom, Speed zoomSpeed, Move move, Speed moveSpeed, Turn turn, Change change, Hand hand, Tap tap) {
        this.zoom = zoom;
        this.zoomSpeed = zoomSpeed;
        this.move = move;
        this.moveSpeed = moveSpeed;
        this.turn = turn;
        this.change = change;
        this.hand = hand;
        this.tap = tap;
    }

    /** From the preferences (getAll()); nothing or nonsense saved is the standard way. */
    public static TwoFingerWays read(Map<String, ?> saved) {
        if (saved == null) return STANDARD;
        /* who had the old switch on keeps SAI's hand, until something is chosen here */
        Move move = Boolean.TRUE.equals(saved.get(Gestures.TWO_FINGER_DRAG_PREF)) ? Move.HAND : STANDARD.move;
        return new TwoFingerWays(
            of(Zoom.values(), saved.get(PREF_ZOOM), STANDARD.zoom),
            of(Speed.values(), saved.get(PREF_ZOOM_SPEED), STANDARD.zoomSpeed),
            of(Move.values(), saved.get(PREF_MOVE), move),
            of(Speed.values(), saved.get(PREF_MOVE_SPEED), STANDARD.moveSpeed),
            of(Turn.values(), saved.get(PREF_TURN), STANDARD.turn),
            of(Change.values(), saved.get(PREF_CHANGE), STANDARD.change),
            of(Hand.values(), saved.get(PREF_HAND), STANDARD.hand),
            of(Tap.values(), saved.get(PREF_TAP), STANDARD.tap));
    }

    private static <W extends Way> W of(W[] all, Object id, W otherwise) {
        for (W w : all) if (w.id().equals(id)) return w;
        return otherwise;
    }

    /** The part "Two fingers". */
    public boolean isStandard() {
        return zoom == STANDARD.zoom && zoomSpeed == STANDARD.zoomSpeed && move == STANDARD.move
            && moveSpeed == STANDARD.moveSpeed && turn == STANDARD.turn && change == STANDARD.change;
    }

    /** The part "Resting hand and taps". */
    public boolean isTouchStandard() {
        return hand == STANDARD.hand && tap == STANDARD.tap;
    }

    /** For Report a problem and the pinch log. */
    public String zoomWords() {
        return words(zoom, STANDARD.zoom, zoomSpeed);
    }

    public String moveWords() {
        return words(move, STANDARD.move, moveSpeed);
    }

    public String turnWords() {
        return words(turn, STANDARD.turn, Speed.X1);
    }

    /** The rest, for Report a problem. */
    public String touchWords() {
        return "a move may become a zoom: " + (change == Change.TO_ZOOM ? "yes" : "no") + " (standard: no)"
            + "; resting hand " + words(hand, STANDARD.hand, Speed.X1) + "; finger taps " + words(tap, STANDARD.tap, Speed.X1);
    }

    private static String words(Way way, Way standard, Speed speed) {
        return way.id() + (way == standard ? " (standard)" : "") + (speed == Speed.X1 ? "" : ", speed " + speed.id() + "x");
    }
}

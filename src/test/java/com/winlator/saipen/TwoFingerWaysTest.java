package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TwoFingerWaysTest {
    @Test
    public void nothingSavedOrNonsenseIsTheStandard() {
        assertTrue(TwoFingerWays.read(null).isStandard());
        assertTrue(TwoFingerWays.read(Collections.<String, Object>emptyMap()).isStandard());
        Map<String, Object> m = new HashMap<>();
        m.put(TwoFingerWays.PREF_ZOOM, "from a later Pen");
        m.put(TwoFingerWays.PREF_TURN, 7);
        assertTrue(TwoFingerWays.read(m).isStandard());
    }

    @Test
    public void everyChoiceIsFoundAgain() {
        Map<String, Object> m = new HashMap<>();
        for (TwoFingerWays.Zoom z : TwoFingerWays.Zoom.values()) {
            m.put(TwoFingerWays.PREF_ZOOM, z.id());
            assertSame(z, TwoFingerWays.read(m).zoom);
        }
        for (TwoFingerWays.Move w : TwoFingerWays.Move.values()) {
            m.put(TwoFingerWays.PREF_MOVE, w.id());
            assertSame(w, TwoFingerWays.read(m).move);
        }
        for (TwoFingerWays.Turn t : TwoFingerWays.Turn.values()) {
            m.put(TwoFingerWays.PREF_TURN, t.id());
            assertSame(t, TwoFingerWays.read(m).turn);
        }
        for (TwoFingerWays.Speed s : TwoFingerWays.Speed.values()) {
            m.put(TwoFingerWays.PREF_ZOOM_SPEED, s.id());
            m.put(TwoFingerWays.PREF_MOVE_SPEED, s.id());
            assertSame(s, TwoFingerWays.read(m).zoomSpeed);
            assertSame(s, TwoFingerWays.read(m).moveSpeed);
        }
    }

    @Test
    public void whoHadTheOldSwitchOnKeepsSaisHand() {
        Map<String, Object> m = new HashMap<>();
        m.put(Gestures.TWO_FINGER_DRAG_PREF, true);
        assertSame(TwoFingerWays.Move.HAND, TwoFingerWays.read(m).move);
        assertFalse(TwoFingerWays.read(m).isStandard());
        m.put(TwoFingerWays.PREF_MOVE, "fine");
        assertSame("a choice made here counts more", TwoFingerWays.Move.FINE, TwoFingerWays.read(m).move);
    }

    @Test
    public void theReportNamesThem() {
        assertEquals("new (standard)", TwoFingerWays.STANDARD.zoomWords());
        TwoFingerWays w = new TwoFingerWays(TwoFingerWays.Zoom.WHEEL, TwoFingerWays.Speed.X15,
            TwoFingerWays.Move.OFF, TwoFingerWays.Speed.X1, TwoFingerWays.Turn.STEPS_15);
        assertEquals("wheel, speed 1.5x", w.zoomWords());
        assertEquals("off", w.moveWords());
        assertEquals("steps_15", w.turnWords());
    }

    @Test
    public void howEasilyEachOneStartsIsKeptInPercent() {
        String[] all = {TwoFingerWays.PREF_ZOOM_EASE, TwoFingerWays.PREF_MOVE_EASE, TwoFingerWays.PREF_TURN_EASE, TwoFingerWays.PREF_WAIT};
        assertEquals(0, TwoFingerWays.STANDARD.startsChanged());
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < all.length; i++) {
            m.put(all[i], 110 + 10 * i);
            assertEquals(i + 1, TwoFingerWays.read(m).startsChanged());
            assertFalse(TwoFingerWays.read(m).isStandard());
            assertTrue("Back to standard", TwoFingerWays.PREFS.contains(all[i]));
            assertTrue("used at once", TwoFingerWays.covers(all[i]));
            assertTrue("Cancel over SAI", SettingsUndo.covers(all[i]));
        }
        TwoFingerWays w = TwoFingerWays.read(m);
        assertEquals("110 120 130 140", w.zoomEase + " " + w.moveEase + " " + w.turnEase + " " + w.wait);
        assertTrue("another part of the page", w.isTouchStandard());
        for (String p : TwoFingerWays.PREFS) m.remove(p);
        assertTrue(m.isEmpty());
    }

    @Test
    public void aPercentageOutOfReachIsTheStandard() {
        Map<String, Object> m = new HashMap<>();
        for (Object nonsense : new Object[] {0, -100, TwoFingerWays.EASE_MIN - 1, TwoFingerWays.EASE_MAX + 1, "130", 130L, 1.3f, true}) {
            m.put(TwoFingerWays.PREF_TURN_EASE, nonsense);
            assertTrue(String.valueOf(nonsense), TwoFingerWays.read(m).isStandard());
        }
        m.put(TwoFingerWays.PREF_TURN_EASE, TwoFingerWays.EASE_MIN);
        assertEquals(TwoFingerWays.EASE_MIN, TwoFingerWays.read(m).turnEase);
        m.clear();
        m.put(TwoFingerWays.PREF_WAIT, TwoFingerWays.WAIT_MIN - 1);
        assertTrue(TwoFingerWays.read(m).isStandard());
        m.put(TwoFingerWays.PREF_WAIT, TwoFingerWays.WAIT_MAX);
        assertEquals(TwoFingerWays.WAIT_MAX, TwoFingerWays.read(m).wait);
    }

    @Test
    public void everyPercentageIsAStepOfTheSlider() {
        for (int[] r : new int[][] {{TwoFingerWays.EASE_MIN, TwoFingerWays.EASE_MAX}, {TwoFingerWays.WAIT_MIN, TwoFingerWays.WAIT_MAX}}) {
            assertEquals(0, (r[1] - r[0]) % TwoFingerWays.PERCENT_STEP);
            assertEquals("the standard can be set again", 0, (TwoFingerWays.PERCENT - r[0]) % TwoFingerWays.PERCENT_STEP);
        }
    }

    @Test
    public void theReportSaysWhichPercentagesWereChanged() {
        assertEquals("follow (standard)", TwoFingerWays.STANDARD.turnWords());
        assertTrue(TwoFingerWays.STANDARD.touchWords().startsWith("watched for 100 % (standard); "));
        Map<String, Object> m = new HashMap<>();
        m.put(TwoFingerWays.PREF_TURN_EASE, 130);
        m.put(TwoFingerWays.PREF_WAIT, 70);
        assertEquals("follow (standard), starts at 130 %", TwoFingerWays.read(m).turnWords());
        assertEquals("new (standard)", TwoFingerWays.read(m).zoomWords());
        assertTrue(TwoFingerWays.read(m).touchWords().startsWith("watched for 70 %; "));
    }

    /** Every text of the page in every language, with the same places for numbers. */
    @Test
    public void everyLanguageHasEveryText() throws Exception {
        File res = null;
        for (String p : new String[] {"src/main/res", "app/src/main/res"}) if (new File(p).isDirectory()) res = new File(p);
        org.junit.Assume.assumeTrue(res != null);
        Map<String, String> en = texts(res, "values");
        assertTrue(en.size() > 20);
        for (String v : new String[] {"values-ru", "values-ja", "values-zh-rCN"}) {
            Map<String, String> other = texts(res, v);
            assertEquals(v, en.keySet(), other.keySet());
            for (String k : en.keySet()) {
                assertEquals(v + " " + k, places(en.get(k)), places(other.get(k)));
                assertEquals(v + " " + k, en.get(k).split("\\\\n", -1).length, other.get(k).split("\\\\n", -1).length);
            }
        }
    }

    private static Map<String, String> texts(File res, String folder) throws Exception {
        String s = new String(Files.readAllBytes(new File(res, folder + "/saipen_gestures_strings.xml").toPath()), "UTF-8");
        Map<String, String> out = new HashMap<>();
        Matcher m = Pattern.compile("<string name=\"(saipen_two_[a-z_]+)\"(?: formatted=\"false\")?>(.*?)</string>", Pattern.DOTALL).matcher(s);
        while (m.find()) out.put(m.group(1), m.group(2));
        return out;
    }

    private static Set<String> places(String s) {
        List<String> l = new ArrayList<>();
        Matcher m = Pattern.compile("%[sd]").matcher(s);
        while (m.find()) l.add(m.group());
        return new HashSet<>(l);
    }

    @Test
    public void theHandTheTapsAndTheChangeAreChosenAndGoBack() {
        TwoFingerWays std = TwoFingerWays.read(null);
        assertSame(TwoFingerWays.Hand.IGNORED, std.hand);
        assertSame(TwoFingerWays.Tap.SHORT, std.tap);
        assertSame(TwoFingerWays.Change.ANY, std.change);
        Map<String, Object> m = new HashMap<>();
        m.put(TwoFingerWays.PREF_HAND, "counts");
        assertTrue("another part of the page", TwoFingerWays.read(m).isStandard());
        assertFalse(TwoFingerWays.read(m).isTouchStandard());
        m.put(TwoFingerWays.PREF_TAP, "easy");
        m.put(TwoFingerWays.PREF_CHANGE, "to_zoom");
        TwoFingerWays w = TwoFingerWays.read(m);
        assertSame(TwoFingerWays.Hand.COUNTS, w.hand);
        assertSame(TwoFingerWays.Tap.EASY, w.tap);
        assertSame(TwoFingerWays.Change.TO_ZOOM, w.change);
        for (String p : m.keySet()) {
            assertTrue(p, TwoFingerWays.covers(p));
            assertTrue(p, SettingsUndo.covers(p));
        }
        for (String p : TwoFingerWays.PREFS) m.remove(p);
        for (String p : TwoFingerWays.TOUCH_PREFS) m.remove(p);
        assertTrue(m.isEmpty());
    }

    @Test
    public void whatWasSavedBeforeMeansWhatItDid() {
        Map<String, Object> m = new HashMap<>();
        m.put(TwoFingerWays.PREF_CHANGE, "stay");
        assertSame(TwoFingerWays.Change.STAY, TwoFingerWays.read(m).change);
        m.put(TwoFingerWays.PREF_CHANGE, "to_zoom");
        assertSame(TwoFingerWays.Change.TO_ZOOM, TwoFingerWays.read(m).change);
        assertSame("nobody gets the old feel unasked", TwoFingerWays.Feel.NEW, TwoFingerWays.read(m).feel);
    }

    @Test
    public void theFeelOf078IsChosenAndGoesBack() {
        Map<String, Object> m = new HashMap<>();
        m.put(TwoFingerWays.PREF_FEEL, "0.7.8");
        TwoFingerWays w = TwoFingerWays.read(m);
        assertSame(TwoFingerWays.Feel.AS_0_7_8, w.feel);
        assertFalse("so there is a way back", w.isStandard());
        assertTrue(TwoFingerWays.PREFS.contains(TwoFingerWays.PREF_FEEL));
        assertTrue(SettingsUndo.covers(TwoFingerWays.PREF_FEEL));
        assertTrue(w.touchWords(), w.touchWords().contains("feel 0.7.8;"));
        assertTrue(TwoFingerWays.STANDARD.touchWords().contains("feel new (standard); change in the middle any (standard)"));
    }

    @Test
    public void aTapsRoom() {
        assertEquals(200, TwoFingerWays.Tap.SHORT.maxMs);
        assertEquals("as before on every screen", 10f, TwoFingerWays.Tap.SHORT.maxTravel(2.125f), 0);
        assertEquals(17f, TwoFingerWays.Tap.EASY.maxTravel(2.125f), 0);
        assertEquals("never less than the standard", 10f, TwoFingerWays.Tap.EASY.maxTravel(1f), 0);
    }
}

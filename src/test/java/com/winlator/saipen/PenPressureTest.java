package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

/** The pen feel, ported from the macOS app (PressureCore.feel, PenFeelTests). */
public class PenPressureTest {
    private static final float E = 1e-6f;
    private static final PenPressure.Feel SOFT = new PenPressure.Feel(40, 0, 100);
    private static final PenPressure.Feel FIRM = new PenPressure.Feel(150, 0, 100);

    @After
    public void backToNormal() {
        PenPressure.set(PenPressure.NORMAL);
        PenPressure.setLive(null);
    }

    // --- the curve ---------------------------------------------------------

    @Test
    public void normalLeavesThePressureAsItIs() {
        PenPressure.set(PenPressure.NORMAL);
        for (float p : new float[] {0f, 0.01f, 0.25f, 0.5f, 0.99f, 1f, 1.05f})
            assertEquals(p, PenPressure.apply(p), E);
    }

    @Test
    public void softerGivesMoreFirmerLessAndTheEndsStay() {
        assertTrue(PenPressure.apply(0.25f, SOFT) > 0.25f);
        assertTrue(PenPressure.apply(0.25f, FIRM) < 0.25f);
        for (PenPressure.Feel f : new PenPressure.Feel[] {SOFT, FIRM}) {
            assertEquals(0f, PenPressure.apply(0f, f), E);
            assertEquals(1f, PenPressure.apply(1f, f), E);
        }
    }

    @Test
    public void shapeZeroIsNoPressureEveryTouchFull() {
        PenPressure.Feel none = new PenPressure.Feel(0, 0, 100);
        assertEquals(1f, PenPressure.apply(0.01f, none), E);
        assertEquals(1f, PenPressure.apply(0.5f, none), E);
        assertEquals(0f, PenPressure.apply(0f, none), E);
    }

    @Test
    public void belowTheLightestTouchIsNothingAndTheRestIsStretched() {
        PenPressure.Feel f = new PenPressure.Feel(100, 10, 100);
        assertEquals(0f, PenPressure.apply(0.05f, f), E);
        assertEquals(0f, PenPressure.apply(0.10f, f), E);
        assertEquals(0.5f, PenPressure.apply(0.55f, f), 1e-5f);
        assertEquals(1f, PenPressure.apply(1f, f), E);
    }

    @Test
    public void fullLineAtIsFullFromThereOn() {
        PenPressure.Feel f = new PenPressure.Feel(100, 0, 80);
        assertEquals(1f, PenPressure.apply(0.8f, f), E);
        assertEquals(1f, PenPressure.apply(0.95f, f), E);
        assertEquals(1f, PenPressure.apply(1.1f, f), E);
        assertEquals(0.5f, PenPressure.apply(0.4f, f), 1e-5f);
    }

    /* As on the Mac: the window is cut out first, THEN the shape bends it. */
    @Test
    public void windowFirstThenShape() {
        PenPressure.Feel f = new PenPressure.Feel(200, 10, 90);
        float x = (0.5f - 0.1f) / (0.9f - 0.1f);
        assertEquals(x * x, PenPressure.apply(0.5f, f), 1e-5f);
    }

    @Test
    public void everyFeelRisesAllTheWay() {
        for (PenPressure.Feel f : PenPressure.PRESETS) {
            float last = -1f;
            for (int i = 0; i <= 100; i++) {
                float now = PenPressure.apply(i / 100f, f);
                assertTrue(f + " at " + i, now >= last);
                last = now;
            }
        }
    }

    @Test
    public void badInputIsNoPress() {
        PenPressure.set(SOFT);
        assertEquals(0f, PenPressure.apply(Float.NaN), E);
        assertEquals(0f, PenPressure.apply(-0.2f), E);
    }

    @Test
    public void theLiveFeelIsTheOneSet() {
        PenPressure.set(FIRM);
        assertEquals(PenPressure.apply(0.3f, FIRM), PenPressure.apply(0.3f), E);
    }

    /* THE TRAP (PenWire.pressureLevel): a press under the lightest touch,
       or a feather-light one, must still reach SAI as touching, never as 0,
       or one stroke would break in two. */
    @Test
    public void lightTouchStillTouches() {
        PenPressure.set(new PenPressure.Feel(100, 30, 100));
        assertEquals(1, PenWire.pressureLevel(PenPressure.apply(0.2f), true, PenWire.PMAX));
        PenPressure.set(SOFT);
        assertEquals(1, PenWire.pressureLevel(PenPressure.apply(0f), true, PenWire.PMAX));
        assertTrue(PenWire.pressureLevel(PenPressure.apply(0.001f), true, PenWire.PMAX) >= 1);
    }

    // --- what can be stored ------------------------------------------------

    @Test
    public void valuesAreHeldInsideTheSliders() {
        PenPressure.Feel f = new PenPressure.Feel(900, -5, 300);
        assertEquals(new PenPressure.Feel(PenPressure.GAMMA_MAX, 0, 100), f);
        assertEquals(0, new PenPressure.Feel(-30, 0, 100).gamma);
        assertEquals(PenPressure.FULL_AT_MIN, new PenPressure.Feel(100, 0, 10).fullAt);
        assertEquals(PenPressure.FLOOR_MAX, new PenPressure.Feel(100, 99, 100).floor);
    }

    @Test
    public void theLightestTouchAlwaysStaysBelowTheFullLine() {
        for (int f = -50; f <= 150; f += 5)
            for (int c = -50; c <= 150; c += 5) {
                PenPressure.Feel k = new PenPressure.Feel(130, f, c);
                assertTrue(k.toString(), k.floor < k.fullAt);
            }
    }

    // --- presets -----------------------------------------------------------

    @Test
    public void presetsNormalFirstUniqueAndInRange() {
        assertEquals(PenPressure.NORMAL, PenPressure.PRESETS[0]);
        assertTrue(PenPressure.PRESETS[0].isNormal());
        Set<PenPressure.Feel> seen = new HashSet<>();
        for (PenPressure.Feel p : PenPressure.PRESETS) {
            assertTrue("duplicate " + p, seen.add(p));
            assertTrue(p.floor < p.fullAt - 20);
        }
        assertEquals(0, PenPressure.presetIndex(new PenPressure.Feel(100, 0, 100)));
        assertEquals(2, PenPressure.presetIndex(new PenPressure.Feel(120, 5, 100)));
        assertEquals(-1, PenPressure.presetIndex(new PenPressure.Feel(121, 5, 100)));
    }

    // --- the old 0..10 slider ------------------------------------------------

    @Test
    public void theOldSoftnessCarriesOverAsTheSameCurve() {
        assertEquals(PenPressure.NORMAL, PenPressure.fromOldStep(0));
        assertEquals(new PenPressure.Feel(40, 0, 100), PenPressure.fromOldStep(10));
        assertEquals(new PenPressure.Feel(70, 0, 100), PenPressure.fromOldStep(5));
        assertEquals(PenPressure.NORMAL, PenPressure.fromOldStep(-3));
        assertEquals(new PenPressure.Feel(40, 0, 100), PenPressure.fromOldStep(99));
        /* step 10 used to give 57 % for a quarter press: it still does */
        assertEquals(57, PenPressure.percentFor(0.25f, PenPressure.fromOldStep(10)));
    }

    // --- the Softness slider, first in the row as before ------------------

    @Test
    public void softnessStepsAreTheOldCurves() {
        for (int s = 0; s <= PenPressure.MAX_SOFTNESS; s++) {
            assertEquals(100 - 6 * s, PenPressure.gammaForStep(s));
            PenPressure.Feel f = PenPressure.withSoftness(PenPressure.NORMAL, s);
            assertEquals(s, PenPressure.softnessStep(f));
            assertTrue(PenPressure.onlySoftness(f));
        }
    }

    @Test
    public void softnessStandsAtTheNearestStepAndFirmerAtNormal() {
        assertEquals(4, PenPressure.softnessStep(new PenPressure.Feel(75, 0, 85)));   // Light hand
        assertEquals(0, PenPressure.softnessStep(new PenPressure.Feel(135, 3, 100))); // Heavy hand
        assertEquals(PenPressure.MAX_SOFTNESS, PenPressure.softnessStep(new PenPressure.Feel(0, 0, 100)));
    }

    @Test
    public void moreSettingsAreNotOnlySoftness() {
        assertFalse(PenPressure.onlySoftness(new PenPressure.Feel(75, 0, 100)));  // between steps
        assertFalse(PenPressure.onlySoftness(new PenPressure.Feel(70, 5, 100)));  // light grazes
        assertFalse(PenPressure.onlySoftness(new PenPressure.Feel(70, 0, 90)));   // full line at
        assertFalse(PenPressure.onlySoftness(new PenPressure.Feel(120, 0, 100))); // firmer
    }

    /* Moving Softness changes the shape only: what More set stays. */
    @Test
    public void softnessKeepsLightGrazesAndFullLine() {
        PenPressure.Feel f = PenPressure.withSoftness(new PenPressure.Feel(120, 5, 90), 3);
        assertEquals(new PenPressure.Feel(82, 5, 90), f);
    }

    @Test
    public void percentShownUnderTheSliders() {
        assertEquals(25, PenPressure.percentFor(0.25f, PenPressure.NORMAL));
        assertEquals(100, PenPressure.percentFor(1.1f, SOFT));
        assertFalse(PenPressure.percentFor(0.25f, FIRM) >= 25);
    }

    // --- followed while SAI is open (Pen tab over SAI, its Cancel) ---------

    @Test
    public void everyFeelKeyIsFollowedAndNothingElse() {
        for (String k : new String[] {PenPressure.PREF_GAMMA, PenPressure.PREF_FLOOR,
                                      PenPressure.PREF_FULL_AT, PenPressure.PREF_SOFTNESS}) {
            assertTrue(k, PenPressure.isFeelKey(k));
            assertTrue("Cancel over SAI covers " + k, k.startsWith(SettingsUndo.PEN_PREFIX));
        }
        assertFalse(PenPressure.isFeelKey("saipen_palm_android"));
        assertFalse(PenPressure.isFeelKey("saipen_gesture_two_tap"));
    }

    @Test
    public void theFloatingPanelSeesSaisPenAsItIsAndTheLift() {
        java.util.List<Float> seen = new java.util.ArrayList<>();
        PenPressure.set(SOFT);
        PenPressure.setLive(seen::add);
        float out = PenPressure.apply(0.25f);
        PenPressure.lifted();
        assertEquals(PenPressure.apply(0.25f, SOFT), out, E);
        assertEquals(java.util.Arrays.asList(0.25f, 0f), seen.subList(0, 2));

        PenPressure.setLive(null);
        seen.clear();
        PenPressure.apply(0.5f);
        PenPressure.lifted();
        assertTrue("no panel, nobody told", seen.isEmpty());
    }

    @Test
    public void startWaitIsClampedToItsSteps() {
        assertEquals(0, PenPressure.clampStartWait(-3));
        assertEquals(0, PenPressure.clampStartWait(2));
        assertEquals(5, PenPressure.clampStartWait(7));
        assertEquals(PenPressure.START_WAIT_MAX, PenPressure.clampStartWait(500));
    }
}

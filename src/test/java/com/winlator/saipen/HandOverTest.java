package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/** "Freeze protection" (HandOver): what SAI's start gets, when, and its texts. */
public class HandOverTest {
    private static final String S = HandOver.STRONGMEM, W = HandOver.WEAKBARRIER;
    private static final String BOTH = "BOX64_DYNAREC_STRONGMEM=1 BOX64_DYNAREC_WEAKBARRIER=1";
    /** Pen's own preset (PERFORMANCE): the two that matter, among others. */
    private static final String FAST = "BOX64_DYNAREC_SAFEFLAGS=1 " + S + "=0 " + W + "=2 BOX64_DYNAREC_CALLRET=1";

    @Test
    public void offUnlessTurnedOn() {
        assertFalse(HandOver.ON_BY_DEFAULT);
    }

    @Test
    public void bothAreSetOverTheFastPreset() {
        /* the first without the second is nearly no protection */
        assertEquals(BOTH, HandOver.forStart(FAST + " WT_TIMELAPSE=1", ""));
    }

    @Test
    public void neverLooserThanWhatSomeoneChose() {
        assertEquals("Winlator's Stability", "", HandOver.forStart(S + "=2 " + W + "=0", ""));
        assertEquals("Winlator's Compatibility", "", HandOver.forStart(S + "=1 " + W + "=1", ""));
        assertEquals("only the loose one of the two", W + "=1", HandOver.forStart(S + "=3 " + W + "=2", ""));
        assertEquals("only the loose one of the two", S + "=1", HandOver.forStart(S + "=0 " + W + "=0", ""));
    }

    @Test
    public void theContainersOwnValueCountsAfterThePreset() {
        assertEquals("made stricter by hand", "", HandOver.forStart(FAST + " " + S + "=2 " + W + "=1", null));
        assertEquals("made looser by hand", BOTH, HandOver.forStart(S + "=2 " + W + "=0 " + S + "=0 " + W + "=2", null));
    }

    @Test
    public void missingOrBrokenValuesAreSaidOutright() {
        assertEquals(BOTH, HandOver.forStart("", ""));
        assertEquals(BOTH, HandOver.forStart(null, null));
        assertEquals(BOTH, HandOver.forStart(S + "=yes " + W + "=-1", ""));
        assertEquals(BOTH, HandOver.forStart(S + "= " + W + "=", ""));
    }

    @Test
    public void aSpeedTestDecidesForItself() {
        assertEquals("", HandOver.forStart(FAST + " " + S + "=0", S + "=0"));
        assertEquals("", HandOver.forStart(FAST, "BOX64_LOG=1 " + W + "=2"));
        assertEquals("any other test leaves it on", BOTH, HandOver.forStart(FAST, "BOX64_LOG=1"));
        assertEquals("a longer name is another variable", BOTH, HandOver.forStart(FAST, S + "X=1"));
    }

    @Test
    public void theLogSaysHowSaiWasStarted() {
        assertEquals("freeze protection: off", HandOver.words(null));
        assertEquals("freeze protection: on (" + BOTH + ")", HandOver.words(BOTH));
        assertTrue(HandOver.wasOn("SAI Pen\n" + HandOver.words(BOTH) + "\ncpu\n"));
        assertTrue("on, with a stricter preset already", HandOver.wasOn(HandOver.words("")));
        assertFalse(HandOver.wasOn("SAI Pen\n" + HandOver.words(null) + "\ncpu\n"));
        assertFalse("a log from before", HandOver.wasOn("SAI Pen\nspeed tests: none\n"));
        assertFalse("a drawing of that name", HandOver.wasOn("  1.0s  SAI title: SAI - freeze protection: on.sai2\n"));
    }

    /** Winlator's part (winlator.patch): after the container's own variables, so it wins, and before SAI starts. */
    @Test
    public void winlatorPassesItOn() throws Exception {
        String code = read("src/main/java/com/winlator/XServerDisplayActivity.java");
        int own = code.indexOf("envVars.putAll(container.getEnvVars());");
        int ours = code.indexOf("envVars.putAll(getIntent().getStringExtra(com.winlator.saipen.HandOver.EXTRA));");
        int start = code.indexOf("guestProgramLauncherComponent.setEnvVars(envVars);");
        assertTrue("the container's own: " + own, own > 0);
        assertTrue("ours after them: " + ours, ours > own);
        assertTrue("before the start: " + start, start > ours);
    }

    @Test
    public void everyLanguageHasItsTexts() throws Exception {
        String[][] mark = {{"values", "(experimental)"}, {"values-ru", "(экспериментально)"},
            {"values-ja", "（試験的）"}, {"values-zh-rCN", "（实验性）"}};
        for (String[] m : mark) {
            String xml = read("src/main/res/" + m[0] + "/saipen_strings.xml");
            String title = text(xml, m[0], "saipen_hand_over"), info = text(xml, m[0], "saipen_hand_over_info");
            text(xml, m[0], "saipen_hand_over_warn");
            assertTrue(m[0] + ": says it is experimental", title.endsWith(m[1]));
            assertTrue(m[0] + ": says its price", info.contains("95") && info.contains("55"));
            String name = title.substring(0, title.length() - m[1].length()).trim();
            String news = xml.substring(xml.indexOf("<string-array name=\"saipen_whats_new\">"));
            assertTrue(m[0] + ": What's new names it as the switch does", news.substring(0, news.indexOf("</string-array>")).contains(name));
        }
    }

    private static String text(String xml, String folder, String name) {
        Matcher m = Pattern.compile("<string name=\"" + name + "\">(.*?)</string>").matcher(xml);
        String text = m.find() ? m.group(1) : null;
        assertNotNull(folder + ": " + name, text);
        assertFalse(folder + ": " + name + " twice", m.find());
        assertFalse(folder + ": a long dash in " + name, text.contains("\u2014") || text.contains("\u2013"));
        assertFalse(folder + ": a bare apostrophe in " + name, text.replace("\\'", "").contains("'"));
        return text;
    }

    private static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}

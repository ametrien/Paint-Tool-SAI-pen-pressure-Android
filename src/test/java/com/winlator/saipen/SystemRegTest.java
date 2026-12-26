package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class SystemRegTest {
    private static final List<String> NOTO = Collections.singletonList(FontLink.NOTO_JP), OFF = Collections.emptyList();
    private static final boolean[] ZONE = {false, true};
    private static final List<String> TWO = Arrays.asList(FontLink.BUILT_IN[2].entry(), FontLink.NOTO_JP);

    private static String resource(String name) throws Exception {
        try (InputStream in = SystemRegTest.class.getClassLoader().getResourceAsStream(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** Winlator's own lines: the two files the tests of the rules use, as one. */
    private static String wines() throws Exception {
        return resource("winlator-start.reg") + "\n" + resource("winlator-SystemLink.reg");
    }

    private static String apply(String reg, List<String> fonts, int without) {
        return SystemReg.apply(reg, fonts, without, true);
    }

    private static boolean quick(String reg, List<String> fonts, int without) {
        return SystemReg.isSo(reg.getBytes(StandardCharsets.UTF_8), fonts, without, true);
    }

    /** Whatever was set before and whatever is wanted now, it says what the whole file would. */
    private static void sameAsTheWholeFile(String wines, List<List<String>> fonts, int[] outs, int right) {
        int yes = 0;
        for (boolean zoneWas : ZONE) for (List<String> was : fonts) for (int out : outs) {
            String reg = SystemReg.apply(wines, was, out, zoneWas);
            for (boolean zone : ZONE) for (List<String> now : fonts) for (int want : outs) {
                boolean so = SystemReg.apply(reg, now, want, zone).equals(reg);
                assertEquals(was + " " + out + " " + zoneWas + " to " + now + " " + want + " " + zone, so,
                    SystemReg.isSo(reg.getBytes(StandardCharsets.UTF_8), now, want, zone));
                if (so) yes++;
            }
        }
        assertEquals(right, yes);
    }

    @Test
    public void saysWhatTheWholeFileWouldSay() throws Exception {
        /* 2 x 3 x 8 ways to have it, each right for itself and for the one that differs only in STARTER */
        sameAsTheWholeFile(wines(), Arrays.asList(NOTO, TWO, OFF), new int[] {0, 1, 2, 3, 4, 5, 6, 7}, 96);
    }

    /** A whole system.reg, if there is one to try (not in the repository: 3 MB of Wine's). */
    @Test
    public void alsoOnAWholeFile() throws Exception {
        String file = System.getenv("SAIPEN_SYSTEM_REG");
        org.junit.Assume.assumeTrue(file != null && !file.isEmpty());
        sameAsTheWholeFile(new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8),
            Arrays.asList(NOTO, OFF), new int[] {0, WineParts.ALL}, 8);
    }

    @Test
    public void doesNotKnowWithoutOneOfTheSections() throws Exception {
        String so = apply(wines(), NOTO, WineParts.ALL);
        assertTrue(quick(so, NOTO, WineParts.ALL));
        for (String s : new String[] {"FontLink\\\\SystemLink]", "RunServices]", "WINEBUS]"}) {
            assertTrue(so.contains(s));
            assertFalse(s, quick(so.replace(s, "Other]"), NOTO, WineParts.ALL));
            assertFalse("written in another way: " + s, quick(so.replace(s, s.toUpperCase(java.util.Locale.ROOT).replace("WINEBUS", "Winebus")), NOTO, WineParts.ALL));
        }
        assertFalse("an empty file", quick("", NOTO, WineParts.ALL));
    }

    @Test
    public void onlyAtTheStartOfALine() throws Exception {
        String so = apply(wines(), NOTO, WineParts.ALL);
        assertFalse(quick(so.replace("\n[Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\RunServices]",
            "\n\"x\"=\"[Software\\\\Microsoft\\\\Windows\\\\CurrentVersion\\\\RunServices]"), NOTO, WineParts.ALL));
    }

    @Test
    public void doesNotKnowOtherLetters() throws Exception {
        String so = apply(wines(), NOTO, WineParts.ALL);
        String name = "\"MS UI Gothic\"=";
        assertTrue(so.contains(name));
        assertFalse(quick(so.replace(name, "\"\u3042\"=\"x\"\n" + name), NOTO, WineParts.ALL));
        assertNull(SystemReg.ourSections(so.replace(name, "\"\u00e9\"=\"x\"\n" + name)));
    }

    @Test
    public void aSectionAtTheVeryStartOrEnd() throws Exception {
        String so = apply(wines(), NOTO, WineParts.ALL);
        int at = so.indexOf("\n[") + 1;
        assertTrue(quick(so.substring(at), NOTO, WineParts.ALL));
        assertTrue(quick(so.trim(), NOTO, WineParts.ALL));
    }
}

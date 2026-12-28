package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BugReportTest {
    @Test
    public void aReportReadsLikeOne() {
        String t = new BugReport("0.5.1", 58)
            .add("Device", "samsung SM-P613, Android 14 (API 34)")
            .add("Left out", null)
            .heading("Pen's settings")
            .item("Screen drawing", "Standard")
            .text();
        assertEquals("Pen 0.5.1 (58)\nDevice: samsung SM-P613, Android 14 (API 34)\n\nPen's settings:\n"
            + "  Screen drawing: Standard\n", t);
    }

    @Test
    public void entriesAreNumberedWithTheirDetailsIndented() {
        String t = new BugReport("0.7.3", 104).heading("Crashes").entries(java.util.Arrays.asList(
            CrashLog.entry("2026-12-22 20:49:12: first", "why", "where"), "second")).heading("None").entries(new java.util.ArrayList<>()).text();
        assertEquals("Pen 0.7.3 (104)\n\nCrashes:\n  1. 2026-12-22 20:49:12: first\n     why\n     where\n  2. second\n\nNone:\n  none noted\n", t);
    }

    @Test
    public void nothingOfAFreezeIsHidden() {
        /* places in code, clocks and counts look a little like file names and numbers to hide */
        for (String l : new String[] {
            "2026-12-22 20:49:12, Pen 0.7.3 (104), SAI Alpha.2026.12.01, 37 min after SAI's start: one SAI thread went round without an end",
            "one SAI thread (14106) at 99% of a core for 30 s, SAI does not answer: let onto every core",
            "thread 14106 (SAI's main one): 99% of a core, waited for a core 0.4% of the time; 98% of its work in its own code, 2% in Android's; on cpu6, may use cpu6-7",
            "Pen's and Wine's other programs: 17% of a core together (sai.penpress 14%, wineserver 3%)",
            "memory: SAI 812 MB and 120 MB swapped out, 640 MB free on the device; clocks: cpu0+ 1804 MHz, cpu6+ 2304 MHz",
            "pen: tablet open, 1200 packets posted, SAI took 1180; timelapse: last picture 95 s ago, one half written, 3 waiting for Pen",
            "in its code: it was at sai2.exe (14 of 20 looks), ntdll.dll+0x58813 (5), wintab32.dll+0x1c20 (1)",
            "in its code: called from USER32.dll+0x45cd2, kernel32.dll+0x27cb9, ntdll.dll+0x58813"})
            assertEquals(l, BugReport.safe(l));
    }

    @Test
    public void neverALicenceNumberOrAPath() {
        String t = new BugReport("0.5.1", 58)
            .add("Licence", "sai-000123456789.slc")
            .add("Also", "SAI_000123456789")
            .add("Bare", "000123456789")
            .add("Folder", "/storage/emulated/0/Download/sai2")
            .add("In SAI", "C:\\users\\xuser\\file.sai2")
            .text();
        assertFalse(t, t.contains("123456789"));
        assertFalse(t, t.contains("/storage"));
        assertFalse(t, t.contains("xuser"));
        assertTrue(t, t.contains("Licence: (hidden).slc"));
    }

    @Test
    public void fileNamesInErrorsAreHidden() {
        String v = BugReport.safe("java.io.FileNotFoundException: furisode.sai2 (No such file or directory)");
        assertFalse(v, v.contains("furisode"));
        assertTrue(v, v.startsWith("java.io.FileNotFoundException: (a file name, hidden)"));
        assertFalse(BugReport.safe("cannot read Ref-Photo_2.JPG").contains("Ref-Photo"));
        assertFalse(BugReport.safe("timelapse blanket 2026-11-23.mp4 failed").contains("2026-11-23.mp4"));
        assertEquals("at com.winlator.renderer.Texture.updateFromDrawable(Texture.java:98)",
            BugReport.safe("at com.winlator.renderer.Texture.updateFromDrawable(Texture.java:98)"));
    }

    @Test
    public void ordinaryNumbersStay() {
        assertEquals("1200 (display 2000x1200, 60 Hz)", BugReport.safe("1200 (display 2000x1200, 60 Hz)"));
        assertEquals("Alpha.2026.10.19", BugReport.safe("Alpha.2026.10.19"));
        assertEquals("30 ms", BugReport.safe("30 ms"));
    }

    @Test
    public void saiBuildFromTheFolder() {
        assertEquals("Alpha.2026.10.19", BugReport.saiBuild("sai2-Alpha-20261019-64bit-en"));
        assertEquals("Alpha.2026.11.20", BugReport.saiBuild("sai2-Alpha-20261120-64bit-en (2)"));
        assertEquals("Preview.2026.07.02b", BugReport.saiBuild("sai2-Preview-20260702b-64bit-en"));
        assertEquals("Preview.2026.07.02b", BugReport.saiBuild("sai2-TechnicalPreview-20260702b-64bit-en"));
        assertNull(BugReport.saiBuild("My SAI"));
        assertNull(BugReport.saiBuild(null));
    }

    @Test
    public void saiBuildFromTheFileWhenTheFolderDoesNotSay() {
        assertEquals("Alpha.2026.10.19", BugReport.saiBuild("sai2-Alpha-20261019-64bit-en", 20261019));
        assertEquals("Preview.2026.07.02b", BugReport.saiBuild("sai2-Preview-20260702b-64bit-en", 20260702));
        assertEquals("the stable one's folder has no Alpha or Preview in it",
            "2026.07.02 (from the file)", BugReport.saiBuild("sai2-20260702b-64bit-en", 20260702));
        assertEquals("2020.05.12 (from the file)", BugReport.saiBuild("My SAI", 20200512));
        assertEquals("another sai2.exe put into the folder",
            "2020.05.12 (from the file; the folder's name says Alpha.2026.10.19)",
            BugReport.saiBuild("sai2-Alpha-20261019-64bit-en", 20200512));
        assertEquals("the file can't be read", "Alpha.2026.10.19", BugReport.saiBuild("sai2-Alpha-20261019-64bit-en", 0));
        assertNull(BugReport.saiBuild("My SAI", 0));
    }

    @Test
    public void cores() {
        assertEquals("8: 2 fast (100%, 100%), 6 slower (41%)",
            BugReport.cores(new int[]{41, 41, 41, 41, 41, 41, 100, 100}, 2, "%"));
        assertEquals("8: 1 fast (100%), 7 slower (30% to 80%)",
            BugReport.cores(new int[]{30, 30, 30, 30, 80, 80, 80, 100}, 1, "%"));
        assertEquals("4, all alike", BugReport.cores(new int[]{100, 100, 100, 100}, 0, "%"));
        assertNull(BugReport.cores(new int[0], 0, "%"));
        assertEquals("8: 2 fast (2304 MHz, 2304 MHz), 6 slower (1804 MHz)",
            BugReport.cores(new int[]{1804, 1804, 1804, 1804, 1804, 1804, 2304, 2304}, 2, " MHz"));
    }

    @Test
    public void words() {
        assertEquals("moderate (slowing down)", BugReport.thermal(2));
        assertEquals("not known", BugReport.thermal(-1));
        assertEquals("1.5", BugReport.gb(1536));
    }
}

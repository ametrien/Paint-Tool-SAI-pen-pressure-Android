package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;

public class SaiSizeTest {
    private static final int[] ALPHA = {100, 125, 150, 200, 250, 300, 350, 400};
    private static final int[] PREVIEW = {100, 125, 150, 200};

    /** What a device gets by itself: its display, held lying, at this sharpness. */
    private static int lying(int w, int h, double inches, int sharpness, int[] offered) {
        float ppi = (float) (Math.hypot(w, h) / inches) * sharpness / h;
        return SaiSize.suggested(Math.round((float) w * sharpness / h), sharpness, ppi, offered);
    }

    private static int standing(int w, int h, double inches, int sharpness, int[] offered) {
        float ppi = (float) (Math.hypot(w, h) / inches) * sharpness / h;
        return SaiSize.suggested(sharpness, Math.round((float) w * sharpness / h), ppi, offered);
    }

    @Test
    public void mostTabletsGet150() {
        assertEquals("Tab S6 Lite, the owner's", 150, lying(2000, 1200, 10.4, 1200, ALPHA));
        assertEquals("Tab S9 FE+, a user's choice", 150, lying(2560, 1600, 12.4, 1600, ALPHA));
        assertEquals("Tab S9 Ultra", 150, lying(2960, 1848, 14.6, 1848, ALPHA));
        assertEquals("Tab S8, S9, S11", 150, lying(2560, 1600, 11, 1600, ALPHA));
        assertEquals("XP-Pen Magic Note Pad", 150, lying(1920, 1200, 10.95, 1200, ALPHA));
        assertEquals("XP-Pen Magic Drawing Pad", 150, lying(2160, 1440, 12.2, 1440, ALPHA));
        assertEquals("the Preview too", 150, lying(2560, 1600, 12.4, 1600, PREVIEW));
    }

    @Test
    public void finerScreensGetMore() {
        assertEquals("Xiaomi Pad 6", 200, lying(2880, 1800, 11, 1800, ALPHA));
        assertEquals("Xiaomi Pad 7 Pro", 200, lying(3200, 2136, 11.2, 2136, ALPHA));
        assertEquals("S26 Ultra at 1080, the owner's choice", 200, lying(3120, 1440, 6.9, 1080, ALPHA));
        assertEquals("S26 Ultra at its own", 250, lying(3120, 1440, 6.9, 1440, ALPHA));
        assertEquals("a Preview stops at 200", 200, lying(3120, 1440, 6.9, 1440, PREVIEW));
        assertEquals("Fold: at 250 the panels take too much", 200, lying(2160, 1856, 7.6, 1856, ALPHA));
    }

    @Test
    public void coarseScreensStayAt100() {
        assertEquals("a 10 inch tablet of 1280x800", 100, lying(1280, 800, 10.1, 800, ALPHA));
        assertEquals("Tab S9 FE+ at sharpness 1080: as big as 150 at 1600", 100, lying(2560, 1600, 12.4, 1080, ALPHA));
    }

    @Test
    public void standingIsTheSameOnTabletsAndSmallerOnPhones() {
        assertEquals(150, standing(2000, 1200, 10.4, 1200, ALPHA));
        assertEquals(150, standing(2560, 1600, 12.4, 1600, ALPHA));
        assertEquals(200, standing(2880, 1800, 11, 1800, ALPHA));
        assertEquals(150, standing(3120, 1440, 6.9, 1080, ALPHA));
        /* never bigger than lying */
        assertEquals(200, standing(2160, 1856, 7.6, 1856, ALPHA));
    }

    @Test
    public void nonsenseFromTheDisplayDoesNoHarm() {
        assertEquals(243, SaiSize.ppi(243, 243, 240), 0.01);
        assertEquals("Android's number instead", 240, SaiSize.ppi(72, 72, 240), 0.01);
        assertEquals(240, SaiSize.ppi(0, 0, 240), 0.01);
        assertEquals(240, SaiSize.ppi(Float.NaN, 243, 240), 0.01);
        assertEquals(100, SaiSize.suggested(2560, 1600, 0, ALPHA));
        assertEquals("a tiny screen gets the smallest", 100, SaiSize.suggested(400, 300, 300, ALPHA));
    }

    @Test
    public void aChoiceIsOneOfThisSaisSizes() {
        assertEquals(300, SaiSize.resolve(300, 150, ALPHA));
        assertEquals("changed to a SAI that stops at 200", 200, SaiSize.resolve(300, 150, PREVIEW));
        assertEquals(150, SaiSize.resolve(SaiSize.FIT, 150, ALPHA));
        assertEquals("an older install stays as it was", SaiSize.UNSET, SaiSize.resolve(SaiSize.UNSET, 150, ALPHA));
        assertEquals(100, SaiSize.resolve(200, 100, new int[] {100}));
    }

    /** The numbers SAI itself uses for its sizes (sai2.exe, Alpha 2026-11-20). */
    @Test
    public void dpiAsSaiCountsIt() {
        int[] dpi = {96, 120, 144, 192, 240, 288, 336, 384};
        for (int i = 0; i < ALPHA.length; i++) assertEquals(dpi[i], SaiSize.dpi(ALPHA[i]));
    }

    @Test
    public void sizesReadFromThePreview() {
        assertArrayEquals(PREVIEW, SaiSize.offered(exe("true/PM",
            "100%", "125%", "150%", "200%", null, "25%", "50%", "100%", "200%", "400%", "800%", "1600%")));
    }

    @Test
    public void sizesReadFromTheAlphas() {
        assertArrayEquals("backwards, and the zoom list before it", ALPHA, SaiSize.offered(exe("true/PM",
            "6400%", "1600%", "800%", "600%", "50%", "25%", null,
            "400%", "350%", "300%", "250%", "200%", "150%", "125%", "100%", null, "9999%", "0000%")));
    }

    @Test
    public void aSaiWithoutAListGetsTheCommonOnes() {
        assertArrayEquals(PREVIEW, SaiSize.offered(exe("true/PM", "50%", "100%", "200%")));
    }

    /** THE TRAP (see SaiSize): Wine would divide its positions, and the pen would miss. */
    @Test
    public void aSaiThatDoesNotKnowAboutDpiStaysAt100() {
        assertArrayEquals(new int[] {100}, SaiSize.offered(exe("false", "100%", "125%", "150%", "200%")));
        assertArrayEquals(new int[] {100}, SaiSize.offered(exe(null, "100%", "125%", "150%", "200%")));
        assertArrayEquals(new int[] {100}, SaiSize.offered(new byte[3]));
        assertArrayEquals("no such file", new int[] {100}, SaiSize.offered(new File("no/such/sai2.exe")));
    }

    @Test
    public void aNewInstallStartsAt150() {
        assertEquals(150, SaiSize.resolve(FirstRun.SAI_SIZE, 200, ALPHA));
        assertEquals(150, SaiSize.resolve(FirstRun.SAI_SIZE, 100, PREVIEW));
        assertTrue(SaiSize.FIT != SaiSize.UNSET);
    }

    /** Bytes as in a sai2.exe: UTF-16 texts 16 bytes apart, null for a gap between two lists, then the manifest. */
    private static byte[] exe(String aware, String... texts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[256], 0, 256);
        for (String t : texts) {
            byte[] b = t == null ? new byte[0] : t.getBytes(StandardCharsets.UTF_16LE);
            out.write(b, 0, b.length);
            int pad = t == null ? 128 : 16 - b.length % 16;
            out.write(new byte[pad], 0, pad);
        }
        if (aware != null) {
            byte[] m = ("<dpiAware xmlns=\"http://schemas.microsoft.com/SMI/2005/WindowsSettings\">" + aware + "</dpiAware>")
                .getBytes(StandardCharsets.US_ASCII);
            out.write(m, 0, m.length);
        }
        return out.toByteArray();
    }
}

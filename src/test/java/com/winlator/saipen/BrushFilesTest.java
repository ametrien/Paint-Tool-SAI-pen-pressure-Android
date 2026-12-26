package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class BrushFilesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File put(String path, byte[] text) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text);
        return f;
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.US_ASCII);
    }

    private static boolean orders(String s, Charset c) {
        byte[] b = s.getBytes(c);
        return BrushFiles.mayHaveOrders(b, b.length);
    }

    @Test
    public void findsTheSectionInEveryKindOfText() {
        String with = ";\r\n[Parameters]\r\nAngle = +0\r\n\r\n[Orders]\r\n1=3\r\n";
        for (Charset c : new Charset[] {StandardCharsets.UTF_8, StandardCharsets.UTF_16LE, StandardCharsets.UTF_16BE,
                                        StandardCharsets.UTF_16, Charset.forName("windows-1251"), Charset.forName("Shift_JIS")}) {
            assertTrue(c.name(), orders(with, c));
            assertTrue(c.name(), orders(with.replace("Orders", "oRDERS"), c));
            assertFalse(c.name(), orders(with.replace("Orders", "Order"), c));
        }
        assertTrue("cut off right behind it", orders("[orders", StandardCharsets.UTF_8));
        assertTrue("a false start before it", orders("oorordorders", StandardCharsets.UTF_8));
        assertFalse(orders("", StandardCharsets.UTF_8));
        assertFalse(orders("; Border; order s; ordes", StandardCharsets.UTF_8));
        byte[] b = ascii("xx[Orders]");
        assertFalse("only what was read counts", BrushFiles.mayHaveOrders(b, 8));
    }

    @Test
    public void namesTheFilesAsSaiDoes() throws Exception {
        put("scatter/Stars.ini", ascii("[Parameters]"));
        put("scatter/Stars.bmp", ascii("BM"));
        put("scatter/\u5C0F \u0416.INI", ascii("[Parameters]"));
        put("brushfom/brshape/Leaf.ini", ascii("[Parameters]"));
        put("brushfom/my set v1.2 (old)/x.ini", ascii(""));
        put("misc.ini", ascii("[Orders]"));
        put("custool/readme.txt", ascii("Orders"));
        List<String> all = BrushFiles.inis(tmp.getRoot());
        Collections.sort(all);
        assertEquals(Arrays.asList("brushfom\\brshape\\Leaf.ini", "brushfom\\my set v1.2 (old)\\x.ini",
                                   "scatter\\Stars.ini", "scatter\\\u5C0F \u0416.INI"), all);
        assertEquals(Collections.emptyList(), BrushFiles.inis(new File(tmp.getRoot(), "not there")));
    }

    @Test
    public void onlyFilesSurelyWithoutTheSectionAreListed() throws Exception {
        List<String> want = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            put("scatter/s" + i + ".ini", ascii(i % 7 == 0 ? "[Parameters]\n[orders]\n1=2" : "[Parameters]\nAngle=" + i));
            if (i % 7 != 0) want.add("scatter\\s" + i + ".ini");
        }
        byte[] large = new byte[BrushFiles.MAX_BYTES];
        Arrays.fill(large, (byte) ' ');
        put("scatter/large.ini", large);                       /* might go on with [Orders] */
        put("scatter/just.ini", Arrays.copyOf(large, large.length - 1));
        want.add("scatter\\just.ini");
        put("scatter/empty.ini", new byte[0]);
        want.add("scatter\\empty.ini");
        List<String> all = BrushFiles.inis(tmp.getRoot());
        all.add("scatter\\gone.ini");                          /* cannot be read: Wine answers */
        for (int threads : new int[] {1, 4}) {
            List<String> is = BrushFiles.withoutOrders(tmp.getRoot(), all, threads);
            Collections.sort(is);
            Collections.sort(want);
            assertEquals(want, is);
        }
    }
}

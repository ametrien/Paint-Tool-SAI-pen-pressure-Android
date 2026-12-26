package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StartPageTest {
    private static final int ALL = StartPage.FILES | StartPage.WINDOWS | StartPage.WAITS | StartPage.FOLDERS;
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** The DLL's side: the same file, mapped a second time. */
    private static ByteBuffer dll(File f) throws Exception {
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            return r.getChannel().map(FileChannel.MapMode.READ_WRITE, 0, StartPage.BYTES).order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    /** tests/test_saistart.c reads the same page. */
    @Test
    public void writesThePageTheDllsTestReads() throws Exception {
        File f = tmp.newFile();
        StartPage p = StartPage.create(f, ALL);
        assertEquals(3, p.list(Arrays.asList("scatter\\Stars.ini", "brushfom\\brshape\\Leaf.INI", "scatter\\\u5C0F.ini")));
        StringBuilder want = new StringBuilder(), is = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                getClass().getClassLoader().getResourceAsStream("android-start-page.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) if (!line.startsWith("#")) want.append(line.trim());
        }
        ByteBuffer b = dll(f);
        for (int i = 0; i < want.length() / 2; i++) is.append(String.format("%02x", b.get(i)));
        assertEquals(want.toString(), is.toString());
        assertEquals("nothing behind it", 0, b.get(want.length() / 2));
    }

    @Test
    public void theNextSaiGetsAnEmptyPageInTheSameFile() throws Exception {
        File f = tmp.newFile();
        StartPage p = StartPage.create(f, ALL);
        ByteBuffer b = dll(f);
        p.reading();
        assertEquals(StartPage.LIST_READING, b.getInt(StartPage.AT_LIST));
        p.list(Collections.singletonList("scatter\\a.ini"));
        assertFalse(p.in() || StartPage.cameUp(f));
        b.putInt(StartPage.AT_STATE, StartPage.IN | ALL);
        b.putInt(StartPage.AT_FILES_HERE, 1356);
        b.putInt(StartPage.AT_READY, StartPage.ASKS);
        assertTrue("SAI's notice without a licence: to be seen, but SAI is not up", p.in() && p.waits());
        assertFalse(p.up() || StartPage.cameUp(f));
        b.putInt(StartPage.AT_READY, StartPage.UP);
        assertTrue(p.waits() && p.up() && StartPage.cameUp(f));
        StartPage next = StartPage.create(f, StartPage.WAITS);
        assertFalse(next.in() || next.waits() || next.up() || StartPage.cameUp(f));
        assertEquals(0, b.getInt(StartPage.AT_FILES_HERE));
        assertEquals(StartPage.LIST_NONE, b.getInt(StartPage.AT_LIST));
        assertEquals(StartPage.WAITS, b.getInt(StartPage.AT_WANT));
        assertEquals("never shorter: a SAI may still have it mapped", StartPage.BYTES, f.length());
    }

    @Test
    public void aStartWithoutAPageDidNotComeUp() throws Exception {
        assertFalse(StartPage.cameUp(new File(tmp.getRoot(), "not there")));
        File f = tmp.newFile();
        assertFalse("too short", StartPage.cameUp(f));
        StartPage.create(f, ALL);
        ByteBuffer b = dll(f);
        b.putInt(StartPage.AT_READY, StartPage.UP);
        b.putInt(StartPage.AT_MAGIC, 0);
        assertFalse("another file", StartPage.cameUp(f));
    }

    @Test
    public void whatThereIsNoRoomForIsLeftOut() throws Exception {
        File f = tmp.newFile();
        StartPage p = StartPage.create(f, ALL);
        List<String> many = new ArrayList<>();
        for (int i = 0; i < StartPage.NAMES_MAX + 5; i++) many.add("scatter\\" + i + ".ini");
        assertEquals(StartPage.NAMES_MAX, p.list(many));
        char[] c = new char[1000];
        Arrays.fill(c, 'a');
        List<String> longOnes = Collections.nCopies(1000, new String(c));
        int in = p.list(longOnes);
        assertEquals((StartPage.BYTES - StartPage.AT_TEXT) / 2002, in);
        assertEquals(1001 * in, dll(f).getInt(StartPage.AT_UNITS));
        assertEquals("no name, nothing", 1, p.list(Arrays.asList("", "a\0b", "scatter\\a.ini")));
    }

    @Test
    public void saysInTheSpeedLogWhatHappened() throws Exception {
        File f = tmp.newFile();
        StartPage p = StartPage.create(f, ALL);
        assertEquals("saistart.dll did not get into SAI", p.words());
        ByteBuffer b = dll(f);
        b.putInt(StartPage.AT_STATE, StartPage.IN | ALL);
        b.putInt(StartPage.AT_FILES_HERE, 1356);
        b.putInt(StartPage.AT_WINDOWS_HERE, 20940);
        b.putInt(StartPage.AT_WINDOWS_WINE, 1209);
        b.putInt(StartPage.AT_FOLDERS_HERE, 8);
        b.putInt(StartPage.AT_FOLDERS_MS, 700);
        assertEquals("brush files: 1356 questions answered by Pen, 0 by Wine, from 0 to 0 ms; "
            + "windows: 20940 by Pen, 1209 by Wine; folders: 8 listed ahead, 0 by Wine, read after 700 ms; not ready yet", p.words());
        b.putInt(StartPage.AT_STATE, StartPage.IN | StartPage.WINDOWS | StartPage.WAITS | StartPage.CHECKS);
        b.putInt(StartPage.AT_READY, StartPage.ASKS);
        b.putInt(StartPage.AT_ASKED_MS, 262);
        assertTrue(p.words().endsWith("read after 700 ms; it asked something after 262 ms; not ready yet; checked against Wine: 0 wrong"));
        b.putInt(StartPage.AT_READY, StartPage.UP);
        b.putInt(StartPage.AT_READY_MS, 4200);
        assertTrue(p.words().startsWith("brush files NOT answered, folders NOT answered, brush files: "));
        assertTrue(p.words().endsWith("; it asked something after 262 ms; ready after 4200 ms; checked against Wine: 0 wrong"));
    }
}

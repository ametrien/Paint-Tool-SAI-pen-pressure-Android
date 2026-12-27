package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Arrays;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Copies of pictures into the references: names, kinds, order. */
public class RefAddTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static byte[] bytes(int... b) {
        byte[] r = new byte[18];
        for (int i = 0; i < b.length; i++) r[i] = (byte) b[i];
        return r;
    }

    private static File add(File dir, String name, String what, long at) throws IOException {
        File part = RefAdd.part(dir);
        RefAdd.copy(new ByteArrayInputStream(what.getBytes("UTF-8")), part);
        return RefAdd.place(dir, name, part, at);
    }

    @Test
    public void theKindIsWhatTheFileIsNotItsName() {
        assertEquals(RefAdd.Kind.PNG, RefAdd.kind(bytes(0x89, 'P', 'N', 'G', 13, 10, 26, 10), 18));
        assertEquals(RefAdd.Kind.JPEG, RefAdd.kind(bytes(0xFF, 0xD8, 0xFF, 0xE1), 18));
        assertEquals(RefAdd.Kind.BMP, RefAdd.kind(bytes('B', 'M', 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 40), 18));
        assertEquals(RefAdd.Kind.OTHER, RefAdd.kind(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'), 18));
        assertEquals(RefAdd.Kind.OTHER, RefAdd.kind(bytes('B', 'M', 'W'), 3));
        assertEquals(RefAdd.Kind.OTHER, RefAdd.kind(new byte[0], 0));
    }

    @Test
    public void namesInEveryLanguageStay() {
        assertEquals("Апельсины на столе.JPG", RefAdd.fileName("Апельсины на столе.JPG", ".jpg"));
        assertEquals("みかんの写真 資料.png", RefAdd.fileName("みかんの写真 資料.png", ".png"));
        assertEquals("83×み.jpeg", RefAdd.fileName("83×み.jpeg", ".jpg"));
        /* the same letter in two parts, as a Mac writes it */
        assertEquals("\u0439\u304C.png", RefAdd.fileName("\u0438\u0306\u304B\u3099.png", ".png"));
    }

    @Test
    public void namesWindowsAndAndroidTake() {
        assertEquals("b_c_.png", RefAdd.fileName("a/b:c?.webp", ".png"));
        assertEquals("photo.jpg", RefAdd.fileName("photo", ".jpg"));
        assertEquals("my.photo.v2.png", RefAdd.fileName("my.photo.v2", ".png"));
        assertEquals("hidden.png", RefAdd.fileName(".hidden.png", ".png"));
        assertEquals("_CON.png", RefAdd.fileName("CON.png", ".png"));
        assertEquals("catgpj.png", RefAdd.fileName("cat\u202Egpj.png", ".png"));
        for (String s : new String[] {null, "", "...", "/", " .png"}) assertEquals("picture.png", RefAdd.fileName(s, ".png"));
        char[] many = new char[300];
        Arrays.fill(many, 'み');
        String n = RefAdd.fileName(new String(many) + ".png", ".png");
        assertTrue(RefAdd.bytes(n) <= RefAdd.NAME_BYTES + 4 && RefAdd.bytes(n) > RefAdd.NAME_BYTES - 4);
        assertTrue(n.matches("み+\\.png"));
    }

    @Test
    public void anotherPictureOfTheSameNameGetsANumberTheSameOneIsKeptOnce() throws Exception {
        File dir = new File(tmp.getRoot(), "References");
        assertEquals("a.png", add(dir, "a.png", "one", 1_000_000).getName());
        assertEquals("a (2).png", add(dir, "a.png", "two", 2_000_000).getName());
        File again = add(dir, "a.png", "one", 9_000_000);
        assertEquals("a.png", again.getName());
        assertEquals(9_000_000, again.lastModified());
        assertEquals(2, dir.list().length);
        assertArrayEquals("two".getBytes(), Files.readAllBytes(new File(dir, "a (2).png").toPath()));
    }

    @Test
    public void severalKeepTheOrderTheyWereChosenIn() throws Exception {
        File dir = tmp.newFolder("References");
        add(dir, "old.png", "old", 1_000_000_000L);
        long now = 1_700_000_000_000L;
        String[] names = {"c.png", "a.png", "b.png"};
        for (int i = 0; i < 3; i++) add(dir, names[i], names[i], RefAdd.at(now, i));
        StringBuilder order = new StringBuilder();
        for (File f : new RefStore(dir).pictures()) order.append(f.getName().charAt(0));
        assertEquals("cabo", order.toString());
    }

    @Test
    public void aCopyThatBrokeOffLeavesNothing() throws Exception {
        File dir = tmp.newFolder("References"), part = RefAdd.part(dir);
        try {
            RefAdd.copy(new InputStream() {
                int n;
                @Override public int read() throws IOException {
                    if (n++ > 5) throw new IOException("the other app went");
                    return 1;
                }
                @Override public int read(byte[] b, int off, int len) throws IOException {
                    b[off] = (byte) read();
                    return 1;
                }
            }, part);
            fail();
        }
        catch (IOException expected) {
            assertEquals(0, dir.list().length);
        }
    }

    @Test
    public void onlyOwnOldLeftoversAreCleared() throws Exception {
        File dir = tmp.newFolder("References");
        long now = 1_700_000_000_000L;
        File old = RefAdd.part(dir), fresh = RefAdd.part(dir), other = new File(dir, ".mine.part"), pic = new File(dir, "a.png");
        for (File f : new File[] {old, fresh, other, pic}) {
            assertTrue(f.createNewFile());
            assertTrue(f.setLastModified(f == fresh ? now - 1000 : now - 2 * RefAdd.STALE_MS));
        }
        assertEquals("a half copy is no picture", 1, new RefStore(dir).pictures().size());
        RefAdd.clearOld(dir, now);
        assertFalse(old.exists());
        assertTrue(fresh.exists() && other.exists() && pic.exists());
    }

    @Test
    public void aShareCannotNameFilesOfPensOwn() {
        String own = "sai.penpress";
        assertTrue(RefAdd.mayRead("content", "media", own));
        assertTrue(RefAdd.mayRead("content", "sai.penpressed.app", own));
        assertFalse(RefAdd.mayRead("file", "", own));
        assertFalse(RefAdd.mayRead("file", null, own));
        assertFalse(RefAdd.mayRead("content", "sai.penpress.FileProvider", own));
        /* another user of the device; in two parts, or it reads as an e-mail address */
        assertFalse(RefAdd.mayRead("content", "10" + "@SAI.penpress.fileprovider", own));
        assertFalse(RefAdd.mayRead("content", null, own));
        assertFalse(RefAdd.mayRead(null, "media", own));
    }
}

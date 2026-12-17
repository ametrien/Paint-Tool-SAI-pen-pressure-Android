package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class Pose3dPresetsTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void savedPosesAreNumberedAndListedOldestFirst() throws Exception {
        File dir = new File(tmp.getRoot(), "3D models/My poses");
        assertEquals(0, Pose3dPresets.names(dir).size());
        assertEquals("Pose 1", Pose3dPresets.save(dir, "{\"model\":\"Woman\"}", "Pose"));
        assertEquals("Pose 2", Pose3dPresets.save(dir, "{\"model\":\"Man\"}", "Pose"));
        new File(dir, "Pose 1.json").setLastModified(1_000_000L);
        new File(dir, "Pose 2.json").setLastModified(2_000_000L);
        assertEquals(Arrays.asList("Pose 1", "Pose 2"), Pose3dPresets.names(dir));
        assertEquals("{\"model\":\"Man\"}", Pose3dPresets.read(dir, "Pose 2"));
        /* a free number is taken again */
        assertTrue(Pose3dPresets.delete(dir, "Pose 1"));
        assertEquals("Pose 1", Pose3dPresets.save(dir, "{}", "Pose"));
    }

    @Test
    public void renameKeepsThePlaceAndRefusesATakenName() throws Exception {
        File dir = tmp.newFolder("My poses");
        Pose3dPresets.save(dir, "{}", "Pose");
        Pose3dPresets.save(dir, "{}", "Pose");
        new File(dir, "Pose 1.json").setLastModified(1_000_000L);
        new File(dir, "Pose 2.json").setLastModified(2_000_000L);
        assertTrue(Pose3dPresets.rename(dir, "Pose 1", "  Hero, low angle "));
        assertEquals(Arrays.asList("Hero, low angle", "Pose 2"), Pose3dPresets.names(dir));
        assertFalse(Pose3dPresets.rename(dir, "Pose 2", "Hero, low angle"));
        assertFalse(Pose3dPresets.rename(dir, "Pose 2", "  "));
        assertTrue(Pose3dPresets.rename(dir, "Pose 2", "pose 2"));   /* only the case */
    }

    @Test
    public void namesCannotLeaveTheFolder() throws Exception {
        File dir = tmp.newFolder("My poses");
        assertEquals("evil", Pose3dPresets.clean("../evil"));
        assertNull(Pose3dPresets.read(dir, "../secret"));
        assertFalse(Pose3dPresets.delete(dir, "../x"));
        assertEquals("ab 1", Pose3dPresets.save(dir, "{}", "a/b"));
        assertNull(Pose3dPresets.clean("..."));
        assertEquals(Pose3dPresets.MAX_NAME, Pose3dPresets.clean(new String(new char[100]).replace('\0', 'x')).length());
    }

    @Test
    public void otherFilesAndHugeOnesAreNotPoses() throws Exception {
        File dir = tmp.newFolder("My poses");
        Files.write(new File(dir, "notes.txt").toPath(), "x".getBytes());
        Files.write(new File(dir, ".hidden.json").toPath(), "{}".getBytes());
        Files.write(new File(dir, "big.json").toPath(), new byte[Pose3dPresets.MAX_BYTES + 1]);
        assertEquals(0, Pose3dPresets.names(dir).size());
        assertNull(Pose3dPresets.save(dir, "", "Pose"));
    }

    @Test
    public void jsonForThePage() {
        assertEquals("[]", Pose3dPresets.json(Arrays.<String>asList()));
        assertEquals("[\"a\\\"b\",\"c\\\\d\"]", Pose3dPresets.json(Arrays.asList("a\"b", "c\\d")));
    }

    @Test
    public void aNewPoseIsOfferedTheNextFreeNameAndKeptUnderTheOneTyped() throws Exception {
        File dir = tmp.newFolder("named");
        assertEquals("Pose 1", Pose3dPresets.nextName(dir, "Pose"));
        assertEquals("Queen on the throne", Pose3dPresets.saveAs(dir, "{\"pose\":\"Queen\"}", "  Queen on the throne "));
        assertEquals("{\"pose\":\"Queen\"}", Pose3dPresets.read(dir, "Queen on the throne"));
        assertEquals("Pose 1", Pose3dPresets.save(dir, "{}", "Pose"));
        assertEquals("Pose 2", Pose3dPresets.nextName(dir, "Pose"));
        /* taken, or no name at all: nothing kept */
        assertNull(Pose3dPresets.saveAs(dir, "{}", "Queen on the throne"));
        assertNull(Pose3dPresets.saveAs(dir, "{}", "  "));
        assertNull(Pose3dPresets.saveAs(dir, "", "Empty"));
    }
}

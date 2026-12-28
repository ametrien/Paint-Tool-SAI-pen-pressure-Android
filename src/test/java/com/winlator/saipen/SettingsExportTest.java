package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SettingsExportTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File settingsWith(String... namesAndTexts) throws IOException {
        File s = tmp.newFolder("Documents", "SAIv2", "settings");
        for (int i = 0; i < namesAndTexts.length; i += 2) {
            File f = new File(s, namesAndTexts[i]);
            f.getParentFile().mkdirs();
            Files.write(f.toPath(), namesAndTexts[i + 1].getBytes(StandardCharsets.UTF_8));
        }
        return s;
    }

    private File tabletSettings() throws IOException {
        return settingsWith(
            "settings2.ssd", "prefs",
            "custool/nrm/6.saitdat", "pencil",
            "brushtex/Paper.bmp", "paper",
            "brushfom/blotmap/Blot.bmp", "blot",
            "scatter/Leaves.bmp", "leaves",
            "papertex/和紙.bmp", "washi",
            "bak/settings2.ssd", "sai's own backup",
            "SaiBristleCollectorBackup1/x.bmp", "a tool's backup",
            ".DS_Store", "mac");
    }

    private File export(File settings, BrushImport.Progress progress) throws IOException {
        File zip = new File(tmp.getRoot(), "SAI settings.zip");
        try (OutputStream out = new FileOutputStream(zip)) {
            SettingsExport.write(settings, out, progress);
        }
        return zip;
    }

    private static List<String> names(File zip) throws IOException {
        List<String> names = new ArrayList<>();
        try (ZipInputStream z = new ZipInputStream(new FileInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) names.add(e.getName());
        }
        return names;
    }

    private static String read(File dir, String path) throws IOException {
        return new String(Files.readAllBytes(new File(dir, path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void theWholeFolderUnderSettingsWithoutBackups() throws Exception {
        File zip = export(tabletSettings(), null);
        assertEquals(Arrays.asList(
            "settings/brushfom/blotmap/Blot.bmp",
            "settings/brushtex/Paper.bmp",
            "settings/custool/nrm/6.saitdat",
            "settings/papertex/和紙.bmp",
            "settings/scatter/Leaves.bmp",
            "settings/settings2.ssd"), names(zip));
    }

    @Test
    public void itGoesBackInWithBringMySettings() throws Exception {
        File zip = export(tabletSettings(), null);
        BrushImport.Source src = BrushImport.zip(() -> new FileInputStream(zip));
        BrushImport.Plan plan = BrushImport.scan(src);
        assertTrue(plan.isWholeSettings());
        assertEquals("settings", plan.settingsRoot);
        assertEquals(6, plan.files);

        File other = tmp.newFolder("other", "SAIv2", "settings");
        Files.write(new File(other, "settings2.ssd").toPath(), "other prefs".getBytes(StandardCharsets.UTF_8));
        BrushImport.Result r = BrushImport.replace(src, plan.settingsRoot, other, "settings-before", plan.files, null);
        assertEquals(6, r.files);
        assertEquals("prefs", read(other, "settings2.ssd"));
        assertEquals("pencil", read(other, "custool/nrm/6.saitdat"));
        assertEquals("washi", read(other, "papertex/和紙.bmp"));
        assertEquals("blot", read(other, "brushfom/blotmap/Blot.bmp"));
    }

    @Test
    public void theSettingsFolderStaysAsItWas() throws Exception {
        File settings = tabletSettings();
        List<String> before = SettingsExport.files(settings);
        export(settings, null);
        assertEquals(before, SettingsExport.files(settings));
        assertEquals("sai's own backup", read(settings, "bak/settings2.ssd"));
        assertEquals("prefs", read(settings, "settings2.ssd"));
    }

    @Test
    public void aLinkInsideIsNotFollowed() throws Exception {
        File settings = settingsWith("settings2.ssd", "prefs");
        File outside = tmp.newFolder("outside");
        Files.write(new File(outside, "private.sai2").toPath(), new byte[] {1});
        Files.createSymbolicLink(new File(settings, "link").toPath(), outside.toPath());
        assertEquals(Arrays.asList("settings/settings2.ssd"), names(export(settings, null)));
    }

    @Test
    public void progressCountsEveryFile() throws Exception {
        List<int[]> calls = new ArrayList<>();
        export(tabletSettings(), (done, total) -> calls.add(new int[] {done, total}));
        assertArrayEquals(new int[] {0, 6}, calls.get(0));
        assertArrayEquals(new int[] {6, 6}, calls.get(calls.size() - 1));
        assertEquals(7, calls.size());
    }

    @Test
    public void theFileNameHasTheDay() throws Exception {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(2026, java.util.Calendar.DECEMBER, 4, 21, 30);
        assertEquals("SAI settings 2026-12-04.zip", SettingsExport.fileName(c.getTime()));
    }

    private static void put(File dir, String path, String text) throws IOException {
        File f = new File(dir, path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    /** Settings with two of its pictures hidden, one with its starting values. */
    private File withHidden() throws IOException {
        File s = settingsWith("settings2.ssd", "prefs", "brushtex/Paper.bmp", "paper",
            "brushtex/Chalk.bmp", "chalk", "brushfom/blotmap/Old.bmp", "old", "brushfom/blotmap/Old.ini", "Density = 5");
        BrushVisibility.Result r = BrushVisibility.hide(s, Arrays.asList(
            new File(s, "brushtex/Chalk.bmp"), new File(s, "brushfom/blotmap/Old.bmp")));
        assertEquals(2, r.moved);
        return s;
    }

    @Test
    public void hiddenPicturesGoInBesideTheSettings() throws Exception {
        List<int[]> calls = new ArrayList<>();
        File zip = export(withHidden(), (done, total) -> calls.add(new int[] {done, total}));
        assertEquals(Arrays.asList(
            "settings/brushtex/Paper.bmp",
            "settings/settings2.ssd",
            "hidden-from-sai/brushfom/blotmap/Old.bmp",
            "hidden-from-sai/brushfom/blotmap/Old.ini",
            "hidden-from-sai/brushtex/Chalk.bmp"), names(zip));
        assertArrayEquals("they count", new int[] {5, 5}, calls.get(calls.size() - 1));
    }

    private BrushImport.Result bringIn(File zip, File settings) throws IOException {
        BrushImport.Source src = BrushImport.zip(() -> new FileInputStream(zip));
        BrushImport.Plan plan = BrushImport.scan(src);
        assertEquals("settings", plan.settingsRoot);
        BrushImport.Result r = BrushImport.replace(src, plan.settingsRoot, settings, "settings-before", plan.files, null);
        assertEquals("the progress reaches its end", plan.files, r.files);
        assertFalse(new File(settings.getParentFile(), "hidden-from-sai.importing").exists());
        return r;
    }

    @Test
    public void theyComeBackHidden() throws Exception {
        File zip = export(withHidden(), null);
        File other = tmp.newFolder("other", "SAIv2", "settings"), hidden = BrushVisibility.hiddenFolder(other);
        put(other, "settings2.ssd", "other prefs");
        BrushImport.Result r = bringIn(zip, other);
        assertEquals(5, r.files);
        assertEquals(2, r.hidden);
        assertEquals(0, r.hiddenFailed);
        assertEquals("prefs", read(other, "settings2.ssd"));
        assertFalse("SAI doesn't list it", new File(other, "brushtex/Chalk.bmp").exists());
        assertFalse("nor a folder of them", new File(other, "hidden-from-sai").exists());
        assertEquals("chalk", read(hidden, "brushtex/Chalk.bmp"));
        assertEquals("old", read(hidden, "brushfom/blotmap/Old.bmp"));
        assertEquals("Density = 5", read(hidden, "brushfom/blotmap/Old.ini"));
        /* and can be shown again */
        assertEquals(1, BrushVisibility.show(other, BrushVisibility.hidden(other, SettingsContents.BRUSH_TEXTURES)).moved);
        assertEquals("chalk", read(other, "brushtex/Chalk.bmp"));
    }

    @Test
    public void whatIsHiddenHereAlreadyStays() throws Exception {
        File zip = export(withHidden(), null);
        File other = tmp.newFolder("other", "SAIv2", "settings"), hidden = BrushVisibility.hiddenFolder(other);
        put(other, "settings2.ssd", "other prefs");
        put(hidden, "brushtex/Mine.bmp", "mine");
        put(hidden, "brushfom/blotmap/Old.bmp", "another picture of that name");
        BrushImport.Result r = bringIn(zip, other);
        assertEquals(1, r.hidden);
        assertEquals("mine", read(hidden, "brushtex/Mine.bmp"));
        assertEquals("another picture of that name", read(hidden, "brushfom/blotmap/Old.bmp"));
        assertFalse("nor the other one's starting values", new File(hidden, "brushfom/blotmap/Old.ini").exists());
        /* the same zip once more changes nothing */
        assertEquals(0, bringIn(zip, other).hidden);
        assertEquals("chalk", read(hidden, "brushtex/Chalk.bmp"));
    }

    @Test
    public void aZipOfTheWholeSaiFolderWorksToo() throws Exception {
        File zip = new File(tmp.getRoot(), "SAIv2.zip");
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new FileOutputStream(zip))) {
            for (String n : new String[] {"SAIv2/hidden-from-sai/brushtex/A.bmp", "SAIv2/hidden-from-sai/run.exe",
                                          "SAIv2/hidden-from-sai/../../out.bmp", "SAIv2/settings/settings2.ssd", "hidden-from-sai/brushtex/B.bmp"}) {
                z.putNextEntry(new ZipEntry(n));
                z.write(1);
                z.closeEntry();
            }
        }
        BrushImport.Source src = BrushImport.zip(() -> new FileInputStream(zip));
        BrushImport.Plan plan = BrushImport.scan(src);
        assertEquals("SAIv2/settings", plan.settingsRoot);
        assertEquals(2, plan.files);
        File other = tmp.newFolder("other", "SAIv2", "settings");
        BrushImport.Result r = BrushImport.replace(src, plan.settingsRoot, other, "settings-before", plan.files, null);
        assertEquals(1, r.hidden);
        assertEquals("only pictures, only from beside the settings", Arrays.asList("brushtex/A.bmp"),
            SettingsExport.files(BrushVisibility.hiddenFolder(other)));
    }

    @Test
    public void aBrokenZipHidesNothing() throws Exception {
        File other = tmp.newFolder("other", "SAIv2", "settings");
        put(other, "settings2.ssd", "other prefs");
        BrushImport.Source broken = visitor -> {
            visitor.file("hidden-from-sai/brushtex/A.bmp", new java.io.ByteArrayInputStream(new byte[] {1}));
            throw new IOException("the zip ends here");
        };
        try {
            BrushImport.replace(broken, "settings", other, "settings-before", 2, null);
            org.junit.Assert.fail("must not go through");
        }
        catch (IOException expected) { /* fine */ }
        assertFalse(BrushVisibility.hiddenFolder(other).exists());
        assertFalse(new File(other.getParentFile(), "hidden-from-sai.importing").exists());
        assertEquals("other prefs", read(other, "settings2.ssd"));
    }
}

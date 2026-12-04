package com.winlator.saipen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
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
}

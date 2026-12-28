package com.winlator.saipen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SaiLocatorTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File mkdirs(File base, String rel) {
        File d = new File(base, rel);
        d.mkdirs();
        return d;
    }

    private File touch(File dir, String name) throws IOException {
        File f = new File(dir, name);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[] {1});
        return f;
    }

    /** A SAI folder as its zip unpacks: sai2.exe, sai2.ini, init/... */
    private File sai(File base, String rel) throws IOException {
        File d = mkdirs(base, rel);
        touch(d, "sai2.exe");
        touch(d, "sai2.ini");
        touch(d, "init/papertex/paper.bmp");
        return d;
    }

    /** A Windows program's first bytes: "MZ", the PE header at 0x80, its Machine field. */
    private static byte[] pe(int machine) {
        byte[] b = new byte[0x100];
        b[0] = 'M'; b[1] = 'Z';
        b[0x3C] = (byte) 0x80;
        b[0x80] = 'P'; b[0x81] = 'E';
        b[0x84] = (byte) machine; b[0x85] = (byte) (machine >> 8);
        return b;
    }

    @Test
    public void tellsA32BitSaiFromA64BitOne() throws IOException {
        File d = tmp.getRoot();
        File x64 = new File(d, "a64.exe"), x86 = new File(d, "a32.exe"), junk = new File(d, "junk.exe");
        Files.write(x64.toPath(), pe(0x8664));
        Files.write(x86.toPath(), pe(0x14C));
        Files.write(junk.toPath(), new byte[] {1, 2, 3});
        assertEquals(64, SaiLocator.exeBits(x64));
        assertEquals(32, SaiLocator.exeBits(x86));
        assertEquals("not a program", 0, SaiLocator.exeBits(junk));
        assertEquals("no file", 0, SaiLocator.exeBits(new File(d, "none.exe")));
    }

    /** pe(0x8664) built at that second (seconds since 1970, UTC). */
    private static byte[] built(long seconds) {
        byte[] b = pe(0x8664);
        for (int i = 0; i < 4; i++) b[0x88 + i] = (byte) (seconds >> (8 * i));
        return b;
    }

    @Test
    public void theDaySaiWasBuiltIsJapans() throws IOException {
        File exe = new File(tmp.getRoot(), "sai2.exe");
        Files.write(exe.toPath(), built(java.time.Instant.parse("2026-10-18T16:00:00Z").getEpochSecond()));
        assertEquals("01:00 on the 19th in Japan", 20261019, SaiLocator.buildDay(exe));
        Files.write(exe.toPath(), built(java.time.Instant.parse("2020-05-12T03:00:00Z").getEpochSecond()));
        assertEquals(20200512, SaiLocator.buildDay(exe));
        Files.write(exe.toPath(), built(0));
        assertEquals("no date in it", 0, SaiLocator.buildDay(exe));
        Files.write(exe.toPath(), new byte[] {1, 2, 3});
        assertEquals("not a program", 0, SaiLocator.buildDay(exe));
        assertEquals("no file", 0, SaiLocator.buildDay(new File(tmp.getRoot(), "none.exe")));
    }

    @Test
    public void aSaiFrom2026WinsOverAnOldOneCopiedLater() throws IOException {
        File root = tmp.getRoot();
        File good = sai(root, "Download/sai2-new"), old = sai(root, "Download/sai2-old");
        Files.write(new File(good, "sai2.exe").toPath(), built(java.time.Instant.parse("2026-12-06T03:00:00Z").getEpochSecond()));
        Files.write(new File(old, "sai2.exe").toPath(), built(java.time.Instant.parse("2020-05-12T03:00:00Z").getEpochSecond()));
        new File(good, "sai2.exe").setLastModified(1_000_000_000L);
        new File(old, "sai2.exe").setLastModified(2_000_000_000L);   /* came later */
        SaiLocator.Found best = SaiLocator.best(SaiLocator.scan(root, 4));
        assertEquals(good, best.dir);
        assertFalse(best.isOld());
        /* the old one alone is still used, only marked */
        SaiLocator.Found only = SaiLocator.best(SaiLocator.scan(old, 0));
        assertEquals(old, only.dir);
        assertTrue(only.isOld());
    }

    @Test
    public void the64BitSaiWinsOverANewer32BitOne() throws IOException {
        File root = tmp.getRoot();
        File s64 = sai(root, "Download/sai2-64bit");
        File s32 = sai(root, "Download/sai2-32bit");
        Files.write(new File(s64, "sai2.exe").toPath(), pe(0x8664));
        Files.write(new File(s32, "sai2.exe").toPath(), pe(0x14C));
        new File(s64, "sai2.exe").setLastModified(1_000_000_000L);
        new File(s32, "sai2.exe").setLastModified(2_000_000_000L);   /* newer */
        SaiLocator.Found best = SaiLocator.best(SaiLocator.scan(root, 4));
        assertEquals(s64, best.dir);
        assertFalse(best.is32Bit());
    }

    @Test
    public void theLicenceNumberIsNeverShownOutsideTheSpoiler() {
        assertEquals("sai-••••••••.slc", SaiLocator.maskedLicenceName("sai-000123456789.slc"));
        assertFalse(SaiLocator.maskedLicenceName("sai-000123456789.slc").contains("0001"));
        assertEquals("a name without a number: hidden whole", "••••••••", SaiLocator.maskedLicenceName("mine.slc"));
    }

    @Test
    public void theLicenceNumberIsWhatHidesBehindTheSpoiler() {
        String line = "SAI licence: sai-000123456789.slc";
        int[] r = SaiLocator.licenceNumberRange(line, "sai-000123456789.slc");
        assertEquals("000123456789", line.substring(r[0], r[1]));
        /* a name without a number: all of it */
        String other = "SAI licence: mine.slc";
        int[] all = SaiLocator.licenceNumberRange(other, "mine.slc");
        assertEquals("mine.slc", other.substring(all[0], all[1]));
        /* Russian line, same name */
        String ru = "Лицензия SAI: sai-000123456789.slc";
        int[] r2 = SaiLocator.licenceNumberRange(ru, "sai-000123456789.slc");
        assertEquals("000123456789", ru.substring(r2[0], r2[1]));
        assertEquals(-1, SaiLocator.licenceNumberRange(line, "elsewhere.slc")[0]);
        assertEquals(-1, SaiLocator.licenceNumberRange(line, null)[0]);
    }

    @Test
    public void findsAWholeSaiFolderInsideTelegramDownloads() throws Exception {
        File root = tmp.getRoot();
        File dir = sai(root, "Download/Telegram/sai2-Alpha-20261019-64bit-en");
        List<SaiLocator.Found> found = SaiLocator.scan(root, 4);
        assertEquals(1, found.size());
        assertEquals(dir, found.get(0).dir);
        assertTrue(found.get(0).complete);
        assertEquals(new File(dir, "sai2.exe"), found.get(0).exe());
    }

    @Test
    public void anExeWithoutItsFolderIsIncomplete() throws Exception {
        /* what came over Telegram on 2026-11-18: sai2.exe alone, and SAI
         * stopped with a dialog listing sai2.ini and init\papertex... */
        File root = tmp.getRoot();
        touch(mkdirs(root, "Download/Telegram"), "sai2.exe");
        List<SaiLocator.Found> found = SaiLocator.scan(root, 4);
        assertEquals(1, found.size());
        assertFalse(found.get(0).complete);
    }

    @Test
    public void lettersCaseDoesNotMatter() throws Exception {
        File d = mkdirs(tmp.getRoot(), "Download/SAI");
        touch(d, "SAI2.EXE");
        touch(d, "Sai2.Ini");
        touch(d, "Init/brushtex/x.bmp");
        List<SaiLocator.Found> found = SaiLocator.scan(tmp.getRoot(), 4);
        assertEquals(1, found.size());
        assertTrue(found.get(0).complete);
        assertEquals("SAI2.EXE", found.get(0).exe().getName());
    }

    @Test
    public void aWholeFolderBeatsANewerLoneExe() throws Exception {
        File root = tmp.getRoot();
        File whole = sai(root, "Download/sai2-old");
        File lone = touch(mkdirs(root, "Download/Telegram"), "sai2.exe");
        new File(whole, "sai2.exe").setLastModified(1_000_000_000_000L);
        lone.setLastModified(1_700_000_000_000L);
        assertEquals(whole, SaiLocator.best(SaiLocator.scan(root, 4)).dir);
    }

    @Test
    public void amongWholeFoldersTheNewestExeWins() throws Exception {
        File root = tmp.getRoot();
        File older = sai(root, "Download/sai2-20260702b-64bit-en");
        File newer = sai(root, "Documents/sai2-Alpha-20261019-64bit-en");
        new File(older, "sai2.exe").setLastModified(1_600_000_000_000L);
        new File(newer, "sai2.exe").setLastModified(1_700_000_000_000L);
        assertEquals(newer, SaiLocator.best(SaiLocator.scan(root, 4)).dir);
    }

    @Test
    public void bestOfNothingIsNull() {
        assertNull(SaiLocator.best(SaiLocator.scan(tmp.getRoot(), 4)));
    }

    @Test
    public void hiddenAppDataPhotosAndDeepFoldersAreNotWalked() throws Exception {
        File root = tmp.getRoot();
        sai(root, "Android/data/x");
        sai(root, ".hidden/sai");
        sai(root, "DCIM/sai");
        sai(root, "a/b/c/d/e/sai");          /* 6 levels: below maxDepth 4 */
        assertEquals(0, SaiLocator.scan(root, 4).size());
        sai(root, "a/b/c/sai");              /* 4 levels: found */
        assertEquals(1, SaiLocator.scan(root, 4).size());
    }

    @Test
    public void findsWhatNewerTelegramSavesUnderAndroidMedia() throws Exception {
        File root = tmp.getRoot();
        File dir = sai(root, "Android/media/org.telegram.messenger/Telegram/Telegram Documents/sai2-x");
        /* too deep for the walk from the storage root... */
        assertEquals(0, SaiLocator.scan(root, 4).size());
        /* ...so the launcher walks Android/media on its own */
        List<SaiLocator.Found> found = SaiLocator.scan(new File(root, "Android/media"), 4);
        assertEquals(1, found.size());
        assertEquals(dir, found.get(0).dir);
    }

    @Test
    public void findsSaiZipsButNotOtherZips() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        touch(dl, "sai2-Alpha-20261019-64bit-en.zip");
        touch(dl, "photos.zip");
        List<File> zips = SaiLocator.zips(tmp.getRoot(), 4);
        assertEquals(1, zips.size());
        assertEquals("sai2-Alpha-20261019-64bit-en.zip", zips.get(0).getName());
    }

    private File zip(File dir, String name, String... entries) throws IOException {
        File z = new File(dir, name);
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(z))) {
            for (String e : entries) {
                out.putNextEntry(new ZipEntry(e));
                if (!e.endsWith("/")) out.write(new byte[] {7});
                out.closeEntry();
            }
        }
        return z;
    }

    @Test
    public void unzipsSaiIntoItsOwnFolder() throws Exception {
        /* SAI's own zip has no folder inside */
        File dl = mkdirs(tmp.getRoot(), "Download");
        File z = zip(dl, "sai2-Alpha-20261019-64bit-en.zip",
                     "sai2.exe", "sai2.ini", "init/", "init/papertex/paper.bmp");
        File dest = SaiLocator.unzipNextToIt(z);
        assertEquals(new File(dl, "sai2-Alpha-20261019-64bit-en"), dest);
        assertTrue(SaiLocator.isComplete(dest));
        assertTrue(new File(dest, "init/papertex/paper.bmp").isFile());
        /* nothing landed loose next to the zip */
        assertFalse(new File(dl, "sai2.exe").exists());
        /* a second time does not mix into the first folder */
        assertEquals(new File(dl, "sai2-Alpha-20261019-64bit-en (2)"), SaiLocator.unzipNextToIt(z));
    }

    @Test
    public void anEntryThatClimbsOutStopsTheUnpacking() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        File z = zip(dl, "sai2-evil.zip", "sai2.exe", "../outside.txt");
        try {
            SaiLocator.unzipNextToIt(z);
            fail("unpacked an entry outside its folder");
        }
        catch (IOException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("outside"));
        }
        assertFalse(new File(dl, "outside.txt").exists());
    }

    @Test
    public void pickerFoldersBecomePaths() {
        String primary = "/storage/emulated/0";
        assertEquals("/storage/emulated/0/Download/Telegram/sai2",
                     SaiLocator.treeDocIdToPath("primary:Download/Telegram/sai2", primary));
        assertEquals("/storage/emulated/0", SaiLocator.treeDocIdToPath("primary:", primary));
        assertEquals("/storage/1A2B-3C4D/SAI", SaiLocator.treeDocIdToPath("1A2B-3C4D:SAI", primary));
        assertNull("a cloud folder has no path", SaiLocator.treeDocIdToPath("acc=1;doc=encoded=abc", primary));
        assertNull(SaiLocator.treeDocIdToPath("nocolon", primary));
        assertNull(SaiLocator.treeDocIdToPath(null, primary));
    }

    @Test
    public void wineScreenHasTheDisplaysProportions() {
        assertEquals("1200x720", SaiLocator.wineScreenSize(2000, 1200, 720));   /* Galaxy Tab S6 Lite */
        assertEquals("1200x720", SaiLocator.wineScreenSize(1200, 2000, 720));   /* held upright */
        assertEquals("1560x720", SaiLocator.wineScreenSize(3120, 1440, 720));   /* Galaxy S24 Ultra */
        assertEquals("1152x720", SaiLocator.wineScreenSize(2560, 1600, 720));   /* 16:10 */
        assertEquals("1282x720", SaiLocator.wineScreenSize(1366, 768, 720));    /* odd width made even */
        assertEquals("1280x720", SaiLocator.wineScreenSize(0, 0, 720));         /* unknown: 16:9 */
    }

    @Test
    public void screenHeightsNeverExceedTheDisplay() {
        /* Galaxy Tab S6 Lite: 1200 lines; 1200 is one Wine pixel per screen pixel */
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1200}, SaiLocator.screenHeights(1200)));
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1080}, SaiLocator.screenHeights(1080)));
        assertTrue(java.util.Arrays.equals(new int[] {720, 800}, SaiLocator.screenHeights(800)));
        assertTrue(java.util.Arrays.equals(new int[] {720}, SaiLocator.screenHeights(720)));
        assertTrue(java.util.Arrays.equals(new int[] {600}, SaiLocator.screenHeights(600)));
        /* clearly more than 1200: that too (issue #15, Galaxy Tab S11 and Ugee UT3; a 1440p phone) */
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1200, 1600}, SaiLocator.screenHeights(1600)));
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1200, 1440}, SaiLocator.screenHeights(1440)));
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1200, 1848}, SaiLocator.screenHeights(1848)));
        /* a little more: 1200 would be next to the same */
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1280}, SaiLocator.screenHeights(1280)));
        assertTrue(java.util.Arrays.equals(new int[] {720, 900, 1201}, SaiLocator.screenHeights(1201)));
        assertEquals("the default stays the display's own", 1600, SaiLocator.defaultScreenHeight(1600));
        assertEquals("1800x1200", SaiLocator.wineScreenSize(2400, 1600, 1200));
        assertEquals("1920x1200", SaiLocator.wineScreenSize(2560, 1600, 1200));
        /* and the default: the display's own, the sharpest */
        assertEquals(1200, SaiLocator.defaultScreenHeight(1200));
        assertEquals(800, SaiLocator.defaultScreenHeight(800));
        assertEquals(600, SaiLocator.defaultScreenHeight(600));
        assertEquals(1, SaiLocator.defaultScreenHeight(0));
        /* with the display's shape: 1930x1200 at 900 lines */
        assertEquals("1448x900", SaiLocator.wineScreenSize(1930, 1200, 900));
        assertEquals("1930x1200", SaiLocator.wineScreenSize(1930, 1200, 1200));
    }

    @Test
    public void drivesPutSaiFirst() {
        /* Winlator's format (Container.drivesIterator): letter, colon, path,
         * and the path runs to the next letter-colon. S: first, so a SAI
         * folder inside Download maps to S:, not to D:\... */
        assertEquals("S:/storage/emulated/0/Download/Telegram/sai 2"
                     + "D:/storage/emulated/0/Download"
                     + "E:/data/data/sai.penpress/storage",
                     SaiLocator.drives("/storage/emulated/0/Download/Telegram/sai 2",
                                       "/storage/emulated/0/Download",
                                       "/data/data/sai.penpress/storage"));
    }

    @Test
    public void drivesWithDrawingsAddsF() {
        assertEquals("S:/sai"
                     + "D:/download"
                     + "E:/internal"
                     + "F:/documents/SAI Drawings",
                     SaiLocator.drives("/sai", "/download", "/internal",
                                       "/documents/SAI Drawings"));
    }

    @Test
    public void sdCardsAndUsbDrivesGetHOnwards() {
        String base = SaiLocator.drives("/sai", "/d", "/e", "/f", "/g");
        assertEquals(base + "H:/storage/1234-ABCDI:/storage/5678-EF01",
                     SaiLocator.drives("/sai", "/d", "/e", "/f", "/g",
                                       java.util.Arrays.asList("/storage/1234-ABCD", "/storage/5678-EF01")));
        assertEquals(base, SaiLocator.drives("/sai", "/d", "/e", "/f", "/g", java.util.Collections.emptyList()));
        assertEquals(base, SaiLocator.drives("/sai", "/d", "/e", "/f", "/g", null));
        java.util.List<String> many = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) many.add("/storage/v" + i);
        String all = SaiLocator.drives("/sai", "/d", "/e", "/f", "/g", many);
        assertTrue(all.endsWith("Z:/storage/v18"));        // H..Z is 19 letters, no more
    }

    @Test
    public void drivesWithTheGalleryAddG() {
        assertEquals("S:/saiD:/downloadE:/storage/emulated/0F:/documents/SAI DrawingsG:/data/data/sai.penpress/gallery",
                     SaiLocator.drives("/sai", "/download", "/storage/emulated/0",
                                       "/documents/SAI Drawings", "/data/data/sai.penpress/gallery"));
    }

    /** G: shows the device's photos: links to DCIM and Pictures, made once,
     *  put right if they point elsewhere, and never over a real folder. */
    @Test
    public void theGalleryLinksToDcimAndPictures() throws Exception {
        java.io.File storage = tmp.newFolder("storage"), gallery = new java.io.File(tmp.getRoot(), "gallery");
        new java.io.File(storage, "DCIM/Camera").mkdirs();
        new java.io.File(storage, "Pictures").mkdirs();
        java.nio.file.Files.write(new java.io.File(storage, "DCIM/Camera/a.jpg").toPath(), new byte[] {1});
        assertEquals(java.util.Arrays.asList("DCIM", "Pictures"), SaiLocator.galleryLinks(gallery, storage));
        assertTrue("a photo is seen through G:", new java.io.File(gallery, "DCIM/Camera/a.jpg").isFile());
        assertEquals("twice is the same", java.util.Arrays.asList("DCIM", "Pictures"), SaiLocator.galleryLinks(gallery, storage));

        java.io.File other = tmp.newFolder("other");
        new java.io.File(other, "DCIM").mkdirs();
        java.io.File link = new java.io.File(gallery, "DCIM");
        java.nio.file.Files.delete(link.toPath());
        java.nio.file.Files.createSymbolicLink(link.toPath(), new java.io.File(other, "DCIM").toPath());
        SaiLocator.galleryLinks(gallery, storage);
        assertEquals("a wrong link is put right", new java.io.File(storage, "DCIM").toPath(),
                     java.nio.file.Files.readSymbolicLink(link.toPath()));

        java.io.File g2 = tmp.newFolder("g2");
        new java.io.File(g2, "Pictures").mkdirs();
        java.nio.file.Files.write(new java.io.File(g2, "Pictures/mine.png").toPath(), new byte[] {2});
        assertEquals(java.util.Arrays.asList("DCIM"), SaiLocator.galleryLinks(g2, storage));
        assertTrue("a real folder is left alone", new java.io.File(g2, "Pictures/mine.png").isFile());

        java.io.File bare = tmp.newFolder("bare"), g3 = new java.io.File(tmp.getRoot(), "g3");
        assertTrue("no DCIM, no Pictures: no links", SaiLocator.galleryLinks(g3, bare).isEmpty());
    }

    @Test
    public void startsSaiByItselfOnlyWhenOpenedFromTheIcon() {
        assertTrue(SaiLocator.shouldAutoLaunch(true, false, false, true));
        /* THE TRAP: Winlator restarts the app when SAI exits; starting SAI
         * again then would make closing SAI open SAI */
        assertFalse(SaiLocator.shouldAutoLaunch(true, true, false, true));
        assertFalse(SaiLocator.shouldAutoLaunch(true, false, true, true));
        assertFalse(SaiLocator.shouldAutoLaunch(false, false, false, true));
        assertFalse("SAI not found yet", SaiLocator.shouldAutoLaunch(true, false, false, false));
    }

    @Test
    public void theNewestLicenceCertificateWins() throws Exception {
        /* the Mac's certificate (old System ID) and the tablet's new one */
        File root = tmp.getRoot();
        File saiDir = sai(root, "Download/Telegram/sai2");
        File mac = touch(saiDir, "sai-000123456789.slc");
        File tablet = touch(mkdirs(root, "Download"), "SAI-TABLET.SLC");
        mac.setLastModified(1_600_000_000_000L);
        tablet.setLastModified(1_700_000_000_000L);
        assertEquals(tablet, SaiLocator.newestLicence(
            java.util.Arrays.asList(saiDir, new File(root, "Download")), 2));
        assertNull(SaiLocator.newestLicence(java.util.Arrays.asList(mkdirs(root, "empty")), 2));
    }

    @Test
    public void aLicenceGoesWhereSaiV2ReadsIt() throws Exception {
        File slc = touch(mkdirs(tmp.getRoot(), "Download"), "sai-1.slc");
        Files.write(slc.toPath(), new byte[] {1, 2, 3});
        File saiV2 = new File(tmp.getRoot(), "drive_c/users/xuser/Documents/SYSTEMAX Software Development/SAIv2");
        assertTrue("written", SaiLocator.installLicence(slc, saiV2));
        assertTrue(java.util.Arrays.equals(new byte[] {1, 2, 3}, Files.readAllBytes(new File(saiV2, "sai-1.slc").toPath())));
        /* every start of SAI calls it again: no rewrite of the same bytes */
        assertFalse("unchanged", SaiLocator.installLicence(slc, saiV2));
        Files.write(slc.toPath(), new byte[] {9});
        assertTrue("a new certificate replaces the old", SaiLocator.installLicence(slc, saiV2));
    }

    @Test
    public void removingTheLicenceTakesItFromSaiOnly() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        File slc = touch(dl, "sai-1.slc");
        Files.write(slc.toPath(), new byte[] {1, 2, 3});
        File saiV2 = new File(tmp.getRoot(), "drive_c/users/xuser/Documents/SYSTEMAX Software Development/SAIv2");
        SaiLocator.installLicence(slc, saiV2);
        File other = touch(saiV2, "sai-settings.ini");
        assertEquals(1, SaiLocator.installedLicences(saiV2).size());
        assertEquals("one removed", 1, SaiLocator.removeLicences(saiV2));
        assertTrue("none left where SAI reads it", SaiLocator.installedLicences(saiV2).isEmpty());
        assertTrue("the file in Downloads stays", slc.isFile());
        assertTrue("SAI's other files stay", other.isFile());
        assertEquals("nothing to remove twice", 0, SaiLocator.removeLicences(saiV2));
        assertEquals("no SAI folder yet", 0, SaiLocator.removeLicences(new File(tmp.getRoot(), "none")));
    }

    @Test
    public void onlyASlcWithSaiInItsNameIsTakenByItself() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        File sai = touch(dl, "sai-000123456789.slc");
        File other = touch(dl, "backup.slc");                /* newer, but not SAI's by name */
        sai.setLastModified(1_600_000_000_000L);
        other.setLastModified(1_700_000_000_000L);
        assertEquals(sai, SaiLocator.newestLicence(java.util.Arrays.asList(dl), 2));
    }

    @Test
    public void aPickedFileMustBeACertificate() throws Exception {
        File saiV2 = new File(tmp.getRoot(), "SAIv2");
        /* by hand any .slc is fine, whatever its name */
        assertTrue(SaiLocator.installLicence(new byte[128], "my-licence.SLC", saiV2));
        for (Object[] bad : new Object[][] {
                {new byte[128], "photo.jpg"},
                {new byte[0], "sai-1.slc"},
                {new byte[SaiLocator.MAX_LICENCE_BYTES + 1], "sai-1.slc"}}) {
            try {
                SaiLocator.installLicence((byte[]) bad[0], (String) bad[1], saiV2);
                fail("took " + bad[1] + " of " + ((byte[]) bad[0]).length + " bytes");
            }
            catch (IOException expected) {
                assertTrue(expected.getMessage().contains("licence certificate"));
            }
        }
        assertEquals(1, SaiLocator.installedLicences(saiV2).size());
    }

    @Test
    public void aNewCertificateReplacesTheOldOne() throws Exception {
        /* THE TRAP: the Mac's certificate (another System ID) left next to
         * the tablet's could be the one SAI reads: trial mode again */
        File saiV2 = mkdirs(tmp.getRoot(), "SAIv2");
        Files.write(new File(saiV2, "sai-mac.slc").toPath(), new byte[] {1});
        assertTrue(SaiLocator.installLicence(new byte[] {2}, "sai-tablet.slc", saiV2));
        List<File> left = SaiLocator.installedLicences(saiV2);
        assertEquals(1, left.size());
        assertEquals("sai-tablet.slc", left.get(0).getName());
        /* other files of SAI's folder stay */
        File settings = mkdirs(saiV2, "settings");
        Files.write(new File(saiV2, "notes.txt").toPath(), new byte[] {3});
        SaiLocator.installLicence(new byte[] {4}, "sai-new.slc", saiV2);
        assertTrue(settings.isDirectory());
        assertTrue(new File(saiV2, "notes.txt").isFile());
    }

    @Test
    public void anOlderDownloadDoesNotThrowOutAPickedLicence() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        File saiV2 = new File(tmp.getRoot(), "SAIv2");
        File macOne = touch(dl, "sai-mac.slc");
        macOne.setLastModified(1_600_000_000_000L);
        /* picked by hand later: its copy is newer than the Mac file */
        SaiLocator.installLicence(new byte[] {7}, "chosen.slc", saiV2);
        new File(saiV2, "chosen.slc").setLastModified(1_650_000_000_000L);
        assertFalse(SaiLocator.autoInstallLicence(macOne, saiV2));
        assertEquals("chosen.slc", SaiLocator.installedLicences(saiV2).get(0).getName());

        /* a certificate downloaded after that does replace it */
        File fresh = touch(dl, "sai-tablet.slc");
        fresh.setLastModified(1_700_000_000_000L);
        assertTrue(SaiLocator.autoInstallLicence(fresh, saiV2));
        assertEquals("sai-tablet.slc", SaiLocator.installedLicences(saiV2).get(0).getName());
        /* and the same file found again at the next start is left alone */
        new File(saiV2, "sai-tablet.slc").setLastModified(1_710_000_000_000L);
        assertFalse(SaiLocator.autoInstallLicence(fresh, saiV2));
    }

    @Test
    public void theFirstCertificateIsTakenByItself() throws Exception {
        File slc = touch(mkdirs(tmp.getRoot(), "Download"), "sai-000123456789.slc");
        File saiV2 = new File(tmp.getRoot(), "SAIv2");
        assertTrue(SaiLocator.autoInstallLicence(slc, saiV2));
        assertFalse(SaiLocator.autoInstallLicence(null, saiV2));
    }

    @Test
    public void aPathInThePickedNameStaysOut() throws Exception {
        File saiV2 = new File(tmp.getRoot(), "a/SAIv2");
        SaiLocator.installLicence(new byte[] {1}, "../../evil-sai.slc", saiV2);
        assertTrue(new File(saiV2, "evil-sai.slc").isFile());
        assertFalse(new File(tmp.getRoot(), "evil-sai.slc").exists());
    }

    @Test
    public void exeOfAFoundFolderKeepsItsRealName() throws Exception {
        File d = mkdirs(tmp.getRoot(), "Download/S");
        touch(d, "Sai2.exe");
        SaiLocator.Found f = SaiLocator.best(SaiLocator.scan(tmp.getRoot(), 4));
        assertNotNull(f);
        assertEquals("Sai2.exe", f.exe().getName());
    }

    /** sai(): a complete SAI whose sai2.exe has this time. */
    private File saiAt(File base, String rel, long time) throws IOException {
        File d = sai(base, rel);
        new File(d, "sai2.exe").setLastModified(time);
        return d;
    }

    @Test
    public void severalSaisAreListedNewestFirstAndCompleteOnly() throws IOException {
        File root = tmp.getRoot();
        saiAt(root, "old", 1_000_000_000L);
        saiAt(root, "new", 3_000_000_000L);
        touch(mkdirs(root, "broken"), "sai2.exe");
        List<SaiLocator.Found> list = SaiLocator.completeNewestFirst(SaiLocator.scan(root, 4));
        assertEquals(2, list.size());
        assertEquals("new", list.get(0).dir.getName());
        assertEquals("old", list.get(1).dir.getName());
    }

    @Test
    public void aSaiReachedByTwoScansIsListedOnce() throws IOException {
        File root = tmp.getRoot();
        saiAt(root, "media/sai", 2_000_000_000L);
        List<SaiLocator.Found> found = new java.util.ArrayList<>(SaiLocator.scan(root, 4));
        found.addAll(SaiLocator.scan(new File(root, "media"), 4));
        assertEquals(1, SaiLocator.completeNewestFirst(found).size());
    }

    @Test public void the64bitZipComesBeforeThe32bitOne() throws IOException {
        File dl = mkdirs(tmp.getRoot(), "Download");
        touch(dl, "sai2-Alpha-20261120-32bit-en.zip");
        touch(dl, "sai2-Alpha-20261120-64bit-en.zip");
        List<File> z = SaiLocator.zips(tmp.getRoot(), 2);
        assertEquals("sai2-Alpha-20261120-64bit-en.zip", z.get(0).getName());
        assertEquals("sai2-Alpha-20261120-32bit-en.zip", z.get(1).getName());
    }

    /** A new install has its own System ID: a certificate from before it is
     *  for another computer and is not taken by itself; one downloaded after
     *  it is. */
    @Test
    public void aNewInstallTakesOnlyACertificateFromAfterIt() throws Exception {
        File dl = mkdirs(tmp.getRoot(), "Download");
        File old = touch(dl, "sai-000123456789.slc");
        old.setLastModified(1_600_000_000_000L);
        long installed = 1_700_000_000_000L;
        java.util.List<File> roots = java.util.Arrays.asList(dl);
        assertNull("only the old one", SaiLocator.newestLicence(roots, 2, installed));
        assertEquals("an old install takes it", old, SaiLocator.newestLicence(roots, 2, 0));
        File fresh = touch(mkdirs(dl, "new"), "sai-000123456789.slc");
        fresh.setLastModified(installed + 60_000);
        assertEquals(fresh, SaiLocator.newestLicence(roots, 2, installed));
        old.setLastModified(installed + 120_000);   /* the old one touched later is taken again */
        assertEquals(old, SaiLocator.newestLicence(roots, 2, installed));
    }

    /** A zip with a SAI in it, built that day; "" or "folder/" before each name. */
    private File saiZip(String rel, String folder, int machine, String day, boolean whole) throws IOException {
        File f = new File(tmp.getRoot(), rel);
        f.getParentFile().mkdirs();
        byte[] exe = built(java.time.Instant.parse(day + "T03:00:00Z").getEpochSecond());
        exe[0x84] = (byte) machine; exe[0x85] = (byte) (machine >> 8);
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            for (String n : whole ? new String[] {"history.txt", "init/papertex/a.bmp", "sai2.ini", "sai2.exe"} : new String[] {"sai2.exe"}) {
                z.putNextEntry(new ZipEntry(folder + n));
                z.write(n.equals("sai2.exe") ? exe : new byte[] {1});
                z.closeEntry();
            }
        }
        return f;
    }

    @Test
    public void readsWhichSaiIsInAZip() throws IOException {
        SaiLocator.Zipped z = SaiLocator.inZip(saiZip("sai2-a.zip", "", 0x8664, "2026-12-28", true));
        assertEquals(20261228, z.day);
        assertEquals(64, z.bits);
        z = SaiLocator.inZip(saiZip("sai2-b.zip", "SAI new/", 0x14C, "2026-12-01", true));
        assertEquals("in a folder of its own", 20261201, z.day);
        assertEquals(32, z.bits);
        assertNull("only the exe", SaiLocator.inZip(saiZip("sai2-c.zip", "", 0x8664, "2026-12-28", false)));
        assertNull("too deep", SaiLocator.inZip(saiZip("sai2-d.zip", "a/b/", 0x8664, "2026-12-28", true)));
        File whole = saiZip("sai2-e.zip", "", 0x8664, "2026-12-28", true), half = new File(tmp.getRoot(), "sai2-half.zip");
        byte[] all = Files.readAllBytes(whole.toPath());
        Files.write(half.toPath(), java.util.Arrays.copyOf(all, all.length / 2));
        assertNull("a download that isn't finished", SaiLocator.inZip(half));
        assertNull("no file", SaiLocator.inZip(new File(tmp.getRoot(), "none.zip")));
    }

    @Test
    public void listsTheZipsThatAreNotUnpackedYet() throws IOException {
        File dir = sai(tmp.getRoot(), "Download/mine");
        Files.write(new File(dir, "sai2.exe").toPath(), built(java.time.Instant.parse("2026-12-01T03:00:00Z").getEpochSecond()));
        List<File> zips = java.util.Arrays.asList(
            saiZip("Download/sai2-0601.zip", "", 0x8664, "2026-12-01", true),
            saiZip("Download/sai2-0616.zip", "", 0x8664, "2026-12-16", true),
            saiZip("Download/sai2-0628.zip", "", 0x8664, "2026-12-28", true),
            saiZip("Telegram/sai2-0628.zip", "", 0x8664, "2026-12-28", true));
        List<SaiLocator.Zipped> l = SaiLocator.notUnpacked(zips, SaiLocator.scan(tmp.getRoot(), 3));
        assertEquals("not the unpacked one, and each once", 2, l.size());
        assertEquals("newest first", 20261228, l.get(0).day);
        assertEquals(20261216, l.get(1).day);
    }

    @Test
    public void knowsSaiVer1() throws IOException {
        File root = tmp.getRoot();
        touch(root, "Download/sai2-notes.exe");
        touch(root, "Download/sai-2.exe");
        mkdirs(root, "Download/sai.exe");
        assertNull("nothing of Ver.1, a folder is no program", SaiLocator.ver1(root, 3));
        File setup = touch(root, "Download/sai-1.2.6-Beta.3-ful-en.exe");
        assertEquals(setup, SaiLocator.ver1(root, 3));
        assertTrue(setup.delete());
        File exe = touch(root, "Documents/PaintToolSAI/SAI.exe");
        assertEquals("the program itself, any case", exe, SaiLocator.ver1(root, 3));
    }

    @Test
    public void oneSearchFindsFoldersAndZips() throws IOException {
        File root = tmp.getRoot();
        File dir = sai(root, "Download/mine");
        File zip = saiZip("Download/Telegram/sai2-new.zip", "", 0x8664, "2026-12-28", true);
        touch(root, "Download/sai2-picture.png");
        mkdirs(root, "Download/sai2-folder.zip");
        List<SaiLocator.Found> found = new java.util.ArrayList<>();
        List<File> zips = new java.util.ArrayList<>();
        SaiLocator.search(root, 3, found, zips);
        assertEquals(1, found.size());
        assertEquals(dir, found.get(0).dir);
        assertEquals("a folder is no zip", java.util.Collections.singletonList(zip), zips);
    }

    @Test
    public void picturesAreNotAskedWhetherTheyAreFolders() throws IOException {
        File root = tmp.getRoot();
        sai(root, "Pictures/holiday.jpg");
        sai(root, "Pictures/my.sai2.folder");
        sai(root, "Pictures/png");
        List<String> names = new java.util.ArrayList<>();
        for (SaiLocator.Found f : SaiLocator.scan(root, 3)) names.add(f.dir.getName());
        java.util.Collections.sort(names);
        assertEquals("dots in a folder's name are fine", java.util.Arrays.asList("my.sai2.folder", "png"), names);
    }
}

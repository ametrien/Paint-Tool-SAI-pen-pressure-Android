package com.winlator.saipen;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Finds PaintTool SAI Ver.2 on the device, so the person only has to put it
 * somewhere (Download, Telegram, Documents...) and open SAI Pen.
 *
 * SAI needs its whole folder, not only sai2.exe: next to it sai2.ini and the
 * init folder (brushes, papers). With only the exe it stops at start with a
 * dialog listing init\papertex, init\blotmap... (seen on the tablet on
 * 2026-11-18, when only sai2.exe had come over Telegram). So a folder with
 * the exe but without them is reported as INCOMPLETE, and the screen says
 * what is missing instead of starting SAI into that dialog.
 *
 * No Android types: the JVM tests run it on the Mac with real folders.
 */
public final class SaiLocator {
    private SaiLocator() {}

    public static final String EXE = "sai2.exe";

    /** A folder that holds sai2.exe. */
    public static final class Found {
        public final File dir;
        /** sai2.ini and init/ are next to the exe: SAI can start */
        public final boolean complete;
        /** sai2.exe's time: the newest SAI wins when there are several */
        public final long modified;

        Found(File dir, boolean complete, long modified) {
            this.dir = dir;
            this.complete = complete;
            this.modified = modified;
        }

        public File exe() {
            File f = child(dir, EXE);
            return f != null ? f : new File(dir, EXE);
        }

        /** The 32-bit SAI: it does not start properly in SAI Pen. */
        public boolean is32Bit() {
            return exeBits(exe()) == 32;
        }

        /** A SAI from before 2026: it starts, but draws without pressure. */
        public boolean isOld() {
            return SaiVersion.state(buildDay(exe())) == SaiVersion.State.OLD;
        }
    }

    /**
     * 64 or 32 for a Windows program, from its own header (the PE "Machine"
     * field: 0x8664 is x86-64, 0x14C is 32-bit x86); 0 if it can't be read.
     *
     * Why: the 32-bit SAI 2 doesn't start properly here (a user on Reddit,
     * 2026-11-23, Galaxy Tab S8). Its zip is named "...32bit-en.zip", but the
     * folder inside can be renamed, so the exe itself is asked.
     */
    public static int exeBits(File exe) {
        return bits(peHeader(exe));
    }

    private static int bits(java.nio.ByteBuffer pe) {
        if (pe == null) return 0;
        int machine = Short.toUnsignedInt(pe.getShort(4));
        return machine == 0x8664 ? 64 : machine == 0x14C ? 32 : 0;
    }

    /**
     * The day a Windows program was built, 20261019, from its own header (the
     * PE "TimeDateStamp" field); 0 if it can't be read or can't be true.
     *
     * In Japan's time: SAI's builds are named after the day there. The day was
     * the same as the newest entry of the history.txt next to it in all seven
     * builds compared (2026-07-02 to 2026-12-06, on the Mac, 2026-12-28).
     * No SAI from before 2026 was at hand to compare.
     */
    public static int buildDay(File exe) {
        return day(peHeader(exe));
    }

    private static int day(java.nio.ByteBuffer pe) {
        if (pe == null) return 0;
        java.util.Calendar c = new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("GMT+9"), Locale.ROOT);
        c.setTimeInMillis(Integer.toUnsignedLong(pe.getInt(8)) * 1000);
        int year = c.get(java.util.Calendar.YEAR);
        /* no SAI Ver.2 is older: a field left empty (1970) says nothing */
        if (year < 2008) return 0;
        return year * 10000 + (c.get(java.util.Calendar.MONTH) + 1) * 100 + c.get(java.util.Calendar.DAY_OF_MONTH);
    }

    /** The first 12 bytes of a Windows program's PE header: "PE\0\0", the
     *  machine at 4, the build date at 8. Null if it is no such program. */
    private static java.nio.ByteBuffer peHeader(File exe) {
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(exe, "r")) {
            if (f.length() < 0x40 || f.read() != 'M' || f.read() != 'Z') return null;
            f.seek(0x3C);
            long pe = Integer.toUnsignedLong(Integer.reverseBytes(f.readInt()));
            byte[] head = new byte[12];
            if (pe + head.length > f.length()) return null;
            f.seek(pe);
            f.readFully(head);
            java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(head).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            return b.getInt(0) == 0x4550 ? b : null;   /* "PE\0\0" */
        } catch (IOException e) {
            return null;
        }
    }

    /** A SAI that is still in its zip. */
    public static final class Zipped {
        public final File zip;
        /** the day it was built (buildDay), 0 if not known */
        public final int day;
        /** 64, 32, or 0 if not known (exeBits) */
        public final int bits;

        Zipped(File zip, int day, int bits) {
            this.zip = zip;
            this.day = day;
            this.bits = bits;
        }
    }

    /**
     * Which SAI is in this zip, asked of the sai2.exe inside it: a zip can be
     * renamed like a folder. Null if there is no whole SAI in it (sai2.exe
     * with sai2.ini and init next to it, at the top or in one folder), or if
     * it can't be read, as with a download that isn't finished. Only reads.
     */
    public static Zipped inZip(File zip) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(zip)) {
            for (ZipEntry e : java.util.Collections.list(z.entries())) {
                String name = e.getName().toLowerCase(Locale.ROOT);
                String folder = name.substring(0, name.lastIndexOf('/') + 1);
                if (!name.equals(folder + EXE) || folder.indexOf('/') != folder.length() - 1) continue;
                boolean ini = false, init = false;
                for (ZipEntry o : java.util.Collections.list(z.entries())) {
                    String n = o.getName().toLowerCase(Locale.ROOT);
                    if (n.equals(folder + "sai2.ini")) ini = true;
                    if (n.startsWith(folder + "init/")) init = true;
                }
                if (!ini || !init) continue;
                java.nio.ByteBuffer pe;
                try (InputStream in = z.getInputStream(e)) {
                    pe = peHeader(in);
                }
                return new Zipped(zip, day(pe), bits(pe));
            }
        }
        catch (IOException | RuntimeException e) {
            return null;   /* no zip, or a broken one */
        }
        return null;
    }

    /** peHeader() from a stream, which can't jump: the header is near the
     *  start of a program, so its first 4 KB are enough. */
    private static java.nio.ByteBuffer peHeader(InputStream in) throws IOException {
        byte[] b = new byte[4096];
        int n = 0, r;
        while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
        if (n < 0x40 || b[0] != 'M' || b[1] != 'Z') return null;
        java.nio.ByteBuffer all = java.nio.ByteBuffer.wrap(b, 0, n).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        int pe = all.getInt(0x3C);
        if (pe < 0 || pe > n - 12 || all.getInt(pe) != 0x4550) return null;
        all.position(pe);
        return all.slice().order(java.nio.ByteOrder.LITTLE_ENDIAN);
    }

    /**
     * The zips with a SAI in them that is not unpacked yet: none built the
     * same day is among `folders`. Each SAI once, newest first.
     */
    public static List<Zipped> notUnpacked(List<File> zips, List<Found> folders) {
        java.util.Set<Integer> days = new java.util.HashSet<>();
        for (Found f : folders) days.add(buildDay(f.exe()) * 100 + exeBits(f.exe()));
        List<Zipped> out = new ArrayList<>();
        for (File f : zips) {
            Zipped z = inZip(f);
            if (z != null && z.day != 0 && days.add(z.day * 100 + z.bits)) out.add(z);
        }
        out.sort((a, b) -> Integer.compare(b.day, a.day));
        return out;
    }

    /**
     * SAI Ver.1 under root: its program sai.exe, or its installer as SYSTEMAX
     * names it (sai-1.2.6-Beta.3-ful-en.exe). Null if there is none. Their
     * page lists Ver.1 first, so it is easily taken by mistake, and Pen only
     * opens Ver.2.
     */
    public static File ver1(File root, int maxDepth) {
        File[] first = {null};
        walk(root, maxDepth, (dir, files) -> {
            if (first[0] != null) return;
            for (File f : files) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                if ((n.equals("sai.exe") || n.matches("sai-1\\.\\d.*\\.exe")) && f.isFile()) {
                    first[0] = f;
                    return;
                }
            }
        });
        return first[0];
    }

    /** Folder names never worth walking into: photo folders with thousands
     *  of entries. Android/data and Android/obb (other apps' private files,
     *  unreadable) are skipped too, but not Android/media: newer Telegram
     *  versions save received files under Android/media/org.telegram.messenger. */
    private static final String[] SKIP = {"dcim", "lost.dir"};

    /**
     * Walks root breadth-first, down to maxDepth levels below it, and returns
     * every folder that holds sai2.exe (any letter case: it came from
     * Windows). Hidden folders and SKIP are not entered.
     */
    public static List<Found> scan(File root, int maxDepth) {
        List<Found> out = new ArrayList<>();
        search(root, maxDepth, out, null);
        return out;
    }

    /**
     * scan() and zips() in one go: adds to `found` and `zips` (either may be
     * null). Going through the device twice took 25 s on a Tab S6 Lite with
     * 29,000 files (2026-12-28).
     */
    public static void search(File root, int maxDepth, List<Found> found, List<File> zips) {
        walk(root, maxDepth, (dir, files) -> {
            File exe = found == null ? null : child(files, EXE);
            if (exe != null && exe.isFile()) found.add(new Found(dir, isComplete(dir), exe.lastModified()));
            if (zips == null) return;
            for (File f : files) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                /* the name first: isFile() asks the storage, for every file */
                if (n.startsWith("sai2") && n.endsWith(".zip") && f.isFile()) zips.add(f);
            }
        });
    }

    /** sai2*.zip archives under root (SAI as downloaded from its site). */
    public static List<File> zips(File root, int maxDepth) {
        List<File> out = new ArrayList<>();
        search(root, maxDepth, null, out);
        /* SYSTEMAX offers both side by side (sai2-...-32bit-en.zip and
         * -64bit-en.zip): the 64bit one first, the 32bit one last */
        out.sort(java.util.Comparator.comparingInt(SaiLocator::zipRank));
        return out;
    }

    private static int zipRank(File zip) {
        String n = zip.getName().toLowerCase(Locale.ROOT);
        return n.contains("64bit") ? 0 : n.contains("32bit") ? 2 : 1;
    }

    /** sai2.ini and init/ next to the exe. */
    public static boolean isComplete(File dir) {
        File ini = child(dir, "sai2.ini");
        File init = child(dir, "init");
        return ini != null && ini.isFile() && init != null && init.isDirectory();
    }

    /** Complete folders first, then not 32-bit, then not from before 2026;
     *  among those the newest sai2.exe. Null if none. */
    public static Found best(List<Found> found) {
        Found best = null;
        int bestRank = -1;
        for (Found f : found) {
            int rank = (f.complete ? 4 : 0) + (f.is32Bit() ? 0 : 2) + (f.isOld() ? 0 : 1);
            if (rank > bestRank || (rank == bestRank && f.modified > best.modified)) {
                best = f;
                bestRank = rank;
            }
        }
        return best;
    }

    /**
     * The complete SAIs only, newest sai2.exe first, each folder once (the
     * storage scan and the Android/media scan can both reach one folder).
     * For the list the person picks from on "Change SAI…".
     */
    public static List<Found> completeNewestFirst(List<Found> found) {
        List<Found> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Found f : found) {
            if (f.complete && seen.add(f.dir.getAbsolutePath())) out.add(f);
        }
        out.sort((a, b) -> Long.compare(b.modified, a.modified));
        return out;
    }

    /**
     * The folder a "choose folder" picker (ACTION_OPEN_DOCUMENT_TREE) points
     * at, from its tree document id: "primary:Download/SAI" is under the
     * phone's own storage, "1A2B-3C4D:SAI" on a memory card. Null for
     * anything else (a cloud folder has no path Wine could use).
     */
    public static String treeDocIdToPath(String docId, String primaryRoot) {
        if (docId == null) return null;
        int colon = docId.indexOf(':');
        if (colon <= 0) return null;
        String volume = docId.substring(0, colon);
        String rel = docId.substring(colon + 1);
        String base;
        if (volume.equalsIgnoreCase("primary")) base = primaryRoot;
        else if (volume.matches("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}")) base = "/storage/" + volume;
        else return null;
        return rel.isEmpty() ? base : base + "/" + rel;
    }

    /**
     * The newest SAI licence certificate in these folders, walked maxDepth
     * levels down: a .slc file with "sai" in its name, as SYSTEMAX names
     * them (sai-000123456789.slc). Null if there is none. A .slc named
     * otherwise is still taken when the person picks it by hand.
     *
     * A certificate is made for one System ID, the one SAI shows in its
     * menu Other > System ID, and SAI in Wine on the tablet has its own.
     * SYSTEMAX's FAQ: a new computer needs no new licence, only a new
     * certificate downloaded for the new System ID with the same licence
     * number and password. That download is the newest .slc on the device.
     */
    public static File newestLicence(List<File> roots, int maxDepth) {
        return newestLicence(roots, maxDepth, 0);
    }

    /**
     * The same, but only a certificate changed after `notBefore` (ms): on a
     * new install SAI has a System ID of its own, so a certificate from
     * before it is for another computer (SAI ignores it: "not issued for
     * this computer"). 0 takes any.
     */
    public static File newestLicence(List<File> roots, int maxDepth, long notBefore) {
        File best = null;
        for (File root : roots) {
            List<File> found = new ArrayList<>();
            walk(root, maxDepth, (dir, files) -> {
                for (File f : files) {
                    if (isAutoLicenceName(f.getName()) && f.isFile()) found.add(f);
                }
            });
            for (File f : found) {
                if (notBefore > 0 && f.lastModified() <= notBefore) continue;
                if (best == null || f.lastModified() > best.lastModified()) best = f;
            }
        }
        return best;
    }

    /** A licence certificate is a small file: SAI's are 128 bytes. */
    public static final int MAX_LICENCE_BYTES = 64 * 1024;

    public static boolean isLicenceName(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(".slc");
    }

    /** A .slc that is SAI's for sure, to take without asking. */
    /**
     * The part of `line` to hide behind a spoiler: the licence number in the
     * certificate's name `name` (sai-000123456789.slc: the digits), or the
     * whole name when it has no run of 4 digits. {start, end} in `line`, or
     * {-1, -1} when the name is not in it.
     */
    /**
     * The licence file's name with its number hidden, for every place it is
     * shown outside the spoiler (a message, a dialog): "sai-••••••••.slc".
     * Screenshots of SAI Pen end up online, and the number is what
     * SYSTEMAX's certificate download needs (the owner, 2026-11-23).
     */
    public static String maskedLicenceName(String name) {
        int[] r = licenceNumberRange(name, name);
        if (r[0] < 0 || r[1] <= r[0]) return name;
        return name.substring(0, r[0]) + "••••••••" + name.substring(r[1]);
    }

    public static int[] licenceNumberRange(String line, String name) {
        int at = name == null || name.isEmpty() ? -1 : line.indexOf(name);
        if (at < 0) return new int[] {-1, -1};
        int bestStart = -1, bestLen = 0;
        for (int i = 0; i < name.length(); ) {
            if (!Character.isDigit(name.charAt(i))) {
                i++;
                continue;
            }
            int j = i;
            while (j < name.length() && Character.isDigit(name.charAt(j))) j++;
            if (j - i > bestLen) {
                bestStart = i;
                bestLen = j - i;
            }
            i = j;
        }
        if (bestLen < 4) return new int[] {at, at + name.length()};
        return new int[] {at + bestStart, at + bestStart + bestLen};
    }

    public static boolean isAutoLicenceName(String name) {
        return isLicenceName(name) && name.toLowerCase(Locale.ROOT).contains("sai");
    }

    /**
     * Copies a licence certificate where SAI Ver.2 looks for it: the folder
     * SYSTEMAX names, Documents\\SYSTEMAX Software Development\\SAIv2 (the one
     * with "error" and "settings"), here inside the Wine prefix. Returns true
     * when it wrote the file, false when the same bytes were already there.
     */
    public static boolean installLicence(File slc, File saiV2Dir) throws IOException {
        return installLicence(java.nio.file.Files.readAllBytes(slc.toPath()), slc.getName(), saiV2Dir);
    }

    /**
     * The same from a file the person picked (the picker gives bytes and a
     * name, no path). Refuses anything that is not a .slc of a sane size.
     *
     * THE TRAP: only ONE certificate stays in the folder. A certificate is
     * made for one System ID; an older one for another device (the Mac's, say)
     * left next to the right one could be the one SAI reads, and SAI would
     * stay in trial mode. Only .slc files in that folder are removed, and only
     * copies this app put there: the person's own files are not touched.
     */
    public static boolean installLicence(byte[] bytes, String name, File saiV2Dir) throws IOException {
        if (!isLicenceName(name)) throw new IOException("not a SAI licence certificate (.slc): " + name);
        if (bytes.length == 0 || bytes.length > MAX_LICENCE_BYTES) {
            throw new IOException("not a SAI licence certificate (" + bytes.length + " bytes)");
        }
        File target = new File(saiV2Dir, new File(name).getName());
        boolean same = target.isFile()
            && java.util.Arrays.equals(bytes, java.nio.file.Files.readAllBytes(target.toPath()));
        for (File old : installedLicences(saiV2Dir)) {
            if (!old.getName().equals(target.getName())) old.delete();
        }
        if (same) return false;
        if (!saiV2Dir.isDirectory() && !saiV2Dir.mkdirs()) throw new IOException("cannot create " + saiV2Dir);
        java.nio.file.Files.write(target.toPath(), bytes);
        return true;
    }

    /**
     * The automatic pickup at each start: installs `found` (newestLicence())
     * unless a certificate is in SAI's folder already that is at least as
     * new. Returns true when it installed.
     *
     * THE TRAP: installLicence() keeps one certificate only, so taking the
     * newest sai*.slc of Downloads every time would throw out one the person
     * picked by hand from elsewhere, as soon as an older file (the Mac's,
     * say) sits in Downloads. Our copy's time is when it was installed, so
     * only a file that came AFTER that replaces it.
     */
    public static boolean autoInstallLicence(File found, File saiV2Dir) throws IOException {
        if (found == null) return false;
        long newestInstalled = 0;
        for (File f : installedLicences(saiV2Dir)) newestInstalled = Math.max(newestInstalled, f.lastModified());
        if (newestInstalled > 0 && found.lastModified() <= newestInstalled) return false;
        return installLicence(found, saiV2Dir);
    }

    /** The certificates SAI will find in its folder. */
    /** Takes every certificate out of where SAI reads it; the file it came
     *  from (in Downloads, say) is not touched. How many were removed. */
    public static int removeLicences(File saiV2Dir) {
        int n = 0;
        for (File f : installedLicences(saiV2Dir)) if (f.delete()) n++;
        return n;
    }

    public static List<File> installedLicences(File saiV2Dir) {
        List<File> out = new ArrayList<>();
        File[] files = saiV2Dir.listFiles();
        if (files == null) return out;
        for (File f : files) if (f.isFile() && isLicenceName(f.getName())) out.add(f);
        return out;
    }

    /**
     * Unpacks a SAI zip next to itself, into a new folder named after the
     * zip ("sai2-Alpha-20261019-64bit-en"), because SAI's own zips have no
     * folder inside: their files would land loose among everything else.
     * Returns the new folder.
     *
     * THE TRAP: an entry named "../x" or "/x" would write outside that
     * folder. Such an entry stops the unpacking.
     */
    public static File unzipNextToIt(File zip) throws IOException {
        String base = zip.getName();
        if (base.toLowerCase(Locale.ROOT).endsWith(".zip")) base = base.substring(0, base.length() - 4);
        File parent = zip.getAbsoluteFile().getParentFile();
        File dest = new File(parent, base);
        for (int i = 2; dest.exists(); i++) dest = new File(parent, base + " (" + i + ")");
        if (!dest.mkdirs()) throw new IOException("cannot create " + dest);
        String destPath = dest.getCanonicalPath() + File.separator;
        byte[] buf = new byte[64 * 1024];
        try (InputStream in = new FileInputStream(zip); ZipInputStream z = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                File out = new File(dest, e.getName());
                if (!out.getCanonicalPath().startsWith(destPath)) {
                    throw new IOException("entry outside the folder: " + e.getName());
                }
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                out.getParentFile().mkdirs();
                try (OutputStream o = new BufferedOutputStream(new FileOutputStream(out))) {
                    int n;
                    while ((n = z.read(buf)) > 0) o.write(buf, 0, n);
                }
            }
        }
        return dest;
    }

    /**
     * The size of Wine's screen for a display of w x h pixels: the display's
     * own proportions (so no black bars), turned to landscape, `height`
     * pixels high. Width rounded to an even number.
     */
    public static String wineScreenSize(int w, int h, int height) {
        int longSide = Math.max(w, h), shortSide = Math.min(w, h);
        if (shortSide <= 0) return (height * 16 / 9) + "x" + height;
        int width = Math.round((float) longSide * height / shortSide);
        width += width & 1;
        return width + "x" + height;
    }

    /**
     * The heights offered for Wine's screen on a display whose short side
     * is `shortSide` pixels: 720 (fastest, SAI's buttons largest), 900, 1200
     * on a display with clearly more, and the display's own (sharpest: one
     * Wine pixel per screen pixel), never more than the display has. Sorted,
     * no repeats.
     *
     * 1200: a display of 1600 lines had nothing between 900 and 1600 (issue
     * #15). With 1200 SAI did about 20 % less work for a two-finger zoom
     * than with 1600 (Tab S6 Lite, 2026-12-09). Not from 1201 lines on: next
     * to a display's own 1280 it would be the same thing twice.
     *
     * Higher is sharper and slower: every frame SAI draws is that many more
     * pixels through Wine and the X server, and SAI's buttons, drawn at a
     * fixed pixel size, come out smaller.
     */
    public static int[] screenHeights(int shortSide) {
        java.util.TreeSet<Integer> set = new java.util.TreeSet<>();
        for (int h : new int[] {720, 900, shortSide}) {
            if (h > 0 && h <= shortSide) set.add(h);
        }
        if (shortSide >= MIDDLE_FROM) set.add(1200);
        if (set.isEmpty()) set.add(Math.max(1, shortSide));
        int[] out = new int[set.size()];
        int i = 0;
        for (int h : set) out[i++] = h;
        return out;
    }

    /** From this many lines on 1200 is offered too (screenHeights). */
    static final int MIDDLE_FROM = 1400;

    /** Before the person chooses: the display's own height, the sharpest
     *  (one Wine pixel per screen pixel). 900 used to be the default, but
     *  people found it soft and went to the display's own anyway; 720 and
     *  900 stay on offer for speed. */
    public static int defaultScreenHeight(int shortSide) {
        return Math.max(1, shortSide);
    }

    /**
     * Winlator's drives setting with SAI's folder as S: (first, so a SAI
     * inside Download still maps to S:), D: = Download, E: = the device's
     * storage, F: = Documents/SAI Drawings (the person's drawings,
     * right there in SAI's file browser). The format is Winlator's:
     * letter, colon, path, no separators (Container.drivesIterator).
     */
    public static String drives(String saiDir, String downloads, String internal, String drawings) {
        return "S:" + saiDir + "D:" + downloads + "E:" + internal + "F:" + drawings;
    }

    /** And G: = the gallery (galleryLinks): every photo on the device in
     *  one drive, as people asked (2026-11-23). */
    public static String drives(String saiDir, String downloads, String internal, String drawings, String gallery) {
        return drives(saiDir, downloads, internal, drawings) + "G:" + gallery;
    }

    /** And H:, I:, ... = each SD card or USB drive (a Samsung T7, say)
     *  mounted when SAI starts, in the order Android lists them, at most
     *  up to Z:. A card taken out between starts simply has no letter next
     *  time; nothing else moves (people asked, 2026-11-27). */
    public static String drives(String saiDir, String downloads, String internal, String drawings, String gallery,
                                java.util.List<String> removable) {
        StringBuilder b = new StringBuilder(drives(saiDir, downloads, internal, drawings, gallery));
        char letter = 'H';
        if (removable != null) for (String path : removable) {
            if (path == null || path.isEmpty() || letter > 'Z') continue;
            b.append(letter++).append(':').append(path);
        }
        return b.toString();
    }

    /** The folders the Gallery app shows photos from: the camera and
     *  screenshots (DCIM), saved and downloaded pictures (Pictures). */
    public static final String[] GALLERY = {"DCIM", "Pictures"};

    /**
     * Makes `gallery` a folder of links to the device's DCIM and Pictures
     * (those that exist), for drive G:. Links, not copies: nothing is taken
     * twice, and what SAI saves there lands in the real folder. A link that
     * points somewhere else is put right; anything that is not a link is
     * left alone. Returns the links in place.
     */
    public static List<String> galleryLinks(File gallery, File storage) throws IOException {
        List<String> out = new ArrayList<>();
        if (!gallery.isDirectory() && !gallery.mkdirs()) throw new IOException("cannot create " + gallery);
        for (String name : GALLERY) {
            File target = new File(storage, name);
            java.nio.file.Path link = new File(gallery, name).toPath();
            if (java.nio.file.Files.isSymbolicLink(link)) {
                if (java.nio.file.Files.readSymbolicLink(link).equals(target.toPath()) && target.isDirectory()) {
                    out.add(name);
                    continue;
                }
                java.nio.file.Files.delete(link);
            }
            else if (java.nio.file.Files.exists(link, java.nio.file.LinkOption.NOFOLLOW_LINKS)) continue;
            if (!target.isDirectory()) continue;
            java.nio.file.Files.createSymbolicLink(link, target.toPath());
            out.add(name);
        }
        return out;
    }

    /** Without SAI Drawings: for callers that do not have the path yet. */
    public static String drives(String saiDir, String downloads, String internal) {
        return "S:" + saiDir + "D:" + downloads + "E:" + internal;
    }

    /**
     * Start SAI right away, without showing the launcher screen? Only when
     * the person opened the app (the launcher icon). After SAI exits,
     * Winlator restarts the app with container_id/start_path, and after its
     * settings with selected_menu_item_id.
     *
     * THE TRAP: starting SAI again on that restart would loop: closing SAI
     * would open SAI.
     */
    public static boolean shouldAutoLaunch(boolean fromLauncherIcon, boolean afterSession,
                                           boolean afterSettings, boolean saiReady) {
        return fromLauncherIcon && !afterSession && !afterSettings && saiReady;
    }

    /* ---- helpers ---- */

    /** `files`: what is in dir, listed once for everyone; never null. */
    interface DirVisitor { void visit(File dir, File[] files); }

    /** Pictures, videos and sounds: never a folder to walk into. Asking the
     *  storage about each of thousands is what made a search slow. */
    private static final java.util.Set<String> MEDIA = new java.util.HashSet<>(java.util.Arrays.asList(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "mp4", "webm", "mov", "mkv", "mp3", "m4a", "ogg", "opus", "wav"));

    private static boolean isMedia(String lowerName) {
        return MEDIA.contains(lowerName.substring(lowerName.lastIndexOf('.') + 1)) && lowerName.indexOf('.') > 0;
    }

    static void walk(File root, int maxDepth, DirVisitor v) {
        if (root == null || !root.isDirectory()) return;
        ArrayDeque<File> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        queue.add(root);
        depths.add(0);
        while (!queue.isEmpty()) {
            File dir = queue.poll();
            int depth = depths.poll();
            File[] kids = dir.listFiles();
            if (kids == null) continue;
            v.visit(dir, kids);
            if (depth >= maxDepth) continue;
            for (File k : kids) {
                String n = k.getName().toLowerCase(Locale.ROOT);
                if (n.startsWith(".") || isSkipped(n) || isMedia(n)) continue;
                if ((n.equals("data") || n.equals("obb")) && dir.getName().equalsIgnoreCase("android")) continue;
                if (!k.isDirectory()) continue;
                queue.add(k);
                depths.add(depth + 1);
            }
        }
    }

    private static boolean isSkipped(String lowerName) {
        for (String s : SKIP) if (s.equals(lowerName)) return true;
        return false;
    }

    /**
     * dir's child of that name in any letter case, or null. Taken from the
     * folder's listing, so it carries the name as it really is: Android's
     * storage tells SAI2.EXE from sai2.exe, the Mac's disk (where the tests
     * run) does not, and new File(dir, "sai2.exe").exists() would hide that.
     */
    static File child(File dir, String name) {
        return child(dir.listFiles(), name);
    }

    private static File child(File[] kids, String name) {
        if (kids == null) return null;
        for (File k : kids) if (k.getName().equals(name)) return k;
        for (File k : kids) if (k.getName().equalsIgnoreCase(name)) return k;
        return null;
    }
}

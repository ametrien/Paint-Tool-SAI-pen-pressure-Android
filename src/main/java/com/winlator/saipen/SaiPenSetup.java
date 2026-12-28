package com.winlator.saipen;

import android.content.Context;

import com.winlator.container.Container;
import com.winlator.core.FileUtils;
import com.winlator.core.WineRegistryEditor;

import java.io.File;

/**
 * Puts our wintab32.dll into the container before every session, the way
 * the Mac app copies it into its prefix at every launch: an updated APK then
 * always runs its own DLL.
 *
 * - C:\windows\system32\wintab32.dll: SAI Ver.2 is 64-bit, and in a 64-bit
 *   prefix system32 holds the 64-bit DLLs. The file is an x86-64 PE DLL;
 *   Box64 runs it inside SAI like the rest of SAI's code.
 * - HKCU\Software\Wine\DllOverrides wintab32 = native,builtin: without it
 *   Wine keeps loading its own wintab32, which never sees pen pressure.
 * - C:\wt_pmax.txt: the full-scale pressure the DLL announces to SAI. It
 *   must match what PenWire scales to, and SAI reads it once at start.
 * - C:\windows\winhandler.exe: our own (winhandler/ in the repository).
 *   Winlator starts every program through it and talks to it over UDP;
 *   Winlator's own one has no published source and is not in the APK.
 * - C:\windows\system32\saistart.dll: our own (saistart/), SAI's start made
 *   shorter (StartHelp puts it there, or takes it away).
 *
 * Proof that it loaded: the DLL rewrites C:\wt_status.txt about once a
 * second, with its build stamp and a count of samples received (recv=).
 * The app's own count of samples sent is in C:\saipen_status.txt (sent=).
 */
public final class SaiPenSetup {
    private SaiPenSetup() {}

    public static final String DLL_ASSET = "saipen/wintab32.dll";
    public static final String WINHANDLER_ASSET = "saipen/winhandler.exe";

    /** The drawings folder's name, in Windows and on the tablet. */
    public static final String DRAWINGS = "SAI Drawings";

    /** SAI Ver.2's settings folder under Documents, in Windows and on the tablet. */
    public static final String SETTINGS_PATH = "SYSTEMAX Software Development/SAIv2/settings";

    /** Documents/SYSTEMAX Software Development/SAIv2/settings on the tablet. */
    public static File settingsFolder() {
        return new File(android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOCUMENTS), SETTINGS_PATH);
    }

    /** Documents/SAI Drawings on the tablet. */
    public static File drawingsFolder() {
        return new File(android.os.Environment.getExternalStoragePublicDirectory(
            android.os.Environment.DIRECTORY_DOCUMENTS), DRAWINGS);
    }

    public static final String TIMELAPSES = "Timelapses";

    /** Own fonts for SAI's Text tool: Documents/SAI Drawings/Fonts (#20). */
    public static final String OWN_FONTS = "Fonts";

    /** Documents/SAI Drawings/Timelapses on the tablet. */
    public static File timelapseFolder() {
        return new File(drawingsFolder(), TIMELAPSES);
    }

    /** How long each step before Wine took, one line in the log. */
    private static final class Steps {
        private final StringBuilder line = new StringBuilder();
        private final long begun = android.os.SystemClock.elapsedRealtime();
        private long last = begun;

        void done(String what) {
            long now = android.os.SystemClock.elapsedRealtime();
            line.append(line.length() == 0 ? "" : ", ").append(what).append(' ').append(now - last);
            last = now;
        }

        void log() {
            android.util.Log.i("SaiPen", "before Wine: " + (last - begun) + " ms (" + line + ")");
        }
    }

    public static void installInto(Context context, Container container) {
        Steps steps = new Steps();
        File prefix = new File(container.getRootDir(), ".wine");
        File driveC = new File(prefix, "drive_c");
        /* alongside the rest: it reads 270 of Android's files, and nothing here waits for it but the end */
        Thread fonts = new Thread(Guard.wrap("Windows fonts", () -> syncFonts(context, driveC)), "saipen-fonts");
        fonts.start();
        File system32 = new File(driveC, "windows/system32");
        system32.mkdirs();
        FileUtils.copy(context, DLL_ASSET, new File(system32, "wintab32.dll"));
        FileUtils.copy(context, WINHANDLER_ASSET, new File(driveC, "windows/winhandler.exe"));
        FileUtils.writeString(new File(driveC, "wt_pmax.txt"), String.valueOf(PenWire.PMAX));
        /* the app's side of the count, next to the DLL's C:\wt_status.txt */
        PenSampleSender.statusFile = new File(driveC, "saipen_status.txt");
        WinTabCheck.forget(driveC);    /* the DLL's status of the session before */
        /* the page our DLL maps when SAI starts; without it the DLL does what it always did */
        try {
            FasterInk.page = InkPage.create(new File(driveC, InkPage.FILE));
        }
        catch (java.io.IOException | RuntimeException e) {
            FasterInk.page = null;
            Guard.caught("the ink page", e);
        }

        steps.done("our files");
        /* SAI's save dialog opens in the Windows user folder (users/xuser);
         * its Downloads is the tablet's, so a saved drawing can be found
         * (PrefixLinks says why). No backslash before "users" here: javac
         * reads a backslash-u as a character code, even in a comment. */
        try {
            PrefixLinks.linkFolder(new File(driveC, "users/xuser/Downloads"),
                                   new File(com.winlator.core.AppUtils.DIRECTORY_DOWNLOADS));
        }
        catch (java.io.IOException ignored) {
            /* SAI works as before; saving still goes inside the app */
        }
        /* and a folder just for drawings, right where the dialog opens:
         * in Windows "SAI Drawings", on the tablet Documents/SAI Drawings */
        File drawings = drawingsFolder();
        drawings.mkdirs();
        /* a place for reference pictures, F:\References in SAI */
        new File(drawings, RecentDrawings.REFERENCES).mkdirs();
        /* and for own 3D models (.glb), F:\3D models: the reference window's 3D body offers them */
        new File(drawings, Pose3dView.OWN_MODELS).mkdirs();
        /* and for own fonts (.ttf), F:\Fonts: SAI's Text tool gets them (WindowsFonts, #20) */
        new File(drawings, OWN_FONTS).mkdirs();
        /* SAI's Open window on hundreds of drawings: seconds, not a quarter of a minute (WineLookup says why) */
        WineLookup.apply(com.winlator.xenvironment.RootFS.find(context).getRootDir(), drawings);
        steps.done("folders and lookup");
        /* and no "Internal state incoherence" there from a damaged thumbnail store */
        int unreadable = ThumbCache.removeUnreadable(driveC);
        if (unreadable > 0) android.util.Log.i("SaiPen", "thumbnails: " + unreadable + " unreadable file(s) of SAI's removed");
        try {
            PrefixLinks.linkFolder(new File(driveC, "users/xuser/" + DRAWINGS), drawings);
        }
        catch (java.io.IOException ignored) {
            /* the Downloads link above still works */
        }
        /* SAI's file browser still opens in users/xuser: what was saved
         * there (or SAI was closed by Android before SAI Pen saw it close)
         * goes to the device now (DeviceDrawings says how).
         * keepOriginals = true: a copy stays inside the app so SAI's Recent
         * list can still open it. The copy is cleaned up when SAI closes
         * (moveDrawingsOut with keepOriginals = false, in SaiSession). */
        containerRoot = container.getRootDir();
        steps.done("thumbnails");
        moveDrawingsOut(containerRoot, true);
        steps.done("drawings");

        /* SAI's own settings (brushes, textures, presets, swatches) on the
         * tablet, in the same place as on Windows, so people can copy their
         * PC's folder there and it outlives an uninstall. Until 0.4.21 they
         * were inside the app; the first start moves them out
         * (PrefixLinks.moveIntoAndLink says how). */
        linkSettings(container.getRootDir());
        steps.done("settings");
        /* and while Wine starts, Pen looks into the brush files before SAI does */
        StartHelp.prepare(context, driveC, settingsFolder(), saiToStart(context));
        StartupCover.startKindKnown();
        /* and what SAI has no use for stays out of Wine's start */
        wineWithout = StartHelp.oldWay() ? 0 : PenInput.intProperty(WineParts.PROP, WineParts.ALL, WineParts.ALL);
        /* and Wine asks less about each of SAI's 600 small windows (WineWindows) */
        WineWindows.apply(com.winlator.xenvironment.RootFS.find(context).getRootDir(),
            !StartHelp.oldWay() && PenInput.intProperty(WineWindows.PROP, 1, 1) != 0);
        /* and all of its programs find the time zone at once (WineTimeZone) */
        zoneFirst = !StartHelp.oldWay() && PenInput.intProperty(WineTimeZone.PROP, 1, 1) != 0;
        /* and its desktop program and winhandler.exe do without fonts; SAI has them all (WineFonts) */
        WineFonts.prepare(StartHelp.oldWay() ? 0 : PenInput.intProperty(WineFonts.PROP, WineFonts.DEFAULT, WineFonts.ALL));
        /* and Box64 keeps what it translated of Wine for the next start (CodeCache) */
        File sai = saiToStart(context);
        CodeCache.prepare(container.getRootDir(), thisPen(context) + "|" + (sai == null ? "" : StartupCover.identity(sai)),
            StartHelp.helps() && PenInput.intProperty(CodeCache.PROP, 1, 1) != 0, StartHelp.oldWay(), StartHelp.cameUpBefore());
        steps.done("start help and Wine's windows");

        File userReg = new File(prefix, "user.reg");
        int saiSize = android.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getInt(SaiSize.PREF_START, SaiSize.UNSET);
        try (WineRegistryEditor reg = new WineRegistryEditor(userReg)) {
            reg.setStringValue("Software\\Wine\\DllOverrides", "wintab32", "native,builtin");
            /* how big SAI is (SaiSize); never chosen: the number stays as it is */
            if (saiSize != SaiSize.UNSET) reg.setDwordValue("Control Panel\\Desktop", "LogPixels", SaiSize.dpi(saiSize));
        }

        steps.done("user.reg");
        applyLanguage(context);
        applySystemReg(context, prefix);
        steps.done("system.reg");

        waitFor(fonts);
        steps.done("fonts");
        /* the certificate search that began at the tap (SaiLauncherActivity): SAI reads it when it starts */
        waitFor(licence);
        steps.done("licence");
        steps.log();
    }

    /** The search for a newer licence certificate, still going on when SAI's screen opens; null: none. */
    static volatile Thread licence;

    private static void waitFor(Thread t) {
        if (t == null) return;
        try {
            t.join(10000);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** This Pen, also told apart from another build with the same number. */
    private static String thisPen(Context context) {
        long since = 0;
        try {
            since = context.getPackageManager().getPackageInfo(context.getPackageName(), 0).lastUpdateTime;
        }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            /* the number alone then */
        }
        return SaiEndedNotice.versionCode(context) + "|" + since;
    }

    private static void syncFonts(Context context, File driveC) {
        /* the device's TrueType fonts and Wine's Tahoma as files of
         * C:\windows\Fonts, for SAI's Text tool (WindowsFonts says why):
         * Latin fonts, and those for the person's languages */
        try {
            java.util.Set<String> languages = personsLanguages(context);
            WindowsFonts.Result r = WindowsFonts.sync(new File(driveC, "windows/Fonts"),
                new File(FontLink.SYSTEM_FONTS),
                new File(context.getFilesDir(), "rootfs/opt/wine/share/wine/fonts/tahoma.ttf"),
                languages, new File(drawingsFolder(), OWN_FONTS));
            /* the count only: which languages a person uses stays off the log (and bug reports) */
            android.util.Log.i("SaiPen", "Windows fonts (" + languages.size() + " languages): " + r);
        }
        catch (java.io.IOException | RuntimeException e) {
            Guard.caught("Windows fonts", e);
        }
    }

    /** The SAI this session starts, or null: another program, from Winlator's own screens. */
    private static File saiToStart(Context context) {
        String exe = context instanceof android.app.Activity
            ? ((android.app.Activity) context).getIntent().getStringExtra("exec_path") : null;
        return exe != null && new File(exe).getName().equalsIgnoreCase(SaiLocator.EXE) ? new File(exe) : null;
    }

    /** What stays out of Wine in this start (WineParts). */
    private static volatile int wineWithout;

    /** Is the zone Wine always finds at the top of its list in this start (WineTimeZone)? */
    private static volatile boolean zoneFirst;

    /** What starts Wine's desktop for this session, without its options (XServerDisplayActivity). */
    public static String wineDesktop(Container container) {
        return WineParts.desktop(wineWithout,
            new File(container.getRootDir(), ".wine/drive_c/" + WineParts.DESKTOP_FILE).isFile());
    }

    /** SAI's menu language (sai2.ini, SaiLanguage), as picked in the launcher. Read once when SAI starts. */
    static void applyLanguage(Context context) {
        android.content.SharedPreferences prefs =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        String saiDir = prefs.getString("saipen_sai_dir", null);
        try {
            String lang = SaiLanguage.apply(saiDir != null ? new File(saiDir) : null,
                prefs.getString(SaiLanguage.PREF_CHOICE, null), deviceLanguage());
            if (lang != null) android.util.Log.i("SaiPen", "sai2.ini lang = " + lang);
        }
        catch (java.io.IOException | RuntimeException e) {
            Guard.caught("sai2.ini language", e);
        }
    }

    /**
     * What Wine reads from system.reg when it starts: the font for Chinese,
     * Japanese and Korean text, as picked in the launcher (FontLink), and
     * which of its programs stay out (WineParts).
     */
    static void applySystemReg(Context context, File prefix) {
        android.content.SharedPreferences prefs =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
        File systemReg = new File(prefix, "system.reg");
        try {
            byte[] now = java.nio.file.Files.readAllBytes(systemReg.toPath());
            java.util.List<String> fonts = FontLink.fontsFor(prefs.getString(FontLink.PREF_FONT, null),
                file -> new File(FontLink.SYSTEM_FONTS, file).isFile());
            if (SystemReg.isSo(now, fonts, wineWithout, zoneFirst)) return;
            String before = new String(now, java.nio.charset.StandardCharsets.UTF_8);
            String after = SystemReg.apply(before, fonts, wineWithout, zoneFirst);
            if (!after.equals(before)) {
                File tmp = new File(prefix, "system.reg.saipen");
                java.nio.file.Files.write(tmp.toPath(), after.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                java.nio.file.Files.move(tmp.toPath(), systemReg.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
                android.util.Log.i("SaiPen", "system.reg changed; font links: " + fonts + ", Wine's parts that stay out: " + wineWithout
                    + ", time zone first: " + zoneFirst);
            }
        }
        catch (java.io.IOException | RuntimeException e) {
            Guard.caught("system.reg", e);
        }
    }

    /**
     * The languages the person writes in, as language codes: every language
     * of the device (Settings, Languages), every language of the keyboards
     * they turned on, and SAI's menu language. Read only here, on the device;
     * nothing is kept or sent.
     */
    static java.util.Set<String> personsLanguages(Context context) {
        java.util.Set<String> out = new java.util.TreeSet<>();
        android.os.LocaleList list = android.content.res.Resources.getSystem().getConfiguration().getLocales();
        for (int i = 0; i < list.size(); i++) out.add(list.get(i).getLanguage());
        try {
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager)
                context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                for (android.view.inputmethod.InputMethodInfo imi : imm.getEnabledInputMethodList()) {
                    for (android.view.inputmethod.InputMethodSubtype st : imm.getEnabledInputMethodSubtypeList(imi, true)) {
                        String tag = st.getLanguageTag();
                        if (tag == null || tag.isEmpty()) tag = st.getLocale();
                        if (tag != null && !tag.isEmpty()) out.add(tag.split("[-_]", 2)[0].toLowerCase(java.util.Locale.ROOT));
                    }
                }
            }
        }
        catch (RuntimeException e) {
            Guard.caught("keyboard languages", e);
        }
        out.add(SaiLanguage.target(
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                .getString(SaiLanguage.PREF_CHOICE, null), deviceLanguage()));
        out.remove("");
        return out;
    }

    /** The device's language ("ja", "en"...). */
    static String deviceLanguage() {
        android.os.LocaleList list = android.content.res.Resources.getSystem().getConfiguration().getLocales();
        return list.isEmpty() ? java.util.Locale.getDefault().getLanguage() : list.get(0).getLanguage();
    }

    /** The container of the session being set up or run: SaiSession moves
     *  drawings out of it when SAI closes. */
    public static volatile File containerRoot;

    /**
     * Drawings SAI saved inside the app (users/xuser and the folders in
     * DeviceDrawings.FOLDERS) go to Documents/SAI Drawings, which SAI sees as
     * users/xuser/SAI Drawings. Called before each session and after SAI closes,
     * never while SAI runs. Returns the device files drawings went to.
     */
    public static java.util.List<File> moveDrawingsOut(File containerRoot) {
        return moveDrawingsOut(containerRoot, false);
    }

    /** The folders inside the app where SAI may have saved drawings
     *  (users/xuser and DeviceDrawings.FOLDERS in it). */
    public static java.util.List<File> inAppDrawingFolders(File containerRoot) {
        File xuser = new File(containerRoot, ".wine/drive_c/users/xuser");
        java.util.List<File> folders = new java.util.ArrayList<>();
        for (String f : DeviceDrawings.FOLDERS) folders.add(f.isEmpty() ? xuser : new File(xuser, f));
        return folders;
    }

    /**
     * When `keepOriginals` is true, the in-app file is left in place after
     * copying it to the device: SAI's Recent list (which remembers the
     * in-app path) can still open it next session. Called with true before
     * SAI starts; with false (move, delete the original) after SAI closes.
     */
    public static java.util.List<File> moveDrawingsOut(File containerRoot, boolean keepOriginals) {
        java.util.List<File> moved;
        try {
            moved = DeviceDrawings.moveOut(inAppDrawingFolders(containerRoot), drawingsFolder(), keepOriginals);
        }
        catch (RuntimeException e) {
            Guard.caught("drawings not moved out", e);
            return java.util.Collections.emptyList();
        }
        for (File f : moved) android.util.Log.i("SaiPen", "drawing moved to the device: " + f);
        return moved;
    }

    /**
     * Notifies Android's MediaStore about new and changed drawings and videos in Documents/SAI Drawings,
     * so that Android file managers (Samsung My Files) and Recent views show them immediately.
     * Until 0.7.5 it was told about all of them, each time: 663 files, three times over when SAI
     * closed, and at SAI's next start Android was still at it. The same service of Android's hands
     * SAI its brushes and papers. (Galaxy Tab S6 Lite, 2026-12-26: it knew every one already.)
     */
    public static void scanDrawings(Context context) {
        if (context == null) return;
        DeviceDrawings.migrateTimelapses(drawingsFolder(), timelapseFolder());
        Context app = context.getApplicationContext();
        TELL.execute(() -> Guard.run("telling Android of the drawings", () -> {
            java.util.List<File> news = DeviceDrawings.news(DeviceDrawings.listScannable(drawingsFolder()),
                listedByAndroid(app, drawingsFolder()), TOLD);
            if (news.isEmpty()) return;
            android.util.Log.i("SaiPen", "drawings and videos new to Android: " + news.size());
            String[] paths = new String[news.size()];
            for (int i = 0; i < paths.length; i++) paths[i] = news.get(i).getAbsolutePath();
            android.media.MediaScannerConnection.scanFile(app, paths, null, null);
        }));
    }

    /** One at a time and behind everything else: nobody waits for it. */
    private static final java.util.concurrent.ExecutorService TELL = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            r.run();
        }, "saipen-tell-android");
        t.setDaemon(true);
        return t;
    });

    /** TELL's thread only. */
    private static final java.util.Map<String, String> TOLD = new java.util.HashMap<>();

    /** What Android has of this folder: path to DeviceDrawings.mark(). Nothing if it does not say: then it is told of all. */
    private static java.util.Map<String, String> listedByAndroid(Context app, File folder) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        String[] want = {android.provider.MediaStore.MediaColumns.DATA, android.provider.MediaStore.MediaColumns.DATE_MODIFIED,
            android.provider.MediaStore.MediaColumns.SIZE};
        try (android.database.Cursor c = app.getContentResolver().query(android.provider.MediaStore.Files.getContentUri("external"),
                want, want[0] + " LIKE ?", new String[] {folder.getAbsolutePath() + "/%"}, null)) {
            while (c != null && c.moveToNext()) out.put(c.getString(0), DeviceDrawings.mark(c.getLong(1), c.getLong(2)));
        }
        catch (RuntimeException e) {
            Guard.caught("Android's list of the drawings", e);
        }
        return out;
    }

    /** Scans a single drawing or video file into Android's MediaStore. */
    public static void scanFile(Context context, File file) {
        if (context == null || file == null) return;
        android.media.MediaScannerConnection.scanFile(
            context.getApplicationContext(), new String[]{file.getAbsolutePath()}, null, null);
    }

    /**
     * SAI's own settings (brushes, textures, presets, swatches) on the
     * tablet, in the same place as on Windows, so people can copy their PC's
     * folder there and it outlives an uninstall. Until 0.4.21 they were
     * inside the app; the first call moves them out
     * (PrefixLinks.moveIntoAndLink says how). Called before each session
     * and by SAI Pen's screen before it counts or adds brushes: a pack
     * added into an empty folder on the tablet would otherwise win over
     * SAI's settings still inside the app. Returns true when the link is in
     * place; on false SAI uses its folder inside the app, as before.
     */
    public static boolean linkSettings(File containerRoot) {
        File settings = new File(containerRoot, ".wine/drive_c/users/xuser/Documents/" + SETTINGS_PATH);
        try {
            /* first: an empty folder made here would hide that they are missing */
            if (BrushImport.finishReplace(settingsFolder())) {
                android.util.Log.i("SaiPen", "an import of settings was cut off; finished now");
            }
        }
        catch (Exception e) {
            Guard.caught("finishing an import of settings", e);
        }
        try {
            return PrefixLinks.moveIntoAndLink(settings, settingsFolder(),
                new File(settings.getParentFile(), "settings-inside-the-app"));
        }
        catch (Exception e) {
            return false;
        }
    }
}

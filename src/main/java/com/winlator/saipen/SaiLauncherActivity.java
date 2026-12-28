package com.winlator.saipen;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.winlator.MainActivity;
import com.winlator.R;
import com.winlator.XServerDisplayActivity;
import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.core.AppUtils;
import com.winlator.core.FileUtils;
import com.winlator.xenvironment.RootFS;
import com.winlator.xenvironment.RootFSInstaller;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * The app's only screen. Opening SAI Pen starts SAI right away when it is
 * ready; this screen shows only on the first run (Wine is unpacked, SAI is
 * looked for), when SAI is missing or incomplete, and after SAI exits.
 *
 * Winlator's own screens (containers, shortcuts, settings) stay reachable
 * through the small "Winlator settings" link, for us and for debugging.
 */
public class SaiLauncherActivity extends AppCompatActivity {
    private static final int REQUEST_STORAGE = 1;
    private static final int REQUEST_FOLDER = 2;
    private static final int REQUEST_LICENCE = 3;
    private static final int REQUEST_BRUSHES = 4;
    private static final int REQUEST_STATS_EXPORT = 5;
    private static final int REQUEST_PC_SETTINGS = 6;
    private static final int REQUEST_SETTINGS_EXPORT = 7;
    private static final int REQUEST_FONTS = 8;
    private static final int REQUEST_MODELS = 9;
    private Pose3dPage pose3dPage;

    /** The brushes card's tiles, in SettingsContents' kind order. */
    private static final int[] KIND_TILES = {R.id.SaiPenKind0, R.id.SaiPenKind1, R.id.SaiPenKind2,
                                             R.id.SaiPenKind3, R.id.SaiPenKind4};
    private static final int[] KIND_COUNTS = {R.id.SaiPenKind0Count, R.id.SaiPenKind1Count, R.id.SaiPenKind2Count,
                                              R.id.SaiPenKind3Count, R.id.SaiPenKind4Count};
    private static final String PREF_SAI_DIR = "saipen_sai_dir";
    private static final String PREF_CONTAINER_ID = "saipen_container_id";
    /** The newest SAI that got a "Not now", by its day, 20261228 (NewerSai). */
    private static final String PREF_NEWER_DECLINED = "saipen_newer_declined";
    /** SAI's settings: when the last copy was made, and since when the month
     *  until the next reminder counts (BackupReminder). */
    private static final String PREF_BACKUP_SAVED = "saipen_backup_saved";
    private static final String PREF_BACKUP_SINCE = "saipen_backup_since";
    private static final String STATE_CHANGE_TO = "saipen_change_to";
    /** Wine's screen height chosen on the screen (Sharpness); width follows
     *  the display's shape. */
    private static final String PREF_SCREEN_HEIGHT = "saipen_screen_height";
    /** The first-run question about SAI's licence was answered. */
    private static final String PREF_LICENCE_ASKED = "saipen_licence_asked";
    private static final String LICENCE_SITE = "https://www.systemax.jp/en/license.html";
    /** Allowed to look for sai*.slc in Downloads and SAI's folder (asked on
     *  the first run). Without it no certificate is taken by itself. */
    private static final String PREF_LICENCE_SEARCH = "saipen_licence_search";
    /** When this install made its container, and so its own System ID
     *  (DeviceSerial). Not there for a container made before that: those
     *  keep their System ID and every certificate on the device may fit. */
    private static final String PREF_OWN_ID_SINCE = "saipen_own_id_since";
    /** Start SAI as soon as SAI Pen opens. Off unless the person turns it on:
     *  the screen with the settings must be reachable (the owner, 2026-11-19). */
    private static final String PREF_AUTOSTART = "saipen_autostart";
    /** A light dialog with dark text, set outright: under Winlator's dark
     *  app theme the dialogs came out grey on white, the title unreadable
     *  (seen on the Galaxy S24 Ultra, 2026-11-18). */
    private static final String TAG = "SaiPen";
    static final int DIALOG_THEME = android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
    private static final String SAI_SITE = "https://www.systemax.jp/en/sai/devdept.html";
    /** SAI's English page at SYSTEMAX, where the licence is bought. */
    private static final String SAI_BUY = "https://www.systemax.jp/en/sai/";
    private static final String SUPPORT = "https://ko-fi.com/ametrien";

    /* An error in a job on any of these is noted for the report (Guard);
     * jobFailed() lets go of what waited for it, so nothing says "please
     * wait" for ever. */
    private final ExecutorService worker = Guard.worker("saipen-timelapse-jobs", 1, Thread.NORM_PRIORITY, e -> videoJobFailed());
    private final Handler ui = new Handler(Looper.getMainLooper());
    /** Reads the drawings' thumbnails; apart from `worker`, which may be busy unpacking Wine. */
    private final ExecutorService thumbs = Guard.worker("saipen-thumbnails");
    /** Recaps: apart from `worker`, so a recap opens at once while the
     *  timelapse videos are still being made there (owner, 2026-12-06). */
    private final ExecutorService recapWorker = Guard.worker("saipen-recaps");
    /** Everything that has nothing to do with timelapses (stats, licence,
     *  brushes, Change SAI, SAI's recovery data): apart from `worker`, so
     *  none of it waits minutes behind the timelapse videos being made
     *  there. `worker` keeps only the timelapse work, which must run in turn. */
    private final ExecutorService others = Guard.worker("saipen-jobs", 1, Thread.NORM_PRIORITY, e -> jobFailed());
    private int recentRound;
    /** The sizes the SAI in use has (SaiSize.offered), read once SAI is found. */
    private int[] saiSizes = SaiSize.common();
    /** Shows SAI's size again: it goes by the sharpness, the turn and the SAI in use. */
    private Runnable showSaiSize = () -> {};
    /** A drawing tapped in the row of recent ones: SAI opens it (launchNow). */
    private File drawingToOpen;
    private SharedPreferences prefs;
    private TextView tvStatus, tvSaiPath, tvLicenceHint;
    /** The licence line: its number behind a spoiler, so a screenshot of
     *  the screen does not give it away (the owner, 2026-11-20). */
    private TextView tvLicence;
    private View btnLicence;
    private TextView btnLicenceTitle;
    private ProgressBar progress;
    private Button btnVideo;
    private Button btnDiscardFrames;
    private boolean makingVideo;
    /** Run once SAI is really about to start (launchNow): the Drawings
     *  window stays up, saying "Starting SAI…", until then. */
    private Runnable onSaiStarting;
    private Button btnStart, btnUnzip, btnChoose, btnSite, btnSearch;
    /** How SAI is found: "auto" (search the device) or "manual" (the person
     *  picks the folder). Unset until the first start asks. */
    private static final String PREF_SEARCH = "saipen_search";
    /** Record a timelapse of the canvas (our DLL inside SAI does it). */
    private static final String PREF_TIMELAPSE = "saipen_timelapse";
    private static final int[] FAST_CORES_NAMES = {
        R.string.saipen_cores_drawing, R.string.saipen_cores_all, R.string.saipen_cores_off};
    private static final int[] FAST_CORES_WHAT = {
        R.string.saipen_cores_drawing_what, R.string.saipen_cores_all_what, R.string.saipen_cores_off_what};
    /** When the DLL takes a frame: after the pen rests this long. It never
     *  captures while the pen is down, only in the gaps between strokes.
     *  Its default 1000 ms, then 500 ms (0.4.1), put a run of quick strokes
     *  into one frame; the owner wants every stroke (2026-11-19). 40 ms is
     *  the DLL's lowest (its settle time), above its 30 ms stroke-end
     *  debounce, so "every stroke" means every stroke with a lift between. */
    private static final String PREF_TIMELAPSE_PAUSE = "saipen_timelapse_pause";
    private static final int[] TIMELAPSE_PAUSES_MS = {40, 300, 1000};
    private static final int[] TIMELAPSE_PAUSE_NAMES = {
        R.string.saipen_frame_every_stroke, R.string.saipen_frame_short_pause, R.string.saipen_frame_long_pause};
    /** Drawing without pauses: a frame at the first gap after this long. The
     *  DLL's default is 10 s, its lowest 1000 ms. A capture of the tablet's
     *  512 px canvas takes 13 to 25 ms (log, 2026-11-19). */
    private static final String TIMELAPSE_MAX_WAIT_MS = "1000";

    private Container container;
    private File saiDir;          /* a complete SAI folder, or null */
    private File zip;             /* a SAI zip to offer unpacking, or null */
    private File changeTo;        /* the SAI to change to once the settings are saved, or null */
    private boolean autoLaunch;
    private AlertDialog licenceDialog;
    private TextView tvBrushes;
    private View btnOpenBrushes;
    private View brushesActions;
    private View btnStats;
    private SaiPenPages pages;
    /** Fades the closing cover into this screen, once (CloseFade); null when there is none. */
    private Runnable homeFade;
    private String statsCsv;

    /* a pen touch on this screen says how the pen comes (PenGrab) */
    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (prefs != null) PenGrabDialog.notice(this, prefs, e);
        return super.dispatchTouchEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(android.view.MotionEvent e) {
        if (prefs != null) PenGrabDialog.notice(this, prefs, e);
        return super.dispatchGenericMotionEvent(e);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppUtils.setActivityTheme(this);
        super.onCreate(savedInstanceState);
        AppLanguage.applyOld(this);
        SessionGuard.start(this);

        Intent intent = getIntent();
        boolean afterSettings = intent.hasExtra("selected_menu_item_id");
        if (afterSettings) {
            /* Winlator restarts the app after some of its settings and
             * means its own screen: hand the restart on to it */
            Intent main = new Intent(this, MainActivity.class);
            main.putExtras(intent);
            startActivity(main);
            finish();
            return;
        }
        boolean afterSession = intent.hasExtra("container_id");
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        /* "Turn SAI" over SAI: SAI closed for it, so it starts again the other way (ScreenTurn) */
        boolean turning = afterSession && savedInstanceState == null
            && ScreenTurn.takeTurn(prefs, System.currentTimeMillis());
        autoLaunch = turning || savedInstanceState == null && prefs.getBoolean(PREF_AUTOSTART, FirstRun.AUTOSTART)
            && SaiLocator.shouldAutoLaunch(true, afterSession, false, true)
            /* SAI did not close by itself last time: say so first (SaiEnded) */
            && !SaiEndedNotice.pending(this)
            /* the year's recap not seen yet: SAI Pen's screen first, once, so it
               can open (owner, 2026-12-05), even with Start SAI right away on */
            && !Recaps.yearRecapWaiting(prefs, java.time.LocalDate.now());

        setContentView(R.layout.saipen_launcher);
        /* SAI was just closed: the closing cover first, fading into this screen (CloseFade) */
        if (CloseFade.onReturn(afterSession && !autoLaunch, savedInstanceState != null,
                               prefs.getBoolean(CloseFade.PREF, CloseFade.BY_DEFAULT))) {
            FrameLayout content = findViewById(android.R.id.content);
            /* plain grey: the closing cover's picture and words faded before the restart */
            View cover = new View(this);
            cover.setBackgroundColor(StartupCover.BACKGROUND);
            cover.setClickable(true);
            cover.setElevation(64 * getResources().getDisplayMetrics().density);
            content.addView(cover, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            /* once the drawings row is in (see the start screen's list below),
             * or after HOME_WAIT_MAX_MS whatever happens */
            final boolean[] fading = {false};
            homeFade = () -> {
                if (fading[0]) return;
                fading[0] = true;
                homeFade = null;
                content.postDelayed(() -> StartupCover.fadeAway(content, cover), CloseFade.HOME_DELAY_MS);
            };
            final Runnable fade = homeFade;
            content.postDelayed(fade, CloseFade.HOME_WAIT_MAX_MS);
        }
        tvStatus = findViewById(R.id.SaiPenStatus);
        tvSaiPath = findViewById(R.id.SaiPenPath);
        progress = findViewById(R.id.SaiPenProgress);
        btnStart = findViewById(R.id.SaiPenStart);
        btnUnzip = findViewById(R.id.SaiPenUnzip);
        btnChoose = findViewById(R.id.SaiPenChoose);
        btnSite = findViewById(R.id.SaiPenSite);
        btnSearch = findViewById(R.id.SaiPenSearch);
        /* the button itself is the yes to a search */
        btnSearch.setOnClickListener(v -> scanDevice());
        tvLicence = findViewById(R.id.SaiPenLicenceStatus);
        tvLicenceHint = findViewById(R.id.SaiPenLicenceHint);
        btnLicence = findViewById(R.id.SaiPenAddLicence);
        btnLicenceTitle = findViewById(R.id.SaiPenAddLicenceTitle);
        btnLicence.setOnClickListener(v -> askAboutLicence());
        findViewById(R.id.SaiPenBuyLicence).setOnClickListener(v ->
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SAI_BUY))));
        findViewById(R.id.SaiPenSupport).setOnClickListener(v ->
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT))));
        tvBrushes = findViewById(R.id.SaiPenBrushes);
        btnStats = findViewById(R.id.SaiPenOpenStats);
        btnStats.setOnClickListener(v -> openStats());
        /* recaps: Stats > Your recaps, More > Make a recap now (Recaps) */
        findViewById(R.id.SaiPenOpenRecaps).setOnClickListener(v -> Recaps.showList(this, prefs, recapWorker, ui));
        findViewById(R.id.SaiPenRecapNow).setOnClickListener(v -> Recaps.makeNow(this, prefs, recapWorker, ui));
        brushesActions = findViewById(R.id.SaiPenBrushesActions);
        findViewById(R.id.SaiPenBrushesInfo).setOnClickListener(v -> brushesInfo());
        /* what each of the two rows does, behind its info button instead of under it */
        findViewById(R.id.SaiPenPcSettingsInfo).setOnClickListener(v -> rowInfo(R.string.saipen_pc_settings, R.string.saipen_pc_settings_short));
        findViewById(R.id.SaiPenAddBrushesInfo).setOnClickListener(v -> rowInfo(R.string.saipen_add_pack, R.string.saipen_add_pack_short));
        findViewById(R.id.SaiPenExportSettingsInfo).setOnClickListener(v -> rowInfo(R.string.saipen_export_settings, R.string.saipen_export_settings_short));
        findViewById(R.id.SaiPenLicenceInfo).setOnClickListener(v -> licenceInfo());
        /* the timelapse is experimental: the yellow triangle says so, just the text */
        findViewById(R.id.SaiPenReadyInfo).setOnClickListener(v ->
            new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_ready_colors_title)
                .setMessage(R.string.saipen_ready_colors).setPositiveButton(android.R.string.ok, null).show());
        findViewById(R.id.SaiPenTimelapseWarn).setOnClickListener(v ->
            new AlertDialog.Builder(this, DIALOG_THEME).setMessage(R.string.saipen_timelapse_experimental)
                .setPositiveButton(android.R.string.ok, null).show());
        for (int k = 0; k < SettingsContents.KINDS; k++) {
            final int kind = k;
            findViewById(KIND_TILES[k]).setOnClickListener(v -> openInSai(kind));
        }
        findViewById(R.id.SaiPenBrowseAllRow).setOnClickListener(v -> openBrowser(BrowseDialog.ALL));
        findViewById(R.id.SaiPenPcSettings).setOnClickListener(v -> askForPcSettings());
        findViewById(R.id.SaiPenAddBrushes).setOnClickListener(v -> pickBrushes());
        findViewById(R.id.SaiPenExportSettings).setOnClickListener(v -> exportSettings());
        btnOpenBrushes = findViewById(R.id.SaiPenOpenBrushes);
        findViewById(R.id.SaiPenOpenBrushesRow).setOnClickListener(v -> openBrushesFolder());
        /* own fonts for SAI's Text tool (#20): their own button and page */
        findViewById(R.id.SaiPenFontsInfo).setOnClickListener(v -> rowInfo(R.string.saipen_fonts_info_title, R.string.saipen_fonts_info_text));
        findViewById(R.id.SaiPenAddFonts).setOnClickListener(v -> pickFonts());
        findViewById(R.id.SaiPenOpenFonts).setOnClickListener(v -> openFontsFolder());
        findViewById(R.id.SaiPenOpenDrawings).setOnClickListener(v -> openDrawingsFolder());
        findViewById(R.id.SaiPenDrivesInfo).setOnClickListener(v -> {
            List<String> cards = removableVolumes();
            String now = cards.isEmpty() ? getString(R.string.saipen_drives_info_none)
                                         : getString(R.string.saipen_drives_info_some, cards.size());
            new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_drives_info_title)
                .setMessage(getString(R.string.saipen_drives_info_text, now))
                .setPositiveButton(android.R.string.ok, null).show();
        });
        findViewById(R.id.SaiPenAllDrawings).setOnClickListener(v -> openAllDrawings());
        findViewById(R.id.SaiPenPageAllDrawings).setOnClickListener(v -> openAllDrawings());
        android.widget.CompoundButton autostart = findViewById(R.id.SaiPenAutostart);
        autostart.setChecked(prefs.getBoolean(PREF_AUTOSTART, FirstRun.AUTOSTART));
        autostart.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(PREF_AUTOSTART, on).apply());
        setUpSharpness();
        setUpSaiSize();
        setUpScreenTurn();
        setUpLanguage();
        setUpFastCores();
        setUpProcessors();
        setUpScreenBuffer();
        /* Speed: the long texts behind an (i) each (owner, 2026-12-03);
           Processors has its own (i), its text goes in there */
        infoButton(R.id.SaiPenCoresRow, R.string.saipen_cores, R.id.SaiPenFastCoresWhat);
        infoButton(R.id.SaiPenBufferRow, R.string.saipen_buffer, R.id.SaiPenBufferWhat);
        infoButton(R.id.SaiPenSharpnessRow, R.string.saipen_sharpness_title, R.id.SaiPenSharpnessWhat);
        findViewById(R.id.SaiPenProcessorsWhat).setVisibility(View.GONE);
        infoButton(R.id.SaiPenDrivesHead, R.string.saipen_drives_info_title, R.id.SaiPenMapMore);
        android.widget.CompoundButton timelapse = findViewById(R.id.SaiPenTimelapse);
        timelapse.setChecked(prefs.getBoolean(PREF_TIMELAPSE, FirstRun.TIMELAPSE));
        setUpTimelapsePause(timelapse);
        btnVideo = findViewById(R.id.SaiPenMakeVideo);
        btnVideo.setOnClickListener(v -> makeVideo());
        btnDiscardFrames = findViewById(R.id.SaiPenDiscardFrames);
        btnDiscardFrames.setOnClickListener(v -> askDiscardFrames());
        findViewById(R.id.SaiPenOpenTimelapses).setOnClickListener(v -> openTimelapses());

        btnStart.setOnClickListener(v -> {
            drawingToOpen = null;
            launch();
        });
        btnUnzip.setOnClickListener(v -> unzip());
        /* one button for "another SAI": with SAI found it lists every SAI
         * on the device and "choose the folder myself"; without, it is the
         * folder picker next to "Find SAI on the device" */
        btnChoose.setOnClickListener(v -> {
            if (saiDir != null) changeSai();
            else chooseFolder();
        });
        btnSite.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(SAI_SITE))));

        TextView credits = findViewById(R.id.SaiPenCredits);
        credits.setText(Html.fromHtml(getString(R.string.saipen_credits), Html.FROM_HTML_MODE_LEGACY));
        credits.setMovementMethod(LinkMovementMethod.getInstance());
        findViewById(R.id.SaiPenAbout).setOnClickListener(v -> showNotice());
        findViewById(R.id.SaiPenLicences).setOnClickListener(v -> showLicences());
        findViewById(R.id.SaiPenGestures).setOnClickListener(v -> new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_gestures).setMessage(R.string.saipen_gestures_text)
            .setPositiveButton(android.R.string.ok, null).show());
        findViewById(R.id.SaiPenCheatSheet).setOnClickListener(v -> CheatSheetDialog.show(this, prefs));
        /* one way to a text for the author (owner, 2026-12-17): What's wrong? first */
        fillProblemKinds();
        findViewById(R.id.SaiPenSaiErrors).setOnClickListener(v -> showSaiErrors());
        findViewById(R.id.SaiPenSettings).setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));

        TextView tvVersion = findViewById(R.id.SaiPenVersion);
        if (tvVersion != null) {
            tvVersion.setOnClickListener(v -> WhatsNewDialog.show(this, prefs));
            try {
                String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                tvVersion.setText(getString(R.string.saipen_version, versionName));
            }
            catch (Exception ignored) {}
        }

        /* the 3D page (Pose3dPage): its 3D view only while the page is open */
        pose3dPage = new Pose3dPage(this);
        findViewById(R.id.SaiPen3dInfo).setOnClickListener(v -> rowInfo(R.string.saipen_3d_info_title, R.string.saipen_3d_info_text));
        findViewById(R.id.SaiPenAddModels).setOnClickListener(v -> pickModels());
        findViewById(R.id.SaiPenOpenModels).setOnClickListener(v -> openModelsFolder());

        /* the start screen's buttons and their pages: every setting above is
           already set up, the pages only show them (SaiPenPages) */
        pages = new SaiPenPages(this);
        pages.onOpen = p -> { if (SaiPenPages.PAGES[p] == R.id.SaiPenPage3d) pose3dPage.show(); else pose3dPage.hide(); };
        pages.onClose = p -> pose3dPage.hide();
        pages.arrange();
        pages.restore(savedInstanceState);
        if (savedInstanceState != null && savedInstanceState.getString(STATE_CHANGE_TO) != null) {
            changeTo = new File(savedInstanceState.getString(STATE_CHANGE_TO));
        }

        /* the cheat sheet by itself the first time this screen opens (not
         * when SAI starts right away: then the screen is not seen) */
        if (savedInstanceState == null && !autoLaunch) {
            boolean cheatSheetSeen = prefs.getBoolean(CheatSheet.PREF_CHEAT_SHEET_SEEN, FirstRun.CHEAT_SHEET_SEEN);
            if (!cheatSheetSeen) CheatSheetDialog.show(this, prefs);
            /* after an update, What's new (a new install has just had the
             * cheat sheet and only notes this version as seen) */
            WhatsNewDialog.showIfUpdated(this, prefs, cheatSheetSeen);
        }
        if (savedInstanceState == null) {
            SaiEnded.catchAppErrors(getFilesDir());
            SaiEndedNotice.showIfPending(this, prefs, DIALOG_THEME, this::showBugReport);
            SaiEndedNotice.collectCrashes(this, prefs);
        }

        startup();
    }

    /** "Start SAI" with a white pencil before it, centred with the words. */
    private CharSequence startLabel() {
        android.graphics.drawable.Drawable pencil = getDrawable(R.drawable.ic_saipen_start);
        if (pencil == null) return getString(R.string.saipen_start);
        pencil.setBounds(0, 0, pencil.getIntrinsicWidth(), pencil.getIntrinsicHeight());
        android.text.SpannableString label = new android.text.SpannableString("  " + getString(R.string.saipen_start));
        int align = android.os.Build.VERSION.SDK_INT >= 29 ? android.text.style.ImageSpan.ALIGN_CENTER
                                                            : android.text.style.ImageSpan.ALIGN_BASELINE;
        label.setSpan(new android.text.style.ImageSpan(pencil, align), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }

    /** A settings row that opens or closes what is under it; the arrow turns down when open. */
    private void fold(int rowId, int bodyId, int arrowId) {
        View body = findViewById(bodyId), arrow = findViewById(arrowId);
        findViewById(rowId).setOnClickListener(v -> {
            boolean open = body.getVisibility() != View.VISIBLE;
            body.setVisibility(open ? View.VISIBLE : View.GONE);
            arrow.animate().rotation(open ? 90 : 0).setDuration(150).start();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        /* a turn of the tablet makes the screen again: keep the open page */
        if (pages != null) pages.save(out);
        if (changeTo != null) out.putString(STATE_CHANGE_TO, changeTo.getPath());
    }

    @Override
    protected void onResume() {
        super.onResume();
        SaiPenSetup.scanDrawings(this);
        showHint();   /* back from the browser or the file manager: a new SAI may be there */
        showVideoButton();
        autoMakeVideo();
        showStats();
        showRecapCard();
        /* pictures for recaps (only after a yes): from the drawings drawn on since */
        Recaps.resumeDiary(this, prefs);
        showReadiness();
        showRecent();
        showTimelapseRow();
        showFontsCount();
        /* back from SAI: go on making the browser's previews */
        File settings = SaiPenSetup.settingsFolder();
        if (container != null && BrushImport.hasSaiSettings(settings)) BrowseThumbs.get(this).start(settings, false);
        registerReceiver(powerSaveChanged, new android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED));
    }

    /* the browser's previews are made only while this screen is shown:
       never while SAI draws (BrowseThumbs) */
    @Override
    protected void onPause() {
        super.onPause();
        BrowseThumbs.get(this).pause();
        Recaps.pauseDiary();
        try {
            unregisterReceiver(powerSaveChanged);
        }
        catch (IllegalArgumentException ignored) {}
    }

    /** Battery saver turned on or off while this screen is open (or from its settings page). */
    private final android.content.BroadcastReceiver powerSaveChanged = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, android.content.Intent intent) {
            showReadiness();
        }
    };

    /** Is the device ready to draw (DeviceReadiness): a summary line and a
     *  bar above Start SAI, every check folded under it. */
    private boolean readyListOpen = false;
    /** Opened or closed by hand: from then on it stays as the person left it. */
    private boolean readyListTouched = false;

    private void showReadiness() {
        View card = findViewById(R.id.SaiPenReadyCard);
        if (card == null) return;
        /* only once SAI is found: during the first setup it is one thing
         * too many to read (the owner, 2026-11-23) */
        if (saiDir == null || SaiLocator.exeBits(new File(saiDir, "sai2.exe")) == 32) {
            card.setVisibility(View.GONE);   /* nor for a 32-bit SAI: it won't start anyway */
            return;
        }
        DeviceReadiness.Input in = new DeviceReadiness.Input();
        in.saiDay = SaiLocator.buildDay(new File(saiDir, SaiLocator.EXE));
        in.winTab = WinTabCheck.seen(prefs.getString(WinTabCheck.PREF, null));
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am != null) {
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            in.availMb = mi.availMem >> 20;
            in.totalMb = mi.totalMem >> 20;
            in.lowMemory = mi.lowMemory;
        }
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        in.powerSave = pm != null && pm.isPowerSaveMode();
        in.backgroundRestricted = !backgroundUnrestricted();
        in.thermal = pm != null && android.os.Build.VERSION.SDK_INT >= 29 ? pm.getCurrentThermalStatus() : -1;
        try {
            in.freeDiskMb = new android.os.StatFs(Environment.getExternalStorageDirectory().getPath()).getAvailableBytes() >> 20;
        } catch (RuntimeException ignored) {}
        in.sharpness = screenHeight();
        SpeedHistory history = speedHistory();
        in.bySharpness = history.bySharpness;
        in.pastMs = history.recentMs;
        List<DeviceReadiness.Check> checks = DeviceReadiness.checks(in);

        DeviceReadiness.Level overall = DeviceReadiness.overall(checks);
        int n = DeviceReadiness.toImprove(checks);
        TextView title = findViewById(R.id.SaiPenReadyTitle), sub = findViewById(R.id.SaiPenReadySub);
        switch (overall) {
            case LAG:
                title.setText(DeviceReadiness.saiTooOld(checks) ? R.string.saipen_ready_title_version
                    : DeviceReadiness.winTabOff(checks) ? R.string.saipen_ready_title_wintab : R.string.saipen_ready_title_lag);
                sub.setText(getResources().getQuantityString(R.plurals.saipen_ready_sub_lag, n, n));
                break;
            case BETTER:
                title.setText(R.string.saipen_ready_title_better);
                sub.setText(getResources().getQuantityString(R.plurals.saipen_ready_sub_better, n, n));
                break;
            default:
                title.setText(R.string.saipen_ready_title_ok);
                sub.setText(R.string.saipen_ready_sub_ok);
        }

        float dp = getResources().getDisplayMetrics().density;
        LinearLayout bar = findViewById(R.id.SaiPenReadyBar);
        bar.removeAllViews();
        for (int i = 0; i < checks.size(); i++) {
            View piece = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.setMarginStart((int) (3 * dp));
            piece.setLayoutParams(lp);
            piece.setBackground(rounded(levelColor(checks.get(i).level), 2 * dp));
            bar.addView(piece);
        }

        LinearLayout list = findViewById(R.id.SaiPenReadyList);
        list.removeAllViews();
        java.util.Locale loc = java.util.Locale.getDefault();
        for (DeviceReadiness.Check c : checks) list.addView(readyRow(c, in, loc, dp));
        /* a SAI that will most likely not work: say why without a tap */
        if (!readyListTouched) readyListOpen = DeviceReadiness.saiTooOld(checks);
        list.setVisibility(readyListOpen ? View.VISIBLE : View.GONE);
        TextView arrow = findViewById(R.id.SaiPenReadyArrow);
        arrow.setRotation(readyListOpen ? 90 : 0);
        findViewById(R.id.SaiPenReadyHead).setOnClickListener(v -> {
            readyListTouched = true;
            readyListOpen = !readyListOpen;
            list.setVisibility(readyListOpen ? View.VISIBLE : View.GONE);
            arrow.animate().rotation(readyListOpen ? 90 : 0).setDuration(150).start();
        });
        card.setVisibility(View.VISIBLE);
    }

    private static int levelColor(DeviceReadiness.Level level) {
        switch (level) {
            case OK: return 0xFF0288D1;      /* the accent blue: all is well */
            case BETTER: return 0xFF9AA3AD;  /* a quiet grey: could be better, no alarm */
            case LAG: return 0xFFE57373;
            default: return 0xFF4A5058;
        }
    }

    private static android.graphics.drawable.GradientDrawable rounded(int color, float radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    /** One check: a dot, its name, its number, and what helps if it isn't fine. */
    private View readyRow(DeviceReadiness.Check c, DeviceReadiness.Input in, java.util.Locale loc, float dp) {
        String name, value, help = null;
        switch (c.kind) {
            case VERSION:
                name = getString(R.string.saipen_ready_version_name);
                String built = SaiVersion.words(in.saiDay);
                value = c.level == DeviceReadiness.Level.UNKNOWN ? getString(R.string.saipen_ready_unknown)
                    : getString(c.level == DeviceReadiness.Level.OK ? R.string.saipen_ready_version_ok
                        : c.level == DeviceReadiness.Level.LAG ? R.string.saipen_ready_version_old
                        : R.string.saipen_ready_version_new, built);
                help = getString(c.level == DeviceReadiness.Level.LAG ? R.string.saipen_ready_version_old_help
                    : R.string.saipen_ready_version_new_help);
                break;
            case WINTAB:
                name = getString(R.string.saipen_ready_wintab_name);
                value = getString(c.level == DeviceReadiness.Level.OK ? R.string.saipen_ready_wintab_ok
                    : in.winTab == WinTabCheck.State.VER1 ? R.string.saipen_ready_wintab_ver1
                    : c.level == DeviceReadiness.Level.LAG ? R.string.saipen_ready_wintab_off : R.string.saipen_ready_wintab_unknown);
                help = getString(in.winTab == WinTabCheck.State.VER1 ? R.string.saipen_ready_wintab_ver1_help
                    : R.string.saipen_ready_wintab_help);
                break;
            case MEMORY:
                name = getString(R.string.saipen_ready_memory_name);
                value = c.level == DeviceReadiness.Level.UNKNOWN ? getString(R.string.saipen_ready_unknown)
                    : getString(R.string.saipen_ready_memory_value, gb(in.availMb, loc), gb(in.totalMb, loc));
                help = getString(R.string.saipen_ready_memory_help);
                break;
            case BATTERY:
                name = getString(R.string.saipen_ready_battery_name);
                value = getString(in.powerSave ? R.string.saipen_ready_battery_saver : R.string.saipen_ready_battery_ok);
                help = getString(R.string.saipen_ready_battery_help);
                break;
            case BACKGROUND:
                name = getString(R.string.saipen_ready_background_name);
                value = getString(in.backgroundRestricted ? R.string.saipen_ready_background_restricted
                    : R.string.saipen_ready_background_ok);
                help = getString(R.string.saipen_ready_background_help);
                break;
            case TEMPERATURE:
                name = getString(R.string.saipen_ready_heat_name);
                value = getString(c.level == DeviceReadiness.Level.UNKNOWN ? R.string.saipen_ready_unknown
                    : c.level == DeviceReadiness.Level.LAG ? R.string.saipen_ready_heat_hot
                    : c.level == DeviceReadiness.Level.BETTER ? R.string.saipen_ready_heat_warm : R.string.saipen_ready_heat_ok);
                help = getString(R.string.saipen_ready_heat_help);
                break;
            case STORAGE:
                name = getString(R.string.saipen_ready_storage_name);
                value = c.level == DeviceReadiness.Level.UNKNOWN ? getString(R.string.saipen_ready_unknown)
                    : getString(R.string.saipen_ready_storage_value, gb(in.freeDiskMb, loc));
                help = getString(R.string.saipen_ready_storage_help);
                break;
            case SHARPNESS:
                name = getString(R.string.saipen_ready_sharp_name);
                value = c.currentMs >= 0 ? getString(R.string.saipen_ready_sharp_ms, in.sharpness, c.currentMs)
                    : getString(R.string.saipen_ready_sharp_value, in.sharpness);
                if (c.level == DeviceReadiness.Level.BETTER)
                    help = getString(R.string.saipen_ready_sharp_help, c.fasterSharpness, c.fasterMs, c.currentMs);
                break;
            default:
                name = getString(R.string.saipen_ready_past_name);
                value = in.pastMs >= 0 ? getString(R.string.saipen_ready_past_value, in.pastMs)
                    : getString(R.string.saipen_ready_past_none);
                help = getString(R.string.saipen_ready_past_help);
        }
        boolean showHelp = c.level == DeviceReadiness.Level.BETTER || c.level == DeviceReadiness.Level.LAG;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, (int) (8 * dp), 0, (int) (2 * dp));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams((int) (9 * dp), (int) (9 * dp));
        dl.setMarginEnd((int) (10 * dp));
        dot.setLayoutParams(dl);
        dot.setBackground(rounded(levelColor(c.level), 4.5f * dp));
        row.addView(dot);
        TextView nameView = new TextView(this);
        nameView.setText(name);
        nameView.setTextSize(14);
        nameView.setTextColor(0xFFFFFFFF);
        row.addView(nameView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextSize(13);
        valueView.setTextColor(0xB3FFFFFF);
        row.addView(valueView);
        if (c.kind == DeviceReadiness.Kind.WINTAB || c.kind == DeviceReadiness.Kind.VERSION || c.kind == DeviceReadiness.Kind.PAST) {
            android.widget.ImageView info = new android.widget.ImageView(this);
            info.setImageResource(R.drawable.ic_saipen_info);
            LinearLayout.LayoutParams il = new LinearLayout.LayoutParams((int) (20 * dp), (int) (20 * dp));
            il.setMarginStart((int) (8 * dp));
            row.addView(info, il);
            box.setOnClickListener(c.kind == DeviceReadiness.Kind.WINTAB ? v -> winTabInfo()
                : c.kind == DeviceReadiness.Kind.PAST ? v -> pastInfo() : v -> versionInfo(in.saiDay));
        }
        box.addView(row);
        if (showHelp && help != null) {
            TextView helpView = new TextView(this);
            if (c.kind == DeviceReadiness.Kind.BATTERY && in.powerSave) {
                /* the app may not turn it off, but it can open the page where you do */
                helpView.setText(help + " " + getString(R.string.saipen_ready_battery_open));
                helpView.setOnClickListener(v -> openBatterySaverSettings());
            }
            else if (c.kind == DeviceReadiness.Kind.VERSION) {
                helpView.setText(help + " " + getString(R.string.saipen_ready_version_open));
                helpView.setOnClickListener(v -> openPage(getString(R.string.saipen_versions_url)));
            }
            else if (c.kind == DeviceReadiness.Kind.BACKGROUND) {
                helpView.setText(help + " " + getString(R.string.saipen_ready_background_open));
                helpView.setOnClickListener(v -> SaiEndedNotice.openAppSettings(this));
            }
            else helpView.setText(help);
            helpView.setTextSize(12);
            helpView.setTextColor(levelColor(c.level));
            helpView.setPadding((int) (19 * dp), (int) (2 * dp), 0, 0);
            box.addView(helpView);
        }
        return box;
    }

    /** Which SAIs work here: the README's table, and where to get one. */
    private void versionInfo(int saiDay) {
        String now, day = SaiVersion.words(saiDay);
        switch (SaiVersion.state(saiDay)) {
            case TESTED: now = getString(R.string.saipen_version_info_ok, day); break;
            case NOT_TESTED: now = getString(R.string.saipen_version_info_new, day); break;
            case OLD: now = getString(R.string.saipen_version_info_old, day); break;
            default: now = getString(R.string.saipen_version_info_unknown);
        }
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_ready_version_name)
            .setMessage(now + "\n\n" + getString(R.string.saipen_version_info))
            .setPositiveButton(R.string.saipen_version_works, (d, w) -> openPage(getString(R.string.saipen_versions_url)))
            .setNeutralButton(R.string.saipen_version_get, (d, w) -> openPage(SAI_SITE))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** A web page; a device without a browser gets the address to read. */
    private void openPage(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        }
        catch (android.content.ActivityNotFoundException e) {
            message(url);
        }
    }

    /** When the last sessions were counted anew, as in the logs' names; none: all count. */
    private static final String PREF_SPEED_SINCE = "saipen_speed_since";

    private SpeedHistory speedHistory() {
        return SpeedHistory.fromFolder(new File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), SpeedSession.FOLDER),
            prefs.getString(PREF_SPEED_SINCE, ""));
    }

    /** What "Last sessions" counts, and "Start counting again". The logs stay; without speed logs
     *  nothing new would ever be counted, so it switches them on, and says so. */
    private void pastInfo() {
        SpeedHistory h = speedHistory();
        boolean logs = prefs.getBoolean(SpeedSession.PREF_SPEED_LOG, FirstRun.SPEED_LOG);
        String text = getString(R.string.saipen_past_info, SpeedHistory.RECENT);
        if (!h.newest.isEmpty()) text += "\n\n" + getString(R.string.saipen_past_counted, h.recentSessions, h.newest.substring(0, 10));
        if (!logs) text += "\n\n" + getString(R.string.saipen_past_logs_off);
        text += "\n\n" + getString(R.string.saipen_past_again_info);
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_ready_past_name).setMessage(text)
            .setPositiveButton(R.string.saipen_past_again, (d, w) -> {
                prefs.edit().putString(PREF_SPEED_SINCE, new java.text.SimpleDateFormat("yyyy-MM-dd HH-mm-ss", java.util.Locale.ROOT)
                    .format(new java.util.Date())).putBoolean(SpeedSession.PREF_SPEED_LOG, true).apply();
                android.widget.CompoundButton box = findViewById(R.id.SaiPenSpeedLog);
                if (box != null) box.setChecked(true);
                showReadiness();
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    /** Which pen setting SAI needs, why, and where it is. */
    private void winTabInfo() {
        String stored = prefs.getString(WinTabCheck.PREF, null), when = WinTabCheck.when(stored);
        String last;
        switch (WinTabCheck.seen(stored)) {
            case OPEN: last = getString(R.string.saipen_wintab_last_ok, when); break;
            case NOT_OPEN: last = getString(R.string.saipen_wintab_last_off, when); break;
            case VER1: last = getString(R.string.saipen_wintab_last_ver1, when); break;
            default: last = getString(R.string.saipen_wintab_last_unknown);
        }
        messageWithPicture(getString(R.string.saipen_ready_wintab_name),
            last + "\n\n" + getString(R.string.saipen_wintab_info), R.drawable.saipen_wintab_api);
    }

    private void openBatterySaverSettings() {
        for (String action : new String[]{android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS,
                                          android.provider.Settings.ACTION_SETTINGS}) {
            try {
                startActivity(new android.content.Intent(action));
                return;
            }
            catch (android.content.ActivityNotFoundException ignored) {}
        }
    }

    private static String gb(long mb, java.util.Locale loc) {
        return String.format(loc, "%.1f", mb / 1024f);
    }

    /* ---- Report a problem (BugReport) ---- */

    /** Everything that helps with a bug report, as text (BugReport says
     *  what never goes in). */
    /** The report's last lines of CpuSamples: about the last five sessions. */
    private static final int REPORT_CPU_LINES = 30;

    private String bugReportText() {
        String versionName = "?";
        try {
            versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        }
        catch (Exception ignored) {}
        BugReport r = new BugReport(versionName, SaiEndedNotice.versionCode(this));
        java.util.Locale root = java.util.Locale.ROOT;

        /* the device */
        r.add("Device", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        r.add("Android", android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")");
        String oneUi = PinchLogs.oneUi();
        if (oneUi != null) r.add("One UI", oneUi);
        String soc = android.os.Build.VERSION.SDK_INT >= 31
            ? android.os.Build.SOC_MANUFACTURER + " " + android.os.Build.SOC_MODEL : android.os.Build.HARDWARE;
        r.add("Processor", soc);
        FastCores fc = cpuCores();
        int n = fc.cores.length;
        if (n > 0) {
            int[] values = new int[n];
            boolean pct = fc.fromCapacity;
            for (int i = 0; i < n; i++) values[i] = pct ? fc.strengthPercent(i) : (int) (fc.speed[i] / 1000);
            r.add("Cores", BugReport.cores(values, fc.fast.length, pct ? "%" : " MHz"));
        }
        else r.add("Cores", String.valueOf(Runtime.getRuntime().availableProcessors()));
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        r.add("Display", Math.max(dm.widthPixels, dm.heightPixels) + "x" + Math.min(dm.widthPixels, dm.heightPixels)
            + ", " + Math.round(getWindowManager().getDefaultDisplay().getRefreshRate()) + " Hz, " + dm.densityDpi + " dpi");

        /* the device right now */
        r.heading("Right now");
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am != null) {
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            r.item("Memory", BugReport.gb(mi.availMem >> 20) + " of " + BugReport.gb(mi.totalMem >> 20) + " GB free"
                + (mi.lowMemory ? ", Android says low" : ""));
        }
        try {
            r.item("Storage", BugReport.gb(new android.os.StatFs(Environment.getExternalStorageDirectory().getPath())
                .getAvailableBytes() >> 20) + " GB free");
        }
        catch (RuntimeException ignored) {}
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        android.os.BatteryManager bm = (android.os.BatteryManager) getSystemService(BATTERY_SERVICE);
        String battery = bm != null ? bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%" : "?";
        if (bm != null && bm.isCharging()) battery += ", charging";
        if (pm != null) battery += ", battery saver " + BugReport.onOff(pm.isPowerSaveMode());
        r.item("Battery", battery);
        r.item("Runs in the background", backgroundUnrestricted() ? "unrestricted" : "restricted by battery optimization");
        if (pm != null && android.os.Build.VERSION.SDK_INT >= 29) r.item("Temperature", BugReport.thermal(pm.getCurrentThermalStatus()));

        /* SAI */
        r.heading("SAI");
        if (saiDir != null) {
            String build = BugReport.saiBuild(saiDir.getName(), SaiLocator.buildDay(new File(saiDir, SaiLocator.EXE)));
            r.item("Build", build != null ? build : "not known (SAI's title bar shows it)");
            r.item("Bits", String.valueOf(SaiLocator.exeBits(new File(saiDir, "sai2.exe"))));
        }
        else r.item("Found", "no");
        if (container != null) r.item("Licence added", SaiLocator.installedLicences(saiV2Dir()).isEmpty() ? "no" : "yes");
        r.item("SAI uses WinTab", WinTabCheck.report(prefs, saiDir));
        r.item("Settings from a PC or brush packs", BrushImport.hasSaiSettings(SaiPenSetup.settingsFolder()) ? "yes" : "no");

        /* SAI Pen's own settings */
        r.heading("Pen's settings");
        int h = screenHeight();
        r.item("Screen sharpness", h + (h == SaiLocator.defaultScreenHeight(shortSide()) ? " (default)" : ""));
        r.item("SAI2's UI size", saiSizeNote(saiSizes));
        r.item("Faster ink", FasterInk.words(prefs));
        r.item("Screen drawing", FrontBuffer.readMode(getFilesDir()).name().toLowerCase(root).replace('_', ' '));
        r.item("Fast processor cores", SaiCores.readMode(getFilesDir()).name().toLowerCase(root));
        int stored = prefs.getInt(SaiProcessors.PREF, SaiProcessors.AUTO), seen = saiProcessors();
        r.item("Processors SAI sees", (seen == SaiProcessors.ALL ? "all" : String.valueOf(seen))
            + (stored == SaiProcessors.AUTO ? " (recommended)" : " (chosen)"));
        /* by itself, no switch: as SAI's last start left it */
        r.item("Freeze fix", FreezeFix.words(prefs.getString(FreezeFix.PREF, null)));
        PenPressure.Feel feel = PenPressure.read(prefs);
        int preset = PenPressure.presetIndex(feel);
        r.item("Pen pressure", (preset < 0 ? "custom" : "preset " + preset) + ", shape " + feel.gamma
            + ", lightest touch " + feel.floor + ", full at " + feel.fullAt);
        r.item("Palm rejection", "Android's palm " + BugReport.onOff(prefs.getBoolean(PalmFilter.PREF_PALM_ANDROID, FirstRun.PALM_ANDROID))
            + ", pen near " + BugReport.onOff(prefs.getBoolean(PalmFilter.PREF_PALM_PEN_NEAR, FirstRun.PALM_PEN_NEAR))
            + " (" + PalmFilter.penQuietMs(prefs.getInt(PalmFilter.PREF_PALM_PEN_QUIET_MS, (int) PalmFilter.PEN_QUIET_MS)) + " ms after)"
            + ", large touches " + BugReport.onOff(prefs.getBoolean(PalmFilter.PREF_PALM_BIG, FirstRun.PALM_BIG)));
        r.item("SAI's language", SaiLanguage.target(prefs.getString(SaiLanguage.PREF_CHOICE, null), SaiPenSetup.deviceLanguage())
            + (prefs.getString(SaiLanguage.PREF_CHOICE, null) == null ? " (as the device)" : " (chosen)"));
        r.item("Font for Japanese text", prefs.getString(FontLink.PREF_FONT, FontLink.DEFAULT_FONT));
        r.item("Timelapse", BugReport.onOff(prefs.getBoolean(PREF_TIMELAPSE, FirstRun.TIMELAPSE)));
        r.item("Processor meter over SAI", BugReport.onOff(prefs.getBoolean(CpuMeter.PREF_ON, CpuMeter.ON_BY_DEFAULT)));
        r.item("Speed log", BugReport.onOff(prefs.getBoolean(SpeedSession.PREF_SPEED_LOG, FirstRun.SPEED_LOG)));
        r.item("On-screen keys", BugReport.onOff(prefs.getBoolean(FloatingKeys.PREF_ON, FloatingKeys.ON_BY_DEFAULT)));
        r.item("Gestures changed", String.valueOf(Gestures.changed(Gestures.actions(prefs.getAll()))));
        TwoFingerWays two = TwoFingerWays.read(prefs.getAll());
        r.item("Two fingers", "zoom " + two.zoomWords() + "; move " + two.moveWords() + "; rotate " + two.turnWords()
            + "; " + two.touchWords());
        r.item("Start SAI right away", BugReport.onOff(prefs.getBoolean(PREF_AUTOSTART, FirstRun.AUTOSTART)));

        /* Winlator's settings and Box64: changed there, they change how SAI runs */
        r.heading("Winlator settings");
        r.item("Background protection", BugReport.onOff(prefs.getBoolean("enable_background_protection", true)));
        r.item("Wakelock when locked", BugReport.onOff(prefs.getBoolean("enable_background_wakelock", false)));
        r.item("Move cursor to touchpoint", BugReport.onOff(prefs.getBoolean("move_cursor_to_touchpoint", true)));
        r.item("Capture pointer on external mouse", BugReport.onOff(prefs.getBoolean("capture_pointer_on_external_mouse", true)));
        r.item("Cursor speed", String.format(root, "%.2f", prefs.getFloat("cursor_speed", 1.0f)));
        r.item("Cursor size", String.format(root, "%.2f", prefs.getFloat("cursor_scale", 1.0f)));
        String box64Preset = prefs.getString("box64_preset", com.winlator.box64.Box64Preset.DEFAULT);
        r.item("Box64 preset", box64Preset);
        r.item("Box64 version", prefs.getString("box64_version", null));
        if (container != null) {
            String cp = container.getBox64Preset();
            if (cp != null && !cp.equals(box64Preset)) r.item("Box64 preset of SAI's container", cp);
            try {
                r.item("Box64 variables", com.winlator.box64.Box64PresetManager.getEnvVars(this,
                    cp != null ? cp : box64Preset).toString());
            }
            catch (RuntimeException ignored) {}
            r.item("Wine", container.getWineVersion());
            r.item("Graphics driver", container.getGraphicsDriver());
            r.item("DX wrapper", container.getDXWrapper());
            r.item("Environment variables", container.getEnvVars());
        }

        /* Wine's desktop and SAI's window at the start: did SAI keep its input (DesktopWatch, #14) */
        java.util.List<String> starts = DesktopWatch.lastStarts(prefs);
        r.heading("Start order, last starts (Wine's desktop, SAI's window)");
        if (starts.isEmpty()) r.line(2, "nothing noted yet");
        for (String s : starts) r.line(2, s);

        /* our DLL making SAI active (SaiWake, #14, #18): fgBefore is the window
         * that had the foreground before, the target is SAI's main window */
        r.heading("SAI made active (our DLL's wake log, last lines)");
        java.util.List<String> wakes = container == null ? new java.util.ArrayList<>()
            : SaiWake.lastLines(new File(container.getRootDir(), SaiWake.WAKE_LOG), 12);
        if (wakes.isEmpty()) r.line(2, "nothing noted yet");
        for (String s : wakes) r.line(2, s);

        /* SAI's windows when they changed: a question hidden behind SAI's window, the focus (SaiWindowLog) */
        r.heading("SAI's windows, last changes (a question behind SAI's window? the focus?)");
        java.util.List<String> windows = container == null ? java.util.Collections.emptyList()
            : SaiWindowLog.last(new File(container.getRootDir(), ".wine/drive_c"), SaiWindowLog.REPORT_LINES);
        if (windows.isEmpty()) r.line(2, "nothing noted yet");
        for (String w : windows) r.line(2, w);

        /* how long SAI took to start, each Pen version by itself (StartTimes) */
        r.heading("SAI's start, per Pen version (until SAI can be used)");
        java.util.List<String> startTimes = StartTimes.report(getFilesDir(), new File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), SpeedSession.FOLDER));
        if (startTimes.isEmpty()) r.line(2, "nothing noted yet");
        for (String s : startTimes) r.line(2, s);

        /* how fast SAI drew here */
        r.heading("Speed (this device's speed logs)");
        SpeedHistory history = speedHistory();
        r.item("Last sessions", history.recentMs >= 0 ? history.recentMs + " ms from pen to screen (median)" : "not enough strokes yet");
        for (java.util.Map.Entry<Integer, CoresCompare.Result> e : history.bySharpness.entrySet()) {
            int ms = e.getValue().median();
            r.item("At sharpness " + e.getKey(), (ms >= 0 ? ms + " ms" : "too few strokes")
                + ", " + e.getValue().sessions + " session(s), " + e.getValue().strokes() + " strokes");
        }

        /* SAI's processor use now and then, and when it filled its cores (CpuSamples) */
        java.util.List<String> cpu = CpuSamples.lines(getFilesDir());
        r.heading("SAI's processor use, last sessions (100% = one core, now and then)");
        if (cpu.isEmpty()) r.line(2, "nothing noted yet");
        for (int i = Math.max(0, cpu.size() - REPORT_CPU_LINES); i < cpu.size(); i++) r.line(2, cpu.get(i).trim().startsWith("session") ? cpu.get(i).trim() : "  " + cpu.get(i).trim());

        /* how two-finger zoom, scroll and turn went (PinchLog) */
        java.util.List<String> pinches = PinchLogs.lines(getFilesDir());
        r.heading("Two-finger zoom, scroll and turn, last ones (median, max)");
        if (pinches.isEmpty()) r.line(2, "none yet");
        for (int i = Math.max(0, pinches.size() - PinchLog.REPORT_LINES); i < pinches.size(); i++) r.line(2, pinches.get(i).trim());

        r.heading("Last time SAI did not close by itself");
        r.item("What", prefs.getString(SaiEndedNotice.PREF_LAST, "never noticed"));

        /* SAI that stopped answering, or kept a core busy that long: what went on inside it (FreezeLog) */
        r.heading("Times SAI stood still (newest first, up to " + FreezeLog.MAX + ")");
        r.entries(FreezeLog.entries(getFilesDir()));

        r.heading("Last crashes (newest first, up to " + CrashLog.MAX + ")");
        r.entries(CrashLog.entries(getFilesDir()));

        /* errors that ended nothing (Guard): a part of Pen that did not work */
        r.heading("Errors Pen caught and went on after (newest first)");
        r.entries(Guard.entries(getFilesDir()));

        /* what SAI itself noted: a crash inside it, a file it could not read (SaiErrorLog) */
        r.heading("Errors SAI wrote down itself (its last " + SaiErrorLog.REPORT_FILES + " sessions with any, newest first)");
        addSaiErrors(r, SaiErrorLog.REPORT_FILES, "none noted");
        return r.text();
    }

    private void addSaiErrors(BugReport r, int files, String none) {
        java.util.List<java.util.List<String>> errors = container == null ? java.util.Collections.emptyList()
            : SaiErrorLog.newest(saiV2Dir(), files);
        if (errors.isEmpty()) r.line(2, none);
        for (java.util.List<String> file : errors)
            for (int i = 0; i < file.size(); i++) r.line(i == 0 ? 2 : 5, file.get(i));
    }

    /** Help, "SAI's own error log": all of it to read, Copy or Share. The
     *  report carries the newest part of it by itself. */
    private void showSaiErrors() {
        String versionName = "?";
        try {
            versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        BugReport r = new BugReport(versionName, SaiEndedNotice.versionCode(this));
        r.add("Device", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + ", Android " + android.os.Build.VERSION.RELEASE);
        r.heading("Errors SAI wrote down itself (newest first)");
        addSaiErrors(r, SaiErrorLog.ALL_FILES, getString(R.string.saipen_sai_errors_none));
        final String text = r.text();
        float dp = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * dp);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, (int) (4 * dp), pad, 0);
        TextView intro = new TextView(this);
        intro.setText(R.string.saipen_sai_errors_intro);
        intro.setTextColor(0xB31D1F23);   /* the dialog is light, the screen's theme is dark */
        intro.setTextSize(13);
        intro.setPadding(0, 0, 0, (int) (8 * dp));
        box.addView(intro);
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFF1D1F23);
        view.setTextIsSelectable(true);
        view.setTypeface(android.graphics.Typeface.MONOSPACE);
        view.setTextSize(12);
        box.addView(view);
        android.widget.ScrollView outer = new android.widget.ScrollView(this);
        outer.addView(box);
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_sai_errors)
            .setView(outer)
            .setPositiveButton(R.string.saipen_report_copy, (d, w) -> {
                if (ReportPage.copy(this, text))
                    android.widget.Toast.makeText(this, R.string.saipen_report_copied, android.widget.Toast.LENGTH_LONG).show();
            })
            .setNeutralButton(R.string.saipen_report_share, (d, w) -> {
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
                try {
                    startActivity(Intent.createChooser(send, getString(R.string.saipen_sai_errors)));
                } catch (Exception ignored) {
                }
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** Is SAI Pen off battery optimization (Settings > Apps > SAI Pen > Battery: Unrestricted)? */
    private boolean backgroundUnrestricted() {
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    /** Test a device: what a pen, tablet, keyboard or controller sends,
     *  headed by which Pen and which device (as Report a problem says it). */
    /** Report a problem: a pen, keyboard or controller goes through the device
     *  check first (its text with the report under it); anything else gets
     *  the report right away. */
    /** Help lists what can be wrong, one row each (ProblemKind): a page to
     *  pick from, not a pop-up (owner, 2026-12-17). */
    private void fillProblemKinds() {
        LinearLayout box = findViewById(R.id.SaiPenReportKinds);
        if (box == null) return;
        box.removeAllViews();
        for (ProblemKind k : ProblemKind.values()) {
            View row = getLayoutInflater().inflate(R.layout.saipen_problem_row, box, false);
            ((TextView) row.findViewById(R.id.SaiPenProblemTitle)).setText(problemTitle(k));
            ((TextView) row.findViewById(R.id.SaiPenProblemSub)).setText(problemSub(k));
            row.findViewById(R.id.SaiPenProblemRow).setOnClickListener(v -> report(k));
            box.addView(row);
        }
    }

    private static int problemTitle(ProblemKind k) {
        switch (k) {
            case PEN: return R.string.saipen_problem_pen;
            case KEYS: return R.string.saipen_problem_keys;
            case NOT_REACTING: return R.string.saipen_problem_not_reacting;
            case CRASH: return R.string.saipen_problem_crash;
            case WONT_START: return R.string.saipen_problem_wont_start;
            case SLOW: return R.string.saipen_problem_slow;
            default: return R.string.saipen_problem_other;
        }
    }

    private static int problemSub(ProblemKind k) {
        switch (k) {
            case PEN: return R.string.saipen_problem_pen_sub;
            case KEYS: return R.string.saipen_problem_keys_sub;
            case NOT_REACTING: return R.string.saipen_problem_not_reacting_sub;
            case CRASH: return R.string.saipen_problem_crash_sub;
            case WONT_START: return R.string.saipen_problem_wont_start_sub;
            case SLOW: return R.string.saipen_problem_slow_sub;
            default: return R.string.saipen_problem_other_sub;
        }
    }

    private void report(ProblemKind k) {
        if (k.deviceCheck) showDeviceTest(k);
        else showKindReport(k);
    }

    private void showDeviceTest(ProblemKind k) {
        java.util.List<String> header = new java.util.ArrayList<>();
        String versionName = "?";
        try {
            versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        header.add("Pen " + versionName + " (" + SaiEndedNotice.versionCode(this) + ")");
        header.add("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        header.add("Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")");
        new DeviceTestDialog(this, header).withReport(k.head("") + bugReportText()).show();
    }

    /** After SAI ended by itself (SaiEndedNotice): the crash report. */
    private void showBugReport() {
        showKindReport(ProblemKind.CRASH);
    }

    /** One kind's report: a tip to try first for some, their own words, the
     *  report to read; Copy or Share. Nothing is sent by itself. */
    private void showKindReport(ProblemKind k) {
        final String body = bugReportText();
        float dp = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * dp);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, (int) (4 * dp), pad, 0);
        int tip = k == ProblemKind.NOT_REACTING ? R.string.saipen_problem_tip_not_reacting
            : k == ProblemKind.SLOW ? R.string.saipen_problem_tip_slow : 0;
        // The screen's theme is dark (white text) but this dialog is light.
        if (tip != 0) {
            TextView t = new TextView(this);
            t.setText(tip);
            t.setTextColor(0xFF1D1F23);
            t.setTextSize(14);
            t.setPadding(0, 0, 0, (int) (10 * dp));
            box.addView(t);
        }
        android.widget.EditText words = new android.widget.EditText(this);
        words.setHint(R.string.saipen_report_words_hint);
        words.setTextColor(0xFF1D1F23);
        words.setHintTextColor(0x991D1F23);
        words.setMinLines(2);
        words.setMaxLines(5);
        words.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        box.addView(words);
        TextView intro = new TextView(this);
        intro.setText(R.string.saipen_report_intro);
        intro.setTextColor(0xB31D1F23);
        intro.setTextSize(13);
        intro.setPadding(0, (int) (10 * dp), 0, (int) (6 * dp));
        box.addView(intro);
        Button page = new Button(this);
        page.setText(R.string.saipen_report_page);
        page.setAllCaps(false);
        page.setOnClickListener(v -> ReportPage.copyAndOpen(this, k.head(words.getText().toString()) + body));
        box.addView(page);
        TextView view = new TextView(this);
        view.setText(body);
        view.setTextColor(0xFF1D1F23);
        view.setTextIsSelectable(true);
        view.setTypeface(android.graphics.Typeface.MONOSPACE);
        view.setTextSize(12);
        /* one scroll for all of it: the report in a scroll of its own inside
         * this one did not move, the outer one took the finger (0.7.2, the
         * owner's Tab S6 Lite, 2026-12-22) */
        box.addView(view);
        android.widget.ScrollView outer = new android.widget.ScrollView(this);
        outer.addView(box);
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(problemTitle(k))
            .setView(outer)
            .setPositiveButton(R.string.saipen_report_copy, (d, w) -> {
                String text = k.head(words.getText().toString()) + body;
                if (ReportPage.copy(this, text))
                    android.widget.Toast.makeText(this, R.string.saipen_report_copied, android.widget.Toast.LENGTH_LONG).show();
            })
            .setNeutralButton(R.string.saipen_report_share, (d, w) -> {
                String text = k.head(words.getText().toString()) + body;
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
                try {
                    startActivity(Intent.createChooser(send, getString(R.string.saipen_report)));
                } catch (Exception ignored) {
                }
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /* ---- how much you draw (DrawingStats) ---- */

    /** Today, the last 7 days and the days in a row on the card's tiles
     *  ("—" before anything was drawn); read off the screen's thread. */
    private void showStats() {
        File file = new File(getFilesDir(), DrawingStats.FILE);
        others.execute(() -> {
            java.util.Map<String, DrawingStats.Day> days = DrawingStats.load(file).days();
            java.time.LocalDate today = java.time.LocalDate.now();
            DrawingStats.Day day = DrawingStats.lastDays(days, today, 1);
            DrawingStats.Day week = DrawingStats.lastDays(days, today, 7);
            int streak = DrawingStats.streak(days, today);
            double[] perDay = new double[7];
            for (int i = 0; i < 7; i++) {
                DrawingStats.Day d = days.get(today.minusDays(6 - i).toString());
                perDay[i] = d == null ? 0 : d.activeSeconds;
            }
            ui.post(() -> {
                if (isFinishing()) return;
                showWeekBars(perDay, today);
                ((TextView) findViewById(R.id.SaiPenStatToday)).setText(tile(day));
                ((TextView) findViewById(R.id.SaiPenStatWeek)).setText(tile(week));
                ((TextView) findViewById(R.id.SaiPenStatStreak)).setText(streak == 0 ? "—"
                    : getResources().getQuantityString(R.plurals.saipen_days, streak, streak));
                /* the same days in a row, as a flame on the Stats button */
                TextView badge = findViewById(R.id.SaiPenTileStreak);
                badge.setText(String.valueOf(streak));
                badge.setVisibility(streak > 0 ? View.VISIBLE : View.GONE);
            });
        });
    }

    /** Seven bars, minutes drawn a day, the oldest on the left and today on
     *  the right in the accent blue; a day without drawing is a flat stub. */
    private void showWeekBars(double[] seconds, java.time.LocalDate today) {
        LinearLayout bars = findViewById(R.id.SaiPenWeekBars);
        if (bars == null) return;
        bars.removeAllViews();
        bars.setBaselineAligned(false);
        float dp = getResources().getDisplayMetrics().density;
        double max = 0;
        for (double s : seconds) max = Math.max(max, s);
        java.util.Locale loc = java.util.Locale.getDefault();
        int secondary = 0xFF9AA3AD;
        for (int i = 0; i < seconds.length; i++) {
            java.time.LocalDate day = today.minusDays(seconds.length - 1 - i);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            TextView minutes = new TextView(this);
            minutes.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
            minutes.setTextColor(secondary);
            minutes.setGravity(android.view.Gravity.CENTER);
            minutes.setText(barTime(seconds[i]));
            col.addView(minutes);
            View bar = new View(this);
            boolean drew = seconds[i] > 0;
            int h = drew ? (int) Math.max(4 * dp, 64 * dp * seconds[i] / max) : (int) (3 * dp);
            bar.setBackground(rounded(drew ? 0xFF0288D1 : 0xFF3A4047, 4 * dp));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams((int) (18 * dp), h);
            bp.topMargin = (int) (2 * dp);
            col.addView(bar, bp);
            TextView name = new TextView(this);
            name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
            name.setTextColor(i == seconds.length - 1 ? 0xFFECEFF2 : secondary);
            name.setGravity(android.view.Gravity.CENTER);
            name.setText(day.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, loc));
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            np.topMargin = (int) (4 * dp);
            col.addView(name, np);
            col.setContentDescription(name.getText() + ": " + (drew ? duration(seconds[i]) : "-"));
            /* as tall as its own text needs: a fixed height cut the day's
             *  name under the tallest bar when the device font is bigger */
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            cp.gravity = android.view.Gravity.BOTTOM;
            bars.addView(col, cp);
        }
    }

    /** The time over one of the week's bars, in hours and minutes in the
     *  app's language ("2 h" over "15 min"): a bare count of minutes such as
     *  135 said nothing about hours. Empty under a minute. */
    private String barTime(double seconds) {
        if (seconds < 60) return "";
        int m = (int) Math.round(seconds / 60);
        if (m < 60) return getString(R.string.saipen_bar_min, m);
        return m % 60 == 0 ? getString(R.string.saipen_bar_h, m / 60)
                           : getString(R.string.saipen_bar_h_min, m / 60, m % 60);
    }

    /** A tile's time: short enough for a third of a phone's width. */
    private String tile(DrawingStats.Day d) {
        if (d.strokes == 0) return "—";
        return d.activeSeconds < 60 ? getString(R.string.saipen_under_minute_short) : duration(d.activeSeconds);
    }

    private String duration(double seconds) {
        int m = (int) (seconds / 60);
        if (m < 1) return getString(R.string.saipen_stats_under_minute);
        if (m < 60) return getString(R.string.saipen_stats_min, m);
        return m % 60 == 0 ? getString(R.string.saipen_stats_h, m / 60)
                           : getString(R.string.saipen_stats_h_min, m / 60, m % 60);
    }

    /** A new recap's card on the start screen (Recaps.due makes the ones due
     *  first); a tap opens it, the cross puts it away. */
    private void showRecapCard() {
        View card = findViewById(R.id.SaiPenRecapCard);
        if (card == null) return;
        recapWorker.execute(() -> {
            Recap r;
            try {
                r = Recaps.due(this, prefs, java.time.LocalDate.now());
            }
            catch (RuntimeException e) {
                Guard.caught("recap: not made", e);
                r = null;
            }
            final Recap recap = r;
            ui.post(() -> {
                if (isFinishing()) return;
                card.setVisibility(recap == null ? View.GONE : View.VISIBLE);
                /* the year's recap opens by itself, once, the first time SAI Pen's
                   screen shows after 1 January (owner, 2026-12-05); the card is
                   for the month's. Not over another window (What's new): then
                   the card stays and it tries again next time. */
                if (recap != null && recap.kind == Recap.Kind.YEAR) {
                    ui.postDelayed(() -> {
                        if (isFinishing() || !hasWindowFocus() || card.getVisibility() != View.VISIBLE) return;
                        Recaps.cardDone(prefs, recap);
                        card.setVisibility(View.GONE);
                        Recaps.open(this, prefs, recapWorker, ui, recap);
                    }, 800);
                }
                /* pictures in recaps: asked once, a moment after the screen shows
                   (after a recap that opened by itself, it closing asks instead) */
                else ui.postDelayed(() -> Recaps.askPicturesOnce(this, prefs, recapWorker), 1500);
                if (recap == null) return;
                ((TextView) findViewById(R.id.SaiPenRecapTitle)).setText(RecapDialog.cardTitle(this, recap));
                card.setOnClickListener(v -> {
                    Recaps.cardDone(prefs, recap);
                    card.setVisibility(View.GONE);
                    Recaps.open(this, prefs, recapWorker, ui, recap);
                });
                findViewById(R.id.SaiPenRecapClose).setOnClickListener(v -> {
                    Recaps.cardDone(prefs, recap);
                    card.setVisibility(View.GONE);
                });
            });
        });
    }

    /** The full port of the macOS Statistics tab, loaded off the screen thread. */
    private void openStats() {
        File file = new File(getFilesDir(), DrawingStats.FILE);
        others.execute(() -> {
            java.util.Map<String, DrawingStats.Day> days = DrawingStats.load(file).days();
            ui.post(() -> {
                if (!isFinishing()) StatisticsDialog.show(this, days, this::exportStatsCsv);
            });
        });
    }

    private void exportStatsCsv(String csv) {
        exportStatsCsv(csv, "Drawing statistics.csv");
    }

    /** Also one drawing's statistics, from its Statistics window (DrawingsDialog). */
    void exportStatsCsv(String csv, String fileName) {
        statsCsv = csv;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        startActivityForResult(intent, REQUEST_STATS_EXPORT);
    }

    /* ---- timelapse: frames from SAI into a video ---- */

    /** The button shows when SAI has recorded frames. Not over a running SAI:
     *  TimelapseRecorder works on them then, and the video is made by itself
     *  once SAI has closed. */
    private void showVideoButton() {
        if (btnVideo == null || container == null || makingVideo) return;
        int n = SpeedSession.running() ? 0 : TimelapseVideo.countAll(container.getRootDir());
        btnVideo.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        btnVideo.setEnabled(true);
        /* about how long the video would be: the frames at 12 a second */
        btnVideo.setText(getString(R.string.saipen_make_video, n, Math.max(1, Math.round(n / (float) TimelapseVideo.FPS))));
        btnDiscardFrames.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        btnDiscardFrames.setEnabled(true);
    }

    /** No video this time: the frames go, and the next timelapse starts from scratch. */
    private void askDiscardFrames() {
        if (container == null || makingVideo) return;
        File root = container.getRootDir();
        int n = TimelapseVideo.countAll(root);
        if (n == 0) { showVideoButton(); return; }
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setMessage(getString(R.string.saipen_discard_frames_ask, n))
            .setPositiveButton(R.string.saipen_discard_frames_yes, (d, w) -> {
                makingVideo = true;   /* keeps both buttons still while the files go */
                btnVideo.setEnabled(false);
                btnDiscardFrames.setEnabled(false);
                worker.execute(() -> {
                    int left = TimelapseVideo.discardAll(root);
                    if (left > 0) Log.w(TAG, "timelapse: " + left + " file(s) could not be deleted");
                    runOnUiThread(() -> {
                        makingVideo = false;
                        showVideoButton();
                        showTimelapseRow();
                    });
                });
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** Back from SAI with frames recorded: the video is made by itself, no
     *  button needed (the Mac makes it as frames come; here it is made once
     *  SAI has closed, from frames already packed while drawing). Not while
     *  SAI still runs: SAI Pen's screen can be opened over a running SAI. */
    private void autoMakeVideo() {
        if (container == null || makingVideo) return;
        File root = container.getRootDir();
        worker.execute(() -> {
            if (SaiProcessWatch.isRunning(new File("/proc"), SaiLocator.EXE)) return;
            if (TimelapseVideo.countAll(root) == 0) return;
            runOnUiThread(() -> {
                if (!isFinishing() && !makingVideo) makeVideo(true);
            });
        });
    }

    private void makeVideo() {
        makeVideo(false);
    }

    /** `auto`: made by itself (autoMakeVideo): a short note at the end
     *  instead of a dialog to close; a same-drawing question still asks. */
    private void makeVideo(boolean auto) {
        if (container == null || makingVideo) return;
        makingVideo = true;
        btnVideo.setEnabled(false);
        btnDiscardFrames.setEnabled(false);
        File root = container.getRootDir();
        worker.execute(() -> {
            String message;
            DrawingLibrary.Pending question = null;
            DrawingLibrary library = null;
            try {
                TimelapseVideo.Made result = TimelapseVideo.makeAll(root, (done, total) -> runOnUiThread(
                    () -> btnVideo.setText(getString(R.string.saipen_making_video, done, total))),
                    CanvasTime.load(new File(getFilesDir(), CanvasTime.FILE)));
                List<File> made = result.videos;
                String[] paths = new String[made.size()];
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < paths.length; i++) {
                    paths[i] = made.get(i).getAbsolutePath();
                    names.append(i > 0 ? "\n" : "").append(made.get(i).getName());
                }
                /* so the gallery and the Files app see them at once */
                if (paths.length > 0) android.media.MediaScannerConnection.scanFile(this, paths, null, null);
                message = paths.length > 0 ? getString(R.string.saipen_video_done, names) : "";
                if (!result.skipped.isEmpty()) {
                    String skipped = TimelapseVideo.shownNames(result.skipped);
                    message += (message.isEmpty() ? "" : "\n\n") + (skipped.isEmpty()
                        ? getString(R.string.saipen_video_skipped_unnamed)
                        : getString(R.string.saipen_video_skipped, skipped));
                }
                library = result.library;
                if (library != null) question = library.questionAbout(result.filed);
            }
            catch (Throwable e) {
                /* also no memory for a frame: said here, or the button waited for ever */
                Guard.caught("making the timelapse video", e);
                message = getString(R.string.saipen_video_failed, String.valueOf(e.getMessage()));
            }
            final String text = message;
            final DrawingLibrary.Pending q = question;
            final DrawingLibrary lib = library;
            runOnUiThread(() -> {
                makingVideo = false;
                showVideoButton();
                showRecent();
                showTimelapseRow();
                if (isFinishing()) return;
                if (auto) {
                    if (!text.isEmpty()) Toast.makeText(this, text, Toast.LENGTH_LONG).show();
                    if (q != null) askContinues(lib, q, null);
                    return;
                }
                new AlertDialog.Builder(this, DIALOG_THEME).setMessage(text)
                    .setPositiveButton(android.R.string.ok, null)
                    .setNeutralButton(R.string.saipen_all_timelapses, (d, w) -> openTimelapses())
                    .setOnDismissListener(d -> { if (q != null) askContinues(lib, q, null); })
                    .show();
            });
        });
    }

    /** The Mac's question: a session that may continue a drawing was filed
     *  as its own; one tap joins it, "no" is never asked again. */
    void askContinues(DrawingLibrary lib, DrawingLibrary.Pending q, Runnable after) {
        DrawingLibrary.Drawing to = lib.drawing(q.candidateId);
        if (to == null || isFinishing()) return;
        /* the two pictures the question is about, side by side: how the
           earlier drawing ended, and how this session began */
        DrawingLibrary.Drawing from = lib.drawing(q.drawingId);
        int px = (int) (220 * getResources().getDisplayMetrics().density);
        worker.execute(() -> {
            File stillFile = TimelapseShelf.still(to);
            android.graphics.Bitmap ended = stillFile.isFile() ? pictureFile(stillFile, px) : null;
            android.graphics.Bitmap began = null;
            if (from != null) {
                for (DrawingLibrary.Piece p : from.pieces) {
                    if (!p.file.equals(q.pieceFile)) continue;
                    android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
                    try {
                        r.setDataSource(TimelapseShelf.pieceFile(from, p).getPath());
                        began = r.getFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    }
                    catch (RuntimeException e) {
                        Guard.caught("timelapse: no first frame for the question", e);
                    }
                    finally {
                        try { r.release(); } catch (Exception ignored) {}
                    }
                }
            }
            android.graphics.Bitmap first = began;
            ui.post(() -> showContinues(lib, q, to, ended, first, after));
        });
    }

    /** One picture with its caption, for the same-drawing question. */
    private View captioned(android.graphics.Bitmap b, String caption) {
        float dp = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout col = new android.widget.LinearLayout(this);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.widget.ImageView img = new android.widget.ImageView(this);
        img.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        img.setBackgroundColor(0xFF24282C);
        if (b != null) img.setImageBitmap(b);
        col.addView(img, new android.widget.LinearLayout.LayoutParams(-1, (int) (180 * dp)));
        TextView t = new TextView(this);
        t.setText(caption);
        t.setTextSize(13);
        t.setTextColor(StatisticsDialog.TEXT2);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(0, (int) (6 * dp), 0, 0);
        col.addView(t);
        return col;
    }

    private void showContinues(DrawingLibrary lib, DrawingLibrary.Pending q, DrawingLibrary.Drawing to,
                               android.graphics.Bitmap ended, android.graphics.Bitmap began, Runnable after) {
        if (isFinishing()) return;
        float dp = getResources().getDisplayMetrics().density;
        String name = timelapseName(to);
        String when = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            .format(new java.util.Date(DrawingLibrary.lastDrawn(to)));
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (20 * dp);
        box.setPadding(pad, (int) (8 * dp), pad, 0);
        TextView msg = new TextView(this);
        msg.setText(getString(R.string.saipen_continues, name, when));
        msg.setTextSize(15);
        msg.setTextColor(StatisticsDialog.TEXT);
        box.addView(msg);
        android.widget.LinearLayout pics = new android.widget.LinearLayout(this);
        android.widget.LinearLayout.LayoutParams half = new android.widget.LinearLayout.LayoutParams(0, -2, 1f);
        half.setMargins(0, (int) (12 * dp), (int) (6 * dp), 0);
        pics.addView(captioned(ended, getString(R.string.saipen_continues_ended, name)), half);
        android.widget.LinearLayout.LayoutParams half2 = new android.widget.LinearLayout.LayoutParams(0, -2, 1f);
        half2.setMargins((int) (6 * dp), (int) (12 * dp), 0, 0);
        pics.addView(captioned(began, getString(R.string.saipen_continues_began)), half2);
        box.addView(pics);
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_continues_title)
            .setView(box)
            .setPositiveButton(R.string.saipen_continues_yes, (d, w) -> worker.execute(() -> {
                try {
                    DrawingLibrary.Drawing joined = TimelapseShelf.accept(lib, q);
                    List<String> paths = new ArrayList<>();
                    for (int i = 0; joined != null && i < 8; i++) {
                        File j = TimelapseShelf.joined(joined, i);
                        if (j.isFile()) paths.add(j.getAbsolutePath());
                    }
                    if (!paths.isEmpty()) android.media.MediaScannerConnection.scanFile(this, paths.toArray(new String[0]), null, null);
                }
                catch (Exception e) {
                    Guard.caught("timelapse: joining", e);
                }
                if (after != null) runOnUiThread(after);
            }))
            .setNegativeButton(R.string.saipen_continues_no, (d, w) -> worker.execute(() -> {
                try {
                    TimelapseShelf.refuse(lib, q);
                }
                catch (Exception e) {
                    Guard.caught("timelapse: refusing", e);
                }
                if (after != null) runOnUiThread(after);
            }))
            .show();
    }

    /** Every drawing's timelapse, as the Mac's Videos tab: the window at
     *  once, its contents as they are read (TimelapsesDialog.open). */
    private void openTimelapses() {
        TimelapsesDialog.open(this, worker, android.os.SystemClock.uptimeMillis());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pose3dPage != null) pose3dPage.hide();
        worker.shutdown();
        thumbs.shutdownNow();
        recapWorker.shutdown();
        others.shutdown();
    }

    /* ---- first run: files permission, Wine, the container ---- */

    private void startup() {
        if (!hasStoragePermission()) {
            String[] permissions = {Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE};
            ActivityCompat.requestPermissions(this, permissions, REQUEST_STORAGE);
            return;
        }
        RootFS rootFS = RootFS.find(this);
        if (!rootFS.isValid() || rootFS.getVersion() < RootFSInstaller.LATEST_VERSION) {
            busy(R.string.saipen_installing);
            RootFSInstaller.install(this, this::startup);
            return;
        }
        busy(R.string.saipen_preparing);
        ensureContainer();
    }

    private boolean hasStoragePermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_STORAGE) return;
        if (hasStoragePermission()) startup();
        else idle(getString(R.string.saipen_need_storage));
    }

    /** One container for SAI: the one used before, else the first there is,
     *  else a new one. Its screen gets the display's shape at every start. */
    private void ensureContainer() {
        ContainerManager manager = new ContainerManager(this);
        Container chosen = manager.getContainerById(prefs.getInt(PREF_CONTAINER_ID, 0));
        if (chosen == null && !manager.getContainers().isEmpty()) chosen = manager.getContainers().get(0);
        if (chosen != null) {
            onContainer(chosen);
            return;
        }
        try {
            JSONObject data = new JSONObject();
            data.put("name", "SAI");
            data.put("screenSize", wineScreenSize());
            manager.createContainerAsync(data, created -> {
                if (created == null) idle(getString(R.string.saipen_container_failed));
                else {
                    // a new container: this device's own System ID (DeviceSerial)
                    DeviceSerial.writeIfMissing(this);
                    SharedPreferences.Editor e = prefs.edit().putLong(PREF_OWN_ID_SINCE, System.currentTimeMillis());
                    // a new install: SAI bigger than its own 100%, from its first start (SaiSize)
                    if (!prefs.contains(SaiSize.PREF)) e.putInt(SaiSize.PREF, FirstRun.SAI_SIZE);
                    e.apply();
                    showSaiSize.run();
                    onContainer(created);
                }
            });
        }
        catch (JSONException e) {
            idle(getString(R.string.saipen_container_failed));
        }
    }

    private void onContainer(Container c) {
        container = c;
        showVideoButton();
        autoMakeVideo();
        prefs.edit().putInt(PREF_CONTAINER_ID, c.id).apply();
        locate();
        showRecoverySize();
    }

    private String wineScreenSize() {
        DisplayMetrics dm = realMetrics();
        return ScreenTurn.wineScreenSize(dm.widthPixels, dm.heightPixels, screenHeight(),
            prefs.getBoolean(ScreenTurn.PREF_PORTRAIT, false));
    }

    private int shortSide() {
        DisplayMetrics dm = realMetrics();
        return Math.min(dm.widthPixels, dm.heightPixels);
    }

    /**
     * The whole display, system bars included: SAI's session is full screen.
     * THE TRAP: getResources().getDisplayMetrics() leaves the bars out, and
     * which ones depends on how the tablet is held (1930x1200 one time,
     * 2000x1128 another on the Tab S6 Lite), so Wine's screen came out
     * 1158x720 or 1596x900 instead of the display's 5:3, with black bars.
     */
    @SuppressWarnings("deprecation")
    private DisplayMetrics realMetrics() {
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        return dm;
    }

    /** The chosen height, if the display still has it (else the default). */
    private int screenHeight() {
        int shortSide = shortSide();
        int chosen = prefs.getInt(PREF_SCREEN_HEIGHT, 0);
        for (int h : SaiLocator.screenHeights(shortSide)) if (h == chosen) return h;
        return SaiLocator.defaultScreenHeight(shortSide);
    }

    /** Language: three rows, each opening a short list. SAI Pen's own
     *  words (AppLanguage), SAI's menus (SaiLanguage) and the font for
     *  Japanese text (FontLink); SAI's two are saved here and put into SAI
     *  before it starts (SaiPenSetup). */
    private void setUpLanguage() {
        /* SAI Pen: like the device, English, 日本語, Русский, 简体中文 (AppLanguage.CHOICES) */
        TextView appValue = findViewById(R.id.SaiPenAppLanguageValue);
        String app = AppLanguage.chosen(this);
        appValue.setText(AppLanguage.nameOf(app.isEmpty() ? AppLanguage.forDevice() : app));
        findViewById(R.id.SaiPenAppLanguageRow).setOnClickListener(v -> {
            String now = AppLanguage.chosen(this);
            String[] tags = AppLanguage.CHOICES;
            String[] labels = new String[tags.length];
            int checked = 0;
            for (int i = 0; i < tags.length; i++) {
                labels[i] = tags[i].isEmpty()
                    ? getString(R.string.saipen_language_device, AppLanguage.nameOf(AppLanguage.forDevice()))
                    : AppLanguage.nameOf(tags[i]);
                if (tags[i].equals(now)) checked = i;
            }
            pickOne(R.string.saipen_lang_app_pick, labels, checked, i -> {
                if (!tags[i].equals(AppLanguage.chosen(this))) AppLanguage.choose(this, tags[i]);
            });
        });

        /* SAI: like the device, English, 日本語 (SAI has only these two) */
        TextView saiValue = findViewById(R.id.SaiPenLanguageValue);
        Runnable showSai = () -> {
            String lang = SaiLanguage.target(prefs.getString(SaiLanguage.PREF_CHOICE, null), SaiPenSetup.deviceLanguage());
            saiValue.setText(SaiLanguage.JA.equals(lang) ? "日本語" : "English");
        };
        showSai.run();
        findViewById(R.id.SaiPenLanguageRow).setOnClickListener(v -> {
            String deviceLang = SaiLanguage.JA.equals(SaiLanguage.forDevice(SaiPenSetup.deviceLanguage())) ? "日本語" : "English";
            String[] ids = {SaiLanguage.DEVICE, SaiLanguage.EN, SaiLanguage.JA};
            String[] labels = {getString(R.string.saipen_language_device, deviceLang), "English", "日本語"};
            String stored = prefs.getString(SaiLanguage.PREF_CHOICE, SaiLanguage.DEVICE);
            int checked = 0;
            for (int i = 0; i < ids.length; i++) if (ids[i].equals(stored)) checked = i;
            pickOne(R.string.saipen_lang_sai_pick, labels, checked, i -> {
                if (ids[i].equals(prefs.getString(SaiLanguage.PREF_CHOICE, SaiLanguage.DEVICE))) return;
                prefs.edit().putString(SaiLanguage.PREF_CHOICE, ids[i]).apply();
                showSai.run();
                Toast.makeText(this, R.string.saipen_lang_sai_next, Toast.LENGTH_LONG).show();
            });
        });

        /* the font for Japanese text: the ones this device has, and Off */
        java.util.List<String[]> fonts = new ArrayList<>();
        for (FontLink.BuiltIn f : FontLink.BUILT_IN) {
            if (new File(FontLink.SYSTEM_FONTS, f.file).isFile()) fonts.add(new String[] {f.id, f.label});
        }
        fonts.add(new String[] {FontLink.OFF, getString(R.string.saipen_font_off_short)});
        TextView fontValue = findViewById(R.id.SaiPenFontValue);
        Runnable showFont = () -> {
            String id = prefs.getString(FontLink.PREF_FONT, FontLink.DEFAULT_FONT);
            String label = "";
            for (String[] f : fonts) if (f[0].equals(id)) label = f[1];
            fontValue.setText(label);
        };
        showFont.run();
        findViewById(R.id.SaiPenFontRow).setOnClickListener(v -> {
            String id = prefs.getString(FontLink.PREF_FONT, FontLink.DEFAULT_FONT);
            String[] labels = new String[fonts.size()];
            int checked = 0;
            for (int i = 0; i < labels.length; i++) {
                String[] f = fonts.get(i);
                labels[i] = f[0].equals(FontLink.OFF) ? getString(R.string.saipen_font_off) : f[1];
                if (f[0].equals(id)) checked = i;
            }
            pickOne(R.string.saipen_font_title, labels, checked, i -> {
                prefs.edit().putString(FontLink.PREF_FONT, fonts.get(i)[0]).apply();
                showFont.run();
            });
        });
    }

    /** A short list to choose one from; a tap chooses and closes it. */
    private void pickOne(int title, String[] labels, int checked, java.util.function.IntConsumer picked) {
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(title)
            .setSingleChoiceItems(labels, checked, (d, i) -> { d.dismiss(); picked.accept(i); })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** Sharpness: one choice per height the display allows. */
    /** "New frame: after every stroke / a short pause / a long pause",
     *  shown while the timelapse switch is on. */
    private void setUpTimelapsePause(android.widget.CompoundButton timelapse) {
        RadioGroup group = findViewById(R.id.SaiPenTimelapsePause);
        int current = prefs.getInt(PREF_TIMELAPSE_PAUSE, TIMELAPSE_PAUSES_MS[0]);
        for (int i = 0; i < TIMELAPSE_PAUSES_MS.length; i++) {
            final int ms = TIMELAPSE_PAUSES_MS[i];
            RadioButton b = new RadioButton(this);
            b.setText(TIMELAPSE_PAUSE_NAMES[i]);
            b.setId(View.generateViewId());
            group.addView(b);
            if (ms == current) b.setChecked(true);
            b.setOnCheckedChangeListener((v, checked) -> {
                if (checked) prefs.edit().putInt(PREF_TIMELAPSE_PAUSE, ms).apply();
            });
        }
        setUpTimelapseSpace();
        View box = findViewById(R.id.SaiPenTimelapsePauseBox);
        box.setVisibility(timelapse.isChecked() ? View.VISIBLE : View.GONE);
        timelapse.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean(PREF_TIMELAPSE, on).apply();
            box.setVisibility(on ? View.VISIBLE : View.GONE);
        });
    }

    /** "Room for frames": a slider, 2 GB up in half-GB steps, Auto at the right end (TimelapseBudget),
     *  with what is free, and a yellow note when that is too little. */
    private void setUpTimelapseSpace() {
        android.widget.SeekBar bar = findViewById(R.id.SaiPenTlSpace);
        TextView label = findViewById(R.id.SaiPenTlSpaceLabel);
        TextView warn = findViewById(R.id.SaiPenTlSpaceWarn);
        /* 2 GB up in half-GB steps, the last step is Auto: all that safely
           fits, a quarter of the free space */
        long free0 = getFilesDir().getUsableSpace();
        findViewById(R.id.SaiPenTlSpaceInfo).setOnClickListener(v -> {
            long free = getFilesDir().getUsableSpace();
            String gb = "%.1f GB";
            new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_tl_space_info_title)
                .setMessage(getString(R.string.saipen_tl_space_info_text,
                    String.format(java.util.Locale.ROOT, gb, free / (1024.0 * 1024 * 1024)),
                    String.format(java.util.Locale.ROOT, gb, TimelapseBudget.megabytes(free) / 1024.0)))
                .setPositiveButton(android.R.string.ok, null).show();
        });
        bar.setMax(TimelapseBudget.lastStep(free0));
        bar.setProgress(TimelapseBudget.stepOf(timelapseRoomChoice(), free0));
        java.util.function.IntConsumer show = step -> {
            long free = getFilesDir().getUsableSpace();
            int gb = TimelapseBudget.mbAt(step, free);
            long mb = TimelapseBudget.megabytes(free, gb);
            String size = String.format(java.util.Locale.ROOT, "%.1f GB", mb / 1024.0);
            String freeText = String.format(java.util.Locale.ROOT, "%.1f GB", free / (1024.0 * 1024 * 1024));
            label.setText(gb == TimelapseBudget.AUTO
                ? getString(R.string.saipen_tl_space_auto, size, freeText)
                : getString(R.string.saipen_tl_space_fixed, size, freeText));
            boolean low = TimelapseBudget.tooLittleSpace(free);
            warn.setText(getString(R.string.saipen_tl_space_low, freeText));
            warn.setVisibility(low ? View.VISIBLE : View.GONE);
        };
        show.accept(bar.getProgress());
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) { show.accept(v); }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) {
                int v = s.getProgress();
                prefs.edit().putInt(TimelapseBudget.PREF_MB,
                    TimelapseBudget.mbAt(v, getFilesDir().getUsableSpace())).apply();
            }
        });
    }

    /** The saved room for frames, megabytes or AUTO; an old whole-GB choice carries over. */
    private int timelapseRoomChoice() {
        if (prefs.contains(TimelapseBudget.PREF_MB)) return prefs.getInt(TimelapseBudget.PREF_MB, TimelapseBudget.AUTO);
        return TimelapseBudget.fromGb(prefs.getInt(TimelapseBudget.PREF_GB, TimelapseBudget.AUTO));
    }

    /** "Fast cores: Drawing / All of SAI / Off" (SaiCores), one
     *  line like the sharpness, what the choice does under it, and a small
     *  table of each choice's pen-to-screen time so far (CoresCompare).
     *  The choice lives in SaiCores' file, so adb can still change it. */
    private void setUpFastCores() {
        RadioGroup group = findViewById(R.id.SaiPenFastCores);
        TextView what = findViewById(R.id.SaiPenFastCoresWhat);
        TextView coresValue = findViewById(R.id.SaiPenCoresValue);
        boolean any = FastCores.find(new File("/sys/devices/system/cpu")).hasFast();
        SaiCores.Mode current = SaiCores.readMode(getFilesDir());
        for (int i = 0; i < SaiCores.CHOICES.length; i++) {
            final SaiCores.Mode mode = SaiCores.CHOICES[i];
            final int whatText = FAST_CORES_WHAT[i];
            RadioButton b = new RadioButton(this);
            b.setText(FAST_CORES_NAMES[i]);
            b.setId(View.generateViewId());
            b.setEnabled(any);
            group.addView(b);
            final int name = FAST_CORES_NAMES[i];
            if (mode == current) {
                b.setChecked(true);
                what.setText(whatText);
                if (any) coresValue.setText(name);
            }
            b.setOnCheckedChangeListener((v, checked) -> {
                if (!checked) return;
                what.setText(whatText);
                coresValue.setText(name);
                if (!SaiCores.writeMode(getFilesDir(), mode)) Log.w(TAG, "fast cores choice not saved");
            });
        }
        if (!any) {
            what.setText(R.string.saipen_cores_none);
        }
        else {
            fastCoresTable();
        }

        android.widget.CompoundButton logs = findViewById(R.id.SaiPenSpeedLog);
        logs.setChecked(prefs.getBoolean(SpeedSession.PREF_SPEED_LOG, FirstRun.SPEED_LOG));
        logs.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean(SpeedSession.PREF_SPEED_LOG, on).apply());
        CpuMeterSettings.build(this, findViewById(R.id.SaiPenCpuMeterBody), prefs, () -> {});
        FasterInk.build(this, findViewById(R.id.SaiPenFasterInkBody), prefs);

        /* SAI's recovery data: cleared only by hand, after two warnings (SaiHistory) */
        infoButton(R.id.SaiPenRecoveryRow, R.string.saipen_recovery_title, R.id.SaiPenRecoveryWhat);
        findViewById(R.id.SaiPenRecoveryClear).setOnClickListener(v -> askClearRecovery());
        showRecoverySize();

        setUpPenPressure();

        /* palm rejection: three checks, each on its own, all off by default */
        palmSwitch(R.id.SaiPenPalmAndroid, PalmFilter.PREF_PALM_ANDROID, FirstRun.PALM_ANDROID);
        palmSwitch(R.id.SaiPenPalmBig, PalmFilter.PREF_PALM_BIG, FirstRun.PALM_BIG);
        palmSwitch(R.id.SaiPenPalmPenNear, PalmFilter.PREF_PALM_PEN_NEAR, FirstRun.PALM_PEN_NEAR);
        /* the pen-near check can swallow two-finger gestures: a yellow note while it is on */
        View penNearWarn = findViewById(R.id.SaiPenPalmPenNearWarn);
        View penQuietBox = findViewById(R.id.SaiPenPalmPenQuietBox);
        android.widget.CompoundButton penNear = findViewById(R.id.SaiPenPalmPenNear);
        penNearWarn.setVisibility(penNear.isChecked() ? View.VISIBLE : View.GONE);
        penQuietBox.setVisibility(penNear.isChecked() ? View.VISIBLE : View.GONE);
        penNear.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(PalmFilter.PREF_PALM_PEN_NEAR, on).apply();
            showPalmCount();
            penNearWarn.setVisibility(on ? View.VISIBLE : View.GONE);
            penQuietBox.setVisibility(on ? View.VISIBLE : View.GONE);
        });
        setUpPenQuiet();
        showPalmCount();

        /* the Drawings card's rows: recent drawings on, references and timelapses off */
        homeSwitch(R.id.SaiPenHomeDrawings, PREF_HOME_DRAWINGS, true);
        homeSwitch(R.id.SaiPenHomeRefs, PREF_HOME_REFERENCES, false);
        homeSwitch(R.id.SaiPenHomeTimelapses, PREF_HOME_TIMELAPSES, false);
        /* a tap on a drawing: straight into SAI (default) or its page first */
        android.widget.CompoundButton look = findViewById(R.id.SaiPenHomeTapPage);
        look.setChecked(prefs.getBoolean(PREF_HOME_TAP_PAGE, HOME_TAP_PAGE_BY_DEFAULT));
        look.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(PREF_HOME_TAP_PAGE, on).apply());
        /* Starting SAI's grey fading into SAI when it is ready (StartupCover), on by default */
        android.widget.CompoundButton fade = findViewById(R.id.SaiPenHomeFade);
        fade.setChecked(prefs.getBoolean(StartupCover.PREF_FADE, StartupCover.FADE_BY_DEFAULT));
        fade.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(StartupCover.PREF_FADE, on).apply());
        /* the closing cover fading up, and into this screen (CloseFade), on by default */
        android.widget.CompoundButton closeFade = findViewById(R.id.SaiPenHomeCloseFade);
        closeFade.setChecked(prefs.getBoolean(CloseFade.PREF, CloseFade.BY_DEFAULT));
        closeFade.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(CloseFade.PREF, on).apply());
        showHomeCount();
        android.widget.CompoundButton monthly = findViewById(R.id.SaiPenRecapMonthly);
        monthly.setChecked(prefs.getBoolean(Recaps.PREF_MONTHLY, true));
        monthly.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(Recaps.PREF_MONTHLY, on).apply());
        android.widget.CompoundButton yearly = findViewById(R.id.SaiPenRecapYearly);
        yearly.setChecked(prefs.getBoolean(Recaps.PREF_YEARLY, true));
        yearly.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(Recaps.PREF_YEARLY, on).apply());
        /* pictures for recaps: a yes first (with what it means), off deletes them */
        android.widget.CompoundButton pictures = findViewById(R.id.SaiPenRecapPictures);
        pictures.setChecked(Recaps.picturesOn(prefs));
        pictures.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton v, boolean on) {
                if (on == Recaps.picturesOn(prefs)) return;
                setQuiet(v, !on);
                if (on) {
                    Recaps.askPictures(SaiLauncherActivity.this, prefs, recapWorker, yes -> setQuiet(v, Recaps.picturesOn(prefs)));
                    return;
                }
                recapWorker.execute(() -> {
                    int n = new PictureDiary(getFilesDir()).count();
                    ui.post(() -> {
                        if (isFinishing()) return;
                        new android.app.AlertDialog.Builder(SaiLauncherActivity.this, DIALOG_THEME)
                            .setTitle(R.string.saipen_recap_pics_off_q)
                            .setMessage(getResources().getQuantityString(R.plurals.saipen_recap_pics_off_body, n, n))
                            .setPositiveButton(R.string.saipen_recap_pics_off, (d, w) -> {
                                Recaps.picturesNo(SaiLauncherActivity.this, prefs, recapWorker);
                                setQuiet(v, false);
                            })
                            .setNegativeButton(android.R.string.cancel, null).show();
                    });
                });
            }

            /** Sets the switch without asking again. */
            private void setQuiet(android.widget.CompoundButton v, boolean on) {
                v.setOnCheckedChangeListener(null);
                v.setChecked(on);
                v.setOnCheckedChangeListener(this);
            }
        });

        /* on-screen keys over SAI: which keys, shortcuts, colour (FloatingKeysSettings) */
        TextView keysValue = findViewById(R.id.SaiPenKeysValue);
        Runnable keysChanged = () -> keysValue.setText(FloatingKeysSettings.summary(this, prefs));
        FloatingKeysSettings.build(this, findViewById(R.id.SaiPenKeysBody), prefs, DIALOG_THEME, keysChanged);
        keysChanged.run();

        /* what each finger and pen gesture does (GesturesSettings, issue #10) */
        TextView gesturesValue = findViewById(R.id.SaiPenGesturesValue);
        Runnable gesturesChanged = () -> gesturesValue.setText(GesturesSettings.summary(this, prefs));
        GesturesSettings.build(this, findViewById(R.id.SaiPenGesturesBody), findViewById(R.id.SaiPenPenButtonsBody),
            prefs, DIALOG_THEME, gesturesChanged);
        gesturesChanged.run();
    }

    /** The pen-near check's time after the pen: a slider, 0.05 to 0.5 s. */
    private void setUpPenQuiet() {
        android.widget.SeekBar bar = findViewById(R.id.SaiPenPalmPenQuiet);
        TextView value = findViewById(R.id.SaiPenPalmPenQuietValue);
        bar.setMax(PalmFilter.PEN_QUIET_STEPS);
        java.util.function.IntConsumer show = step ->
            value.setText(PalmSettings.quietText(this, PalmFilter.quietStepToMs(step)));
        int saved = prefs.getInt(PalmFilter.PREF_PALM_PEN_QUIET_MS, (int) PalmFilter.PEN_QUIET_MS);
        bar.setProgress(PalmFilter.quietMsToStep(saved));
        show.accept(bar.getProgress());
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int v, boolean user) {
                show.accept(v);
                if (user) prefs.edit().putInt(PalmFilter.PREF_PALM_PEN_QUIET_MS, (int) PalmFilter.quietStepToMs(v)).apply();
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) {}
        });
    }

    /** "Pen pressure": the pen feel (PenPressure). The controls and what
     *  they do are in PenSettings, shared with the Pen tab over SAI. */
    private void setUpPenPressure() {
        PenSettings.bind(this, findViewById(R.id.SaiPenPressureBody), findViewById(R.id.SaiPenPressureValue),
            prefs, DIALOG_THEME);
    }

    /** A button with nothing to do: grey, and taps do nothing. */
    private static void dim(View b, boolean off) {
        b.setEnabled(!off);
        b.setAlpha(off ? 0.4f : 1f);
    }

    /** "1 of 3 on" next to Palm rejection, so it shows without opening the row. */
    private void showPalmCount() {
        int on = 0;
        if (prefs.getBoolean(PalmFilter.PREF_PALM_ANDROID, FirstRun.PALM_ANDROID)) on++;
        if (prefs.getBoolean(PalmFilter.PREF_PALM_PEN_NEAR, FirstRun.PALM_PEN_NEAR)) on++;
        if (prefs.getBoolean(PalmFilter.PREF_PALM_BIG, FirstRun.PALM_BIG)) on++;
        ((TextView) findViewById(R.id.SaiPenPalmValue)).setText(getString(R.string.saipen_palm_on, on));
    }

    private void homeSwitch(int id, String pref, boolean byDefault) {
        android.widget.CompoundButton b = findViewById(id);
        b.setChecked(prefs.getBoolean(pref, byDefault));
        b.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(pref, on).apply();
            showHomeCount();
            showRecent();
        });
    }

    private void showHomeCount() {
        int on = 0;
        if (prefs.getBoolean(PREF_HOME_DRAWINGS, true)) on++;
        if (prefs.getBoolean(PREF_HOME_REFERENCES, false)) on++;
        if (prefs.getBoolean(PREF_HOME_TIMELAPSES, false)) on++;
        ((TextView) findViewById(R.id.SaiPenHomeValue)).setText(getString(R.string.saipen_home_on, on));
    }

    private void palmSwitch(int id, String pref, boolean byDefault) {
        android.widget.CompoundButton b = findViewById(id);
        b.setChecked(prefs.getBoolean(pref, byDefault));
        b.setOnCheckedChangeListener((v, on) -> {
            prefs.edit().putBoolean(pref, on).apply();
            showPalmCount();
        });
    }

    /** The device's fast cores (FastCores) and every core, read once. */
    private FastCores cpuCores;

    private FastCores cpuCores() {
        if (cpuCores == null) cpuCores = FastCores.find(new File("/sys/devices/system/cpu"));
        return cpuCores;
    }

    private int totalCores() {
        int n = cpuCores().cores.length;
        return n > 0 ? n : Runtime.getRuntime().availableProcessors();
    }

    /** How many processors SAI sees at the next start (SaiProcessors):
     *  a number, or SaiProcessors.ALL. */
    private int saiProcessors() {
        return SaiProcessors.resolve(prefs.getInt(SaiProcessors.PREF, SaiProcessors.AUTO),
                                     cpuCores().fast.length, totalCores());
    }

    /** "Cores SAI sees": the device's fast cores (at least 2) by
     *  default, any number up to all of them, with (i) on SAI's own
     *  setting. Saved here, put into the container at Start SAI. */
    private void setUpProcessors() {
        TextView value = findViewById(R.id.SaiPenProcessorsValue);
        ((TextView) findViewById(R.id.SaiPenProcessorsWhat)).setText(R.string.saipen_processors_what);
        findViewById(R.id.SaiPenProcessorsInfo).setOnClickListener(v -> processorsInfo());
        View chart = coresChart();
        if (chart != null) ((LinearLayout) findViewById(R.id.SaiPenProcessorsBody)).addView(chart, 0);
        int total = totalCores();
        int suggested = SaiProcessors.suggested(cpuCores().fast.length, total);
        int current = saiProcessors();
        Runnable show = () -> {
            int n = saiProcessors();
            value.setText(n == SaiProcessors.ALL ? getString(R.string.saipen_processors_value_all) : String.valueOf(n));
        };
        RadioGroup group = findViewById(R.id.SaiPenProcessors);
        for (int n : SaiProcessors.choices(total)) {
            RadioButton b = new RadioButton(this);
            if (n == SaiProcessors.ALL) {
                b.setText(getString(suggested == SaiProcessors.ALL ? R.string.saipen_processors_all_recommended
                                                                    : R.string.saipen_processors_all, total));
            }
            else if (n == suggested) b.setText(getString(R.string.saipen_processors_fast, n));
            else b.setText(String.valueOf(n));
            b.setId(View.generateViewId());
            group.addView(b);
            if (n == current) b.setChecked(true);
            b.setOnCheckedChangeListener((v, checked) -> {
                if (!checked) return;
                /* the recommended one follows the device; any other is kept as picked */
                prefs.edit().putInt(SaiProcessors.PREF, n == suggested ? SaiProcessors.AUTO : n).apply();
                show.run();
            });
        }
        show.run();
    }

    /** The device's cores as bars, like Ready to draw's: one per core, as
     *  tall as it is strong (FastCores' speed: cpu_capacity, or the clock),
     *  green for the fast ones and yellow for the slower ones, its top clock
     *  under it and, with cpu_capacity, its strength as a share of the
     *  strongest core. Null when the speeds are unknown. */
    private View coresChart() {
        FastCores f = cpuCores();
        long top = 0;
        for (long s : f.speed) top = Math.max(top, s);
        if (f.cores.length == 0 || top <= 0) return null;
        java.util.Set<Integer> fast = new java.util.HashSet<>();
        for (int c : f.fast) fast.add(c);
        float dp = getResources().getDisplayMetrics().density;
        int textColor = ((TextView) findViewById(R.id.SaiPenProcessorsWhat)).getCurrentTextColor();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, (int) (4 * dp), 0, (int) (8 * dp));
        TextView caption = new TextView(this);
        caption.setTextColor(textColor);
        caption.setTextSize(13);
        /* "the fastest is 100%" only where the percentages are shown */
        caption.setText(f.hasFast()
            ? getString(f.fromCapacity ? R.string.saipen_processors_cores_pct : R.string.saipen_processors_cores,
                        f.cores.length, f.fast.length, f.cores.length - f.fast.length)
            : getString(f.fromCapacity ? R.string.saipen_processors_cores_alike_pct : R.string.saipen_processors_cores_alike,
                        f.cores.length));
        box.addView(caption);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, (int) (8 * dp), 0, 0);
        int maxBar = (int) (48 * dp);
        for (int i = 0; i < f.cores.length; i++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(android.view.Gravity.CENTER_HORIZONTAL | android.view.Gravity.BOTTOM);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) clp.setMarginStart((int) (4 * dp));
            col.setLayoutParams(clp);

            /* the bar sits on a floor of maxBar, so short ones line up at the bottom */
            FrameLayout well = new FrameLayout(this);
            well.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, maxBar));
            View bar = new View(this);
            int h = Math.max((int) (6 * dp), (int) (maxBar * f.speed[i] / (double) top));
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, h,
                                                                        android.view.Gravity.BOTTOM);
            bar.setLayoutParams(blp);
            boolean isFast = !f.hasFast() || fast.contains(f.cores[i]);
            bar.setBackground(rounded(isFast ? 0xFF0288D1 : 0xFF9AA3AD, 3 * dp));
            well.addView(bar);
            col.addView(well);

            TextView label = new TextView(this);
            label.setTextColor(textColor);
            label.setTextSize(11);
            label.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            long khz = maxKhz(f.cores[i]);
            label.setText(khz > 0 ? getString(R.string.saipen_processors_ghz, khz / 1e6) : "cpu" + f.cores[i]);
            col.addView(label);

            /* its strength under the clock: the bar's own number */
            int pct = f.strengthPercent(i);
            if (pct >= 0) {
                TextView strength = new TextView(this);
                strength.setTextColor(textColor);
                strength.setTextSize(11);
                strength.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                strength.setText(getString(R.string.saipen_processors_percent, pct));
                col.addView(strength);
            }
            row.addView(col);
        }
        box.addView(row);
        return box;
    }

    /** A core's top clock in kHz, 0 if the kernel does not say. */
    private static long maxKhz(int core) {
        try {
            String s = new String(java.nio.file.Files.readAllBytes(new File(
                "/sys/devices/system/cpu/cpu" + core + "/cpufreq/cpuinfo_max_freq").toPath())).trim();
            return Long.parseLong(s);
        }
        catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** (i) beside "Cores SAI sees": why, and that SAI has the same
     *  setting itself: one or the other, not both. */
    /** An (i) at the end of a page's head row: the note under the choices
     *  goes away and the (i) shows it, as it reads at the time of the tap. */
    /* ---- SAI's recovery data (SaiHistory) ---- */

    private File winePrefix() {
        return container == null ? null : new File(container.getRootDir(), ".wine");
    }

    /** "12 · 340 MB" on the row, measured off the screen's thread. */
    private void showRecoverySize() {
        File prefix = winePrefix();
        TextView value = findViewById(R.id.SaiPenRecoveryValue);
        View clear = findViewById(R.id.SaiPenRecoveryClear);
        if (value == null || clear == null) return;
        if (prefix == null) { value.setText(""); clear.setEnabled(false); return; }
        others.execute(() -> {
            SaiHistory.Size s = SaiHistory.measure(prefix);
            ui.post(() -> {
                if (isDestroyed()) return;
                value.setText(s.folders == 0 ? getString(R.string.saipen_recovery_none)
                    : getString(R.string.saipen_recovery_value, s.folders, s.megabytes()));
                clear.setEnabled(s.folders > 0);
            });
        });
    }

    /** Two warnings, then the delete: what is in there may be unsaved work
     *  SAI's Recover Work could still bring back (the owner, 2026-12-04). */
    private void askClearRecovery() {
        File prefix = winePrefix();
        if (prefix == null) return;
        others.execute(() -> {
            SaiHistory.Size s = SaiHistory.measure(prefix);
            ui.post(() -> {
                if (isDestroyed()) return;
                if (s.folders == 0) { showRecoverySize(); return; }
                new AlertDialog.Builder(this, DIALOG_THEME)
                    .setTitle(R.string.saipen_recovery_ask_title)
                    .setMessage(getString(R.string.saipen_recovery_ask, s.folders, s.megabytes()))
                    .setPositiveButton(R.string.saipen_recovery_ask_go, (d, w) ->
                        new AlertDialog.Builder(this, DIALOG_THEME)
                            .setTitle(R.string.saipen_recovery_sure_title)
                            .setMessage(R.string.saipen_recovery_sure)
                            .setPositiveButton(R.string.saipen_recovery_sure_go, (d2, w2) -> clearRecovery(prefix))
                            .setNegativeButton(android.R.string.cancel, null)
                            .show())
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            });
        });
    }

    private void clearRecovery(File prefix) {
        others.execute(() -> {
            SaiHistory.Size gone = SaiHistory.clear(prefix, new File("/proc"));
            if (gone != null) Log.i(TAG, "SAI's recovery data cleared by hand: " + gone);
            ui.post(() -> {
                if (isDestroyed()) return;
                android.widget.Toast.makeText(this, gone == null ? getString(R.string.saipen_recovery_sai_open)
                    : getString(R.string.saipen_recovery_done, gone.megabytes()), android.widget.Toast.LENGTH_LONG).show();
                showRecoverySize();
            });
        });
    }

    private void infoButton(int rowId, int title, int whatId) {
        TextView what = findViewById(whatId);
        what.setVisibility(View.GONE);
        float dp = getResources().getDisplayMetrics().density;
        android.widget.ImageView info = new android.widget.ImageView(this);
        info.setImageResource(R.drawable.ic_saipen_info);
        info.setBackgroundResource(R.drawable.saipen_row);
        info.setPadding((int) (6 * dp), (int) (6 * dp), (int) (6 * dp), (int) (6 * dp));
        info.setContentDescription(getString(title));
        info.setOnClickListener(v -> new AlertDialog.Builder(this, DIALOG_THEME).setTitle(title)
            .setMessage(what.getText()).setPositiveButton(android.R.string.ok, null).show());
        ((android.view.ViewGroup) findViewById(rowId)).addView(info, new LinearLayout.LayoutParams((int) (36 * dp), (int) (36 * dp)));
    }

    private void processorsInfo() {
        int fast = cpuCores().fast.length, total = totalCores();
        String device = SaiProcessors.suggested(fast, total) == SaiProcessors.ALL && fast == 0
            ? getString(R.string.saipen_processors_info_device_none)
            : getString(R.string.saipen_processors_info_device, fast, total - fast);
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_processors_info_title)
            .setMessage(getString(R.string.saipen_processors_what) + "\n\n" + getString(R.string.saipen_processors_info_text, device))
            .setPositiveButton(android.R.string.ok, null).show();
    }

    /** Pen to screen so far, one row per choice; hidden with no numbers at all. */
    /** "Screen drawing: Front buffer / Front buffer while drawing / Standard"
     *  (FrontBuffer). The choice lives in FrontBuffer's file, read when SAI starts. */
    private void setUpScreenBuffer() {
        RadioGroup group = findViewById(R.id.SaiPenBuffer);
        TextView what = findViewById(R.id.SaiPenBufferWhat);
        TextView value = findViewById(R.id.SaiPenBufferValue);
        View warn = findViewById(R.id.SaiPenBufferWarn);
        FrontBuffer.Mode current = FrontBuffer.readMode(getFilesDir());
        final FrontBuffer.Mode[] choices = {FrontBuffer.Mode.FRONT, FrontBuffer.Mode.WHILE_DRAWING, FrontBuffer.Mode.STANDARD};
        final int[] names = {R.string.saipen_buffer_front, R.string.saipen_buffer_drawing, R.string.saipen_buffer_standard};
        final int[] whats = {R.string.saipen_buffer_front_what, R.string.saipen_buffer_drawing_what, R.string.saipen_buffer_standard_what};
        for (int i = 0; i < choices.length; i++) {
            final FrontBuffer.Mode mode = choices[i];
            final int name = names[i], whatText = whats[i];
            RadioButton b = new RadioButton(this);
            b.setText(name);
            b.setId(View.generateViewId());
            group.addView(b);
            if (mode == current) {
                b.setChecked(true);
                what.setText(whatText);
                value.setText(name);
                warn.setVisibility(mode == FrontBuffer.Mode.STANDARD ? View.GONE : View.VISIBLE);
            }
            b.setOnCheckedChangeListener((v, checked) -> {
                if (!checked) return;
                what.setText(whatText);
                value.setText(name);
                warn.setVisibility(mode == FrontBuffer.Mode.STANDARD ? View.GONE : View.VISIBLE);
                if (!FrontBuffer.writeMode(getFilesDir(), mode)) Log.w(TAG, "screen drawing choice not saved");
            });
        }
    }

    private void fastCoresTable() {
        java.util.Map<SaiCores.Mode, CoresCompare.Result> past = CoresCompare.fromFolder(new File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), SpeedSession.FOLDER));
        android.widget.TableLayout table = findViewById(R.id.SaiPenFastCoresTable);
        float dp = getResources().getDisplayMetrics().density;
        boolean anyNumber = false;
        for (int i = 0; i < SaiCores.CHOICES.length; i++) {
            CoresCompare.Result r = past.get(SaiCores.CHOICES[i]);
            int ms = r.median();
            if (ms >= 0) anyNumber = true;
            android.widget.TableRow row = new android.widget.TableRow(this);
            row.addView(cell(getString(FAST_CORES_NAMES[i]), 0));
            row.addView(cell(ms >= 0 ? getString(R.string.saipen_cores_ms, ms) : getString(R.string.saipen_cores_few),
                             (int) (16 * dp)));
            row.addView(cell(ms >= 0 ? getString(R.string.saipen_cores_sessions, r.sessions) : "", (int) (16 * dp)));
            table.addView(row);
        }
        findViewById(R.id.SaiPenFastCoresPast).setVisibility(anyNumber ? View.VISIBLE : View.GONE);
    }

    private TextView cell(String text, int left) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        t.setPadding(left, 0, 0, 0);
        return t;
    }

    private void setUpSharpness() {
        RadioGroup group = findViewById(R.id.SaiPenSharpness);
        int shortSide = shortSide();
        int current = screenHeight();
        TextView value = findViewById(R.id.SaiPenSharpnessValue);
        value.setText(String.valueOf(current));
        for (int h : SaiLocator.screenHeights(shortSide)) {
            RadioButton b = new RadioButton(this);
            b.setText(h == shortSide && h > 720 ? getString(R.string.saipen_sharpness_native, h) : String.valueOf(h));
            b.setId(View.generateViewId());
            group.addView(b);
            if (h == current) b.setChecked(true);
            b.setOnCheckedChangeListener((v, checked) -> {
                if (!checked) return;
                prefs.edit().putInt(PREF_SCREEN_HEIGHT, h).apply();
                value.setText(String.valueOf(h));
                showSaiSize.run();
            });
        }
    }

    /** "SAI's size", under Start SAI (SaiSize): what suits this screen, or
     *  any size the SAI in use has. Saved here, put into Wine at Start SAI. */
    private void setUpSaiSize() {
        TextView value = findViewById(R.id.SaiPenSizeValue);
        TextView sharpness = findViewById(R.id.SaiPenSharpnessWhat);
        showSaiSize = () -> {
            int stored = prefs.getInt(SaiSize.PREF, SaiSize.UNSET);
            value.setText(stored == SaiSize.UNSET ? getString(R.string.saipen_size_unset) : saiSize(saiSizes) + "%");
            /* a size that suits the screen goes along with the sharpness */
            sharpness.setText(stored == SaiSize.FIT ? R.string.saipen_sharpness_fit : R.string.saipen_sharpness);
        };
        showSaiSize.run();
        findViewById(R.id.SaiPenSizeInfo).setOnClickListener(v -> rowInfo(R.string.saipen_size_title, R.string.saipen_size_what));
        findViewById(R.id.SaiPenSizeRow).setOnClickListener(v -> {
            int[] sizes = saiSizes;
            int stored = prefs.getInt(SaiSize.PREF, SaiSize.UNSET), now = saiSize(sizes);
            String[] labels = new String[sizes.length + 1];
            labels[0] = getString(R.string.saipen_size_fit, suggestedSaiSize(sizes));
            /* never chosen: none is marked, SAI is as big as set there */
            int checked = stored == SaiSize.FIT ? 0 : -1;
            for (int i = 0; i < sizes.length; i++) {
                labels[i + 1] = sizes[i] + "%";
                if (stored != SaiSize.FIT && sizes[i] == now) checked = i + 1;
            }
            new AlertDialog.Builder(this, DIALOG_THEME)
                .setTitle(R.string.saipen_size_title)
                .setSingleChoiceItems(labels, checked, (d, i) -> {
                    d.dismiss();
                    prefs.edit().putInt(SaiSize.PREF, i == 0 ? SaiSize.FIT : sizes[i - 1]).apply();
                    showSaiSize.run();
                    /* a window, not a short message: with a size picked in SAI itself
                       nothing changes, and Pen can't see that (the owner ran into it, 2026-12-24) */
                    rowInfo(R.string.saipen_size_title, R.string.saipen_size_next);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        });
    }

    /** SAI's size for its next start, in percent (SaiSize.UNSET: never chosen). */
    private int saiSize(int[] offered) {
        return SaiSize.resolve(prefs.getInt(SaiSize.PREF, SaiSize.UNSET), suggestedSaiSize(offered), offered);
    }

    private int suggestedSaiSize(int[] offered) {
        String[] wh = wineScreenSize().split("x");
        return SaiSize.suggested(Integer.parseInt(wh[0]), Integer.parseInt(wh[1]), saiPpi(), offered);
    }

    /** How many of SAI's pixels are in an inch of this screen. */
    private float saiPpi() {
        DisplayMetrics dm = realMetrics();
        return SaiSize.ppi(dm.xdpi, dm.ydpi, dm.densityDpi) * screenHeight() / shortSide();
    }

    /** For the log and a report: "150% (suits the screen, 243 pixels per inch)". */
    private String saiSizeNote(int[] offered) {
        int stored = prefs.getInt(SaiSize.PREF, SaiSize.UNSET);
        String ppi = ", " + Math.round(saiPpi()) + " pixels per inch)";
        if (stored == SaiSize.UNSET) return "as set in SAI (never chosen" + ppi;
        return saiSize(offered) + "%" + (stored == SaiSize.FIT ? " (suits the screen" : " (chosen") + ppi;
    }

    /** Landscape or portrait, under Change SAI: a lying and a standing
     *  tablet, the chosen one on Start's blue. Wine's screen is made that
     *  way when SAI starts (ScreenTurn). */
    private void setUpScreenTurn() {
        android.widget.ImageView[] halves = {findViewById(R.id.SaiPenTurnLandscape), findViewById(R.id.SaiPenTurnPortrait)};
        Runnable show = () -> {
            boolean portrait = prefs.getBoolean(ScreenTurn.PREF_PORTRAIT, false);
            for (int i = 0; i < 2; i++) {
                boolean on = (i == 1) == portrait;
                halves[i].setBackgroundResource(on ? R.drawable.saipen_turn_on : 0);
                halves[i].setColorFilter(on ? android.graphics.Color.WHITE : 0xffb8c0c8);
                halves[i].setSelected(on);
            }
        };
        for (int i = 0; i < 2; i++) {
            boolean thisPortrait = i == 1;
            halves[i].setOnClickListener(v -> {
                prefs.edit().putBoolean(ScreenTurn.PREF_PORTRAIT, thisPortrait).apply();
                show.run();
                showSaiSize.run();
            });
        }
        show.run();
    }

    /* ---- finding SAI ---- */

    private void locate() {
        /* No SAI yet: ask before every search, never search by itself. A
         * search nobody asked for felt creepy (the owner, 2026-11-19), and an
         * earlier "yes" is not a yes for the next time (2026-11-23). */
        final String path = prefs.getString(PREF_SAI_DIR, null);
        if (path == null) {
            askHowToFind();
            return;
        }
        /* no search: SAI's folder is known. Reading it can take a while, and right after the
         * device was started its shared storage may not be there yet: then Pen thought SAI was
         * gone and asked where it is. So it waits for the storage first. */
        busy(R.string.saipen_opening);
        /* THE TRAP: not one of the `others`. They run one after the other, and the size of SAI's
         * recovery data came first: after a restart of the device the Start button waited for it,
         * 13 s on a Tab S6 Lite (2026-12-27). */
        final long from = SystemClock.elapsedRealtime();
        new Thread(Guard.wrap("opening SAI's folder", () -> {
            File dir = rememberedSaiDir();
            while (dir == null && storageMayCome(SystemClock.elapsedRealtime())) {
                SystemClock.sleep(500);
                dir = rememberedSaiDir();
            }
            final File found = dir;
            ui.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                Log.i(TAG, "SAI's folder " + (found != null ? "there" : "not there") + " after " + (SystemClock.elapsedRealtime() - from) + " ms");
                if (found != null) show(found, null, new ArrayList<>());
                else {
                    idle(getString(R.string.saipen_not_found));
                    askHowToFind();
                }
            });
        }), "saipen-open-sai").start();
    }

    /** So long after the device's start its shared storage may still be on its way. */
    static final long STORAGE_COMES_MS = 90_000;

    static boolean storageMayCome(long sinceBootMs) {
        return sinceBootMs < STORAGE_COMES_MS;
    }

    /** The remembered SAI, or with none every SAI on the device, four
     *  folders deep. Only after a yes (askHowToFind, the Find button). */
    private void scanDevice() {
        busy(R.string.saipen_searching);
        others.execute(() -> {
            File remembered = rememberedSaiDir();
            List<SaiLocator.Found> found = new ArrayList<>();
            File storage = Environment.getExternalStorageDirectory();
            if (remembered == null) {
                found.addAll(SaiLocator.scan(storage, 4));
                found.addAll(SaiLocator.scan(new File(storage, "Android/media"), 4));
            }
            SaiLocator.Found best = SaiLocator.best(found);
            List<File> zips = remembered == null && (best == null || !best.complete)
                ? SaiLocator.zips(storage, 4) : new ArrayList<>();
            File sai1 = remembered == null && best == null && zips.isEmpty() ? SaiLocator.ver1(storage, 4) : null;
            ui.post(() -> show(remembered, best, zips, sai1));
        });
    }

    /**
     * Change to this SAI, but first offer to save SAI's settings: every SAI on
     * the device uses the same ones. No question for another copy of the same
     * SAI, with a fresh copy saved, or with nothing to save yet.
     */
    private void changeTo(File dir) {
        int day = SaiLocator.buildDay(new File(dir, SaiLocator.EXE));
        boolean same = saiDir == null || day != 0 && day == SaiLocator.buildDay(new File(saiDir, SaiLocator.EXE));
        if (same || !BackupReminder.beforeChange(System.currentTimeMillis(), prefs.getLong(PREF_BACKUP_SAVED, 0))
            || !BrushImport.hasSaiSettings(SaiPenSetup.settingsFolder())) {
            useSai(dir);
            return;
        }
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_backup_change_title)
            .setMessage(getString(R.string.saipen_backup_change, day != 0 ? SaiVersion.words(day) : dir.getName(),
                                  getString(R.string.saipen_tile_brushes), getString(R.string.saipen_pc_settings)))
            .setPositiveButton(R.string.saipen_backup_change_save, (d, w) -> {
                changeTo = dir;
                exportSettings();
            })
            .setNeutralButton(R.string.saipen_backup_change_skip, (d, w) -> useSai(dir))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /**
     * The card above Start SAI2, when there is something to say: a newer SAI
     * next to the one in use (NewerSai), or that SAI's settings were not saved
     * for a while (BackupReminder). One at a time, and gone with "Not now".
     */
    private void showHint() {
        final File dir = saiDir;
        if (dir == null || SaiLocator.exeBits(new File(dir, SaiLocator.EXE)) == 32) {
            findViewById(R.id.SaiPenHint).setVisibility(View.GONE);
            return;
        }
        others.execute(() -> {
            NewerSai newer = NewerSai.find(dir, prefs.getInt(PREF_NEWER_DECLINED, 0));
            boolean settings = BrushImport.hasSaiSettings(SaiPenSetup.settingsFolder());
            int day = SaiLocator.buildDay(new File(dir, SaiLocator.EXE));
            ui.post(() -> {
                if (isFinishing() || isDestroyed() || !dir.equals(saiDir)) return;
                if (newer != null) hintNewer(newer, day);
                else if (settings && backupDue()) hintBackup();
                else findViewById(R.id.SaiPenHint).setVisibility(View.GONE);
            });
        });
    }

    private void hintNewer(NewerSai newer, int inUse) {
        String text = getString(newer.zipped ? R.string.saipen_newer_zip : R.string.saipen_newer_folder,
                                SaiVersion.words(newer.day), SaiVersion.words(inUse))
            + "\n" + getString(R.string.saipen_newer_stay);
        if (SaiVersion.state(newer.day) == SaiVersion.State.NOT_TESTED) text += "\n" + getString(R.string.saipen_ready_version_new_help);
        hint(getString(R.string.saipen_newer_title), text, newer.zipped ? R.string.saipen_newer_unpack : R.string.saipen_newer_use,
            () -> {
                if (newer.zipped) unpackAndChange(newer.file);
                else changeTo(newer.file);
            },
            () -> prefs.edit().putInt(PREF_NEWER_DECLINED, newer.day).apply());
    }

    /** Is it time for the reminder? The month starts when Pen first sees the settings. */
    private boolean backupDue() {
        long now = System.currentTimeMillis(), noted = prefs.getLong(PREF_BACKUP_SINCE, 0);
        long since = BackupReminder.since(now, noted);
        if (since != noted) prefs.edit().putLong(PREF_BACKUP_SINCE, since).apply();
        return BackupReminder.due(now, since);
    }

    private void hintBackup() {
        long saved = prefs.getLong(PREF_BACKUP_SAVED, 0);
        hint(getString(R.string.saipen_backup_title),
            saved > 0 ? getString(R.string.saipen_backup_last, java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(new java.util.Date(saved)))
                : getString(R.string.saipen_backup_none),
            R.string.saipen_backup_save, this::exportSettings,
            () -> prefs.edit().putLong(PREF_BACKUP_SINCE, System.currentTimeMillis()).apply());
    }

    private void hint(String title, String text, int yes, Runnable onYes, Runnable onNotNow) {
        View card = findViewById(R.id.SaiPenHint);
        ((TextView) findViewById(R.id.SaiPenHintTitle)).setText(title);
        ((TextView) findViewById(R.id.SaiPenHintText)).setText(text);
        Button go = findViewById(R.id.SaiPenHintYes);
        go.setText(yes);
        go.setOnClickListener(v -> onYes.run());
        findViewById(R.id.SaiPenHintNo).setOnClickListener(v -> {
            onNotNow.run();
            card.setVisibility(View.GONE);
        });
        card.setVisibility(View.VISIBLE);
    }

    /** Unpack this zip next to itself and change to the SAI in it. The SAI in
     *  use stays as it is if that fails. */
    private void unpackAndChange(File z) {
        busy(R.string.saipen_unzipping);
        others.execute(() -> {
            String error = null;
            SaiLocator.Found found = null;
            try {
                found = SaiLocator.best(SaiLocator.scan(SaiLocator.unzipNextToIt(z), 1));
            }
            catch (IOException | RuntimeException e) {
                Guard.caught("unpacking a newer SAI", e);
                error = String.valueOf(e.getMessage());
            }
            final File dir = found != null && found.complete ? found.dir : null;
            final String why = error;
            ui.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                show(rememberedSaiDir(), null, new ArrayList<>());
                if (dir != null) changeTo(dir);
                else message(getString(R.string.saipen_unzip_failed) + (why != null ? "\n" + why : ""));
            });
        });
    }

    /** Use this SAI from now on, and show it. */
    private void useSai(File dir) {
        prefs.edit().putString(PREF_SAI_DIR, dir.getPath()).apply();
        show(dir, null, new ArrayList<>());
    }

    /**
     * "Change SAI…": look for every SAI on the device and let the person pick
     * one, newest first, or choose a folder themselves. Once two buttons
     * ("Look for other SAIs", "Choose the SAI folder"); nobody could tell
     * them apart (the owner, 2026-11-23), so one, and the folder picker is
     * the list's last line.
     *
     * THE TRAP: a remembered folder is never searched past on its own, so a
     * newer SAI downloaded later is never even looked at (a user on Reddit,
     * 2026-11-23, kept getting the 2026.07.02b next to the newer Alpha).
     * Only on this button, never by itself: the owner wants no search
     * nobody asked for. By itself Pen looks only into the folder that holds
     * SAI's folder (NewerSai).
     */
    private void changeSai() {
        /* ask first: a search nobody expected looked scary to the owner
         * (2026-11-23), and it only goes four folders deep, so a folder of
         * one's own must always be on offer */
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_change_title)
            .setMessage(R.string.saipen_change_text)
            .setPositiveButton(R.string.saipen_change_search, (d, w) -> searchAllSais())
            .setNeutralButton(R.string.saipen_change_folder, (d, w) -> chooseFolder())
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    /** Every SAI on the device, four folders deep, then the list. */
    private void searchAllSais() {
        busy(R.string.saipen_searching);
        others.execute(() -> {
            File storage = Environment.getExternalStorageDirectory();
            List<SaiLocator.Found> found = new ArrayList<>();
            List<File> zips = new ArrayList<>();
            long from = SystemClock.elapsedRealtime();
            SaiLocator.search(storage, 4, found, zips);
            SaiLocator.search(new File(storage, "Android/media"), 4, found, zips);
            List<SaiLocator.Found> complete = SaiLocator.completeNewestFirst(found);
            List<SaiLocator.Zipped> zipped = SaiLocator.notUnpacked(zips, complete);
            Log.i(TAG, "looked for SAIs: " + complete.size() + " and " + zipped.size() + " still zipped, "
                + (SystemClock.elapsedRealtime() - from) + " ms");
            ui.post(() -> {
                show(rememberedSaiDir(), null, new ArrayList<>());
                pickOne(complete, zipped);
            });
        });
    }

    /**
     * Which SAI to use: the ones found, newest first, the one in use marked,
     * then those still in their zip, and last "choose the folder myself". With
     * nothing but the one in use, says so and why a newer one may be missing.
     */
    private void pickOne(List<SaiLocator.Found> list, List<SaiLocator.Zipped> zipped) {
        boolean onlyCurrent = zipped.isEmpty() && (list.isEmpty() || (list.size() == 1 && saiDir != null
            && list.get(0).dir.getAbsolutePath().equals(saiDir.getAbsolutePath())));
        AlertDialog.Builder dialog = new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_pick_title)
            .setNegativeButton(android.R.string.cancel, null);
        if (onlyCurrent) {
            dialog.setMessage(R.string.saipen_only_one)
                .setPositiveButton(R.string.saipen_pick_folder, (d, w) -> chooseFolder())
                .show();
            return;
        }
        java.text.DateFormat df = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM);
        String[] items = new String[list.size() + zipped.size() + 1];
        for (int i = 0; i < list.size(); i++) {
            SaiLocator.Found f = list.get(i);
            items[i] = f.dir.getName() + "  (" + df.format(new java.util.Date(f.modified)) + ")"
                + (saiDir != null && f.dir.getAbsolutePath().equals(saiDir.getAbsolutePath())
                   ? "  " + getString(R.string.saipen_in_use) : "")
                + (f.is32Bit() ? "  " + getString(R.string.saipen_32bit_short)
                   : f.isOld() ? "  " + getString(R.string.saipen_version_old_short) : "")
                + inFolder(f.dir);
        }
        for (int i = 0; i < zipped.size(); i++) {
            SaiLocator.Zipped z = zipped.get(i);
            items[list.size() + i] = z.zip.getName() + "  " + getString(R.string.saipen_zipped_short)
                + (z.bits == 32 ? "  " + getString(R.string.saipen_32bit_short)
                   : SaiVersion.state(z.day) == SaiVersion.State.OLD ? "  " + getString(R.string.saipen_version_old_short) : "")
                + inFolder(z.zip);
        }
        items[items.length - 1] = getString(R.string.saipen_pick_folder);
        dialog.setItems(items, (d, which) -> {
            if (which == items.length - 1) chooseFolder();
            else if (which >= list.size()) unpackAndChange(zipped.get(which - list.size()).zip);
            else changeTo(list.get(which).dir);
        }).show();
    }

    /** The folder it is in, on a line of its own: two copies of one build
     *  (Telegram's and Download's) look the same by name alone. */
    private String inFolder(File f) {
        String root = Environment.getExternalStorageDirectory().getAbsolutePath(), parent = f.getAbsoluteFile().getParent();
        if (parent != null && parent.startsWith(root)) parent = parent.substring(root.length());
        if (parent == null || parent.isEmpty()) parent = "/";
        return "\n" + getString(R.string.saipen_in_folder, parent);
    }

    private File rememberedSaiDir() {
        String path = prefs.getString(PREF_SAI_DIR, null);
        if (path == null) return null;
        File dir = new File(path);
        return SaiLocator.isComplete(dir) ? dir : null;
    }

    private void show(File remembered, SaiLocator.Found best, List<File> zips) {
        show(remembered, best, zips, null);
    }

    /** `sai1`: a SAI Ver.1 found where there is no Ver.2 (SaiLocator.ver1), or null. */
    private void show(File remembered, SaiLocator.Found best, List<File> zips, File sai1) {
        saiDir = remembered != null ? remembered : (best != null && best.complete ? best.dir : null);
        zip = saiDir == null && !zips.isEmpty() ? zips.get(0) : null;
        if (saiDir != null) prefs.edit().putString(PREF_SAI_DIR, saiDir.getPath()).apply();

        /* the 32-bit SAI doesn't start properly here: say so instead of Start */
        boolean is32 = saiDir != null && SaiLocator.exeBits(new File(saiDir, "sai2.exe")) == 32;

        progress.setVisibility(View.GONE);
        /* a 32-bit SAI: the big button changes SAI instead of starting it */
        btnStart.setVisibility(saiDir != null ? View.VISIBLE : View.GONE);
        findViewById(R.id.SaiPenAutostart).setVisibility(saiDir != null && !is32 ? View.VISIBLE : View.GONE);
        findViewById(R.id.SaiPenTurnBox).setVisibility(saiDir != null && !is32 ? View.VISIBLE : View.GONE);
        findViewById(R.id.SaiPenSizeBox).setVisibility(saiDir != null && !is32 ? View.VISIBLE : View.GONE);
        btnStart.setText(is32 ? getString(R.string.saipen_change_sai) : startLabel());
        btnUnzip.setVisibility(zip != null ? View.VISIBLE : View.GONE);
        btnSite.setVisibility(saiDir == null && zip == null ? View.VISIBLE : View.GONE);
        btnSearch.setVisibility(saiDir == null && zip == null ? View.VISIBLE : View.GONE);
        btnSearch.setEnabled(true);
        btnChoose.setText(saiDir != null ? R.string.saipen_change_sai : R.string.saipen_choose);
        btnChoose.setVisibility(is32 ? View.GONE : View.VISIBLE);
        btnChoose.setEnabled(true);
        showHint();

        if (is32) {
            tvStatus.setText(R.string.saipen_32bit_title);
            tvSaiPath.setText(getString(R.string.saipen_32bit) + "\n" + saiDir.getPath());
            return;
        }
        if (saiDir != null) {
            readSaiSizes(new File(saiDir, "sai2.exe"));
            tvStatus.setText(R.string.saipen_ready);
            tvSaiPath.setText(saiDir.getPath());
        }
        else if (zip != null) {
            tvStatus.setText(R.string.saipen_zip_found);
            tvSaiPath.setText(zip.getPath());
        }
        else if (best != null) {
            tvStatus.setText(R.string.saipen_incomplete);
            tvSaiPath.setText(best.dir.getPath());
        }
        else if (sai1 != null) {
            tvStatus.setText(R.string.saipen_sai1_title);
            tvSaiPath.setText(getString(R.string.saipen_sai1) + "\n" + sai1.getPath());
        }
        else {
            tvStatus.setText(R.string.saipen_not_found);
            tvSaiPath.setText("");
        }

        installLicence();
        refreshLicence();
        showReadiness();

        /* SAI found the first time: the screen says so and waits for "Start
         * SAI". A licence file found next to it or in Downloads is used
         * right away and named; only without one is there a question.
         * A new install has its own System ID: no certificate on the device
         * can be for it yet, so the screen says how to get one instead. */
        if (saiDir != null && shouldAskAboutLicence()) {
            if (ownIdSince() > 0) explainOwnSystemId();
            else searchLicence();
        }
        else if (autoLaunch && saiDir != null) launch();
        autoLaunch = false;
    }

    /** Which sizes this SAI has (SaiSize.offered): its versions differ. */
    private void readSaiSizes(File exe) {
        others.execute(() -> {
            int[] sizes = SaiSize.offered(exe);
            ui.post(() -> {
                if (isDestroyed() || saiDir == null || !exe.equals(new File(saiDir, "sai2.exe"))) return;
                saiSizes = sizes;
                showSaiSize.run();
            });
        });
    }

    /** First start: search the device for SAI, or pick its folder? */
    private void askHowToFind() {
        new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_find_title)
            .setMessage(R.string.saipen_find_text)
            .setPositiveButton(R.string.saipen_find_auto, (d, w) -> scanDevice())
            .setNegativeButton(R.string.saipen_find_manual, (d, w) -> {
                prefs.edit().putString(PREF_SEARCH, "manual").apply();
                show(null, null, new ArrayList<>());
                chooseFolder();
            })
            .setCancelable(false)
            .show();
    }

    /* ---- first run without a licence ---- */

    private boolean shouldAskAboutLicence() {
        return container != null && !prefs.getBoolean(PREF_LICENCE_ASKED, false)
            && SaiLocator.installedLicences(saiV2Dir()).isEmpty();
    }

    /** "Add a SAI licence", or "Change or remove the licence" once there is
     *  one. */
    private void askAboutLicence() {
        if (licenceDialog != null && licenceDialog.isShowing()) return;
        if (container != null && !SaiLocator.installedLicences(saiV2Dir()).isEmpty()) {
            licenceDialog = new AlertDialog.Builder(this, DIALOG_THEME)
                .setTitle(R.string.saipen_licence_q_title)
                .setMessage(getString(R.string.saipen_licence_change_text,
                                      SaiLocator.maskedLicenceName(SaiLocator.installedLicences(saiV2Dir()).get(0).getName())))
                .setPositiveButton(R.string.saipen_licence_q_pick, (d, w) -> pickLicence())
                .setNeutralButton(R.string.saipen_licence_remove, (d, w) -> removeLicence())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
            return;
        }
        licenceDialog = new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_licence_q_title)
            .setMessage(R.string.saipen_licence_q_text)
            .setPositiveButton(R.string.saipen_licence_q_search, (d, w) -> searchLicence())
            .setNeutralButton(R.string.saipen_licence_q_pick, (d, w) -> pickLicence())
            .setNegativeButton(R.string.saipen_licence_q_without, (d, w) ->
                prefs.edit().putBoolean(PREF_LICENCE_ASKED, true).apply())
            .setCancelable(false)
            .show();
    }

    /** 0 for a container made before the per-device System ID. */
    private long ownIdSince() {
        return prefs.getLong(PREF_OWN_ID_SINCE, 0);
    }

    /** A new install: first the System ID, then the certificate for it. A
     *  certificate downloaded after this install is picked up by itself
     *  (installLicence), one from before is not: it is for another computer. */
    private void explainOwnSystemId() {
        if (licenceDialog != null && licenceDialog.isShowing()) return;
        licenceDialog = new AlertDialog.Builder(this, DIALOG_THEME)
            .setTitle(R.string.saipen_own_id_title)
            .setMessage(R.string.saipen_own_id_text)
            .setPositiveButton(R.string.saipen_own_id_start, (d, w) -> {
                prefs.edit().putBoolean(PREF_LICENCE_ASKED, true).putBoolean(PREF_LICENCE_SEARCH, true).apply();
                launch();
            })
            .setNeutralButton(R.string.saipen_licence_q_site, (d, w) -> {
                prefs.edit().putBoolean(PREF_LICENCE_ASKED, true).putBoolean(PREF_LICENCE_SEARCH, true).apply();
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LICENCE_SITE)));
            })
            .setNegativeButton(R.string.saipen_licence_q_pick, (d, w) -> pickLicence())
            .setCancelable(false)
            .show();
    }

    /** Looks in Downloads and SAI's folder: a licence found is used and
     *  named; none found, and the screen says how to get one. */
    private void searchLicence() {
        if (container == null) return;
        List<File> roots = licenceRoots();
        others.execute(() -> {
            File found = SaiLocator.newestLicence(roots, 2, ownIdSince());
            ui.post(() -> {
                prefs.edit().putBoolean(PREF_LICENCE_ASKED, true).apply();
                if (found == null) {
                    new AlertDialog.Builder(this, DIALOG_THEME)
                        .setTitle(R.string.saipen_licence_q_title)
                        .setMessage(R.string.saipen_licence_none_found)
                        .setPositiveButton(R.string.saipen_licence_q_pick, (d, w) -> pickLicence())
                        .setNeutralButton(R.string.saipen_licence_q_site, (d, w) ->
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LICENCE_SITE))))
                        .setNegativeButton(R.string.saipen_licence_q_without, null)
                        .show();
                    return;
                }
                useFoundLicence(found);
            });
        });
    }

    /** Out of SAI's folder in this app; the file it came from stays, and it
     *  is no longer picked up by itself (until "Look for it" again). */
    private void removeLicence() {
        if (container == null) return;
        File saiV2 = saiV2Dir();
        prefs.edit().putBoolean(PREF_LICENCE_SEARCH, false).putBoolean(PREF_LICENCE_ASKED, true).apply();
        others.execute(() -> {
            SaiLocator.removeLicences(saiV2);
            ui.post(() -> {
                refreshLicence();
                Toast.makeText(this, R.string.saipen_licence_removed, Toast.LENGTH_LONG).show();
            });
        });
    }

    private void useFoundLicence(File found) {
        File saiV2 = saiV2Dir();
        others.execute(() -> {
            boolean ok;
            try {
                SaiLocator.installLicence(found, saiV2);
                ok = true;
            }
            catch (IOException e) {
                ok = false;
            }
            boolean added = ok;
            ui.post(() -> {
                /* yes to this one is a yes to a newer one later: a new
                 * certificate for a new System ID lands in Downloads */
                if (added) prefs.edit().putBoolean(PREF_LICENCE_SEARCH, true).apply();
                refreshLicence();
                if (added) Toast.makeText(this, getString(R.string.saipen_licence_found,
                                                          SaiLocator.maskedLicenceName(found.getName()), found.getParent()), Toast.LENGTH_LONG).show();
                else Toast.makeText(this, R.string.saipen_licence_bad, Toast.LENGTH_LONG).show();
            });
        });
    }

    private void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(intent, REQUEST_FOLDER);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_LICENCE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) addLicence(data.getData());
            return;
        }
        if (requestCode == REQUEST_BRUSHES) {
            if (resultCode != RESULT_OK || data == null) return;
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
            }
            else if (data.getData() != null) uris.add(data.getData());
            if (!uris.isEmpty()) readBrushes(pickedFiles(uris), false);
            return;
        }
        if (requestCode == REQUEST_MODELS) {
            if (resultCode != RESULT_OK || data == null) return;
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
            }
            else if (data.getData() != null) uris.add(data.getData());
            if (!uris.isEmpty()) addModels(uris);
            return;
        }
        if (requestCode == REQUEST_FONTS) {
            if (resultCode != RESULT_OK || data == null) return;
            List<Uri> uris = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
            }
            else if (data.getData() != null) uris.add(data.getData());
            if (!uris.isEmpty()) addFonts(uris);
            return;
        }
        if (requestCode == REQUEST_PC_SETTINGS) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            readBrushes(pickedFiles(java.util.Collections.singletonList(data.getData())), true);
            return;
        }
        if (requestCode == REQUEST_SETTINGS_EXPORT) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) writeSettingsZip(data.getData());
            else changeTo = null;   /* nothing saved, so SAI stays the one it was */
            return;
        }
        if (requestCode == REQUEST_STATS_EXPORT) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && statsCsv != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out == null) throw new IOException("could not open file");
                    out.write(statsCsv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    Toast.makeText(this, R.string.saipen_stats_exported, Toast.LENGTH_SHORT).show();
                }
                catch (IOException e) {
                    Toast.makeText(this, R.string.saipen_stats_export_failed, Toast.LENGTH_LONG).show();
                }
            }
            statsCsv = null;
            return;
        }
        if (requestCode != REQUEST_FOLDER || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        String path = SaiLocator.treeDocIdToPath(DocumentsContract.getTreeDocumentId(data.getData()),
                                                 Environment.getExternalStorageDirectory().getPath());
        if (path == null) {
            tvStatus.setText(R.string.saipen_no_path);
            return;
        }
        File picked = new File(path);
        busy(R.string.saipen_searching);
        others.execute(() -> {
            /* the folder itself, or SAI somewhere inside it */
            List<SaiLocator.Found> all = SaiLocator.scan(picked, 3);
            SaiLocator.Found best = SaiLocator.best(all);
            List<SaiLocator.Found> complete = SaiLocator.completeNewestFirst(all);
            List<File> zips = best == null ? SaiLocator.zips(picked, 3) : new ArrayList<>();
            File sai1 = best == null && zips.isEmpty() ? SaiLocator.ver1(picked, 3) : null;
            ui.post(() -> {
                File inUse = rememberedSaiDir();
                if (complete.size() > 1) {
                    show(inUse, null, new ArrayList<>());
                    pickOne(complete, new ArrayList<>());
                    return;
                }
                if (inUse != null && best != null && best.complete) {
                    show(inUse, null, new ArrayList<>());
                    changeTo(best.dir);
                    return;
                }
                if (best != null && best.complete) prefs.edit().putString(PREF_SAI_DIR, best.dir.getPath()).apply();
                show(best != null && best.complete ? best.dir : null, best, zips, sai1);
                if (best == null && zips.isEmpty() && sai1 == null) tvStatus.setText(R.string.saipen_not_here);
            });
        });
    }

    private void unzip() {
        File z = zip;
        if (z == null) return;
        busy(R.string.saipen_unzipping);
        others.execute(() -> {
            try {
                File dir = SaiLocator.unzipNextToIt(z);
                ui.post(() -> {
                    if (SaiLocator.isComplete(dir)) prefs.edit().putString(PREF_SAI_DIR, dir.getPath()).apply();
                    locate();
                });
            }
            catch (IOException e) {
                ui.post(() -> idle(getString(R.string.saipen_unzip_failed) + "\n" + e.getMessage()));
            }
        });
    }

    /* ---- starting SAI ---- */

    private boolean packingBeforeStart;

    /* ---- the newest drawings (RecentDrawings, Sai2Thumb) ---- */

    private static final int RECENT_W_DP = 92, RECENT_H_DP = 120;

    /* Which rows the Drawings card shows (Settings, Start screen). */
    static final String PREF_HOME_DRAWINGS = "home_show_drawings";
    static final String PREF_HOME_REFERENCES = "home_show_references";
    static final String PREF_HOME_TIMELAPSES = "home_show_timelapses";
    /** A tap on a start-screen drawing shows its page (as in All drawings) instead of opening SAI. */
    static final String PREF_HOME_TAP_PAGE = "home_tap_shows_page";
    /* a tap on a drawing shows its page first (owner, 2026-12-03): one tap
       less into SAI was easy to hit by accident; the page has Open in SAI */
    static final boolean HOME_TAP_PAGE_BY_DEFAULT = true;

    /** Fills the Drawings card's rows of thumbnails: the newest drawings (a
     *  tap opens one in SAI), and, when turned on, the reference pictures
     *  (open in SAI too) and the timelapses (a tap plays one). */
    private void showRecent() {
        File folder = SaiPenSetup.drawingsFolder();
        int round = ++recentRound;
        int px = (int) (RECENT_H_DP * getResources().getDisplayMetrics().density);
        boolean wantDrawings = prefs.getBoolean(PREF_HOME_DRAWINGS, true);
        boolean wantRefs = prefs.getBoolean(PREF_HOME_REFERENCES, false);
        boolean wantTimelapses = prefs.getBoolean(PREF_HOME_TIMELAPSES, false);
        /* the format chips are All drawings' own filter: the start screen
           shows every drawing (a hidden .sai2 there emptied this row,
           2026-11-27) */
        thumbs.execute(() -> {
            List<File> listed;
            try {
                listed = RecentDrawings.newest(folder, Integer.MAX_VALUE);
            }
            catch (Throwable t) {
                Guard.caught("start screen: listing the drawings", t);
                listed = new ArrayList<>();
            }
            List<File> every = listed;
            followRenames(folder, every);
            /* references are the artist's, not drawings: their own row */
            List<File> own = new ArrayList<>(), refs = new ArrayList<>();
            for (File f : every) (RecentDrawings.isReference(f, folder) ? refs : own).add(f);
            List<File> files = wantDrawings ? first(own) : new ArrayList<>();
            List<File> refFiles = wantRefs ? first(refs) : new ArrayList<>();
            List<android.graphics.Bitmap> pictures = new ArrayList<>(), refPictures = new ArrayList<>();
            /* one picture that can't be read must not keep the whole row away */
            for (File f : files) pictures.add(safeThumbnail(f, px));
            for (File f : refFiles) refPictures.add(safeThumbnail(f, px));
            /* the Drawings page's row: always the newest, even with the start screen's row off */
            List<File> pageFiles = wantDrawings ? files : first(own);
            List<android.graphics.Bitmap> pagePictures = wantDrawings ? pictures : new ArrayList<>();
            if (!wantDrawings) for (File f : pageFiles) pagePictures.add(safeThumbnail(f, px));
            /* the time on each, for the line under its picture (DrawingDays) */
            List<DrawingDays.Summary> spent = new ArrayList<>();
            try {
                java.util.Map<String, DrawingDays.Summary> sums = DrawingDays.summaries(
                    CanvasTime.load(new File(getFilesDir(), CanvasTime.FILE)).all(), java.time.ZoneId.systemDefault());
                for (File f : files) spent.add(sums.get(drawingKey(folder, f)));
            }
            catch (RuntimeException e) {
                Guard.caught("start screen: no time per drawing", e);
                spent.clear();
            }
            List<DrawingLibrary.Drawing> videos = new ArrayList<>();
            List<android.graphics.Bitmap> stills = new ArrayList<>();
            if (wantTimelapses) {
                try {
                    for (DrawingLibrary.Drawing d : TimelapseShelf.load().newestFirst()) {
                        if (videos.size() >= RecentDrawings.MAX) break;
                        if (d.pieces.isEmpty() || !TimelapseShelf.joined(d, 0).isFile()) continue;
                        videos.add(d);
                        File still = TimelapseShelf.still(d);
                        stills.add(still.isFile() ? pictureFile(still, px) : null);
                    }
                }
                catch (Throwable e) {
                    Guard.caught("start screen: no timelapse list", e);
                    while (stills.size() < videos.size()) stills.add(null);
                }
            }
            DrawingLinks links = DrawingLinks.load(new File(getFilesDir(), DrawingLinks.FILE));
            ui.post(() -> {
                if (round != recentRound || isDestroyed()) return;
                List<String> titles = new ArrayList<>(), refTitles = new ArrayList<>(), videoTitles = new ArrayList<>();
                List<Runnable> taps = new ArrayList<>(), refTaps = new ArrayList<>(), videoTaps = new ArrayList<>();
                for (File f : files) { titles.add(RecentDrawings.title(f)); taps.add(() -> tapDrawing(f)); }
                for (File f : refFiles) { refTitles.add(RecentDrawings.title(f)); refTaps.add(() -> tapDrawing(f)); }
                for (DrawingLibrary.Drawing d : videos) {
                    videoTitles.add(timelapseName(d, links));
                    videoTaps.add(() -> TimelapsesDialog.play(this, d));
                }
                List<File> videoFiles = new ArrayList<>();
                for (DrawingLibrary.Drawing d : videos) videoFiles.add(TimelapseShelf.joined(d, 0));
                List<String> details = new ArrayList<>();
                for (DrawingDays.Summary d : spent) details.add(d == null ? "" : recentLine(d));
                fillRow(R.id.SaiPenRecentScroll, R.id.SaiPenRecent, 0, titles, pictures, taps, R.string.saipen_recent_open, null,
                        details.size() == titles.size() ? details : null);
                List<String> pageTitles = new ArrayList<>();
                List<Runnable> pageTaps = new ArrayList<>();
                for (File f : pageFiles) { pageTitles.add(RecentDrawings.title(f)); pageTaps.add(() -> tapDrawing(f)); }
                fillRow(R.id.SaiPenDrawingsPageScroll, R.id.SaiPenDrawingsPage, 0, pageTitles, pagePictures, pageTaps,
                        R.string.saipen_recent_open, null, null);
                fillRow(R.id.SaiPenRefsScroll, R.id.SaiPenRefs, R.id.SaiPenRefsLabel, refTitles, refPictures, refTaps,
                        R.string.saipen_recent_open, null, null);
                fillRow(R.id.SaiPenTlScroll, R.id.SaiPenTl, R.id.SaiPenTlLabel, videoTitles, stills, videoTaps, 0, videoFiles, null);
                Log.i(TAG, "start screen: " + files.size() + " drawing(s)" + (wantDrawings ? "" : " (row off)") + " of "
                      + own.size() + ", " + refFiles.size() + " reference(s)" + (wantRefs ? "" : " (row off)") + ", "
                      + videos.size() + " timelapse(s)" + (wantTimelapses ? "" : " (row off)"));
                ((TextView) findViewById(R.id.SaiPenAllDrawingsValue))
                    .setText(own.isEmpty() ? "" : String.valueOf(own.size()));
                /* no pictures: Start goes full width instead of beside an empty space */
                if (pages != null) pages.arrangeTop();
                /* the screen in its place: the closing cover may fade now (CloseFade) */
                if (homeFade != null) homeFade.run();
            });
        });
    }

    /** A timelapse's name with no "????" from the DLL (TimelapseNames). */
    String timelapseName(DrawingLibrary.Drawing d) {
        return timelapseName(d, DrawingLinks.load(new File(getFilesDir(), DrawingLinks.FILE)));
    }

    String timelapseName(DrawingLibrary.Drawing d, DrawingLinks links) {
        return TimelapseNames.shown(d.title, d.folder, links == null ? null : links.fileOf(d.id),
                                    getString(R.string.saipen_tl_unnamed));
    }

    /** The Timelapse page's row: the newest timelapses, whatever the start
     *  screen shows, so the page has something to look at first. */
    private void showTimelapseRow() {
        int px = (int) (RECENT_H_DP * getResources().getDisplayMetrics().density);
        thumbs.execute(() -> {
            List<DrawingLibrary.Drawing> videos = new ArrayList<>();
            List<android.graphics.Bitmap> stills = new ArrayList<>();
            try {
                for (DrawingLibrary.Drawing d : TimelapseShelf.load().newestFirst()) {
                    if (videos.size() >= RecentDrawings.MAX) break;
                    if (d.pieces.isEmpty() || !TimelapseShelf.joined(d, 0).isFile()) continue;
                    videos.add(d);
                    File still = TimelapseShelf.still(d);
                    stills.add(still.isFile() ? pictureFile(still, px) : null);
                }
            }
            catch (Throwable e) {
                Guard.caught("timelapse page: no timelapse list", e);
                while (stills.size() < videos.size()) stills.add(null);
            }
            DrawingLinks links = DrawingLinks.load(new File(getFilesDir(), DrawingLinks.FILE));
            ui.post(() -> {
                if (isDestroyed()) return;
                List<String> titles = new ArrayList<>();
                List<Runnable> taps = new ArrayList<>();
                List<File> files = new ArrayList<>();
                for (DrawingLibrary.Drawing d : videos) {
                    titles.add(timelapseName(d, links));
                    taps.add(() -> TimelapsesDialog.play(this, d));
                    files.add(TimelapseShelf.joined(d, 0));
                }
                fillRow(R.id.SaiPenTlPageScroll, R.id.SaiPenTlPage, 0, titles, stills, taps, 0, files, null);
            });
        });
    }

    /** The Brushes page's row: the newest brush and paper textures, brush and
     *  scatter shapes in SAI (by file time), with Browse's samples; a tap
     *  opens Browse. `settings` null: SAI's folder is not there, no row. */
    private void showNewestBrushes(File settings) {
        if (isDestroyed()) return;    /* SAI was started meanwhile: `others` takes nothing any more */
        android.widget.HorizontalScrollView scroll = findViewById(R.id.SaiPenNewestBrushesScroll);
        LinearLayout row = findViewById(R.id.SaiPenNewestBrushes);
        if (settings == null) {
            scroll.setVisibility(View.GONE);
            return;
        }
        others.execute(() -> {
            List<Object[]> all = new ArrayList<>();
            for (int k = 0; k < SettingsContents.TOOLS; k++)
                for (File f : SettingsContents.pictures(settings, k)) all.add(new Object[] {k, f});
            all.sort((a, b) -> Long.compare(((File) b[1]).lastModified(), ((File) a[1]).lastModified()));
            List<Object[]> newest = BrowseIndex.first(all, 10);
            ui.post(() -> {
                if (isDestroyed()) return;
                row.removeAllViews();
                scroll.setVisibility(newest.isEmpty() ? View.GONE : View.VISIBLE);
                BrowseThumbs bt = BrowseThumbs.get(this);
                float dp = getResources().getDisplayMetrics().density;
                int size = (int) (72 * dp);
                for (Object[] e : newest) {
                    int kind = (Integer) e[0];
                    File f = (File) e[1];
                    LinearLayout item = new LinearLayout(this);
                    item.setOrientation(LinearLayout.VERTICAL);
                    item.setBackgroundResource(R.drawable.saipen_row);
                    int p = (int) (4 * dp);
                    item.setPadding(p, p, p, p);
                    item.setOnClickListener(v -> openBrowser(BrowseDialog.ALL));
                    android.widget.ImageView img = new android.widget.ImageView(this);
                    img.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                    img.setBackground(rounded(0xFFF4F2EC, 10 * dp));
                    img.setClipToOutline(true);
                    item.addView(img, new LinearLayout.LayoutParams(size, size));
                    bt.load(bt.picture(kind, f), img);
                    TextView name = new TextView(this, null, 0, R.style.SaiPenNote);
                    name.setText(SettingsContents.bareName(f));
                    name.setMaxLines(1);
                    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    item.setContentDescription(SettingsContents.bareName(f));
                    item.addView(name, new LinearLayout.LayoutParams(size, LinearLayout.LayoutParams.WRAP_CONTENT));
                    row.addView(item);
                }
            });
        });
    }

    /** The newest RecentDrawings.MAX of `files`. */
    private static List<File> first(List<File> files) {
        return new ArrayList<>(files.subList(0, Math.min(files.size(), RecentDrawings.MAX)));
    }

    /** The SD cards and USB drives mounted now, as folders SAI can reach. */
    private List<String> removableVolumes() {
        List<String> out = new ArrayList<>();
        try {
            android.os.storage.StorageManager sm = getSystemService(android.os.storage.StorageManager.class);
            for (android.os.storage.StorageVolume v : sm.getStorageVolumes()) {
                if (!v.isRemovable() || !android.os.Environment.MEDIA_MOUNTED.equals(v.getState())) continue;
                File dir = null;
                if (android.os.Build.VERSION.SDK_INT >= 30) dir = v.getDirectory();
                if (dir == null && v.getUuid() != null) dir = new File("/storage/" + v.getUuid());
                if (dir != null && dir.isDirectory()) out.add(dir.getPath());
            }
        }
        catch (RuntimeException e) {
            Guard.caught("drives: SD cards and USB drives not listed", e);
        }
        return out;
    }

    /** A start-screen drawing tapped: into SAI, or its page when the artist chose so. */
    private void tapDrawing(File f) {
        if (prefs.getBoolean(PREF_HOME_TAP_PAGE, HOME_TAP_PAGE_BY_DEFAULT)) DrawingsDialog.showDrawing(this, thumbs, f);
        else openDrawing(f, null);
    }

    /** A start-screen tile's line: the time only, "7 h 20 min", as the
     *  tile is too narrow for the days too (All drawings shows them). */
    private String recentLine(DrawingDays.Summary d) {
        return d.seconds < 60 ? getString(R.string.saipen_under_minute_short) : duration(d.seconds);
    }

    /** A drawing's key in CanvasTime: its path under SAI Drawings; null outside it. */
    /** A drawing renamed or moved in a file manager keeps its time
     *  (CanvasTime.follow): every file under SAI Drawings, by key, with its
     *  size, time of change and inode, and its fingerprint and look when
     *  asked. Only with SAI closed: while it runs, its own count is saved
     *  over the file. */
    private void followRenames(File folder, List<File> files) {
        if (SpeedSession.running()) return;
        try {
            java.util.Map<String, long[]> now = new java.util.HashMap<>();
            java.util.Map<String, File> byKey = new java.util.HashMap<>();
            for (File f : files) {
                String key = drawingKey(folder, f);
                if (key == null) continue;
                now.put(key, new long[] {f.length(), f.lastModified(), inodeOf(f)});
                byKey.put(key, f);
            }
            CanvasTime.Reader read = new CanvasTime.Reader() {
                @Override public long print(String key) {
                    File f = byKey.get(key);
                    return f == null ? 0 : FilePrint.of(f);
                }
                @Override public long look(String key) {
                    File f = byKey.get(key);
                    return f == null ? 0 : lookOf(f);
                }
            };
            File file = new File(getFilesDir(), CanvasTime.FILE);
            CanvasTime ct = CanvasTime.load(file);
            java.util.Map<String, String> moved = new java.util.HashMap<>();
            java.util.Map<String, long[]> outside = outsideFiles(ct, folder, moved);
            if ((ct.follow(now, moved, outside, read) || !moved.isEmpty()) && !ct.saveIfChanged(file))
                Log.w(TAG, "start screen: time per drawing not saved");
            if (!moved.isEmpty()) {
                /* what was decided by hand for a drawing goes along with it */
                File linksFile = new File(getFilesDir(), DrawingLinks.FILE);
                DrawingLinks links = DrawingLinks.load(linksFile);
                for (java.util.Map.Entry<String, String> m : moved.entrySet()) {
                    links.moveFile(m.getKey(), m.getValue());
                    if (CanvasTime.isDetached(m.getValue()))
                        Log.i(TAG, "start screen: another file took the name " + m.getKey() + ", the old drawing's time is set apart");
                    else
                        Log.i(TAG, "start screen: " + m.getKey() + " was renamed to " + m.getValue() + ", its time follows");
                }
                links.save(linksFile);
            }
        }
        catch (RuntimeException e) {
            Guard.caught("start screen: following renamed drawings", e);
        }
    }

    /** Drawings SAI had open on another drive (CanvasTime.isOutside): is
     *  each file still there, by the drive letters SAI last ran with. One
     *  that is SAI Drawings itself under another letter (E:/Documents/SAI
     *  Drawings/...) moves onto its F: key at once, into `moved`. */
    private java.util.Map<String, long[]> outsideFiles(CanvasTime ct, File folder, java.util.Map<String, String> moved) {
        java.util.Map<String, long[]> out = new java.util.HashMap<>();
        String setting = prefs.getString(CanvasTime.PREF_DRIVES, null);
        Container c = container;
        if (setting == null && c != null) setting = c.getDrives();
        java.util.Map<Character, String> drives = CanvasTime.drives(setting);
        if (drives.isEmpty()) return out;
        for (String key : ct.outsideKeys()) {
            String path = CanvasTime.pathOf(key, drives);
            if (path == null) continue;
            File f = new File(path);
            String inside = drawingKey(folder, f);
            if (inside == null) {
                /* through a link (G:) or a second path to the same place */
                try {
                    inside = drawingKey(folder.getCanonicalFile(), f.getCanonicalFile());
                }
                catch (java.io.IOException | RuntimeException ignored) {
                }
            }
            if (inside != null) {
                if (ct.move(key, inside)) moved.put(key, inside);
                continue;
            }
            out.put(key, f.isFile() ? new long[] {f.length(), f.lastModified()} : new long[0]);
        }
        return out;
    }

    /** The file system's number for the file (kept through a rename or a
     *  move on the same storage, new for a copy); 0 when not known. */
    private static long inodeOf(File f) {
        try {
            return android.system.Os.stat(f.getPath()).st_ino;
        }
        catch (Exception e) {
            return 0;
        }
    }

    /** A drawing's look for CanvasTime (FilePrint.look): its small picture on 8 x 8; 0 when it has none. */
    private static long lookOf(File f) {
        android.graphics.Bitmap b = thumbnail(f, 64);
        if (b == null) return 0;
        try {
            android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(b, 8, 8, true);
            int[] px = new int[64];
            small.getPixels(px, 0, 8, 0, 0, 8, 8);
            if (small != b) small.recycle();
            int[] grey = new int[64];
            for (int i = 0; i < 64; i++) {
                int c = px[i];
                grey[i] = (((c >> 16) & 0xff) * 299 + ((c >> 8) & 0xff) * 587 + (c & 0xff) * 114) / 1000;
            }
            return FilePrint.look(grey);
        }
        catch (RuntimeException e) {
            return 0;
        }
        finally {
            b.recycle();
        }
    }

    static String drawingKey(File drawingsFolder, File drawing) {
        try {
            java.nio.file.Path rel = drawingsFolder.toPath().relativize(drawing.toPath());
            String key = rel.toString().replace(File.separatorChar, '/');
            return key.isEmpty() || key.startsWith("..") ? null : key;
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    /** "All drawings": every drawing, searched and sorted (DrawingsDialog). */
    private void openAllDrawings() {
        DrawingsDialog.show(this, thumbs);
    }

    /** DrawingsDialog deleted some: the row of recent ones and the count follow. */
    void drawingsChanged() {
        if (!isDestroyed()) showRecent();
    }

    /** Where SAI's C: drive is, for the copies inside the app; null before the container is ready. */
    File containerRootDir() {
        return container == null ? null : container.getRootDir();
    }

    /** The drawing's picture, no bigger than about twice `maxPx` across: the
     *  small one SAI or Photoshop keeps in a .sai2 or .psd/.psb (made from the
     *  finished picture in a .psd that has none, as SAI's own), the picture
     *  itself for .png, .jpg and .bmp. Null if it cannot be read, and for
     *  .sai and .tga, which Android cannot show. */
    static android.graphics.Bitmap thumbnail(File drawing, int maxPx) {
        try {
            String kind = DrawingFormats.of(drawing);
            byte[] jpeg;
            if (kind.equals("sai2")) jpeg = Sai2Thumb.jpeg(drawing);
            else if (kind.equals("psd") || kind.equals("psb")) {
                try {
                    jpeg = PsdThumb.jpeg(drawing);
                }
                catch (PsdThumb.NoThumbnail e) {
                    return psdPicture(drawing, maxPx);
                }
            }
            else if (kind.equals("png") || kind.equals("jpg") || kind.equals("bmp")) return pictureFile(drawing, maxPx);
            else return null;
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2;
            o = new android.graphics.BitmapFactory.Options();
            o.inSampleSize = sample;
            return android.graphics.BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
        }
        catch (IOException | RuntimeException e) {
            Log.w(TAG, "no thumbnail for " + drawing.getName() + ": " + e.getMessage());
            return null;
        }
    }

    /** For a .psd without a small picture in it, as SAI saves them. */
    static android.graphics.Bitmap psdPicture(File f, int maxPx) throws IOException {
        PsdThumb.Picture p = PsdThumb.picture(f, maxPx);
        return android.graphics.Bitmap.createBitmap(p.argb, p.width, p.height, android.graphics.Bitmap.Config.ARGB_8888);
    }

    /** A picture file decoded no bigger than about twice `maxPx` across. */
    static android.graphics.Bitmap pictureFile(File f, int maxPx) {
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeFile(f.getPath(), o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2;
        android.graphics.BitmapFactory.Options d = new android.graphics.BitmapFactory.Options();
        d.inSampleSize = sample;
        return android.graphics.BitmapFactory.decodeFile(f.getPath(), d);
    }

    /** One row of thumbnails with names under them; empty hides the row
     *  and its label (`labelId`, 0 for none). `describe` reads "Open %s"
     *  for a picture, 0 to use the name alone. */
    /** A thumbnail, or null if anything at all goes wrong reading it. */
    private static android.graphics.Bitmap safeThumbnail(File f, int px) {
        try {
            return thumbnail(f, px);
        }
        catch (Throwable t) {
            Guard.caught("start screen: no picture for a drawing", t);
            return null;
        }
    }

    /** `videos` (null for none): a timelapse per item, played in the
     *  picture's place while the pen hovers over it (HoverVideo). */
    private void fillRow(int scrollId, int rowId, int labelId, List<String> titles,
                         List<android.graphics.Bitmap> pictures, List<Runnable> taps, int describe,
                         List<File> videos, List<String> details) {
        View scroll = findViewById(scrollId);
        android.widget.LinearLayout row = findViewById(rowId);
        row.removeAllViews();
        scroll.setVisibility(titles.isEmpty() ? View.GONE : View.VISIBLE);
        if (labelId != 0) findViewById(labelId).setVisibility(titles.isEmpty() ? View.GONE : View.VISIBLE);
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < titles.size(); i++) {
            String title = titles.get(i);
            Runnable tap = taps.get(i);

            android.widget.LinearLayout item = new android.widget.LinearLayout(this);
            item.setOrientation(android.widget.LinearLayout.VERTICAL);
            item.setBackgroundResource(R.drawable.saipen_row);
            item.setPadding((int) (4 * dp), (int) (4 * dp), (int) (4 * dp), (int) (4 * dp));
            item.setContentDescription(describe != 0 ? getString(describe, title) : title);
            item.setOnClickListener(v -> tap.run());

            int pad = (int) (3 * dp);
            View picture;
            if (videos != null && i < videos.size()) {
                HoverVideo hv = new HoverVideo(this);
                hv.setBackgroundResource(R.drawable.saipen_tile);
                hv.setPadding(pad, pad, pad, pad);
                hv.setStill(pictures.get(i));
                hv.setVideo(videos.get(i));
                picture = hv;
            }
            else {
                android.widget.ImageView img = new android.widget.ImageView(this);
                img.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                img.setBackgroundResource(R.drawable.saipen_tile);
                img.setPadding(pad, pad, pad, pad);
                if (pictures.get(i) != null) img.setImageBitmap(pictures.get(i));
                picture = img;
            }
            item.addView(picture, new android.widget.LinearLayout.LayoutParams(
                (int) (RECENT_W_DP * dp), (int) (RECENT_H_DP * dp)));

            TextView name = new TextView(this);
            name.setText(title);
            name.setTextSize(12);
            name.setTextColor(StatisticsDialog.TEXT2);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setPadding(0, (int) (4 * dp), 0, 0);
            item.addView(name, new android.widget.LinearLayout.LayoutParams(
                (int) (RECENT_W_DP * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
            /* days and time on it; an empty line keeps the row's tiles even */
            if (details != null) {
                String detail = details.get(i);
                TextView spent = new TextView(this);
                spent.setText(detail.isEmpty() ? " " : detail);
                spent.setTextSize(11);
                spent.setTextColor(StatisticsDialog.TEXT3);
                spent.setSingleLine(true);
                spent.setEllipsize(android.text.TextUtils.TruncateAt.END);
                item.addView(spent, new android.widget.LinearLayout.LayoutParams(
                    (int) (RECENT_W_DP * dp), android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
                if (!detail.isEmpty()) item.setContentDescription(item.getContentDescription() + ", " + detail);
            }

            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd((int) (6 * dp));
            row.addView(item, lp);
        }
    }

    /** False (with a toast) while SAI cannot start yet. `onStarting`, if
     *  any, runs when SAI is about to start, after the leftover timelapse
     *  frames are packed (that can take seconds). */
    boolean openDrawing(File drawing, Runnable onStarting) {
        if (container == null || saiDir == null) {
            Toast.makeText(this, R.string.saipen_recent_not_ready, Toast.LENGTH_SHORT).show();
            return false;
        }
        if (makingVideo) {
            Toast.makeText(this, R.string.saipen_wait_for_video, Toast.LENGTH_LONG).show();
            return false;
        }
        drawingToOpen = drawing;
        onSaiStarting = onStarting;
        launch();
        return true;
    }

    /** Frames left from an earlier SAI start are packed into their own
     *  folder first: the DLL numbers frames from 1 again and would write
     *  over them (2026-11-23). */
    private void launch() {
        if (container == null || saiDir == null || packingBeforeStart) return;
        if (makingVideo) {
            /* a tap that did nothing looked broken */
            Toast.makeText(this, R.string.saipen_wait_for_video, Toast.LENGTH_LONG).show();
            return;
        }
        /* a pen Winlator's pointer capture would take away from SAI (#17):
           one pen touch first, then the offer to untick it (PenGrab) */
        if (PenGrabDialog.beforeStart(this, prefs, DIALOG_THEME, this::launch)) return;
        File root = container.getRootDir();
        if (TimelapseVideo.countFrames(TimelapseVideo.framesDir(root)) == 0) {
            launchNow();
            return;
        }
        packingBeforeStart = true;
        btnStart.setEnabled(false);
        /* packing can take seconds: say that SAI is on its way */
        CharSequence startLabel = btnStart.getText();
        btnStart.setText(R.string.saipen_starting);
        worker.execute(() -> {
            try {
                TimelapseVideo.packLeftovers(root);
            }
            catch (Throwable e) {
                /* SAI starts all the same */
                Guard.caught("timelapse: packing the frames left from before", e);
            }
            runOnUiThread(() -> {
                packingBeforeStart = false;
                btnStart.setEnabled(true);
                btnStart.setText(startLabel);
                launchNow();
            });
        });
    }

    private void launchNow() {
        Runnable starting = onSaiStarting;
        onSaiStarting = null;
        if (starting != null) starting.run();
        if (container == null || saiDir == null) return;
        SaiLocator.Found f = SaiLocator.best(SaiLocator.scan(saiDir, 0));
        if (f == null) {
            prefs.edit().remove(PREF_SAI_DIR).apply();
            locate();
            return;
        }
        if (f.is32Bit()) {
            changeSai();
            return;
        }
        /* alongside: it goes through all of Downloads. Wine waits for it (SaiPenSetup) */
        Thread licence = new Thread(Guard.wrap("licence search", this::installLicence), "saipen-licence");
        SaiPenSetup.licence = licence;
        licence.start();
        /* E: is the device's own storage, as the README says. Winlator's
         * INTERNAL_STORAGE is a folder inside the app, empty: E: showed
         * nothing (the owner, 2026-11-23). D: (Downloads) proves the app
         * reads the device's storage by path. */
        File storage = android.os.Environment.getExternalStorageDirectory();
        File gallery = new File(new File(AppUtils.INTERNAL_STORAGE).getParentFile(), "gallery");
        try {
            SaiLocator.galleryLinks(gallery, storage);
        }
        catch (IOException | RuntimeException e) {
            Guard.caught("G: (the gallery) not set up", e);
        }
        List<String> removable = removableVolumes();
        Log.i(TAG, "drives: " + removable.size() + " SD card(s) or USB drive(s) as H: on " + removable);
        container.setDrives(SaiLocator.drives(saiDir.getPath(), AppUtils.DIRECTORY_DOWNLOADS, storage.getPath(),
            SaiPenSetup.drawingsFolder().getPath(), gallery.getPath(), removable));
        /* where SAI's drive letters lead, for time on drawings saved outside F: (CanvasTime) */
        prefs.edit().putString(CanvasTime.PREF_DRIVES, container.getDrives()).apply();
        container.setScreenSize(wineScreenSize());
        /* how big SAI's buttons and text are; SaiPenSetup puts it into Wine */
        int[] sizes = SaiSize.offered(f.exe());
        prefs.edit().putInt(SaiSize.PREF_START, saiSize(sizes)).apply();
        Log.i(TAG, "SAI's size: " + saiSizeNote(sizes));
        /* No Microsoft components: SAI draws with GDI and needs none of the
         * DirectX parts, Visual C++ runtimes or Windows Media decoder, and
         * the APK does not carry them (build.sh). Turning them off also puts
         * back Wine's own DLLs in a prefix that had them on. */
        container.setWinComponents(com.winlator.container.Container.FALLBACK_WINCOMPONENTS);
        boolean record = prefs.getBoolean(PREF_TIMELAPSE, FirstRun.TIMELAPSE);
        String env = EnvVarsEdit.set(container.getEnvVars(), "WT_TIMELAPSE", record ? "1" : null);
        /* room for frames before the DLL thins them: a quarter of the free space (TimelapseBudget) */
        long budgetMb = TimelapseBudget.megabytes(getFilesDir().getUsableSpace(),
                                                  timelapseRoomChoice());
        env = EnvVarsEdit.set(env, "WT_TIMELAPSE_BUDGET_MB", record ? String.valueOf(budgetMb) : null);
        /* the same room for the app's packed frames (TimelapseRecorder) */
        TimelapseRecorder.budgetBytes = budgetMb << 20;
        if (record) Log.i(TAG, "timelapse budget: " + budgetMb + " MB");
        env = EnvVarsEdit.set(env, "WT_TIMELAPSE_QUIET_MS",
                              record ? String.valueOf(prefs.getInt(PREF_TIMELAPSE_PAUSE, TIMELAPSE_PAUSES_MS[0])) : null);
        env = EnvVarsEdit.set(env, "WT_TIMELAPSE_MAX_WAIT_MS", record ? TIMELAPSE_MAX_WAIT_MS : null);
        /* a mouse's wheel goes to SAI as it is (MouseWheel): our DLL no longer
           turns every wheel into moving the canvas; two fingers move it
           with "S" lines instead (TwoFingerGesture.notchMove) */
        env = EnvVarsEdit.set(env, "WT_NO_SCROLL_PAN", "1");
        /* how many processors SAI sees (SaiProcessors): ALL leaves it out */
        int processors = saiProcessors();
        env = EnvVarsEdit.set(env, SaiProcessors.ENV, SaiProcessors.envValue(processors));
        Log.i(TAG, "processors SAI sees: " + (processors == SaiProcessors.ALL ? "all" : processors));
        /* speed tests only: `adb shell setprop debug.saipen.env "NAME=value ..."` (DebugEnv) */
        String[] debug = DebugEnv.apply(env, PenInput.systemProperty(DebugEnv.PROP),
                                        prefs.getString(DebugEnv.PREF_KEYS, ""));
        env = debug[0];
        prefs.edit().putString(DebugEnv.PREF_KEYS, debug[1]).apply();
        if (!debug[1].isEmpty()) Log.i(TAG, "speed test env: " + PenInput.systemProperty(DebugEnv.PROP).trim());
        container.setEnvVars(env);
        container.saveData();

        Intent intent = new Intent(this, XServerDisplayActivity.class);
        intent.putExtra("container_id", container.id);
        intent.putExtra("exec_path", f.exe().getPath());
        /* "The first start takes longer" only for a SAI not started here yet:
           a new install, another SAI, or its file changed (StartupCover) */
        StartupCover.saiIdentity = StartupCover.identity(f.exe());
        String windowsPath = drawingToOpen != null
            ? RecentDrawings.windowsPath(drawingToOpen, SaiPenSetup.drawingsFolder()) : null;
        /* XServerDisplayActivity puts it after SAI's name on Wine's command line (winlator.patch) */
        if (windowsPath != null) intent.putExtra("exec_args", RecentDrawings.commandLineArg(windowsPath));
        startActivity(intent);
        finish();
    }

    /* ---- SAI's licence certificate ---- */

    /** Where SAI Ver.2 reads its certificate, inside this app's Wine. */
    private File saiV2Dir() {
        return new File(container.getRootDir(),
            ".wine/drive_c/users/" + RootFS.USER + "/Documents/SYSTEMAX Software Development/SAIv2");
    }

    private List<File> licenceRoots() {
        List<File> roots = new ArrayList<>();
        if (saiDir != null) roots.add(saiDir);
        roots.add(new File(AppUtils.DIRECTORY_DOWNLOADS));
        return roots;
    }

    /** A newer sai*.slc in Downloads or SAI's folder goes where SAI reads it,
     *  but only once the person said yes to the licence search. */
    private void installLicence() {
        if (container == null || !prefs.getBoolean(PREF_LICENCE_SEARCH, false)) return;
        try {
            SaiLocator.autoInstallLicence(SaiLocator.newestLicence(licenceRoots(), 2, ownIdSince()), saiV2Dir());
        }
        catch (IOException ignored) {
            /* SAI then runs as before, without the licence */
        }
    }

    private void refreshLicence() {
        if (container == null) return;
        List<File> installed = SaiLocator.installedLicences(saiV2Dir());
        if (installed.isEmpty()) {
            tvLicence.setText(R.string.saipen_licence_none);
        }
        else {
            /* dots, as everywhere else: the number is never on the screen,
             * so it cannot end up in a screenshot (the owner, 2026-11-23;
             * the tap-to-show spoiler before it was not needed) */
            tvLicence.setText(getString(R.string.saipen_licence_ok,
                                        SaiLocator.maskedLicenceName(installed.get(0).getName())));
        }
        findViewById(R.id.SaiPenLicenceCard).setVisibility(View.VISIBLE);
        if (pages != null) pages.cardsChanged();
        tvLicence.setVisibility(View.VISIBLE);
        tvLicenceHint.setVisibility(installed.isEmpty() ? View.VISIBLE : View.GONE);
        btnLicenceTitle.setText(installed.isEmpty() ? R.string.saipen_add_licence : R.string.saipen_change_licence);
        findViewById(R.id.SaiPenBuyLicenceBox).setVisibility(installed.isEmpty() ? View.VISIBLE : View.GONE);
        btnLicence.setVisibility(View.VISIBLE);
        refreshBrushes();
    }

    /* ---- brushes and textures: SAI's settings folder on the device ---- */

    /** Counts what SAI has, after making sure its settings folder is the
     *  one in Documents (SaiPenSetup.linkSettings says why first). */
    private void refreshBrushes() {
        if (container == null) return;
        File root = container.getRootDir();
        /* the Brushes button at once, with the other eleven: the counts fill
           its page in a moment later (it used to pop in a second late) */
        findViewById(R.id.SaiPenBrushesCard).setVisibility(View.VISIBLE);
        if (pages != null) pages.cardsChanged();
        others.execute(() -> {
            File settings = SaiPenSetup.settingsFolder();
            boolean ready = SaiPenSetup.linkSettings(root) && BrushImport.hasSaiSettings(settings);
            int[] n = ready ? BrushImport.count(settings) : null;
            ui.post(() -> {
                /* the tiles once SAI has its folder; before, a line why there are none */
                tvBrushes.setText(R.string.saipen_brushes_unknown);
                tvBrushes.setVisibility(n == null ? View.VISIBLE : View.GONE);
                findViewById(R.id.SaiPenKinds).setVisibility(n == null ? View.GONE : View.VISIBLE);
                findViewById(R.id.SaiPenBrowseAll).setVisibility(n == null ? View.GONE : View.VISIBLE);
                if (n != null && isResumedForPreviews()) BrowseThumbs.get(this).start(settings, false);
                if (n != null) {
                    int[] perKind = {n[BrushImport.BRUSH_TEXTURES], n[BrushImport.PAPER_TEXTURES],
                                     n[3] + n[4] + n[5], n[BrushImport.SCATTER], n[BrushImport.FOLDERS.length]};
                    for (int k = 0; k < perKind.length; k++) {
                        ((TextView) findViewById(KIND_COUNTS[k])).setText(String.valueOf(perKind[k]));
                    }
                }
                findViewById(R.id.SaiPenBrushesCard).setVisibility(View.VISIBLE);
                if (pages != null) pages.cardsChanged();
                showNewestBrushes(n != null ? settings : null);
                brushesActions.setVisibility(View.VISIBLE);
                btnOpenBrushes.setVisibility(
                    folderIntent().resolveActivity(getPackageManager()) != null ? View.VISIBLE : View.GONE);
            });
        });
    }

    /** "342 brush textures, 474 paper textures, ...": the kinds there are
     *  some of, or all of them when `all`. */
    private String kinds(int brushTextures, int paperTextures, int brushShapes, int scatter, int tools, boolean all) {
        StringBuilder b = new StringBuilder();
        int[] counts = {brushTextures, paperTextures, brushShapes, scatter, tools};
        int[] names = {R.plurals.saipen_n_brush_textures, R.plurals.saipen_n_paper_textures,
                       R.plurals.saipen_n_brush_shapes, R.plurals.saipen_n_scatter, R.plurals.saipen_n_tools};
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] < 0 || (!all && counts[i] == 0)) continue;
            if (b.length() > 0) b.append(", ");
            b.append(getResources().getQuantityString(names[i], counts[i], counts[i]));
        }
        return b.toString();
    }

    private boolean isResumedForPreviews() {
        return !isFinishing() && getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED);
    }

    /** The brushes and textures browser, on one kind's page. */
    private void openInSai(int kind) {
        openBrowser(BrowseDialog.pageFor(kind));
    }

    private void openBrowser(int page) {
        BrowseDialog.show(this, SaiPenSetup.settingsFolder(), page, this::brushesInfo, this::pickBrushes,
            folderIntent().resolveActivity(getPackageManager()) != null ? this::openBrushesFolder : null,
            this::refreshBrushes);
    }

    /** SAI's settings folder in the device's file manager. */
    private Intent folderIntent() {
        return folderIntent(SaiPenSetup.SETTINGS_PATH);
    }

    /** Documents/`path` in the device's file manager, where one can open it. */
    private Intent folderIntent(String path) {
        Uri uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents",
            "primary:" + Environment.DIRECTORY_DOCUMENTS + "/" + path);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, DocumentsContract.Document.MIME_TYPE_DIR);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return intent;
    }

    private void openBrushesFolder() {
        try {
            startActivity(folderIntent());
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_brushes_where_toast, Toast.LENGTH_LONG).show();
        }
    }

    /** Documents/SAI Drawings in the device's file manager: share, copy or
     *  open the drawings from there. */
    private void openDrawingsFolder() {
        SaiPenSetup.drawingsFolder().mkdirs();
        SaiPenSetup.scanDrawings(this);
        try {
            startActivity(folderIntent(SaiPenSetup.DRAWINGS));
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_drawings_where_toast, Toast.LENGTH_LONG).show();
        }
    }

    /** Documents/SAI Drawings/Fonts: own fonts for SAI's Text tool (#20). */
    private static File fontsFolder() {
        return new File(SaiPenSetup.drawingsFolder(), SaiPenSetup.OWN_FONTS);
    }

    /** The Fonts page's line: how many own fonts SAI's Text tool gets. */
    private void showFontsCount() {
        TextView line = findViewById(R.id.SaiPenFontsCount);
        if (line == null) return;
        others.execute(() -> {
            int n = OwnFonts.count(fontsFolder());
            ui.post(() -> line.setText(n == 0 ? getString(R.string.saipen_fonts_none)
                : getResources().getQuantityString(R.plurals.saipen_n_own_fonts, n, n)));
        });
    }

    private void pickFonts() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        /* fonts come as font/ttf, application/x-font-ttf, octet-stream...: any file, checked inside */
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(intent, REQUEST_FONTS);
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_fonts_add_failed, Toast.LENGTH_LONG).show();
        }
    }

    /** Copies picked fonts (or zips of fonts) into the Fonts folder; CFF ones are named, not copied. */
    private void addFonts(List<Uri> uris) {
        List<String> names = new ArrayList<>();
        for (Uri u : uris) names.add(displayName(u));
        others.execute(() -> {
            OwnFonts.Added added = new OwnFonts.Added();
            boolean failed = false;
            for (int i = 0; i < uris.size(); i++) {
                try (InputStream in = open(uris.get(i))) {
                    OwnFonts.add(fontsFolder(), names.get(i), in, added);
                }
                catch (IOException | RuntimeException e) {
                    Guard.caught("own font", e);
                    failed = true;
                }
            }
            final boolean anyFailed = failed;
            ui.post(() -> {
                showFontsCount();
                StringBuilder msg = new StringBuilder();
                if (!added.added.isEmpty())
                    msg.append(getResources().getQuantityString(R.plurals.saipen_fonts_added, added.added.size(), added.added.size()));
                else if (added.notTrueType.isEmpty())
                    msg.append(getString(anyFailed ? R.string.saipen_fonts_add_failed : R.string.saipen_fonts_none_in_pick));
                if (!added.notTrueType.isEmpty()) {
                    if (msg.length() > 0) msg.append("\n\n");
                    msg.append(getString(R.string.saipen_fonts_not_truetype, android.text.TextUtils.join(", ", added.notTrueType)));
                }
                new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_add_fonts)
                    .setMessage(msg.toString()).setPositiveButton(android.R.string.ok, null).show();
            });
        });
    }

    private void pickModels() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(intent, REQUEST_MODELS);
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_3d_add_failed, Toast.LENGTH_LONG).show();
        }
    }

    /** Copies picked .glb models into F:\3D models (Pose3dPage.addModel). */
    private void addModels(List<Uri> uris) {
        List<String> names = new ArrayList<>();
        for (Uri u : uris) names.add(displayName(u));
        others.execute(() -> {
            int added = 0;
            List<String> refused = new ArrayList<>();
            for (int i = 0; i < uris.size(); i++) {
                boolean ok = false;
                try (InputStream in = open(uris.get(i))) {
                    ok = Pose3dPage.addModel(Pose3dView.ownFolder(), names.get(i), in);
                }
                catch (IOException | RuntimeException e) {
                    Guard.caught("own 3D model", e);
                }
                if (ok) added++;
                else refused.add(names.get(i));
            }
            final int n = added;
            ui.post(() -> {
                pose3dPage.modelsChanged();
                StringBuilder msg = new StringBuilder();
                if (n > 0) msg.append(getResources().getQuantityString(R.plurals.saipen_3d_models_added, n, n));
                if (!refused.isEmpty()) {
                    if (msg.length() > 0) msg.append("\n\n");
                    msg.append(getString(R.string.saipen_3d_models_refused, android.text.TextUtils.join(", ", refused)));
                }
                new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_3d_add_models)
                    .setMessage(msg.toString()).setPositiveButton(android.R.string.ok, null).show();
            });
        });
    }

    private void openModelsFolder() {
        Pose3dView.ownFolder().mkdirs();
        try {
            startActivity(folderIntent(SaiPenSetup.DRAWINGS + "/" + Pose3dView.OWN_MODELS));
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_drawings_where_toast, Toast.LENGTH_LONG).show();
        }
    }

    private void openFontsFolder() {
        fontsFolder().mkdirs();
        try {
            startActivity(folderIntent(SaiPenSetup.DRAWINGS + "/" + SaiPenSetup.OWN_FONTS));
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_drawings_where_toast, Toast.LENGTH_LONG).show();
        }
    }

    /** Documents/SAI Drawings/Timelapses in the device's file manager. */
    void openTimelapseFolder() {
        SaiPenSetup.timelapseFolder().mkdirs();
        try {
            startActivity(folderIntent(SaiPenSetup.DRAWINGS + "/" + SaiPenSetup.TIMELAPSES));
        }
        catch (RuntimeException e) {
            Toast.makeText(this, R.string.saipen_drawings_where_toast, Toast.LENGTH_LONG).show();
        }
    }

    /** (i) beside "SAI licence": SAI Pen is free, SAI is SYSTEMAX's. */
    private void licenceInfo() {
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_licence_info_title)
            .setMessage(R.string.saipen_licence_info_text)
            .setPositiveButton(android.R.string.ok, null).show();
    }

    /** (i): what SAI's settings folder is and what the two actions do. */
    private void rowInfo(int title, int text) {
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(title).setMessage(text)
            .setPositiveButton(android.R.string.ok, null).show();
    }

    private void brushesInfo() {
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_brushes_info_title)
            .setMessage(R.string.saipen_brushes_info_text)
            .setPositiveButton(android.R.string.ok, null).show();
    }

    /** "Bring my settings from a PC": how to make the zip, then look for it
     *  (only now, on the person's tap) or let them choose it. */
    private void askForPcSettings() {
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_pc_settings)
            .setMessage(R.string.saipen_pc_settings_steps)
            .setPositiveButton(R.string.saipen_pc_look, (d, w) -> lookForPcSettings())
            .setNeutralButton(R.string.saipen_pc_choose, (d, w) -> pickPcSettings())
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void pickPcSettings() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_PC_SETTINGS);
    }

    /**
     * Zips and folders with settings2.ssd in the device storage, as deep as
     * the search for SAI goes. The device's own settings (SAIv2, with its
     * backups) are left out: SAI already has those.
     */
    private void lookForPcSettings() {
        AlertDialog wait = waitDialog(getString(R.string.saipen_pc_searching));
        others.execute(() -> {
            File storage = Environment.getExternalStorageDirectory();
            File ownSaiV2 = SaiPenSetup.settingsFolder().getParentFile();
            List<PcSettings.Found> found = PcSettings.find(storage, 4, ownSaiV2);
            ui.post(() -> {
                wait.dismiss();
                if (found.isEmpty()) {
                    new AlertDialog.Builder(this, DIALOG_THEME).setMessage(R.string.saipen_pc_none)
                        .setPositiveButton(R.string.saipen_pc_choose, (d, w) -> pickPcSettings())
                        .setNegativeButton(android.R.string.cancel, null).show();
                }
                else if (found.size() == 1) readPcSettings(found.get(0));
                else pickPcSettingsFrom(found);
            });
        });
    }

    /** More than one: newest first, each with where it is and its date. */
    private void pickPcSettingsFrom(List<PcSettings.Found> found) {
        String storage = Environment.getExternalStorageDirectory().getPath() + "/";
        java.text.DateFormat date = android.text.format.DateFormat.getMediumDateFormat(this);
        String[] lines = new String[found.size()];
        for (int i = 0; i < lines.length; i++) {
            File f = found.get(i).file;
            String where = f.getPath().startsWith(storage) ? f.getPath().substring(storage.length()) : f.getPath();
            lines[i] = where + "\n" + date.format(new java.util.Date(found.get(i).modified));
        }
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_pc_which)
            .setItems(lines, (d, which) -> readPcSettings(found.get(which)))
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void readPcSettings(PcSettings.Found f) {
        readBrushes(f.zip ? BrushImport.zip(() -> new java.io.FileInputStream(f.file))
                          : BrushImport.folder(f.file), true);
    }

    /** Pictures, or a zip of a pack or of a PC's settings folder. */
    private void pickBrushes() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_BRUSHES);
    }

    /** What was picked, read file by file: zips opened, a picture as it is. */
    private BrushImport.Source pickedFiles(List<Uri> uris) {
        List<String> names = new ArrayList<>();
        for (Uri u : uris) names.add(displayName(u));
        return visitor -> {
            for (int i = 0; i < uris.size(); i++) {
                Uri uri = uris.get(i);
                if (names.get(i).toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
                    BrushImport.zip(() -> open(uri)).visit(visitor);
                }
                else {
                    try (InputStream in = open(uri)) {
                        visitor.file(names.get(i), in);
                    }
                }
            }
        };
    }

    private InputStream open(Uri uri) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("cannot open " + uri);
        return in;
    }

    /** pcSettings: from "Bring my settings from a PC", where only a whole
     *  settings folder will do; otherwise a pack or a settings folder. */
    private void readBrushes(BrushImport.Source picked, boolean pcSettings) {
        if (container == null) return;
        File root = container.getRootDir();
        AlertDialog wait = waitDialog(getString(R.string.saipen_brushes_reading));
        others.execute(() -> {
            File settings = SaiPenSetup.settingsFolder();
            boolean linked = SaiPenSetup.linkSettings(root);
            BrushImport.Source source = null;
            BrushImport.Plan plan = null;
            String error = null;
            try {
                source = picked;
                plan = BrushImport.scan(source);
            }
            catch (IOException | RuntimeException e) {
                Guard.caught("reading brushes", e);
                error = String.valueOf(e.getMessage());
            }
            final BrushImport.Source src = source;
            final BrushImport.Plan p = plan;
            final String err = error;
            ui.post(() -> {
                wait.dismiss();
                if (err != null) message(getString(R.string.saipen_brushes_failed, err));
                else if (!linked) message(getString(R.string.saipen_brushes_no_folder));
                else if (pcSettings && !p.isWholeSettings()) message(getString(R.string.saipen_pc_not_settings));
                else if (p.isEmpty()) message(getString(R.string.saipen_brushes_nothing));
                else if (p.isWholeSettings()) askToReplace(src, p, settings);
                else if (!BrushImport.hasSaiSettings(settings)) message(getString(R.string.saipen_brushes_start_first));
                else if (p.sorted() > 0) askToAdd(src, p, settings);
                else askWhatTheyAre(src, p, settings);
            });
        });
    }

    private void askToAdd(BrushImport.Source src, BrushImport.Plan p, File settings) {
        String text = getString(R.string.saipen_brushes_add_q, kinds(p.pictures[BrushImport.BRUSH_TEXTURES],
            p.pictures[BrushImport.PAPER_TEXTURES], p.brushShapes(), p.pictures[BrushImport.SCATTER], -1, false));
        if (p.unsorted > 0) text += "\n\n" + getString(R.string.saipen_brushes_left_out, p.unsorted);
        new AlertDialog.Builder(this, DIALOG_THEME).setMessage(text)
            .setPositiveButton(R.string.saipen_brushes_add, (d, w) -> addBrushes(src, settings, -1, p.files))
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    /** Pictures with no folder that says what they are: the person says. */
    private void askWhatTheyAre(BrushImport.Source src, BrushImport.Plan p, File settings) {
        final int[] folders = {BrushImport.BRUSH_TEXTURES, BrushImport.PAPER_TEXTURES,
                               BrushImport.BLOTMAP, BrushImport.SCATTER};
        String[] names = {getString(R.string.saipen_kind_brush_textures), getString(R.string.saipen_kind_paper_textures),
                          getString(R.string.saipen_kind_brush_shapes), getString(R.string.saipen_kind_scatter)};
        String title = p.unsorted == 1 ? getString(R.string.saipen_brushes_what_one)
                                       : getString(R.string.saipen_brushes_what, p.unsorted);
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(title)
            .setItems(names, (d, which) -> addBrushes(src, settings, folders[which], p.unsortedFiles))
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void askToReplace(BrushImport.Source src, BrushImport.Plan p, File settings) {
        String backup = "settings-before-"
            + new java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.ROOT).format(new java.util.Date());
        new AlertDialog.Builder(this, DIALOG_THEME).setMessage(getString(R.string.saipen_brushes_replace_q, backup))
            .setPositiveButton(R.string.saipen_brushes_replace, (d, w) -> {
                AlertDialog wait = waitDialog(getString(R.string.saipen_brushes_adding, 0, p.files));
                others.execute(() -> {
                    String text;
                    boolean replaced = false;
                    try {
                        BrushImport.Result r = BrushImport.replace(src, p.settingsRoot, settings, backup, p.files,
                                                                   progressTo(wait));
                        text = getString(R.string.saipen_brushes_replaced, r.files,
                                         r.backup != null ? r.backup.getName() : "-");
                        Log.i(TAG, "settings brought in: " + r.files + " files; hidden pictures: " + r.hidden
                            + " hidden here too, " + r.hiddenFailed + " failed");
                        replaced = true;
                    }
                    catch (IOException | RuntimeException e) {
                        Guard.caught("replacing SAI's settings", e);
                        text = getString(R.string.saipen_brushes_failed, String.valueOf(e.getMessage()));
                    }
                    if (replaced) finished(wait, text + "\n\n" + getString(R.string.saipen_brushes_check_wintab), R.drawable.saipen_wintab_api);
                    else finished(wait, text);
                });
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void addBrushes(BrushImport.Source src, File settings, int forced, int total) {
        AlertDialog wait = waitDialog(getString(R.string.saipen_brushes_adding, 0, total));
        others.execute(() -> {
            String text;
            try {
                BrushImport.Result r = BrushImport.add(src, settings, forced, total, progressTo(wait));
                /* for the recaps: when brushes came, SAI's folders do not say */
                BrushAdds.append(new File(getFilesDir(), BrushAdds.FILE), java.time.LocalDate.now(), BrushAdds.fromFolders(r.added));
                text = r.addedPictures() == 0 ? getString(R.string.saipen_brushes_added_none)
                    : getString(R.string.saipen_brushes_added, kinds(r.added[BrushImport.BRUSH_TEXTURES],
                        r.added[BrushImport.PAPER_TEXTURES], r.addedBrushShapes(), r.added[BrushImport.SCATTER], -1, false));
                if (r.kept > 0) text += "\n\n" + getString(R.string.saipen_brushes_kept, r.kept);
            }
            catch (IOException | RuntimeException e) {
                Guard.caught("adding brushes", e);
                text = getString(R.string.saipen_brushes_failed, String.valueOf(e.getMessage()));
            }
            finished(wait, text);
        });
    }

    /* ---- "Save all my settings as a zip": the other way round ---- */

    /** Where the zip goes: the system's save dialog, as for the statistics. */
    private void exportSettings() {
        if (!BrushImport.hasSaiSettings(SaiPenSetup.settingsFolder())) {
            message(getString(R.string.saipen_export_nothing));
            changeTo = null;
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, SettingsExport.fileName(new java.util.Date()));
        startActivityForResult(intent, REQUEST_SETTINGS_EXPORT);
    }

    /** The settings folder only read; a zip left half-written is deleted. */
    private void writeSettingsZip(Uri uri) {
        File settings = SaiPenSetup.settingsFolder();
        AlertDialog wait = waitDialog(getString(R.string.saipen_export_saving, 0, 0));
        others.execute(() -> {
            String text;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("could not open file");
                SettingsExport.Result r = SettingsExport.write(settings, out,
                    progressTo(wait, R.string.saipen_export_saving));
                Log.i(TAG, "settings saved as a zip: " + r.files + " files, " + (r.bytes >> 20) + " MB");
                text = getString(R.string.saipen_export_done, r.files);
                long now = System.currentTimeMillis();
                prefs.edit().putLong(PREF_BACKUP_SAVED, now).putLong(PREF_BACKUP_SINCE, now).apply();
                ui.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (changeTo != null) useSai(changeTo);
                    else showHint();
                    changeTo = null;
                });
            }
            catch (IOException | RuntimeException e) {
                Guard.caught("saving the settings as a zip", e);
                try { DocumentsContract.deleteDocument(getContentResolver(), uri); }
                catch (Exception ignored) { /* the provider may not delete: the half zip stays */ }
                text = getString(R.string.saipen_export_failed, String.valueOf(e.getMessage()));
                ui.post(() -> changeTo = null);
            }
            finished(wait, text);
        });
    }

    /** "Adding to SAI: 512 of 2195", a few times a second at most. */
    private BrushImport.Progress progressTo(AlertDialog wait) {
        return progressTo(wait, R.string.saipen_brushes_adding);
    }

    /** `textId`: a "%1$d of %2$d" text. */
    private BrushImport.Progress progressTo(AlertDialog wait, int textId) {
        final long[] last = {0};
        return (done, total) -> {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - last[0] < 200 && done < total) return;
            last[0] = now;
            String text = getString(textId, done, Math.max(done, total));
            ui.post(() -> wait.setMessage(text));
        };
    }

    private void finished(AlertDialog wait, String text) {
        finished(wait, text, 0);
    }

    /** `picture`: shown under the text, 0 for none. */
    private void finished(AlertDialog wait, String text, int picture) {
        ui.post(() -> {
            wait.dismiss();
            if (picture == 0) message(text);
            else messageWithPicture(null, text, picture);
            refreshBrushes();
        });
    }

    /** The "please wait" shown last: it has no button, so an error in its job closes it. */
    private AlertDialog waiting;

    private AlertDialog waitDialog(String text) {
        AlertDialog d = new AlertDialog.Builder(this, DIALOG_THEME).setMessage(text).setCancelable(false).create();
        d.show();
        waiting = d;
        return d;
    }

    /** A job on `others` ended with an error (already noted). On its thread. */
    private void jobFailed() {
        ui.post(() -> {
            if (isDestroyed()) return;
            if (waiting != null && waiting.isShowing()) waiting.dismiss();
            waiting = null;
            if (progress != null && progress.getVisibility() == View.VISIBLE && container != null)
                idle(getString(R.string.saipen_caught));
            SessionGuard.tell(this);
        });
    }

    /** A timelapse job ended with an error (already noted). On its thread. */
    private void videoJobFailed() {
        ui.post(() -> {
            makingVideo = false;
            if (isDestroyed()) return;
            showVideoButton();
            SessionGuard.tell(this);
        });
    }

    private void message(String text) {
        new AlertDialog.Builder(this, DIALOG_THEME).setMessage(text)
            .setPositiveButton(android.R.string.ok, null).show();
    }

    /** Text and picture scroll together: on a phone held sideways both do not fit. */
    private void messageWithPicture(String title, String text, int picture) {
        AlertDialog.Builder b = new AlertDialog.Builder(this, DIALOG_THEME);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout body = new LinearLayout(b.getContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(pad, pad, pad, 0);
        TextView words = new TextView(b.getContext());
        words.setTextAppearance(android.R.style.TextAppearance_Material_Subhead);
        words.setText(text);
        body.addView(words);
        android.widget.ImageView image = new android.widget.ImageView(b.getContext());
        image.setImageResource(picture);
        image.setAdjustViewBounds(true);
        image.setPadding(0, pad / 2, 0, 0);
        body.addView(image, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        android.widget.ScrollView scroll = new android.widget.ScrollView(b.getContext());
        scroll.addView(body);
        b.setTitle(title).setView(scroll).setPositiveButton(android.R.string.ok, null).show();
    }

    /** For a certificate kept anywhere else: the system's file picker. */
    private void pickLicence() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_LICENCE);
    }

    private void addLicence(Uri uri) {
        if (container == null) return;
        String name = displayName(uri);
        File saiV2 = saiV2Dir();
        others.execute(() -> {
            boolean ok;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new IOException("cannot open " + uri);
                SaiLocator.installLicence(readAtMost(in, SaiLocator.MAX_LICENCE_BYTES + 1), name, saiV2);
                ok = true;
            }
            catch (IOException e) {
                ok = false;
            }
            boolean added = ok;
            ui.post(() -> {
                refreshLicence();
                Toast.makeText(this, added ? R.string.saipen_licence_added : R.string.saipen_licence_bad,
                               Toast.LENGTH_LONG).show();
                if (added) prefs.edit().putBoolean(PREF_LICENCE_ASKED, true).apply();
            });
        });
    }

    private String displayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
        }
        catch (RuntimeException ignored) {
            /* some providers refuse the query: fall back to the uri */
        }
        String last = uri.getLastPathSegment();
        return last != null ? last : "";
    }

    /** Reads up to `limit` bytes: a bigger file then fails the size check. */
    private static byte[] readAtMost(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while (out.size() < limit && (n = in.read(buf, 0, Math.min(buf.length, limit - out.size()))) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /* ---- screen states ---- */

    private void busy(int textId) {
        tvStatus.setText(textId);
        progress.setVisibility(View.VISIBLE);
        btnStart.setVisibility(View.GONE);
        findViewById(R.id.SaiPenAutostart).setVisibility(View.GONE);
        findViewById(R.id.SaiPenTurnBox).setVisibility(View.GONE);
        findViewById(R.id.SaiPenSizeBox).setVisibility(View.GONE);
        btnUnzip.setVisibility(View.GONE);
        btnSite.setVisibility(View.GONE);
        btnSearch.setEnabled(false);
        btnChoose.setEnabled(false);
        findViewById(R.id.SaiPenHint).setVisibility(View.GONE);
    }

    private void idle(String text) {
        tvStatus.setText(text);
        progress.setVisibility(View.GONE);
        btnSearch.setEnabled(true);
        btnChoose.setEnabled(true);
    }

    /** NOTICE from the APK: GPL 3, the attribution terms and what the app
     *  is built on (section 7(b) asks for it wherever credits are shown). */
    private void showNotice() {
        String text = FileUtils.readString(this, "saipen/NOTICE");
        if (text == null || text.isEmpty()) text = getString(R.string.saipen_credits_plain);
        /* and every part inside the APK, with its licence and source */
        String parts = FileUtils.readString(this, "saipen/THIRD_PARTY.md");
        if (parts != null && !parts.isEmpty()) text += "\n\n" + parts;
        TextView tv = new TextView(this);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad, pad, pad);
        tv.setTextIsSelectable(true);
        /* the dialog is light whatever the app's theme: without this the
         * text took the dark screen's white and could not be seen */
        tv.setTextColor(0xFF1D1F23);
        tv.setText(text);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tv);
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_about).setView(scroll)
            .setPositiveButton(android.R.string.ok, null).show();
    }

    /** LICENSES.txt from the APK: the licence text and copyright notice of
     *  every part inside it (tools/collect-licenses.py makes it). A WebView,
     *  as it is half a megabyte: too much for a TextView to lay out at once. */
    private void showLicences() {
        android.webkit.WebView web = new android.webkit.WebView(this);
        web.getSettings().setJavaScriptEnabled(false);
        web.getSettings().setAllowFileAccess(true);
        web.loadUrl("file:///android_asset/saipen/LICENSES.txt");
        new AlertDialog.Builder(this, DIALOG_THEME).setTitle(R.string.saipen_licences).setView(web)
            .setPositiveButton(android.R.string.ok, null).show();
    }
}

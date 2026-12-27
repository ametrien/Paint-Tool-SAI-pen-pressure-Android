package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.util.Log;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.XServerDisplayActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * A reference picture floating over SAI, like the pen pressure panel
 * (PenPanel): one picture at a time, easy to swap.
 *
 * A picture comes in by
 *   Paste (or Ctrl+V while the window is the last thing touched: else
 *   Ctrl+V stays SAI's own paste), from the Android clipboard, after "Copy"
 *   in the Gallery or a browser;
 *   a drop anywhere over SAI, dragged from another app in split screen or
 *   from the taskbar;
 *   + (or Open..., or a tap on the empty window), Android's own picker, with
 *   the Downloads, the Gallery and every folder, several at once;
 *   Share in another app (AddReferenceActivity).
 * It is copied into SAI Pen's own folder (RefPictures, RefStore) and comes
 * back next time; the last few are under Recent, one tap to go back to one, a
 * long press to remove one.
 *
 * Or the window shows the tablet's Downloads instead of the references (the
 * owner, 2026-12-26): the newest first, a new one at once when the artist
 * comes back from the browser. Those are only looked at, never deleted; Add
 * copies the one shown to the references.
 *
 * The pipette (or a finger held still on the picture) takes a colour from
 * the picture and gives it to SAI (SaiColor).
 *
 * Its look (RefLook): blur, black and white, values (2 to 5 flat greys),
 * flip, worked out again only when a control changes, on a thread of its
 * own, on a copy at most WORK_MAX across. Zoom and move inside with the
 * fingers, double tap to fit; ◢ in the corner makes the window bigger or
 * smaller; the bar drags it. Nothing runs while SAI is drawn on.
 *
 * See-through: the picture and the window round it, down to a fifth, so
 * the canvas shows through; the bar and the tools stay readable.
 *
 * Opened by its own "Ref" button floating over SAI (on at first, an eye in
 * the keys' settings), by its key among the floating keys
 * (Shortcut.reference) or by a gesture set to it (Gestures.Type.REFERENCE). Main thread only, but for
 * the reading and the look.
 */
public final class ReferencePanel {
    private static final String TAG = "SaiPen";
    /* not "saipen_pen_…" or "saipen_keys_…": no Cancel over SAI resets them */
    private static final String PREF_X = "saipen_ref_x", PREF_Y = "saipen_ref_y";
    private static final String PREF_W = "saipen_ref_w", PREF_H = "saipen_ref_h";
    /** the 3D body's own height: a tall 3D window left the picture's tools no
     *  room when the picture came back (owner, 2026-12-17) */
    private static final String PREF_H_3D = "saipen_ref_h_3d";
    private static final String PREF_BLUR = "saipen_ref_blur", PREF_GREY = "saipen_ref_grey";
    private static final String PREF_VALUES = "saipen_ref_values", PREF_FLIP = "saipen_ref_flip";
    private static final String PREF_TOOLS = "saipen_ref_tools";
    /* the name of the picture shown last, opened again next time */
    private static final String PREF_SHOWN = "saipen_ref_shown";
    /** Downloads shown instead of the references; the one of them shown
     *  last, and the newest there was then (RefStore.shownOrNew). */
    private static final String PREF_DOWNLOADS = "saipen_ref_downloads";
    private static final String PREF_DL_SHOWN = "saipen_ref_dl_shown", PREF_DL_NEWEST = "saipen_ref_dl_newest";
    /** A picture was shared to Pen while SAI was not running: the window
     *  opens with it when SAI is up (AddReferenceActivity). */
    private static final String PREF_OPEN_NEXT = "saipen_ref_open_next";
    /** How often the pipette was explained: a few times is enough. */
    private static final String PREF_PIPETTE_TOLD = "saipen_ref_pipette_told";
    private static final int PIPETTE_TELL = 3;
    /* the window shows the 3D body instead of a picture */
    private static final String PREF_3D = "saipen_ref_3d";
    /* the 3D body's pose, view and light, kept by its page (PenBridge) */
    /** The 3D body's last state: shared with the start screen's 3D page. */
    static final String PREF_3D_STATE = "saipen_ref_3d_state";
    /* the Folder strip shows at most this many small pictures, newest first */
    private static final int STRIP_MAX = 40;
    private static final String PREF_BALANCE = "saipen_ref_balance", PREF_ALPHA = "saipen_ref_alpha";
    /** The Ref button of its own, floating apart from the keys. */
    public static final String PREF_OWN = "saipen_ref_own";
    public static final boolean OWN_BY_DEFAULT = true;
    private static final String PREF_OWN_X = "saipen_ref_own_x", PREF_OWN_Y = "saipen_ref_own_y";
    /* where the Ref button is the first time: the left edge, a little down */
    private static final float DEFAULT_OWN_X = 0f, DEFAULT_OWN_Y = 0.55f;
    /** See-through, in per cent of solid: ALPHA_MIN to 100. */
    static final int ALPHA_MIN = 20;
    private static final float DEFAULT_X = 0.02f, DEFAULT_Y = 0.12f;
    private static final int DEFAULT_W_DP = 360, DEFAULT_H_DP = 280, MIN_W_DP = 200, MIN_H_DP = 120;
    /** the picture's tools get at least this much when the picture comes back */
    private static final int TOOLS_MIN_DP = 180;
    /** The longest side a picture is kept at, and its look worked out at. */
    static final int KEEP_MAX = 2048, WORK_MAX = 1280;
    /** The file picker's answer (XServerDisplayActivity.onActivityResult). */
    public static final int REQUEST_PICK = 0x5A1F;

    private static final int TEXT = Color.rgb(0xF5, 0xF4, 0xFD);
    private static final int TEXT_DIM = Color.argb(0x99, 0xF5, 0xF4, 0xFD);
    private static final int CHIP_FILL = Color.argb(0x24, 0xFF, 0xFF, 0xFF);
    private static final int BACK = Color.argb(0xF2, 32, 33, 36);

    private static Activity activity;
    private static FrameLayout root;
    private static LinearLayout panel;
    private static RefImageView image;
    private static View tools;
    /* the tools scroll in what is left of the screen under the bar and the
     * picture: on a phone they were cut off at the bottom (owner, 2026-12-17) */
    private static ScrollView toolsScroll;
    private static View barView, seeRowView;
    /* ◢ in the picture's corner, or at the window's own corner under the
     * tools (picture with tools open): only one shows */
    private static View gripPicture, gripWindow;
    private static View deleteChip;
    private static LinearLayout recentRow;
    private static View recentScroll;
    private static Runnable paintControls;
    private static boolean hiddenForClosing;
    private static TextView ownButton;
    private static View well;
    private static int alphaPercent = 100;
    /* what the Off/on switch in the Blur and Values headings goes back to */
    private static int lastValues = 3, lastBlur = 6;
    /* the last touch was on the window: Ctrl+V pastes here */
    private static boolean chosen;
    private static boolean ctrlVTaken;
    /** The references, and the tablet's Downloads, only looked at. */
    private static RefStore store, downloads;
    private static boolean fromDownloads;
    /* the picture shown now, in F:\References; and the arrows round it */
    private static File shownFile;
    private static TextView prevArrow, nextArrow, counter;
    /** Add: the picture shown from Downloads copied to the references. */
    private static TextView addThis;
    /** The pipette's button (pictures only, not the 3D body), and all the
     *  buttons on the bar, to fit them into a narrow window. */
    private static TextView pipetteButton;
    private static final java.util.ArrayList<View> barButtons = new java.util.ArrayList<>();
    private static boolean pipette;
    /** The references folder is empty: a tap on the window adds a picture. */
    private static boolean nothingYet;
    /* 3D: a posable body in place of the picture (Pose3dView), made when asked for */
    private static boolean mode3d;
    private static WebView body3d;
    private static TextView titleView, flipTopView, toolsButtonView, button3d;
    /* the picture's height as set, and what the 3D part's panel adds under the body */
    private static LinearLayout.LayoutParams frameLp;
    private static int frameExtra;
    private static boolean flipped3d;
    private static RefLook look = RefLook.PLAIN;
    /* the picture as kept, and as shown with its look */
    private static Bitmap source;
    /* newer reads and looks win: an older one that ends later is dropped */
    private static int loadGen, lookGen;
    private static final ExecutorService worker = Guard.worker("SaiPenReference", 1, Thread.MIN_PRIORITY, null);
    /** Copies pictures in: the arrows and the look go on meanwhile. */
    private static final ExecutorService adder = Guard.worker("SaiPenAddReference", 1, Thread.MIN_PRIORITY, null);
    private static final Handler ui = new Handler(Looper.getMainLooper());

    private ReferencePanel() {}

    /** Once per SAI session, when SAI is up (StartupCover). Shows nothing yet. */
    public static void attach(Activity a, FrameLayout r) {
        if (panel != null && panel.getParent() instanceof ViewGroup) ((ViewGroup) panel.getParent()).removeView(panel);
        activity = a;
        root = r;
        panel = null;
        image = null;
        tools = null;
        recentRow = null;
        paintControls = null;
        hiddenForClosing = false;
        chosen = false;
        store = new RefStore(new File(SaiPenSetup.drawingsFolder(), RecentDrawings.REFERENCES));
        downloads = RefStore.downloads(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
        shownFile = null;
        prevArrow = nextArrow = counter = addThis = pipetteButton = null;
        barButtons.clear();
        pipette = nothingYet = false;
        drop3d();
        titleView = flipTopView = toolsButtonView = button3d = null;
        frameLp = null;
        toolsScroll = null;
        barView = gripPicture = gripWindow = deleteChip = null;
        frameExtra = 0;
        /* the first test builds kept pictures inside the app: they go to the folder */
        final RefStore st0 = store;
        final File old = new File(a.getFilesDir(), "reference");
        if (old.isDirectory()) worker.execute(() -> st0.takeOld(old));
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        look = new RefLook(prefs.getInt(PREF_BLUR, 0), prefs.getBoolean(PREF_GREY, false),
            prefs.getInt(PREF_VALUES, 0), prefs.getInt(PREF_BALANCE, 0), prefs.getBoolean(PREF_FLIP, false));
        fromDownloads = prefs.getBoolean(PREF_DOWNLOADS, false);
        alphaPercent = Math.max(ALPHA_MIN, Math.min(100, prefs.getInt(PREF_ALPHA, 100)));
        if (look.values > 0) lastValues = look.values;
        if (look.blur > 0) lastBlur = look.blur;
        if (ownButton != null && ownButton.getParent() instanceof ViewGroup) ((ViewGroup) ownButton.getParent()).removeView(ownButton);
        ownButton = null;
        well = null;
        ownButtonChanged();
        /* a picture dropped anywhere over SAI opens here */
        r.setOnDragListener(ReferencePanel::onDrag);
        r.getViewTreeObserver().addOnWindowFocusChangeListener(has -> {
            if (has && a == activity) Guard.run("the reference window, back from another app", ReferencePanel::cameBack);
        });
        if (prefs.getBoolean(PREF_OPEN_NEXT, false)) {
            prefs.edit().remove(PREF_OPEN_NEXT).apply();
            show();
        }
    }

    /** Whether SAI is up with this window ready: a picture shared to Pen can
     *  be shown at once. */
    static boolean isReady() {
        return activity != null && root != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    /** A picture another app shared, already in F:\\References: shown now,
     *  or as soon as SAI is up. Main thread. */
    static void showShared(Context c, File f) {
        SharedPreferences.Editor e = PreferenceManager.getDefaultSharedPreferences(c).edit();
        if (!isReady()) {
            e.putString(PREF_SHOWN, f.getName()).putBoolean(PREF_DOWNLOADS, false).putBoolean(PREF_3D, false)
                .putBoolean(PREF_OPEN_NEXT, true).apply();
            return;
        }
        showAdded(f);
    }

    /** Where the pictures shown come from. */
    private static RefStore from() {
        return fromDownloads ? downloads : store;
    }

    /** The window shows the references, or the tablet's Downloads. */
    private static void setDownloads(boolean on) {
        fromDownloads = on;
        if (on && downloads != null) downloads.lookAgain();
        if (activity != null) PreferenceManager.getDefaultSharedPreferences(activity).edit().putBoolean(PREF_DOWNLOADS, on).apply();
        if (paintControls != null) paintControls.run();
    }

    /** Back in SAI, from the browser for example: with Downloads shown, a
     *  picture that came since is shown at once. */
    private static void cameBack() {
        final RefStore st = downloads;
        if (!fromDownloads || mode3d || st == null || !isShown()) return;
        final String then = PreferenceManager.getDefaultSharedPreferences(activity).getString(PREF_DL_NEWEST, null);
        worker.execute(() -> {
            st.lookAgain();
            final File newest = st.newest();
            ui.post(() -> {
                if (!fromDownloads || st != downloads) return;
                if (newest != null && !st.key(newest).equals(then)) showFile(newest);
                else showPlace();
            });
        });
    }

    public static boolean isShown() {
        return panel != null && panel.getVisibility() == View.VISIBLE;
    }

    public static void toggle() {
        if (isShown()) hide();
        else show();
    }

    public static void show() {
        if (activity == null || root == null || activity.isFinishing()) return;
        if (panel == null) build();
        panel.setVisibility(View.VISIBLE);
        paintOwn();
        panel.post(() -> keepInside(panel));
        if (mode3d) { if (body3d != null) body3d.onResume(); }
        else if (source == null) loadCurrent();
    }

    public static void hide() {
        if (panel != null) panel.setVisibility(View.GONE);
        /* the 3D body keeps its pose, but draws nothing while away */
        if (body3d != null) body3d.onPause();
        paintOwn();
        setChosen(false);
        /* the big picture is let go while the window is away */
        loadGen++;
        lookGen++;
        setSource(null, false);
        setPipette(false);
    }

    /** SAI is closing (SaiSession's closing cover): the window goes at once. */
    /* hidden with the on-screen keys (their three-finger hold or other
     * gesture): the Ref button follows the same rule (owner, 2026-12-17) */
    private static boolean ownHidden;

    /** The keys were hidden or shown by their gesture: the Ref button too. */
    public static void setOwnHidden(boolean hidden) {
        ownHidden = hidden;
        if (ownButton != null) ownButton.setVisibility(hidden ? View.GONE : View.VISIBLE);
    }

    public static void hideForClosing() {
        hiddenForClosing = isShown();
        if (hiddenForClosing && panel != null) panel.setVisibility(View.GONE);
        if (ownButton != null) ownButton.setVisibility(View.GONE);
    }

    /** SAI did not close after all: the window back if it was up. */
    public static void showAfterClosing() {
        if (ownButton != null && !ownHidden) ownButton.setVisibility(View.VISIBLE);
        if (!hiddenForClosing) return;
        hiddenForClosing = false;
        show();
    }

    // --- Ctrl+V, touches, drops, the file picker -------------------------

    /** Every touch on SAI Pen's screen (XServerDisplayActivity): whether the
     *  window is the last thing touched, for Ctrl+V. */
    public static void onAnyTouch(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return;
        if (!isShown()) { chosen = false; return; }
        int[] at = new int[2];
        panel.getLocationOnScreen(at);
        float x = e.getRawX(), y = e.getRawY();
        setChosen(x >= at[0] && y >= at[1] && x < at[0] + panel.getWidth() && y < at[1] + panel.getHeight());
    }

    /** Ctrl+V with the window chosen and a picture on the clipboard: pasted
     *  here, and SAI never sees the V. Anything else: false, on to SAI. */
    public static boolean onKey(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_V) return false;
        if (e.getAction() == KeyEvent.ACTION_UP && ctrlVTaken) {
            ctrlVTaken = false;
            return true;
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN || !e.isCtrlPressed() || !chosen || !isShown()) return false;
        if (e.getRepeatCount() > 0) return ctrlVTaken;
        Uri uri = clipboardPicture();
        if (uri == null) return false;
        ctrlVTaken = true;
        load(uri);
        return true;
    }

    /** The file picker's answer; true if it was this window's. */
    public static boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK) return false;
        if (resultCode == Activity.RESULT_OK && data != null) addAll(RefPictures.uris(data.getClipData(), data.getData()));
        return true;
    }

    private static boolean onDrag(View v, DragEvent e) {
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED: {
                ClipDescription d = e.getClipDescription();
                return d != null && (d.hasMimeType("image/*") || d.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST));
            }
            case DragEvent.ACTION_DROP: {
                List<Uri> uris = RefPictures.uris(e.getClipData(), null);
                if (uris.isEmpty() || activity == null) return false;
                /* another app's pictures: read them while this drop lasts */
                activity.requestDragAndDropPermissions(e);
                addAll(uris);
                return true;
            }
            default:
                return true;
        }
    }

    private static Uri clipboardPicture() {
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return null;
        ClipData clip = cm.getPrimaryClip();
        for (int i = 0; clip != null && i < clip.getItemCount(); i++) {
            Uri u = clip.getItemAt(i).getUri();
            if (u != null) return u;
        }
        return null;
    }

    private static void paste() {
        Uri uri = clipboardPicture();
        if (uri == null) Toast.makeText(activity, R.string.saipen_ref_no_picture, Toast.LENGTH_LONG).show();
        else load(uri);
    }

    private static void openFile() {
        try {
            activity.startActivityForResult(RefPictures.picker(), REQUEST_PICK);
        } catch (RuntimeException ex) {
            Guard.caught("reference: no file picker", ex);
            Toast.makeText(activity, R.string.saipen_ref_cant_read, Toast.LENGTH_LONG).show();
        }
    }

    // --- reading and keeping ---------------------------------------------

    /** Pictures chosen or dropped: each copied into F:\\References under its
     *  own name, the first one shown. The originals are only read. */
    private static void addAll(List<Uri> uris) {
        final Activity a = activity;
        final RefStore st = store;
        if (a == null || st == null || uris.isEmpty()) return;
        final int gen = ++loadGen, n = uris.size();
        if (!isShown()) {
            show();
            loadGen = gen;
        }
        if (image != null) image.setHint(a.getString(R.string.saipen_ref_loading));
        adder.execute(() -> {
            final long now = System.currentTimeMillis();
            File first = null;
            int bad = 0;
            for (int i = 0; i < n; i++) {
                final int k = i + 1;
                if (n > 1) ui.post(() -> showAdding(k, n));
                try {
                    File f = RefPictures.add(a, st.dir(), uris.get(i), RefAdd.at(now, i));
                    if (first == null) first = f;
                } catch (Exception | OutOfMemoryError ex) {
                    Guard.caught("reference: could not add a picture", ex);
                    bad++;
                }
            }
            final File show = first;
            final int failed = bad;
            ui.post(() -> {
                if (failed > 0) Toast.makeText(a, n == 1 ? a.getString(R.string.saipen_ref_cant_read)
                    : a.getString(R.string.saipen_ref_some_unread, failed, n), Toast.LENGTH_LONG).show();
                if (a != activity) return;
                if (show != null && gen == loadGen) showAdded(show);
                else if (gen == loadGen && !mode3d) showFile(shownFile);
                else showPlace();
            });
        });
    }

    /** "Adding 2 of 5..." where the picture's number is. */
    private static void showAdding(int k, int n) {
        if (counter == null || activity == null) return;
        counter.setText(activity.getString(R.string.saipen_ref_adding, k, n));
        counter.setVisibility(View.VISIBLE);
    }

    /** A picture just added to the references, shown whatever was before. */
    private static void showAdded(File f) {
        setDownloads(false);
        remember(f);
        PreferenceManager.getDefaultSharedPreferences(activity).edit().putBoolean(PREF_3D, false).apply();
        boolean up = isShown(), was3d = mode3d;
        /* both show the one just remembered */
        if (was3d) setMode3d(false);
        if (!up) show();
        else if (!was3d) showFile(f);
    }

    /** Add, with Downloads shown: a copy of this one to the references. The
     *  window stays with Downloads, for the next one. */
    private static void addShown() {
        final Activity a = activity;
        final RefStore st = store;
        final File f = shownFile;
        if (a == null || st == null || f == null || !fromDownloads) return;
        addThis.setEnabled(false);
        adder.execute(() -> {
            File kept = null;
            try {
                kept = RefPictures.add(a, st.dir(), Uri.fromFile(f), System.currentTimeMillis());
            } catch (Exception | OutOfMemoryError ex) {
                Guard.caught("reference: could not add a picture from Downloads", ex);
            }
            final File added = kept;
            ui.post(() -> {
                if (addThis != null) addThis.setEnabled(true);
                /* the references open with it */
                if (added != null) PreferenceManager.getDefaultSharedPreferences(a).edit().putString(PREF_SHOWN, added.getName()).apply();
                Toast.makeText(a, added != null ? R.string.saipen_ref_added : R.string.saipen_ref_cant_read, Toast.LENGTH_SHORT).show();
            });
        });
    }

    // --- the pipette ----------------------------------------------------------

    private static void setPipette(boolean on) {
        pipette = on;
        if (image != null) image.setPipette(on);
        if (paintControls != null) paintControls.run();
        if (!on || activity == null) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        int told = prefs.getInt(PREF_PIPETTE_TOLD, 0);
        if (told >= PIPETTE_TELL) return;
        prefs.edit().putInt(PREF_PIPETTE_TOLD, told + 1).apply();
        Toast.makeText(activity, R.string.saipen_ref_pipette_how, Toast.LENGTH_LONG).show();
    }

    /** A colour taken from the picture: SAI gets it. */
    private static void takeColor(int color) {
        final Activity a = activity;
        if (!(a instanceof XServerDisplayActivity)) return;
        SaiColor.set(((XServerDisplayActivity) a).getXServer(), color, how -> ui.post(() -> {
            if (a != activity) return;
            if (image != null) image.taken(how == SaiColorHand.Result.SET);
            int why = how == SaiColorHand.Result.NO_WHEEL ? R.string.saipen_color_no_wheel
                : how == SaiColorHand.Result.BUSY ? R.string.saipen_color_busy
                : how == SaiColorHand.Result.NOT_TAKEN ? R.string.saipen_color_not_taken : 0;
            if (why != 0) Toast.makeText(a, why, Toast.LENGTH_LONG).show();
        }));
    }

    /** A picture from another app: read, kept as the newest, shown. */
    private static void load(Uri uri) {
        final Activity a = activity;
        final RefStore st = store;
        if (a == null || st == null) return;
        final int gen = ++loadGen;
        if (image != null) image.setHint(a.getString(R.string.saipen_ref_loading));
        worker.execute(() -> {
            Bitmap b = null;
            final File[] saved = {null};
            try {
                b = RefPictures.read(a, uri, KEEP_MAX);
                if (b != null) {
                    File f = st.newFile(System.currentTimeMillis());
                    try (OutputStream out = new FileOutputStream(f)) {
                        b.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    saved[0] = f;
                }
            } catch (Exception | OutOfMemoryError ex) {
                Guard.caught("reference: could not read a picture", ex);
                b = null;
            }
            final Bitmap got = b;
            ui.post(() -> {
                if (got == null) {
                    Toast.makeText(a, R.string.saipen_ref_cant_read, Toast.LENGTH_LONG).show();
                    if (image != null) image.setHint(a.getString(R.string.saipen_ref_empty));
                    return;
                }
                if (gen != loadGen) return;
                setDownloads(false);
                if (mode3d) setMode3d(false);
                setSource(got, false);
                remember(saved[0]);
                showPlace();
                fillRecent();
            });
        });
    }

    /** The picture shown last time, else the newest (the window just opened). */
    private static void loadCurrent() {
        showFile(null);
    }

    /** `want` from the references or Downloads, or with null the one shown
     *  last time (else the newest; in Downloads, one that is new). */
    private static void showFile(final File want) {
        final Activity a = activity;
        final RefStore st = from();
        if (a == null || st == null) return;
        final int gen = ++loadGen;
        final boolean dl = fromDownloads;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        final String last = prefs.getString(dl ? PREF_DL_SHOWN : PREF_SHOWN, null), then = prefs.getString(PREF_DL_NEWEST, null);
        worker.execute(() -> {
            File f = want != null ? want : dl ? st.shownOrNew(last, then) : st.shown(last);
            final String newest = dl ? st.key(st.newest()) : null;
            Bitmap b = null;
            try {
                if (f != null) b = RefPictures.read(a, Uri.fromFile(f), KEEP_MAX);
            } catch (Exception | OutOfMemoryError ex) {
                Guard.caught("reference: could not read a picture in the folder", ex);
            }
            final File got = f;
            final Bitmap pic = b;
            ui.post(() -> {
                if (gen != loadGen || !isShown() || dl != fromDownloads) return;
                remember(got);
                nothingYet = got == null && !dl;
                if (dl) prefs.edit().putString(PREF_DL_NEWEST, newest).apply();
                lookGen++;
                setSource(pic, false);
                if (pic == null && image != null) image.setHint(a.getString(got != null ? R.string.saipen_ref_cant_read
                    : dl ? R.string.saipen_ref_no_downloads : R.string.saipen_ref_empty));
                showPlace();
                fillRecent();
            });
        });
    }

    /** The one shown now: opened again next time. */
    private static void remember(File f) {
        shownFile = f;
        if (paintControls != null) paintControls.run();
        if (activity == null) return;
        SharedPreferences.Editor e = PreferenceManager.getDefaultSharedPreferences(activity).edit();
        String pref = fromDownloads ? PREF_DL_SHOWN : PREF_SHOWN;
        if (f != null) e.putString(pref, from().key(f));
        else e.remove(pref);
        e.apply();
    }

    /** One picture older (+1, the right arrow) or newer (-1, the left one),
     *  round the ends. */
    private static void stepBy(int by) {
        final RefStore st = from();
        final File from = shownFile;
        if (st == null) return;
        worker.execute(() -> {
            /* round the ends: from the first straight to the last (owner, 2026-12-14) */
            File to = st.around(from, by);
            if (to != null && !to.equals(from)) ui.post(() -> showFile(to));
        });
    }

    /** The arrows and "2 / 5" for the picture shown: only with more than
     *  one. With Downloads it says so, and Add is next to it. */
    private static void showPlace() {
        final RefStore st = from();
        final File f = shownFile;
        if (st == null || counter == null) return;
        worker.execute(() -> {
            final int[] at = f == null ? new int[] {0, st.pictures().size()} : st.place(f);
            ui.post(() -> {
                if (counter == null || st != from()) return;
                addThis.setVisibility(fromDownloads && !mode3d && at[0] > 0 ? View.VISIBLE : View.GONE);
                if (mode3d) {
                    counter.setVisibility(View.GONE);
                    prevArrow.setVisibility(View.INVISIBLE);
                    nextArrow.setVisibility(View.INVISIBLE);
                    return;
                }
                boolean many = at[1] > 1;
                String place = at[0] > 0 ? at[0] + " / " + at[1] : "";
                counter.setText(fromDownloads && at[0] > 0 ? activity.getString(R.string.saipen_ref_from_downloads) + "  " + place : place);
                counter.setVisibility((many || fromDownloads) && at[0] > 0 ? View.VISIBLE : View.GONE);
                prevArrow.setVisibility(many ? View.VISIBLE : View.INVISIBLE);
                nextArrow.setVisibility(many ? View.VISIBLE : View.INVISIBLE);
            });
        });
    }

    /** The picture itself, before its look: the pipette's colours are its
     *  own. Null: none. */
    private static void setSource(Bitmap b, boolean keepZoom) {
        source = b;
        if (image != null) image.setOriginal(b);
        if (b != null) showLook(keepZoom);
        else if (image != null) image.setBitmap(null, false);
    }

    /** The picture with its look, worked out on the worker when it changes pixels. */
    private static void showLook(boolean keepZoom) {
        if (image == null) return;
        image.setFlip(look.flip);
        final Bitmap src = source;
        if (src == null) return;
        if (!look.changesPixels()) {
            lookGen++;
            image.setBitmap(src, keepZoom);
            return;
        }
        final RefLook l = look;
        final int gen = ++lookGen;
        worker.execute(() -> {
            Bitmap out = null;
            try {
                int w = src.getWidth(), h = src.getHeight();
                float s = Math.min(1f, WORK_MAX / (float) Math.max(w, h));
                Bitmap small = s < 1f ? Bitmap.createScaledBitmap(src, Math.round(w * s), Math.round(h * s), true)
                    : src.copy(Bitmap.Config.ARGB_8888, true);
                int sw = small.getWidth(), sh = small.getHeight();
                int[] px = new int[sw * sh];
                small.getPixels(px, 0, sw, 0, 0, sw, sh);
                RefLook.apply(px, sw, sh, l);
                out = small.isMutable() ? small : small.copy(Bitmap.Config.ARGB_8888, true);
                out.setPixels(px, 0, sw, 0, 0, sw, sh);
            } catch (OutOfMemoryError ex) {
                Guard.caught("reference: no memory for the look", ex);
            }
            final Bitmap got = out;
            ui.post(() -> {
                if (gen != lookGen || image == null || source != src) return;
                image.setBitmap(got != null ? got : src, true);
            });
        });
    }

    private static void changeLook(RefLook l) {
        RefLook before = look;
        look = l;
        PreferenceManager.getDefaultSharedPreferences(activity).edit()
            .putInt(PREF_BLUR, l.blur).putBoolean(PREF_GREY, l.grey)
            .putInt(PREF_VALUES, l.values).putInt(PREF_BALANCE, l.balance).putBoolean(PREF_FLIP, l.flip).apply();
        if (l.values > 0) lastValues = l.values;
        if (l.blur > 0) lastBlur = l.blur;
        if (paintControls != null) paintControls.run();
        if (before.samePixels(l)) {
            if (image != null) image.setFlip(l.flip);
        } else {
            showLook(true);
        }
    }

    // --- the window --------------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    private static void build() {
        final Activity a = activity;
        final float dp = a.getResources().getDisplayMetrics().density;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        final int lit = FloatingKeys.COLORS_LIT[0];

        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (8 * dp), 0, (int) (8 * dp), (int) (8 * dp));
        box.setElevation(8 * dp);
        box.setClickable(true);
        panel = box;
        paintBorder();

        /* the bar: the title (drag here), +, the pipette, 3D, flip, tools, × */
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int barH = (int) (40 * dp);
        TextView title = text(a, a.getString(R.string.saipen_ref_title), 14, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding((int) (4 * dp), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, barH, 1));
        titleView = title;
        /* on the bar, so that they are there with the tools folded away too
         * (the owner, 2026-12-26: adding a picture was "a little tricky") */
        TextView add = barButton(a, "+", R.string.saipen_ref_add);
        add.setTextSize(24);
        add.setTextColor(TEXT);
        add.setIncludeFontPadding(false);
        bar.addView(add, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        TextView pipetteTop = barButton(a, "", R.string.saipen_ref_pipette);
        final Drawable drop = a.getDrawable(R.drawable.ic_saipen_pipette).mutate();
        drop.setBounds(0, 0, (int) (20 * dp), (int) (20 * dp));
        pipetteTop.setCompoundDrawables(null, drop, null, null);
        pipetteTop.setPadding(0, (barH - (int) (20 * dp)) / 2, 0, 0);
        bar.addView(pipetteTop, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        pipetteButton = pipetteTop;
        TextView threeD = barButton(a, a.getString(R.string.saipen_ref_3d), R.string.saipen_ref_3d_long);
        threeD.setTextSize(13);
        threeD.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(threeD, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        button3d = threeD;
        TextView flipTop = barButton(a, "⇋", R.string.saipen_ref_flip);
        bar.addView(flipTop, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        flipTopView = flipTop;
        /* the tools fold under the picture: ▾ to open them, ▴ to fold them */
        TextView toolsButton = barButton(a, "▾", R.string.saipen_ref_tools);
        toolsButtonView = toolsButton;
        bar.addView(toolsButton, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        TextView close = barButton(a, "×", R.string.saipen_ref_close);
        bar.addView(close, new LinearLayout.LayoutParams((int) (44 * dp), barH));
        box.addView(bar);
        barView = bar;
        barButtons.clear();
        barButtons.addAll(java.util.Arrays.asList(add, pipetteTop, threeD, flipTop, toolsButton, close));
        bar.setBackground(FloatingKeys.rounded(BACK, 8 * dp));

        /* see-through, for the picture and the 3D body alike: one line under
         * the bar, in both (owner, 2026-12-17: "it refers to both") */
        LinearLayout seeRow = new LinearLayout(a);
        seeRow.setOrientation(LinearLayout.HORIZONTAL);
        seeRow.setGravity(Gravity.CENTER_VERTICAL);
        seeRow.setBackground(FloatingKeys.rounded(BACK, 8 * dp));
        seeRow.setPadding((int) (4 * dp), 0, (int) (4 * dp), 0);
        seeRow.addView(text(a, a.getString(R.string.saipen_ref_alpha), 13, TEXT));
        SeekBar see = new SeekBar(a);
        see.setMin(ALPHA_MIN);
        see.setMax(100);
        seeRow.addView(see, new LinearLayout.LayoutParams(0, (int) (32 * dp), 1));
        TextView seeValue = text(a, "", 13, TEXT_DIM);
        seeValue.setGravity(Gravity.END);
        seeRow.addView(seeValue, new LinearLayout.LayoutParams((int) (44 * dp), ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(seeRow);
        seeRowView = seeRow;

        /* the picture, ◢ in its corner */
        FrameLayout frame = new FrameLayout(a);
        GradientDrawable wellBack = new GradientDrawable();
        wellBack.setColor(Color.rgb(0x18, 0x18, 0x1B));
        wellBack.setCornerRadius(8 * dp);
        frame.setBackground(wellBack);
        well = frame;
        frame.setClipToOutline(true);
        image = new RefImageView(a);
        image.setHint(a.getString(R.string.saipen_ref_empty));
        image.setOnTaken(ReferencePanel::takeColor);
        image.setOnEmptyTap(() -> { if (nothingYet) openFile(); });
        frame.addView(image, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        /* bright enough to be found (owner, 2026-12-17: "no way to resize") */
        TextView grip = text(a, "◢", 22, TEXT);
        grip.setShadowLayer(3 * dp, 0, 0, Color.BLACK);
        grip.setGravity(Gravity.BOTTOM | Gravity.END);
        grip.setPadding(0, 0, (int) (3 * dp), 0);
        frame.addView(grip, new FrameLayout.LayoutParams((int) (48 * dp), (int) (48 * dp), Gravity.BOTTOM | Gravity.END));
        gripPicture = grip;
        /* ‹ › through F:\References, newest on the left; where we are under them */
        prevArrow = arrow(a, dp, "‹", R.string.saipen_ref_newer);
        prevArrow.setOnClickListener(v -> stepBy(-1));
        frame.addView(prevArrow, new FrameLayout.LayoutParams((int) (36 * dp), (int) (60 * dp), Gravity.CENTER_VERTICAL | Gravity.START));
        nextArrow = arrow(a, dp, "›", R.string.saipen_ref_older);
        nextArrow.setOnClickListener(v -> stepBy(1));
        frame.addView(nextArrow, new FrameLayout.LayoutParams((int) (36 * dp), (int) (60 * dp), Gravity.CENTER_VERTICAL | Gravity.END));
        counter = text(a, "", 12, Color.WHITE);
        counter.setGravity(Gravity.CENTER);
        counter.setPadding((int) (8 * dp), (int) (2 * dp), (int) (8 * dp), (int) (2 * dp));
        counter.setBackground(FloatingKeys.rounded(Color.argb(0x99, 0x18, 0x18, 0x1B), 9 * dp));
        addThis = chip(a, dp, R.string.saipen_ref_add_this);
        addThis.setContentDescription(a.getString(R.string.saipen_ref_add_this_long));
        lightChip(addThis, true, lit, dp);
        addThis.setVisibility(View.GONE);
        addThis.setOnClickListener(v -> addShown());
        LinearLayout placeRow = new LinearLayout(a);
        placeRow.setOrientation(LinearLayout.HORIZONTAL);
        placeRow.setGravity(Gravity.CENTER_VERTICAL);
        placeRow.addView(counter);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addLp.setMarginStart((int) (6 * dp));
        placeRow.addView(addThis, addLp);
        FrameLayout.LayoutParams counterLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        counterLp.bottomMargin = (int) (6 * dp);
        frame.addView(placeRow, counterLp);
        prevArrow.setVisibility(View.INVISIBLE);
        nextArrow.setVisibility(View.INVISIBLE);
        counter.setVisibility(View.GONE);
        int w = (int) (prefs.getInt(PREF_W, DEFAULT_W_DP) * dp), h = (int) (heightDp(prefs, false) * dp);
        final LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h);
        frameLp = flp;
        frameExtra = 0;
        box.addView(frame, flp);

        /* the tools, folded away with ◐ */
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        tools = t;
        /* where the pictures come from: one tap changes it */
        LinearLayout whose = new LinearLayout(a);
        whose.setOrientation(LinearLayout.HORIZONTAL);
        TextView mine = chip(a, dp, R.string.saipen_ref_from_mine);
        TextView fromDl = chip(a, dp, R.string.saipen_ref_from_downloads);
        whose.addView(mine, chipParams(dp));
        whose.addView(fromDl, chipParams(dp));
        t.addView(whose, topMargin(dp, 8));
        LinearLayout sources = new LinearLayout(a);
        sources.setOrientation(LinearLayout.HORIZONTAL);
        TextView paste = chip(a, dp, R.string.saipen_ref_paste);
        TextView open = chip(a, dp, R.string.saipen_ref_open);
        TextView recent = chip(a, dp, R.string.saipen_ref_recent);
        sources.addView(paste, chipParams(dp));
        sources.addView(open, chipParams(dp));
        sources.addView(recent, chipParams(dp));
        t.addView(sources, topMargin(dp, 6));

        HorizontalScrollView rs = new HorizontalScrollView(a);
        rs.setHorizontalScrollBarEnabled(false);
        recentRow = new LinearLayout(a);
        recentRow.setOrientation(LinearLayout.HORIZONTAL);
        rs.addView(recentRow);
        rs.setVisibility(View.GONE);
        recentScroll = rs;
        t.addView(rs, topMargin(dp, 6));

        LinearLayout looks = new LinearLayout(a);
        looks.setOrientation(LinearLayout.HORIZONTAL);
        TextView grey = chip(a, dp, R.string.saipen_ref_grey);
        TextView fit = chip(a, dp, R.string.saipen_ref_fit);
        looks.addView(grey, chipParams(dp));
        looks.addView(fit, chipParams(dp));
        /* a picture made by mistake (the 3D view's "use as a picture", a
         * paste) goes with one tap and a question; a long press on a small
         * picture under Folder does the same (owner, 2026-12-17) */
        TextView delete = chip(a, dp, R.string.saipen_ref_remove);
        looks.addView(delete, chipParams(dp));
        deleteChip = delete;
        delete.setOnClickListener(v -> askToRemove(shownFile));
        t.addView(looks, topMargin(dp, 6));

        TextView[] values = new TextView[3];
        SeekBar blur = slider(a, dp, t, R.string.saipen_ref_blur, values, 0);
        blur.setMax(RefLook.BLUR_MAX);
        /* values: Off, 2, 3 ... VALUES_MAX, one tap each */
        LinearLayout valuesHead = new LinearLayout(a);
        valuesHead.setOrientation(LinearLayout.HORIZONTAL);
        valuesHead.addView(text(a, a.getString(R.string.saipen_ref_values), 13, TEXT),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        values[1] = text(a, "", 13, TEXT_DIM);
        valuesHead.addView(values[1]);
        t.addView(valuesHead, topMargin(dp, 6));
        HorizontalScrollView toneScroll = new HorizontalScrollView(a);
        toneScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout toneRow = new LinearLayout(a);
        toneRow.setOrientation(LinearLayout.HORIZONTAL);
        toneScroll.addView(toneRow);
        t.addView(toneScroll, topMargin(dp, 4));
        final int[] toneSteps = new int[RefLook.VALUES_MAX];
        final TextView[] toneChips = new TextView[RefLook.VALUES_MAX];
        for (int i = 0; i < toneSteps.length; i++) {
            final int n = i == 0 ? 0 : i + 1;
            toneSteps[i] = n;
            TextView c = text(a, n == 0 ? a.getString(R.string.saipen_ref_off) : String.valueOf(n), 13, TEXT);
            c.setGravity(Gravity.CENTER);
            c.setMinWidth((int) (36 * dp));
            c.setMinHeight((int) (32 * dp));
            c.setPadding((int) (8 * dp), 0, (int) (8 * dp), 0);
            c.setOnClickListener(v -> changeLook(look.withValues(n)));
            LinearLayout.LayoutParams clp = chipParams(dp);
            clp.setMarginEnd((int) (4 * dp));
            toneRow.addView(c, clp);
            toneChips[i] = c;
        }
        SeekBar balance = slider(a, dp, t, R.string.saipen_ref_balance, values, 2);
        balance.setMax(2 * RefLook.BALANCE_MAX);
        t.setBackground(FloatingKeys.rounded(BACK, 8 * dp));
        t.setPadding((int) (4 * dp), 0, (int) (4 * dp), (int) (4 * dp));
        ScrollView ts = new ScrollView(a) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                int room = toolsRoom(dp);
                if (room > 0) heightSpec = MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST);
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        ts.setVerticalScrollBarEnabled(true);
        ts.setScrollbarFadingEnabled(false);
        ts.setOverScrollMode(View.OVER_SCROLL_NEVER);
        ts.addView(t);
        toolsScroll = ts;
        box.addView(ts);
        TextView footGrip = text(a, "◢", 22, TEXT);
        footGrip.setShadowLayer(3 * dp, 0, 0, Color.BLACK);
        footGrip.setGravity(Gravity.BOTTOM | Gravity.END);
        LinearLayout.LayoutParams fglp = new LinearLayout.LayoutParams((int) (48 * dp), (int) (30 * dp));
        fglp.gravity = Gravity.END;
        box.addView(footGrip, fglp);
        gripWindow = footGrip;
        t.setVisibility(prefs.getBoolean(PREF_TOOLS, true) ? View.VISIBLE : View.GONE);

        /* the state at the end of the Blur and Values headings is a switch
         * too, as it looks like one (owner, 2026-12-14): off, or back to the
         * last setting */
        for (TextView v : new TextView[] {values[0], values[1]}) {
            v.setPadding((int) (10 * dp), (int) (2 * dp), (int) (10 * dp), (int) (2 * dp));
            v.setMinHeight((int) (28 * dp));
            v.setGravity(Gravity.CENTER);
        }
        values[0].setOnClickListener(v -> changeLook(look.withBlur(look.blur > 0 ? 0 : lastBlur)));
        values[1].setOnClickListener(v -> changeLook(look.withValues(look.values > 0 ? 0 : lastValues)));

        paintControls = () -> {
            blur.setProgress(look.blur);
            for (int i = 0; i < toneChips.length; i++) lightChip(toneChips[i], toneSteps[i] == look.values, lit, dp);
            values[0].setText(look.blur == 0 ? a.getString(R.string.saipen_ref_off) : String.valueOf(look.blur));
            values[1].setText(look.values == 0 ? a.getString(R.string.saipen_ref_off)
                : a.getString(R.string.saipen_ref_tones, look.values));
            lightChip(values[0], look.blur > 0, lit, dp);
            lightChip(values[1], look.values > 0, lit, dp);
            balance.setProgress(look.balance + RefLook.BALANCE_MAX);
            balance.setEnabled(look.values > 0);
            balance.setAlpha(look.values > 0 ? 1f : 0.4f);
            values[2].setText(look.balance == 0 ? a.getString(R.string.saipen_ref_balance_even)
                : look.balance > 0 ? a.getString(R.string.saipen_ref_balance_light, look.balance)
                : a.getString(R.string.saipen_ref_balance_dark, -look.balance));
            see.setProgress(alphaPercent);
            seeValue.setText(alphaPercent + " %");
            lightChip(grey, look.grey || look.values > 0, lit, dp);
            if (!mode3d) flipTop.setTextColor(look.flip ? lit : TEXT_DIM);
            boolean toolsOpen = tools.getVisibility() == View.VISIBLE;
            toolsButton.setText(toolsOpen ? "▴" : "▾");
            toolsButton.setTextColor(toolsOpen ? lit : TEXT_DIM);
            lightChip(recent, recentScroll.getVisibility() == View.VISIBLE, lit, dp);
            lightChip(mine, !fromDownloads, lit, dp);
            lightChip(fromDl, fromDownloads, lit, dp);
            drop.setColorFilter(pipette ? lit : TEXT, PorterDuff.Mode.SRC_IN);
            pipetteTop.setBackground(pipette ? FloatingKeys.rounded(CHIP_FILL, 8 * dp) : null);
            paintGrips();
            /* nothing in Downloads is ever deleted here */
            deleteChip.setVisibility(shownFile != null && !fromDownloads ? View.VISIBLE : View.GONE);
        };
        paintControls.run();

        blur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) changeLook(look.withBlur(v));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        balance.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) changeLook(look.withBalance(v - RefLook.BALANCE_MAX));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        see.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                alphaPercent = Math.max(ALPHA_MIN, Math.min(100, v));
                paintBorder();
                paintControls.run();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                prefs.edit().putInt(PREF_ALPHA, alphaPercent).apply();
            }
        });
        grey.setOnClickListener(v -> {
            /* values are grey anyway: B/W off takes them off too */
            if (look.values > 0) changeLook(look.withValues(0).withGrey(false));
            else changeLook(look.withGrey(!look.grey));
        });
        /* in 3D the body itself is turned the other way round (the page's ⇋) */
        View.OnClickListener flipIt = v -> {
            if (mode3d && body3d != null) body3d.evaluateJavascript("window.flipAll && flipAll()", null);
            else changeLook(look.withFlip(!look.flip));
        };
        flipTop.setOnClickListener(flipIt);
        fit.setOnClickListener(v -> image.fitAgain());
        paste.setOnClickListener(v -> paste());
        open.setOnClickListener(v -> openFile());
        add.setOnClickListener(v -> openFile());
        pipetteTop.setOnClickListener(v -> setPipette(!pipette));
        mine.setOnClickListener(v -> showFrom(false));
        fromDl.setOnClickListener(v -> showFrom(true));
        recent.setOnClickListener(v -> {
            recentScroll.setVisibility(recentScroll.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            fillRecent();
            paintControls.run();
            box.post(() -> keepInside(box));
        });
        toolsButton.setOnClickListener(v -> {
            boolean showIt = tools.getVisibility() != View.VISIBLE;
            tools.setVisibility(showIt ? View.VISIBLE : View.GONE);
            prefs.edit().putBoolean(PREF_TOOLS, showIt).apply();
            paintControls.run();
            box.post(() -> keepInside(box));
        });
        close.setOnClickListener(v -> hide());
        threeD.setOnClickListener(v -> setMode3d(!mode3d));
        bar.setOnTouchListener(dragger(a, box, prefs));
        title.setOnTouchListener(dragger(a, box, prefs));
        /* and by its buttons: in a narrow window there is no more of the bar */
        for (View b : barButtons) b.setOnTouchListener(dragger(a, box, prefs));
        grip.setOnTouchListener(resizer(a, box, flp, frame, prefs));
        footGrip.setOnTouchListener(resizer(a, box, flp, frame, prefs));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        root.addView(box, lp);
        fitBar(w);
        box.post(() -> {
            box.setX(prefs.getFloat(PREF_X, DEFAULT_X) * Math.max(0, root.getWidth() - box.getWidth()));
            box.setY(prefs.getFloat(PREF_Y, DEFAULT_Y) * Math.max(0, root.getHeight() - box.getHeight()));
            keepInside(box);
        });
        if (prefs.getBoolean(PREF_3D, false)) setMode3d(true);
        /* a height kept from before the two were apart may be the 3D body's:
         * the picture's tools get their room once the screen is laid out */
        else box.post(() -> { if (!mode3d && activity != null) heightForMode(activity); });
    }

    /** The window between a picture and the 3D body. The body is made the
     *  first time and let go when the picture comes back (it is heavy). */
    private static void setMode3d(boolean on) {
        Activity a = activity;
        if (a == null || panel == null || !(well instanceof FrameLayout)) return;
        mode3d = on;
        PreferenceManager.getDefaultSharedPreferences(a).edit().putBoolean(PREF_3D, on).apply();
        FrameLayout frame = (FrameLayout) well;
        if (on) {
            if (body3d == null) {
                try {
                    body3d = Pose3dView.make(a, new Bridge());
                } catch (RuntimeException ex) {
                    /* no WebView on this device (turned off, or being updated) */
                    Guard.caught("3D body: no WebView", ex);
                    Toast.makeText(a, R.string.saipen_ref_3d_none, Toast.LENGTH_LONG).show();
                    mode3d = false;
                    PreferenceManager.getDefaultSharedPreferences(a).edit().putBoolean(PREF_3D, false).apply();
                    return;
                }
                /* under the ◢ grip and the arrows */
                frame.addView(body3d, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            body3d.setVisibility(View.VISIBLE);
            body3d.onResume();
            /* the picture is let go meanwhile */
            loadGen++;
            lookGen++;
            setSource(null, false);
            if (image != null) image.setVisibility(View.GONE);
            if (tools != null) tools.setVisibility(View.GONE);
            heightForMode(a);
            paintGrips();
        } else {
            drop3d();
            if (image != null) image.setVisibility(View.VISIBLE);
            if (tools != null) tools.setVisibility(PreferenceManager.getDefaultSharedPreferences(a).getBoolean(PREF_TOOLS, true) ? View.VISIBLE : View.GONE);
            heightForMode(a);
            paintGrips();
            if (isShown()) loadCurrent();
        }
        if (titleView != null) titleView.setText(on ? R.string.saipen_ref_3d_title : R.string.saipen_ref_title);
        if (flipTopView != null) flipTopView.setTextColor((on ? flipped3d : look.flip) ? FloatingKeys.COLORS_LIT[0] : TEXT_DIM);
        if (toolsButtonView != null) toolsButtonView.setVisibility(on ? View.GONE : View.VISIBLE);
        if (on) setPipette(false);
        if (pipetteButton != null) pipetteButton.setVisibility(on ? View.GONE : View.VISIBLE);
        if (panel != null) fitBar(panel.getLayoutParams().width);
        if (button3d != null) button3d.setTextColor(on ? FloatingKeys.COLORS_LIT[0] : TEXT_DIM);
        showPlace();
        panel.post(() -> keepInside(panel));
    }

    /** The window's height for the picture or for the 3D body, kept apart;
     *  the 3D body starts at the picture's. */
    private static int heightDp(SharedPreferences prefs, boolean for3d) {
        int pic = prefs.getInt(PREF_H, DEFAULT_H_DP);
        return for3d ? prefs.getInt(PREF_H_3D, pic) : pic;
    }

    /** The picture (or the body) at its own height for the mode just chosen;
     *  with the picture's tools open, never so tall they get no room. */
    private static void heightForMode(Activity a) {
        if (frameLp == null || well == null) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        float dp = a.getResources().getDisplayMetrics().density;
        int h = (int) (heightDp(prefs, mode3d) * dp);
        boolean toolsOpen = !mode3d && tools != null && tools.getVisibility() == View.VISIBLE;
        if (toolsOpen && root != null && root.getHeight() > 0 && panel != null && barView != null) {
            int others = panel.getPaddingTop() + panel.getPaddingBottom() + barView.getHeight()
                + (seeRowView != null ? seeRowView.getHeight() : 0) + (int) (30 * dp);
            int most = root.getHeight() - others - (int) (TOOLS_MIN_DP * dp);
            h = Math.max((int) (MIN_H_DP * dp), Math.min(h, most));
        }
        frameLp.height = h + frameExtra;
        well.setLayoutParams(frameLp);
    }

    private static void drop3d() {
        growFor3d(0);
        flipped3d = false;
        if (body3d == null) return;
        if (body3d.getParent() instanceof ViewGroup) ((ViewGroup) body3d.getParent()).removeView(body3d);
        body3d.destroy();
        body3d = null;
    }

    /** Recent: small pictures of those kept, the one shown first and lit;
     *  a tap shows one, a long press asks to remove it. */
    private static void fillRecent() {
        if (recentRow == null || recentScroll == null || recentScroll.getVisibility() != View.VISIBLE) return;
        final Activity a = activity;
        final float dp = a.getResources().getDisplayMetrics().density;
        final RefStore st = from();
        final LinearLayout row = recentRow;
        worker.execute(() -> {
            List<File> all = st.pictures();
            List<File> files = all.size() > STRIP_MAX ? all.subList(0, STRIP_MAX) : all;
            Bitmap[] thumbs = new Bitmap[files.size()];
            int px = (int) (56 * dp);
            for (int i = 0; i < files.size(); i++) {
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(files.get(i).getPath(), o);
                    BitmapFactory.Options d = new BitmapFactory.Options();
                    d.inSampleSize = RefLook.sampleSize(o.outWidth, o.outHeight, px * 2);
                    thumbs[i] = BitmapFactory.decodeFile(files.get(i).getPath(), d);
                } catch (OutOfMemoryError ignored) {
                    thumbs[i] = null;
                }
            }
            ui.post(() -> {
                if (st != from()) return;
                row.removeAllViews();
                for (int i = 0; i < files.size(); i++) {
                    final File f = files.get(i);
                    ImageView iv = new ImageView(a);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    if (thumbs[i] != null) iv.setImageBitmap(thumbs[i]);
                    GradientDrawable g = new GradientDrawable();
                    g.setCornerRadius(6 * dp);
                    g.setColor(CHIP_FILL);
                    final boolean shown = f.equals(shownFile);
                    if (shown) g.setStroke((int) (2 * dp), FloatingKeys.COLORS_LIT[0]);
                    iv.setBackground(g);
                    int pad = (int) (2 * dp);
                    iv.setPadding(pad, pad, pad, pad);
                    iv.setClipToOutline(true);
                    iv.setOnClickListener(v -> {
                        if (!shown) showFile(f);
                    });
                    if (st.mayRemove()) iv.setOnLongClickListener(v -> {
                        askToRemove(f);
                        return true;
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px, px);
                    lp.setMarginEnd((int) (6 * dp));
                    row.addView(iv, lp);
                }
            });
        });
    }

    /** The references, or the tablet's Downloads: the one looked at last, or
     *  one that is new in Downloads. */
    private static void showFrom(boolean dl) {
        if (fromDownloads != dl) {
            setDownloads(dl);
            shownFile = null;
            lookGen++;
            setSource(null, false);
            if (image != null) image.setHint(activity.getString(R.string.saipen_ref_loading));
        }
        showFile(null);
    }

    /** The bar's buttons at their usual width, narrower only in a window that
     *  was made too narrow for them. */
    private static void fitBar(int windowWidth) {
        if (activity == null || panel == null || windowWidth <= 0) return;
        float dp = activity.getResources().getDisplayMetrics().density;
        int n = 0;
        for (View b : barButtons) if (b.getVisibility() != View.GONE) n++;
        int each = RefPick.barButton(windowWidth - panel.getPaddingLeft() - panel.getPaddingRight(), n, (int) (44 * dp));
        for (View b : barButtons) {
            if (b.getLayoutParams().width == each) continue;
            b.getLayoutParams().width = each;
            b.requestLayout();
        }
    }

    private static void setChosen(boolean c) {
        if (chosen == c) return;
        chosen = c;
        paintBorder();
    }

    /** Lit round the edge while chosen: Ctrl+V comes here then. */
    private static void paintBorder() {
        if (panel == null) return;
        float dp = activity.getResources().getDisplayMetrics().density;
        GradientDrawable g = new GradientDrawable();
        /* see-through: the window round the picture and the picture itself */
        float k = alphaPercent / 100f;
        g.setColor(Color.argb(Math.round(Color.alpha(BACK) * k), Color.red(BACK), Color.green(BACK), Color.blue(BACK)));
        g.setCornerRadius(12 * dp);
        if (chosen) g.setStroke((int) (2 * dp), FloatingKeys.COLORS_LIT[0]);
        panel.setBackground(g);
        if (well != null) well.setAlpha(k);
        /* no shadow under a see-through window: it would grey the canvas */
        panel.setElevation(alphaPercent < 100 ? 0 : 8 * dp);
    }

    // --- the Ref button of its own ----------------------------------------

    /** The Ref button there or not, as set (PREF_OWN); also after the eye
     *  in the keys' settings changes. */
    public static void ownButtonChanged() {
        if (activity == null || root == null) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        boolean on = prefs.getBoolean(PREF_OWN, OWN_BY_DEFAULT);
        if (!on) {
            if (ownButton != null) root.removeView(ownButton);
            ownButton = null;
            return;
        }
        if (ownButton != null) return;
        final Activity a = activity;
        final float dp = a.getResources().getDisplayMetrics().density;
        /* plain, at the keys' own size: one family with them (owner, 2026-12-15) */
        final TextView b = text(a, a.getString(R.string.saipen_keys_reference), 14, TEXT);
        b.setGravity(Gravity.CENTER);
        b.setContentDescription(a.getString(R.string.saipen_action_reference));
        b.setElevation(6 * dp);
        /* kept above the keys, but with no shadow: the keys have none (owner, 2026-12-17) */
        b.setOutlineProvider(null);
        ownButton = b;
        paintOwn();
        b.setOnTouchListener(ownDragger(a, b, prefs));
        root.addView(b, new FrameLayout.LayoutParams((int) (64 * dp), (int) (FloatingKeys.KBD_HEIGHT * dp), Gravity.TOP | Gravity.START));
        if (ownHidden) b.setVisibility(View.GONE);
        /* the keys' colour or see-through changed over SAI: painted again */
        if (colorWatch == null) {
            colorWatch = (p, key) -> {
                if (FloatingKeys.PREF_COLOR.equals(key) || KeysOpacity.PREF.equals(key)) paintOwn();
            };
            prefs.registerOnSharedPreferenceChangeListener(colorWatch);
        }
        b.post(() -> {
            b.setX(prefs.getFloat(PREF_OWN_X, DEFAULT_OWN_X) * Math.max(0, root.getWidth() - b.getWidth()));
            b.setY(prefs.getFloat(PREF_OWN_Y, DEFAULT_OWN_Y) * Math.max(0, root.getHeight() - b.getHeight()));
            keepInside(b);
        });
    }

    /* kept: SharedPreferences holds its listeners weakly */
    private static SharedPreferences.OnSharedPreferenceChangeListener colorWatch;

    /** Lit while the window is shown, like the ⌨ of its own, in the keys'
     *  own colour and see-through (one family with the ⌨ and ⚙ buttons). */
    private static void paintOwn() {
        if (ownButton == null || activity == null) return;
        float dp = activity.getResources().getDisplayMetrics().density;
        boolean on = isShown();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity);
        int color = FloatingKeys.colorIndex(prefs);
        int opacity = KeysOpacity.of(prefs.getInt(KeysOpacity.PREF, KeysOpacity.BY_DEFAULT));
        ownButton.setBackground(FloatingKeys.rounded(on ? FloatingKeys.COLORS_LIT[color]
            : KeysOpacity.apply(FloatingKeys.COLORS_BACK[color], opacity), 10 * dp));
        ownButton.setTextColor(on ? Color.BLACK : TEXT);
    }

    /** A tap shows or hides the window; a drag moves the button and remembers where. */
    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener ownDragger(Activity a, View b, SharedPreferences prefs) {
        final int slop = ViewConfiguration.get(a).getScaledTouchSlop();
        return new View.OnTouchListener() {
            float startRawX, startRawY, startX, startY;
            boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = e.getRawX();
                        startRawY = e.getRawY();
                        startX = b.getX();
                        startY = b.getY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - startRawX, dy = e.getRawY() - startRawY;
                        if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                        if (dragging) {
                            b.setX(startX + dx);
                            b.setY(startY + dy);
                            keepInside(b);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (dragging && root != null) {
                            float roomX = Math.max(1, root.getWidth() - b.getWidth());
                            float roomY = Math.max(1, root.getHeight() - b.getHeight());
                            prefs.edit()
                                .putFloat(PREF_OWN_X, Math.max(0f, Math.min(1f, b.getX() / roomX)))
                                .putFloat(PREF_OWN_Y, Math.max(0f, Math.min(1f, b.getY() / roomY)))
                                .apply();
                        } else if (!dragging) {
                            toggle();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        };
    }

    /** The 3D body's part panel opened (`px` tall) or closed (0): the window
     *  grows by that much under the body, so the body keeps its size. */
    private static void growFor3d(int px) {
        if (frameLp == null || well == null || panel == null || root == null) { frameExtra = 0; return; }
        /* never past the screen's bottom: the window moves up first */
        int room = Math.max(0, root.getHeight() - panel.getHeight() + frameExtra);
        int extra = Math.min(px, room);
        if (extra == frameExtra) return;
        frameLp.height += extra - frameExtra;
        frameExtra = extra;
        well.setLayoutParams(frameLp);
        panel.post(() -> keepInside(panel));
    }

    /** A pose kept, renamed or deleted: the 3D page lists them again. */
    private static void presetsChanged() {
        if (body3d != null) body3d.evaluateJavascript("window.penPresetsChanged && window.penPresetsChanged()", null);
    }

    /** What the 3D body's page may ask of the app (Pose3dView). Called on the
     *  WebView's own thread: the window is changed on the main one. */
    private static final class Bridge {
        @JavascriptInterface
        public String state() {
            Activity a = activity;
            return a == null ? null : PreferenceManager.getDefaultSharedPreferences(a).getString(PREF_3D_STATE, null);
        }

        @JavascriptInterface
        public void saveState(String json) {
            Activity a = activity;
            if (a == null || json == null || json.length() > 200_000) return;
            PreferenceManager.getDefaultSharedPreferences(a).edit().putString(PREF_3D_STATE, json).apply();
        }

        /* My poses (Pose3dPresets): the same files as the start screen's 3D page */
        @JavascriptInterface
        public String presetNames() {
            return Pose3dPresets.json(Pose3dPresets.names(Pose3dPresets.folder()));
        }

        @JavascriptInterface
        public String preset(String name) {
            return Pose3dPresets.read(Pose3dPresets.folder(), name);
        }

        /** Asks for the name first; the page hears when it is kept. */
        @JavascriptInterface
        public String savePreset(String json, String base) {
            ui.post(() -> { if (activity != null) PoseNames.askAndSave(activity, json, base, ReferencePanel::presetsChanged); });
            return null;
        }

        @JavascriptInterface
        public void managePreset(String name) {
            ui.post(() -> { if (activity != null) PoseNames.manage(activity, name, ReferencePanel::presetsChanged); });
        }

        @JavascriptInterface
        public void panelHeight(float cssPx) {
            ui.post(() -> {
                if (activity == null || !mode3d) return;
                float dp = activity.getResources().getDisplayMetrics().density;
                growFor3d(Math.max(0, Math.round(cssPx * dp)));
            });
        }

        @JavascriptInterface
        public void flipped(boolean on) {
            ui.post(() -> {
                flipped3d = on;
                if (mode3d && flipTopView != null) flipTopView.setTextColor(on ? FloatingKeys.COLORS_LIT[0] : TEXT_DIM);
            });
        }

        /** The view as a PNG (base64): kept in F:\References and shown as the picture. */
        @JavascriptInterface
        public void usePicture(String base64) {
            final RefStore st = store;
            if (st == null || base64 == null) return;
            worker.execute(() -> {
                File saved = null;
                try {
                    byte[] png = Base64.decode(base64, Base64.DEFAULT);
                    File f = st.newFile(System.currentTimeMillis());
                    try (OutputStream out = new FileOutputStream(f)) {
                        out.write(png);
                    }
                    saved = f;
                } catch (Exception | OutOfMemoryError ex) {
                    Guard.caught("3D body: could not keep the picture", ex);
                }
                final File got = saved;
                ui.post(() -> {
                    if (got == null || activity == null) return;
                    setDownloads(false);
                    remember(got);
                    setMode3d(false);
                });
            });
        }
    }

    // --- small parts ---------------------------------------------------------

    /** ‹ or › on the picture's edge: big enough for a finger, see-through. */
    private static TextView arrow(Activity a, float dp, String face, int description) {
        TextView t = text(a, face, 28, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setContentDescription(a.getString(description));
        t.setBackground(FloatingKeys.rounded(Color.argb(0x80, 0x18, 0x18, 0x1B), 10 * dp));
        return t;
    }

    private static TextView text(Activity a, String s, int sp, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private static TextView barButton(Activity a, String face, int description) {
        TextView t = text(a, face, 18, TEXT_DIM);
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(a.getString(description));
        return t;
    }

    private static TextView chip(Activity a, float dp, int name) {
        TextView c = text(a, a.getString(name), 13, TEXT);
        c.setGravity(Gravity.CENTER);
        c.setMinHeight((int) (32 * dp));
        c.setPadding((int) (12 * dp), 0, (int) (12 * dp), 0);
        c.setBackground(FloatingKeys.rounded(CHIP_FILL, 16 * dp));
        return c;
    }

    private static void lightChip(TextView c, boolean on, int lit, float dp) {
        c.setBackground(FloatingKeys.rounded(on ? lit : CHIP_FILL, 16 * dp));
        c.setTextColor(on ? Color.BLACK : TEXT);
    }

    private static LinearLayout.LayoutParams chipParams(float dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd((int) (6 * dp));
        return lp;
    }

    private static LinearLayout.LayoutParams topMargin(float dp, int m) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (m * dp);
        return lp;
    }

    /** A slider with its name on the left and its value on the right above it. */
    private static SeekBar slider(Activity a, float dp, LinearLayout into, int name, TextView[] values, int i) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        TextView n = text(a, a.getString(name), 13, TEXT);
        head.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        values[i] = text(a, "", 13, TEXT_DIM);
        values[i].setGravity(Gravity.END);
        head.addView(values[i]);
        into.addView(head, topMargin(dp, 6));
        SeekBar s = new SeekBar(a);
        into.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (32 * dp)));
        return s;
    }

    /** The bar drags the window and remembers where, as a share of the room. */
    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener dragger(Activity a, View box, SharedPreferences prefs) {
        final int slop = ViewConfiguration.get(a).getScaledTouchSlop();
        return new View.OnTouchListener() {
            float startRawX, startRawY, startX, startY;
            boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = e.getRawX();
                        startRawY = e.getRawY();
                        startX = box.getX();
                        startY = box.getY();
                        dragging = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - startRawX, dy = e.getRawY() - startRawY;
                        if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                        if (dragging) {
                            box.setX(startX + dx);
                            box.setY(startY + dy);
                            keepInside(box);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (dragging) savePlace(box, prefs);
                        else v.performClick();
                        return true;
                    default:
                        return true;
                }
            }
        };
    }

    /** Delete a picture from F:\\References, after asking: the one shown
     *  goes and the next older one comes, else the newer, else nothing. */
    private static void askToRemove(final File f) {
        final Activity a = activity;
        final RefStore st = from();
        if (a == null || st == null || f == null || !st.mayRemove()) return;
        final boolean shown = f.equals(shownFile);
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setMessage(R.string.saipen_ref_remove_q)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.saipen_ref_remove, (dlg, which) -> worker.execute(() -> {
                File next = shown ? st.step(f, 1) : null;
                if (shown && next == null) next = st.step(f, -1);
                st.remove(f);
                final File then = next;
                ui.post(() -> {
                    if (activity == null) return;
                    if (!shown) { showPlace(); fillRecent(); return; }
                    if (then != null) { showFile(then); return; }
                    remember(null);
                    nothingYet = true;
                    lookGen++;
                    setSource(null, false);
                    if (image != null) image.setHint(activity.getString(R.string.saipen_ref_empty));
                    showPlace();
                    fillRecent();
                });
            }))
            .show();
    }

    private static void paintGrips() {
        if (gripPicture == null || gripWindow == null) return;
        boolean atWindow = !mode3d && tools != null && tools.getVisibility() == View.VISIBLE;
        gripWindow.setVisibility(atWindow ? View.VISIBLE : View.GONE);
        gripPicture.setVisibility(atWindow ? View.GONE : View.VISIBLE);
    }

    /** The tools' height at most: the screen less the bar, the picture and
     *  the window's edges, never under two rows; 0 before the screen is laid out. */
    static int toolsRoom(float dp) {
        if (root == null || root.getHeight() == 0 || panel == null || barView == null || frameLp == null) return 0;
        int fixed = panel.getPaddingTop() + panel.getPaddingBottom() + barView.getHeight() + frameLp.height
            + (seeRowView != null ? seeRowView.getHeight() : 0)
            + (gripWindow != null && gripWindow.getVisibility() == View.VISIBLE ? gripWindow.getLayoutParams().height : 0);
        return Math.max((int) (72 * dp), root.getHeight() - fixed);
    }

    /** ◢ makes the window wider or narrower and the picture taller or shorter. */
    @SuppressLint("ClickableViewAccessibility")
    private static View.OnTouchListener resizer(Activity a, View box, LinearLayout.LayoutParams flp, View frame,
                                                SharedPreferences prefs) {
        final float dp = a.getResources().getDisplayMetrics().density;
        return new View.OnTouchListener() {
            float startRawX, startRawY;
            int startW, startH;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX = e.getRawX();
                        startRawY = e.getRawY();
                        startW = box.getWidth();
                        startH = frame.getHeight() - frameExtra;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int maxW = (int) (root.getWidth() - box.getX());
                        /* the tools scroll, so only the bar and two rows of tools need
                         * room: the window may sit taller than the screen before */
                        boolean toolsOpen = tools != null && tools.getVisibility() == View.VISIBLE;
                        int others = box.getHeight() - frame.getHeight()
                            - (toolsScroll != null ? toolsScroll.getHeight() : 0) + (toolsOpen ? (int) (72 * dp) : 0);
                        int maxH = Math.max((int) (MIN_H_DP * dp), (int) (root.getHeight() - Math.max(0, box.getY()) - others) - frameExtra);
                        int nw = (int) Math.max(MIN_W_DP * dp, Math.min(maxW, startW + e.getRawX() - startRawX));
                        int nh = (int) Math.max(MIN_H_DP * dp, Math.min(maxH, startH + e.getRawY() - startRawY));
                        ViewGroup.LayoutParams lp = box.getLayoutParams();
                        lp.width = nw;
                        box.setLayoutParams(lp);
                        fitBar(nw);
                        flp.height = nh + frameExtra;
                        frame.setLayoutParams(flp);
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        prefs.edit()
                            .putInt(PREF_W, Math.round(box.getLayoutParams().width / dp))
                            .putInt(mode3d ? PREF_H_3D : PREF_H, Math.round((flp.height - frameExtra) / dp))
                            .apply();
                        box.post(() -> { keepInside(box); savePlace(box, prefs); });
                        return true;
                    default:
                        return true;
                }
            }
        };
    }

    private static void savePlace(View box, SharedPreferences prefs) {
        if (root == null) return;
        float roomX = Math.max(1, root.getWidth() - box.getWidth());
        float roomY = Math.max(1, root.getHeight() - box.getHeight());
        prefs.edit()
            .putFloat(PREF_X, Math.max(0f, Math.min(1f, box.getX() / roomX)))
            .putFloat(PREF_Y, Math.max(0f, Math.min(1f, box.getY() / roomY)))
            .apply();
    }

    private static void keepInside(View v) {
        if (root == null) return;
        float maxX = Math.max(0, root.getWidth() - v.getWidth());
        float maxY = Math.max(0, root.getHeight() - v.getHeight());
        v.setX(Math.max(0, Math.min(v.getX(), maxX)));
        v.setY(Math.max(0, Math.min(v.getY(), maxY)));
    }
}

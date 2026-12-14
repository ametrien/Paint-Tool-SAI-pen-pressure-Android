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
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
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
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.winlator.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
 *   Open..., Android's own file picker.
 * It is kept in SAI Pen's own folder (RefStore) and comes back next time;
 * the last few are under Recent, one tap to go back to one, a long press to
 * remove one.
 *
 * Its look (RefLook): blur, black and white, values (2 to 5 flat greys),
 * flip, worked out again only when a control changes, on a thread of its
 * own, on a copy at most WORK_MAX across. Zoom and move inside with the
 * fingers, double tap to fit; ◢ in the corner makes the window bigger or
 * smaller; the bar drags it. Nothing runs while SAI is drawn on.
 *
 * Opened by its key among the floating keys (Shortcut.reference) or a
 * gesture set to it (Gestures.Type.REFERENCE). Main thread only, but for
 * the reading and the look.
 */
public final class ReferencePanel {
    private static final String TAG = "SaiPen";
    /* not "saipen_pen_…" or "saipen_keys_…": no Cancel over SAI resets them */
    private static final String PREF_X = "saipen_ref_x", PREF_Y = "saipen_ref_y";
    private static final String PREF_W = "saipen_ref_w", PREF_H = "saipen_ref_h";
    private static final String PREF_BLUR = "saipen_ref_blur", PREF_GREY = "saipen_ref_grey";
    private static final String PREF_VALUES = "saipen_ref_values", PREF_FLIP = "saipen_ref_flip";
    private static final String PREF_TOOLS = "saipen_ref_tools";
    private static final float DEFAULT_X = 0.02f, DEFAULT_Y = 0.12f;
    private static final int DEFAULT_W_DP = 360, DEFAULT_H_DP = 280, MIN_W_DP = 200, MIN_H_DP = 120;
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
    private static LinearLayout recentRow;
    private static View recentScroll;
    private static Runnable paintControls;
    private static boolean hiddenForClosing;
    /* the last touch was on the window: Ctrl+V pastes here */
    private static boolean chosen;
    private static boolean ctrlVTaken;
    private static RefStore store;
    private static RefLook look = RefLook.PLAIN;
    /* the picture as kept, and as shown with its look */
    private static Bitmap source;
    /* newer reads and looks win: an older one that ends later is dropped */
    private static int loadGen, lookGen;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SaiPenReference");
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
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
        store = new RefStore(a.getFilesDir());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(a);
        look = new RefLook(prefs.getInt(PREF_BLUR, 0), prefs.getBoolean(PREF_GREY, false),
            prefs.getInt(PREF_VALUES, 0), prefs.getBoolean(PREF_FLIP, false));
        /* a picture dropped anywhere over SAI opens here */
        r.setOnDragListener(ReferencePanel::onDrag);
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
        panel.post(() -> keepInside(panel));
        if (source == null) loadCurrent();
    }

    public static void hide() {
        if (panel != null) panel.setVisibility(View.GONE);
        setChosen(false);
        /* the big picture is let go while the window is away */
        loadGen++;
        lookGen++;
        source = null;
        if (image != null) image.setBitmap(null, false);
    }

    /** SAI is closing (SaiSession's closing cover): the window goes at once. */
    public static void hideForClosing() {
        hiddenForClosing = isShown();
        if (hiddenForClosing && panel != null) panel.setVisibility(View.GONE);
    }

    /** SAI did not close after all: the window back if it was up. */
    public static void showAfterClosing() {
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
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            if (!isShown()) show();
            load(data.getData());
        }
        return true;
    }

    private static boolean onDrag(View v, DragEvent e) {
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED: {
                ClipDescription d = e.getClipDescription();
                return d != null && (d.hasMimeType("image/*") || d.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST));
            }
            case DragEvent.ACTION_DROP: {
                ClipData clip = e.getClipData();
                Uri uri = null;
                for (int i = 0; clip != null && i < clip.getItemCount() && uri == null; i++) uri = clip.getItemAt(i).getUri();
                if (uri == null || activity == null) return false;
                /* another app's picture: read it while this drop lasts */
                activity.requestDragAndDropPermissions(e);
                if (!isShown()) show();
                load(uri);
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
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            activity.startActivityForResult(i, REQUEST_PICK);
        } catch (RuntimeException ex) {
            Log.w(TAG, "reference: no file picker", ex);
            Toast.makeText(activity, R.string.saipen_ref_cant_read, Toast.LENGTH_LONG).show();
        }
    }

    // --- reading and keeping ---------------------------------------------

    /** A picture from another app: read, kept as the newest, shown. */
    private static void load(Uri uri) {
        final Activity a = activity;
        final RefStore st = store;
        if (a == null || st == null) return;
        final int gen = ++loadGen;
        if (image != null) image.setHint(a.getString(R.string.saipen_ref_loading));
        worker.execute(() -> {
            Bitmap b = null;
            try {
                b = read(a, uri);
                if (b != null) {
                    File f = st.newFile(System.currentTimeMillis());
                    try (OutputStream out = new FileOutputStream(f)) {
                        b.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    st.pick(f, System.currentTimeMillis());
                    st.trim();
                }
            } catch (Exception | OutOfMemoryError ex) {
                Log.w(TAG, "reference: could not read a picture", ex);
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
                setSource(got, false);
                fillRecent();
            });
        });
    }

    /** The newest kept picture, if there is one (the window just opened). */
    private static void loadCurrent() {
        final RefStore st = store;
        final int gen = ++loadGen;
        worker.execute(() -> {
            File f = st.current();
            Bitmap b = null;
            try {
                if (f != null) b = BitmapFactory.decodeFile(f.getPath());
            } catch (OutOfMemoryError ex) {
                Log.w(TAG, "reference: no memory for the picture", ex);
            }
            final Bitmap got = b;
            ui.post(() -> {
                if (gen != loadGen || !isShown()) return;
                if (got != null) setSource(got, false);
                else if (image != null) image.setHint(activity.getString(R.string.saipen_ref_empty));
                fillRecent();
            });
        });
    }

    /** A picture from a content: link, at most KEEP_MAX across, turned the
     *  way its camera said. */
    private static Bitmap read(Context c, Uri uri) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, o);
        }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        BitmapFactory.Options d = new BitmapFactory.Options();
        d.inSampleSize = RefLook.sampleSize(o.outWidth, o.outHeight, KEEP_MAX);
        Bitmap b;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            b = BitmapFactory.decodeStream(in, null, d);
        }
        if (b == null) return null;
        int degrees = 0;
        boolean mirror = false;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            int turn = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (turn) {
                case ExifInterface.ORIENTATION_ROTATE_90: degrees = 90; break;
                case ExifInterface.ORIENTATION_ROTATE_180: degrees = 180; break;
                case ExifInterface.ORIENTATION_ROTATE_270: degrees = 270; break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: mirror = true; break;
                case ExifInterface.ORIENTATION_TRANSPOSE: degrees = 90; mirror = true; break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL: degrees = 180; mirror = true; break;
                case ExifInterface.ORIENTATION_TRANSVERSE: degrees = 270; mirror = true; break;
                default: break;
            }
        } catch (Exception ignored) {
            /* not a JPEG: no camera turn */
        }
        if (degrees != 0 || mirror) {
            Matrix m = new Matrix();
            if (mirror) m.postScale(-1, 1);
            m.postRotate(degrees);
            Bitmap t = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (t != b) b.recycle();
            b = t;
        }
        /* fit inside KEEP_MAX exactly (inSampleSize only halves) */
        int longSide = Math.max(b.getWidth(), b.getHeight());
        if (longSide > KEEP_MAX) {
            float s = KEEP_MAX / (float) longSide;
            Bitmap t = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * s), Math.round(b.getHeight() * s), true);
            if (t != b) b.recycle();
            b = t;
        }
        return b;
    }

    private static void setSource(Bitmap b, boolean keepZoom) {
        source = b;
        showLook(keepZoom);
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
                Log.w(TAG, "reference: no memory for the look", ex);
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
            .putInt(PREF_VALUES, l.values).putBoolean(PREF_FLIP, l.flip).apply();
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

        /* the bar: the title (drag here), flip, tools, × */
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int barH = (int) (36 * dp);
        TextView title = text(a, a.getString(R.string.saipen_ref_title), 14, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding((int) (4 * dp), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, barH, 1));
        TextView flipTop = barButton(a, "⇋", R.string.saipen_ref_flip);
        bar.addView(flipTop, new LinearLayout.LayoutParams((int) (40 * dp), barH));
        TextView toolsButton = barButton(a, "◐", R.string.saipen_ref_tools);
        bar.addView(toolsButton, new LinearLayout.LayoutParams((int) (40 * dp), barH));
        TextView close = barButton(a, "×", R.string.saipen_ref_close);
        bar.addView(close, new LinearLayout.LayoutParams((int) (40 * dp), barH));
        box.addView(bar);

        /* the picture, ◢ in its corner */
        FrameLayout frame = new FrameLayout(a);
        GradientDrawable well = new GradientDrawable();
        well.setColor(Color.rgb(0x18, 0x18, 0x1B));
        well.setCornerRadius(8 * dp);
        frame.setBackground(well);
        frame.setClipToOutline(true);
        image = new RefImageView(a);
        image.setHint(a.getString(R.string.saipen_ref_empty));
        frame.addView(image, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView grip = text(a, "◢", 18, TEXT_DIM);
        grip.setGravity(Gravity.BOTTOM | Gravity.END);
        grip.setPadding(0, 0, (int) (3 * dp), 0);
        frame.addView(grip, new FrameLayout.LayoutParams((int) (40 * dp), (int) (40 * dp), Gravity.BOTTOM | Gravity.END));
        int w = (int) (prefs.getInt(PREF_W, DEFAULT_W_DP) * dp), h = (int) (prefs.getInt(PREF_H, DEFAULT_H_DP) * dp);
        final LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h);
        box.addView(frame, flp);

        /* the tools, folded away with ◐ */
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        tools = t;
        LinearLayout sources = new LinearLayout(a);
        sources.setOrientation(LinearLayout.HORIZONTAL);
        TextView paste = chip(a, dp, R.string.saipen_ref_paste);
        TextView open = chip(a, dp, R.string.saipen_ref_open);
        TextView recent = chip(a, dp, R.string.saipen_ref_recent);
        sources.addView(paste, chipParams(dp));
        sources.addView(open, chipParams(dp));
        sources.addView(recent, chipParams(dp));
        t.addView(sources, topMargin(dp, 8));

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
        TextView flip = chip(a, dp, R.string.saipen_ref_flip);
        TextView fit = chip(a, dp, R.string.saipen_ref_fit);
        looks.addView(grey, chipParams(dp));
        looks.addView(flip, chipParams(dp));
        looks.addView(fit, chipParams(dp));
        t.addView(looks, topMargin(dp, 6));

        TextView[] values = new TextView[2];
        SeekBar blur = slider(a, dp, t, R.string.saipen_ref_blur, values, 0);
        blur.setMax(RefLook.BLUR_MAX);
        SeekBar tones = slider(a, dp, t, R.string.saipen_ref_values, values, 1);
        /* 0 off, then 2..5: the bar's steps 0..4 */
        tones.setMax(RefLook.VALUES_MAX - 1);
        box.addView(t);
        t.setVisibility(prefs.getBoolean(PREF_TOOLS, true) ? View.VISIBLE : View.GONE);

        paintControls = () -> {
            blur.setProgress(look.blur);
            tones.setProgress(look.values == 0 ? 0 : look.values - 1);
            values[0].setText(look.blur == 0 ? a.getString(R.string.saipen_ref_off) : String.valueOf(look.blur));
            values[1].setText(look.values == 0 ? a.getString(R.string.saipen_ref_off)
                : a.getString(R.string.saipen_ref_tones, look.values));
            lightChip(grey, look.grey || look.values > 0, lit, dp);
            lightChip(flip, look.flip, lit, dp);
            flipTop.setTextColor(look.flip ? lit : TEXT_DIM);
            toolsButton.setTextColor(tools.getVisibility() == View.VISIBLE ? lit : TEXT_DIM);
            lightChip(recent, recentScroll.getVisibility() == View.VISIBLE, lit, dp);
        };
        paintControls.run();

        blur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) changeLook(look.withBlur(v));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        tones.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (user) changeLook(look.withValues(v == 0 ? 0 : v + 1));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        grey.setOnClickListener(v -> {
            /* values are grey anyway: B/W off takes them off too */
            if (look.values > 0) changeLook(look.withValues(0).withGrey(false));
            else changeLook(look.withGrey(!look.grey));
        });
        View.OnClickListener flipIt = v -> changeLook(look.withFlip(!look.flip));
        flip.setOnClickListener(flipIt);
        flipTop.setOnClickListener(flipIt);
        fit.setOnClickListener(v -> image.fitAgain());
        paste.setOnClickListener(v -> paste());
        open.setOnClickListener(v -> openFile());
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
        bar.setOnTouchListener(dragger(a, box, prefs));
        title.setOnTouchListener(dragger(a, box, prefs));
        grip.setOnTouchListener(resizer(a, box, flp, frame, prefs));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        root.addView(box, lp);
        box.post(() -> {
            box.setX(prefs.getFloat(PREF_X, DEFAULT_X) * Math.max(0, root.getWidth() - box.getWidth()));
            box.setY(prefs.getFloat(PREF_Y, DEFAULT_Y) * Math.max(0, root.getHeight() - box.getHeight()));
            keepInside(box);
        });
    }

    /** Recent: small pictures of those kept, the one shown first and lit;
     *  a tap shows one, a long press asks to remove it. */
    private static void fillRecent() {
        if (recentRow == null || recentScroll == null || recentScroll.getVisibility() != View.VISIBLE) return;
        final Activity a = activity;
        final float dp = a.getResources().getDisplayMetrics().density;
        final RefStore st = store;
        final LinearLayout row = recentRow;
        worker.execute(() -> {
            List<File> files = st.pictures();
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
                row.removeAllViews();
                for (int i = 0; i < files.size(); i++) {
                    final File f = files.get(i);
                    ImageView iv = new ImageView(a);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    if (thumbs[i] != null) iv.setImageBitmap(thumbs[i]);
                    GradientDrawable g = new GradientDrawable();
                    g.setCornerRadius(6 * dp);
                    g.setColor(CHIP_FILL);
                    if (i == 0) g.setStroke((int) (2 * dp), FloatingKeys.COLORS_LIT[0]);
                    iv.setBackground(g);
                    int pad = (int) (2 * dp);
                    iv.setPadding(pad, pad, pad, pad);
                    iv.setClipToOutline(true);
                    final boolean shown = i == 0;
                    iv.setOnClickListener(v -> {
                        if (shown) return;
                        st.pick(f, System.currentTimeMillis());
                        loadCurrent();
                    });
                    iv.setOnLongClickListener(v -> {
                        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
                            .setMessage(R.string.saipen_ref_remove_q)
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(R.string.saipen_ref_remove, (dlg, which) -> {
                                st.remove(f);
                                if (shown) {
                                    lookGen++;
                                    source = null;
                                    if (image != null) image.setBitmap(null, false);
                                    loadCurrent();
                                } else {
                                    fillRecent();
                                }
                            })
                            .show();
                        return true;
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px, px);
                    lp.setMarginEnd((int) (6 * dp));
                    row.addView(iv, lp);
                }
            });
        });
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
        g.setColor(BACK);
        g.setCornerRadius(12 * dp);
        if (chosen) g.setStroke((int) (2 * dp), FloatingKeys.COLORS_LIT[0]);
        panel.setBackground(g);
    }

    // --- small parts ---------------------------------------------------------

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
                        return true;
                    default:
                        return true;
                }
            }
        };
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
                        startH = frame.getHeight();
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int maxW = (int) (root.getWidth() - box.getX());
                        int maxH = (int) (root.getHeight() - box.getY() - (box.getHeight() - frame.getHeight()));
                        int nw = (int) Math.max(MIN_W_DP * dp, Math.min(maxW, startW + e.getRawX() - startRawX));
                        int nh = (int) Math.max(MIN_H_DP * dp, Math.min(maxH, startH + e.getRawY() - startRawY));
                        ViewGroup.LayoutParams lp = box.getLayoutParams();
                        lp.width = nw;
                        box.setLayoutParams(lp);
                        flp.height = nh;
                        frame.setLayoutParams(flp);
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        prefs.edit()
                            .putInt(PREF_W, Math.round(box.getLayoutParams().width / dp))
                            .putInt(PREF_H, Math.round(flp.height / dp))
                            .apply();
                        box.post(() -> savePlace(box, prefs));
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

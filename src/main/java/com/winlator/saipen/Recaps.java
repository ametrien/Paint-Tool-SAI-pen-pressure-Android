package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.DatePicker;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.winlator.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * The recaps on SAI Pen's screen: made by themselves when due
 * (RecapSchedule), the start screen's card for a new one, Stats > Your
 * recaps, and More > Make a recap now. The numbers come from RecapBuilder,
 * the cards from RecapDialog, the kept ones from RecapStore.
 */
final class Recaps {
    private Recaps() {}

    private static final String TAG = "SaiPen";
    static final String PREF_MONTHLY = "recap_monthly", PREF_YEARLY = "recap_yearly",
                        PREF_MONTH_CHECKED = "recap_month_checked", PREF_YEAR_CHECKED = "recap_year_checked",
                        PREF_CARD = "recap_card", PREF_CARD_CLOSED = "recap_card_closed";

    /** Everything RecapBuilder needs, read from the files (not on the screen's thread). */
    static RecapBuilder.Sources sources(Context c) {
        RecapBuilder.Sources s = new RecapBuilder.Sources();
        File files = c.getFilesDir();
        s.zone = ZoneId.systemDefault();
        s.days = DrawingStats.load(new File(files, DrawingStats.FILE)).days();
        try {
            s.canvases = CanvasTime.load(new File(files, CanvasTime.FILE)).all();
        }
        catch (RuntimeException e) {
            Log.w(TAG, "recap: no time per drawing", e);
        }
        try {
            Map<String, List<Long>> t = new HashMap<>();
            for (DrawingLibrary.Drawing d : TimelapseShelf.load().drawings) {
                List<Long> starts = new ArrayList<>();
                for (DrawingLibrary.Piece p : d.pieces) starts.add(p.startedAt);
                t.put(d.id, starts);
            }
            s.timelapses = t;
        }
        catch (RuntimeException e) {
            Log.w(TAG, "recap: no timelapses", e);
        }
        s.brushAdds = BrushAdds.load(new File(files, BrushAdds.FILE));
        try {
            File settings = SaiPenSetup.settingsFolder();
            if (BrushImport.hasSaiSettings(settings)) s.brushesInSai = BrushAdds.fromFolders(BrushImport.count(settings));
        }
        catch (RuntimeException e) {
            Log.w(TAG, "recap: no brush counts", e);
        }
        return s;
    }

    /**
     * Makes the recaps due today (not on the screen's thread) and says which
     * one the start screen's card shows, or null for no card.
     */
    static Recap due(Context c, SharedPreferences prefs, LocalDate today) {
        RecapStore store = new RecapStore(c.getFilesDir());
        RecapBuilder.Sources s = null;
        int y = RecapSchedule.yearDue(today, prefs.getInt(PREF_YEAR_CHECKED, 0));
        boolean yearly = prefs.getBoolean(PREF_YEARLY, true);
        YearMonth m = RecapSchedule.monthDue(today, prefs.getString(PREF_MONTH_CHECKED, null));
        if (m != null) {
            if (prefs.getBoolean(PREF_MONTHLY, true) && !store.has(m.toString())
                && !(yearly && RecapSchedule.monthLeftForYear(m, y))) {
                s = sources(c);
                Recap r = RecapBuilder.month(s, m);
                if (RecapSchedule.monthWorth(r)) keep(c, prefs, store, r, true);
            }
            prefs.edit().putString(PREF_MONTH_CHECKED, m.toString()).apply();
        }
        if (y > 0) {
            if (yearly && !store.has(String.valueOf(y))) {
                if (s == null) s = sources(c);
                Recap r = RecapBuilder.year(s, y);
                /* everyone gets it on 1 January; too little drawing just says so */
                r.thin = !RecapSchedule.yearWorth(r, s.days);
                keep(c, prefs, store, r, true);
            }
            prefs.edit().putInt(PREF_YEAR_CHECKED, y).apply();
        }
        String id = prefs.getString(PREF_CARD, null);
        if (id == null || id.equals(prefs.getString(PREF_CARD_CLOSED, null))) return null;
        Recap r = store.load(id);
        if (r == null || today.isAfter(RecapSchedule.cardUntil(r))) return null;
        return r;
    }

    /**
     * Whether a year's recap is still to be seen: due and not made yet, or
     * made and its card not opened. Then SAI Pen does not start SAI by
     * itself (Start SAI right away) this once. Only prefs: cheap, on any thread.
     */
    static boolean yearRecapWaiting(SharedPreferences prefs, LocalDate today) {
        if (!prefs.getBoolean(PREF_YEARLY, true)) return false;
        if (RecapSchedule.yearDue(today, prefs.getInt(PREF_YEAR_CHECKED, 0)) > 0) return true;
        String card = prefs.getString(PREF_CARD, null);
        return card != null && card.equals(String.valueOf(today.getYear() - 1)) && today.getMonthValue() == 1
            && !card.equals(prefs.getString(PREF_CARD_CLOSED, null));
    }

    /** Saves a recap and, with pictures on, its pictures; `card` makes it the start screen's card. */
    private static void keep(Context c, SharedPreferences prefs, RecapStore store, Recap r, boolean card) {
        r.madeAt = System.currentTimeMillis();
        if (!store.save(r)) return;
        if (picturesOn(prefs)) savePics(store, r, livePictures(c, prefs, r));
        if (card) prefs.edit().putString(PREF_CARD, r.id()).apply();
    }

    /** The start screen's card was opened or closed: not shown again. */
    static void cardDone(SharedPreferences prefs, Recap r) {
        prefs.edit().putString(PREF_CARD_CLOSED, r.id()).apply();
    }

    /* ---- pictures (PictureDiary): only after a yes ---- */

    /** "on" or "off"; missing: not asked yet. */
    static final String PREF_PICTURES = "recap_pictures";
    /** The top drawing's picture; the mosaic's are smaller. */
    static final int COVER_PX = 540, PIC_PX = 360;

    /** The mosaic's picture size for `n` pictures: full up to
     *  Recap.FULL_SIZE_PICS, then smaller, so many drawings still fit in memory. */
    static int picPx(int n) {
        if (n <= Recap.FULL_SIZE_PICS) return PIC_PX;
        return Math.max(120, (int) (PIC_PX * Math.sqrt(Recap.FULL_SIZE_PICS / (double) n)));
    }

    /** A saved picture, read no larger than about `px`. */
    private static Bitmap decode(File f, int px) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= px) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getPath(), o);
    }

    /** Pictures are made on their own thread, only while SAI Pen's screen
     *  is shown (never while SAI draws, as BrowseThumbs): paused stops them. */
    private static final java.util.concurrent.ExecutorService DIARY = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "saipen-pictures");
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static volatile boolean diaryPaused;

    /** SAI Pen's screen is shown: pictures for the drawings drawn on since. */
    static void resumeDiary(Context c, SharedPreferences prefs) {
        diaryPaused = false;
        if (!picturesOn(prefs)) return;
        Context app = c.getApplicationContext();
        DIARY.execute(() -> {
            try {
                updateDiary(app, prefs);
            }
            catch (RuntimeException e) {
                Log.w(TAG, "pictures: not made", e);
            }
        });
    }

    /** SAI Pen's screen is hidden (SAI may be drawing): no pictures now. */
    static void pauseDiary() {
        diaryPaused = true;
    }

    static boolean picturesOn(SharedPreferences prefs) {
        return "on".equals(prefs.getString(PREF_PICTURES, null));
    }

    private static File fileOf(SharedPreferences prefs, String key) {
        if (CanvasTime.isOutside(key)) {
            String path = CanvasTime.pathOf(key, CanvasTime.drives(prefs.getString(CanvasTime.PREF_DRIVES, null)));
            return path == null ? null : new File(path);
        }
        return new File(SaiPenSetup.drawingsFolder(), key);
    }

    /**
     * Keeps the pictures up to date (not on the screen's thread): for each
     * drawing drawn on since its picture was made, a new small one from its
     * file. Only with pictures on; a drawing whose file is gone keeps the
     * picture it has.
     */
    private static void updateDiary(Context c, SharedPreferences prefs) {
        if (!picturesOn(prefs)) return;
        PictureDiary diary = new PictureDiary(c.getFilesDir());
        Map<String, CanvasTime.Canvas> canvases;
        try {
            canvases = CanvasTime.load(new File(c.getFilesDir(), CanvasTime.FILE)).all();
        }
        catch (RuntimeException e) {
            Log.w(TAG, "pictures: no time per drawing", e);
            return;
        }
        int made = 0;
        for (String key : diary.due(canvases, Integer.MAX_VALUE)) {
            if (made >= PictureDiary.PER_RUN || diaryPaused || !picturesOn(prefs)) break;
            long first = canvases.get(key).first;
            File f = fileOf(prefs, key);
            if (f == null || !f.isFile()) continue;
            File pic = diary.picture(first);
            if (pic.isFile() && f.lastModified() <= pic.lastModified()) {
                pic.setLastModified(System.currentTimeMillis());   /* not saved since: the picture is still right */
                continue;
            }
            Bitmap b = SaiLauncherActivity.thumbnail(f, PIC_PX);
            if (b == null) continue;
            if (writeJpeg(b, diary.temp(first), pic)) made++;
            b.recycle();
        }
    }

    private static boolean writeJpeg(Bitmap b, File tmp, File to) {
        try (FileOutputStream os = new FileOutputStream(tmp)) {
            b.compress(Bitmap.CompressFormat.JPEG, 85, os);
        }
        catch (IOException e) {
            tmp.delete();
            Log.w(TAG, "pictures: not saved", e);
            return false;
        }
        if (tmp.renameTo(to)) return true;
        tmp.delete();
        return false;
    }

    /**
     * The recap's pictures, by first stroke, from what is there now: the
     * drawing's file if it is still there, else (pictures on) its saved
     * picture. Hidden ones never.
     */
    private static Map<Long, Bitmap> livePictures(Context c, SharedPreferences prefs, Recap r) {
        Map<Long, Bitmap> out = new HashMap<>();
        PictureDiary diary = new PictureDiary(c.getFilesDir());
        java.util.Set<Long> hidden = diary.hidden();
        boolean on = picturesOn(prefs);
        String topKey = r.top.isEmpty() ? null : r.top.get(0).key;
        int px = picPx(r.pics.size());
        for (Recap.Pic p : r.pics) {
            if (hidden.contains(p.first) || out.containsKey(p.first)) continue;
            Bitmap b = null;
            File f = fileOf(prefs, p.key);
            boolean top = p.key.equals(topKey);
            if (f != null && f.isFile()) b = SaiLauncherActivity.thumbnail(f, top ? COVER_PX : px);
            if (b == null && on && diary.has(p.first)) b = decode(diary.picture(p.first), top ? PIC_PX : px);
            if (b != null) out.put(p.first, b);
        }
        return out;
    }

    private static void savePics(RecapStore store, Recap r, Map<Long, Bitmap> pics) {
        for (Map.Entry<Long, Bitmap> e : pics.entrySet()) {
            File to = store.pic(r.id(), e.getKey());
            writeJpeg(e.getValue(), new File(to.getPath() + ".new"), to);
        }
    }

    /** A kept recap's pictures: its own copies (pictures on), and for the
     *  rest whatever is there now. */
    private static Map<Long, Bitmap> keptPictures(Context c, SharedPreferences prefs, RecapStore store, Recap r) {
        Map<Long, Bitmap> out = new HashMap<>();
        java.util.Set<Long> hidden = new PictureDiary(c.getFilesDir()).hidden();
        if (picturesOn(prefs)) {
            int px = picPx(r.pics.size());
            String topKey = r.top.isEmpty() ? null : r.top.get(0).key;
            for (Recap.Pic p : r.pics) {
                File f = store.pic(r.id(), p.first);
                if (hidden.contains(p.first) || !f.isFile()) continue;
                Bitmap b = decode(f, p.key.equals(topKey) ? COVER_PX : px);
                if (b != null) out.put(p.first, b);
            }
        }
        for (Map.Entry<Long, Bitmap> e : livePictures(c, prefs, r).entrySet()) out.putIfAbsent(e.getKey(), e.getValue());
        return out;
    }

    /** A recap kept before pictures were asked about: its top drawing's picture. */
    private static Bitmap legacyCover(SharedPreferences prefs, RecapStore store, Recap r) {
        File f = store.cover(r.id());
        return picturesOn(prefs) && f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    /** "Hide this picture" in a recap: from now on, in every recap. */
    static RecapDialog.Hider hider(Context c, Executor worker) {
        PictureDiary diary = new PictureDiary(c.getFilesDir());
        RecapStore store = new RecapStore(c.getFilesDir());
        return first -> DIARY.execute(() -> {
            diary.hide(first);
            store.deletePics(first);
        });
    }

    /** Turns pictures on (after the yes) and makes the first ones. */
    static void picturesYes(Context c, SharedPreferences prefs, Executor worker) {
        prefs.edit().putString(PREF_PICTURES, "on").apply();
        resumeDiary(c, prefs);
    }

    /** Turns pictures off and deletes every one of them. */
    static void picturesNo(Context c, SharedPreferences prefs, Executor worker) {
        prefs.edit().putString(PREF_PICTURES, "off").apply();
        DIARY.execute(() -> {
            new PictureDiary(c.getFilesDir()).clear();
            new RecapStore(c.getFilesDir()).deleteAllPics();
        });
    }

    /**
     * The question, asked once after the first recap someone watches (or
     * from More's switch): may SAI Pen keep small pictures of their
     * drawings? Plainly said that they stay on the device. `answered` gets
     * true for yes, false for no, null for neither (dialog closed).
     */
    static void askPictures(Activity a, SharedPreferences prefs, Executor worker, java.util.function.Consumer<Boolean> answered) {
        boolean[] done = {false};
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setTitle(R.string.saipen_recap_pics_q)
            .setMessage(R.string.saipen_recap_pics_body)
            .setPositiveButton(R.string.saipen_recap_pics_yes, (d, w) -> {
                done[0] = true;
                picturesYes(a, prefs, worker);
                if (answered != null) answered.accept(true);
            })
            .setNegativeButton(R.string.saipen_recap_pics_no, (d, w) -> {
                done[0] = true;
                prefs.edit().putString(PREF_PICTURES, "off").apply();
                if (answered != null) answered.accept(false);
            })
            .setOnDismissListener(d -> {
                if (!done[0] && answered != null) answered.accept(null);
            })
            .show();
    }

    /** On the start screen: the question, once, if never asked and nothing
     *  else (What's new, a dialog) is in front. */
    static void askPicturesOnce(Activity a, SharedPreferences prefs, Executor worker) {
        if (a.isFinishing() || prefs.contains(PREF_PICTURES) || !a.hasWindowFocus()) return;
        askPictures(a, prefs, worker, null);
    }

    /** After a recap closes: the question, once, if never asked. */
    private static Runnable afterClose(Activity a, SharedPreferences prefs, Executor worker) {
        return () -> {
            if (a.isFinishing() || prefs.contains(PREF_PICTURES)) return;
            askPictures(a, prefs, worker, null);
        };
    }

    /* ---- opening one ---- */

    /** A kept recap, with its pictures. */
    static void open(Activity a, SharedPreferences prefs, Executor worker, Handler ui, Recap r) {
        RecapStore store = new RecapStore(a.getFilesDir());
        worker.execute(() -> {
            Map<Long, Bitmap> pics = keptPictures(a, prefs, store, r);
            Bitmap legacy = legacyCover(prefs, store, r);
            ui.post(() -> {
                if (!a.isFinishing())
                    RecapDialog.show(a, r, pics, legacy, null, hider(a, worker), afterClose(a, prefs, worker));
            });
        });
    }

    /* ---- Make a recap now ---- */

    static void makeNow(Activity a, SharedPreferences prefs, Executor worker, Handler ui) {
        String[] choices = {
            a.getString(R.string.saipen_recap_this_month), a.getString(R.string.saipen_recap_this_year),
            a.getString(R.string.saipen_recap_last_7), a.getString(R.string.saipen_recap_last_30),
            a.getString(R.string.saipen_recap_range), a.getString(R.string.saipen_recap_everything)};
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME).setTitle(R.string.saipen_recap_pick)
            .setItems(choices, (d, which) -> worker.execute(() -> {
                RecapBuilder.Sources s = sources(a);
                LocalDate today = LocalDate.now();
                ui.post(() -> {
                    if (a.isFinishing()) return;
                    switch (which) {
                        case 0: made(a, prefs, worker, ui, s, Recap.Kind.CUSTOM, today.withDayOfMonth(1), today); break;
                        case 1: made(a, prefs, worker, ui, s, Recap.Kind.CUSTOM, today.withDayOfYear(1), today); break;
                        case 2: made(a, prefs, worker, ui, s, Recap.Kind.CUSTOM, today.minusDays(6), today); break;
                        case 3: made(a, prefs, worker, ui, s, Recap.Kind.CUSTOM, today.minusDays(29), today); break;
                        case 4: pickRange(a, prefs, worker, ui, s, today); break;
                        default: {
                            LocalDate first = RecapBuilder.firstDay(s);
                            made(a, prefs, worker, ui, s, Recap.Kind.ALL, first == null ? today : first, today);
                        }
                    }
                });
            }))
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private static void pickRange(Activity a, SharedPreferences prefs, Executor worker, Handler ui,
                                  RecapBuilder.Sources s, LocalDate today) {
        LocalDate first = RecapBuilder.firstDay(s);
        long min = (first == null ? today : first).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long max = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        DatePicker from = picker(a, min, max, today.withDayOfMonth(1).isBefore(first == null ? today : first)
            ? (first == null ? today : first) : today.withDayOfMonth(1));
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME).setTitle(R.string.saipen_recap_from).setView(from)
            .setPositiveButton(R.string.saipen_recap_next, (d, w) -> {
                LocalDate f = LocalDate.of(from.getYear(), from.getMonth() + 1, from.getDayOfMonth());
                long fMs = f.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                DatePicker to = picker(a, fMs, max, today);
                new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME).setTitle(R.string.saipen_recap_to).setView(to)
                    .setPositiveButton(R.string.saipen_recap_make, (d2, w2) -> made(a, prefs, worker, ui, s, Recap.Kind.CUSTOM, f,
                        LocalDate.of(to.getYear(), to.getMonth() + 1, to.getDayOfMonth())))
                    .setNegativeButton(android.R.string.cancel, null).show();
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private static DatePicker picker(Activity a, long min, long max, LocalDate at) {
        DatePicker p = new DatePicker(a);
        p.setMinDate(min);
        p.setMaxDate(max);
        p.updateDate(at.getYear(), at.getMonthValue() - 1, at.getDayOfMonth());
        return p;
    }

    /** Builds one by hand and shows it; Keep puts it into Your recaps. */
    private static void made(Activity a, SharedPreferences prefs, Executor worker, Handler ui, RecapBuilder.Sources s,
                             Recap.Kind kind, LocalDate from, LocalDate to) {
        worker.execute(() -> {
            Recap r = RecapBuilder.build(s, kind, from, to);
            r.madeAt = System.currentTimeMillis();
            Map<Long, Bitmap> pics = livePictures(a, prefs, r);
            ui.post(() -> {
                if (a.isFinishing()) return;
                RecapDialog.Keeper keeper = r.isEmpty() ? null : (rec, done) -> worker.execute(() -> {
                    RecapStore store = new RecapStore(a.getFilesDir());
                    keep(a, prefs, store, rec, false);
                    ui.post(done);
                });
                RecapDialog.show(a, r, pics, null, keeper, hider(a, worker), afterClose(a, prefs, worker));
            });
        });
    }

    /* ---- Stats > Your recaps ---- */

    static void showList(Activity a, SharedPreferences prefs, Executor worker, Handler ui) {
        RecapStore store = new RecapStore(a.getFilesDir());
        worker.execute(() -> {
            List<Recap> list = store.list();
            ui.post(() -> {
                if (!a.isFinishing()) listDialog(a, prefs, worker, ui, store, list);
            });
        });
    }

    private static void listDialog(Activity a, SharedPreferences prefs, Executor worker, Handler ui, RecapStore store, List<Recap> list) {
        float dp = a.getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        ScrollView scroll = new ScrollView(a);
        scroll.setBackgroundColor(RecapDialog.BG);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(px(dp, 20), px(dp, 16), px(dp, 20), px(dp, 24));
        scroll.addView(root);

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(a, a.getString(R.string.saipen_recaps), 24, true, RecapDialog.TEXT);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = text(a, a.getString(R.string.saipen_close), 15, true, RecapDialog.TEXT);
        close.setBackground(round(RecapDialog.SURFACE, 18 * dp));
        close.setPadding(px(dp, 16), px(dp, 8), px(dp, 16), px(dp, 8));
        close.setOnClickListener(v -> dialog.dismiss());
        head.addView(close);
        root.addView(head);

        if (list.isEmpty()) {
            TextView none = text(a, a.getString(R.string.saipen_recaps_none), 15, false, RecapDialog.TEXT2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = px(dp, 20);
            root.addView(none, lp);
        }
        for (Recap r : list) {
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(round(RecapDialog.SURFACE, 14 * dp));
            row.setPadding(px(dp, 16), px(dp, 12), px(dp, 16), px(dp, 12));
            TextView name = text(a, RecapDialog.title(a, r), 17, true, RecapDialog.TEXT);
            name.setMaxLines(1);
            name.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(name);
            String sub = RecapDialog.duration(a, r.seconds);
            if (!r.top.isEmpty()) sub += " · " + r.top.get(0).name;
            TextView s = text(a, sub, 14, false, RecapDialog.TEXT2);
            s.setMaxLines(1);
            s.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(s);
            row.setOnClickListener(v -> open(a, prefs, worker, ui, r));
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME).setTitle(RecapDialog.title(a, r))
                    .setMessage(R.string.saipen_recap_delete_q)
                    .setPositiveButton(R.string.saipen_recap_delete, (d, w) -> worker.execute(() -> {
                        store.delete(r.id());
                        ui.post(() -> row.setVisibility(View.GONE));
                    }))
                    .setNegativeButton(android.R.string.cancel, null).show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = px(dp, 10);
            root.addView(row, lp);
        }
        dialog.setContentView(scroll);
        dialog.show();
    }

    private static TextView text(Context c, String s, int sp, boolean bold, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private static GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private static int px(float dp, int v) {
        return Math.round(v * dp);
    }
}

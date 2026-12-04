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
    static final int COVER_PX = 540;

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
        YearMonth m = RecapSchedule.monthDue(today, prefs.getString(PREF_MONTH_CHECKED, null));
        if (m != null) {
            if (prefs.getBoolean(PREF_MONTHLY, true) && !store.has(m.toString())) {
                s = sources(c);
                Recap r = RecapBuilder.month(s, m);
                if (RecapSchedule.monthWorth(r)) keep(c, prefs, store, r, true);
            }
            prefs.edit().putString(PREF_MONTH_CHECKED, m.toString()).apply();
        }
        int y = RecapSchedule.yearDue(today, prefs.getInt(PREF_YEAR_CHECKED, 0));
        if (y > 0) {
            if (prefs.getBoolean(PREF_YEARLY, true) && !store.has(String.valueOf(y))) {
                if (s == null) s = sources(c);
                Recap r = RecapBuilder.year(s, y);
                if (RecapSchedule.yearWorth(r, s.days)) keep(c, prefs, store, r, true);
            }
            prefs.edit().putInt(PREF_YEAR_CHECKED, y).apply();
        }
        String id = prefs.getString(PREF_CARD, null);
        if (id == null || id.equals(prefs.getString(PREF_CARD_CLOSED, null))) return null;
        Recap r = store.load(id);
        if (r == null || today.isAfter(RecapSchedule.cardUntil(r))) return null;
        return r;
    }

    /** Saves a recap and its cover; `card` makes it the start screen's card. */
    private static void keep(Context c, SharedPreferences prefs, RecapStore store, Recap r, boolean card) {
        r.madeAt = System.currentTimeMillis();
        if (!store.save(r)) return;
        saveCover(c, prefs, store, r);
        if (card) prefs.edit().putString(PREF_CARD, r.id()).apply();
    }

    /** The start screen's card was opened or closed: not shown again. */
    static void cardDone(SharedPreferences prefs, Recap r) {
        prefs.edit().putString(PREF_CARD_CLOSED, r.id()).apply();
    }

    /* ---- the top drawing's picture ---- */

    private static File fileOf(SharedPreferences prefs, String key) {
        if (CanvasTime.isOutside(key)) {
            String path = CanvasTime.pathOf(key, CanvasTime.drives(prefs.getString(CanvasTime.PREF_DRIVES, null)));
            return path == null ? null : new File(path);
        }
        return new File(SaiPenSetup.drawingsFolder(), key);
    }

    private static Bitmap freshCover(SharedPreferences prefs, Recap r) {
        if (r.top.isEmpty()) return null;
        File f = fileOf(prefs, r.top.get(0).key);
        return f == null || !f.isFile() ? null : SaiLauncherActivity.thumbnail(f, COVER_PX);
    }

    private static void saveCover(Context c, SharedPreferences prefs, RecapStore store, Recap r) {
        Bitmap b = freshCover(prefs, r);
        if (b == null) return;
        try (FileOutputStream os = new FileOutputStream(store.cover(r.id()))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, os);
        }
        catch (IOException e) {
            Log.w(TAG, "recap: cover not saved", e);
        }
    }

    private static Bitmap savedCover(RecapStore store, Recap r) {
        File f = store.cover(r.id());
        return f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    /* ---- opening one ---- */

    /** A kept recap, with its saved cover. */
    static void open(Activity a, Executor worker, Handler ui, Recap r) {
        RecapStore store = new RecapStore(a.getFilesDir());
        worker.execute(() -> {
            Bitmap cover = savedCover(store, r);
            ui.post(() -> {
                if (!a.isFinishing()) RecapDialog.show(a, r, cover, null);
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
            Bitmap cover = freshCover(prefs, r);
            ui.post(() -> {
                if (a.isFinishing()) return;
                RecapDialog.Keeper keeper = r.isEmpty() ? null : (rec, done) -> worker.execute(() -> {
                    RecapStore store = new RecapStore(a.getFilesDir());
                    keep(a, prefs, store, rec, false);
                    ui.post(done);
                });
                RecapDialog.show(a, r, cover, keeper);
            });
        });
    }

    /* ---- Stats > Your recaps ---- */

    static void showList(Activity a, Executor worker, Handler ui) {
        RecapStore store = new RecapStore(a.getFilesDir());
        worker.execute(() -> {
            List<Recap> list = store.list();
            ui.post(() -> {
                if (!a.isFinishing()) listDialog(a, worker, ui, store, list);
            });
        });
    }

    private static void listDialog(Activity a, Executor worker, Handler ui, RecapStore store, List<Recap> list) {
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
            name.setSingleLine();
            name.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(name);
            String sub = RecapDialog.duration(a, r.seconds);
            if (!r.top.isEmpty()) sub += " · " + r.top.get(0).name;
            TextView s = text(a, sub, 14, false, RecapDialog.TEXT2);
            s.setSingleLine();
            s.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(s);
            row.setOnClickListener(v -> open(a, worker, ui, r));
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

package com.winlator.saipen;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.winlator.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * A recap's cards, one at a time over the whole screen, like stories: a tap
 * on the right two thirds goes on, on the left third goes back. The last
 * card sums it up, with Share (a story-sized picture) and, for a recap made
 * by hand, Keep.
 *
 * The look is SAI Pen's own: dark, with the one blue accent (menu tiles).
 */
final class RecapDialog {
    /** Keeps a recap made by hand in Your recaps; `done` runs on the screen's thread. */
    interface Keeper { void keep(Recap r, Runnable done); }

    /** "Hide this picture": the drawing whose first stroke was `first`, in every recap. */
    interface Hider { void hide(long first); }

    static final int BG = 0xFF1B1E21, BG_TOP = 0xFF0B3D5E, SURFACE = 0xFF2D3238, TEXT = 0xFFFAFAFA,
                     TEXT2 = 0xFFB4BCC4, ACCENT = 0xFF0288D1, ACCENT_LIGHT = 0xFF4FC3F7;

    private final Activity a;
    private final Recap r;
    /** The drawings' pictures by first stroke (Recap.Pic); hidden ones taken out. */
    private final java.util.Map<Long, Bitmap> pics;
    /** The top drawing's picture of a recap kept before pictures were asked about. */
    private Bitmap legacyCover;
    private Keeper keeper;
    private final Hider hider;
    private final Runnable closed;
    private final Locale loc;
    private final float dp;
    private final List<Supplier<View>> cards = new ArrayList<>();
    private Dialog dialog;
    private ScrollView stage;
    private LinearLayout progress;
    private int at;
    private float downX;
    /** Hiding several pictures: on after a long press in the mosaic. */
    private boolean selecting;
    private final java.util.LinkedHashSet<Long> chosen = new java.util.LinkedHashSet<>();
    /** The mosaic scrolls down by itself once each time its card comes up. */
    private boolean scrolledOnce;
    private int mosaicY;
    /** Kinds of file left out of the mosaic (".png" exports, say); all shown at first. */
    static final String PREF_HIDDEN_KINDS = "recap_hidden_kinds";

    static void show(Activity a, Recap r, java.util.Map<Long, Bitmap> pics, Bitmap legacyCover,
                     Keeper keeper, Hider hider, Runnable closed) {
        new RecapDialog(a, r, pics, legacyCover, keeper, hider, closed).open();
    }

    private RecapDialog(Activity a, Recap r, java.util.Map<Long, Bitmap> pics, Bitmap legacyCover,
                        Keeper keeper, Hider hider, Runnable closed) {
        this.a = a;
        this.r = r;
        this.pics = new java.util.HashMap<>(pics == null ? java.util.Collections.emptyMap() : pics);
        this.legacyCover = legacyCover;
        this.keeper = keeper;
        this.hider = hider;
        this.closed = closed;
        loc = locale(a);
        dp = a.getResources().getDisplayMetrics().density;
    }

    /* ---- the window ---- */

    private void open() {
        plan();
        dialog = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        FrameLayout root = new FrameLayout(a);
        root.setBackground(background());
        stage = new ScrollView(a);
        stage.setFillViewport(true);
        root.addView(stage, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(12), dp(8), 0);
        progress = new LinearLayout(a);
        progress.setOrientation(LinearLayout.HORIZONTAL);
        top.addView(progress, new LinearLayout.LayoutParams(0, dp(4), 1f));
        TextView close = text("✕", 20, false, TEXT);
        close.setPadding(dp(14), dp(6), dp(10), dp(6));
        close.setContentDescription(a.getString(R.string.saipen_close));
        close.setOnClickListener(v -> dialog.dismiss());
        top.addView(close);
        root.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        dialog.setContentView(root);
        if (dialog.getWindow() != null) dialog.getWindow().setFormat(android.graphics.PixelFormat.RGBA_8888);
        if (closed != null) dialog.setOnDismissListener(d -> closed.run());
        show(0);
        dialog.show();
    }

    private void show(int i) {
        int to = Math.max(0, Math.min(cards.size() - 1, i));
        if (to != at) {
            selecting = false;
            chosen.clear();
            scrolledOnce = false;
            mosaicY = 0;
        }
        at = to;
        stage.removeAllViews();
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(28), dp(56), dp(28), dp(32));
        page.setClickable(true);
        page.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) downX = e.getX();
            return false;
        });
        page.setOnClickListener(v -> {
            if (downX < v.getWidth() / 3f) show(at - 1);
            else if (at < cards.size() - 1) show(at + 1);
        });
        View card = cards.get(at).get();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.min(dp(520), a.getResources().getDisplayMetrics().widthPixels - dp(56)), -2);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(card, lp);
        stage.addView(page, new ViewGroup.LayoutParams(-1, -1));
        progress.removeAllViews();
        for (int k = 0; k < cards.size(); k++) {
            View seg = new View(a);
            seg.setBackground(round(k <= at ? TEXT : 0x55FFFFFF, 2));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, -1, 1f);
            sp.setMarginEnd(dp(4));
            progress.addView(seg, sp);
        }
    }

    /* ---- which cards ---- */

    private void plan() {
        cards.clear();
        if (r.isEmpty()) {
            cards.add(this::emptyCard);
            return;
        }
        if (r.thin) {
            cards.add(this::thinCard);
            return;
        }
        cards.add(this::timeCard);
        cards.add(this::strokesCard);
        if (!r.isShort() && r.streak >= 2) cards.add(this::streakCard);
        if (!r.top.isEmpty()) cards.add(this::topCard);
        if (!r.awards.isEmpty()) cards.add(this::awardsCard);
        if (r.isShort() && r.bestDay != null) cards.add(this::bestDayCard);
        if (!r.isShort() && r.when != null) cards.add(this::whenCard);
        if (!r.isShort() && r.bars.size() >= 2) cards.add(this::barsCard);
        /* up to 3 are on the podium already: the list only when there are more */
        if (!r.isShort() && r.top.size() >= 4) cards.add(this::topListCard);
        if (mosaicCount() >= MOSAIC_MIN) cards.add(this::mosaicCard);
        if (!r.isShort() && (r.newDrawings > 0 || r.timelapseDrawings > 0)) cards.add(this::newCard);
        if (!r.isShort() && r.brushesInSai != null && sum(r.brushesInSai) > 0) cards.add(this::collectionCard);
        cards.add(() -> summary(false));
    }

    private View emptyCard() {
        LinearLayout c = column();
        c.addView(label(title(a, r)));
        c.addView(big(a.getString(R.string.saipen_recap_empty, date(r.from), date(r.to)), 28));
        c.addView(sub(a.getString(R.string.saipen_recap_empty_sub)));
        return c;
    }

    /** A year with too little drawing: it just says so (owner, 2026-12-05). */
    private View thinCard() {
        LinearLayout c = column();
        c.addView(label(title(a, r)));
        c.addView(big(a.getString(R.string.saipen_recap_thin, r.from.getYear()), 28), mt(10));
        c.addView(sub(a.getString(R.string.saipen_recap_thin_drew, duration(a, r.seconds))), mt(10));
        c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_on_days, r.days, r.days)));
        c.addView(note(a.getString(R.string.saipen_recap_thin_hint)), mt(24));
        return c;
    }

    private View timeCard() {
        LinearLayout c = column();
        c.addView(label(title(a, r)));
        c.addView(small(a.getString(R.string.saipen_recap_drew_for)), mt(18));
        c.addView(big(duration(a, r.seconds), 52));
        c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_on_days, r.days, r.days)));
        int whole = (int) (r.seconds / 86400);
        if (whole >= 1) c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_full_days, whole, whole)), mt(12));
        c.addView(hint(), mt(36));
        return c;
    }

    private View strokesCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_strokes)));
        c.addView(big(num(r.strokes), 56), mt(8));
        if (r.days > 0) c.addView(sub(a.getString(R.string.saipen_recap_strokes_a_day, num(Math.round((float) r.strokes / r.days)))));
        if (r.longestSession >= 60) c.addView(sub(a.getString(R.string.saipen_recap_longest_session, duration(a, r.longestSession))), mt(12));
        return c;
    }

    private View streakCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_streak)));
        c.addView(big(a.getResources().getQuantityString(R.plurals.saipen_days, r.streak, r.streak), 52), mt(8));
        if (r.streakFrom != null) c.addView(sub(a.getString(R.string.saipen_recap_streak_from, date(r.streakFrom))));
        return c;
    }

    private View topCard() {
        Recap.Top t = r.top.get(0);
        LinearLayout c = column();
        c.addView(label(a.getString(r.kind == Recap.Kind.MONTH ? R.string.saipen_recap_top_month
            : r.kind == Recap.Kind.YEAR ? R.string.saipen_recap_top_year : R.string.saipen_recap_top_other)));
        if (r.top.size() >= 2) {
            c.addView(podium(), full(20));
            if (r.perDrawingSince != null) c.addView(note(a.getString(R.string.saipen_recap_since, date(r.perDrawingSince))), mt(12));
            return c;
        }
        Bitmap cover = cover();
        if (cover != null) {
            ImageView img = new ImageView(a);
            img.setImageBitmap(cover);
            img.setAdjustViewBounds(true);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setMaxHeight(dp(260));
            img.setBackground(round(0xFF000000, 14));
            img.setClipToOutline(true);
            hideOnLongPress(img, r.firstOf(t.key));
            c.addView(img, mt(16));
        }
        TextView name = big(t.name, 34);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(name, mt(14));
        c.addView(sub(duration(a, t.seconds) + " · " + a.getResources().getQuantityString(R.plurals.saipen_recap_on_days, t.days, t.days)));
        if (r.perDrawingSince != null) c.addView(note(a.getString(R.string.saipen_recap_since, date(r.perDrawingSince))), mt(12));
        return c;
    }

    /** The top 3 like at the Olympics: 2nd on the left, 1st in the middle
     *  and highest, 3rd on the right; each with its picture, name and time. */
    private View podium() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int[] order = r.top.size() >= 3 ? new int[] {1, 0, 2} : new int[] {1, 0};
        for (int place : order) {
            Recap.Top t = r.top.get(place);
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            int pic = place == 0 ? 132 : 100;
            long first = r.firstOf(t.key);
            Bitmap b = place == 0 ? cover() : first > 0 ? pics.get(first) : null;
            if (b != null) {
                ImageView img = new ImageView(a);
                img.setImageBitmap(b);
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                img.setBackground(round(0xFF000000, 12));
                img.setClipToOutline(true);
                img.setContentDescription(t.name);
                hideOnLongPress(img, first);
                col.addView(img, new LinearLayout.LayoutParams(dp(pic), dp(pic)));
            }
            TextView name = text(t.name, place == 0 ? 17 : 15, true, TEXT);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
            np.topMargin = dp(8);
            col.addView(name, np);
            col.addView(text(duration(a, t.seconds), 14, false, TEXT2), new LinearLayout.LayoutParams(-1, -2));
            TextView step = text(String.valueOf(place + 1), place == 0 ? 34 : 26, true, place == 0 ? Color.WHITE : TEXT);
            step.setGravity(Gravity.CENTER);
            int top = place == 0 ? ACCENT : place == 1 ? 0xFF3A4048 : SURFACE;
            GradientDrawable block = new GradientDrawable();
            block.setColor(top);
            float rr = 10 * dp;
            block.setCornerRadii(new float[] {rr, rr, rr, rr, 0, 0, 0, 0});
            step.setBackground(block);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(place == 0 ? 104 : place == 1 ? 72 : 48));
            sp.topMargin = dp(10);
            col.addView(step, sp);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, place == 0 ? 1.25f : 1f);
            cp.setMargins(dp(3), 0, dp(3), 0);
            row.addView(col, cp);
        }
        return row;
    }

    /** Which drawing won what: most days, most days in a row, most strokes, longest sitting. */
    private View awardsCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_awards)));
        for (int i = 0; i < r.awards.size(); i++) {
            Recap.Award w = r.awards.get(i);
            int title;
            String value;
            LineIcon.Kind icon;
            int n = (int) Math.round(w.value);
            switch (w.kind) {
                case MOST_DAYS:
                    icon = LineIcon.Kind.CALENDAR;
                    title = R.string.saipen_recap_award_days;
                    value = a.getResources().getQuantityString(R.plurals.saipen_days, n, n);
                    break;
                case IN_A_ROW:
                    icon = LineIcon.Kind.ROW;
                    title = R.string.saipen_recap_award_row;
                    value = a.getResources().getQuantityString(R.plurals.saipen_days, n, n);
                    break;
                case MOST_STROKES:
                    icon = LineIcon.Kind.STROKE;
                    title = R.string.saipen_recap_award_strokes;
                    value = num(n);
                    break;
                default:
                    icon = LineIcon.Kind.HOURGLASS;
                    title = R.string.saipen_recap_award_sitting;
                    value = duration(a, w.value);
                    break;
            }
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(round(SURFACE, 12));
            row.setPadding(dp(16), dp(10), dp(16), dp(12));
            TextView what = text(a.getString(title), 12, true, ACCENT_LIGHT);
            what.setAllCaps(true);
            what.setLetterSpacing(.08f);
            what.setGravity(Gravity.START);
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(18), dp(18));
            ip.setMarginEnd(dp(8));
            head.addView(new LineIcon(a, icon, ACCENT_LIGHT), ip);
            head.addView(what, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(head, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout line = new LinearLayout(a);
            line.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = text(w.name, 18, true, TEXT);
            name.setMaxLines(1);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setGravity(Gravity.START);
            line.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            line.addView(text(value, 15, false, TEXT2));
            row.addView(line, new LinearLayout.LayoutParams(-1, -2));
            long first = r.firstOf(w.key);
            Bitmap thumb = first > 0 ? pics.get(first) : null;
            if (thumb == null) {
                c.addView(row, full(i == 0 ? 16 : 8));
                continue;
            }
            /* the drawing's picture on the left, like in the top list */
            LinearLayout outer = new LinearLayout(a);
            outer.setGravity(Gravity.CENTER_VERTICAL);
            outer.setBackground(round(SURFACE, 12));
            outer.setPadding(dp(12), dp(10), 0, dp(10));
            row.setBackground(null);
            row.setPadding(dp(12), 0, dp(16), dp(2));
            ImageView img = new ImageView(a);
            img.setImageBitmap(thumb);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackground(round(0xFF000000, 8));
            img.setClipToOutline(true);
            img.setContentDescription(w.name);
            hideOnLongPress(img, first);
            outer.addView(img, new LinearLayout.LayoutParams(dp(56), dp(56)));
            outer.addView(row, new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(outer, full(i == 0 ? 16 : 8));
        }
        return c;
    }

    private View bestDayCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_best_day)));
        c.addView(big(dayName(r.bestDay), 40), mt(8));
        c.addView(sub(duration(a, r.bestDaySeconds)));
        if (r.kind == Recap.Kind.MONTH && r.previousSeconds > 0) {
            double more = r.seconds - r.previousSeconds;
            String line = more >= 60
                ? a.getString(R.string.saipen_recap_more_than_before, Math.round(100 * more / r.previousSeconds) + " %")
                : a.getString(R.string.saipen_recap_month_before, duration(a, r.previousSeconds));
            c.addView(sub(line), mt(18));
        }
        return c;
    }

    private View whenCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_when)));
        int title;
        LineIcon.Kind icon;
        switch (r.when) {
            case NIGHT: title = R.string.saipen_recap_when_night; icon = LineIcon.Kind.MOON; break;
            case MORNING: title = R.string.saipen_recap_when_morning; icon = LineIcon.Kind.SUNRISE; break;
            case DAY: title = R.string.saipen_recap_when_day; icon = LineIcon.Kind.SUN; break;
            default: title = R.string.saipen_recap_when_evening; icon = LineIcon.Kind.SUNSET; break;
        }
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(64), dp(64));
        ip.topMargin = dp(18);
        ip.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(new LineIcon(a, icon, ACCENT_LIGHT), ip);
        c.addView(big(a.getString(title), 40), mt(10));
        String weekday = r.weekday == null ? "" : r.weekday.getDisplayName(TextStyle.FULL_STANDALONE, loc);
        c.addView(sub(a.getString(R.string.saipen_recap_when_detail, hour(r.peakHour), weekday)));
        return c;
    }

    private View barsCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(r.barsByYear ? R.string.saipen_recap_by_year : R.string.saipen_recap_by_month)));
        c.addView(new Bars(a, r, loc), new LinearLayout.LayoutParams(-1, dp(200)));
        Recap.Bar best = null;
        for (Recap.Bar b : r.bars) if (best == null || b.seconds > best.seconds) best = b;
        if (best != null && best.seconds > 0)
            c.addView(sub(a.getString(R.string.saipen_recap_biggest, barName(best) + ", " + duration(a, best.seconds))), mt(12));
        return c;
    }

    private View topListCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_top_list)));
        for (int i = 0; i < r.top.size(); i++) {
            Recap.Top t = r.top.get(i);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(SURFACE, 12));
            row.setPadding(dp(14), dp(10), dp(14), dp(10));
            TextView n = text(String.valueOf(i + 1), 20, true, i == 0 ? ACCENT_LIGHT : TEXT2);
            row.addView(n, new LinearLayout.LayoutParams(dp(30), -2));
            long first = r.firstOf(t.key);
            Bitmap thumb = first > 0 ? pics.get(first) : null;
            if (thumb != null) {
                ImageView img = new ImageView(a);
                img.setImageBitmap(thumb);
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                img.setBackground(round(0xFF000000, 8));
                img.setClipToOutline(true);
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(46), dp(46));
                tp.setMarginEnd(dp(12));
                row.addView(img, tp);
            }
            TextView name = text(t.name, 17, true, TEXT);
            name.setMaxLines(1);
            name.setGravity(Gravity.START);
            name.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(text(duration(a, t.seconds), 15, false, TEXT2));
            c.addView(row, full(i == 0 ? 16 : 8));
        }
        if (r.perDrawingSince != null) c.addView(note(a.getString(R.string.saipen_recap_since, date(r.perDrawingSince))), mt(12));
        return c;
    }

    private View newCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_new_drawings)));
        c.addView(big(num(r.newDrawings), 56), mt(8));
        c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_worked_on, r.drawingsWorkedOn, r.drawingsWorkedOn)));
        if (r.timelapseDrawings > 0)
            c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_with_timelapse, r.timelapseDrawings, r.timelapseDrawings)));
        if (r.perDrawingSince != null) c.addView(note(a.getString(R.string.saipen_recap_since, date(r.perDrawingSince))), mt(12));
        return c;
    }

    private View collectionCard() {
        int[] n = r.brushesInSai;
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_collection)));
        c.addView(big(num(sum(n)), 56), mt(8));
        c.addView(sub(a.getString(R.string.saipen_recap_collection_kinds,
            num(n[BrushAdds.BRUSH_TEXTURES]), num(n[BrushAdds.PAPER_TEXTURES]), num(n[BrushAdds.BRUSH_SHAPES]), num(n[BrushAdds.SCATTER]))));
        if (r.brushesAdded != null)
            c.addView(sub(a.getString(R.string.saipen_recap_collection_added, num(sum(r.brushesAdded)))), mt(12));
        return c;
    }

    /** The last card; `forShare` leaves out the buttons (the shared picture). */
    private View summary(boolean forShare) {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_subtitle)));
        c.addView(big(title(a, r), 30), mt(6));
        Bitmap cover = cover();
        if (cover != null) {
            ImageView img = new ImageView(a);
            img.setImageBitmap(cover);
            img.setAdjustViewBounds(true);
            img.setMaxHeight(dp(forShare ? 220 : 200));
            img.setBackground(round(0xFF000000, 14));
            img.setClipToOutline(true);
            c.addView(img, mt(16));
        }
        String[][] cells = {
            {a.getString(R.string.saipen_recap_sum_time), duration(a, r.seconds)},
            {a.getString(R.string.saipen_recap_strokes), num(r.strokes)},
            {a.getString(R.string.saipen_recap_sum_days), num(r.days)},
            r.top.isEmpty()
                ? new String[] {a.getString(R.string.saipen_recap_sum_streak), num(r.streak)}
                : new String[] {a.getString(R.string.saipen_recap_sum_top), r.top.get(0).name},
        };
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(a);
            for (int col = 0; col < 2; col++) {
                String[] cell = cells[row * 2 + col];
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setBackground(round(SURFACE, 14));
                box.setPadding(dp(14), dp(12), dp(14), dp(12));
                TextView name = text(cell[0], 12, true, TEXT2);
                name.setAllCaps(true);
                name.setLetterSpacing(.08f);
                TextView value = text(cell[1], 22, true, TEXT);
                value.setMaxLines(1);
                value.setEllipsize(TextUtils.TruncateAt.END);
                box.addView(name);
                box.addView(value);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                if (col == 0) lp.setMarginEnd(dp(10));
                line.addView(box, lp);
            }
            c.addView(line, full(row == 0 ? 18 : 10));
        }
        if (forShare) {
            TextView brand = text(a.getString(R.string.saipen_recap_brand), 15, true, ACCENT_LIGHT);
            c.addView(brand, mt(24));
            return c;
        }
        LinearLayout buttons = new LinearLayout(a);
        buttons.setGravity(Gravity.CENTER);
        TextView share = button(a.getString(R.string.saipen_recap_share), true);
        share.setOnClickListener(v -> share());
        buttons.addView(share);
        if (keeper != null) {
            TextView keep = button(a.getString(R.string.saipen_recap_keep), false);
            keep.setOnClickListener(v -> {
                keep.setEnabled(false);
                keeper.keep(r, () -> {
                    keeper = null;
                    keep.setVisibility(View.GONE);
                    Toast.makeText(a, R.string.saipen_recap_kept, Toast.LENGTH_SHORT).show();
                });
            });
            LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-2, -2);
            kp.setMarginStart(dp(10));
            buttons.addView(keep, kp);
        }
        c.addView(buttons, mt(24));
        c.addView(note(a.getString(R.string.saipen_recap_private)), mt(16));
        return c;
    }

    /* ---- pictures ---- */

    /** A mosaic needs at least this many pictures. */
    static final int MOSAIC_MIN = 3;

    /** The top drawing's picture, or null. */
    private Bitmap cover() {
        if (r.top.isEmpty()) return null;
        long first = r.firstOf(r.top.get(0).key);
        Bitmap b = first > 0 ? pics.get(first) : null;
        return b != null ? b : legacyCover;
    }

    private int mosaicCount() {
        int n = 0;
        for (Recap.Pic p : r.pics) if (pics.containsKey(p.first)) n++;
        return n;
    }

    /** Every drawing worked on that has a picture, most time first, as a grid:
     *  scrolls down by itself, kinds of file to leave out, a long press picks
     *  pictures to hide. */
    private View mosaicCard() {
        LinearLayout c = column();
        c.addView(label(a.getString(R.string.saipen_recap_mosaic)));
        List<Recap.Pic> withPic = new ArrayList<>();
        for (Recap.Pic p : r.pics) if (pics.containsKey(p.first)) withPic.add(p);
        java.util.Set<String> hiddenKinds = hiddenKinds();
        java.util.Set<String> kinds = new java.util.TreeSet<>();
        for (Recap.Pic p : withPic) kinds.add(kind(p));
        kinds.remove("");
        if (kinds.size() > 1 && !selecting) {
            LinearLayout chips = new LinearLayout(a);
            chips.setGravity(Gravity.CENTER);
            for (String k : kinds) {
                boolean on = !hiddenKinds.contains(k);
                TextView ch = text("." + k, 13, on, on ? TEXT : TEXT2);
                ch.setBackground(round(on ? ACCENT : SURFACE, 16));
                ch.setPadding(dp(14), dp(6), dp(14), dp(6));
                ch.setOnClickListener(v -> {
                    java.util.Set<String> h = hiddenKinds();
                    if (!h.remove(k)) h.add(k);
                    prefs().edit().putString(PREF_HIDDEN_KINDS, DrawingFormats.join(h)).apply();
                    mosaicY = 0;
                    show(at);
                });
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
                cp.setMargins(dp(4), 0, dp(4), 0);
                chips.addView(ch, cp);
            }
            c.addView(chips, mt(12));
        }
        List<Recap.Pic> shown = new ArrayList<>();
        for (Recap.Pic p : withPic) if (!hiddenKinds.contains(kind(p))) shown.add(p);
        int n = shown.size();
        int cols = n <= 4 ? 2 : n <= 9 ? 3 : n <= 16 ? 4 : n <= 30 ? 5 : n <= 48 ? 6 : 8;
        int gap = dp(n > 48 ? 4 : 6);
        /* every drawing, however many: past what fits, the grid scrolls inside the card */
        LinearLayout grid = column();
        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setNestedScrollingEnabled(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(grid, new FrameLayout.LayoutParams(-1, -2));
        int maxH = a.getResources().getDisplayMetrics().heightPixels - dp(380);
        c.addView(new MaxHeightFrame(a, Math.max(dp(240), maxH), scroll), full(14));
        LinearLayout row = null;
        for (int i = 0; i < n; i++) {
            if (i % cols == 0) {
                row = new LinearLayout(a);
                grid.addView(row, full(0));
            }
            long first = shown.get(i).first;
            ImageView img = new ImageView(a);
            img.setImageBitmap(pics.get(first));
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackground(round(0xFF000000, 10));
            img.setClipToOutline(true);
            img.setContentDescription(nameOf(shown.get(i).key));
            boolean picked = selecting && chosen.contains(first);
            if (picked) img.setAlpha(.4f);
            mosaicTouch(img, first);
            SquareFrame sq = new SquareFrame(a);
            sq.addView(img, new FrameLayout.LayoutParams(-1, -1));
            if (picked) {
                TextView tick = text("✓", 14, true, Color.WHITE);
                tick.setGravity(Gravity.CENTER);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(ACCENT);
                tick.setBackground(dot);
                FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP | Gravity.END);
                tp.setMargins(0, dp(5), dp(5), 0);
                sq.addView(tick, tp);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(gap / 2, gap / 2, gap / 2, gap / 2);
            row.addView(sq, lp);
        }
        /* the last row's empty places, so the squares stay the same size */
        if (row != null) for (int k = n % cols; k != 0 && k < cols; k++)
            row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        if (selecting) {
            LinearLayout buttons = new LinearLayout(a);
            buttons.setGravity(Gravity.CENTER);
            TextView hide = button(a.getResources().getQuantityString(R.plurals.saipen_recap_hide_n, chosen.size(), chosen.size()), true);
            hide.setOnClickListener(v -> hideChosen());
            buttons.addView(hide);
            TextView cancel = button(a.getString(android.R.string.cancel), false);
            cancel.setOnClickListener(v -> {
                selecting = false;
                chosen.clear();
                show(at);
            });
            LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-2, -2);
            kp.setMarginStart(dp(10));
            buttons.addView(cancel, kp);
            c.addView(buttons, mt(16));
        }
        else {
            c.addView(sub(a.getResources().getQuantityString(R.plurals.saipen_recap_mosaic_sub, r.drawingsWorkedOn, r.drawingsWorkedOn)), mt(12));
            if (hider != null) c.addView(note(a.getString(R.string.saipen_recap_pic_hint)), mt(10));
        }
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> mosaicY = y);
        if (!scrolledOnce && !selecting) {
            scrolledOnce = true;
            autoScroll(scroll, grid);
        }
        else {
            int y = mosaicY;
            scroll.post(() -> scroll.scrollTo(0, y));
        }
        return c;
    }

    private static String kind(Recap.Pic p) {
        return DrawingFormats.of(new File(p.key.replace('\\', '/')));
    }

    private android.content.SharedPreferences prefs() {
        return android.preference.PreferenceManager.getDefaultSharedPreferences(a);
    }

    private java.util.Set<String> hiddenKinds() {
        return DrawingFormats.parse(prefs().getString(PREF_HIDDEN_KINDS, null));
    }

    /** Slowly down to the end, a moment after the card shows, like credits.
     *  A touch stops it. */
    private void autoScroll(ScrollView scroll, View grid) {
        scroll.postDelayed(() -> {
            if (!scroll.isAttachedToWindow()) return;
            int max = grid.getHeight() - scroll.getHeight();
            if (max <= 0) return;
            android.animation.ObjectAnimator an = android.animation.ObjectAnimator.ofInt(scroll, "scrollY", scroll.getScrollY(), max);
            an.setDuration(Math.max(1500, (long) (max / dp * 1000 / 40)));
            an.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            scroll.setOnTouchListener((v, e) -> {
                if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) an.cancel();
                return false;
            });
            scroll.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) {}
                @Override public void onViewDetachedFromWindow(View v) { an.cancel(); }
            });
            an.start();
        }, 900);
    }

    /** A mosaic picture: a tap goes back or on (or, while picking, picks it);
     *  a long press starts picking pictures to hide. */
    private void mosaicTouch(View v, long first) {
        float[] rawX = {0};
        v.setOnTouchListener((x, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) rawX[0] = e.getRawX();
            return false;
        });
        v.setOnClickListener(x -> {
            if (selecting) {
                if (!chosen.remove(first)) chosen.add(first);
                if (chosen.isEmpty()) selecting = false;
                show(at);
                return;
            }
            if (rawX[0] < a.getResources().getDisplayMetrics().widthPixels / 3f) show(at - 1);
            else if (at < cards.size() - 1) show(at + 1);
        });
        if (hider == null || first <= 0) return;
        v.setOnLongClickListener(x -> {
            selecting = true;
            chosen.add(first);
            show(at);
            return true;
        });
    }

    private void hideChosen() {
        int n = chosen.size();
        if (n == 0 || hider == null) return;
        new android.app.AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setTitle(a.getResources().getQuantityString(R.plurals.saipen_recap_hide_n_q, n, n))
            .setMessage(R.string.saipen_recap_hide_n_body)
            .setPositiveButton(R.string.saipen_recap_pic_hide, (d, w) -> {
                long coverFirst = r.firstOf(r.top.isEmpty() ? "" : r.top.get(0).key);
                for (long f : chosen) {
                    hider.hide(f);
                    pics.remove(f);
                    if (f == coverFirst) legacyCover = null;
                }
                chosen.clear();
                selecting = false;
                int was = at;
                plan();
                show(Math.min(was, cards.size() - 1));
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private static String nameOf(String key) {
        String n = key.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    /** A long press offers "Hide this picture"; the drawing itself is not touched. */
    private void hideOnLongPress(View v, long first) {
        if (hider == null || first <= 0) return;
        /* a long-clickable view takes the taps too: they still go back or on, as on the page */
        float[] rawX = {0};
        v.setOnTouchListener((x, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) rawX[0] = e.getRawX();
            return false;
        });
        v.setOnClickListener(x -> {
            if (rawX[0] < a.getResources().getDisplayMetrics().widthPixels / 3f) show(at - 1);
            else if (at < cards.size() - 1) show(at + 1);
        });
        v.setOnLongClickListener(x -> {
            new android.app.AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
                .setTitle(R.string.saipen_recap_pic_hide_q)
                .setMessage(R.string.saipen_recap_pic_hide_body)
                .setPositiveButton(R.string.saipen_recap_pic_hide, (d, w) -> {
                    hider.hide(first);
                    pics.remove(first);
                    if (r.firstOf(r.top.isEmpty() ? "" : r.top.get(0).key) == first) legacyCover = null;
                    int was = at;
                    plan();
                    show(Math.min(was, cards.size() - 1));
                })
                .setNegativeButton(android.R.string.cancel, null).show();
            return true;
        });
    }

    /** Holds the mosaic's scroll: as tall as the grid, at most `max`. */
    private static final class MaxHeightFrame extends FrameLayout {
        private final int max;

        MaxHeightFrame(android.content.Context c, int max, View child) {
            super(c);
            this.max = max;
            addView(child, new FrameLayout.LayoutParams(-1, -2));
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
        }
    }

    /** A box as tall as it is wide: one place in the mosaic. */
    private static final class SquareFrame extends FrameLayout {
        SquareFrame(android.content.Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, w);
        }
    }

    /* ---- share: a story-sized picture of the last card ---- */

    private void share() {
        try {
            int w = 1080, h = 1920;
            int lw = dp(420), lh = lw * 16 / 9;
            FrameLayout frame = new FrameLayout(a);
            frame.setBackground(background());
            View card = summary(true);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(lw - dp(64), -2, Gravity.CENTER);
            frame.addView(card, lp);
            frame.measure(View.MeasureSpec.makeMeasureSpec(lw, View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(lh, View.MeasureSpec.EXACTLY));
            frame.layout(0, 0, lw, lh);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.scale((float) w / lw, (float) h / lh);
            frame.draw(canvas);
            File dir = new File(new RecapStore(a.getFilesDir()).dir(), "share");
            dir.mkdirs();
            File out = new File(dir, "SAI Pen recap " + r.id() + ".png");
            try (FileOutputStream os = new FileOutputStream(out)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
            }
            bmp.recycle();
            Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".FileProvider", out);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(send, a.getString(R.string.saipen_recap_share_title)));
        }
        catch (IOException | RuntimeException e) {
            Toast.makeText(a, String.valueOf(e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    /* ---- the bars ---- */

    private static final class Bars extends View {
        private final Recap r;
        private final Locale loc;
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG), label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;

        Bars(Context c, Recap r, Locale loc) {
            super(c);
            this.r = r;
            this.loc = loc;
            dp = c.getResources().getDisplayMetrics().density;
            label.setColor(TEXT2);
            label.setTextSize(11 * dp);
            label.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int n = r.bars.size();
            if (n == 0) return;
            double max = 0;
            for (Recap.Bar b : r.bars) max = Math.max(max, b.seconds);
            float bottom = getHeight() - 18 * dp, slot = (float) getWidth() / n, w = Math.min(slot * .62f, 36 * dp);
            for (int i = 0; i < n; i++) {
                Recap.Bar b = r.bars.get(i);
                float cx = slot * i + slot / 2;
                float hgt = max <= 0 ? 0 : (float) ((bottom - 8 * dp) * b.seconds / max);
                bar.setColor(b.seconds > 0 && b.seconds == max ? ACCENT_LIGHT : b.seconds > 0 ? ACCENT : 0xFF3A4047);
                canvas.drawRoundRect(new RectF(cx - w / 2, bottom - Math.max(3 * dp, hgt), cx + w / 2, bottom), 4 * dp, 4 * dp, bar);
                String text = r.barsByYear ? b.label
                    : YearMonth.parse(b.label).getMonth().getDisplayName(n > 7 ? TextStyle.NARROW_STANDALONE : TextStyle.SHORT_STANDALONE, loc);
                canvas.drawText(text, cx, getHeight() - 4 * dp, label);
            }
        }
    }

    /* ---- words ---- */

    static Locale locale(Context c) {
        return c.getResources().getConfiguration().getLocales().get(0);
    }

    /** "Your November 2027", "2027 in SAI", "3 Mar 2027 to 9 Mar 2027", "Everything, to 4 Dec 2027". */
    static String title(Context c, Recap r) {
        Locale loc = locale(c);
        switch (r.kind) {
            case MONTH: return c.getString(R.string.saipen_recap_title_month, monthYear(YearMonth.from(r.from), loc));
            case YEAR: return c.getString(R.string.saipen_recap_title_year, r.from.getYear());
            case ALL: return c.getString(R.string.saipen_recap_title_all, date(r.to, loc));
            default: return c.getString(R.string.saipen_recap_title_range, date(r.from, loc), date(r.to, loc));
        }
    }

    /** The start screen's card: "Your November in SAI is ready ✨". */
    static String cardTitle(Context c, Recap r) {
        Locale loc = locale(c);
        if (r.kind == Recap.Kind.YEAR) return c.getString(R.string.saipen_recap_card_year, r.from.getYear());
        String month = pattern(loc, "MMMM").format(r.from);
        return c.getString(R.string.saipen_recap_card_month, month);
    }

    static String duration(Context c, double seconds) {
        int m = (int) (seconds / 60);
        if (m < 1) return c.getString(R.string.saipen_stats_under_minute);
        if (m < 60) return c.getString(R.string.saipen_stats_min, m);
        return m % 60 == 0 ? c.getString(R.string.saipen_stats_h, m / 60)
                           : c.getString(R.string.saipen_stats_h_min, m / 60, m % 60);
    }

    static String date(LocalDate d, Locale loc) {
        return pattern(loc, "dMMMyyyy").format(d);
    }

    private String date(LocalDate d) {
        return date(d, loc);
    }

    private String dayName(LocalDate d) {
        return pattern(loc, "EEEEdMMMM").format(d);
    }

    static String monthYear(YearMonth m, Locale loc) {
        return pattern(loc, "MMMMyyyy").format(m.atDay(1));
    }

    private String barName(Recap.Bar b) {
        return r.barsByYear ? b.label : monthYear(YearMonth.parse(b.label), loc);
    }

    private String hour(int h) {
        return pattern(loc, "jmm").format(LocalTime.of(Math.max(0, h), 0));
    }

    private static DateTimeFormatter pattern(Locale loc, String skeleton) {
        return DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(loc, skeleton), loc);
    }

    private String num(long n) {
        return NumberFormat.getIntegerInstance(loc).format(n);
    }

    private static int sum(int[] a) {
        int s = 0;
        for (int n : a) s += n;
        return s;
    }

    /* ---- views ---- */

    private android.graphics.drawable.Drawable background() {
        return new SmoothBackground();
    }

    /** Blue at the top into the dark, eased (no kink where it ends) and
     *  dithered: a plain 3-colour gradient showed bands. */
    private static final class SmoothBackground extends android.graphics.drawable.Drawable {
        private final Paint p = new Paint();

        SmoothBackground() {
            p.setDither(true);
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect b) {
            int n = 32;
            int[] cols = new int[n];
            float[] pos = new float[n];
            for (int i = 0; i < n; i++) {
                float t = i / (n - 1f);
                float e = t * t * (3 - 2 * t);
                cols[i] = mix(BG_TOP, BG, e);
                pos[i] = t;
            }
            p.setShader(new android.graphics.LinearGradient(0, b.top, 0, b.top + b.height() * .8f, cols, pos,
                android.graphics.Shader.TileMode.CLAMP));
        }

        private static int mix(int x, int y, float t) {
            int r = Math.round(((x >> 16) & 255) + (((y >> 16) & 255) - ((x >> 16) & 255)) * t);
            int g = Math.round(((x >> 8) & 255) + (((y >> 8) & 255) - ((x >> 8) & 255)) * t);
            int bl = Math.round((x & 255) + ((y & 255) - (x & 255)) * t);
            return 0xFF000000 | (r << 16) | (g << 8) | bl;
        }

        @Override public void draw(Canvas c) { c.drawRect(getBounds(), p); }
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    /** Small line drawings in place of emoji: awards and the time of day. */
    static final class LineIcon extends View {
        enum Kind { CALENDAR, ROW, STROKE, HOURGLASS, MOON, SUNRISE, SUN, SUNSET }

        private final Kind kind;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();

        LineIcon(Context c, Kind kind, int color) {
            super(c);
            this.kind = kind;
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float size = Math.min(getWidth(), getHeight());
            float s = size / 24f;
            float density = getResources().getDisplayMetrics().density;
            p.setStrokeWidth((1.6f * density + size * .025f) / s);
            p.setStyle(Paint.Style.STROKE);
            cv.save();
            cv.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
            cv.scale(s, s);
            path.reset();
            switch (kind) {
                case CALENDAR:
                    cv.drawRoundRect(new RectF(4, 5.5f, 20, 20.5f), 2.5f, 2.5f, p);
                    cv.drawLine(4, 10, 20, 10, p);
                    cv.drawLine(8.5f, 3.5f, 8.5f, 7, p);
                    cv.drawLine(15.5f, 3.5f, 15.5f, 7, p);
                    break;
                case ROW:
                    cv.drawLine(5, 12, 19, 12, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(5, 12, 2.6f, p);
                    cv.drawCircle(12, 12, 2.6f, p);
                    cv.drawCircle(19, 12, 2.6f, p);
                    break;
                case STROKE:
                    path.moveTo(3, 18);
                    path.cubicTo(7, 3, 13, 22, 21, 6);
                    cv.drawPath(path, p);
                    break;
                case HOURGLASS:
                    cv.drawLine(6, 3, 18, 3, p);
                    cv.drawLine(6, 21, 18, 21, p);
                    path.moveTo(7.5f, 3);
                    path.lineTo(16.5f, 3);
                    path.lineTo(12, 12);
                    path.close();
                    path.moveTo(12, 12);
                    path.lineTo(16.5f, 21);
                    path.lineTo(7.5f, 21);
                    path.close();
                    cv.drawPath(path, p);
                    break;
                case MOON: {
                    android.graphics.Path cut = new android.graphics.Path();
                    path.addCircle(11, 13, 8, android.graphics.Path.Direction.CW);
                    cut.addCircle(16, 8.5f, 7, android.graphics.Path.Direction.CW);
                    path.op(cut, android.graphics.Path.Op.DIFFERENCE);
                    cv.drawPath(path, p);
                    break;
                }
                case SUN:
                    cv.drawCircle(12, 12, 4.5f, p);
                    for (int i = 0; i < 8; i++) ray(cv, 12, 12, i * 45, 7.5f, 10);
                    break;
                case SUNRISE:
                    cv.drawLine(3, 18, 21, 18, p);
                    cv.drawArc(new RectF(7, 13, 17, 23), 180, 180, false, p);
                    for (int i = 0; i < 5; i++) ray(cv, 12, 18, -150 + i * 30, 7.5f, 10);
                    break;
                default:   /* SUNSET */
                    cv.drawLine(3, 14, 21, 14, p);
                    cv.drawArc(new RectF(7, 9, 17, 19), 180, 180, false, p);
                    cv.drawLine(6.5f, 18, 17.5f, 18, p);
                    cv.drawLine(9.5f, 21.5f, 14.5f, 21.5f, p);
                    break;
            }
            cv.restore();
        }

        private void ray(Canvas cv, float cx, float cy, float deg, float from, float to) {
            double t = Math.toRadians(deg);
            float dx = (float) Math.cos(t), dy = (float) Math.sin(t);
            cv.drawLine(cx + dx * from, cy + dy * from, cx + dx * to, cy + dy * to, p);
        }
    }

    private LinearLayout column() {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        return c;
    }

    private TextView label(String s) {
        TextView t = text(s, 14, true, ACCENT_LIGHT);
        t.setAllCaps(true);
        t.setLetterSpacing(.1f);
        return t;
    }

    private TextView big(String s, int sp) {
        return text(s, sp, true, TEXT);
    }

    private TextView small(String s) {
        return text(s, 18, false, TEXT2);
    }

    private TextView sub(String s) {
        TextView t = text(s, 17, false, TEXT2);
        t.setPadding(0, dp(6), 0, 0);
        return t;
    }

    private TextView note(String s) {
        return text(s, 13, false, 0xFF8A939C);
    }

    private TextView hint() {
        return text(a.getString(R.string.saipen_recap_tap_hint) + "  ›", 13, false, 0xFF8A939C);
    }

    private TextView button(String s, boolean main) {
        TextView b = text(s, 16, true, TEXT);
        b.setBackground(round(main ? ACCENT : SURFACE, 22));
        b.setPadding(dp(22), dp(11), dp(22), dp(11));
        return b;
    }

    private TextView text(String s, int sp, boolean bold, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private LinearLayout.LayoutParams mt(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(top);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    /** As wide as the card. */
    private LinearLayout.LayoutParams full(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(top);
        return lp;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusDp * dp);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * dp);
    }
}

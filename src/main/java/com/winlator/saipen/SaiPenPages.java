package com.winlator.saipen;

import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import com.winlator.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The start screen's square buttons and the page each one opens over
 * it (design/menu-tiles/MENU-TILES.md). The pages hold the very views the one
 * long settings column had, with the same ids, so the activity sets them up as
 * before: this class only lays the buttons out and shows one page at a time.
 *
 * Lying sideways on a wide screen: Start beside the drawings, six buttons a
 * row, a page is a panel on the right. Standing: everything one under the
 * other, four buttons a row (three on a narrow screen), a page fills the screen.
 */
public class SaiPenPages {
    static final String STATE = "saipen_page";
    static final int WIDE_DP = 700, NARROW_DP = 480;
    static final int HOME_MAX_DP_WIDE = 1100;

    static final int[] TILES = {
        R.id.SaiPenTileDrawings, R.id.SaiPenTileBrushes, R.id.SaiPenTileFonts, R.id.SaiPenTile3d, R.id.SaiPenTileTimelapse, R.id.SaiPenTileStats, R.id.SaiPenTileLicence,
        R.id.SaiPenTilePen, R.id.SaiPenTilePalm, R.id.SaiPenTileSpeed,
        R.id.SaiPenTileKeys, R.id.SaiPenTileGestures, R.id.SaiPenTileLanguage, R.id.SaiPenTileHelp, R.id.SaiPenTileMore,
    };
    static final int[] PAGES = {
        R.id.SaiPenPageDrawings, R.id.SaiPenPageBrushes, R.id.SaiPenPageFonts, R.id.SaiPenPage3d, R.id.SaiPenPageTimelapse, R.id.SaiPenPageStats, R.id.SaiPenPageLicence,
        R.id.SaiPenPagePen, R.id.SaiPenPagePalm, R.id.SaiPenPageSpeed,
        R.id.SaiPenPageKeys, R.id.SaiPenPageGestures, R.id.SaiPenPageLanguage, R.id.SaiPenPageHelp, R.id.SaiPenPageMore,
    };
    static final int[] ICONS = {
        R.drawable.ic_saipen_tile_drawings, R.drawable.ic_saipen_tile_brushes, R.drawable.ic_saipen_tile_fonts, R.drawable.ic_saipen_tile_3d, R.drawable.ic_saipen_tile_timelapse, R.drawable.ic_saipen_tile_stats,
        R.drawable.ic_saipen_tile_licence, R.drawable.ic_saipen_tile_pen, R.drawable.ic_saipen_tile_palm,
        R.drawable.ic_saipen_tile_speed, R.drawable.ic_saipen_tile_keys,
        R.drawable.ic_saipen_tile_gestures, R.drawable.ic_saipen_tile_language, R.drawable.ic_saipen_tile_help, R.drawable.ic_saipen_tile_more,
    };
    static final int[] LABELS = {
        R.string.saipen_tile_drawings, R.string.saipen_tile_brushes, R.string.saipen_tile_fonts, R.string.saipen_tile_3d, R.string.saipen_tile_timelapse, R.string.saipen_tile_stats,
        R.string.saipen_tile_licence, R.string.saipen_tile_pen, R.string.saipen_tile_palm,
        R.string.saipen_tile_speed, R.string.saipen_tile_keys,
        R.string.saipen_tile_gestures, R.string.saipen_tile_language, R.string.saipen_tile_help, R.string.saipen_tile_more,
    };
    static final int BRUSHES = 1, LICENCE = 6;

    private final Activity activity;
    private final float density;
    private final View host, scrim, panel, brushesCard, licenceCard;
    private final LinearLayout tilesBox;
    private final ScrollView pageScroll;
    private final ImageView pageIcon;
    private final TextView pageTitle;
    private final View[] tiles = new View[TILES.length];
    private final View[] pages = new View[PAGES.length];
    private final OnBackPressedCallback back;
    private int open = -1;
    /** Told when a page opens or closes (the 3D page makes its view then). */
    public java.util.function.IntConsumer onOpen, onClose;
    private boolean shownBrushes, shownLicence, laidOut, arrangedWide;

    public SaiPenPages(Activity activity) {
        this.activity = activity;
        density = activity.getResources().getDisplayMetrics().density;
        host = activity.findViewById(R.id.SaiPenPageHost);
        scrim = activity.findViewById(R.id.SaiPenScrim);
        panel = activity.findViewById(R.id.SaiPenPanel);
        tilesBox = activity.findViewById(R.id.SaiPenTiles);
        pageScroll = activity.findViewById(R.id.SaiPenPageScroll);
        pageIcon = activity.findViewById(R.id.SaiPenPageIcon);
        pageTitle = activity.findViewById(R.id.SaiPenPageTitle);
        brushesCard = activity.findViewById(R.id.SaiPenBrushesCard);
        licenceCard = activity.findViewById(R.id.SaiPenLicenceCard);
        for (int i = 0; i < TILES.length; i++) {
            final int page = i;
            tiles[i] = activity.findViewById(TILES[i]);
            pages[i] = activity.findViewById(PAGES[i]);
            tiles[i].setOnClickListener(v -> open(page, true));
        }
        activity.findViewById(R.id.SaiPenPageBack).setOnClickListener(v -> close());
        scrim.setOnClickListener(v -> close());
        back = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { close(); }
        };
        if (activity instanceof ComponentActivity)
            ((ComponentActivity) activity).getOnBackPressedDispatcher().addCallback(back);
        /* Brushes and Licence show once SAI's settings and licence are
           found: their cards turn visible later, lay the rows out again then */
        tilesBox.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if (!laidOut) return;
            /* started from a launcher held the other way, the first
               configuration can be the launcher's: lay out again for the real one */
            if (wide(activity.getResources().getConfiguration()) != arrangedWide) tilesBox.post(this::arrange);
            else if (visible(brushesCard) != shownBrushes || visible(licenceCard) != shownLicence)
                tilesBox.post(this::layOutTiles);
        });
    }

    /** The Brushes or Licence card was just shown or hidden: the screen
     *  says so itself, a change inside a hidden page may not reach the
     *  layout listener above. */
    public void cardsChanged() {
        if (laidOut && (visible(brushesCard) != shownBrushes || visible(licenceCard) != shownLicence))
            layOutTiles();
    }

    private static boolean visible(View v) {
        return v != null && v.getVisibility() == View.VISIBLE;
    }

    private int px(int dp) {
        return Math.round(dp * density);
    }

    /** Lying sideways on a screen wide enough for Start beside the drawings. */
    static boolean wide(Configuration c) {
        return c.orientation == Configuration.ORIENTATION_LANDSCAPE && c.screenWidthDp >= WIDE_DP;
    }

    /** Buttons in a row: six lying sideways, four standing, three on a narrow screen. */
    static int columns(Configuration c) {
        if (wide(c)) return 6;
        return c.screenWidthDp < NARROW_DP ? 3 : 4;
    }

    /** Rows of buttons: the visible ones in order, the last row filled up with gaps. */
    static List<int[]> rows(boolean[] shown, int columns) {
        List<int[]> rows = new ArrayList<>();
        int[] row = null;
        int n = 0;
        for (int i = 0; i < shown.length; i++) {
            if (!shown[i]) continue;
            if (row == null || n == columns) {
                row = new int[columns];
                java.util.Arrays.fill(row, -1);
                rows.add(row);
                n = 0;
            }
            row[n++] = i;
        }
        return rows;
    }

    /** Lays out the start screen for the way the tablet is held. */
    public void arrange() {
        Configuration c = activity.getResources().getConfiguration();
        boolean wide = wide(c);
        arrangedWide = wide;
        ((MaxWidthLinearLayout) activity.findViewById(R.id.SaiPenContent))
            .setMaxDp(wide ? HOME_MAX_DP_WIDE : MaxWidthLinearLayout.MAX_DP);

        arrangeTop();

        /* the page: a panel on the right lying sideways, the whole screen standing */
        FrameLayout.LayoutParams pp = (FrameLayout.LayoutParams) panel.getLayoutParams();
        int screen = px(c.screenWidthDp);
        pp.width = wide ? Math.min(px(600), Math.round(screen * 0.55f)) : ViewGroup.LayoutParams.MATCH_PARENT;
        pp.gravity = Gravity.END;
        panel.setLayoutParams(pp);
        scrim.setVisibility(wide ? View.VISIBLE : View.GONE);

        layOutTiles();
    }

    /** Start beside the drawings when the tablet lies sideways and there
     *  are pictures to show, centred on them; otherwise Start across the
     *  whole width above them (standing, or every picture row turned off). */
    public void arrangeTop() {
        Configuration c = activity.getResources().getConfiguration();
        boolean beside = wide(c) && hasPictures();
        LinearLayout top = activity.findViewById(R.id.SaiPenTop);
        View startBox = activity.findViewById(R.id.SaiPenStartBox);
        View drawingsBox = activity.findViewById(R.id.SaiPenDrawingsBox);
        View start = activity.findViewById(R.id.SaiPenStart);
        top.setOrientation(beside ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        top.setGravity(beside ? Gravity.CENTER_VERTICAL : Gravity.NO_GRAVITY);
        LinearLayout.LayoutParams sp = (LinearLayout.LayoutParams) startBox.getLayoutParams();
        sp.width = beside ? px(260) : ViewGroup.LayoutParams.MATCH_PARENT;
        startBox.setLayoutParams(sp);
        LinearLayout.LayoutParams dp = (LinearLayout.LayoutParams) drawingsBox.getLayoutParams();
        dp.width = beside ? 0 : ViewGroup.LayoutParams.MATCH_PARENT;
        dp.weight = beside ? 1 : 0;
        dp.setMarginStart(beside ? px(24) : 0);
        dp.topMargin = beside ? 0 : px(12);
        drawingsBox.setLayoutParams(dp);
        LinearLayout.LayoutParams stp = (LinearLayout.LayoutParams) start.getLayoutParams();
        stp.height = px(beside ? 72 : 60);
        stp.topMargin = beside ? 0 : px(14);
        start.setLayoutParams(stp);
    }

    private boolean hasPictures() {
        return visible(activity.findViewById(R.id.SaiPenRecentScroll))
            || visible(activity.findViewById(R.id.SaiPenRefsScroll))
            || visible(activity.findViewById(R.id.SaiPenTlScroll));
    }

    private void layOutTiles() {
        shownBrushes = visible(brushesCard);
        shownLicence = visible(licenceCard);
        boolean[] shown = new boolean[tiles.length];
        for (int i = 0; i < shown.length; i++)
            shown[i] = i == BRUSHES ? shownBrushes : i != LICENCE || shownLicence;
        for (View tile : tiles) {
            ViewGroup parent = (ViewGroup) tile.getParent();
            if (parent != null) parent.removeView(tile);
        }
        tilesBox.removeAllViews();
        int columns = columns(activity.getResources().getConfiguration());
        boolean first = true;
        for (int[] row : rows(shown, columns)) {
            LinearLayout line = new LinearLayout(activity);
            line.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (!first) lp.topMargin = px(6);
            first = false;
            for (int i : row) {
                View cell = i < 0 ? new Space(activity) : tiles[i];
                if (i >= 0) cell.setVisibility(View.VISIBLE);
                line.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            }
            tilesBox.addView(line, lp);
        }
        for (int i = 0; i < tiles.length; i++)
            if (!shown[i]) {
                /* kept out of the rows but still in the screen, so findViewById finds it */
                tiles[i].setVisibility(View.GONE);
                tilesBox.addView(tiles[i]);
            }
        laidOut = true;
    }

    public void open(int page, boolean animate) {
        if (page < 0 || page >= pages.length) return;
        open = page;
        for (int i = 0; i < pages.length; i++) pages[i].setVisibility(i == page ? View.VISIBLE : View.GONE);
        pageTitle.setText(page == BRUSHES ? R.string.saipen_page_brushes_title : LABELS[page]);
        pageIcon.setImageResource(ICONS[page]);
        pageScroll.scrollTo(0, 0);
        host.setVisibility(View.VISIBLE);
        if (onOpen != null) onOpen.accept(page);
        back.setEnabled(true);
        panel.animate().cancel();
        scrim.animate().cancel();
        if (animate) {
            boolean wide = wide(activity.getResources().getConfiguration());
            panel.setTranslationX(wide ? px(48) : 0);
            panel.setTranslationY(wide ? 0 : px(24));
            panel.setAlpha(0f);
            panel.animate().translationX(0).translationY(0).alpha(1f).setDuration(180).start();
            scrim.setAlpha(0f);
            scrim.animate().alpha(1f).setDuration(180).start();
        }
        else {
            panel.setTranslationX(0);
            panel.setTranslationY(0);
            panel.setAlpha(1f);
            scrim.setAlpha(1f);
        }
    }

    public boolean isOpen() {
        return open >= 0;
    }

    public void close() {
        if (open < 0) return;
        int was = open;
        open = -1;
        if (onClose != null) onClose.accept(was);
        back.setEnabled(false);
        boolean wide = wide(activity.getResources().getConfiguration());
        scrim.animate().alpha(0f).setDuration(150).start();
        panel.animate().translationX(wide ? px(48) : 0).translationY(wide ? 0 : px(24)).alpha(0f).setDuration(150)
            .withEndAction(() -> {
                if (open < 0) host.setVisibility(View.GONE);
            }).start();
    }

    public void save(Bundle out) {
        out.putInt(STATE, open);
    }

    /** The page that was open before the screen turned (the activity is made again). */
    public void restore(Bundle saved) {
        if (saved != null) open(saved.getInt(STATE, -1), false);
    }
}

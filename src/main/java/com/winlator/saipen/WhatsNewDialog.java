package com.winlator.saipen;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.TypedArray;

import com.winlator.R;

/** "What's new in <version>" (WhatsNew), in the cheat sheet's frame. */
public final class WhatsNewDialog {
    private WhatsNewDialog() {}

    /** Opens it after an update, or notes a new install as seen; call it
     *  only when SAI Pen's screen is seen (not when SAI starts right away). */
    public static void showIfUpdated(Activity a, SharedPreferences prefs, boolean cheatSheetSeen) {
        long current = versionCode(a);
        String[] lines = a.getResources().getStringArray(R.array.saipen_whats_new);
        int[] pictures = pictures(a, lines.length);
        switch (WhatsNew.step(prefs.getLong(WhatsNew.PREF_WHATS_NEW_SEEN, 0), cheatSheetSeen, current, lines.length)) {
            case SEEN:
                markSeen(prefs, current);
                break;
            case SHOW:
                open(a, prefs, lines, pictures, current);
                break;
            default:
                break;
        }
    }

    /** Opens it whenever asked (a tap on the version line at the bottom of
     *  SAI Pen's screen); nothing when this release has no lines. */
    public static void show(Activity a, SharedPreferences prefs) {
        String[] lines = a.getResources().getStringArray(R.array.saipen_whats_new);
        if (lines.length > 0) open(a, prefs, lines, pictures(a, lines.length), versionCode(a));
    }

    private static void open(Activity a, SharedPreferences prefs, String[] lines, int[] pictures, long current) {
        CheatSheetDialog.Build b = new CheatSheetDialog.Build(a, prefs);
        b.open(a.getString(R.string.saipen_whats_new_title, versionName(a)), () -> {
            for (int i = 0; i < lines.length; i++) {
                b.bullet(lines[i]);
                if (pictures[i] != 0) b.picture(pictures[i]);
            }
            b.note(a.getString(R.string.saipen_whats_new_cheat));
        }, () -> { if (current > 0) markSeen(prefs, current); });
    }

    /** Item N: the picture under line N, 0 for none. */
    private static int[] pictures(Activity a, int n) {
        int[] p = new int[n];
        TypedArray t = a.getResources().obtainTypedArray(R.array.saipen_whats_new_pictures);
        for (int i = 0; i < Math.min(t.length(), n); i++) p[i] = t.getResourceId(i, 0);
        t.recycle();
        return p;
    }

    private static void markSeen(SharedPreferences prefs, long code) {
        prefs.edit().putLong(WhatsNew.PREF_WHATS_NEW_SEEN, code).apply();
    }

    @SuppressWarnings("deprecation")
    private static long versionCode(Activity a) {
        try {
            android.content.pm.PackageInfo p = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            return android.os.Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        }
        catch (Exception e) {
            return 0;   /* step() then does nothing */
        }
    }

    private static String versionName(Activity a) {
        try {
            String n = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
            /* the owner's own builds carry "-ametrien" and more after the version */
            int dash = n.indexOf('-');
            return dash > 0 ? n.substring(0, dash) : n;
        }
        catch (Exception e) {
            return "";
        }
    }
}

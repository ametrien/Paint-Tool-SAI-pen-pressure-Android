package com.winlator.saipen;

import android.app.Activity;
import android.content.SharedPreferences;

import com.winlator.R;

/** "What's new in <version>" (WhatsNew), in the cheat sheet's frame. */
public final class WhatsNewDialog {
    private WhatsNewDialog() {}

    /** Opens it after an update, or notes a new install as seen; call it
     *  only when SAI Pen's screen is seen (not when SAI starts right away). */
    public static void showIfUpdated(Activity a, SharedPreferences prefs, boolean cheatSheetSeen) {
        long current = versionCode(a);
        String[] lines = a.getResources().getStringArray(R.array.saipen_whats_new);
        switch (WhatsNew.step(prefs.getLong(WhatsNew.PREF_WHATS_NEW_SEEN, 0), cheatSheetSeen, current, lines.length)) {
            case SEEN:
                markSeen(prefs, current);
                break;
            case SHOW:
                String version = versionName(a);
                CheatSheetDialog.Build b = new CheatSheetDialog.Build(a, prefs);
                b.open(a.getString(R.string.saipen_whats_new_title, version), () -> {
                    for (String l : lines) b.bullet(l);
                    b.note(a.getString(R.string.saipen_whats_new_cheat));
                }, () -> markSeen(prefs, current));
                break;
            default:
                break;
        }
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

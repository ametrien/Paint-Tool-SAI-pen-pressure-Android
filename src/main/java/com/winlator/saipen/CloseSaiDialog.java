package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;

import com.winlator.R;

/**
 * The message about a SAI that is too busy (BusySai) or stuck (StuckSai), with a way
 * out. It used to say only "save your drawing now", which a frozen SAI
 * cannot do; the only way out was to end the whole app (issue #12).
 */
final class CloseSaiDialog {
    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;

    private CloseSaiDialog() {}

    /** What is going on; OK goes on as before. On the UI thread. */
    static void tell(Activity activity, int title, String text) {
        new AlertDialog.Builder(activity, THEME)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(R.string.saipen_close_sai, (d, w) -> ask(activity))
            .show();
    }

    /** Asked once more: what was not saved is at stake. */
    private static void ask(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new AlertDialog.Builder(activity, THEME)
            .setTitle(R.string.saipen_close_sai_title)
            .setMessage(R.string.saipen_close_sai_text)
            .setPositiveButton(R.string.saipen_close_sai, (d, w) -> SaiSession.closeStuck())
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }
}

package com.winlator.saipen;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.winlator.R;

/**
 * The bug report page, where "Report a problem" goes: the report is copied,
 * the page opens, the person pastes it there and sends it themself. The
 * report is never in the page's address, where it would go to the site by
 * itself.
 */
final class ReportPage {
    static final String URL = "https://ametrien.dev/bug-report";

    private ReportPage() {}

    /** False (and it says so) if the text could not be copied. */
    static boolean copy(Context c, String text) {
        try {
            ClipboardManager cb = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cb.setPrimaryClip(ClipData.newPlainText("Pen", text));
            return true;
        }
        catch (RuntimeException e) {
            Guard.caught("copying the report", e);
            Toast.makeText(c, R.string.saipen_report_not_copied, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    static void copyAndOpen(Context c, String text) {
        if (!copy(c, text)) return;
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(URL)));
            Toast.makeText(c, R.string.saipen_report_page_opened, Toast.LENGTH_LONG).show();
        }
        catch (RuntimeException e) {
            /* no browser, or it is switched off */
            Toast.makeText(c, c.getString(R.string.saipen_report_page_none, URL), Toast.LENGTH_LONG).show();
        }
    }
}

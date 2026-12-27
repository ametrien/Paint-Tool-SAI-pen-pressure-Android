package com.winlator.saipen;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.widget.Toast;

import com.winlator.XServerDisplayActivity;

import com.winlator.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * "Share" in another app (the Gallery, a browser, My Files), then "Pen:
 * reference": the pictures are copied into F:\References (RefPictures). With
 * SAI open, SAI comes to the front and the reference window shows the first
 * of them; else the window opens with it when SAI is started.
 *
 * It has no screen of its own: only when the copying takes a while does it
 * say so, with a way to stop. Anyone may start it, so it reads only what
 * another app offers (RefAdd.mayRead), never a file of Pen's own.
 */
public final class AddReferenceActivity extends Activity {
    /** Pictures at most from one Share. */
    private static final int MAX = 100;
    private static final long TELL_AFTER_MS = 600;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private Thread copier;
    private AlertDialog progress;
    private volatile int at;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppLanguage.applyOld(this);
        SessionGuard.start(this);
        final List<Uri> uris = offered(getIntent());
        if (uris.isEmpty()) {
            say(getString(R.string.saipen_ref_cant_read));
            finish();
            return;
        }
        if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            say(getString(R.string.saipen_share_first));
            finish();
            return;
        }
        final File dir = new File(SaiPenSetup.drawingsFolder(), RecentDrawings.REFERENCES);
        copier = new Thread(Guard.wrap("a picture shared to Pen", () -> copyAll(uris, dir)), "SaiPenShared");
        copier.start();
        ui.postDelayed(() -> tellProgress(uris.size()), TELL_AFTER_MS);
    }

    /** The pictures in the Share that may be read. */
    @SuppressWarnings("deprecation")
    private List<Uri> offered(Intent i) {
        List<Uri> all = new ArrayList<>();
        try {
            if (Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())) {
                ArrayList<Parcelable> l = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (l != null) for (Parcelable p : l) if (p instanceof Uri && !all.contains(p)) all.add((Uri) p);
            }
            else {
                Parcelable p = i.getParcelableExtra(Intent.EXTRA_STREAM);
                if (p instanceof Uri) all.add((Uri) p);
            }
            if (all.isEmpty()) all = RefPictures.uris(i.getClipData(), null);
        }
        catch (RuntimeException e) {
            Guard.caught("a Share that could not be read", e);
        }
        List<Uri> ok = new ArrayList<>();
        for (Uri u : all) if (ok.size() < MAX && RefAdd.mayRead(u.getScheme(), u.getAuthority(), getPackageName())) ok.add(u);
        return ok;
    }

    private void copyAll(List<Uri> uris, File dir) {
        final long now = System.currentTimeMillis();
        File first = null;
        int bad = 0;
        for (int i = 0; i < uris.size() && !Thread.currentThread().isInterrupted(); i++) {
            at = i + 1;
            ui.post(() -> { if (progress != null) progress.setMessage(getString(R.string.saipen_ref_adding, at, uris.size())); });
            try {
                File f = RefPictures.add(this, dir, uris.get(i), RefAdd.at(now, i));
                if (first == null) first = f;
            }
            catch (Exception | OutOfMemoryError e) {
                if (Thread.currentThread().isInterrupted()) break;
                Guard.caught("a picture shared to Pen could not be added", e);
                bad++;
            }
        }
        final File show = first;
        final int failed = bad;
        ui.post(() -> copied(show, failed, uris.size()));
    }

    private void tellProgress(int n) {
        if (isFinishing() || isDestroyed() || copier == null || !copier.isAlive()) return;
        progress = new AlertDialog.Builder(this, SaiLauncherActivity.DIALOG_THEME)
            .setMessage(getString(R.string.saipen_ref_adding, Math.max(1, at), n))
            .setNegativeButton(android.R.string.cancel, (d, w) -> copier.interrupt())
            .setCancelable(false)
            .show();
    }

    private void copied(File first, int failed, int n) {
        ui.removeCallbacksAndMessages(null);
        if (progress != null) progress.dismiss();
        progress = null;
        if (failed > 0) say(n == 1 ? getString(R.string.saipen_ref_cant_read) : getString(R.string.saipen_ref_some_unread, failed, n));
        if (first != null) {
            boolean ready = ReferencePanel.isReady();
            ReferencePanel.showShared(this, first);
            if (!ready || !saiToFront()) say(getString(R.string.saipen_share_later));
        }
        finish();
    }

    /** SAI's screen, if it is open, comes to the front. */
    private boolean saiToFront() {
        ActivityManager am = getSystemService(ActivityManager.class);
        if (am == null) return false;
        for (ActivityManager.AppTask t : am.getAppTasks()) {
            try {
                ActivityManager.RecentTaskInfo info = t.getTaskInfo();
                for (ComponentName c : new ComponentName[] {info.topActivity, info.baseActivity}) {
                    if (c == null || !(c.getClassName().equals(XServerDisplayActivity.class.getName())
                        || c.getClassName().equals(SaiLauncherActivity.class.getName()))) continue;
                    t.moveToFront();
                    return true;
                }
            }
            catch (RuntimeException e) {
                /* the task went away just now */
                Guard.caught("bringing SAI to the front for a shared picture", e);
            }
        }
        return false;
    }

    private void say(String text) {
        Toast.makeText(getApplicationContext(), text, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (progress != null) progress.dismiss();
        if (copier != null) copier.interrupt();
        super.onDestroy();
    }
}

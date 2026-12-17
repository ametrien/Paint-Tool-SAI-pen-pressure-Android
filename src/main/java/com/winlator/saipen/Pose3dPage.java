package com.winlator.saipen;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * The start screen's 3D page (owner, 2026-12-17): the reference window's 3D
 * body (Pose3dView) on Pen's own screen, to set up a pose, a view and a light
 * before SAI starts and keep them under My poses (Pose3dPresets). The same
 * poses are in the reference window over SAI (Ref, 3D, menu, My poses).
 *
 * Only the two bodies (Woman, Man) can be posed. Own models (.glb in F:\3D
 * models, added here or in the Files app) can be turned and lit, not posed.
 *
 * The WebView exists only while the page is open: a 3D view costs memory and
 * battery, and nothing of it is needed on the start screen.
 */
final class Pose3dPage {
    private final Activity activity;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final FrameLayout frame;
    private final LinearLayout list;
    private final TextView modelsLine;
    private WebView web;

    Pose3dPage(Activity a) {
        activity = a;
        frame = a.findViewById(R.id.SaiPen3dFrame);
        list = a.findViewById(R.id.SaiPen3dPoses);
        modelsLine = a.findViewById(R.id.SaiPen3dModelsCount);
    }

    /** The page was opened: the 3D view, the poses, the models. */
    @SuppressLint("ClickableViewAccessibility")
    void show() {
        if (web == null) {
            web = Pose3dView.make(activity, new Bridge());
            /* a finger on the body turns the view, not the page's scroll */
            web.setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) v.getParent().requestDisallowInterceptTouchEvent(true);
                return false;
            });
            frame.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        refresh();
    }

    /** The page was closed (or the screen goes): no 3D view in the background. */
    void hide() {
        if (web == null) return;
        frame.removeView(web);
        web.destroy();
        web = null;
    }

    /** My poses as rows (name; Rename, Delete), and the own models' line. */
    void refresh() {
        List<String> names = Pose3dPresets.names(Pose3dPresets.folder());
        list.removeAllViews();
        if (names.isEmpty()) {
            TextView none = new TextView(activity, null, 0, R.style.SaiPenRowSub);
            none.setText(R.string.saipen_3d_poses_none);
            list.addView(none);
        }
        for (String n : names) list.addView(row(n));
        String[] models = Pose3dView.ownFolder().list();
        int count = 0;
        if (models != null) for (String m : models) if (Pose3dView.isModelFile(m)) count++;
        modelsLine.setText(count == 0 ? activity.getString(R.string.saipen_3d_models_none)
            : activity.getResources().getQuantityString(R.plurals.saipen_3d_n_models, count, count));
    }

    private View row(String name) {
        LinearLayout r = new LinearLayout(activity);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Math.round(6 * activity.getResources().getDisplayMetrics().density);
        r.setPadding(0, pad, 0, pad);
        TextView t = new TextView(activity, null, 0, R.style.SaiPenRowTitle);
        t.setText(name);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(pill(R.string.saipen_3d_rename, v -> rename(name)));
        r.addView(pill(R.string.saipen_3d_delete, v -> delete(name)));
        return r;
    }

    private TextView pill(int text, View.OnClickListener click) {
        TextView p = new TextView(activity, null, 0, R.style.SaiPenNote);
        p.setText(text);
        p.setBackgroundResource(R.drawable.saipen_row);
        int pad = Math.round(8 * activity.getResources().getDisplayMetrics().density);
        p.setPadding(pad, pad, pad, pad);
        p.setOnClickListener(click);
        return p;
    }

    private void rename(String name) {
        EditText field = new EditText(activity);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setSingleLine(true);
        field.setText(name);
        field.setSelectAllOnFocus(true);
        new AlertDialog.Builder(activity, SaiLauncherActivity.DIALOG_THEME).setTitle(R.string.saipen_3d_rename)
            .setView(field)
            .setPositiveButton(android.R.string.ok, (d, w) -> {
                if (!Pose3dPresets.rename(Pose3dPresets.folder(), name, field.getText().toString()))
                    android.widget.Toast.makeText(activity, R.string.saipen_3d_rename_failed, android.widget.Toast.LENGTH_SHORT).show();
                changed();
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    private void delete(String name) {
        new AlertDialog.Builder(activity, SaiLauncherActivity.DIALOG_THEME)
            .setMessage(activity.getString(R.string.saipen_3d_delete_ask, name))
            .setPositiveButton(R.string.saipen_3d_delete, (d, w) -> {
                Pose3dPresets.delete(Pose3dPresets.folder(), name);
                changed();
            })
            .setNegativeButton(android.R.string.cancel, null).show();
    }

    /** A pose renamed, deleted or saved: the rows and the page's chips. */
    private void changed() {
        refresh();
        if (web != null) web.evaluateJavascript("window.penPresetsChanged && window.penPresetsChanged()", null);
    }

    /** Own models added: the 3D view lists them again. */
    void modelsChanged() {
        refresh();
        if (web != null) web.reload();
    }

    /**
     * Copies a picked .glb into F:\3D models. False if it is not a binary
     * glTF ("glTF" at the start), too big, or could not be written.
     */
    static boolean addModel(File dir, String name, InputStream in) throws IOException {
        String n = OwnFonts.baseName(name);
        if (!Pose3dView.isModelFile(n)) return false;
        dir.mkdirs();
        File tmp = new File(dir, ".adding-" + n);
        long size = 0;
        byte[] head = new byte[4];
        try (OutputStream o = new FileOutputStream(tmp)) {
            byte[] buf = new byte[64 * 1024];
            int r;
            while ((r = in.read(buf)) > 0) {
                if (size < 4) System.arraycopy(buf, 0, head, (int) size, (int) Math.min(4 - size, r));
                size += r;
                if (size > Pose3dView.OWN_MAX_BYTES) break;
                o.write(buf, 0, r);
            }
        }
        boolean glb = head[0] == 'g' && head[1] == 'l' && head[2] == 'T' && head[3] == 'F';
        File to = new File(dir, n);
        if (!glb || size > Pose3dView.OWN_MAX_BYTES || (to.exists() && !to.delete()) || !tmp.renameTo(to)) {
            tmp.delete();
            return false;
        }
        return true;
    }

    /** What the page may ask of the app here: the same as in the reference
     *  window, without the window's own things (its height, ⇋, a picture). */
    private final class Bridge {
        @JavascriptInterface
        public String state() {
            return PreferenceManager.getDefaultSharedPreferences(activity).getString(ReferencePanel.PREF_3D_STATE, null);
        }

        @JavascriptInterface
        public void saveState(String json) {
            if (json == null || json.length() > 200_000) return;
            PreferenceManager.getDefaultSharedPreferences(activity).edit().putString(ReferencePanel.PREF_3D_STATE, json).apply();
        }

        @JavascriptInterface
        public void panelHeight(float cssPx) {
            /* the page has room of its own here */
        }

        @JavascriptInterface
        public void flipped(boolean on) {
            /* no ⇋ outside the reference window */
        }

        @JavascriptInterface
        public String presetNames() {
            return Pose3dPresets.json(Pose3dPresets.names(Pose3dPresets.folder()));
        }

        @JavascriptInterface
        public String preset(String name) {
            return Pose3dPresets.read(Pose3dPresets.folder(), name);
        }

        @JavascriptInterface
        public String savePreset(String json, String base) {
            String n = Pose3dPresets.save(Pose3dPresets.folder(), json, base);
            ui.post(Pose3dPage.this::refresh);
            return n;
        }
    }
}

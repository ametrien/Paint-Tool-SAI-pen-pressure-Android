package com.winlator.saipen;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import com.winlator.R;

/**
 * Names for one's own 3D poses (Pose3dPresets), the same on Pen's 3D page and
 * in the reference window over SAI: a new pose is named before it is kept
 * (owner, 2026-12-17: "never given a chance to change the name"), and a long
 * press on one renames or deletes it.
 */
final class PoseNames {
    private PoseNames() {}

    /** Asks for the new pose's name (the next free "Pose n" offered); kept on OK. */
    static void askAndSave(Activity a, String json, String base, Runnable changed) {
        String offer = Pose3dPresets.nextName(Pose3dPresets.folder(), base);
        ask(a, R.string.saipen_3d_name_pose, offer != null ? offer : base, typed -> {
            if (Pose3dPresets.saveAs(Pose3dPresets.folder(), json, typed) == null) {
                Toast.makeText(a, R.string.saipen_3d_rename_failed, Toast.LENGTH_SHORT).show();
                askAgain(a, json, typed, changed);
                return;
            }
            changed.run();
        });
    }

    private static void askAgain(Activity a, String json, String typed, Runnable changed) {
        ask(a, R.string.saipen_3d_name_pose, typed, again -> {
            if (Pose3dPresets.saveAs(Pose3dPresets.folder(), json, again) == null) {
                Toast.makeText(a, R.string.saipen_3d_rename_failed, Toast.LENGTH_SHORT).show();
                askAgain(a, json, again, changed);
                return;
            }
            changed.run();
        });
    }

    /** Rename or Delete, for a long press on a pose. */
    static void manage(Activity a, String name, Runnable changed) {
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setTitle(name)
            .setPositiveButton(R.string.saipen_3d_rename, (d, w) -> rename(a, name, changed))
            .setNeutralButton(R.string.saipen_3d_delete, (d, w) -> delete(a, name, changed))
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    static void rename(Activity a, String name, Runnable changed) {
        ask(a, R.string.saipen_3d_rename, name, typed -> {
            if (!Pose3dPresets.rename(Pose3dPresets.folder(), name, typed))
                Toast.makeText(a, R.string.saipen_3d_rename_failed, Toast.LENGTH_SHORT).show();
            changed.run();
        });
    }

    static void delete(Activity a, String name, Runnable changed) {
        new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME)
            .setMessage(a.getString(R.string.saipen_3d_delete_ask, name))
            .setPositiveButton(R.string.saipen_3d_delete, (d, w) -> {
                Pose3dPresets.delete(Pose3dPresets.folder(), name);
                changed.run();
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    private interface Named { void got(String name); }

    private static void ask(Activity a, int title, String text, Named done) {
        EditText field = new EditText(a);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setSingleLine(true);
        field.setText(text);
        field.setSelectAllOnFocus(true);
        AlertDialog d = new AlertDialog.Builder(a, SaiLauncherActivity.DIALOG_THEME).setTitle(title)
            .setView(field)
            .setPositiveButton(android.R.string.ok, (x, w) -> done.got(field.getText().toString()))
            .setNegativeButton(android.R.string.cancel, null)
            .create();
        if (d.getWindow() != null) d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        field.requestFocus();
    }
}

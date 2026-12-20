package com.winlator.saipen;

import android.app.Activity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.winhandler.SaiPenRequests;

/**
 * The Windows tab of the settings over SAI (GesturesOverlay, four fingers
 * held): for a SAI window nobody can reach or SAI not reacting to taps.
 * Gather SAI's windows: each of SAI's windows back on the screen, none bigger
 * than it (a floating view maximized past the screen, 2026-12-11), then Bring
 * SAI back with the question SAI waits for in front. Bring SAI back alone:
 * SAI's window to the whole screen, in front. Each closes the settings first,
 * so the result is in sight. Window places and sizes only (winhandler.exe),
 * nothing typed or clicked in SAI.
 */
public final class WindowsTab {
    private WindowsTab() {}

    /** close: closes the settings window (before the request goes). */
    public static void build(Activity a, LinearLayout body, Runnable close) {
        body.removeAllViews();
        TextView intro = new TextView(a, null, 0, R.style.SaiPenNote);
        intro.setText(R.string.saipen_windows_intro);
        body.addView(intro);
        body.addView(button(a, R.string.saipen_windows_gather, () -> {
            close.run();
            SaiPenRequests.gatherSai();
        }));
        body.addView(note(a, R.string.saipen_windows_gather_note));
        body.addView(button(a, R.string.saipen_action_bring_back, () -> {
            close.run();
            SaiPenRequests.bringBackSai();
        }));
        body.addView(note(a, R.string.saipen_windows_back_note));
        /* landscape <-> portrait: a restart, SAI asks to save first (ScreenTurn) */
        if (a instanceof com.winlator.XServerDisplayActivity) {
            boolean portrait = ScreenTurn.portrait(a);
            Button turn = button(a, portrait ? R.string.saipen_turn_to_landscape : R.string.saipen_turn_to_portrait, () -> {
                close.run();
                ScreenTurn.requestTurn(a, ((com.winlator.XServerDisplayActivity) a).getWinHandler());
            });
            /* the direction it turns to, as beside Start */
            turn.setCompoundDrawablesRelativeWithIntrinsicBounds(
                portrait ? R.drawable.ic_saipen_landscape : R.drawable.ic_saipen_portrait, 0, 0, 0);
            turn.setCompoundDrawablePadding(Math.round(8 * a.getResources().getDisplayMetrics().density));
            body.addView(turn);
            body.addView(note(a, R.string.saipen_turn_note));
        }
    }

    private static Button button(Activity a, int text, Runnable click) {
        Button b = new Button(a, null, 0, R.style.SaiPenButton);
        b.setText(text);
        b.setOnClickListener(v -> click.run());
        return b;
    }

    private static TextView note(Activity a, int text) {
        TextView t = new TextView(a, null, 0, R.style.SaiPenNote);
        t.setText(text);
        return t;
    }
}

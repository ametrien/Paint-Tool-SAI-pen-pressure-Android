package com.winlator.saipen;

import android.text.InputType;
import android.util.Log;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

import com.winlator.winhandler.SaiPenRequests;

/**
 * What the tablet's keyboard (three-finger tap) talks to while SAI is on
 * the screen.
 *
 * Without it SAI's screen was no text field to Android: keyboards could only
 * send single keys, so Latin letters arrived but a Japanese (or Chinese,
 * Korean...) keyboard had no way to hand over the word it builds from
 * kana and converts to kanji. Now the keyboard sees a text field: it builds
 * the word in its own bar and, when the person picks it, commits it here,
 * and TypedText sends it on to SAI.
 *
 * Nothing is kept: the field always looks empty to the keyboard, so
 * Backspace and Enter come as keys, as before.
 */
public final class TextInputConnection extends BaseInputConnection {
    private static final String TAG = "SaiPen";
    private final View view;
    /** the word the keyboard is building: not sent until it is committed */
    private CharSequence composing = "";

    private TextInputConnection(View view) {
        super(view, false);
        this.view = view;
    }

    /** For a View's onCreateInputConnection. */
    public static InputConnection create(View view, EditorInfo out) {
        /* a text field, so Japanese and other keyboards can build words;
         * no suggestions, so Latin keyboards still send letter by letter */
        out.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        /* never the whole-screen typing box of landscape: SAI stays in view */
        out.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI
            | EditorInfo.IME_ACTION_NONE;
        out.initialSelStart = 0;
        out.initialSelEnd = 0;
        Log.i(TAG, "keyboard: a text field over SAI");
        return new TextInputConnection(view);
    }

    @Override
    public boolean commitText(CharSequence text, int newCursorPosition) {
        composing = "";
        send(text);
        return true;
    }

    @Override
    public boolean setComposingText(CharSequence text, int newCursorPosition) {
        composing = text == null ? "" : text;
        return true;
    }

    @Override
    public boolean finishComposingText() {
        CharSequence c = composing;
        composing = "";
        if (c.length() > 0) send(c);
        return true;
    }

    @Override
    public boolean deleteSurroundingText(int beforeLength, int afterLength) {
        for (int i = 0; i < beforeLength; i++) tap(KeyEvent.KEYCODE_DEL);
        for (int i = 0; i < afterLength; i++) tap(KeyEvent.KEYCODE_FORWARD_DEL);
        return true;
    }

    @Override
    public boolean performEditorAction(int actionCode) {
        tap(KeyEvent.KEYCODE_ENTER);
        return true;
    }

    @Override
    public CharSequence getTextBeforeCursor(int length, int flags) {
        return "";
    }

    @Override
    public CharSequence getTextAfterCursor(int length, int flags) {
        return "";
    }

    private void send(CharSequence text) {
        if (text == null || text.length() == 0) return;
        if (TypedText.asKeys(text)) {
            KeyEvent[] events = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
                .getEvents(text.toString().toCharArray());
            if (events != null) {
                for (KeyEvent e : events) sendKeyEvent(e);
                return;
            }
        }
        Log.i(TAG, "keyboard text as characters: " + text.length() + " unit(s)");
        SaiPenRequests.typeText(text.toString());
    }

    private void tap(int keyCode) {
        sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
    }
}

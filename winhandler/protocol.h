/*
 * The wire between winhandler.exe and the app (WinHandler.java): reading the
 * app's requests and packing our answers. Plain C, no Windows calls, so
 * tests/test_winhandler_protocol.c runs it on any machine. winhandler.c
 * describes every message.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#ifndef WH_PROTOCOL_H
#define WH_PROTOCOL_H

#include <stdint.h>
#include <stddef.h>
#include <string.h>
#include <stdio.h>
#include <wchar.h>

#define WH_CLIENT_PORT 7946   /* we listen here (WinHandler.CLIENT_PORT) */
#define WH_SERVER_PORT 7947   /* the app listens here (WinHandler.SERVER_PORT) */
#define WH_REQUEST_MAX 256    /* the app's sendData buffer */

/* RequestCodes.java */
enum {
    WH_EXIT = 0, WH_INIT = 1, WH_EXEC = 2, WH_KILL_PROCESS = 3, WH_LIST_PROCESSES = 4,
    WH_GET_PROCESS = 5, WH_SET_PROCESS_AFFINITY = 6, WH_MOUSE_EVENT = 7,
    WH_KEYBOARD_EVENT = 11, WH_BRING_TO_FRONT = 12, WH_CURSOR_POS_FEEDBACK = 13,
    WH_SET_CLIPBOARD_DATA = 14, WH_OPEN_URL = 15, WH_SHOW_DESKTOP = 18, WH_SHOW_WINDOW = 20,
    WH_GET_EXECUTABLE_PATH = 21
};

/* SAI Pen's own requests, far from Winlator's codes (0 to 22) so a new one
 * of theirs cannot mean the same byte. SaiPenRequests.java sends them. */
enum {
    WH_CLOSE_SAI = 100, WH_RESTORE_SAI = 101,
    /* us -> app: the program we started has ended; then its exit code
     * (GetExitCodeProcess, uint32). 0 is SAI closing itself; a crash is an
     * exception code such as 0xC0000005. SaiEnded tells them apart. */
    WH_PROGRAM_EXIT = 102,
    /* app -> us: Bring SAI back (on-screen keys, gestures): SAI's window to
     * the whole screen whatever was done to it (wh_bring_back_step) */
    WH_BRING_BACK_SAI = 103,
    /* app -> us: text the tablet's keyboard has finished (Japanese, Chinese,
     * accents...), typed into SAI as Unicode characters (wh_read_text) */
    WH_TYPE_TEXT = 104,
    /* app -> us: where SAI's windows go when the X screen is wider than the
     * tablet (a second screen, saipen/SecondScreen): see SAI_LAYOUT below */
    WH_SAI_LAYOUT = 105,
    /* app -> us: Gather SAI's windows (the Windows tab over SAI): each of
     * SAI's windows back on the screen, none bigger than it, a maximized one
     * made normal; then Bring SAI back, its question in front
     * (wh_gather_target). */
    WH_GATHER_SAI = 106,
    /* app -> us: SAI has not answered for half a minute, or Close SAI was
     * chosen and it is about to be ended: whose code it is in (wh_spots below), for the
     * report. The answer is a small text file, WH_WHERE_FILE. */
    WH_WHERE_SAI = 107,
    /* app -> us: how is SAI's window now? us -> app: the same code and one
     * byte, wh_sai_state_answer below. For the side menu's Exit: CLOSE_SAI
     * alone does not tell whether SAI did anything (saipen/SaiExit). */
    WH_SAI_STATE = 108,
    /* us -> app: SAI is not the active window though nothing of its own is
     * open over it (wh_lost_step, wh_pack_lost). The app makes it active
     * again (saipen/SaiWake). */
    WH_SAI_LOST = 109,
    /* app -> us: is this point on one of SAI's canvases? us -> app: the same
     * code, the question's number and a byte (wh_pack_canvas_at). A finger's tap
     * presses SAI's buttons, but on the canvas it was a dot (saipen/CanvasTap). */
    WH_CANVAS_AT = 110
};

/* WHERE_SAI's answer, whole or not there at all; SaiPenRequests.WHERE_FILE */
#define WH_WHERE_FILE "saipen_stuck.txt"

/* TYPE_TEXT: int n, then n UTF-16LE units. The app's 256-byte buffer holds
 * at most this many after the code and the count; longer text comes in
 * several requests (SaiPenRequests.typeText splits it). */
#define WH_TEXT_MAX ((WH_REQUEST_MAX - 1 - 4) / 2)
/* a TYPE_TEXT unit that is a Backspace key press, not a character
 * (TypedText.BACKSPACE): the keyboard's word corrected in order */
#define WH_TEXT_BACKSPACE 0x08

/* ---- reading a request -------------------------------------------------- */

struct wh_reader {
    const unsigned char *d;
    int len;
    int pos;     /* starts at 1: byte 0 is the request code */
};

static inline int wh_has(const struct wh_reader *r, int n)
{
    return n >= 0 && r->pos >= 0 && r->pos + n <= r->len;
}

static inline int wh_read_u8(struct wh_reader *r)
{
    if (!wh_has(r, 1)) { r->pos = r->len + 1; return -1; }
    return r->d[r->pos++];
}

static inline int32_t wh_read_i32(struct wh_reader *r)
{
    if (!wh_has(r, 4)) { r->pos = r->len + 1; return 0; }
    const unsigned char *p = r->d + r->pos;
    r->pos += 4;
    return (int32_t)((uint32_t)p[0] | (uint32_t)p[1] << 8 | (uint32_t)p[2] << 16 | (uint32_t)p[3] << 24);
}

static inline int16_t wh_read_i16(struct wh_reader *r)
{
    if (!wh_has(r, 2)) { r->pos = r->len + 1; return 0; }
    const unsigned char *p = r->d + r->pos;
    r->pos += 2;
    return (int16_t)((uint16_t)p[0] | (uint16_t)p[1] << 8);
}

static inline int64_t wh_read_i64(struct wh_reader *r)
{
    if (!wh_has(r, 8)) { r->pos = r->len + 1; return 0; }
    uint64_t v = 0;
    for (int i = 7; i >= 0; i--) v = v << 8 | r->d[r->pos + i];
    r->pos += 8;
    return (int64_t)v;
}

/* an int length, then that many bytes: where they start, and *n; NULL (and
 * *n = 0) when the length is negative or runs past the datagram */
static inline const char *wh_read_bytes(struct wh_reader *r, int *n)
{
    int32_t len = wh_read_i32(r);
    *n = 0;
    if (r->pos > r->len || len < 0 || !wh_has(r, len)) { r->pos = r->len + 1; return NULL; }
    const char *s = (const char *)r->d + r->pos;
    r->pos += len;
    *n = len;
    return s;
}

/* n bytes into a 0-terminated string of at most size - 1 of them */
static inline void wh_copy_string(char *out, size_t size, const char *s, int n)
{
    if (size == 0) return;
    size_t k = n < 0 ? 0 : (size_t)n;
    if (k > size - 1) k = size - 1;
    if (k) memcpy(out, s, k);
    out[k] = 0;
}

struct wh_mouse {
    uint32_t flags;    /* MOUSEEVENTF_*, MouseEventFlags.java */
    int dx, dy, wheel;
    int feedback;      /* 1: answer with the cursor position */
};

/* MOUSE_EVENT: int 10, int flags, short dx, short dy, short wheel, byte feedback */
static inline int wh_read_mouse(struct wh_reader *r, struct wh_mouse *m)
{
    int32_t len = wh_read_i32(r);
    m->flags = (uint32_t)wh_read_i32(r);
    m->dx = wh_read_i16(r);
    m->dy = wh_read_i16(r);
    m->wheel = wh_read_i16(r);
    m->feedback = wh_read_u8(r) == 1;
    return len == 10 && r->pos <= r->len;
}

/* TYPE_TEXT: the units into out (room for WH_TEXT_MAX); how many, or -1 if
 * the count is out of range or runs past the datagram */
static inline int wh_read_text(struct wh_reader *r, uint16_t out[WH_TEXT_MAX])
{
    int32_t n = wh_read_i32(r);
    if (r->pos > r->len || n < 0 || n > WH_TEXT_MAX || !wh_has(r, 2 * n)) { r->pos = r->len + 1; return -1; }
    for (int i = 0; i < n; i++) out[i] = (uint16_t)wh_read_i16(r);
    return n;
}

/* ---- packing an answer ------------------------------------------------- */

static inline void wh_put_i16(unsigned char *p, int16_t v)
{
    p[0] = (unsigned char)(v & 0xff);
    p[1] = (unsigned char)((uint16_t)v >> 8);
}

static inline void wh_put_i32(unsigned char *p, int32_t v)
{
    for (int i = 0; i < 4; i++) p[i] = (unsigned char)((uint32_t)v >> (8 * i));
}

static inline void wh_put_i64(unsigned char *p, int64_t v)
{
    for (int i = 0; i < 8; i++) p[i] = (unsigned char)((uint64_t)v >> (8 * i));
}

#define WH_PROGRAM_EXIT_SIZE (1 + 4)

/* PROGRAM_EXIT: byte 102, int exit code */
static inline void wh_program_exit(unsigned char out[WH_PROGRAM_EXIT_SIZE], uint32_t code)
{
    out[0] = WH_PROGRAM_EXIT;
    wh_put_i32(out + 1, (int32_t)code);
}

/* code + int: OPEN_URL and GET_EXECUTABLE_PATH, before their data datagram */
static inline void wh_pack_header(unsigned char out[5], int code, int32_t n)
{
    out[0] = (unsigned char)code;
    wh_put_i32(out + 1, n);
}

static inline void wh_pack_cursor(unsigned char out[5], int16_t x, int16_t y)
{
    out[0] = WH_CURSOR_POS_FEEDBACK;
    wh_put_i16(out + 1, x);
    wh_put_i16(out + 3, y);
}

struct wh_process {
    uint32_t pid;
    uint64_t memory;     /* working set, bytes */
    uint32_t affinity;
    int wow64;
    char name[32];       /* ANSI, not always 0-terminated in the packet */
};

/* GET_PROCESS: what WinHandler.handleRequest reads, in that order */
#define WH_PROCESS_SIZE (1 + 4 + 2 + 2 + 4 + 8 + 4 + 1 + 32)

static inline void wh_pack_process(unsigned char out[WH_PROCESS_SIZE], uint16_t count, uint16_t index,
                                   const struct wh_process *p)
{
    memset(out, 0, WH_PROCESS_SIZE);
    out[0] = WH_GET_PROCESS;
    wh_put_i32(out + 1, 0);              /* skipped by the app */
    wh_put_i16(out + 5, (int16_t)count);
    wh_put_i16(out + 7, (int16_t)index);
    wh_put_i32(out + 9, (int32_t)p->pid);
    wh_put_i64(out + 13, (int64_t)p->memory);
    wh_put_i32(out + 21, (int32_t)p->affinity);
    out[25] = p->wow64 ? 1 : 0;
    memcpy(out + 26, p->name, 32);
}

/*
 * Maximize SAI's main window when SAI starts, every start: SAI may open at a
 * size it remembered (a PC's, after its settings were brought over) and
 * leave the rest of the screen black. winhandler.exe looks for the window
 * (wh_maximize_next_ms says how often); this decides what to do with what it saw.
 *
 * For each SAI process (pid), from the moment its main window is first seen
 * and for WH_MAXIMIZE_MS after: if the window is not maximized (and not
 * minimized), maximize it. SAI may put its saved size back just after
 * showing the window, so one maximize is not enough. After that the window
 * is left alone: the person may make it smaller on purpose.
 *
 * A minimized SAI is restored, always, at any time: the Wine desktop has no
 * taskbar (nogui), so a SAI minimized with its title bar's button had
 * nowhere to come back from, only a black screen. SW_RESTORE gives back the
 * size it had, maximized if it was.
 */
#define WH_MAXIMIZE_MS 3000

enum { WH_SHOW_NOTHING = 0, WH_SHOW_MAXIMIZE = 1, WH_SHOW_RESTORE = 2 };

struct wh_maximize {
    uint32_t pid;             /* the SAI process last seen; 0: none yet */
    int64_t first_seen_ms;
};

static inline int wh_maximize_step(struct wh_maximize *m, uint32_t pid, int zoomed, int iconic, int64_t now_ms)
{
    if (pid == 0) return WH_SHOW_NOTHING;
    if (pid != m->pid) {
        m->pid = pid;
        m->first_seen_ms = now_ms;
    }
    if (iconic) return WH_SHOW_RESTORE;
    if (now_ms - m->first_seen_ms > WH_MAXIMIZE_MS) return WH_SHOW_NOTHING;
    return zoomed ? WH_SHOW_NOTHING : WH_SHOW_MAXIMIZE;
}

/*
 * RESTORE_SAI: the app saw SAI's window go (SaiSession). It may be closing,
 * or minimized: only a minimized one is restored, so a SAI that is closing
 * is left to close. Without this the slow look (WH_LOOK_SLOW_MS) would
 * bring it back too, only later.
 */
static inline int wh_restore_step(int found, int iconic)
{
    return found && iconic;
}

/*
 * BRING_BACK_SAI: the person asked for it, so SAI's window comes back
 * however it was left: minimized (restored first), made smaller or moved
 * with its title bar (maximized: the whole screen again), behind another
 * window (to the front). A bit mask of what to do, in that order.
 */
enum { WH_BACK_RESTORE = 1, WH_BACK_MAXIMIZE = 2, WH_BACK_FRONT = 4 };

static inline int wh_bring_back_step(int found, int iconic, int zoomed)
{
    if (!found) return 0;
    int what = WH_BACK_FRONT;
    if (iconic) what |= WH_BACK_RESTORE;
    /* a restored window has the size it had before: maximized only if it was */
    if (iconic || !zoomed) what |= WH_BACK_MAXIMIZE;
    return what;
}

/*
 * SAI's question behind its own window (2026-12-11, on the author's tablet):
 * SAI had been swiped away, and at the next start its "Aborted Works" question
 * came 16 s after its main window, stayed BEHIND it and never became the
 * active window. While a question is open SAI's main window is disabled and
 * takes no taps, so SAI looked frozen; its red cross stayed red (SAI greys it
 * only when its window loses the focus, and nothing had it). Whether this is
 * what others see as "SAI doesn't react" (#14, #18) is not known yet.
 * Windows keeps a window in front of the window that owns it; where that did
 * not happen, we do it, as a window manager would: the window's place in
 * front and the focus, nothing else.
 *
 * list: SAI's shown top-level windows, front first (EnumWindows' order).
 * Returns the index of the question to bring to the front, or -1:
 * - only while SAI's main window is disabled (SAI waits for an answer);
 * - a question: an enabled window that has an owner (SAI's question, or a
 *   question's own question); the frontmost of those behind the main window;
 * - with always (Bring SAI back, Exit SAI: the person asked): if none is
 *   behind, the frontmost one wherever it is, to give it the focus.
 */
struct wh_top { int is_main, enabled, owned; };

static inline int wh_hidden_question(const struct wh_top *list, int n, int always)
{
    int main_at = -1, front = -1;
    for (int i = 0; i < n; i++)
        if (list[i].is_main) { main_at = i; break; }
    if (main_at < 0 || list[main_at].enabled) return -1;
    for (int i = 0; i < n; i++) {
        if (list[i].is_main || !list[i].enabled || !list[i].owned) continue;
        if (i > main_at) return i;
        if (front < 0) front = i;
    }
    return always ? front : -1;
}

/* A question brought out by the person (Bring SAI back) must also be where
 * they can see it: moved, its size kept, to lie inside a screen of sw x sh
 * (its left and top edge win if it is bigger). Returns 1 and the new x, y in
 * out if it moves. */
static inline int wh_into_screen(const int32_t rect[4], int32_t sw, int32_t sh, int32_t out[2])
{
    int32_t x = rect[0], y = rect[1];
    if (x + rect[2] > sw) x = sw - rect[2];
    if (y + rect[3] > sh) y = sh - rect[3];
    if (x < 0) x = 0;
    if (y < 0) y = 0;
    if (x == rect[0] && y == rect[1]) return 0;
    out[0] = x;
    out[1] = y;
    return 1;
}

/*
 * GATHER_SAI: where one of SAI's other windows (a floating view, a question, a
 * tool window; not its main window) goes when the person asks to see them all:
 * no bigger than the screen (sw x sh), and wholly on it. A maximized one is
 * made normal first, by the caller (a maximized window can't be moved).
 * Returns 1 and the new x, y, w, h in out if it must change.
 */
static inline int wh_gather_target(const int32_t rect[4], int32_t sw, int32_t sh, int32_t out[4])
{
    int32_t r[4] = { rect[0], rect[1], rect[2] < sw ? rect[2] : sw, rect[3] < sh ? rect[3] : sh }, xy[2];
    if (wh_into_screen(r, sw, sh, xy)) {
        r[0] = xy[0];
        r[1] = xy[1];
    }
    if (r[0] == rect[0] && r[1] == rect[1] && r[2] == rect[2] && r[3] == rect[3]) return 0;
    memcpy(out, r, sizeof r);
    return 1;
}

/*
 * The window log (C:\saipen_windows.txt, in Report a problem): one line each
 * time the state of SAI's windows changes, seen at each look, so that a "SAI
 * doesn't react" report says what SAI showed then. Two causes are known: a
 * question hidden behind SAI's window (above), and SAI started inactive, so
 * that it eats clicks (#18; the Tab key woke it). The log tells them apart:
 * - how many windows: SAI's window and the windows it owns, shown;
 * - SAI's window takes input, or waits for an answer (disabled);
 * - the question (as wh_hidden_question picks it, wherever it is): in front of
 *   SAI's window or behind it, with its title (SAI's own text);
 * - the focus (the foreground window): SAI's window, the question, another of
 *   SAI's windows, a window that is not SAI's, or none.
 * Never the title of SAI's window or of a view: they hold drawing names.
 *
 * list as for wh_hidden_question; fg: the foreground window's index in it,
 * -1 if it is not SAI's, -2 if there is none. *question: its index, or -1.
 */
enum { WH_Q_NONE, WH_Q_FRONT, WH_Q_BEHIND };
enum { WH_FOCUS_NONE, WH_FOCUS_MAIN, WH_FOCUS_QUESTION, WH_FOCUS_OTHER_SAI, WH_FOCUS_NOT_SAI };

struct wh_sai_state { int found, windows, main_enabled, question, focus; };

static inline void wh_sai_state_of(const struct wh_top *list, int n, int fg, struct wh_sai_state *st, int *question)
{
    int main_at = -1;
    memset(st, 0, sizeof *st);
    *question = -1;
    for (int i = 0; i < n; i++)
        if (list[i].is_main) { main_at = i; break; }
    if (main_at < 0) return;
    st->found = 1;
    st->main_enabled = list[main_at].enabled;
    for (int i = 0; i < n; i++)
        if (list[i].is_main || list[i].owned) st->windows++;
    if (!st->main_enabled)
        for (int i = 0; i < n; i++)
            if (!list[i].is_main && list[i].enabled && list[i].owned) {
                *question = i;
                st->question = i > main_at ? WH_Q_BEHIND : WH_Q_FRONT;
                break;
            }
    st->focus = fg == -2 ? WH_FOCUS_NONE
              : fg < 0 || fg >= n ? WH_FOCUS_NOT_SAI
              : fg == main_at ? WH_FOCUS_MAIN
              : fg == *question ? WH_FOCUS_QUESTION
              : WH_FOCUS_OTHER_SAI;
}

static inline int wh_sai_state_same(const struct wh_sai_state *a, const struct wh_sai_state *b)
{
    return a->found == b->found && a->windows == b->windows && a->main_enabled == b->main_enabled
        && a->question == b->question && a->focus == b->focus;
}

/* The log line, without the time: "SAI: 2 windows; SAI's window waits for an
 * answer; question "Aborted Works" behind SAI's window; focus: none". */
static inline void wh_sai_state_text(const struct wh_sai_state *st, const char *question_title, char *out, size_t size)
{
    static const char *const focus[] = { "none", "SAI's window", "the question", "another of SAI's windows", "not SAI" };
    if (size == 0) return;
    if (!st->found) {
        snprintf(out, size, "SAI: no window");
        return;
    }
    char q[160] = "";
    if (st->question != WH_Q_NONE)
        snprintf(q, sizeof q, "; question \"%.100s\" %s", question_title ? question_title : "",
                 st->question == WH_Q_BEHIND ? "BEHIND SAI's window" : "in front");
    else if (!st->main_enabled)
        snprintf(q, sizeof q, "; no question found");
    snprintf(out, size, "SAI: %d window%s; SAI's window %s%s; focus: %s", st->windows, st->windows == 1 ? "" : "s",
             st->main_enabled ? "takes input" : "waits for an answer", q,
             st->focus >= 0 && st->focus <= WH_FOCUS_NOT_SAI ? focus[st->focus] : "?");
}

/*
 * SAI_LOST: SAI is not the active window any more, and then it eats every tap
 * on the canvas as one that only activates it (issues #14, #18). The app wakes
 * SAI at its start by itself; this is for any later moment.
 *
 * Told only when it is safe to take the focus back:
 * - SAI's window takes input and is the only one of SAI's: a menu or a
 *   floating view of its own could end up behind it. While a question of SAI's
 *   is open, that is given the focus instead (WH_LOST_QUESTION), by
 *   winhandler.exe itself: without it the keys do not reach the question
 *   (Galaxy Tab S6 Lite, 2026-12-23, New Canvas);
 * - the focus is really elsewhere, or nowhere: a hidden window of SAI's own
 *   that has it (fg_is_sais) is SAI's business. So nothing typed into SAI is
 *   ever broken off: the keys do not go to SAI at that moment anyway.
 * And only once it lasted WH_LOST_MS, for the focus is nowhere for a moment
 * whenever it changes, and not in the first WH_LOST_SETTLED_MS of a SAI.
 *
 * THE TRAP: the app reaches SAI only through our DLL in it, and SAI loads that
 * last, 16 to 19 s after its window on a Galaxy Tab S6 Lite. Told before that,
 * nobody hears the app, and the tries are used up for nothing: so not before
 * the DLL is there, and the first WH_LOST_SETTLED_MS count from then. A
 * question needs no DLL.
 *
 * Never a fight over the focus: WH_LOST_TRIES times, then not again until SAI
 * has kept it for WH_LOST_HELD_MS.
 */
#define WH_LOST_MS 500
#define WH_LOST_SETTLED_MS 6000
#define WH_LOST_AGAIN_MS 4000
#define WH_LOST_TRIES 3
#define WH_LOST_HELD_MS 10000

struct wh_lost {
    uint32_t pid;             /* the SAI process looked at; 0: none yet */
    int64_t first_seen_ms;
    int hears;                /* our DLL is in it: since when */
    int64_t hears_ms;
    int lost, held;           /* the focus is away, is SAI's: since when */
    int64_t lost_ms, held_ms;
    int told;                 /* times told */
    int64_t told_ms;
};

enum { WH_LOST_NOTHING = 0, WH_LOST_TELL = 1, WH_LOST_QUESTION = 2 };

/* every look: nothing, tell the app now, or give SAI's question the focus.
 * `dll`: our DLL is in this SAI */
static inline int wh_lost_step(struct wh_lost *l, uint32_t pid, const struct wh_sai_state *st, int fg_is_sais, int dll, int64_t now_ms)
{
    if (pid == 0 || !st->found) {
        l->lost = l->held = 0;
        return 0;
    }
    if (pid != l->pid) {
        memset(l, 0, sizeof *l);
        l->pid = pid;
        l->first_seen_ms = now_ms;
    }
    if (dll && !l->hears) {
        l->hears = 1;
        l->hears_ms = now_ms;
    }
    if (fg_is_sais || (st->focus != WH_FOCUS_NONE && st->focus != WH_FOCUS_NOT_SAI)) {
        l->lost = 0;
        if (!l->held) {
            l->held = 1;
            l->held_ms = now_ms;
        }
        if (now_ms - l->held_ms >= WH_LOST_HELD_MS) l->told = 0;
        return 0;
    }
    l->held = 0;
    if (st->main_enabled ? st->windows != 1 || !l->hears : st->question == WH_Q_NONE) {
        l->lost = 0;
        return 0;
    }
    if (!l->lost) {
        l->lost = 1;
        l->lost_ms = now_ms;
    }
    if (now_ms - (st->main_enabled ? l->hears_ms : l->first_seen_ms) < WH_LOST_SETTLED_MS || now_ms - l->lost_ms < WH_LOST_MS) return 0;
    if (l->told >= WH_LOST_TRIES || (l->told > 0 && now_ms - l->told_ms < WH_LOST_AGAIN_MS)) return 0;
    l->told++;
    l->told_ms = now_ms;
    return st->main_enabled ? WH_LOST_TELL : WH_LOST_QUESTION;
}

/* the next look: sooner than next_ms while the focus is away and not told yet */
static inline int wh_lost_next_ms(const struct wh_lost *l, int next_ms)
{
    return l->lost && l->told == 0 && next_ms > WH_LOST_MS ? WH_LOST_MS : next_ms;
}

/* SAI_LOST: byte 109, byte 0 nobody has the focus or 1 somebody else, then the
 * program that has it, 0-terminated in 40 bytes ("" if not known) */
#define WH_LOST_NAME 40
#define WH_LOST_SIZE (1 + 1 + WH_LOST_NAME)

static inline void wh_pack_lost(unsigned char out[WH_LOST_SIZE], int somebody, const char *program)
{
    memset(out, 0, WH_LOST_SIZE);
    out[0] = WH_SAI_LOST;
    out[1] = somebody ? 1 : 0;
    wh_copy_string((char *)out + 2, WH_LOST_NAME, program, (int)strlen(program));
}

/*
 * How long winhandler.exe sleeps before it looks for SAI's window again.
 * Each look is EnumWindows plus a few calls per window, all emulated and each
 * a round trip to wineserver: ten a second for the whole session took CPU
 * from SAI for nothing (2026-11-24). Quick (WH_LOOK_FAST_MS) until SAI's
 * window has been seen and its maximize time is over; then only slow
 * (WH_LOOK_SLOW_MS), enough to catch a SAI started again: its new window is
 * maximized for WH_MAXIMIZE_MS from when it is first seen, so a late look
 * loses nothing. A minimized SAI is restored at once on the app's
 * RESTORE_SAI; the slow look is only the second chance.
 */
#define WH_LOOK_FAST_MS 100
#define WH_LOOK_SLOW_MS 2000

static inline int wh_maximize_next_ms(const struct wh_maximize *m, int64_t now_ms)
{
    if (m->pid == 0 || now_ms - m->first_seen_ms <= WH_MAXIMIZE_MS) return WH_LOOK_FAST_MS;
    return WH_LOOK_SLOW_MS;
}

/*
 * CLOSE_SAI (the on-screen keys' Exit SAI): what SAI's red cross does, a
 * normal close and never a kill, so SAI asks itself about unsaved drawings
 * and its Cancel leaves it open. What winhandler.exe does with SAI's main
 * window (found by its title, as for the maximize):
 * - none: nothing;
 * - enabled: post it WM_SYSCOMMAND SC_CLOSE, the red cross's message;
 * - disabled: one of SAI's own dialogs is open over it, and the red cross
 *   does nothing then either; that dialog is brought to the front so the
 *   artist sees why (if there is one), and nothing closes.
 */
enum { WH_CLOSE_NOTHING = 0, WH_CLOSE_POST = 1, WH_CLOSE_SHOW_DIALOG = 2 };

static inline int wh_close_step(int found, int enabled, int has_dialog)
{
    if (!found) return WH_CLOSE_NOTHING;
    if (enabled) return WH_CLOSE_POST;
    return has_dialog ? WH_CLOSE_SHOW_DIALOG : WH_CLOSE_NOTHING;
}

/* SAI_STATE's answer (SaiExit.java has the same numbers). A disabled main
 * window: SAI has a window of its own open and waits for an answer to it. */
enum { WH_SAI_NO_WINDOW = 0, WH_SAI_FREE = 1, WH_SAI_ASKS = 2 };

static inline int wh_sai_state_answer(int found, int enabled)
{
    return !found ? WH_SAI_NO_WINDOW : enabled ? WH_SAI_FREE : WH_SAI_ASKS;
}

/* ---- CANVAS_AT: is a point on one of SAI's canvases? ---------------------- */
/*
 * Every canvas of SAI's is a window of its own, in SAI's main window or floating,
 * and its title is the drawing's name and its zoom: "NewCanvas1 (*) (25%)"
 * (seen in the list Windows gives of SAI's windows, Galaxy Tab S6 Lite,
 * 2026-11-22). We only ask Windows about windows: which one is at the point, its
 * title, its inside. The title stays here: it has the drawing's name in it.
 */
#define WH_CANVAS_AT_SIZE (1 + 4 + 1 + 4 * 4)

/* CANVAS_AT: int the question's number, int x, int y (pixels of the screen) */
static inline int wh_read_canvas_at(struct wh_reader *r, int32_t *id, int32_t *x, int32_t *y)
{
    *id = wh_read_i32(r);
    *x = wh_read_i32(r);
    *y = wh_read_i32(r);
    return r->pos <= r->len;
}

/* the answer: byte 110, int the question's number, byte 1 a canvas, 0 not, then the
 * inside of the canvas's window: int x, int y, int width, int height (pixels of the
 * screen). All 0 if the point is on no canvas's window; on its scroll bars it is
 * no canvas (a tap there is a click), but the window is known. The app turns the
 * canvas around the middle of it (TwoFingerGesture). */
static inline void wh_pack_canvas_at(unsigned char out[WH_CANVAS_AT_SIZE], int32_t id, int canvas, const int32_t inside[4])
{
    out[0] = WH_CANVAS_AT;
    wh_put_i32(out + 1, id);
    out[5] = canvas ? 1 : 0;
    for (int i = 0; i < 4; i++) wh_put_i32(out + 6 + 4 * i, inside[i]);
}

/* A canvas's title: anything, then " (", a number, maybe with a decimal point,
 * and "%)". SAI's main window has the drawing's name last in its title, and a
 * drawing may be called "sketch (50%)": top-level and starting as SAI's main
 * window does, it is that one, not a canvas. */
static inline int wh_is_canvas_title(const wchar_t *t, int top_level)
{
    size_t n = wcslen(t);
    if (top_level && wcsncmp(t, L"PaintTool SAI", 13) == 0) return 0;
    if (n < 5 || t[n - 1] != L')' || t[n - 2] != L'%') return 0;
    size_t end = n - 2, start = end;                 /* the number is t[start..end) */
    int dots = 0;
    while (start > 0 && ((t[start - 1] >= L'0' && t[start - 1] <= L'9') || t[start - 1] == L'.'))
        dots += t[--start] == L'.';
    return start < end && dots <= 1 && t[start] != L'.' && t[end - 1] != L'.'
        && start >= 2 && t[start - 1] == L'(' && t[start - 2] == L' ';
}

/* ---- SAI_LAYOUT: SAI's floating view on a second screen ------------------- */
/*
 * The X screen is wider than the tablet (saipen/SecondScreen): the tablet shows
 * its own part (shown_w x shown_h, from 0,0); to its right is a strip of
 * strip_w x shown_h at strip_x, which a second screen (a TV) shows. We act as a
 * window manager would, nothing more: SAI's main window fills the tablet's
 * part as if maximized there, its dialogs stay in it, and the floating view
 * (View > New Floating View) of the canvas in front goes into the strip, once the
 * artist has gone back to the main window. Only window positions and sizes;
 * nothing of SAI's memory or code.
 *   app -> us: int shown_w, int shown_h, int strip_x, int strip_w, int mode
 * mode 1: a second screen is there; 0: none (views come back to the tablet).
 */
struct wh_layout { int32_t shown_w, shown_h, strip_x, strip_w, mode; };

enum { WH_WIN_MAIN, WH_WIN_VIEW_ACTIVE, WH_WIN_VIEW_OTHER, WH_WIN_OTHER };

/* where a view goes when it is parked: right of the desktop, so Windows paints nothing of it */
#define WH_PARK_GAP 64
/* how far a maximized window's frame reaches past the screen on each side (Wine: -6,-6 2012x1205 on 2000x1200) */
#define WH_FRAME 6

static inline int wh_read_layout(struct wh_reader *r, struct wh_layout *l)
{
    l->shown_w = wh_read_i32(r);
    l->shown_h = wh_read_i32(r);
    l->strip_x = wh_read_i32(r);
    l->strip_w = wh_read_i32(r);
    l->mode = wh_read_i32(r);
    return r->pos <= r->len && l->shown_w > 0 && l->shown_h > 0 && l->strip_x >= l->shown_w
           && l->strip_w > 0 && (l->mode == 0 || l->mode == 1);
}

/* A name cut to fit in size - 1 bytes, never in the middle of a UTF-8 character. */
static inline void wh_copy_cut(char *out, size_t size, const char *s, size_t n)
{
    if (size == 0) return;
    if (n > size - 1) {
        n = size - 1;
        while (n > 0 && ((unsigned char)s[n] & 0xC0) == 0x80) n--;
    }
    memcpy(out, s, n);
    out[n] = 0;
}

/* the name without a trailing " (*)" (SAI's mark for unsaved changes) */
static inline void wh_copy_name(char *out, size_t size, const char *s, size_t n)
{
    if (n >= 4 && memcmp(s + n - 4, " (*)", 4) == 0) n -= 4;
    wh_copy_cut(out, size, s, n);
}

/* "PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - art (*)" -> "art"; "" if there is no " - " */
static inline void wh_main_canvas(const char *main_title, char *out, size_t size)
{
    if (size == 0) return;
    const char *d = strstr(main_title, " - ");
    if (!d) { out[0] = 0; return; }
    d += 3;
    wh_copy_name(out, size, d, strlen(d));
}

/* A canvas view's title as SAI writes it: "NewCanvas1 (*) (25%)", the name and
 * then " (" + a number, maybe with one decimal point, + "%)" */
static inline int wh_is_view_text(const char *s)
{
    size_t n = strlen(s);
    if (n < 5 || s[n - 1] != ')' || s[n - 2] != '%') return 0;
    size_t end = n - 2, start = end;     /* the number is s[start..end) */
    while (start > 0 && ((s[start - 1] >= '0' && s[start - 1] <= '9') || s[start - 1] == '.')) start--;
    if (start == end || s[start] == '.' || s[end - 1] == '.') return 0;
    int dots = 0;
    for (size_t k = start; k < end; k++) dots += s[k] == '.';
    return dots <= 1 && start >= 2 && s[start - 1] == '(' && s[start - 2] == ' ';
}

/* "art (*) (25%)" -> "art"; "" if it is no view's title */
static inline void wh_view_canvas(const char *view_title, char *out, size_t size)
{
    if (size == 0) return;
    out[0] = 0;
    if (!wh_is_view_text(view_title)) return;
    size_t k = strlen(view_title) - 2;        /* the end of the number */
    while (k > 0 && view_title[k - 1] != '(') k--;
    /* view_title[k - 1] is the "(", view_title[k - 2] the space before it */
    wh_copy_name(out, size, view_title, k - 2);
}

/*
 * Where one of SAI's windows should be. rect = x, y, w, h as GetWindowRect gives
 * them; front: it is the foreground window; zoomed: it is maximized. Returns 1
 * and the new x, y, w, h in out if it must move or change size, else 0.
 * - the main window or any other, maximized over the whole X screen (Wine's work area cannot
 *   be made smaller from outside: it is kept per process): as wide as the
 *   tablet's part, with the same frame overhang on both sides as a maximized
 *   window has. SAI snaps a maximized window back to the whole screen, so the
 *   caller un-maximizes it first (wh_main_fitted then counts it as maximized);
 * - the main window not maximized and reaching past the tablet's part: as wide
 *   as the tablet at most, with its overhang shared on both sides;
 * - the front canvas's view, mode 1: to the strip's top left, made smaller only
 *   if it is bigger than the strip; while the artist works in it (it is the
 *   foreground window: just opened, or switched to with its tab to set the zoom)
 *   it stays on the tablet, or comes onto it, in the middle, from the strip;
 * - another canvas's view, mode 1: if it is in the strip, parked right of the
 *   desktop; a view on the tablet stays there, as in SAI;
 * - any view in mode 0 that is in the strip or parked: back on the tablet,
 *   in the middle;
 * - anything else (dialogs, menus, the main window made smaller) that reaches
 *   past the tablet's part: moved back into it, never past its left or top edge.
 */
static inline int wh_layout_target(int kind, const int32_t rect[4], int front, int zoomed,
                                   const struct wh_layout *l, int32_t out[4])
{
    int32_t x = rect[0], y = rect[1], w = rect[2], h = rect[3];
    int32_t nx = x, ny = y, nw = w, nh = h;
    int32_t park_x = l->strip_x + l->strip_w + WH_PARK_GAP;
    if (kind == WH_WIN_MAIN && zoomed) {
        if (x + w <= l->shown_w + WH_FRAME) return 0;
        nw = x < 0 ? l->shown_w - 2 * x : l->shown_w - x;
    } else if (kind == WH_WIN_MAIN) {
        if (x + w <= l->shown_w + WH_FRAME) return 0;
        if (nw > l->shown_w + 2 * WH_FRAME) nw = l->shown_w + 2 * WH_FRAME;
        nx = nw > l->shown_w ? -(nw - l->shown_w) / 2 : l->shown_w - nw;
    } else if ((kind == WH_WIN_VIEW_ACTIVE || kind == WH_WIN_VIEW_OTHER)
               && (l->mode == 0 || (kind == WH_WIN_VIEW_ACTIVE && front))) {
        if (x < l->shown_w) return 0;
        if (nw > l->shown_w) nw = l->shown_w;
        if (nh > l->shown_h) nh = l->shown_h;
        nx = (l->shown_w - nw) / 2;
        ny = (l->shown_h - nh) / 2;
    } else if (kind == WH_WIN_VIEW_ACTIVE) {
        nx = l->strip_x;
        ny = 0;
        if (nw > l->strip_w) nw = l->strip_w;
        if (nh > l->shown_h) nh = l->shown_h;
    } else if (kind == WH_WIN_VIEW_OTHER) {
        if (x < l->strip_x || x == park_x) return 0;
        nx = park_x;
        ny = 0;
    } else {
        if (x + w > l->shown_w) { nx = l->shown_w - w; if (nx < 0) nx = 0; }
        if (y + h > l->shown_h) { ny = l->shown_h - h; if (ny < 0) ny = 0; }
    }
    if (nx == x && ny == y && nw == w && nh == h) return 0;
    out[0] = nx; out[1] = ny; out[2] = nw; out[3] = nh;
    return 1;
}

/* The main window as wh_layout_target fits it: not maximized, but filling the
 * tablet's part as a maximized one would. The maximize at SAI's start and Bring
 * SAI back count it as maximized, or they would spread it over the strip again. */
static inline int wh_main_fitted(const int32_t rect[4], const struct wh_layout *l)
{
    int32_t x = rect[0], y = rect[1], w = rect[2], h = rect[3];
    /* the top too: a window left a little lower (a black strip above it,
     * 2026-12-11) is not fitted, so the start maximize does it again */
    return x <= 0 && x >= -WH_FRAME && x + w >= l->shown_w && x + w <= l->shown_w + WH_FRAME
        && y <= 0 && y >= -WH_FRAME && y + h >= l->shown_h - WH_FRAME && y + h <= l->shown_h + WH_FRAME;
}

/* ---- where a stuck SAI is (WHERE_SAI) ------------------------------------ */

/*
 * SAI has frozen: one of its threads goes round without an end, and nothing
 * said in whose code: SAI's, Wine's, or our own DLL's inside SAI. In Wine and in
 * our DLLs a place is the DLL and how far into it ("ntdll.dll+0x58813"). SAI is
 * only named, "sai2.exe": where in SAI's code is never kept or written down, and
 * its code is never read. The same for every other program and DLL (wh_exact).
 */
#define WH_MODULES_MAX 192
#define WH_SPOTS_MAX 32

struct wh_module {
    uint64_t base;
    uint32_t size;
    char name[32];
    int exact;                    /* wh_exact: may the place in it be told? */
};

/* `with` is in lower case */
static inline int wh_begins(const char *s, const char *with)
{
    for (; *with; s++, with++)
        if ((*s >= 'A' && *s <= 'Z' ? *s + 32 : *s) != *with) return 0;
    return 1;
}

/* Only for Wine's own DLLs, which are in C:\windows, and Pen's two. Anything not
 * known to be one of these counts as SAI's. */
static inline int wh_exact(const char *path, const char *name)
{
    return wh_begins(path, "c:\\windows\\")
        || (wh_begins(name, "wintab32.dll") && !name[12]) || (wh_begins(name, "saistart.dll") && !name[12]);
}

static inline const struct wh_module *wh_module_at(const struct wh_module *m, int n, uint64_t at)
{
    for (int i = 0; i < n; i++)
        if (at >= m[i].base && at - m[i].base < m[i].size) return &m[i];
    return NULL;
}

/* What is kept of an address: all of it in Wine and in Pen, else only whose it is. */
static inline uint64_t wh_spot(const struct wh_module *m, int n, uint64_t at)
{
    const struct wh_module *in = wh_module_at(m, n, at);
    return !in ? 0 : in->exact ? at : in->base;
}

/* "ntdll.dll+0x58813", "sai2.exe", or "?" for an address in none of them; 1 if found */
static inline int wh_place(const struct wh_module *m, int n, uint64_t at, char *out, size_t size)
{
    const struct wh_module *in = wh_module_at(m, n, at);
    if (!in) snprintf(out, size, "?");
    else if (!in->exact) snprintf(out, size, "%s", in->name);
    else snprintf(out, size, "%s+0x%llx", in->name, (unsigned long long)(at - in->base));
    return in != NULL;
}

/* the places a thread was seen at, and how often */
struct wh_spots {
    int n, looks;
    uint64_t at[WH_SPOTS_MAX];
    int times[WH_SPOTS_MAX];
};

static inline void wh_seen(struct wh_spots *s, uint64_t at)
{
    s->looks++;
    for (int i = 0; i < s->n; i++)
        if (s->at[i] == at) {
            s->times[i]++;
            return;
        }
    if (s->n >= WH_SPOTS_MAX) return;
    s->at[s->n] = at;
    s->times[s->n++] = 1;
}

/* "sai2.exe (14 of 20 looks), ntdll.dll+0x58813 (5)": the `most`
 * places it was at most often. How many are named. */
static inline int wh_spots_text(const struct wh_spots *s, const struct wh_module *m, int modules, int most,
                                char *out, size_t size)
{
    int done[WH_SPOTS_MAX] = { 0 }, named = 0;
    size_t len = 0;
    if (size) out[0] = 0;
    while (named < most) {
        int best = -1;
        for (int i = 0; i < s->n; i++)
            if (!done[i] && (best < 0 || s->times[i] > s->times[best])) best = i;
        if (best < 0) break;
        done[best] = 1;
        char place[64];
        wh_place(m, modules, s->at[best], place, sizeof place);
        int k = snprintf(out + len, size - len, named ? ", %s (%d)" : "%s (%d of %d looks)", place, s->times[best], s->looks);
        if (k < 0 || (size_t)k >= size - len) {
            out[len] = 0;   /* no room for it whole */
            break;
        }
        len += (size_t)k;
        named++;
    }
    return named;
}

/* Is `after`, the 7 bytes before an address, the end of a call? Then that
 * address on the stack is where a function goes back to: who called. Anything
 * else there is a number that only looks like an address. */
static inline int wh_after_call(const unsigned char after[7])
{
    if (after[2] == 0xE8) return 1;                       /* call to a fixed place */
    for (int i = 0; i <= 5; i++)                          /* call through a register or memory: FF /2 */
        if (after[i] == 0xFF && (after[i + 1] & 0x38) == 0x10) {
            int mod = after[i + 1] >> 6, rm = after[i + 1] & 7, sib = mod != 3 && rm == 4;
            /* with 4 more bytes: [register+far], [fixed place], [table+register*8] */
            int four = mod == 2 || (mod == 0 && (rm == 5 || (sib && i == 0 && (after[2] & 7) == 5)));
            if (2 + sib + (mod == 1 ? 1 : four ? 4 : 0) == 7 - i) return 1;
        }
    return 0;
}

#endif

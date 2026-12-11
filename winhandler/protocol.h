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
    /* app -> us: Gather SAI's windows (the Windows tab over SAI): each of
     * SAI's windows back on the screen, none bigger than it, a maximized one
     * made normal; then Bring SAI back, its question in front
     * (wh_gather_target). 105 is kept free (the second-screen prototype). */
    WH_GATHER_SAI = 106
};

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

#endif

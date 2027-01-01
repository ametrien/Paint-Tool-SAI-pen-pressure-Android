/*
 * Tests for winhandler/protocol.h: the app's requests are built here byte by
 * byte the way WinHandler.java builds them (a little-endian ByteBuffer of 256
 * bytes), and our answers are read back the way WinHandler.handleRequest reads
 * them. Runs on the Mac: ./build.sh builds it with the sanitizers.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../winhandler/protocol.h"

static int failures, cases;

#define CHECK(cond, what) do { cases++; if (cond) printf("  ok   %s\n", what); \
    else { failures++; printf("  FAIL %s (%s:%d)\n", what, __FILE__, __LINE__); } } while (0)

/* a Java-style request: 256 bytes, filled as ByteBuffer.put* would */
struct req { unsigned char d[256]; int pos; };

static void r_start(struct req *r, int code) { memset(r->d, 0xAA, sizeof(r->d)); r->d[0] = (unsigned char)code; r->pos = 1; }
static void r_u8(struct req *r, int v) { r->d[r->pos++] = (unsigned char)v; }
static void r_i16(struct req *r, int v) { wh_put_i16(r->d + r->pos, (int16_t)v); r->pos += 2; }
static void r_i32(struct req *r, int32_t v) { wh_put_i32(r->d + r->pos, v); r->pos += 4; }
static void r_i64(struct req *r, int64_t v) { wh_put_i64(r->d + r->pos, v); r->pos += 8; }
static void r_bytes(struct req *r, const char *s) { int n = (int)strlen(s); r_i32(r, n); memcpy(r->d + r->pos, s, (size_t)n); r->pos += n; }

static struct wh_reader reader(struct req *r) { struct wh_reader w = { r->d, 256, 1 }; return w; }

/* reading back as Java's little-endian ByteBuffer does */
static int j_i16(const unsigned char *p) { return (int16_t)(p[0] | p[1] << 8); }
static int32_t j_i32(const unsigned char *p) { return (int32_t)((uint32_t)p[0] | (uint32_t)p[1] << 8 | (uint32_t)p[2] << 16 | (uint32_t)p[3] << 24); }
static int64_t j_i64(const unsigned char *p) { uint64_t v = 0; for (int i = 7; i >= 0; i--) v = v << 8 | p[i]; return (int64_t)v; }

static void test_exec(void)
{
    /* WinHandler.exec(filename, parameters) */
    struct req q; r_start(&q, WH_EXEC); r_bytes(&q, "C:\\SAI2\\sai2.exe"); r_bytes(&q, "--x \"a b\"");
    struct wh_reader r = reader(&q);
    int fn, an;
    const char *f = wh_read_bytes(&r, &fn), *a = wh_read_bytes(&r, &an);
    CHECK(f && fn == 16 && memcmp(f, "C:\\SAI2\\sai2.exe", 16) == 0, "EXEC: the file");
    CHECK(a && an == 9 && memcmp(a, "--x \"a b\"", 9) == 0, "EXEC: the arguments");

    /* parameters == null: putInt(0) */
    r_start(&q, WH_EXEC); r_bytes(&q, "notepad.exe"); r_i32(&q, 0);
    r = reader(&q);
    f = wh_read_bytes(&r, &fn); a = wh_read_bytes(&r, &an);
    CHECK(f && fn == 11 && a && an == 0, "EXEC: no arguments");
}

static void test_bad_lengths(void)
{
    struct req q; r_start(&q, WH_EXEC); r_i32(&q, 300);   /* runs past 256 */
    struct wh_reader r = reader(&q);
    int n = 7;
    CHECK(wh_read_bytes(&r, &n) == NULL && n == 0, "a length past the datagram is refused");
    CHECK(wh_read_i32(&r) == 0 && r.pos > r.len, "and everything after it reads as nothing");

    r_start(&q, WH_EXEC); r_i32(&q, -5);
    r = reader(&q);
    CHECK(wh_read_bytes(&r, &n) == NULL, "a negative length is refused");

    unsigned char tiny[3] = { WH_KILL_PROCESS, 1, 0 };
    struct wh_reader t = { tiny, 3, 1 };
    CHECK(wh_read_bytes(&t, &n) == NULL, "a datagram too short for its length is refused");
}

static void test_kill(void)
{
    /* killProcess(name, pid): name may be null -> putInt(0) */
    struct req q; r_start(&q, WH_KILL_PROCESS); r_i32(&q, 0); r_i32(&q, 4242);
    struct wh_reader r = reader(&q);
    int n; const char *s = wh_read_bytes(&r, &n);
    CHECK(s && n == 0 && wh_read_i32(&r) == 4242, "KILL_PROCESS by pid");

    r_start(&q, WH_KILL_PROCESS); r_bytes(&q, "sai2.exe"); r_i32(&q, 0);
    r = reader(&q);
    s = wh_read_bytes(&r, &n);
    char name[32]; wh_copy_string(name, sizeof(name), s, n);
    CHECK(strcmp(name, "sai2.exe") == 0 && wh_read_i32(&r) == 0, "KILL_PROCESS by name");
}

static void test_affinity(void)
{
    /* setProcessAffinity(pid, mask): putInt(9), pid, mask, (byte)0 */
    struct req q; r_start(&q, WH_SET_PROCESS_AFFINITY); r_i32(&q, 9); r_i32(&q, 77); r_i32(&q, 0xC0); r_u8(&q, 0);
    struct wh_reader r = reader(&q);
    CHECK(wh_read_i32(&r) == 9 && wh_read_i32(&r) == 77 && wh_read_i32(&r) == 0xC0 && wh_read_u8(&r) == 0,
          "SET_PROCESS_AFFINITY by pid");

    /* setProcessAffinity(name, mask): putInt(9 + n), 0, mask, (byte)n, name */
    r_start(&q, WH_SET_PROCESS_AFFINITY); r_i32(&q, 9 + 8); r_i32(&q, 0); r_i32(&q, 0xFF); r_u8(&q, 8);
    memcpy(q.d + q.pos, "sai2.exe", 8); q.pos += 8;
    r = reader(&q);
    wh_read_i32(&r);
    int32_t pid = wh_read_i32(&r); uint32_t mask = (uint32_t)wh_read_i32(&r); int n = wh_read_u8(&r);
    char name[32]; wh_copy_string(name, sizeof(name), (const char *)q.d + r.pos, n);
    CHECK(pid == 0 && mask == 0xFF && n == 8 && strcmp(name, "sai2.exe") == 0, "SET_PROCESS_AFFINITY by name");
}

static void test_mouse(void)
{
    /* mouseEvent(flags, dx, dy, wheel): putInt(10), flags, short dx, short dy, short wheel, byte feedback */
    struct req q; r_start(&q, WH_MOUSE_EVENT); r_i32(&q, 10); r_i32(&q, 0x0001); r_i16(&q, -12); r_i16(&q, 34); r_i16(&q, 0); r_u8(&q, 1);
    struct wh_reader r = reader(&q);
    struct wh_mouse m;
    CHECK(wh_read_mouse(&r, &m) && m.flags == 1 && m.dx == -12 && m.dy == 34 && m.feedback == 1,
          "MOUSE_EVENT: a move, with the cursor asked back");

    r_start(&q, WH_MOUSE_EVENT); r_i32(&q, 10); r_i32(&q, 0x0800); r_i16(&q, 0); r_i16(&q, 0); r_i16(&q, -120); r_u8(&q, 0);
    r = reader(&q);
    CHECK(wh_read_mouse(&r, &m) && m.flags == 0x0800 && m.wheel == -120 && m.feedback == 0,
          "MOUSE_EVENT: the wheel, down a notch");

    r_start(&q, WH_MOUSE_EVENT); r_i32(&q, 6);
    r = reader(&q);
    CHECK(!wh_read_mouse(&r, &m), "MOUSE_EVENT with another length is refused");
}

static void test_bring_to_front_and_window(void)
{
    /* bringToFront(name, handle): int n, name, long handle */
    struct req q; r_start(&q, WH_BRING_TO_FRONT); r_bytes(&q, "sai2.exe"); r_i64(&q, 0x10044);
    struct wh_reader r = reader(&q);
    int n; const char *s = wh_read_bytes(&r, &n);
    CHECK(s && n == 8 && wh_read_i64(&r) == 0x10044, "BRING_TO_FRONT: class and window handle");

    /* showWindow(handle, nCmdShow): long, int */
    r_start(&q, WH_SHOW_WINDOW); r_i64(&q, 0x20066); r_i32(&q, 9);
    r = reader(&q);
    CHECK(wh_read_i64(&r) == 0x20066 && wh_read_i32(&r) == 9, "SHOW_WINDOW: handle and SW_RESTORE");
}

static void test_answers(void)
{
    unsigned char c[5];
    wh_pack_cursor(c, 1919, -3);
    CHECK(c[0] == WH_CURSOR_POS_FEEDBACK && j_i16(c + 1) == 1919 && j_i16(c + 3) == -3,
          "CURSOR_POS_FEEDBACK reads back as the app reads it");

    unsigned char h[5];
    wh_pack_header(h, WH_GET_EXECUTABLE_PATH, 38);
    CHECK(h[0] == WH_GET_EXECUTABLE_PATH && j_i32(h + 1) == 38, "GET_EXECUTABLE_PATH header: the length");

    struct wh_process p = { .pid = 312, .memory = 123456789012ULL, .affinity = 0xC0, .wow64 = 1 };
    memset(p.name, 0, sizeof(p.name));
    strcpy(p.name, "sai2.exe");
    unsigned char g[WH_PROCESS_SIZE];
    wh_pack_process(g, 7, 2, &p);
    /* WinHandler: position + 4, getShort count, getShort index, getInt pid,
     * getLong memory, getInt affinity, get() == 1, 32 bytes name */
    const unsigned char *x = g + 1 + 4;
    CHECK(g[0] == WH_GET_PROCESS && j_i16(x) == 7 && j_i16(x + 2) == 2, "GET_PROCESS: count and index");
    CHECK(j_i32(x + 4) == 312 && j_i64(x + 8) == 123456789012LL && j_i32(x + 16) == 0xC0 && x[20] == 1,
          "GET_PROCESS: pid, memory, affinity, WoW64");
    CHECK(memcmp(x + 21, "sai2.exe\0", 9) == 0 && WH_PROCESS_SIZE <= 64, "GET_PROCESS: the name, inside the app's 64-byte buffer");
}

static void test_copy_string(void)
{
    char s[4];
    wh_copy_string(s, sizeof(s), "sai2.exe", 8);
    CHECK(strcmp(s, "sai") == 0, "a long name is cut to fit, still 0-terminated");
    wh_copy_string(s, sizeof(s), "x", -1);
    CHECK(s[0] == 0, "a negative length gives an empty string");
}

static void test_maximize(void)
{
    struct wh_maximize m = { 0, 0 };
    CHECK(wh_maximize_step(&m, 0, 0, 0, 1000) == WH_SHOW_NOTHING, "no SAI window: nothing");
    CHECK(wh_maximize_step(&m, 42, 0, 0, 1000) == WH_SHOW_MAXIMIZE, "SAI's window, not maximized: maximize");
    CHECK(wh_maximize_step(&m, 42, 1, 0, 1100) == WH_SHOW_NOTHING, "already maximized: nothing");
    CHECK(wh_maximize_step(&m, 42, 0, 0, 1500) == WH_SHOW_MAXIMIZE, "SAI put its own size back: maximize again");
    CHECK(wh_maximize_step(&m, 42, 0, 1, 2000) == WH_SHOW_RESTORE, "minimized while starting: restored, not maximized");
    CHECK(wh_maximize_step(&m, 42, 0, 0, 1000 + WH_MAXIMIZE_MS) == WH_SHOW_MAXIMIZE, "the last moment of the window: maximize");
    CHECK(wh_maximize_step(&m, 42, 0, 0, 1001 + WH_MAXIMIZE_MS) == WH_SHOW_NOTHING, "later: the person made it smaller, left alone");
    CHECK(wh_maximize_step(&m, 42, 0, 0, 999999) == WH_SHOW_NOTHING, "much later: still left alone");
    CHECK(wh_maximize_step(&m, 42, 0, 1, 999999) == WH_SHOW_RESTORE, "minimized much later: restored, no taskbar to come back from");
    CHECK(wh_maximize_step(&m, 42, 1, 1, 999999) == WH_SHOW_RESTORE, "minimized from maximized: restored (SW_RESTORE gives maximized back)");

    struct wh_maximize n = { 0, 0 };
    CHECK(wh_maximize_next_ms(&n, 5000) == WH_LOOK_FAST_MS, "no SAI yet: look often");
    wh_maximize_step(&n, 42, 0, 0, 5000);
    CHECK(wh_maximize_next_ms(&n, 5000 + WH_MAXIMIZE_MS) == WH_LOOK_FAST_MS, "while it may still need maximizing: often");
    CHECK(wh_maximize_next_ms(&n, 5001 + WH_MAXIMIZE_MS) == WH_LOOK_SLOW_MS, "after: rarely, only for a SAI started again");
    wh_maximize_step(&n, 43, 0, 0, 20000);
    CHECK(wh_maximize_next_ms(&n, 20000) == WH_LOOK_FAST_MS, "a new SAI: often again");
    CHECK(wh_maximize_step(&m, 43, 0, 0, 1000000) == WH_SHOW_MAXIMIZE, "SAI started again (new process): maximize");
    CHECK(wh_maximize_step(&m, 0, 0, 0, 1000100) == WH_SHOW_NOTHING, "SAI closed: nothing");
    CHECK(wh_maximize_step(&m, 43, 0, 0, 1000000 + WH_MAXIMIZE_MS + 1) == WH_SHOW_NOTHING, "the same process after SAI's window came back: not again");
}

static void test_restore_sai(void)
{
    struct req q; r_start(&q, WH_RESTORE_SAI);
    CHECK(q.d[0] == 101, "RESTORE_SAI: byte 0 is 101");
    int clash = 0;
    for (int c = 0; c <= 22; c++) clash |= c == WH_RESTORE_SAI;
    CHECK(!clash, "RESTORE_SAI: none of Winlator's codes");

    CHECK(!wh_restore_step(0, 0), "no SAI window (it closed): nothing");
    CHECK(!wh_restore_step(1, 0), "SAI's window on screen (closing, or shown anew): left alone");
    CHECK(wh_restore_step(1, 1), "SAI minimized: restore");
}

static void test_bring_back_sai(void)
{
    /* SaiPenRequests.bringBackSai: the code alone */
    struct req q; r_start(&q, WH_BRING_BACK_SAI);
    CHECK(q.d[0] == 103, "BRING_BACK_SAI: byte 0 is 103");
    int clash = 0;
    for (int c = 0; c <= 22; c++) clash |= c == WH_BRING_BACK_SAI;
    CHECK(!clash && WH_BRING_BACK_SAI != WH_CLOSE_SAI && WH_BRING_BACK_SAI != WH_RESTORE_SAI
          && WH_BRING_BACK_SAI != WH_PROGRAM_EXIT, "BRING_BACK_SAI: no other code");

    CHECK(wh_bring_back_step(0, 0, 0) == 0, "no SAI window: nothing");
    CHECK(wh_bring_back_step(1, 0, 1) == WH_BACK_FRONT, "SAI already on the whole screen: only to the front");
    CHECK(wh_bring_back_step(1, 0, 0) == (WH_BACK_MAXIMIZE | WH_BACK_FRONT), "made smaller or moved: maximized");
    CHECK(wh_bring_back_step(1, 1, 0) == (WH_BACK_RESTORE | WH_BACK_MAXIMIZE | WH_BACK_FRONT),
          "minimized: restored, then maximized");
    CHECK(wh_bring_back_step(1, 1, 1) == (WH_BACK_RESTORE | WH_BACK_MAXIMIZE | WH_BACK_FRONT),
          "minimized while maximized: restored and maximized anyway");
}

static void test_close_sai(void)
{
    /* SaiPenRequests.closeSai: the code alone, the rest of the 256 bytes as left */
    struct req q; r_start(&q, WH_CLOSE_SAI);
    CHECK(q.d[0] == 100, "CLOSE_SAI: byte 0 is 100");
    int clash = 0;
    for (int c = 0; c <= 22; c++) clash |= c == WH_CLOSE_SAI;   /* RequestCodes.java's codes */
    CHECK(!clash, "CLOSE_SAI: none of Winlator's codes");

    CHECK(wh_close_step(0, 1, 0) == WH_CLOSE_NOTHING, "no SAI window: nothing");
    CHECK(wh_close_step(0, 0, 1) == WH_CLOSE_NOTHING, "no SAI window, whatever else: nothing");
    CHECK(wh_close_step(1, 1, 0) == WH_CLOSE_POST, "SAI's window: the red cross's close");
    CHECK(wh_close_step(1, 1, 1) == WH_CLOSE_POST, "SAI's window enabled: the close, even with a tool window about");
    CHECK(wh_close_step(1, 0, 1) == WH_CLOSE_SHOW_DIALOG, "a SAI dialog open: show it, close nothing");
    CHECK(wh_close_step(1, 0, 0) == WH_CLOSE_NOTHING, "disabled with no dialog to show: nothing");

    CHECK(wh_sai_state_answer(0, 1) == 0, "SAI_STATE: no SAI window");
    CHECK(wh_sai_state_answer(1, 1) == 1, "SAI_STATE: SAI's window takes input");
    CHECK(wh_sai_state_answer(1, 0) == 2, "SAI_STATE: SAI waits for an answer");
}

static void test_type_text(void)
{
    CHECK(WH_TEXT_BACKSPACE == 0x08, "TYPE_TEXT: 0x08 is a Backspace, as TypedText.BACKSPACE");
    /* SaiPenRequests.typeText: byte 104, int n, n UTF-16LE units */
    CHECK(WH_TYPE_TEXT == 104, "TYPE_TEXT is 104, as SaiPenRequests.TYPE_TEXT");
    CHECK(WH_TEXT_MAX == 125, "at most 125 units fit the 256-byte buffer");
    uint16_t out[WH_TEXT_MAX];

    struct req q; r_start(&q, WH_TYPE_TEXT);
    const uint16_t kanji[] = { 0x65E5, 0x672C, 0xD83C, 0xDFA8 };   /* 日本 and an emoji, a surrogate pair */
    r_i32(&q, 4); for (int i = 0; i < 4; i++) r_i16(&q, kanji[i]);
    struct wh_reader r = reader(&q);
    int n = wh_read_text(&r, out);
    CHECK(n == 4 && out[0] == 0x65E5 && out[1] == 0x672C && out[2] == 0xD83C && out[3] == 0xDFA8,
          "TYPE_TEXT: kanji and a surrogate pair read back unit by unit");

    r_start(&q, WH_TYPE_TEXT); r_i32(&q, WH_TEXT_MAX);
    for (int i = 0; i < WH_TEXT_MAX; i++) r_i16(&q, 0x3042);
    r = reader(&q);
    CHECK(wh_read_text(&r, out) == WH_TEXT_MAX && out[WH_TEXT_MAX - 1] == 0x3042, "TYPE_TEXT: a full request of 125 units");

    r_start(&q, WH_TYPE_TEXT); r_i32(&q, WH_TEXT_MAX + 1);
    r = reader(&q);
    CHECK(wh_read_text(&r, out) == -1, "TYPE_TEXT: more than fits is refused");

    r_start(&q, WH_TYPE_TEXT); r_i32(&q, -3);
    r = reader(&q);
    CHECK(wh_read_text(&r, out) == -1, "TYPE_TEXT: a negative count is refused");

    r_start(&q, WH_TYPE_TEXT); r_i32(&q, 3); r_i16(&q, 0x41);
    struct wh_reader shortr = { q.d, q.pos, 1 };
    CHECK(wh_read_text(&shortr, out) == -1, "TYPE_TEXT: a count past the datagram's end is refused");

    r_start(&q, WH_TYPE_TEXT); r_i32(&q, 0);
    r = reader(&q);
    CHECK(wh_read_text(&r, out) == 0, "TYPE_TEXT: empty text is nothing to type");
}

static void test_program_exit(void)
{
    unsigned char out[WH_PROGRAM_EXIT_SIZE];
    wh_program_exit(out, 0xC0000005u);
    CHECK(WH_PROGRAM_EXIT_SIZE == 5 && out[0] == 102, "PROGRAM_EXIT: byte 0 is 102, then an int");
    struct wh_reader r = { out, sizeof(out), 1 };
    CHECK((uint32_t)wh_read_i32(&r) == 0xC0000005u, "PROGRAM_EXIT: the exit code, little-endian");
    wh_program_exit(out, 0);
    CHECK(out[1] == 0 && out[2] == 0 && out[3] == 0 && out[4] == 0, "PROGRAM_EXIT: 0 when SAI closed itself");
    int clash = 0;
    for (int c = 0; c <= 22; c++) clash |= c == WH_PROGRAM_EXIT;
    CHECK(!clash && WH_PROGRAM_EXIT != WH_CLOSE_SAI && WH_PROGRAM_EXIT != WH_RESTORE_SAI, "PROGRAM_EXIT: none of Winlator's codes");
}

static int moves(int kind, int32_t x, int32_t y, int32_t w, int32_t h, int front, int zoomed,
                 const struct wh_layout *l, int32_t o[4])
{
    int32_t rect[4] = { x, y, w, h };
    return wh_layout_target(kind, rect, front, zoomed, l, o);
}

static void test_layout(void)
{
    /* SaiPenRequests.layout(shownW, shownH, stripX, stripW, mode): five putInt */
    struct req q; r_start(&q, WH_SAI_LAYOUT);
    r_i32(&q, 2000); r_i32(&q, 1200); r_i32(&q, 2000); r_i32(&q, 2134); r_i32(&q, 1);
    struct wh_reader r = reader(&q);
    struct wh_layout l;
    CHECK(wh_read_layout(&r, &l) && l.shown_w == 2000 && l.shown_h == 1200 && l.strip_x == 2000
          && l.strip_w == 2134 && l.mode == 1, "SAI_LAYOUT: the five numbers read back");
    CHECK(WH_SAI_LAYOUT == 105, "SAI_LAYOUT: code 105, as SaiPenRequests.SAI_LAYOUT");

    struct wh_layout bad;
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 0); r_i32(&q, 1200); r_i32(&q, 2000); r_i32(&q, 2134); r_i32(&q, 1);
    r = reader(&q);
    CHECK(!wh_read_layout(&r, &bad), "SAI_LAYOUT: a zero shown width is refused");
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 2000); r_i32(&q, 0); r_i32(&q, 2000); r_i32(&q, 2134); r_i32(&q, 1);
    r = reader(&q);
    CHECK(!wh_read_layout(&r, &bad), "SAI_LAYOUT: a zero shown height is refused");
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 2000); r_i32(&q, 1200); r_i32(&q, 2000); r_i32(&q, 0); r_i32(&q, 1);
    r = reader(&q);
    CHECK(!wh_read_layout(&r, &bad), "SAI_LAYOUT: a zero strip width is refused");
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 2000); r_i32(&q, 1200); r_i32(&q, 1999); r_i32(&q, 2134); r_i32(&q, 1);
    r = reader(&q);
    CHECK(!wh_read_layout(&r, &bad), "SAI_LAYOUT: a strip inside the tablet's part is refused");
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 2000); r_i32(&q, 1200); r_i32(&q, 2000); r_i32(&q, 2134); r_i32(&q, 2);
    r = reader(&q);
    CHECK(!wh_read_layout(&r, &bad), "SAI_LAYOUT: a mode other than 0 and 1 is refused");
    r_start(&q, WH_SAI_LAYOUT); r_i32(&q, 2000); r_i32(&q, 1200);
    struct wh_reader cut = { q.d, 9, 1 };   /* the datagram ends after two numbers */
    CHECK(!wh_read_layout(&cut, &bad), "SAI_LAYOUT: a short request is refused");

    char name[64];
    wh_main_canvas("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - art (*)", name, sizeof name);
    CHECK(strcmp(name, "art") == 0, "main title: the canvas name without the unsaved mark");
    wh_main_canvas("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - NewCanvas2", name, sizeof name);
    CHECK(strcmp(name, "NewCanvas2") == 0, "main title: a saved canvas");
    wh_main_canvas("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19", name, sizeof name);
    CHECK(name[0] == 0, "main title: no canvas open, empty");
    wh_main_canvas("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - a - b (*)", name, sizeof name);
    CHECK(strcmp(name, "a - b") == 0, "main title: a name with ' - ' in it");
    wh_main_canvas("PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 - \xd1\x80\xd0\xb8\xd1\x81 (*)", name, sizeof name);
    CHECK(strcmp(name, "\xd1\x80\xd0\xb8\xd1\x81") == 0, "main title: a non-ASCII name");

    wh_view_canvas("art (*) (25%)", name, sizeof name);
    CHECK(strcmp(name, "art") == 0, "view title: unsaved");
    wh_view_canvas("art (25%)", name, sizeof name);
    CHECK(strcmp(name, "art") == 0, "view title: saved");
    wh_view_canvas("art (12.5%)", name, sizeof name);
    CHECK(strcmp(name, "art") == 0, "view title: a decimal zoom");
    wh_view_canvas("art (2) (*) (100%)", name, sizeof name);
    CHECK(strcmp(name, "art (2)") == 0, "view title: a name with brackets");
    wh_view_canvas("\xd1\x80\xd0\xb8\xd1\x81 (1600%)", name, sizeof name);
    CHECK(strcmp(name, "\xd1\x80\xd0\xb8\xd1\x81") == 0, "view title: a non-ASCII name");
    wh_view_canvas("25%", name, sizeof name);
    CHECK(name[0] == 0, "view title: not a view, empty");
    wh_view_canvas("art (1.2.5%)", name, sizeof name);
    CHECK(name[0] == 0, "view title: two decimal points, not a view");
    wh_view_canvas("Layer (%)", name, sizeof name);
    CHECK(name[0] == 0, "view title: no number, not a view");
    char tiny[4];
    wh_view_canvas("abcdef (25%)", tiny, sizeof tiny);
    CHECK(strcmp(tiny, "abc") == 0, "view title: a long name is cut to fit");
    wh_view_canvas("ab\xd0\xb0\xd0\xb0 (25%)", tiny, sizeof tiny);
    CHECK(strcmp(tiny, "ab") == 0, "view title: a cut never splits a UTF-8 character");

    int32_t o[4] = { 9, 9, 9, 9 };
    struct wh_layout on = { 2000, 1200, 2000, 2134, 1 }, off = { 2000, 1200, 2000, 2134, 0 };
    const int32_t park = 2000 + 2134 + WH_PARK_GAP;

    /* the main window */
    CHECK(moves(WH_WIN_MAIN, -6, -6, 4146, 1212, 1, 1, &on, o) && o[0] == -6 && o[1] == -6 && o[2] == 2012 && o[3] == 1212,
          "main window maximized over the whole X screen: as wide as the tablet, same overhang");
    CHECK(!moves(WH_WIN_MAIN, -6, -6, 2012, 1212, 1, 1, &on, o), "main window maximized into the tablet: left alone");
    CHECK(!moves(WH_WIN_MAIN, -6, -6, 2012, 1212, 1, 1, &on, o), "main window maximized into the tablet, 6 px frame: left alone");
    CHECK(moves(WH_WIN_MAIN, -6, -6, 2013, 1212, 1, 1, &off, o) && o[2] == 2012, "main window maximized, 7 px past: fitted, also in mode 0");
    CHECK(moves(WH_WIN_MAIN, 0, 0, 4134, 1200, 1, 1, &on, o) && o[0] == 0 && o[2] == 2000,
          "main window maximized without overhang: the tablet's width");
    CHECK(moves(WH_WIN_MAIN, 1500, 100, 800, 600, 1, 0, &on, o) && o[0] == 1200 && o[1] == 100 && o[2] == 800 && o[3] == 600,
          "main window made smaller, half in the strip: moved back, size kept");
    CHECK(!moves(WH_WIN_MAIN, 100, 100, 800, 600, 1, 0, &on, o), "main window made smaller, on the tablet: left alone");
    CHECK(!moves(WH_WIN_MAIN, -6, -6, 2012, 1205, 1, 0, &on, o), "main window fitted (un-maximized, tablet-wide): left alone");
    CHECK(moves(WH_WIN_MAIN, 0, -6, 2012, 1205, 1, 0, &on, o) && o[0] == -6 && o[1] == -6 && o[2] == 2012 && o[3] == 1205,
          "fitted main window pushed 6 px right (its right edge cut off): back to -6");
    CHECK(moves(WH_WIN_MAIN, 0, 0, 4132, 1200, 1, 0, &on, o) && o[0] == -6 && o[2] == 2012,
          "main window not maximized but over the whole X screen: fitted to the tablet");
    int32_t fit[4] = { -6, -6, 2012, 1205 }, pushed[4] = { 0, -6, 2012, 1205 }, wide[4] = { -6, -6, 4144, 1205 },
            small[4] = { 100, 100, 800, 600 }, exact[4] = { 0, 0, 2000, 1200 };
    CHECK(wh_main_fitted(fit, &on) && wh_main_fitted(exact, &on), "fitted: -6 2012 wide, or exactly the tablet");
    CHECK(!wh_main_fitted(pushed, &on), "not fitted: pushed right, its right edge past the tablet");
    int32_t lower[4] = { -6, 64, 2012, 1205 }, short_[4] = { -6, -6, 2012, 900 };
    CHECK(!wh_main_fitted(lower, &on), "not fitted: left lower, a black strip above it");
    CHECK(!wh_main_fitted(short_, &on), "not fitted: not as tall as the tablet");
    CHECK(!wh_main_fitted(wide, &on) && !wh_main_fitted(small, &on), "not fitted: over the strip, or made smaller");

    /* the front canvas's view */
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 39, 39, 664, 951, 0, 0, &on, o) && o[0] == 2000 && o[1] == 0 && o[2] == 664 && o[3] == 951,
          "front canvas's view, not foreground: to the strip's top left, size kept");
    CHECK(!moves(WH_WIN_VIEW_ACTIVE, 39, 39, 664, 951, 1, 0, &on, o), "front canvas's view, foreground: left with the artist");
    CHECK(!moves(WH_WIN_VIEW_ACTIVE, 2000, 0, 664, 951, 0, 0, &on, o), "front canvas's view: already in the strip");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 2000, 0, 664, 951, 1, 0, &on, o) && o[0] == 668 && o[1] == 124 && o[2] == 664 && o[3] == 951,
          "front canvas's view switched to (its tab) while in the strip: onto the tablet, in the middle");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 2000, 0, 2132, 1200, 1, 0, &on, o) && o[0] == 0 && o[2] == 2000 && o[3] == 1200,
          "front canvas's view switched to, wider than the tablet: made as wide as the tablet");
    CHECK(!moves(WH_WIN_VIEW_ACTIVE, 668, 124, 664, 951, 1, 0, &on, o), "front canvas's view, foreground on the tablet: stays");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 668, 124, 664, 951, 0, 0, &on, o) && o[0] == 2000 && o[1] == 0,
          "front canvas's view, artist back in the main window: into the strip again");
    CHECK(!moves(WH_WIN_VIEW_OTHER, park, 0, 664, 951, 1, 0, &on, o), "another canvas's view, foreground but parked: stays parked");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 2000, 1, 664, 951, 0, 0, &on, o) && o[1] == 0, "front canvas's view: one pixel off is moved");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, park, 0, 664, 951, 0, 0, &on, o) && o[0] == 2000, "front canvas's view, parked: into the strip");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 10, 10, 2400, 1500, 0, 0, &on, o) && o[0] == 2000 && o[2] == 2134 && o[3] == 1200,
          "front canvas's view bigger than the strip: made the strip's size");

    /* another canvas's view */
    CHECK(moves(WH_WIN_VIEW_OTHER, 2000, 0, 458, 659, 0, 0, &on, o) && o[0] == park && o[1] == 0 && o[2] == 458 && o[3] == 659,
          "another canvas's view in the strip: parked, size kept");
    CHECK(!moves(WH_WIN_VIEW_OTHER, park, 0, 458, 659, 0, 0, &on, o), "another canvas's view: already parked");
    CHECK(!moves(WH_WIN_VIEW_OTHER, 39, 39, 458, 659, 0, 0, &on, o), "another canvas's view on the tablet: left there");

    /* no second screen */
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 2000, 0, 664, 950, 0, 0, &off, o) && o[0] == 668 && o[1] == 125 && o[2] == 664 && o[3] == 950,
          "mode 0: the view in the strip comes back to the middle of the tablet");
    CHECK(moves(WH_WIN_VIEW_OTHER, park, 0, 458, 660, 0, 0, &off, o) && o[0] == 771 && o[1] == 270, "mode 0: a parked view comes back");
    CHECK(moves(WH_WIN_VIEW_ACTIVE, 2000, 0, 2134, 1200, 0, 0, &off, o) && o[0] == 0 && o[1] == 0 && o[2] == 2000 && o[3] == 1200,
          "mode 0: a view wider than the tablet comes back as wide as the tablet");
    CHECK(!moves(WH_WIN_VIEW_ACTIVE, 39, 39, 664, 951, 0, 0, &off, o), "mode 0: a view on the tablet stays");

    /* dialogs, menus */
    CHECK(!moves(WH_WIN_OTHER, 400, 300, 800, 600, 0, 0, &on, o), "a dialog inside the tablet's part: left alone");
    CHECK(!moves(WH_WIN_OTHER, 1200, 600, 800, 600, 0, 0, &on, o), "a dialog touching the edges exactly: left alone");
    CHECK(moves(WH_WIN_OTHER, 1201, 300, 800, 600, 0, 0, &on, o) && o[0] == 1200 && o[1] == 300 && o[2] == 800 && o[3] == 600,
          "a dialog one pixel into the strip: shifted by one");
    CHECK(moves(WH_WIN_OTHER, 2500, 300, 800, 600, 0, 0, &on, o) && o[0] == 1200, "a menu wholly in the strip: shifted into sight");
    CHECK(moves(WH_WIN_OTHER, 400, 1000, 800, 600, 0, 0, &on, o) && o[0] == 400 && o[1] == 600, "a dialog below the tablet: shifted up");
    CHECK(moves(WH_WIN_OTHER, 100, 100, 2400, 600, 0, 0, &on, o) && o[0] == 0 && o[1] == 100,
          "a dialog wider than the tablet: left edge at 0, never past it");
    CHECK(!moves(WH_WIN_OTHER, 0, 0, 2400, 1500, 0, 0, &on, o), "a dialog bigger than the tablet, at 0,0: no endless move");
}

static void test_hidden_question(void)
{
    /* front first: what the author's tablet had, 2026-12-11 */
    struct wh_top seen[] = { { 1, 0, 0 }, { 0, 1, 1 }, { 0, 1, 0 } };   /* main (disabled), "Aborted Works", tray */
    CHECK(wh_hidden_question(seen, 3, 0) == 1, "question behind SAI's disabled window: brought to the front");
    CHECK(wh_hidden_question(seen, 3, 1) == 1, "question behind, Bring SAI back: the same one");
    struct wh_top fine[] = { { 0, 1, 1 }, { 1, 0, 0 } };
    CHECK(wh_hidden_question(fine, 2, 0) == -1, "question in front already: left alone");
    CHECK(wh_hidden_question(fine, 2, 1) == 0, "question in front, Bring SAI back: given the focus");
    struct wh_top enabled[] = { { 1, 1, 0 }, { 0, 1, 1 } };
    CHECK(wh_hidden_question(enabled, 2, 0) == -1, "SAI's window enabled (no question open): nothing, even with a window behind");
    CHECK(wh_hidden_question(enabled, 2, 1) == -1, "SAI's window enabled, Bring SAI back: nothing more");
    struct wh_top hidden_tool[] = { { 1, 0, 0 }, { 0, 0, 1 }, { 0, 1, 0 } };
    CHECK(wh_hidden_question(hidden_tool, 3, 1) == -1, "behind it only a disabled owned window and an unowned one: nothing");
    struct wh_top nested[] = { { 0, 0, 1 }, { 1, 0, 0 }, { 0, 1, 1 } };
    CHECK(wh_hidden_question(nested, 3, 0) == 2, "a question's question behind (the first one disabled in front): that one");
    struct wh_top two[] = { { 1, 0, 0 }, { 0, 1, 1 }, { 0, 1, 1 } };
    CHECK(wh_hidden_question(two, 3, 0) == 1, "two behind: the frontmost");
    struct wh_top none[] = { { 0, 1, 1 } };
    CHECK(wh_hidden_question(none, 1, 1) == -1 && wh_hidden_question(none, 0, 1) == -1, "no SAI window in the list: nothing");

    int32_t o[2], in[4] = { 700, 524, 600, 151 }, right[4] = { 1766, 524, 600, 151 }, left[4] = { -50, -9, 600, 151 },
            big[4] = { 100, 100, 2400, 1500 };
    CHECK(!wh_into_screen(in, 2000, 1200, o), "question on the screen: stays");
    CHECK(wh_into_screen(right, 2000, 1200, o) && o[0] == 1400 && o[1] == 524, "question past the right edge: moved in");
    CHECK(wh_into_screen(left, 2000, 1200, o) && o[0] == 0 && o[1] == 0, "question past the left and top: moved in");
    CHECK(wh_into_screen(big, 2000, 1200, o) && o[0] == 0 && o[1] == 0, "question bigger than the screen: its top left shown");
}

static void test_window_log(void)
{
    struct wh_sai_state st, st2;
    int q;
    char line[300];
    /* the author's tablet, 2026-12-11: main disabled, question behind, no focus */
    struct wh_top seen[] = { { 1, 0, 0 }, { 0, 1, 1 }, { 0, 1, 0 } };
    wh_sai_state_of(seen, 3, -2, &st, &q);
    CHECK(st.found && st.windows == 2 && !st.main_enabled && st.question == WH_Q_BEHIND && q == 1
          && st.focus == WH_FOCUS_NONE, "hidden question: two windows, waits, question behind, no focus");
    wh_sai_state_text(&st, "Aborted Works", line, sizeof line);
    CHECK(strcmp(line, "SAI: 2 windows; SAI's window waits for an answer; question \"Aborted Works\" BEHIND SAI's window; "
                       "focus: none") == 0, "hidden question: the log line");
    /* after the fix: question in front with the focus */
    struct wh_top fixed[] = { { 0, 1, 1 }, { 1, 0, 0 } };
    wh_sai_state_of(fixed, 2, 0, &st2, &q);
    CHECK(st2.question == WH_Q_FRONT && st2.focus == WH_FOCUS_QUESTION && !wh_sai_state_same(&st, &st2),
          "question brought out: in front, focus on it, a new line");
    /* the other cause (#18): SAI takes input but has no focus */
    struct wh_top plain[] = { { 1, 1, 0 } };
    wh_sai_state_of(plain, 1, -2, &st, &q);
    wh_sai_state_text(&st, NULL, line, sizeof line);
    CHECK(strcmp(line, "SAI: 1 window; SAI's window takes input; focus: none") == 0, "inactive SAI: the log line");
    wh_sai_state_of(plain, 1, 0, &st2, &q);
    CHECK(st2.focus == WH_FOCUS_MAIN && !wh_sai_state_same(&st, &st2), "SAI gets the focus: a new line");
    wh_sai_state_of(plain, 1, -1, &st2, &q);
    CHECK(st2.focus == WH_FOCUS_NOT_SAI, "another program's window has the focus");
    wh_sai_state_of(plain, 1, 0, &st, &q);
    CHECK(wh_sai_state_same(&st, &st2) == 0 && wh_sai_state_same(&st, &st), "same state: no new line");
    /* waits, but nothing found to answer */
    struct wh_top lost[] = { { 1, 0, 0 }, { 0, 0, 1 }, { 0, 1, 0 } };
    wh_sai_state_of(lost, 3, 2, &st, &q);
    wh_sai_state_text(&st, NULL, line, sizeof line);
    CHECK(strcmp(line, "SAI: 2 windows; SAI's window waits for an answer; no question found; focus: another of SAI's windows") == 0,
          "waits, no question: said so; a menu (unowned) not counted");
    struct wh_top gone[] = { { 0, 1, 0 } };
    wh_sai_state_of(gone, 1, -2, &st, &q);
    wh_sai_state_text(&st, NULL, line, sizeof line);
    CHECK(!st.found && strcmp(line, "SAI: no window") == 0, "SAI closed: no window");
    char tiny[8];
    wh_sai_state_text(&st2, NULL, tiny, sizeof tiny);
    CHECK(strlen(tiny) == 7, "short buffer: cut, ended");
}

/* our DLL is in SAI (dll_in_sai in winhandler.c) */
static int in_sai = 1;
#define LOST(l, pid, st, sais, now) wh_lost_step(l, pid, st, sais, in_sai, now)

/* a look at SAI every `every` ms from `from` to `to`; how many times told, *first: when */
static int looks(struct wh_lost *l, const struct wh_sai_state *st, int fg_is_sais, int64_t from, int64_t to, int every, int64_t *first)
{
    int told = 0;
    for (int64_t t = from; t <= to; t += every)
        if (LOST(l, 7, st, fg_is_sais, t) && told++ == 0 && first) *first = t;
    return told;
}

static void test_lost(void)
{
    struct wh_sai_state active = { 1, 1, 1, WH_Q_NONE, WH_FOCUS_MAIN }, away = active, nowhere = active, asks = active,
                        view = active, other = active, none = { 0, 0, 0, 0, 0 };
    away.focus = WH_FOCUS_NOT_SAI;
    nowhere.focus = WH_FOCUS_NONE;
    asks.focus = WH_FOCUS_NOT_SAI; asks.main_enabled = 0; asks.windows = 2; asks.question = WH_Q_BEHIND;
    view.focus = WH_FOCUS_NOT_SAI; view.windows = 2;
    other.focus = WH_FOCUS_OTHER_SAI; other.windows = 2;
    int64_t at = 0;

    struct wh_lost l = { 0 };
    CHECK(looks(&l, &active, 0, 0, 60000, 2000, NULL) == 0, "SAI active: nothing to tell");
    CHECK(wh_lost_next_ms(&l, 2000) == 2000, "SAI active: the slow look stays slow");
    CHECK(!LOST(&l, 7, &away, 0, 62000), "the focus just went: not told yet");
    CHECK(wh_lost_next_ms(&l, 2000) == WH_LOST_MS && wh_lost_next_ms(&l, 100) == 100, "the next look soon, never later than before");
    CHECK(LOST(&l, 7, &away, 0, 62500), "still away half a second later: told");
    CHECK(wh_lost_next_ms(&l, 2000) == 2000, "told: slow looks again");
    CHECK(looks(&l, &active, 0, 64000, 90000, 2000, NULL) == 0, "SAI active again: nothing");
    CHECK(looks(&l, &away, 0, 92000, 93000, 500, &at) == 1 && at == 92500, "lost once more later: told once more");

    memset(&l, 0, sizeof l);
    looks(&l, &active, 0, 0, 20000, 2000, NULL);
    CHECK(looks(&l, &nowhere, 0, 22000, 23000, 500, &at) == 1 && at == 22500, "the focus nowhere: the same");
    CHECK(looks(&l, &nowhere, 0, 23500, 600000, 500, NULL) == WH_LOST_TRIES - 1, "SAI cannot be made active: a few tries, no endless ones");

    memset(&l, 0, sizeof l);
    looks(&l, &active, 0, 0, 20000, 2000, NULL);
    CHECK(!LOST(&l, 7, &asks, 0, 22000) && LOST(&l, 7, &asks, 0, 22500) == WH_LOST_QUESTION,
          "SAI waits for an answer: its question gets the focus, SAI's window is not brought over it");
    struct wh_sai_state typing = asks;
    typing.focus = WH_FOCUS_QUESTION;
    CHECK(looks(&l, &typing, 0, 24000, 60000, 500, NULL) == 0, "the question has the focus (typing in it): left alone");
    asks.windows = 1; asks.question = WH_Q_NONE;
    CHECK(looks(&l, &asks, 0, 60500, 61500, 500, NULL) == 0, "SAI waits for an answer, its question not found: left alone too");
    CHECK(looks(&l, &view, 0, 62000, 90000, 500, NULL) == 0, "another window of SAI's open: left alone");
    CHECK(looks(&l, &other, 0, 92000, 120000, 500, NULL) == 0, "another window of SAI's has the focus (typing in it): left alone");
    CHECK(looks(&l, &away, 1, 122000, 150000, 500, NULL) == 0, "a hidden window of SAI's own has the focus: left alone");
    CHECK(!LOST(&l, 7, &away, 0, 152000) && LOST(&l, 7, &away, 0, 152500) == WH_LOST_TELL,
          "those closed, the focus away: told");

    memset(&l, 0, sizeof l);
    CHECK(looks(&l, &away, 0, 1000, 20000, 100, &at) >= 1 && at == 1000 + WH_LOST_SETTLED_MS, "SAI's start: left to the app's own wakes first");

    /* THE TRAP (0.7.3-pretest11): SAI never active from its start on, and our
     * DLL, which alone can make it active, in SAI only 17 s after its window */
    memset(&l, 0, sizeof l);
    in_sai = 0;
    CHECK(looks(&l, &away, 0, 0, 17000, 500, NULL) == 0, "SAI's start, our DLL not in it yet: nobody would hear the app, not told");
    CHECK(wh_lost_next_ms(&l, 2000) == 2000, "and no quicker looks for it");
    in_sai = 1;
    CHECK(looks(&l, &away, 0, 17500, 60000, 500, &at) == WH_LOST_TRIES && at == 17500 + WH_LOST_SETTLED_MS,
          "our DLL there: a moment for the app's own wake, then all the tries, none used up before");
    memset(&l, 0, sizeof l);
    in_sai = 0;
    looks(&l, &active, 0, 0, 16000, 2000, NULL);
    in_sai = 1;
    looks(&l, &active, 0, 18000, 30000, 2000, NULL);
    CHECK(looks(&l, &away, 0, 32000, 33000, 500, &at) == 1 && at == 32500, "lost long after our DLL came: told at once");
    memset(&l, 0, sizeof l);
    in_sai = 0;
    struct wh_sai_state start_question = { 1, 2, 0, WH_Q_BEHIND, WH_FOCUS_NOT_SAI };
    CHECK(looks(&l, &start_question, 0, 100000, 110000, 500, &at) >= 1 && at == 100000 + WH_LOST_SETTLED_MS,
          "a question at SAI's start needs no DLL: given the focus");
    CHECK(!LOST(&l, 9, &away, 0, 120000), "another SAI, without our DLL so far");
    in_sai = 1;
    CHECK(!LOST(&l, 9, &away, 0, 120500) && !LOST(&l, 9, &away, 0, 126000) && LOST(&l, 9, &away, 0, 126500) == WH_LOST_TELL,
          "and then with it: its time counts from there");

    /* another program takes the focus every time SAI gets it */
    memset(&l, 0, sizeof l);
    looks(&l, &active, 0, 0, 20000, 2000, NULL);
    int told = 0;
    for (int64_t t = 22000; t < 322000; t += 3000) {
        told += looks(&l, &away, 0, t, t + 2000, 500, NULL);
        told += looks(&l, &active, 0, t + 2500, t + 2500, 500, NULL);
    }
    CHECK(told == WH_LOST_TRIES, "no fight over the focus");
    CHECK(looks(&l, &active, 0, 330000, 341000, 1000, NULL) == 0 && looks(&l, &away, 0, 342000, 343000, 500, NULL) == 1,
          "SAI kept it for ten seconds: told again");

    /* SAI closed and started again: its start anew */
    CHECK(!LOST(&l, 0, &none, 0, 400000) && !LOST(&l, 9, &away, 0, 401000) && !LOST(&l, 9, &away, 0, 402000)
          && LOST(&l, 9, &away, 0, 407000), "another SAI: its start counts anew");

    unsigned char out[WH_LOST_SIZE];
    wh_pack_lost(out, 1, "explorer.exe");
    CHECK(out[0] == 109 && out[1] == 1 && strcmp((char *)out + 2, "explorer.exe") == 0, "SAI_LOST: the bytes");
    CHECK(WH_LOST_SIZE <= 64, "SAI_LOST: fits the app's 64-byte buffer");
    wh_pack_lost(out, 0, "a program with a name far longer than forty characters.exe");
    CHECK(out[1] == 0 && strlen((char *)out + 2) == WH_LOST_NAME - 1, "SAI_LOST: a long name cut, ended");
}

static void test_gather(void)
{
    int32_t o[4];
    int32_t fine[4] = { 187, 187, 1710, 901 }, wide[4] = { -6, -6, 4144, 1205 }, off[4] = { 2500, 100, 800, 600 },
            up[4] = { 100, -300, 800, 600 };
    CHECK(!wh_gather_target(fine, 2000, 1200, o), "floating view on the screen: stays");
    CHECK(wh_gather_target(wide, 2000, 1200, o) && o[0] == 0 && o[1] == 0 && o[2] == 2000 && o[3] == 1200,
          "a view wider and taller than the screen: made its size, at 0,0");
    CHECK(wh_gather_target(off, 2000, 1200, o) && o[0] == 1200 && o[1] == 100 && o[2] == 800 && o[3] == 600,
          "a window off the right edge: moved onto the screen, size kept");
    CHECK(wh_gather_target(up, 2000, 1200, o) && o[0] == 100 && o[1] == 0, "a window above the top: moved down");
    CHECK(sizeof(int32_t) * 4 == sizeof o, "out holds x, y, w, h");
}

static int after_call(const char *bytes, int n)
{
    /* the n bytes of an instruction, right before the address; no call before them */
    unsigned char b[7];
    memset(b, 0x90, sizeof(b));
    memcpy(b + 7 - n, bytes, (size_t)n);
    return wh_after_call(b);
}

static void test_where_sai(void)
{
    /* WHERE_SAI: whose code a stuck SAI is in; exact only in Wine and in Pen */
    static const struct wh_module m[] = {
        { 0x140000000ULL, 0x500000, "sai2.exe", 0 }, { 0x7ff812340000ULL, 0x1000, "wintab32.dll", 1 }, { 0x10000, 0x10, "small.dll", 1 },
        { 0x7ff900000000ULL, 0x90000, "ntdll.dll", 1 },
    };
    char t[200];
    CHECK(wh_place(m, 3, 0x140123456ULL, t, sizeof(t)) && strcmp(t, "sai2.exe") == 0, "WHERE_SAI: SAI is named, never where in it");
    CHECK(wh_spot(m, 3, 0x140123456ULL) == 0x140000000ULL && wh_spot(m, 3, 0x7ff812340123ULL) == 0x7ff812340123ULL && wh_spot(m, 3, 5) == 0,
        "WHERE_SAI: an address in SAI is not even kept, one in Pen is");
    CHECK(wh_exact("C:\\windows\\system32\\ntdll.dll", "ntdll.dll") && wh_exact("c:\\WINDOWS\\system32\\USER32.dll", "USER32.dll")
        && wh_exact("Z:\\pen\\wintab32.dll", "WinTab32.dll") && wh_exact("Z:\\pen\\saistart.dll", "saistart.dll"), "WHERE_SAI: exact in Wine and in Pen");
    CHECK(!wh_exact("C:\\SAI2\\sai2.exe", "sai2.exe") && !wh_exact("D:\\windows\\sai2.exe", "sai2.exe") && !wh_exact("C:\\windows2\\a.dll", "a.dll")
        && !wh_exact("", "") && !wh_exact("C:\\SAI2\\wintab32.dll.exe", "wintab32.dll.exe") && !wh_exact("C:\\SAI2\\other.dll", "other.dll"),
        "WHERE_SAI: and nowhere else");
    CHECK(wh_place(m, 3, 0x7ff812340000ULL, t, sizeof(t)) && strcmp(t, "wintab32.dll+0x0") == 0, "WHERE_SAI: a DLL's first byte, far up in memory");
    CHECK(wh_place(m, 3, 0x1000f, t, sizeof(t)) && strcmp(t, "small.dll+0xf") == 0, "WHERE_SAI: its last byte");
    CHECK(!wh_place(m, 3, 0x10010, t, sizeof(t)) && strcmp(t, "?") == 0, "WHERE_SAI: one past it is in no program");
    CHECK(!wh_place(m, 3, 0, t, sizeof(t)) && !wh_place(m, 0, 0x140123456ULL, t, sizeof(t)), "WHERE_SAI: nowhere, and no programs known");

    struct wh_spots s = { 0 };
    CHECK(wh_spots_text(&s, m, 3, 6, t, sizeof(t)) == 0 && t[0] == 0, "WHERE_SAI: nothing seen, nothing said");
    for (int i = 0; i < 20; i++) wh_seen(&s, wh_spot(m, 4, i % 4 == 0 ? 0x7ff900000010ULL : i == 5 ? 5 : 0x140123400ULL + (unsigned)i));
    CHECK(wh_spots_text(&s, m, 4, 6, t, sizeof(t)) == 3
        && strcmp(t, "sai2.exe (14 of 20 looks), ntdll.dll+0x10 (5), ? (1)") == 0, "WHERE_SAI: the place it is at most often comes first, all of SAI as one");
    CHECK(wh_spots_text(&s, m, 4, 1, t, sizeof(t)) == 1 && strcmp(t, "sai2.exe (14 of 20 looks)") == 0, "WHERE_SAI: only as many as asked for");
    char small[36];
    CHECK(wh_spots_text(&s, m, 4, 6, small, sizeof(small)) == 1
        && strcmp(small, "sai2.exe (14 of 20 looks)") == 0, "WHERE_SAI: one that does not fit is left out whole");
    memset(&s, 0, sizeof(s));
    for (int i = 0; i < 3 * WH_SPOTS_MAX; i++) wh_seen(&s, 0x140000000ULL + (unsigned)i);
    wh_seen(&s, 0x140000000ULL);
    CHECK(s.n == WH_SPOTS_MAX && s.looks == 3 * WH_SPOTS_MAX + 1 && s.times[0] == 2, "WHERE_SAI: more places than there is room for");

    CHECK(after_call("\xE8\x10\x20\x30\x40", 5), "WHERE_SAI: a call to a fixed place");
    CHECK(after_call("\xFF\xD0", 2) && after_call("\x41\xFF\xD2", 3), "WHERE_SAI: a call through a register");
    CHECK(after_call("\xFF\x15\x10\x20\x30\x40", 6), "WHERE_SAI: a call to Windows (through the import table)");
    CHECK(after_call("\xFF\x50\x18", 3) && after_call("\xFF\x90\x10\x01\x00\x00", 6), "WHERE_SAI: a call to an object's function");
    CHECK(after_call("\xFF\x54\x24\x08", 4) && after_call("\xFF\x94\x24\x10\x01\x00\x00", 7), "WHERE_SAI: a call through the stack");
    CHECK(after_call("\xFF\x14\xC8", 3) && after_call("\xFF\x14\x85\x10\x20\x30\x40", 7), "WHERE_SAI: a call through a table");
    CHECK(!after_call("", 0) && !after_call("\xE9\x10\x20\x30\x40", 5) && !after_call("\xFF\xE0", 2) && !after_call("\xFF\xC0", 2),
        "WHERE_SAI: a jump or a sum is no call");
    CHECK(!after_call("\xFF\xD0\x90", 3) && !after_call("\xE8\x10\x20\x30\x40\x90", 6) && !after_call("\xFF\x50\x18\x90", 4),
        "WHERE_SAI: a call that ends elsewhere does not count");
}

static void test_canvas_at(void)
{
    /* SaiPenRequests.canvasAt: byte 110, int number, int x, int y */
    struct req q; r_start(&q, WH_CANVAS_AT);
    CHECK(q.d[0] == 110, "CANVAS_AT: byte 0 is 110, as SaiPenRequests.CANVAS_AT");
    wh_put_i32(q.d + 1, 70000);
    wh_put_i32(q.d + 5, 1310);
    wh_put_i32(q.d + 9, -6);
    int32_t id = 0, x = 0, y = 0;
    struct wh_reader r = { q.d, WH_REQUEST_MAX, 1 };
    CHECK(wh_read_canvas_at(&r, &id, &x, &y) && id == 70000 && x == 1310 && y == -6, "CANVAS_AT: number and point");
    struct wh_reader cut = { q.d, 12, 1 };
    CHECK(!wh_read_canvas_at(&cut, &id, &x, &y), "CANVAS_AT: one cut short is no question");
    /* CanvasTapTest.theAnswerAsWinhandlerPacksIt has the same bytes */
    unsigned char out[WH_CANVAS_AT_SIZE];
    wh_pack_canvas_at(out, 70000, 1, (const int32_t[4]) { 404, -6, 595, 619 });
    CHECK(sizeof out == 22 && memcmp(out, "\x6e\x70\x11\x01\x00\x01\x94\x01\x00\x00\xfa\xff\xff\xff\x53\x02\x00\x00\x6b\x02\x00\x00", 22) == 0,
        "CANVAS_AT: the answer, a canvas and the inside of its window");
    wh_pack_canvas_at(out, -1, 0, (const int32_t[4]) { 0, 0, 0, 0 });
    CHECK(memcmp(out, "\x6e\xff\xff\xff\xff\x00\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0", 22) == 0, "CANVAS_AT: the answer, not one");

    CHECK(wh_is_canvas_title(L"NewCanvas1 (25%)", 0) && wh_is_canvas_title(L"NewCanvas1 (*) (25%)", 0), "a canvas, saved or not");
    CHECK(wh_is_canvas_title(L"NewCanvas1 (*) (25%)", 1), "a floating view");
    CHECK(wh_is_canvas_title(L"\x7d75 (33.3%)", 0) && wh_is_canvas_title(L"a (b) (1600%)", 0), "any name, any zoom");
    CHECK(!wh_is_canvas_title(L"", 0) && !wh_is_canvas_title(L"25%", 0) && !wh_is_canvas_title(L"0.0\x00b0", 0), "no title, the zoom box, the angle box");
    CHECK(!wh_is_canvas_title(L"New Canvas", 1) && !wh_is_canvas_title(L"Undo the operation.", 1), "a dialog, a tooltip");
    CHECK(!wh_is_canvas_title(L"a (%)", 0) && !wh_is_canvas_title(L"a (.5%)", 0) && !wh_is_canvas_title(L"a (5.%)", 0)
        && !wh_is_canvas_title(L"a (1.2.3%)", 0) && !wh_is_canvas_title(L"a(25%)", 0) && !wh_is_canvas_title(L"(25%)", 0)
        && !wh_is_canvas_title(L"a (x25%)", 0) && !wh_is_canvas_title(L"a (25%) ", 0), "not quite a zoom");
    CHECK(!wh_is_canvas_title(L"PaintTool SAI Ver.2 (64bit) - sketch (50%)", 1), "SAI's main window, a drawing called \"sketch (50%)\"");
    CHECK(wh_is_canvas_title(L"PaintTool SAI test (50%)", 0), "a drawing called \"PaintTool SAI test\"");
}

int main(void)
{
    test_layout();
    test_exec();
    test_bad_lengths();
    test_kill();
    test_affinity();
    test_mouse();
    test_bring_to_front_and_window();
    test_answers();
    test_copy_string();
    test_maximize();
    test_bring_back_sai();
    test_close_sai();
    test_hidden_question();
    test_window_log();
    test_lost();
    test_gather();
    test_restore_sai();
    test_program_exit();
    test_type_text();
    test_where_sai();
    test_canvas_at();
    printf("%d winhandler protocol case(s), %d failure(s)\n", cases, failures);
    return failures ? 1 : 0;
}

/*
 * Tests for saistart/start_core.h: which questions of SAI's are answered without
 * Wine while it starts, and with what. Runs on the Mac: ./build.sh builds it with
 * the sanitizers. The page is the one StartPageTest.java writes (the fixture).
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "../saistart/start_core.h"

static int failures, cases;

#define CHECK(cond, what) do { cases++; if (cond) printf("  ok   %s\n", what); \
    else { failures++; printf("  FAIL %s (%s:%d)\n", what, __FILE__, __LINE__); } } while (0)

/* Windows text from an ordinary string, a few at a time */
static const uint16_t *w(const char *s)
{
    static uint16_t room[8][600];
    static int next;
    uint16_t *out = room[next++ & 7];
    size_t n = strlen(s);
    for (size_t i = 0; i <= n; i++) out[i] = (unsigned char)s[i];
    return out;
}

static ST_NAMES names;
static uint16_t text[(ST_BYTES - ST_AT_TEXT) / 2];
static uint32_t units, count;

static void add(const char *name)
{
    const uint16_t *s = w(name);
    do text[units++] = *s; while (*s++);
    count++;
}

static void test_names(void)
{
    units = count = 0;
    add("scatter\\Stars.ini");
    add("brushfom\\brshape\\Leaf 2.INI");
    text[units++] = 0x5C0F; text[units++] = 0x0416; text[units++] = 0; count++;    /* not ASCII */
    CHECK(st_names_fill(&names, text, units, count), "a list of three is taken");
    CHECK(st_names_have(&names, w("scatter\\Stars.ini")), "a name on it is found");
    CHECK(st_names_have(&names, w("SCATTER\\stars.INI")), "in any case, as for Windows");
    CHECK(st_names_have(&names, w("brushfom\\brshape\\leaf 2.ini")), "SAI asks for .ini where the file says .INI");
    CHECK(!st_names_have(&names, w("scatter\\Stars.in")) && !st_names_have(&names, w("scatter\\Stars.ini2")),
          "a name that only begins the same is not");
    CHECK(!st_names_have(&names, w("")) && !st_names_have(&names, NULL), "nor none at all");
    const uint16_t other[] = { 0x5C0F, 0x0416, 0 }, small[] = { 0x5C0F, 0x0436, 0 };
    CHECK(st_names_have(&names, other), "Japanese and Russian letters");
    CHECK(!st_names_have(&names, small), "whose other case is left to Wine");

    CHECK(st_names_fill(&names, text, 0, 0) && !st_names_have(&names, w("scatter\\Stars.ini")), "an empty list answers nothing");
    CHECK(!st_names_fill(&names, text, units, count + 1) && !st_names_have(&names, w("scatter\\Stars.ini")), "one name too few: not the app's text");
    CHECK(!st_names_fill(&names, text, units, count - 1) && !st_names_have(&names, w("scatter\\Stars.ini")), "one too many");
    CHECK(!st_names_fill(&names, text, units - 1, count), "an end without its zero");
    CHECK(!st_names_fill(&names, text, ST_BYTES, count), "longer than the page");
    CHECK(!st_names_fill(&names, text, units, ST_NAMES_MAX + 1), "more names than there is room for");
    text[0] = 0;
    CHECK(!st_names_fill(&names, text, units, count), "an empty name");
}

static void test_many(void)
{
    units = count = 0;
    char name[64];
    for (uint32_t i = 0; i < ST_NAMES_MAX; i++) { snprintf(name, sizeof(name), "scatter\\my shape %u.ini", i); add(name); }
    CHECK(st_names_fill(&names, text, units, count), "as many as there is room for");
    int all = 1, none = 1;
    for (uint32_t i = 0; i < ST_NAMES_MAX; i++) {
        snprintf(name, sizeof(name), "scatter\\My Shape %u.ini", i);
        all &= st_names_have(&names, w(name));
        snprintf(name, sizeof(name), "scatter\\my shape %u.bmp", i);
        none &= !st_names_have(&names, w(name));
    }
    CHECK(all, "every one is found");
    CHECK(none, "and nothing else");
}

static void test_question(void)
{
    const uint16_t *in = st_in_settings(w("C:\\users\\xuser\\Documents\\SYSTEMAX Software Development\\SAIv2\\settings\\scatter\\Stars.ini"));
    CHECK(in && st_same(in, w("scatter\\Stars.ini")), "a path in SAI's settings folder");
    in = st_in_settings(w("C:\\Users\\XUSER\\Documents\\Systemax Software Development\\saiv2\\Settings\\a.ini"));
    CHECK(in && st_same(in, w("a.ini")), "in any case");
    CHECK(!st_in_settings(w("D:\\sai2\\settings\\scatter\\Stars.ini")) && !st_in_settings(w("C:\\SAI2\\sai2.ini")) && !st_in_settings(NULL),
          "a path elsewhere");
    CHECK(st_is_orders(w("Orders")) && st_is_orders(w("ORDERS")), "the section SAI looks for");
    CHECK(!st_is_orders(w("Order")) && !st_is_orders(w("Orders2")) && !st_is_orders(w("Parameters")) && !st_is_orders(NULL), "and no other");
}

static void test_folders(void)
{
    const char *s = "C:\\users\\xuser\\Documents\\SYSTEMAX Software Development\\SAIv2\\settings\\";
    char path[300];
    int right = 1;
    for (int i = 0; i < ST_FOLDERS_N; i++) {
        snprintf(path, sizeof(path), "%s%s\\*", s, st_folder[i]);
        right &= st_folder_of(w(path)) == i;
        snprintf(path, sizeof(path), "%s%s\\bak\\*", s, st_folder[i]);
        right &= st_folder_of(w(path)) == -1;
        snprintf(path, sizeof(path), "%s%s\\*.bmp", s, st_folder[i]);
        right &= st_folder_of(w(path)) == -1;
        snprintf(path, sizeof(path), "%s%s", s, st_folder[i]);
        right &= st_folder_of(w(path)) == -1;
    }
    CHECK(right, "each of the folders is known, all of its files only");
    snprintf(path, sizeof(path), "%sSCATTER\\*", s);
    CHECK(st_folder_of(w(path)) == 4, "in any case");
    snprintf(path, sizeof(path), "%sbrushfom\\*", s);
    CHECK(st_folder_of(w(path)) == -1 && st_folder_of(w("F:\\scatter\\*")) == -1 && st_folder_of(w("")) == -1
          && st_folder_of(NULL) == -1, "no other folder is");

    const uint64_t s1 = 10000000ull, t = 134000000000000000ull;
    CHECK(st_folder_good(t, t, t, t + 100 * s1), "a folder nobody touches");
    CHECK(st_folder_good(t, t, t, t + 2 * s1) && !st_folder_good(t, t, t, t + 2 * s1 - 1), "for two seconds");
    CHECK(!st_folder_good(t, t + 1, t + 1, t + 100 * s1), "changed while it was listed");
    CHECK(!st_folder_good(t, t, t + 1, t + 100 * s1), "changed since");
    CHECK(!st_folder_good(t, t, 0, t + 100 * s1) && !st_folder_good(0, 0, 0, t), "gone, or its time cannot be told");
    CHECK(!st_folder_good(t, t, t, t - 1) && !st_folder_good(t, t, t, 0), "a folder from the future: the clock was changed");
}

static void test_default(void)
{
    uint16_t out[16];
    memset(out, 0xAA, sizeof(out));
    CHECK(st_default(w("@"), out, 0x3FF) == 1 && out[0] == '@' && out[1] == 0, "SAI's own default comes back");
    CHECK(st_default(w(""), out, 16) == 0 && out[0] == 0, "an empty one too");
    CHECK(st_default(w("abc"), out, 4) == 3 && st_same(out, w("abc")), "one that just fits");
    CHECK(st_default(w("abc"), out, 3) == -1 && st_default(w("a"), out, 0) == -1, "one Windows would cut: left to Wine");
    CHECK(st_default(w("\"a\""), out, 16) == -1 && st_default(w("'a'"), out, 16) == -1, "in quotes: left to Wine");
    CHECK(st_default(w("a "), out, 16) == -1 && st_default(w(" "), out, 16) == -1, "with a space at the end: left to Wine");
    CHECK(st_default(NULL, out, 16) == -1 && st_default(w("a"), NULL, 16) == -1, "none, or nowhere to put it");
}

static ST_MEM mem;
#define WINDOW(i) ((const void *)(uintptr_t)(0x00010020u + 2u * (i)))

static void test_notes(void)
{
    void *v = NULL;
    int x, y;
    CHECK(!st_mem_get(&mem, WINDOW(1), &v), "a window not heard of");
    st_mem_put(&mem, WINDOW(1), &x);
    CHECK(st_mem_get(&mem, WINDOW(1), &v) && v == &x, "SAI's note is kept");
    st_mem_put(&mem, WINDOW(1), &y);
    CHECK(st_mem_get(&mem, WINDOW(1), &v) && v == &y, "a new one replaces it");
    st_mem_put(&mem, WINDOW(1), NULL);
    CHECK(!st_mem_get(&mem, WINDOW(1), &v), "dropped: Wine is asked again");
    st_mem_put(&mem, WINDOW(1), &x);
    CHECK(st_mem_get(&mem, WINDOW(1), &v) && v == &x, "and learnt again");
    st_mem_put(&mem, WINDOW(2), NULL);
    CHECK(!st_mem_get(&mem, WINDOW(2), &v) && mem.used == 1, "an empty answer is never kept");
    st_mem_put(&mem, NULL, &x);
    CHECK(!st_mem_get(&mem, NULL, &v) && mem.used == 1, "no window, no note");

    /* the same slot for many: each keeps its own (a window's number is used again with another upper half) */
    memset(&mem, 0, sizeof(mem));
    static char note[ST_MEM_N * 2];
    int right = 1;
    for (uint32_t i = 0; i < 700; i++) st_mem_put(&mem, (const void *)(uintptr_t)(0x20 + (i % 7) * 0x10000u + (i / 7) * 2u), note + i);
    for (uint32_t i = 0; i < 700; i++)
        right &= st_mem_get(&mem, (const void *)(uintptr_t)(0x20 + (i % 7) * 0x10000u + (i / 7) * 2u), &v) && v == note + i;
    CHECK(right && mem.used == 700, "700 windows, each with its own note");

    /* more than there is room for: some are forgotten, none is wrong */
    memset(&mem, 0, sizeof(mem));
    int wrong = 0, known = 0;
    for (uint32_t i = 0; i < ST_MEM_N * 2; i++) {
        st_mem_put(&mem, WINDOW(i), note + i);
        if (!st_mem_get(&mem, WINDOW(i), &v) || v != note + i) wrong++;
    }
    for (uint32_t i = 0; i < ST_MEM_N * 2; i++) if (st_mem_get(&mem, WINDOW(i), &v)) { known++; if (v != note + i) wrong++; }
    CHECK(wrong == 0 && known > 0 && known < (int)ST_MEM_N * 2 && mem.used <= ST_MEM_N / 4 * 3, "more windows than room: forgotten, never wrong");
}

static void test_wininfo(void)
{
    CHECK(st_is_wininfo(w("SYSTEMAX-WININFO")), "SAI's note by its name");
    CHECK(!st_is_wininfo(w("SYSTEMAX-WININF")) && !st_is_wininfo(w("SYSTEMAX-WININFO2")) && !st_is_wininfo(w("systemax-wininfo")) && !st_is_wininfo(NULL),
          "no other property");
}

/* `rounds` messages, each after a wait of `wait` us and followed by `work` us; when it was ready, or 0 */
static int64_t ready_at(ST_IDLE *s, int64_t *now, int rounds, int64_t wait, int64_t work)
{
    for (int i = 0; i < rounds; i++) {
        int64_t from = *now;
        *now += wait;
        if (st_idle(s, from, *now)) return *now;
        *now += work;
    }
    return 0;
}

static void test_ready(void)
{
    ST_IDLE s;
    int64_t t = 1000;
    memset(&s, 0, sizeof(s));
    CHECK(ready_at(&s, &t, 1, ST_READY_US, 0) != 0, "ready: no message for a while");
    memset(&s, 0, sizeof(s)); t = 1000;
    CHECK(ready_at(&s, &t, 600, 100, 9000) == 0, "not while one message comes after the other");
    int64_t last = t;
    CHECK(ready_at(&s, &t, 50, 47000, 3000) - last <= 320000, "then soon, though a timer of 50 ms goes on");
    memset(&s, 0, sizeof(s)); t = 1000;
    CHECK(ready_at(&s, &t, 200, 20000, 30000) == 0, "not while SAI works more than it waits");
    memset(&s, 0, sizeof(s)); t = 1000;
    CHECK(ready_at(&s, &t, 2, 50000, 100) == 0 && (t += 6000000, ready_at(&s, &t, 2, 50000, 100)) == 0,
          "a short rest before a long piece of work does not count");
    CHECK(ready_at(&s, &t, 3, 50000, 100) != 0, "the one after it does");
}

/* the page as StartPage.java writes it: a hex line per 32 bytes */
static void test_page(const char *path)
{
    static unsigned char page[ST_BYTES];
    FILE *f = fopen(path, "r");
    CHECK(f != NULL, "the app's page is there");
    if (!f) return;
    char line[256];
    size_t n = 0;
    while (fgets(line, sizeof(line), f)) {
        if (line[0] == '#') continue;
        for (char *p = line; p[0] > ' ' && p[1] > ' '; p += 2) {
            char two[3] = { p[0], p[1], 0 };
            page[n++] = (unsigned char)strtoul(two, NULL, 16);
        }
    }
    fclose(f);
    uint32_t v[ST_AT_TEXT / 4];
    memcpy(v, page, sizeof(v));
    CHECK(v[ST_AT_MAGIC / 4] == ST_MAGIC && v[ST_AT_LIST / 4] == ST_LIST_READY, "its beginning");
    CHECK(v[ST_AT_WANT / 4] == (ST_FILES | ST_WINDOWS | ST_WAITS | ST_FOLDERS) && v[ST_AT_STATE / 4] == 0 && v[ST_AT_READY / 4] == 0, "what is wanted, and nothing done yet");
    CHECK(st_names_fill(&names, (const uint16_t *)(void *)(page + ST_AT_TEXT), v[ST_AT_UNITS / 4], v[ST_AT_NAMES / 4]) && names.names == 3, "its list");
    const uint16_t small[] = { 's','c','a','t','t','e','r','\\', 0x5C0F, '.','i','n','i', 0 };
    CHECK(st_names_have(&names, w("scatter\\Stars.ini")) && st_names_have(&names, w("brushfom\\brshape\\leaf.ini")) && st_names_have(&names, small), "its names");
}

int main(int argc, char **argv)
{
    test_names();
    test_many();
    test_question();
    test_folders();
    test_default();
    test_notes();
    test_wininfo();
    test_ready();
    test_page(argc > 1 ? argv[1] : "tests/fixtures/android-start-page.txt");
    printf("%d start case(s), %d failure(s)\n", cases, failures);
    return failures ? 1 : 0;
}

/*
 * SAI's start, made shorter: the rules. Plain C, no Windows calls, so
 * tests/test_saistart.c runs them on any machine. saistart.c says what they
 * are for.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#ifndef ST_CORE_H
#define ST_CORE_H

#include <stdint.h>
#include <string.h>

/* THE PAGE. C:\saipen_start.bin: the app makes it anew before every start
 * (StartPage.java, the same numbers) and SAI's process maps it. Every number
 * is 32-bit and little-endian; the text is 16-bit units, as in Windows. */
#define ST_BYTES (1u << 20)
#define ST_MAGIC 0x31545353u        /* the bytes SST1 */
enum {
    ST_AT_MAGIC = 0,
    ST_AT_LIST = 4,                 /* the app: ST_LIST_*, written last */
    ST_AT_UNITS = 8,                /* the app: how long the text is, in units */
    ST_AT_NAMES = 12,               /* the app: how many names are in it */
    ST_AT_STATE = 16,               /* the DLL: ST_IN and what it answers */
    ST_AT_READY = 20,               /* the DLL: ST_ASKS or ST_UP once SAI waits for the person */
    ST_AT_FILES_HERE = 24,          /* questions about brush files answered from the list */
    ST_AT_FILES_WINE = 28,          /* and those left to Wine */
    ST_AT_WINDOWS_HERE = 32,        /* questions about windows answered from memory */
    ST_AT_WINDOWS_WINE = 36,
    ST_AT_WRONG = 40,               /* the check only: answers that differ from Wine's */
    ST_AT_READY_MS = 44,            /* ST_UP, from the DLL's first moment in SAI */
    ST_AT_FILES_FROM_MS = 48,       /* the first and the last question about a brush file */
    ST_AT_FILES_TO_MS = 52,
    ST_AT_WANT = 56,                /* the app: what the DLL is to do (ST_FILES, ST_WINDOWS, ST_WAITS) */
    ST_AT_ASKED_MS = 60,            /* ST_ASKS, the same clock */
    ST_AT_FOLDERS_HERE = 64,        /* listings of a folder that were there before SAI asked */
    ST_AT_FOLDERS_WINE = 68,        /* and those of the same folders left to Wine */
    ST_AT_FOLDERS_MS = 72,          /* the last folder was read, the same clock */
    ST_AT_TEXT = 96
};
enum { ST_LIST_NONE = 0, ST_LIST_READING = 1, ST_LIST_READY = 2 };
enum { ST_IN = 1, ST_FILES = 2, ST_WINDOWS = 4, ST_WAITS = 8, ST_CHECKS = 16, ST_FOLDERS = 32 };
enum { ST_ASKS = 1, ST_UP = 2 };    /* a question before most of the start; or all is done */

/* ---- the brush files that have no [Orders] ---------------------------------
 * The names are paths from SAI's settings folder, "scatter\Stars.ini", each
 * ended by a zero. The letters A to Z are the same as a to z, as for Windows;
 * any other letter in another case is simply not found, and Wine answers. */
#define ST_SLOTS 32768u             /* a power of two */
#define ST_NAMES_MAX 16000u         /* so a free slot is always near */
typedef struct {
    const uint16_t *text;
    uint32_t names;
    uint32_t at[ST_SLOTS];          /* 1 + where a name begins, 0: free */
} ST_NAMES;

static inline uint16_t st_low(uint16_t c) { return c >= 'A' && c <= 'Z' ? (uint16_t)(c + 32) : c; }

static inline uint32_t st_hash(const uint16_t *s)
{
    uint32_t h = 2166136261u;
    for (; *s; s++) h = (h ^ st_low(*s)) * 16777619u;
    return h ^ h >> 15;
}

static inline int st_same(const uint16_t *a, const uint16_t *b)
{
    while (*a && st_low(*a) == st_low(*b)) { a++; b++; }
    return *a == 0 && *b == 0;
}

/* 0 if the text is not what the app writes: then nothing is answered from it */
static inline int st_names_fill(ST_NAMES *t, const uint16_t *text, uint32_t units, uint32_t names)
{
    memset(t, 0, sizeof(*t));
    if (units > (ST_BYTES - ST_AT_TEXT) / 2 || names > ST_NAMES_MAX) return 0;
    if (units && text[units - 1] != 0) return 0;
    uint32_t n = 0;
    for (uint32_t p = 0; p < units; n++) {
        if (n == names || text[p] == 0) { memset(t, 0, sizeof(*t)); return 0; }
        uint32_t i = st_hash(text + p) & (ST_SLOTS - 1);
        while (t->at[i]) i = (i + 1) & (ST_SLOTS - 1);
        t->at[i] = p + 1;
        while (text[p]) p++;
        p++;
    }
    if (n != names) { memset(t, 0, sizeof(*t)); return 0; }
    t->text = text;
    t->names = names;
    return 1;
}

static inline int st_names_have(const ST_NAMES *t, const uint16_t *name)
{
    if (!t->names || !name || !*name) return 0;
    for (uint32_t i = st_hash(name) & (ST_SLOTS - 1); t->at[i]; i = (i + 1) & (ST_SLOTS - 1))
        if (st_same(t->text + t->at[i] - 1, name)) return 1;
    return 0;
}

/* does `s` begin with `ascii` (small letters), whatever the case? */
static inline int st_begins(const uint16_t *s, const char *ascii)
{
    for (; *ascii; s++, ascii++) if (st_low(*s) != (unsigned char)*ascii) return 0;
    return 1;
}

/* the part of a path behind SAI's settings folder, or NULL if it lies elsewhere */
static inline const uint16_t *st_in_settings(const uint16_t *path)
{
    static const char folder[] = "\\saiv2\\settings\\";
    if (!path) return NULL;
    for (; *path; path++) if (st_begins(path, folder)) return path + sizeof(folder) - 1;
    return NULL;
}

/* ---- the folders with many files --------------------------------------------
 * SAI lists them while it starts, in this order, two of them twice. */
#define ST_FOLDERS_N 6
static const char *const st_folder[ST_FOLDERS_N] = {
    "papertex", "brushfom\\blotmap", "brushfom\\bristle", "brushfom\\brshape", "scatter", "brushtex"
};

/* which of them "...\SAIv2\settings\<folder>\*" is, or -1 */
static inline int st_folder_of(const uint16_t *path)
{
    const uint16_t *name = st_in_settings(path);
    for (int i = 0; name && i < ST_FOLDERS_N; i++) {
        size_t n = strlen(st_folder[i]);
        if (st_begins(name, st_folder[i]) && name[n] == '\\' && name[n + 1] == '*' && name[n + 2] == 0) return i;
    }
    return -1;
}

/* May a listing be used that was begun at `began` and ended with the folder as
 * `after`? `before`, `after`, `now`: when the folder last changed, as Windows
 * says it (100 ns), right before the listing, right after, and when SAI asks.
 * THE TRAP: that time moves in steps of some milliseconds. A folder that had
 * just changed can change again and show the same time; so only one that has
 * been quiet for two seconds counts (SAI's very first start fills them). */
#define ST_QUIET (2 * 10000000ull)
static inline int st_folder_good(uint64_t before, uint64_t after, uint64_t now, uint64_t began)
{
    return before && before == after && after == now && before < began && began - before >= ST_QUIET;
}

/* the one section SAI looks for while it starts */
static inline int st_is_orders(const uint16_t *section)
{
    return section && st_begins(section, "orders") && section[6] == 0;
}

/* What Windows answers when the section is not in the file: the caller's own
 * default. Its length, or -1 for a default Windows would change first (a
 * quote in front, a space at the end) or cut: that is left to Wine. */
static inline int st_default(const uint16_t *def, uint16_t *out, uint32_t room)
{
    uint32_t n = 0;
    if (!def || !out || def[0] == '"' || def[0] == '\'') return -1;
    while (def[n]) if (++n >= room) return -1;
    if (room == 0 || (n && def[n - 1] == ' ')) return -1;
    memcpy(out, def, (n + 1) * sizeof(*out));
    return (int)n;
}

/* ---- SAI's own note about each of its windows --------------------------------
 * The rules of wtc_propc_* in the DLL's wintab_core.h, with room for all of
 * SAI's windows (about 600 while it starts): only the one property, an empty
 * answer is never kept, SetPropW replaces or drops the entry, saistart.c asks
 * IsWindow() before it uses one, and an answer that raced a SetPropW is not
 * kept (`gen`). Full: everything is forgotten and learnt anew. */
#define ST_MEM_N 4096u              /* a power of two, see st_mem_slot */
typedef struct { const void *window; void *value; } ST_MEM_ENTRY;
typedef struct { ST_MEM_ENTRY e[ST_MEM_N]; uint32_t used, gen; } ST_MEM;

/* its slot, or the free one where it would go */
static inline uint32_t st_mem_slot(const ST_MEM *m, const void *window)
{
    uint32_t i = ((uint32_t)((uintptr_t)window >> 1) * 2654435761u) >> 20;
    while (m->e[i].window && m->e[i].window != window) i = (i + 1) & (ST_MEM_N - 1);
    return i;
}

static inline int st_mem_get(const ST_MEM *m, const void *window, void **value)
{
    if (!window) return 0;
    const ST_MEM_ENTRY *e = &m->e[st_mem_slot(m, window)];
    if (!e->window || !e->value) return 0;
    *value = e->value;
    return 1;
}

/* value NULL: from now on Wine is asked again */
static inline void st_mem_put(ST_MEM *m, const void *window, void *value)
{
    if (!window) return;
    uint32_t i = st_mem_slot(m, window);
    if (!m->e[i].window) {
        if (!value) return;
        if (m->used >= ST_MEM_N / 4 * 3) {
            memset(m->e, 0, sizeof(m->e));
            m->used = 0;
            i = st_mem_slot(m, window);
        }
        m->e[i].window = window;
        m->used++;
    }
    m->e[i].value = value;
}

static inline int st_is_wininfo(const uint16_t *name)
{
    static const char want[] = "SYSTEMAX-WININFO";
    if (!name) return 0;
    for (int i = 0; ; i++) {
        if (name[i] != (unsigned char)want[i]) return 0;
        if (!want[i]) return 1;
    }
}

/* ---- does SAI wait for the person? --------------------------------------------
 * SAI's window thread has waited for messages for ST_READY_US and hardly worked
 * in between: everything is read, built and drawn. A question SAI asks at its
 * start ("restricted mode", without a licence) waits in the same way: then the
 * person has to see it, and most of the start is still to come (saistart.c).
 * THE TRAP: one long wait never comes. SAI has a timer of 50 ms, which it
 * answers in no time, so the waits are added up; what is added up begins anew
 * as soon as the work in between is more than a quarter of it and a bit. */
#define ST_READY_US 150000
#define ST_WORK_US 30000
typedef struct { int64_t waited, worked, last; } ST_IDLE;

/* SAI asked for a message at `from` and had it at `to`, microseconds. 1: ready */
static inline int st_idle(ST_IDLE *s, int64_t from, int64_t to)
{
    if (s->last) s->worked += from - s->last;
    if (s->worked > s->waited / 4 + ST_WORK_US) s->waited = s->worked = 0;
    s->waited += to - from;
    s->last = to;
    return s->waited >= ST_READY_US;
}

#endif

/*
 * saistart.dll for Pen on Android: SAI's start, made shorter.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 *
 * Where the time goes, on a Galaxy Tab S6 Lite with 450 brush shapes of the
 * person's own (2026-12-25), of the 28 s from the tap until Pen shows SAI:
 *   - 10 s: SAI opens the small .ini file beside each brush shape three times
 *     and looks for a section [Orders]. Not one of the 450 files has it. Every
 *     open goes through Android's service for shared files, 7 ms each.
 *   - 6 s: SAI builds its panels, about 600 small windows, and asks Wine for
 *     its own note about a window ("SYSTEMAX-WININFO") 19,000 times.
 *   - 4 s: SAI is ready, and Pen waits to be sure of it.
 *   - 1 s: SAI lists the folders with its brush shapes and papers, 2200 files,
 *     the largest twice (seen once the other three were gone, 2026-12-26).
 *
 * What this DLL does, inside SAI's process and only for SAI's own calls:
 *   - GetPrivateProfileStringW: while Wine starts, the app reads all those files
 *     itself, several at once (BrushFiles.java), and lists the ones without an
 *     [Orders] in them. For these the answer is SAI's own default, at once. A
 *     file that has it, or any other question, goes to Wine as always; so does
 *     everything once SAI is ready, or has written one of these files.
 *   - GetPropW, SetPropW: the note is kept from the moment SAI writes it
 *     (st_mem_*). wintab32.dll does the same for drawing, but SAI loads that
 *     only when its panels are done.
 *   - FindFirstFileExW, FindNextFileW, FindClose: a thread of this DLL has Wine
 *     list those folders while SAI still does other things, and SAI gets Wine's
 *     own entries, in Wine's order. Before each use the folder must show the same
 *     time of its last change as before and after the listing.
 *   - GetMessageW, WaitMessage: tells the app when SAI has nothing left to do, or
 *     asks the person something, so that the cover over SAI goes at that moment
 *     (SaiStartup.java).
 *
 * How it gets there: winhandler.exe sets a Windows hook (WH_CBT) and starts SAI.
 * Wine loads the hook's DLL, this one, into SAI when SAI makes its first window,
 * and winhandler takes the hook away again. If any of it fails, SAI starts as it
 * always did. Nothing in SAI's files changes, and it works by the names of
 * Windows' functions, so it does not depend on SAI's version.
 *
 * SAIPEN_START_CHECK=1 (speed tests): Wine is asked as well, every time, and
 * answers that differ are counted in the page and Wine's is used.
 */
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <stdlib.h>
#include "start_core.h"

typedef DWORD  (WINAPI *getini_fn)(LPCWSTR, LPCWSTR, LPCWSTR, LPWSTR, DWORD, LPCWSTR);
typedef BOOL   (WINAPI *setini_fn)(LPCWSTR, LPCWSTR, LPCWSTR, LPCWSTR);
typedef HANDLE (WINAPI *getprop_fn)(HWND, LPCWSTR);
typedef BOOL   (WINAPI *setprop_fn)(HWND, LPCWSTR, HANDLE);
typedef BOOL   (WINAPI *getmsg_fn)(LPMSG, HWND, UINT, UINT);
typedef BOOL   (WINAPI *waitmsg_fn)(void);
static getini_fn  real_getini;
static setini_fn  real_setini;
static getprop_fn real_getprop;
static setprop_fn real_setprop;
static getmsg_fn  real_getmsg;
static waitmsg_fn real_waitmsg;

static unsigned char *page;
static int check;
static LARGE_INTEGER clock_hz, clock_in;
static volatile LONG over;          /* the brush files: Wine answers from here on */
static volatile LONG ready;         /* SAI is up: nothing left to do here but the notes */
static volatile DWORD ui_thread;    /* the thread that made SAI's first window */

static volatile LONG *field(int at) { return (volatile LONG *)(page + at); }

static LONG ms_in(void)
{
    LARGE_INTEGER t;
    QueryPerformanceCounter(&t);
    return (LONG)((t.QuadPart - clock_in.QuadPart) * 1000 / clock_hz.QuadPart);
}

/* only while SAI starts: drawing has no use for the numbers */
static void count(int at) { if (!ready) InterlockedIncrement(field(at)); }

/* ---- brush files ------------------------------------------------------------ */

static SRWLOCK names_lock = SRWLOCK_INIT;
static ST_NAMES names;
static volatile LONG names_state;   /* 0 not looked at, 1 good, 2 not to be used */

static int names_good(void)
{
    static volatile LONG patience = 200;            /* a second in all, once */
    if (names_state) return names_state == 1;
    /* the app is far ahead: it began while Wine started. If it is still at it,
     * its few threads are faster than SAI asking for one file after another. A
     * list that takes longer still is used from the moment it is there. */
    while (*field(ST_AT_LIST) == ST_LIST_READING && patience > 0) { InterlockedDecrement(&patience); Sleep(5); }
    if (*field(ST_AT_LIST) != ST_LIST_READY) return 0;
    AcquireSRWLockExclusive(&names_lock);
    if (!names_state) {
        int good = st_names_fill(&names, (const uint16_t *)(page + ST_AT_TEXT),
                                 (uint32_t)*field(ST_AT_UNITS), (uint32_t)*field(ST_AT_NAMES));
        InterlockedExchange(&names_state, good ? 1 : 2);
    }
    ReleaseSRWLockExclusive(&names_lock);
    return names_state == 1;
}

/* the answer's length, or -1: Wine is to be asked */
static int from_list(LPCWSTR section, LPCWSTR key, LPCWSTR def, LPWSTR out, DWORD size, LPCWSTR file)
{
    if (over || !key || !st_is_orders((const uint16_t *)section)) return -1;
    const uint16_t *name = st_in_settings((const uint16_t *)file);
    if (!name || !names_good() || !st_names_have(&names, name)) return -1;
    return st_default((const uint16_t *)def, (uint16_t *)out, size);
}

static DWORD WINAPI my_GetPrivateProfileStringW(LPCWSTR section, LPCWSTR key, LPCWSTR def, LPWSTR out,
                                                DWORD size, LPCWSTR file)
{
    int brush = !ready && st_is_orders((const uint16_t *)section);
    if (brush && !*field(ST_AT_FILES_FROM_MS)) *field(ST_AT_FILES_FROM_MS) = ms_in();
    int n = from_list(section, key, def, out, size, file);
    if (n >= 0 && check) {
        WCHAR wines[1024] = L"";
        DWORD w = real_getini(section, key, def, wines, size < 1024 ? size : 1024, file);
        if (w != (DWORD)n || lstrcmpW(wines, out) != 0) {
            count(ST_AT_WRONG);
            n = -1;
        }
    }
    DWORD r = n >= 0 ? (DWORD)n : real_getini(section, key, def, out, size, file);
    if (brush) {
        count(n >= 0 ? ST_AT_FILES_HERE : ST_AT_FILES_WINE);
        *field(ST_AT_FILES_TO_MS) = ms_in();
    }
    return r;
}

/* SAI writes one of these files (the order of its brush shapes, say) */
static BOOL WINAPI my_WritePrivateProfileStringW(LPCWSTR section, LPCWSTR key, LPCWSTR value, LPCWSTR file)
{
    if (st_in_settings((const uint16_t *)file)) InterlockedExchange(&over, 1);
    return real_setini(section, key, value, file);
}

/* ---- the folders with many files ---------------------------------------------- */

typedef HANDLE (WINAPI *findfirst_fn)(LPCWSTR, FINDEX_INFO_LEVELS, LPVOID, FINDEX_SEARCH_OPS, LPVOID, DWORD);
typedef BOOL   (WINAPI *findnext_fn)(HANDLE, LPWIN32_FIND_DATAW);
typedef BOOL   (WINAPI *findclose_fn)(HANDLE);
static findfirst_fn real_findfirst;
static findnext_fn  real_findnext;
static findclose_fn real_findclose;

enum { FOLDER_NOT_YET, FOLDER_READING, FOLDER_READ, FOLDER_WINES };
typedef struct {
    volatile LONG state;            /* FOLDER_* */
    WCHAR path[MAX_PATH];           /* with the \* at its end */
    uint64_t before, after, began;  /* st_folder_good */
    WIN32_FIND_DATAW *files;        /* kept until SAI ends: some 1.5 MB with 2200 files */
    DWORD n;
} FOLDER;
static FOLDER folders[ST_FOLDERS_N];

/* a listing SAI has open: its handle is the address of one of these */
typedef struct { const FOLDER *folder; volatile LONG used; DWORD next; } LOOK;
static LOOK looks[16];

static LOOK *look_of(HANDLE h)
{
    return (LOOK *)h >= looks && (LOOK *)h < looks + sizeof(looks) / sizeof(looks[0]) ? (LOOK *)h : NULL;
}

static uint64_t time64(const FILETIME *t) { return (uint64_t)t->dwHighDateTime << 32 | t->dwLowDateTime; }

/* when the folder of "...\*" last changed; 0: it cannot be told */
static uint64_t changed(const WCHAR *path)
{
    WCHAR dir[MAX_PATH];
    WIN32_FILE_ATTRIBUTE_DATA a;
    int n = lstrlenW(path);
    if (n < 3 || n >= MAX_PATH) return 0;
    lstrcpynW(dir, path, n - 1);                    /* without the \* */
    if (!GetFileAttributesExW(dir, GetFileExInfoStandard, &a) || !(a.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY)) return 0;
    return time64(&a.ftLastWriteTime);
}

/* Wine's own listing, asked for as SAI does. 0: not all of it */
static int list_folder(FOLDER *f)
{
    FILETIME now;
    DWORD room = 0;
    GetSystemTimeAsFileTime(&now);
    f->began = time64(&now);
    if (!(f->before = changed(f->path))) return 0;
    WIN32_FIND_DATAW one;
    HANDLE h = real_findfirst(f->path, FindExInfoBasic, &one, FindExSearchNameMatch, NULL, 0);
    if (h == INVALID_HANDLE_VALUE) return 0;
    int all = 1;
    do {
        if (f->n == room) {
            DWORD more = room ? room * 2 : 256;
            void *p = f->files ? HeapReAlloc(GetProcessHeap(), 0, f->files, more * sizeof(one))
                               : HeapAlloc(GetProcessHeap(), 0, more * sizeof(one));
            if (!p) { all = 0; break; }
            f->files = (WIN32_FIND_DATAW *)p;
            room = more;
        }
        f->files[f->n++] = one;
    } while (real_findnext(h, &one));
    if (all && GetLastError() != ERROR_NO_MORE_FILES) all = 0;
    real_findclose(h);
    f->after = changed(f->path);
    return all;
}

static DWORD WINAPI list_ahead(void *unused)
{
    (void)unused;
    for (int i = 0; i < ST_FOLDERS_N; i++) {
        FOLDER *f = &folders[i];
        if (InterlockedCompareExchange(&f->state, FOLDER_READING, FOLDER_NOT_YET) != FOLDER_NOT_YET) continue;
        InterlockedExchange(&f->state, list_folder(f) ? FOLDER_READ : FOLDER_WINES);
    }
    *field(ST_AT_FOLDERS_MS) = ms_in();
    return 0;
}

/* where SAI keeps its settings; if it looks elsewhere, nothing is answered from here */
static int name_folders(void)
{
    WCHAR home[MAX_PATH];
    DWORD n = GetEnvironmentVariableW(L"USERPROFILE", home, MAX_PATH);
    if (n == 0 || n > 120) return 0;
    for (int i = 0; i < ST_FOLDERS_N; i++) {
        lstrcpyW(folders[i].path, home);
        lstrcatW(folders[i].path, L"\\Documents\\SYSTEMAX Software Development\\SAIv2\\settings\\");
        WCHAR *end = folders[i].path + lstrlenW(folders[i].path);
        for (const char *c = st_folder[i]; *c; c++) *end++ = (WCHAR)*c;
        lstrcpyW(end, L"\\*");
    }
    return 1;
}

/* the listing, if it is there and still true */
static const FOLDER *listed(int i, LPCWSTR path)
{
    FOLDER *f = &folders[i];
    if (!st_same((const uint16_t *)f->path, (const uint16_t *)path)) return NULL;
    /* not begun: SAI is as fast. Begun: it is ahead of what SAI would begin now */
    if (InterlockedCompareExchange(&f->state, FOLDER_WINES, FOLDER_NOT_YET) == FOLDER_NOT_YET) return NULL;
    for (int patience = 0; f->state == FOLDER_READING && patience < 1000; patience++) Sleep(2);
    return f->state == FOLDER_READ && f->n && st_folder_good(f->before, f->after, changed(path), f->began) ? f : NULL;
}

/* checks only: is it what Wine says now? */
static int as_wine(const FOLDER *f)
{
    WIN32_FIND_DATAW w;
    HANDLE h = real_findfirst(f->path, FindExInfoBasic, &w, FindExSearchNameMatch, NULL, 0);
    if (h == INVALID_HANDLE_VALUE) return 0;
    DWORD i = 0;
    int same = 1;
    do {
        const WIN32_FIND_DATAW *o = &f->files[i];
        same = i < f->n && w.dwFileAttributes == o->dwFileAttributes && time64(&w.ftLastWriteTime) == time64(&o->ftLastWriteTime)
            && time64(&w.ftCreationTime) == time64(&o->ftCreationTime) && w.nFileSizeLow == o->nFileSizeLow
            && w.nFileSizeHigh == o->nFileSizeHigh && lstrcmpW(w.cFileName, o->cFileName) == 0
            && lstrcmpW(w.cAlternateFileName, o->cAlternateFileName) == 0;
        i++;
    } while (same && real_findnext(h, &w));
    real_findclose(h);
    return same && i == f->n;
}

static HANDLE WINAPI my_FindFirstFileExW(LPCWSTR path, FINDEX_INFO_LEVELS level, LPVOID out, FINDEX_SEARCH_OPS op,
                                         LPVOID filter, DWORD flags)
{
    int i = ready || !out || level != FindExInfoBasic || op != FindExSearchNameMatch || filter || flags
        ? -1 : st_folder_of((const uint16_t *)path);
    if (i < 0) return real_findfirst(path, level, out, op, filter, flags);
    const FOLDER *f = listed(i, path);
    if (f && check && !as_wine(f)) { count(ST_AT_WRONG); f = NULL; }
    for (unsigned k = 0; f && k < sizeof(looks) / sizeof(looks[0]); k++) {
        if (InterlockedCompareExchange(&looks[k].used, 1, 0)) continue;
        looks[k].folder = f;
        looks[k].next = 1;
        *(WIN32_FIND_DATAW *)out = f->files[0];
        count(ST_AT_FOLDERS_HERE);
        return (HANDLE)&looks[k];
    }
    count(ST_AT_FOLDERS_WINE);
    return real_findfirst(path, level, out, op, filter, flags);
}

static BOOL WINAPI my_FindNextFileW(HANDLE h, LPWIN32_FIND_DATAW out)
{
    LOOK *k = look_of(h);
    if (!k) return real_findnext(h, out);
    if (!k->used || k->next >= k->folder->n) {
        SetLastError(k->used ? ERROR_NO_MORE_FILES : ERROR_INVALID_HANDLE);
        return FALSE;
    }
    *out = k->folder->files[k->next++];
    return TRUE;
}

static BOOL WINAPI my_FindClose(HANDLE h)
{
    LOOK *k = look_of(h);
    if (!k) return real_findclose(h);
    if (InterlockedExchange(&k->used, 0)) return TRUE;
    SetLastError(ERROR_INVALID_HANDLE);
    return FALSE;
}

/* ---- SAI's note about its windows --------------------------------------------- */

static SRWLOCK mem_lock = SRWLOCK_INIT;
static ST_MEM mem;

static int is_wininfo(LPCWSTR name) { return !IS_INTRESOURCE(name) && st_is_wininfo((const uint16_t *)name); }

static HANDLE WINAPI my_GetPropW(HWND w, LPCWSTR name)
{
    if (!is_wininfo(name)) return real_getprop(w, name);
    void *value = NULL;
    AcquireSRWLockShared(&mem_lock);
    int known = st_mem_get(&mem, w, &value);
    uint32_t gen = mem.gen;
    ReleaseSRWLockShared(&mem_lock);
    if (known && IsWindow(w)) {
        if (check && real_getprop(w, name) != (HANDLE)value) {
            count(ST_AT_WRONG);
            return real_getprop(w, name);
        }
        count(ST_AT_WINDOWS_HERE);
        return (HANDLE)value;
    }
    if (known) {                                    /* the window is gone */
        AcquireSRWLockExclusive(&mem_lock);
        st_mem_put(&mem, w, NULL);
        gen = ++mem.gen;
        ReleaseSRWLockExclusive(&mem_lock);
    }
    HANDLE r = real_getprop(w, name);
    count(ST_AT_WINDOWS_WINE);
    if (r) {
        AcquireSRWLockExclusive(&mem_lock);
        if (mem.gen == gen) st_mem_put(&mem, w, (void *)r);     /* no SetPropW in between */
        ReleaseSRWLockExclusive(&mem_lock);
    }
    return r;
}

static BOOL WINAPI my_SetPropW(HWND w, LPCWSTR name, HANDLE value)
{
    BOOL ok = real_setprop(w, name, value);
    if (is_wininfo(name)) {
        if (!ui_thread) ui_thread = GetCurrentThreadId();
        AcquireSRWLockExclusive(&mem_lock);
        st_mem_put(&mem, w, ok ? (void *)value : NULL);         /* failed: ask Wine */
        mem.gen++;
        ReleaseSRWLockExclusive(&mem_lock);
    }
    return ok;
}

/* ---- ready -------------------------------------------------------------------- */

static ST_IDLE idle;                 /* SAI's window thread only */

static int64_t us_in(void)
{
    LARGE_INTEGER t;
    QueryPerformanceCounter(&t);
    return (t.QuadPart - clock_in.QuadPart) * 1000000 / clock_hz.QuadPart;
}

/* SAI waits for the person. THE TRAP: without a licence it does so before it has
 * read or built anything, for its notice; all of this DLL's work comes after that.
 * SAI loads the tablet driver, wintab32.dll, when its panels are done, so that
 * tells the two apart. */
static void waited(int64_t from)
{
    if (!st_idle(&idle, from, us_in())) return;
    memset(&idle, 0, sizeof(idle));                 /* the next look after as long a wait again */
    int up = GetModuleHandleW(L"wintab32.dll") != NULL;
    if (!up && *field(ST_AT_READY)) return;
    *field(up ? ST_AT_READY_MS : ST_AT_ASKED_MS) = ms_in();
    InterlockedExchange(field(ST_AT_READY), up ? ST_UP : ST_ASKS);
    if (!up) return;
    InterlockedExchange(&over, 1);
    InterlockedExchange(&ready, 1);
}

static BOOL WINAPI my_GetMessageW(LPMSG m, HWND w, UINT lo, UINT hi)
{
    if (ready || GetCurrentThreadId() != ui_thread) return real_getmsg(m, w, lo, hi);
    int64_t from = us_in();
    BOOL r = real_getmsg(m, w, lo, hi);
    waited(from);
    return r;
}

static BOOL WINAPI my_WaitMessage(void)
{
    if (ready || GetCurrentThreadId() != ui_thread) return real_waitmsg();
    int64_t from = us_in();
    BOOL r = real_waitmsg();
    waited(from);
    return r;
}

/* ---- getting in ----------------------------------------------------------------- */

/* Point SAI's import of `dll`!`fn` at `mine`; what it pointed at goes to *real.
 * Found by name in the import table, so only SAI's own calls change (the same
 * as patch_import_from in wintab32.c, which later puts its own in front). */
static int patch(BYTE *base, const char *dll, const char *fn, void *mine, void **real)
{
    const IMAGE_DOS_HEADER *dos = (const IMAGE_DOS_HEADER *)base;
    if (!base || dos->e_magic != IMAGE_DOS_SIGNATURE) return 0;
    const IMAGE_NT_HEADERS *nt = (const IMAGE_NT_HEADERS *)(base + dos->e_lfanew);
    if (nt->Signature != IMAGE_NT_SIGNATURE) return 0;
    const IMAGE_DATA_DIRECTORY *dir = &nt->OptionalHeader.DataDirectory[IMAGE_DIRECTORY_ENTRY_IMPORT];
    if (!dir->VirtualAddress || !dir->Size) return 0;
    const IMAGE_IMPORT_DESCRIPTOR *imp = (const IMAGE_IMPORT_DESCRIPTOR *)(base + dir->VirtualAddress);
    for (; imp->Name; imp++) {
        if (lstrcmpiA((const char *)(base + imp->Name), dll) != 0 || !imp->OriginalFirstThunk) continue;
        const IMAGE_THUNK_DATA *from = (const IMAGE_THUNK_DATA *)(base + imp->OriginalFirstThunk);
        IMAGE_THUNK_DATA *to = (IMAGE_THUNK_DATA *)(base + imp->FirstThunk);
        for (; from->u1.AddressOfData; from++, to++) {
            if (IMAGE_SNAP_BY_ORDINAL(from->u1.Ordinal)) continue;
            const IMAGE_IMPORT_BY_NAME *name = (const IMAGE_IMPORT_BY_NAME *)(base + from->u1.AddressOfData);
            if (strcmp((const char *)name->Name, fn) != 0) continue;
            void **slot = (void **)&to->u1.Function;
            DWORD old;
            if (!VirtualProtect(slot, sizeof(*slot), PAGE_READWRITE, &old)) return 0;
            *real = *slot;
            InterlockedExchangePointer(slot, mine);
            VirtualProtect(slot, sizeof(*slot), old, &old);
            return 1;
        }
    }
    return 0;
}

static int host_is_sai(void)
{
    WCHAR exe[MAX_PATH];
    DWORD n = GetModuleFileNameW(NULL, exe, MAX_PATH);
    if (n == 0 || n >= MAX_PATH) return 0;
    while (n && exe[n - 1] != L'\\') n--;
    return lstrcmpiW(exe + n, L"sai2.exe") == 0;
}

/* the app's page, if it made one for this start */
static int open_page(void)
{
    HANDLE f = CreateFileW(L"C:\\saipen_start.bin", GENERIC_READ | GENERIC_WRITE,
                           FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, NULL, OPEN_EXISTING, 0, NULL);
    if (f == INVALID_HANDLE_VALUE) return 0;
    if (GetFileSize(f, NULL) == ST_BYTES) {
        HANDLE m = CreateFileMappingW(f, NULL, PAGE_READWRITE, 0, ST_BYTES, NULL);
        if (m) {
            page = (unsigned char *)MapViewOfFile(m, FILE_MAP_READ | FILE_MAP_WRITE, 0, 0, ST_BYTES);
            CloseHandle(m);
        }
    }
    CloseHandle(f);
    /* a page some SAI has used already is not for this one */
    if (page && ((uint32_t)*field(ST_AT_MAGIC) != ST_MAGIC || *field(ST_AT_STATE))) {
        UnmapViewOfFile(page);
        page = NULL;
    }
    return page != NULL;
}

/* winhandler.exe's hook: only there to bring this DLL into SAI */
__declspec(dllexport) LRESULT CALLBACK SaiStartHook(int code, WPARAM wp, LPARAM lp)
{
    return CallNextHookEx(NULL, code, wp, lp);
}

BOOL WINAPI DllMain(HINSTANCE self, DWORD reason, LPVOID reserved)
{
    (void)reserved;
    if (reason != DLL_PROCESS_ATTACH) return TRUE;
    DisableThreadLibraryCalls(self);
    if (!host_is_sai()) return TRUE;                /* winhandler, Wine's desktop */
    QueryPerformanceFrequency(&clock_hz);
    QueryPerformanceCounter(&clock_in);
    check = getenv("SAIPEN_START_CHECK") != NULL;
    /* never unloaded: SAI's calls go through it from now on */
    HMODULE stays;
    if (GetModuleHandleExW(GET_MODULE_HANDLE_EX_FLAG_PIN | GET_MODULE_HANDLE_EX_FLAG_FROM_ADDRESS, (LPCWSTR)self, &stays)
        && open_page()) {
        BYTE *sai = (BYTE *)GetModuleHandleW(NULL);
        LONG want = *field(ST_AT_WANT), state = ST_IN | (check ? ST_CHECKS : 0);
        /* SetPropW first: it names SAI's window thread, and a note SAI changes must not be missed */
        int notes = patch(sai, "user32.dll", "SetPropW", (void *)my_SetPropW, (void **)&real_setprop);
        if ((want & ST_WINDOWS) && notes
            && patch(sai, "user32.dll", "GetPropW", (void *)my_GetPropW, (void **)&real_getprop)) state |= ST_WINDOWS;
        if ((want & ST_FILES)
            && patch(sai, "kernel32.dll", "WritePrivateProfileStringW", (void *)my_WritePrivateProfileStringW,
                     (void **)&real_setini)
            && patch(sai, "kernel32.dll", "GetPrivateProfileStringW", (void *)my_GetPrivateProfileStringW,
                     (void **)&real_getini)) state |= ST_FILES;
        if ((want & ST_WAITS) && notes
            && patch(sai, "user32.dll", "WaitMessage", (void *)my_WaitMessage, (void **)&real_waitmsg)
            && patch(sai, "user32.dll", "GetMessageW", (void *)my_GetMessageW, (void **)&real_getmsg)) state |= ST_WAITS;
        /* FindFirstFileExW last: a listing of ours must find the other two in place */
        if ((want & ST_FOLDERS) && name_folders()
            && patch(sai, "kernel32.dll", "FindNextFileW", (void *)my_FindNextFileW, (void **)&real_findnext)
            && patch(sai, "kernel32.dll", "FindClose", (void *)my_FindClose, (void **)&real_findclose)
            && patch(sai, "kernel32.dll", "FindFirstFileExW", (void *)my_FindFirstFileExW, (void **)&real_findfirst)) {
            HANDLE t = CreateThread(NULL, 0, list_ahead, NULL, 0, NULL);    /* none: Wine answers */
            if (t) CloseHandle(t);
            state |= ST_FOLDERS;
        }
        InterlockedExchange(field(ST_AT_STATE), state);
    }
    HANDLE in = OpenEventW(EVENT_MODIFY_STATE, FALSE, L"saipen_start_in");
    if (in) {                                       /* winhandler: the hook has done its work */
        SetEvent(in);
        CloseHandle(in);
    }
    return TRUE;
}

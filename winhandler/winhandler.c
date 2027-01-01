/*
 * winhandler.exe for SAI Pen for Android: our own, written from the
 * protocol on the app's side (Winlator's WinHandler.java, LGPL-2.1). Winlator
 * ships a winhandler.exe of its own whose source is not published; this one
 * replaces it, so every program in the APK has its source.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 *
 * How Winlator uses it. Every session starts as
 *     wine explorer /desktop=... C:\windows\winhandler.exe /dir <folder> "<program>" [arguments]
 * and Wine's browser setting runs
 *     C:\windows\winhandler.exe /url <address>
 * for a link a Windows program opens.
 *
 * With /dir it starts the program in that folder, tells the app it is
 * there (INIT) and then serves the app's requests until the session ends:
 * SAI Pen ends the session itself once sai2.exe has closed. With /url it
 * hands the address to the app (OPEN_URL), which opens it on Android, and
 * exits.
 *
 * The wire: UDP on 127.0.0.1. We listen on CLIENT_PORT 7946, the app on
 * SERVER_PORT 7947. All numbers little-endian. Byte 0 is the request code
 * (RequestCodes.java). The app sends every request as one 256-byte datagram
 * (WinHandler.sendData), whatever its length.
 *
 *   app -> us
 *     EXEC 2                 int n, n bytes file (UTF-8), int m, m bytes arguments
 *     KILL_PROCESS 3         int n, n bytes process name, int pid (0: by name)
 *     LIST_PROCESSES 4       int 0                 -> one GET_PROCESS per process
 *     SET_PROCESS_AFFINITY 6 int len, int pid, int mask, byte n, n bytes name (pid 0: by name)
 *     MOUSE_EVENT 7          int 10, int flags (MOUSEEVENTF_*), short dx, short dy,
 *                            short wheel, byte 1: answer with CURSOR_POS_FEEDBACK
 *     KEYBOARD_EVENT 11      byte virtual key, int flags (KEYEVENTF_*)
 *     BRING_TO_FRONT 12      int n, n bytes window class (= the program's file name), long HWND
 *     SET_CLIPBOARD_DATA 14  int n, n bytes text (UTF-8)
 *     SHOW_DESKTOP 18        int 0
 *     SHOW_WINDOW 20         long HWND, int nCmdShow
 *     GET_EXECUTABLE_PATH 21 int pid               -> GET_EXECUTABLE_PATH back
 *     CLOSE_SAI 100          nothing more: SAI Pen's own, closes SAI the way
 *                            its red cross does (close_sai below)
 *     TYPE_TEXT 104          int n, n UTF-16LE units: typed as Unicode
 *     GATHER_SAI 106         -: each of SAI's windows back on the screen
 *                            characters (type_text below); 0x08 is a
 *                            Backspace key press
 *     SAI_LAYOUT 105         int shown width, int shown height, int strip x,
 *                            int strip width, int mode: SAI Pen's own, a
 *                            second screen (sai_layout below)
 *     WHERE_SAI 107          -: SAI does not answer, or is about to be ended:
 *                            whose code it is in, into C:\saipen_stuck.txt
 *                            (where_sai below)
 *     SAI_STATE 108          -                     -> SAI_STATE back
 *     CANVAS_AT 110          int number, int x, int y -> CANVAS_AT back
 *
 *   us -> app
 *     INIT 1                 nothing more; until it comes the app sends nothing
 *     GET_PROCESS 5          int 0, short count, short index, int pid, long memory,
 *                            int affinity mask, byte WoW64, 32 bytes name (ANSI)
 *     CURSOR_POS_FEEDBACK 13 short x, short y
 *     OPEN_URL 15            int n, then a second datagram of n bytes (UTF-8)
 *     GET_EXECUTABLE_PATH 21 int n, then a second datagram of n bytes (UTF-16LE), none if n = 0
 *     SAI_STATE 108          byte: SAI has no window 0, takes input 1, waits for an answer 2
 *     SAI_LOST 109           byte: 0 nobody has the focus, 1 somebody else; 40 bytes program
 *                            (0-terminated): SAI is not the active window (wh_lost_step)
 *     CANVAS_AT 110          int number, byte: 1 the point is on a canvas of SAI's
 *
 * Left out, as SAI Pen does not use them: the gamepad and MIDI requests
 * (Wine's own drivers talk to the app for those) and PRE_EXEC (sent by
 * Winlator's winpreexec, which SAI Pen does not ship).
 */
/* process names go to the app as ANSI (GET_PROCESS): the plain Toolhelp
 * structs, whatever -municode (for wWinMain) asks for */
#undef UNICODE
#undef _UNICODE
#define WIN32_LEAN_AND_MEAN
#define PSAPI_VERSION 2
#include <winsock2.h>
#include <windows.h>
#include <shellapi.h>
#include <tlhelp32.h>
#include <psapi.h>
#include <stdint.h>
#include <string.h>
#include <wchar.h>

#include "protocol.h"
#include <stdio.h>

#define WH_WIDE_(s) L##s
#define WH_WIDE(s) WH_WIDE_(s)

static SOCKET sock = INVALID_SOCKET;
static struct sockaddr_in app_addr;

static void send_to_app(const void *data, int len)
{
    sendto(sock, (const char *)data, len, 0, (struct sockaddr *)&app_addr, sizeof(app_addr));
}

/* ---- text ------------------------------------------------------------- */

/* UTF-8 bytes (not 0-terminated) to a new wide string; free() it */
static wchar_t *utf8_to_wide(const char *s, int n)
{
    int w = MultiByteToWideChar(CP_UTF8, 0, s, n, NULL, 0);
    wchar_t *out = calloc((size_t)w + 1, sizeof(wchar_t));
    if (out && w > 0) MultiByteToWideChar(CP_UTF8, 0, s, n, out, w);
    return out;
}

/* ---- processes -------------------------------------------------------- */

/* the file name of a process by its pid, "" if it cannot be read */
static void process_file_name(DWORD pid, char *out, size_t size)
{
    out[0] = 0;
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return;
    PROCESSENTRY32 pe = { .dwSize = sizeof(pe) };
    for (BOOL ok = Process32First(snap, &pe); ok; ok = Process32Next(snap, &pe)) {
        if (pe.th32ProcessID == pid) {
            lstrcpynA(out, pe.szExeFile, (int)size);
            break;
        }
    }
    CloseHandle(snap);
}

/* call fn for every process whose file name is name (any letter case) */
static void for_each_named(const char *name, void (*fn)(DWORD pid, void *ctx), void *ctx)
{
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return;
    PROCESSENTRY32 pe = { .dwSize = sizeof(pe) };
    for (BOOL ok = Process32First(snap, &pe); ok; ok = Process32Next(snap, &pe)) {
        if (lstrcmpiA(pe.szExeFile, name) == 0) fn(pe.th32ProcessID, ctx);
    }
    CloseHandle(snap);
}

static void kill_pid(DWORD pid, void *ctx)
{
    (void)ctx;
    if (pid == GetCurrentProcessId()) return;
    HANDLE h = OpenProcess(PROCESS_TERMINATE, FALSE, pid);
    if (h) {
        TerminateProcess(h, 1);
        CloseHandle(h);
    }
}

static void set_affinity_pid(DWORD pid, void *ctx)
{
    DWORD_PTR mask = (DWORD_PTR)*(uint32_t *)ctx;
    HANDLE h = OpenProcess(PROCESS_SET_INFORMATION | PROCESS_QUERY_INFORMATION, FALSE, pid);
    if (h) {
        SetProcessAffinityMask(h, mask);
        CloseHandle(h);
    }
}

static void list_processes(void)
{
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
    if (snap == INVALID_HANDLE_VALUE) return;
    PROCESSENTRY32 pe = { .dwSize = sizeof(pe) };
    int count = 0;
    for (BOOL ok = Process32First(snap, &pe); ok; ok = Process32Next(snap, &pe)) count++;

    int index = 0;
    for (BOOL ok = Process32First(snap, &pe); ok && index < count; ok = Process32Next(snap, &pe)) {
        struct wh_process p;
        memset(&p, 0, sizeof(p));
        p.pid = pe.th32ProcessID;
        HANDLE h = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION | PROCESS_VM_READ, FALSE, pe.th32ProcessID);
        if (h) {
            PROCESS_MEMORY_COUNTERS mc = { .cb = sizeof(mc) };
            if (GetProcessMemoryInfo(h, &mc, sizeof(mc))) p.memory = mc.WorkingSetSize;
            DWORD_PTR mask = 0, system = 0;
            if (GetProcessAffinityMask(h, &mask, &system)) p.affinity = (uint32_t)mask;
            BOOL wow64 = FALSE;
            if (IsWow64Process(h, &wow64)) p.wow64 = wow64 ? 1 : 0;
            CloseHandle(h);
        }
        lstrcpynA(p.name, pe.szExeFile, sizeof(p.name));
        unsigned char out[WH_PROCESS_SIZE];
        wh_pack_process(out, (uint16_t)count, (uint16_t)index, &p);
        send_to_app(out, sizeof(out));
        index++;
        /* the app takes them one by one on a 64-byte buffer: do not flood it */
        Sleep(1);
    }
    CloseHandle(snap);
}

static void send_executable_path(DWORD pid)
{
    wchar_t path[MAX_PATH * 2];
    DWORD len = 0;
    HANDLE h = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid);
    if (h) {
        len = sizeof(path) / sizeof(path[0]);
        if (!QueryFullProcessImageNameW(h, 0, path, &len)) len = 0;
        CloseHandle(h);
    }
    unsigned char head[5];
    wh_pack_header(head, WH_GET_EXECUTABLE_PATH, (int32_t)(len * sizeof(wchar_t)));
    send_to_app(head, sizeof(head));
    if (len > 0) send_to_app(path, (int)(len * sizeof(wchar_t)));
}

/* ---- windows ---------------------------------------------------------- */

struct find_window {
    const char *class_name;
    HWND found;
};

static BOOL CALLBACK find_by_class(HWND w, LPARAM lp)
{
    struct find_window *f = (struct find_window *)lp;
    if (!IsWindowVisible(w) || GetWindow(w, GW_OWNER) != NULL) return TRUE;
    char cls[256];
    if (GetClassNameA(w, cls, sizeof(cls)) && lstrcmpiA(cls, f->class_name) == 0) {
        f->found = w;
        return FALSE;
    }
    /* the class Winlator names is the X window's, which Wine makes the
     * program's file name: match the window's process too */
    DWORD pid = 0;
    char exe[MAX_PATH];
    GetWindowThreadProcessId(w, &pid);
    process_file_name(pid, exe, sizeof(exe));
    if (exe[0] && lstrcmpiA(exe, f->class_name) == 0) {
        f->found = w;
        return FALSE;
    }
    return TRUE;
}

static void bring_to_front(const char *class_name, HWND w)
{
    if (!w || !IsWindow(w)) {
        struct find_window f = { class_name, NULL };
        EnumWindows(find_by_class, (LPARAM)&f);
        w = f.found;
    }
    if (!w) return;
    if (IsIconic(w)) ShowWindow(w, SW_RESTORE);
    SwitchToThisWindow(w, TRUE);
    SetWindowPos(w, HWND_TOP, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE | SWP_SHOWWINDOW);
}

static BOOL CALLBACK minimize_one(HWND w, LPARAM lp)
{
    (void)lp;
    if (IsWindowVisible(w) && GetWindow(w, GW_OWNER) == NULL && !(GetWindowLongW(w, GWL_EXSTYLE) & WS_EX_TOOLWINDOW))
        ShowWindow(w, SW_MINIMIZE);
    return TRUE;
}

/* ---- clipboard -------------------------------------------------------- */

static void set_clipboard(const char *text, int n)
{
    wchar_t *w = utf8_to_wide(text, n);
    if (!w) return;
    size_t bytes = (wcslen(w) + 1) * sizeof(wchar_t);
    HGLOBAL mem = GlobalAlloc(GMEM_MOVEABLE, bytes);
    if (mem) {
        void *p = GlobalLock(mem);
        memcpy(p, w, bytes);
        GlobalUnlock(mem);
        if (OpenClipboard(NULL)) {
            EmptyClipboard();
            if (!SetClipboardData(CF_UNICODETEXT, mem)) GlobalFree(mem);
            CloseClipboard();
        }
        else GlobalFree(mem);
    }
    free(w);
}

/* ---- starting programs ------------------------------------------------ */

/* the started program's process, or NULL (a document, or it did not start) */
static HANDLE run(const wchar_t *file, const wchar_t *args, const wchar_t *dir)
{
    SHELLEXECUTEINFOW info = { .cbSize = sizeof(info) };
    info.fMask = SEE_MASK_NOASYNC | SEE_MASK_FLAG_NO_UI | SEE_MASK_NOCLOSEPROCESS;
    info.lpVerb = L"open";
    info.lpFile = file;
    info.lpParameters = (args && args[0]) ? args : NULL;
    info.lpDirectory = (dir && dir[0]) ? dir : NULL;
    info.nShow = SW_SHOWNORMAL;
    if (!ShellExecuteExW(&info)) return NULL;
    return info.hProcess;
}

/* SAI's start, made shorter: saistart.dll (saistart/saistart.c says what it does)
 * has to be inside SAI when SAI makes its first window. A Windows hook does that
 * the documented way: Wine loads the hook's DLL into a program at that moment. It
 * is set just before SAI starts and taken away as soon as the DLL is in. Without
 * the DLL, which the app then left out, SAI starts as always. */
#define START_DLL L"C:\\windows\\system32\\saistart.dll"
#define START_HOOK_MS 60000          /* SAI did not start: no hook for longer than this */
static HHOOK start_hook;
static HANDLE start_in;

static void start_help_on(void)
{
    HMODULE dll = LoadLibraryW(START_DLL);
    HOOKPROC proc = dll ? (HOOKPROC)(void *)GetProcAddress(dll, "SaiStartHook") : NULL;
    if (!proc) return;
    start_in = CreateEventW(NULL, TRUE, FALSE, L"saipen_start_in");
    if (start_in) start_hook = SetWindowsHookExW(WH_CBT, proc, dll, 0);
}

static DWORD WINAPI start_help_off(LPVOID unused)
{
    (void)unused;
    WaitForSingleObject(start_in, START_HOOK_MS);
    UnhookWindowsHookEx(start_hook);
    return 0;
}

/* Waits for the started program (SAI) to end and tells the app how: its
 * exit code is 0 when SAI closed itself, an exception code when it crashed
 * (PROGRAM_EXIT, protocol.h). The app decides on it once sai2.exe is gone. */
static DWORD WINAPI watch_program(LPVOID process)
{
    HANDLE h = (HANDLE)process;
    WaitForSingleObject(h, INFINITE);
    DWORD code = 0;
    if (!GetExitCodeProcess(h, &code)) code = 0;
    CloseHandle(h);
    unsigned char out[WH_PROGRAM_EXIT_SIZE];
    wh_program_exit(out, (uint32_t)code);
    send_to_app(out, sizeof(out));
    return 0;
}

/* ---- requests --------------------------------------------------------- */

static void close_sai(void);
static void send_sai_state(void);
static void send_canvas_at(int32_t id, int32_t x, int32_t y);
static void restore_sai(void);
static void bring_back_sai(void);
static void gather_sai(void);
static void type_text(const uint16_t *text, int n);
static void sai_layout(const struct wh_layout *l);
static DWORD WINAPI where_sai(LPVOID unused);
static int main_zoomed(HWND w);
static void fit_main(HWND w);

static void handle(const unsigned char *d, int n)
{
    struct wh_reader r = { d, n, 1 };
    switch (d[0]) {
    case WH_EXEC: {
        int fn = 0, an = 0;
        const char *file = wh_read_bytes(&r, &fn);
        const char *args = wh_read_bytes(&r, &an);
        if (!file || fn == 0) break;
        wchar_t *wf = utf8_to_wide(file, fn);
        wchar_t *wa = args ? utf8_to_wide(args, an) : NULL;
        if (wf) {
            HANDLE h = run(wf, wa, NULL);
            if (h) CloseHandle(h);
        }
        free(wf);
        free(wa);
        break;
    }
    case WH_KILL_PROCESS: {
        int nn = 0;
        const char *name = wh_read_bytes(&r, &nn);
        int32_t pid = wh_read_i32(&r);
        if (pid > 0) kill_pid((DWORD)pid, NULL);
        else if (name && nn > 0) {
            char s[256];
            wh_copy_string(s, sizeof(s), name, nn);
            for_each_named(s, kill_pid, NULL);
        }
        break;
    }
    case WH_LIST_PROCESSES:
        list_processes();
        break;
    case WH_SET_PROCESS_AFFINITY: {
        wh_read_i32(&r);                       /* length of what follows */
        int32_t pid = wh_read_i32(&r);
        uint32_t mask = (uint32_t)wh_read_i32(&r);
        int nn = wh_read_u8(&r);
        if (mask == 0) break;
        if (pid > 0) set_affinity_pid((DWORD)pid, &mask);
        else if (nn > 0 && r.pos + nn <= r.len) {
            char s[256];
            wh_copy_string(s, sizeof(s), (const char *)d + r.pos, nn);
            for_each_named(s, set_affinity_pid, &mask);
        }
        break;
    }
    case WH_MOUSE_EVENT: {
        struct wh_mouse m;
        if (!wh_read_mouse(&r, &m)) break;
        DWORD data = 0;
        if (m.flags & MOUSEEVENTF_WHEEL) data = (DWORD)(int32_t)m.wheel;
        mouse_event(m.flags, m.dx, m.dy, data, 0);
        if (m.feedback) {
            POINT p;
            if (GetCursorPos(&p)) {
                unsigned char out[5];
                wh_pack_cursor(out, (int16_t)p.x, (int16_t)p.y);
                send_to_app(out, sizeof(out));
            }
        }
        break;
    }
    case WH_KEYBOARD_EVENT: {
        int vkey = wh_read_u8(&r);
        int32_t flags = wh_read_i32(&r);
        if (vkey <= 0) break;
        keybd_event((BYTE)vkey, (BYTE)MapVirtualKeyA((UINT)vkey, MAPVK_VK_TO_VSC), (DWORD)flags, 0);
        break;
    }
    case WH_BRING_TO_FRONT: {
        int nn = 0;
        const char *name = wh_read_bytes(&r, &nn);
        int64_t handle = wh_read_i64(&r);
        char s[256];
        wh_copy_string(s, sizeof(s), name ? name : "", name ? nn : 0);
        bring_to_front(s, (HWND)(intptr_t)handle);
        break;
    }
    case WH_SET_CLIPBOARD_DATA: {
        int nn = 0;
        const char *text = wh_read_bytes(&r, &nn);
        if (text) set_clipboard(text, nn);
        break;
    }
    case WH_SHOW_DESKTOP:
        EnumWindows(minimize_one, 0);
        break;
    case WH_SHOW_WINDOW: {
        int64_t handle = wh_read_i64(&r);
        int32_t cmd = wh_read_i32(&r);
        HWND w = (HWND)(intptr_t)handle;
        if (IsWindow(w)) ShowWindow(w, cmd);
        break;
    }
    case WH_GET_EXECUTABLE_PATH: {
        int32_t pid = wh_read_i32(&r);
        send_executable_path((DWORD)pid);
        break;
    }
    case WH_CLOSE_SAI:
        close_sai();
        break;
    case WH_SAI_STATE:
        send_sai_state();
        break;
    case WH_CANVAS_AT: {
        int32_t id, x, y;
        if (wh_read_canvas_at(&r, &id, &x, &y)) send_canvas_at(id, x, y);
        break;
    }
    case WH_RESTORE_SAI:
        restore_sai();
        break;
    case WH_BRING_BACK_SAI:
        bring_back_sai();
        break;
    case WH_GATHER_SAI:
        gather_sai();
        break;
    case WH_WHERE_SAI: {
        /* on a thread of its own: it takes a second, and keys and clicks go on */
        HANDLE t = CreateThread(NULL, 0, where_sai, NULL, 0, NULL);
        if (t) CloseHandle(t);
        break;
    }
    case WH_TYPE_TEXT: {
        uint16_t text[WH_TEXT_MAX];
        int n = wh_read_text(&r, text);
        if (n > 0) type_text(text, n);
        break;
    }
    case WH_SAI_LAYOUT: {
        struct wh_layout l;
        if (wh_read_layout(&r, &l)) sai_layout(&l);
        break;
    }
    default:
        break;
    }
}

/* ---- the command line ------------------------------------------------- */

/* one argument as Windows would quote it, appended to out */
static void append_quoted(wchar_t *out, size_t size, const wchar_t *arg)
{
    size_t len = wcslen(out);
    if (len && len + 1 < size) out[len++] = L' ';
    int quote = arg[0] == 0 || wcspbrk(arg, L" \t\"") != NULL;
    if (quote && len + 1 < size) out[len++] = L'"';
    for (const wchar_t *p = arg; *p && len + 2 < size; p++) {
        if (*p == L'"') out[len++] = L'\\';
        out[len++] = *p;
    }
    if (quote && len + 1 < size) out[len++] = L'"';
    out[len] = 0;
}

static int open_socket(int bind_ours)
{
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) return 0;
    sock = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (sock == INVALID_SOCKET) return 0;
    memset(&app_addr, 0, sizeof(app_addr));
    app_addr.sin_family = AF_INET;
    app_addr.sin_port = htons(WH_SERVER_PORT);
    app_addr.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    if (!bind_ours) return 1;
    BOOL reuse = TRUE;
    setsockopt(sock, SOL_SOCKET, SO_REUSEADDR, (const char *)&reuse, sizeof(reuse));
    struct sockaddr_in me;
    memset(&me, 0, sizeof(me));
    me.sin_family = AF_INET;
    me.sin_port = htons(WH_CLIENT_PORT);
    me.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    return bind(sock, (struct sockaddr *)&me, sizeof(me)) == 0;
}

static void open_url(const wchar_t *url)
{
    if (!open_socket(0)) return;
    int n = WideCharToMultiByte(CP_UTF8, 0, url, -1, NULL, 0, NULL, NULL) - 1;
    if (n <= 0) return;
    char *s = malloc((size_t)n + 1);
    if (!s) return;
    WideCharToMultiByte(CP_UTF8, 0, url, -1, s, n + 1, NULL, NULL);
    unsigned char head[5];
    wh_pack_header(head, WH_OPEN_URL, n);
    send_to_app(head, sizeof(head));
    send_to_app(s, n);
    free(s);
}

/*
 * SAI's main window, maximized at every start (wh_maximize_step, protocol.h).
 * Only ShowWindow on SAI's main window: no keys, no clicks, nothing of SAI's
 * memory or code.
 */
struct sai_main { HWND w; DWORD pid; };

static BOOL CALLBACK find_sai_main(HWND w, LPARAM p)
{
    wchar_t t[64];
    if (IsWindowVisible(w) && GetWindow(w, GW_OWNER) == NULL &&
        GetWindowTextW(w, t, 64) > 0 && wcsncmp(t, L"PaintTool SAI", 13) == 0) {
        struct sai_main *m = (struct sai_main *)p;
        m->w = w;
        GetWindowThreadProcessId(w, &m->pid);
        return FALSE;
    }
    return TRUE;
}

/*
 * SAI's question behind its own window (wh_hidden_question, protocol.h):
 * brought to the front and given the focus once. And the window log
 * (wh_sai_state_of): a line in C:\saipen_windows.txt each time the state of
 * SAI's windows changes, for Report a problem (SaiWindowLog.java). Only
 * SetWindowPos and SetForegroundWindow on SAI's question: no keys, no clicks.
 */
#define WH_TOPS_MAX 64

struct sai_tops {
    HWND main;
    DWORD pid;
    int n;
    HWND w[WH_TOPS_MAX];
    struct wh_top t[WH_TOPS_MAX];
};

/* SAI's shown top-level windows, front first (EnumWindows goes in that order) */
static BOOL CALLBACK list_sai_tops(HWND w, LPARAM p)
{
    struct sai_tops *s = (struct sai_tops *)p;
    DWORD pid = 0;
    if (s->n >= WH_TOPS_MAX) return FALSE;
    GetWindowThreadProcessId(w, &pid);
    if (pid != s->pid || !IsWindowVisible(w)) return TRUE;
    s->w[s->n] = w;
    s->t[s->n].is_main = w == s->main;
    s->t[s->n].enabled = IsWindowEnabled(w) ? 1 : 0;
    s->t[s->n].owned = GetWindow(w, GW_OWNER) != NULL;
    s->n++;
    return TRUE;
}

static void list_sai(struct sai_tops *s, HWND main, DWORD pid)
{
    s->main = main;
    s->pid = pid;
    s->n = 0;
    if (main) EnumWindows(list_sai_tops, (LPARAM)s);
}

/* a question's title (SAI's own text), one line, no quotes */
static void question_title(HWND q, char *u, int size)
{
    wchar_t t[64] = L"";
    GetWindowTextW(q, t, 64);
    if (WideCharToMultiByte(CP_UTF8, 0, t, -1, u, size, NULL, NULL) <= 0) u[0] = 0;
    for (char *c = u; *c; c++)
        if (*c == '"' || *c == '\n' || *c == '\r') *c = ' ';
}

/* a line of the window log, with the time; the file kept small */
static void log_line(const char *text)
{
    FILE *f = _wfopen(L"C:\\saipen_windows.txt", L"a");
    if (!f) return;
    if (fseek(f, 0, SEEK_END) == 0 && ftell(f) > 16384) {
        fclose(f);
        f = _wfopen(L"C:\\saipen_windows.txt", L"w");
        if (!f) return;
    }
    SYSTEMTIME st;
    GetLocalTime(&st);
    fprintf(f, "%04u-%02u-%02u %02u:%02u:%02u %s\n", st.wYear, st.wMonth, st.wDay, st.wHour, st.wMinute, st.wSecond,
            text);
    fclose(f);
}

/* the last question given the focus by the look: once each, not on every look */
static HWND question_focused;

static void bring_out_question(const struct sai_tops *s, int always)
{
    if (!s->main || IsWindowEnabled(s->main)) return;
    int i = wh_hidden_question(s->t, s->n, always);
    if (i < 0) return;
    HWND q = s->w[i];
    int behind = 0;
    for (int k = 0; k < i; k++)
        if (s->t[k].is_main) behind = 1;
    RECT r;
    int32_t to[2];
    int moved = 0;
    if (always && GetWindowRect(q, &r)) {
        int32_t rect[4] = { r.left, r.top, r.right - r.left, r.bottom - r.top };
        moved = wh_into_screen(rect, GetSystemMetrics(SM_CXSCREEN), GetSystemMetrics(SM_CYSCREEN), to);
    }
    if (moved) SetWindowPos(q, HWND_TOP, to[0], to[1], 0, 0, SWP_NOSIZE | SWP_NOACTIVATE);
    else SetWindowPos(q, HWND_TOP, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE);
    if (always || q != question_focused) {
        SetForegroundWindow(q);
        question_focused = q;
    }
    if (behind || moved) {
        char u[200], line[300];
        question_title(q, u, sizeof u);
        snprintf(line, sizeof line, "question \"%s\" %s%s", u,
                 behind ? "was behind SAI's window: brought to the front" : "was off the screen: moved onto it",
                 always ? " (Bring SAI back or Exit SAI)" : "");
        log_line(line);
    }
}

/* Bring SAI back, Exit SAI: SAI waiting on a question brings that out, with the focus */
static void show_question(HWND main, DWORD pid, int always)
{
    if (!main || IsWindowEnabled(main)) return;   /* no question open: the usual case, one call */
    struct sai_tops s;
    list_sai(&s, main, pid);
    bring_out_question(&s, always);
}

static struct wh_sai_state logged;
static int have_logged;
static struct wh_lost lost;

/* SAI is not the active window: told to the app, which makes it active
 * (SaiWake). The window log says who has the focus: a program's file name
 * and the kind of its window, never a title. */
static void tell_lost(HWND fg)
{
    char exe[MAX_PATH] = "", cls[64] = "", line[300];
    if (fg) {
        DWORD pid = 0;
        GetWindowThreadProcessId(fg, &pid);
        process_file_name(pid, exe, sizeof exe);
        GetClassNameA(fg, cls, sizeof cls);
    }
    unsigned char out[WH_LOST_SIZE];
    wh_pack_lost(out, fg != NULL, exe);
    send_to_app(out, sizeof out);
    if (fg) snprintf(line, sizeof line, "SAI is not active, %.80s (%.60s) is: SAI to be made active", exe[0] ? exe : "?", cls);
    else snprintf(line, sizeof line, "SAI is not active, nothing is: SAI to be made active");
    log_line(line);
}

/* Is our DLL (third_party/wintab) in this SAI yet? SAI loads it last, and only
 * through it can the app make SAI active. It rewrites C:\wt_status.txt about
 * once a second from then on; a file older than this SAI is an earlier one's. */
static int dll_in_sai(DWORD pid)
{
    static DWORD known;   /* it was in this one */
    WIN32_FILE_ATTRIBUTE_DATA file;
    FILETIME started, ended, kernel, user;
    if (!pid || pid == known) return pid != 0;
    if (!GetFileAttributesExA("C:\\wt_status.txt", GetFileExInfoStandard, &file)) return 0;
    HANDLE h = OpenProcess(PROCESS_QUERY_INFORMATION, FALSE, pid);
    if (!h) return 0;
    int in = GetProcessTimes(h, &started, &ended, &kernel, &user) && CompareFileTime(&file.ftLastWriteTime, &started) > 0;
    CloseHandle(h);
    if (in) known = pid;
    return in;
}

/* every look: the window log, then a question behind SAI's window to the front */
static void look_at_sai(HWND main, DWORD pid)
{
    struct sai_tops s;
    list_sai(&s, main, pid);
    HWND fg = GetForegroundWindow();
    int fgi = fg ? -1 : -2;
    for (int k = 0; k < s.n; k++)
        if (s.w[k] == fg) fgi = k;
    struct wh_sai_state st;
    int q;
    wh_sai_state_of(s.t, s.n, fgi, &st, &q);
    if (have_logged ? !wh_sai_state_same(&st, &logged) : st.found) {
        char u[200] = "", line[300];
        if (q >= 0) question_title(s.w[q], u, sizeof u);
        wh_sai_state_text(&st, u, line, sizeof line);
        log_line(line);
        logged = st;
        have_logged = 1;
    }
    bring_out_question(&s, 0);
    DWORD owner = 0;
    if (fg) GetWindowThreadProcessId(fg, &owner);
    switch (wh_lost_step(&lost, pid, &st, fg && owner == pid, dll_in_sai(pid), (int64_t)GetTickCount64())) {
    case WH_LOST_TELL:
        tell_lost(fg);
        break;
    case WH_LOST_QUESTION: {
        char u[200], line[300];
        SetForegroundWindow(s.w[q]);
        question_title(s.w[q], u, sizeof u);
        snprintf(line, sizeof line, "question \"%s\" did not have the focus: given it", u);
        log_line(line);
        break;
    }
    default:
        break;
    }
}

/*
 * Exit SAI on the on-screen keys (wh_close_step, protocol.h): the message
 * SAI's red cross sends, posted to SAI's main window. SAI then does what it
 * always does on its red cross: asks about unsaved drawings, and stays open
 * on Cancel. Never TerminateProcess. Posted, not sent: we do not wait on SAI's
 * dialog.
 */
static void close_sai(void)
{
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    HWND dialog = m.w ? GetLastActivePopup(m.w) : NULL;
    if (dialog == m.w) dialog = NULL;
    switch (wh_close_step(m.w != NULL, m.w && IsWindowEnabled(m.w), dialog != NULL)) {
    case WH_CLOSE_POST:
        PostMessageW(m.w, WM_SYSCOMMAND, SC_CLOSE, 0);
        break;
    case WH_CLOSE_SHOW_DIALOG:
        SetForegroundWindow(dialog);
        show_question(m.w, m.pid, 1);   /* behind SAI's window, or never active (GetLastActivePopup misses it) */
        break;
    default:
        /* disabled, and GetLastActivePopup knows no question: one that never
         * became active (2026-12-11), still brought out */
        show_question(m.w, m.pid, 1);
        break;
    }
}

/* CANVAS_AT (protocol.h): the window at the point, or one it is in, is a canvas
 * and the point is inside it, not on its scroll bars or its frame; and where the
 * inside of that window is. From another
 * program than SAI, as here, WindowFromPoint and GetWindowText ask Wine only: a
 * SAI that is busy does not keep the finger waiting. */
static void send_canvas_at(int32_t id, int32_t x, int32_t y)
{
    static wchar_t title[1024];
    POINT pt = { x, y };
    HWND desktop = GetDesktopWindow();
    int canvas = 0;
    int32_t view[4] = { 0, 0, 0, 0 };
    for (HWND w = WindowFromPoint(pt); w && w != desktop; w = GetAncestor(w, GA_PARENT)) {
        POINT in = pt, corner = { 0, 0 };
        RECT inside;
        if (GetWindowTextW(w, title, 1024) <= 0 || !wh_is_canvas_title(title, GetAncestor(w, GA_ROOT) == w)) continue;
        if (ScreenToClient(w, &in) && GetClientRect(w, &inside) && ClientToScreen(w, &corner)) {
            canvas = PtInRect(&inside, in);
            view[0] = corner.x;
            view[1] = corner.y;
            view[2] = inside.right;
            view[3] = inside.bottom;
        }
        break;
    }
    unsigned char out[WH_CANVAS_AT_SIZE];
    wh_pack_canvas_at(out, id, canvas, view);
    send_to_app(out, sizeof(out));
}

/* SAI_STATE (wh_sai_state_answer, protocol.h). Nothing is asked of SAI
 * itself: a frozen one is told apart by the app, from the time. */
static void send_sai_state(void)
{
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    unsigned char out[2] = { WH_SAI_STATE,
                             (unsigned char)wh_sai_state_answer(m.w != NULL, m.w && IsWindowEnabled(m.w)) };
    send_to_app(out, sizeof(out));
}

/* RESTORE_SAI (wh_restore_step, protocol.h): a minimized SAI back on screen */
static void restore_sai(void)
{
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    if (wh_restore_step(m.w != NULL, m.w && IsIconic(m.w))) ShowWindow(m.w, SW_RESTORE);
}

/* BRING_BACK_SAI (wh_bring_back_step, protocol.h): SAI's window to the whole
 * screen and in front, however it was left. Only ShowWindow and
 * SetForegroundWindow on SAI's main window, as for the maximize. */
static void bring_back_sai(void)
{
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    int what = wh_bring_back_step(m.w != NULL, m.w && IsIconic(m.w), m.w && main_zoomed(m.w));
    if (what & WH_BACK_RESTORE) ShowWindow(m.w, SW_RESTORE);
    if (what & WH_BACK_MAXIMIZE) {
        ShowWindow(m.w, SW_MAXIMIZE);
        fit_main(m.w);   /* with a second screen: the tablet's part, not the strip too */
    }
    if (what & WH_BACK_FRONT) SetForegroundWindow(m.w);
    if (m.w) show_question(m.w, m.pid, 1);   /* SAI waiting on a question: that in front, with the focus */
}

/* GATHER_SAI (wh_gather_target, protocol.h): the Windows tab over SAI, for a
 * window that went where nobody can reach it (a floating view maximized past
 * the screen, a question off it). Each of SAI's shown windows that it owns:
 * made normal if maximized, then no bigger than the screen and on it; then
 * Bring SAI back (its window to the whole screen, a question in front). Only
 * ShowWindow and SetWindowPos: no keys, no clicks. */
static void tablet_part(int32_t *sw, int32_t *sh);

static void gather_screen(int32_t *sw, int32_t *sh)
{
    *sw = GetSystemMetrics(SM_CXSCREEN);
    *sh = GetSystemMetrics(SM_CYSCREEN);
    tablet_part(sw, sh);   /* with a second screen: the tablet's part, not the strip */
}

static void gather_sai(void)
{
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    if (!m.w) return;
    struct sai_tops s;
    list_sai(&s, m.w, m.pid);
    int32_t sw, sh;
    gather_screen(&sw, &sh);
    for (int i = 0; i < s.n; i++) {
        HWND w = s.w[i];
        if (s.t[i].is_main || !s.t[i].owned) continue;
        if (IsZoomed(w)) ShowWindow(w, SW_SHOWNOACTIVATE);   /* normal again, its own size */
        RECT r;
        if (!GetWindowRect(w, &r)) continue;
        int32_t rect[4] = { r.left, r.top, r.right - r.left, r.bottom - r.top }, to[4];
        if (wh_gather_target(rect, sw, sh, to))
            SetWindowPos(w, NULL, to[0], to[1], to[2], to[3], SWP_NOZORDER | SWP_NOACTIVATE);
    }
    bring_back_sai();
}

/* TYPE_TEXT: each UTF-16 unit as a Unicode key press and release
 * (KEYEVENTF_UNICODE), the way Windows' own on-screen keyboard and IMEs
 * type: the window with the keyboard focus gets WM_CHAR with that
 * character, whatever keyboard layout Wine has. A surrogate pair goes as
 * its two units, one after the other, as Windows expects. */
static void type_text(const uint16_t *text, int n)
{
    INPUT in[2 * WH_TEXT_MAX];
    memset(in, 0, sizeof(in));
    for (int i = 0; i < n; i++) {
        for (int up = 0; up < 2; up++) {
            INPUT *k = &in[2 * i + up];
            k->type = INPUT_KEYBOARD;
            if (text[i] == WH_TEXT_BACKSPACE) {
                /* the Backspace key itself, in line with the characters
                 * around it: the keyboard's word corrected in place */
                k->ki.wVk = VK_BACK;
                k->ki.dwFlags = up ? KEYEVENTF_KEYUP : 0;
            } else {
                k->ki.wScan = text[i];
                k->ki.dwFlags = KEYEVENTF_UNICODE | (up ? KEYEVENTF_KEYUP : 0);
            }
        }
    }
    SendInput((UINT)(2 * n), in, sizeof(INPUT));
}

/*
 * SAI_LAYOUT (saipen/SecondScreen.java): the X screen is wider than the tablet,
 * and a second screen (a TV) shows the strip right of the tablet's part. We do
 * what a window manager does, nothing more: SAI's main window fills the
 * tablet's part as if maximized there, dialogs stay where the artist sees them,
 * and the floating view of the canvas in front goes into the strip once the
 * artist is back in the main window. SAI draws that view itself, as it draws
 * any view that nothing covers. Only window positions and sizes (ShowWindow,
 * SetWindowPos): no keys, no clicks, no messages to SAI, nothing of its memory
 * or code. wh_layout_target (protocol.h) decides where each window goes.
 */
/* the last SAI_LAYOUT, for the maximize at SAI's start and Bring SAI back */
static struct wh_layout last_layout;
static volatile LONG have_layout;

/* SAI's main window is maximized, or fitted to the tablet's part in its place */
static int main_zoomed(HWND w)
{
    if (IsZoomed(w)) return 1;
    if (!have_layout) return 0;
    RECT r;
    if (!GetWindowRect(w, &r)) return 0;
    int32_t rect[4] = { r.left, r.top, r.right - r.left, r.bottom - r.top };
    return wh_main_fitted(rect, &last_layout);
}

/* A maximized window of SAI's (its main window, or a floating view the artist
 * maximized) that reaches into the strip: made normal again, then given the
 * tablet's part as its size, neither activated nor raised.
 * - Not SetWindowPlacement: Wine refuses it for another program's window
 *   (returns 0), so the window stayed over the strip (tablet, 2026-12-11).
 * - SAI handles the restore by itself and puts its window back where it was
 *   last (70 px lower on the tablet: the black strip above it). Hence a short
 *   wait before the move, and the move once more if SAI moved it after. */
static int fit_rect_is(HWND w, const int32_t to[4])
{
    RECT r;
    return GetWindowRect(w, &r) && r.left == to[0] && r.top == to[1] && r.right - r.left == to[2]
        && r.bottom - r.top == to[3];
}

static void fit_main(HWND w)
{
    if (!have_layout || !IsZoomed(w)) return;
    RECT r;
    if (!GetWindowRect(w, &r)) return;
    int32_t rect[4] = { r.left, r.top, r.right - r.left, r.bottom - r.top }, to[4];
    if (!wh_layout_target(WH_WIN_MAIN, rect, 0, 1, &last_layout, to)) return;
    ShowWindow(w, SW_RESTORE);
    for (int i = 0; i < 3; i++) {
        Sleep(150);
        if (IsZoomed(w)) return;   /* maximized again meanwhile: the next look sees to it */
        if (fit_rect_is(w, to)) return;
        SetWindowPos(w, NULL, to[0], to[1], to[2], to[3], SWP_NOACTIVATE | SWP_NOZORDER);
    }
}

/* the tablet's part, for Gather SAI's windows: not the strip too */
static void tablet_part(int32_t *sw, int32_t *sh)
{
    if (!have_layout) return;
    *sw = last_layout.shown_w;
    *sh = last_layout.shown_h;
}

struct layout {
    struct wh_layout l;
    DWORD sai;                /* SAI's process */
    HWND front;               /* the foreground window */
    char canvas[300];         /* the canvas named in the main window's title */
};

static void window_text_utf8(HWND w, char *out, int size)
{
    wchar_t t[256];
    int n = GetWindowTextW(w, t, 256);
    int k = n > 0 ? WideCharToMultiByte(CP_UTF8, 0, t, n, out, size - 1, NULL, NULL) : 0;
    out[k > 0 ? k : 0] = 0;
}

static BOOL CALLBACK place_sai_window(HWND w, LPARAM p)
{
    struct layout *y = (struct layout *)p;
    DWORD pid = 0;
    GetWindowThreadProcessId(w, &pid);
    if (pid != y->sai || !IsWindowVisible(w)) return TRUE;
    char t[600];
    window_text_utf8(w, t, sizeof t);
    RECT r;
    if (!GetWindowRect(w, &r)) return TRUE;
    int kind = WH_WIN_OTHER;
    if (GetWindow(w, GW_OWNER) == NULL && strncmp(t, "PaintTool SAI", 13) == 0) kind = WH_WIN_MAIN;
    if (kind == WH_WIN_OTHER && wh_is_view_text(t)) {
        char c[300];
        wh_view_canvas(t, c, sizeof c);
        kind = c[0] && strcmp(c, y->canvas) == 0 ? WH_WIN_VIEW_ACTIVE : WH_WIN_VIEW_OTHER;
    }
    if (IsZoomed(w)) {   /* the main window, or a view the artist maximized */
        fit_main(w);
        return TRUE;
    }
    int32_t rect[4] = { r.left, r.top, r.right - r.left, r.bottom - r.top }, to[4];
    if (!wh_layout_target(kind, rect, w == y->front, 0, &y->l, to)) return TRUE;
    UINT flags = SWP_NOACTIVATE | SWP_NOZORDER;
    if (to[2] == rect[2] && to[3] == rect[3]) flags |= SWP_NOSIZE;
    SetWindowPos(w, NULL, to[0], to[1], to[2], to[3], flags);
    return TRUE;
}

static BOOL CALLBACK find_main_canvas(HWND w, LPARAM p)
{
    struct layout *y = (struct layout *)p;
    DWORD pid = 0;
    GetWindowThreadProcessId(w, &pid);
    if (pid != y->sai || !IsWindowVisible(w) || GetWindow(w, GW_OWNER) != NULL) return TRUE;
    char t[600];
    window_text_utf8(w, t, sizeof t);
    if (strncmp(t, "PaintTool SAI", 13) != 0) return TRUE;
    wh_main_canvas(t, y->canvas, sizeof y->canvas);
    return FALSE;
}

static void sai_layout(const struct wh_layout *l)
{
    /* (SPI_SETWORKAREA would be the window manager's way, but Wine keeps the work
     * area per process: SAI would never see it. Hence fit_main.) */
    last_layout = *l;
    have_layout = 1;
    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    if (!m.w) return;
    static struct layout y;
    memset(&y, 0, sizeof y);
    y.l = *l;
    y.sai = m.pid;
    y.front = GetForegroundWindow();
    EnumWindows(find_main_canvas, (LPARAM)&y);
    EnumWindows(place_sai_window, (LPARAM)&y);
}

/*
 * WHERE_SAI (protocol.h): in whose code a frozen SAI goes round: SAI's own,
 * Wine's, or our DLL's inside it. Asked for only once SAI has not answered for
 * half a minute, and after Close SAI: its threads are stopped for a moment each
 * time, so never for a SAI whose picture still changes under the pen
 * (SpeedSession.stuckTick). They all go on after it.
 *
 * SAI's threads' processor time twice, WH_WHERE_MS apart, names the busiest
 * one. It is looked at WH_WHERE_LOOKS times, the thread of SAI's window a few
 * times: SuspendThread, GetThreadContext, ResumeThread, the way every debugger
 * and profiler does it. Written down are places in Wine and in Pen's own DLLs,
 * "ntdll.dll+0x58813", and SAI by its name alone, "sai2.exe" (wh_exact, wh_place);
 * and the last places in Wine and Pen that called on the way there, from the
 * thread's stack. Nothing in SAI is changed, its code is never read, and where in
 * it a thread was is not kept.
 */
#define WH_WHERE_MS 400
#define WH_WHERE_LOOKS 20
#define WH_WHERE_END_MS 1500      /* no new look after this long: the app waits 2.5 s */
#define WH_THREADS_MAX 128
#define WH_CALLERS 8
#define WH_KINDS 10

struct where {
    HANDLE process;
    BOOL wow64;                   /* a 32-bit SAI */
    struct wh_module m[WH_MODULES_MAX];
    int modules;
    ULONGLONG end;
    FILE *f;
};

struct where_thread {
    DWORD id;
    HANDLE h;
    uint64_t used;                /* 100 ns */
};

static uint64_t thread_time(HANDLE h)
{
    FILETIME made, ended, kernel, user;
    if (!GetThreadTimes(h, &made, &ended, &kernel, &user)) return 0;
    return (((uint64_t)kernel.dwHighDateTime << 32) | kernel.dwLowDateTime)
         + (((uint64_t)user.dwHighDateTime << 32) | user.dwLowDateTime);
}

static void where_modules(struct where *w, DWORD pid)
{
    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPMODULE | TH32CS_SNAPMODULE32, pid);
    if (snap == INVALID_HANDLE_VALUE) return;
    MODULEENTRY32 me = { .dwSize = sizeof(me) };
    for (BOOL ok = Module32First(snap, &me); ok && w->modules < WH_MODULES_MAX; ok = Module32Next(snap, &me)) {
        struct wh_module *m = &w->m[w->modules++];
        m->base = (uint64_t)(uintptr_t)me.modBaseAddr;
        m->size = me.modBaseSize;
        lstrcpynA(m->name, me.szModule, sizeof(m->name));
        m->exact = wh_exact(me.szExePath, me.szModule);
    }
    CloseHandle(snap);
}

/* where the thread is now, and its stack: 0 if it could not be asked */
static int where_now(const struct where *w, HANDLE h, uint64_t *at, uint64_t *stack)
{
    int ok = 0;
    if (SuspendThread(h) == (DWORD)-1) return 0;
    if (w->wow64) {
        WOW64_CONTEXT c;
        memset(&c, 0, sizeof(c));
        c.ContextFlags = WOW64_CONTEXT_CONTROL;
        if (Wow64GetThreadContext(h, &c)) {
            *at = c.Eip;
            *stack = c.Esp;
            ok = 1;
        }
    } else {
        CONTEXT c;
        memset(&c, 0, sizeof(c));
        c.ContextFlags = CONTEXT_CONTROL;
        if (GetThreadContext(h, &c)) {
            *at = c.Rip;
            *stack = c.Rsp;
            ok = 1;
        }
    }
    ResumeThread(h);
    return ok;
}

/* the first `most` places in Wine and Pen that called, nearest first: numbers on the stack that
 * point just behind a call (wh_after_call). A guess, as in any debugger without
 * the program's own notes: an old one left on the stack may be among them. */
static void where_callers(struct where *w, uint64_t stack, const char *begin, int most)
{
    unsigned char page[4096];
    int slot = w->wow64 ? 4 : 8, named = 0;
    for (int k = 0; k < 4 && named < most; k++) {
        /* page by page: reading past the stack's end fails as a whole */
        SIZE_T want = 4096 - (SIZE_T)(stack & 4095), got = 0;
        if (!ReadProcessMemory(w->process, (LPCVOID)(uintptr_t)stack, page, want, &got) || got != want) break;
        for (SIZE_T i = 0; i + slot <= got && named < most; i += slot) {
            uint64_t v = 0;
            memcpy(&v, page + i, (size_t)slot);
            char place[64];
            unsigned char before[7];
            SIZE_T n = 0;
            /* SAI's code is left out before anything there is read */
            const struct wh_module *in = wh_module_at(w->m, w->modules, v);
            if (!in || !in->exact || v - in->base < 7) continue;
            wh_place(w->m, w->modules, v, place, sizeof(place));
            if (!ReadProcessMemory(w->process, (LPCVOID)(uintptr_t)(v - 7), before, 7, &n) || n != 7) continue;
            if (!wh_after_call(before)) continue;
            fprintf(w->f, "%s%s", named++ ? ", " : begin, place);
        }
        stack += want;
    }
}

/* the function a thread began with: whose thread it is */
static void where_began(const struct where *w, HANDLE h, char *out, size_t size)
{
    void *start = NULL;
    /* 9: ThreadQuerySetWin32StartAddress */
    typedef LONG (WINAPI *query_fn)(HANDLE, int, void *, ULONG, ULONG *);
    query_fn query = (query_fn)(void *)GetProcAddress(GetModuleHandleA("ntdll.dll"), "NtQueryInformationThread");
    if (!query || query(h, 9, &start, sizeof(start), NULL) != 0) start = NULL;
    wh_place(w->m, w->modules, (uint64_t)(uintptr_t)start, out, size);
}

/* A thread that waits is always in one of these two: in a system call. */
static int where_waits(const struct where *w, const struct where_thread *t)
{
    uint64_t at = 0, stack = 0;
    char place[64];
    if (!where_now(w, t->h, &at, &stack)) return 1;
    wh_place(w->m, w->modules, at, place, sizeof(place));
    return strncmp(place, "ntdll.dll", 9) == 0 || strncmp(place, "win32u.dll", 10) == 0;
}

/* percent: of a core, -1 if this system does not say */
static void where_thread(struct where *w, const char *who, const struct where_thread *t, int percent, int looks)
{
    char place[64];
    where_began(w, t->h, place, sizeof(place));
    if (percent < 0) fprintf(w->f, "%s, began at %s\n", who, place);
    else fprintf(w->f, "%s: %d%% of a core, began at %s\n", who, percent, place);

    struct wh_spots spots = { 0 };
    uint64_t at = 0, stack = 0;
    for (int i = 0; i < looks && GetTickCount64() < w->end; i++) {
        if (i) Sleep(10);
        if (where_now(w, t->h, &at, &stack)) wh_seen(&spots, wh_spot(w->m, w->modules, at));
    }
    if (!spots.looks) {
        fprintf(w->f, "it could not be looked at\n");
        return;
    }
    char text[500];
    wh_spots_text(&spots, w->m, w->modules, 6, text, sizeof(text));
    fprintf(w->f, "it was at %s\n", text);
    where_callers(w, stack, "called from ", WH_CALLERS);
    fputc('\n', w->f);
}

/* and the rest, one look each: whose threads they are and what they wait in.
 * The same ones together: SAI keeps several that do the same work. */
static void where_others(struct where *w, const struct where_thread *t, int n, int busiest, int ui)
{
    static struct {
        uint64_t at, stack;
        char began[64];
        int times;
    } kind[WH_KINDS];
    int kinds = 0;
    for (int i = 0; i < n && GetTickCount64() < w->end; i++) {
        uint64_t at = 0, stack = 0;
        char began[64];
        int k = 0;
        if (i == busiest || i == ui || !where_now(w, t[i].h, &at, &stack)) continue;
        at = wh_spot(w->m, w->modules, at);
        where_began(w, t[i].h, began, sizeof(began));
        while (k < kinds && (kind[k].at != at || strcmp(kind[k].began, began))) k++;
        if (k == WH_KINDS) continue;
        if (k == kinds) {
            kind[kinds].at = at;
            kind[kinds].stack = stack;
            kind[kinds].times = 0;
            lstrcpynA(kind[kinds++].began, began, sizeof(began));
        }
        kind[k].times++;
    }
    for (int k = 0; k < kinds; k++) {
        char place[64];
        wh_place(w->m, w->modules, kind[k].at, place, sizeof(place));
        fprintf(w->f, "%s", k ? "; " : "the other threads: ");
        if (kind[k].times > 1) fprintf(w->f, "%d times ", kind[k].times);
        fprintf(w->f, "one that began at %s is at %s", kind[k].began, place);
        where_callers(w, kind[k].stack, " from ", 2);
    }
    if (kinds) fputc('\n', w->f);
}

static void where_pid(DWORD pid, void *ctx)
{
    *(DWORD *)ctx = pid;
}

static DWORD WINAPI where_sai(LPVOID unused)
{
    (void)unused;
    static struct where w;
    static struct where_thread t[WH_THREADS_MAX];
    static volatile LONG running;
    if (InterlockedExchange(&running, 1)) return 0;
    memset(&w, 0, sizeof(w));
    int n = 0;
    ULONGLONG began = GetTickCount64();
    w.end = began + WH_WHERE_END_MS;

    struct sai_main m = { NULL, 0 };
    EnumWindows(find_sai_main, (LPARAM)&m);
    DWORD window = m.w ? GetWindowThreadProcessId(m.w, NULL) : 0;
    if (!m.pid) for_each_named("sai2.exe", where_pid, &m.pid);
    w.process = m.pid ? OpenProcess(PROCESS_QUERY_INFORMATION | PROCESS_VM_READ, FALSE, m.pid) : NULL;
    w.f = w.process ? _wfopen(L"C:\\saipen_stuck.tmp", L"wb") : NULL;
    if (!w.f) goto out;
    IsWow64Process(w.process, &w.wow64);

    /* does its window still take messages? An empty one, waited for shortly */
    DWORD_PTR answer = 0;
    if (m.w) fprintf(w.f, "SAI's window %s\n",
                     SendMessageTimeoutW(m.w, WM_NULL, 0, 0, SMTO_ABORTIFHUNG, 200, &answer) ? "answers" : "does not answer");

    HANDLE snap = CreateToolhelp32Snapshot(TH32CS_SNAPTHREAD, 0);
    if (snap != INVALID_HANDLE_VALUE) {
        THREADENTRY32 te = { .dwSize = sizeof(te) };
        for (BOOL ok = Thread32First(snap, &te); ok && n < WH_THREADS_MAX; ok = Thread32Next(snap, &te)) {
            if (te.th32OwnerProcessID != m.pid) continue;
            HANDLE h = OpenThread(THREAD_QUERY_INFORMATION | THREAD_GET_CONTEXT | THREAD_SUSPEND_RESUME, FALSE, te.th32ThreadID);
            if (!h) continue;
            t[n].id = te.th32ThreadID;
            t[n].h = h;
            t[n++].used = thread_time(h);
        }
        CloseHandle(snap);
    }
    where_modules(&w, m.pid);
    ULONGLONG from = GetTickCount64();
    Sleep(WH_WHERE_MS);
    ULONGLONG ms = GetTickCount64() - from;
    int busiest = -1, ui = -1;
    for (int i = 0; i < n; i++) {
        t[i].used = thread_time(t[i].h) - t[i].used;
        if (busiest < 0 || t[i].used > t[busiest].used) busiest = i;
        if (t[i].id == window) ui = i;
    }
    /* no times at all (Wine takes them from Linux's /proc): the first one that does not wait */
    BOOL timed = busiest >= 0 && t[busiest].used;
    for (int i = 0; !timed && i < n; i++)
        if (!where_waits(&w, &t[i])) {
            busiest = i;
            break;
        }
#define WH_PERCENT(x) (timed ? (int)((x).used / 100 / (ms ? ms : 1)) : -1)
    if (busiest >= 0) where_thread(&w, busiest == ui ? "the busiest thread, SAI's window's" : "the busiest thread",
                                   &t[busiest], WH_PERCENT(t[busiest]), WH_WHERE_LOOKS);
    if (ui >= 0 && ui != busiest) where_thread(&w, "SAI's window's thread", &t[ui], WH_PERCENT(t[ui]), 5);
#undef WH_PERCENT
    where_others(&w, t, n, busiest, ui);
    fclose(w.f);
    /* whole or not there: the app reads it as soon as it sees it */
    MoveFileExW(L"C:\\saipen_stuck.tmp", L"C:\\" WH_WIDE(WH_WHERE_FILE), MOVEFILE_REPLACE_EXISTING);
out:
    for (int i = 0; i < n; i++) CloseHandle(t[i].h);
    if (w.process) CloseHandle(w.process);
    InterlockedExchange(&running, 0);
    return 0;
}

static DWORD WINAPI maximize_sai(LPVOID unused)
{
    (void)unused;
    struct wh_maximize state = { 0, 0 };
    for (;;) {
        struct sai_main m = { NULL, 0 };
        EnumWindows(find_sai_main, (LPARAM)&m);
        switch (m.w ? wh_maximize_step(&state, m.pid, main_zoomed(m.w), IsIconic(m.w), (int64_t)GetTickCount64())
                    : WH_SHOW_NOTHING) {
        case WH_SHOW_MAXIMIZE:
            ShowWindow(m.w, SW_MAXIMIZE);
            fit_main(m.w);   /* with a second screen: the tablet's part, not the strip too */
            break;
        case WH_SHOW_RESTORE:
            ShowWindow(m.w, SW_RESTORE);
            break;
        default:
            break;
        }
        look_at_sai(m.w, m.pid);   /* the window log; a question behind SAI's window: in front */
        Sleep((DWORD)wh_lost_next_ms(&lost, wh_maximize_next_ms(&state, (int64_t)GetTickCount64())));
    }
    return 0;
}

int WINAPI wWinMain(HINSTANCE inst, HINSTANCE prev, PWSTR cmdline, int show)
{
    (void)inst; (void)prev; (void)cmdline; (void)show;
    /* True pixels, whatever size SAI has. THE TRAP: SaiSize.java makes SAI
     * bigger through Wine's dpi (LogPixels, 144 for 150%), and Wine hands a
     * program that says nothing about dpi, as this one was, positions and
     * sizes divided by that, while the app sends and reads real pixels (the
     * second screen's layout, the cursor). With real SAI at 150% a window
     * meant for x = -6 landed at -9, and at -6 with this line (2026-12-24).
     * At 100% it changes nothing. */
    SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);

    int argc = 0;
    wchar_t **argv = CommandLineToArgvW(GetCommandLineW(), &argc);
    if (!argv) return 1;

    if (argc >= 3 && lstrcmpiW(argv[1], L"/url") == 0) {
        /* Wine passes the address as one argument; join any split one back */
        wchar_t url[4096] = L"";
        for (int i = 2; i < argc; i++) {
            if (i > 2) wcsncat(url, L" ", 4095 - wcslen(url));
            wcsncat(url, argv[i], 4095 - wcslen(url));
        }
        open_url(url);
        return 0;
    }

    HANDLE program = NULL;
    if (!open_socket(1)) {
        /* another winhandler already serves the app: only start the program */
        sock = INVALID_SOCKET;
    }

    if (argc >= 4 && lstrcmpiW(argv[1], L"/dir") == 0) {
        static wchar_t args[8192];
        args[0] = 0;
        for (int i = 4; i < argc; i++) append_quoted(args, sizeof(args) / sizeof(args[0]), argv[i]);
        start_help_on();
        program = run(argv[3], args, argv[2]);
        if (start_hook && !CreateThread(NULL, 0, start_help_off, NULL, 0, NULL)) UnhookWindowsHookEx(start_hook);
    }
    LocalFree(argv);
    if (sock == INVALID_SOCKET) {
        if (program) CloseHandle(program);
        return 0;
    }

    unsigned char init = WH_INIT;
    send_to_app(&init, 1);
    CreateThread(NULL, 0, maximize_sai, NULL, 0, NULL);
    if (program && !CreateThread(NULL, 0, watch_program, program, 0, NULL)) CloseHandle(program);

    unsigned char buf[WH_REQUEST_MAX];
    for (;;) {
        struct sockaddr_in from;
        int fromlen = sizeof(from);
        int n = recvfrom(sock, (char *)buf, sizeof(buf), 0, (struct sockaddr *)&from, &fromlen);
        if (n <= 0) {
            if (WSAGetLastError() == WSAEMSGSIZE) n = sizeof(buf);   /* longer than we read: the start is enough */
            else {
                Sleep(10);
                continue;
            }
        }
        if (from.sin_addr.s_addr != htonl(INADDR_LOOPBACK)) continue;
        if (buf[0] == WH_EXIT) break;
        handle(buf, n);
    }
    closesocket(sock);
    WSACleanup();
    return 0;
}

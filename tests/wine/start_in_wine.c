/*
 * In a real Wine: stands in for SAI, under SAI's file name, with both of Pen's DLLs in it
 * as on the tablet: saistart.dll first, wintab32.dll after it. No SAI is needed.
 *   - does saistart.dll get all its parts in (files, windows, waits, folders)?
 *   - are the answers through both DLLs the ones Wine gives?
 *   - is every byte of this program the same afterwards, but for its own variables?
 * Run by tests/wine/run.sh.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#include <windows.h>
#include <stdio.h>
#include "../../saistart/start_core.h"
static int bad;
static void say(int ok, const char *what) { printf("  %s %s\n", ok ? "ok  " : "FAIL", what); if (!ok) bad++; }

/* every section but the ones with this program's own variables */
static unsigned long long image_sum(int *parts)
{
    BYTE *b = (BYTE *)GetModuleHandleW(NULL);
    IMAGE_NT_HEADERS *nt = (IMAGE_NT_HEADERS *)(b + ((IMAGE_DOS_HEADER *)b)->e_lfanew);
    IMAGE_SECTION_HEADER *s = IMAGE_FIRST_SECTION(nt);
    unsigned long long h = 1469598103934665603ULL;
    *parts = 0;
    for (int i = 0; i < nt->FileHeader.NumberOfSections; i++) {
        if (!memcmp(s[i].Name, ".data", 6) || !memcmp(s[i].Name, ".bss", 5) || !memcmp(s[i].Name, ".CRT", 5)
            || !memcmp(s[i].Name, ".tls", 5)) continue;
        (*parts)++;
        for (DWORD k = 0; k < s[i].Misc.VirtualSize; k++) h = (h ^ b[s[i].VirtualAddress + k]) * 1099511628211ULL;
    }
    return h;
}

static unsigned char *page;
static LONG at(int where) { return *(volatile LONG *)(page + where); }

static int make_page(void)
{
    static const WCHAR name[] = L"scatter\\none.ini";
    HANDLE f = CreateFileW(L"C:\\saipen_start.bin", GENERIC_READ | GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE, NULL,
                           CREATE_ALWAYS, 0, NULL);
    HANDLE m = CreateFileMappingW(f, NULL, PAGE_READWRITE, 0, ST_BYTES, NULL);
    page = m ? MapViewOfFile(m, FILE_MAP_READ | FILE_MAP_WRITE, 0, 0, ST_BYTES) : NULL;
    if (!page) return 0;
    *(LONG *)(page + ST_AT_MAGIC) = ST_MAGIC;
    *(LONG *)(page + ST_AT_UNITS) = sizeof(name) / 2;
    *(LONG *)(page + ST_AT_NAMES) = 1;
    memcpy(page + ST_AT_TEXT, name, sizeof name);
    *(LONG *)(page + ST_AT_WANT) = ST_FILES | ST_WINDOWS | ST_WAITS | ST_FOLDERS;
    *(LONG *)(page + ST_AT_LIST) = ST_LIST_READY;
    CloseHandle(m);
    CloseHandle(f);
    return 1;
}

static void put(const WCHAR *path, const char *text)
{
    DWORD n;
    HANDLE f = CreateFileW(path, GENERIC_WRITE, 0, NULL, CREATE_ALWAYS, 0, NULL);
    WriteFile(f, text, (DWORD)strlen(text), &n, NULL);
    CloseHandle(f);
}

static int list(const WCHAR *dir)
{
    WCHAR all[MAX_PATH];
    WIN32_FIND_DATAW d;
    int n = 0;
    wsprintfW(all, L"%s\\*", dir);
    HANDLE h = FindFirstFileExW(all, FindExInfoStandard, &d, FindExSearchNameMatch, NULL, 0);
    if (h == INVALID_HANDLE_VALUE) return -1;
    do if (!(d.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY)) n++; while (FindNextFileW(h, &d));
    return GetLastError() == ERROR_NO_MORE_FILES && FindClose(h) ? n : -2;
}

typedef LONG (WINAPI *setinfo_fn)(HANDLE, PVOID, PVOID, ULONG, int);

int main(void)
{
    int parts, parts2;
    setinfo_fn stored = (setinfo_fn)(void *)GetProcAddress(GetModuleHandleW(L"ntdll.dll"), "NtSetInformationFile");
    void *was = (void *)stored;
    WCHAR docs[MAX_PATH], set[MAX_PATH], p[MAX_PATH], got[64];
    GetTempPathW(MAX_PATH - 80, docs);
    wsprintfW(set, L"%sSAIv2", docs); CreateDirectoryW(set, NULL);
    lstrcatW(set, L"\\settings"); CreateDirectoryW(set, NULL);
    wsprintfW(p, L"%s\\scatter", set); CreateDirectoryW(p, NULL);
    for (int i = 0; i < 30; i++) { wsprintfW(p, L"%s\\scatter\\n%d.bmp", set, i); put(p, "x"); }
    wsprintfW(p, L"%s\\scatter\\none.ini", set); put(p, "[Else]\r\na=1\r\n");
    wsprintfW(p, L"%s\\scatter\\has.ini", set); put(p, "[Orders]\r\nCount=7\r\n");

    unsigned long long before = image_sum(&parts);
    say(make_page() && LoadLibraryW(L"saistart.dll"), "saistart.dll is loaded");
    printf("       it says %ld\n", (long)at(ST_AT_STATE));
    say(at(ST_AT_STATE) == (ST_IN | ST_FILES | ST_WINDOWS | ST_WAITS | ST_FOLDERS), "all its parts are in: files, windows, waits, folders");

    wsprintfW(p, L"%s\\scatter\\none.ini", set);
    int here = at(ST_AT_FILES_HERE), wine = at(ST_AT_FILES_WINE);
    say(GetPrivateProfileStringW(L"Orders", L"Count", L"d", got, 64, p) == 1 && !lstrcmpW(got, L"d") && at(ST_AT_FILES_HERE) == here + 1,
        "a brush file without orders is answered from Pen's list");
    wsprintfW(p, L"%s\\scatter\\has.ini", set);
    say(GetPrivateProfileStringW(L"Orders", L"Count", L"d", got, 64, p) == 1 && !lstrcmpW(got, L"7") && at(ST_AT_FILES_WINE) == wine + 1,
        "one that has them by Wine");
    wsprintfW(p, L"%s\\scatter\\none.ini", set);
    say(WritePrivateProfileStringW(L"Orders", L"Count", L"9", p) && GetPrivateProfileStringW(L"Orders", L"Count", L"d", got, 64, p) == 1
        && !lstrcmpW(got, L"9"), "and once SAI writes to it, the new answer counts");
    wsprintfW(p, L"%s\\scatter", set);
    say(list(p) == 32 && list(p) == 32, "a folder's listing is whole, twice");

    HWND w = CreateWindowExW(0, L"STATIC", L"t", WS_OVERLAPPED, 0, 0, 50, 50, NULL, NULL, NULL, NULL);
    SetPropW(w, L"SYSTEMAX-WININFO", (HANDLE)77);
    int windows = at(ST_AT_WINDOWS_HERE), right = 1;
    for (int i = 0; i < 1000; i++) right &= GetPropW(w, L"SYSTEMAX-WININFO") == (HANDLE)77;
    say(right && at(ST_AT_WINDOWS_HERE) >= windows + 999, "SAI's notes about a window come from memory");

    /* now the tablet driver, as SAI loads it when its panels are done */
    say(LoadLibraryW(L"pen-wintab32.dll") != NULL, "wintab32.dll is loaded after it");
    for (ULONG_PTR i = 1; i < 500; i++) right &= SetPropW(w, L"SYSTEMAX-WININFO", (HANDLE)i) && GetPropW(w, L"SYSTEMAX-WININFO") == (HANDLE)i;
    say(right, "notes through both DLLs, each the newest");
    MSG m;
    PostMessageW(w, WM_APP, 7, 9);
    say(WaitMessage() && GetMessageW(&m, w, WM_APP, WM_APP) > 0 && m.wParam == 7 && m.lParam == 9, "a message arrives through both");
    PostMessageW(w, WM_APP, 8, 0);
    say(PeekMessageW(&m, w, WM_APP, WM_APP, PM_REMOVE) && m.wParam == 8 && !PeekMessageW(&m, w, WM_APP, WM_APP, PM_REMOVE), "and once");
    HDC dc = GetDC(w);
    say(dc && ReleaseDC(w, dc) == 1, "a window's DC is released");
    DestroyWindow(w);

    /* SAI's way to rename (issue #25 of the Mac version) */
    struct { FILE_RENAME_INFO i; WCHAR room[40]; } r;
    ULONG_PTR io[2] = { 0, 0 };
    memset(&r, 0, sizeof r);
    wsprintfW(p, L"%s\\from.dat", set);
    HANDLE h = CreateFileW(p, GENERIC_WRITE | DELETE, 0, NULL, CREATE_ALWAYS, 0, NULL);
    r.i.FileNameLength = 6 * sizeof(WCHAR);
    memcpy(r.i.FileName, L"to.dat", 6 * sizeof(WCHAR));
    LONG st = stored(h, io, &r, sizeof r, 10);
    CloseHandle(h);
    wsprintfW(p, L"%s\\to.dat", set);
    say(st == 0 && GetFileAttributesW(p) != INVALID_FILE_ATTRIBUTES, "a file is renamed the way SAI does it");

    unsigned long long after = image_sum(&parts2);
    say(parts == parts2 && parts >= 3 && before == after && (void *)stored == was, "this program: not a byte changed by either DLL");
    printf("%s\n", bad ? "FAILED" : "all ok");
    return bad != 0;
}

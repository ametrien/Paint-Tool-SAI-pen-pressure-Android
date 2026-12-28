/*
 * In a real Wine: does winhandler.exe tell a canvas from the rest of SAI (CANVAS_AT,
 * winhandler/protocol.h)? This program stands in for SAI's windows and for the app:
 * a main window with a panel and a canvas with scroll bars, a floating view, a dialog
 * over the canvas. No SAI is needed. It never looks into its message queue while it
 * waits for an answer: winhandler.exe must not need a SAI that has time.
 * Run by tests/wine/run.sh, winhandler.exe beside it.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 * Additional terms (GPL 3, section 7): see NOTICE
 */
#include <winsock2.h>
#include <windows.h>
#include <stdio.h>
#include <string.h>
#include "../../winhandler/protocol.h"

static int bad;
static SOCKET s;
static struct sockaddr_in to;
static double slowest;

static HWND make(const wchar_t *title, DWORD style, HWND parent, int x, int y, int w, int h)
{
    return CreateWindowExW(0, L"standin", title, style | WS_VISIBLE, x, y, w, h, parent, NULL, GetModuleHandleW(NULL), NULL);
}

static void pump(DWORD ms)
{
    MSG m;
    for (DWORD end = GetTickCount() + ms; (int)(end - GetTickCount()) > 0; Sleep(5))
        while (PeekMessageW(&m, NULL, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
}

/* 1 a canvas, 0 not, -1 no answer */
static int ask(POINT p)
{
    static int32_t id = 70000;
    unsigned char q[WH_REQUEST_MAX] = { WH_CANVAS_AT }, a[64];
    LARGE_INTEGER f, t0, t1;
    id++;
    wh_put_i32(q + 1, id);
    wh_put_i32(q + 5, p.x);
    wh_put_i32(q + 9, p.y);
    QueryPerformanceFrequency(&f);
    QueryPerformanceCounter(&t0);
    sendto(s, (char *)q, sizeof q, 0, (struct sockaddr *)&to, sizeof to);
    for (;;) {
        int n = recv(s, (char *)a, sizeof a, 0);
        if (n < 0) return -1;
        struct wh_reader r = { a, n, 1 };
        if (n != WH_CANVAS_AT_SIZE || a[0] != WH_CANVAS_AT || wh_read_i32(&r) != id) continue;
        QueryPerformanceCounter(&t1);
        double ms = 1000.0 * (double)(t1.QuadPart - t0.QuadPart) / (double)f.QuadPart;
        if (ms > slowest) slowest = ms;
        return a[5];
    }
}

static void check(HWND w, int x, int y, int want, const char *what)
{
    POINT p = { x, y };
    ClientToScreen(w, &p);
    int got = ask(p);
    printf("  %s %s\n", got == want ? "ok  " : "FAIL", what);
    if (got != want) { printf("       asked at %ld,%ld: %d\n", p.x, p.y, got); bad++; }
}

int main(void)
{
    WSADATA wsa;
    WNDCLASSW c = { .lpfnWndProc = DefWindowProcW, .hInstance = GetModuleHandleW(NULL), .lpszClassName = L"standin",
                    .hbrBackground = (HBRUSH)(COLOR_WINDOW + 1) };
    SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);
    WSAStartup(MAKEWORD(2, 2), &wsa);
    s = socket(AF_INET, SOCK_DGRAM, 0);
    struct sockaddr_in me = { .sin_family = AF_INET, .sin_port = htons(WH_SERVER_PORT), .sin_addr.s_addr = htonl(INADDR_LOOPBACK) };
    to = me;
    to.sin_port = htons(WH_CLIENT_PORT);
    DWORD limit = 5000;
    setsockopt(s, SOL_SOCKET, SO_RCVTIMEO, (char *)&limit, sizeof limit);
    if (bind(s, (struct sockaddr *)&me, sizeof me)) { printf("  FAIL port %d is taken\n", WH_SERVER_PORT); return 1; }

    RegisterClassW(&c);
    /* the drawing is called "sketch (50%)", so SAI's main window ends like a canvas */
    HWND main_w = make(L"PaintTool SAI Ver.2 (64bit) - sketch (50%)", WS_OVERLAPPEDWINDOW, NULL, 0, 0, 700, 500);
    HWND panel = make(L"", WS_CHILD, main_w, 0, 0, 150, 400), button = make(L"25%", WS_CHILD, panel, 10, 10, 80, 30);
    HWND holder = make(L"", WS_CHILD, main_w, 150, 0, 500, 400);
    HWND canvas = make(L"sketch (50%) (*) (33.3%)", WS_CHILD | WS_VSCROLL | WS_HSCROLL, holder, 0, 0, 450, 380);

    STARTUPINFOW si = { .cb = sizeof si };
    PROCESS_INFORMATION pi;
    wchar_t cmd[] = L"winhandler.exe";
    if (!CreateProcessW(NULL, cmd, NULL, NULL, FALSE, 0, NULL, NULL, &si, &pi)) { printf("  FAIL no winhandler.exe\n"); return 1; }
    char init[64];
    if (recv(s, init, sizeof init, 0) < 1) { printf("  FAIL winhandler.exe is not there\n"); bad++; }
    pump(4000);                                     /* it maximizes the main window first */

    RECT in;
    GetClientRect(canvas, &in);
    check(canvas, in.right / 2, in.bottom / 2, 1, "the canvas is one");
    check(canvas, in.right + 5, in.bottom / 2, 0, "its scroll bar is not");
    check(button, 5, 5, 0, "a button in a panel is not");
    check(panel, 100, 200, 0, "nor the panel, though the main window's title ends like a canvas's");
    check(main_w, 200, -10, 0, "nor the main window's title bar");
    HWND floating = make(L"sketch (50%) (100%)", WS_OVERLAPPEDWINDOW, main_w, 200, 100, 300, 200);
    pump(300);
    check(floating, 100, 80, 1, "a floating view is one");
    /* a Mac's Wine says the window under a title bar is the one below it (any program's,
     * seen 2026-12-28): then there is nothing to test here */
    POINT bar = { 100, -10 };
    ClientToScreen(floating, &bar);
    if (WindowFromPoint(bar) == floating) check(floating, 100, -10, 0, "its title bar is not");
    else printf("  skip its title bar: this Wine does not see it\n");
    DestroyWindow(floating);
    HWND dialog = make(L"New Canvas", WS_OVERLAPPEDWINDOW, main_w, 200, 100, 300, 200);
    pump(300);
    check(dialog, 100, 80, 0, "a dialog over the canvas is not");
    DestroyWindow(dialog);
    pump(300);
    check(canvas, in.right / 2, in.bottom / 2, 1, "and with it gone, the canvas is one again");
    printf("  slowest answer: %.1f ms\n", slowest);
    TerminateProcess(pi.hProcess, 0);
    return bad ? 1 : 0;
}

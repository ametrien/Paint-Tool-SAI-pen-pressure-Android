# Making SAI draw faster: what we tried

SAI Pen runs PaintTool SAI Ver.2, a Windows program for PC processors, on Android through Wine and
Box64 (which translates SAI's x86-64 code for ARM while it runs). The ink trails the pen a little,
mostly because SAI's own brush code needs more time when it is translated. This page lists what
was tried to make it faster, what helped, and what did not, so nobody has to try the same things
again.

Rule for every change: **nothing may look worse for the artist.** The ink on the screen is always
SAI's own drawing (no temporary "wet ink" line drawn by the app), and the cursor keeps moving once
per pen event.

Most measurements were made on a budget tablet with 2 fast and 6 slow cores, by drawing the same
strokes over adb and reading SAI's processor time from `/proc`. Hand-drawn runs are noisy: only
differences above about 10–15 % count.

## Where the time goes

| Part | Share while drawing | Note |
|---|---|---|
| SAI's brush threads (SAI's own code, translated by Box64) | about half | the ink trails the pen because these cannot keep up; after the pen is lifted SAI still paints for 80–250 ms |
| The app itself (X server, putting the picture on screen) | about a quarter | runs natively, on the slow cores |
| SAI's main thread (windows, messages, Wine inside SAI) | about a sixth | |
| wineserver (Wine's go-between process) | about a tenth | also translated by Box64 |

Android itself adds about 26 ms after the app's frame (its queue and compositor), and the pen
input 2–6 ms.

## What helped

| Change | Since | Gain |
|---|---|---|
| SAI sees only the fast cores (*Processors SAI sees*, or `BOX64_MAXCPU`) | 0.4.35 | the biggest one: about 30 % less processor per stroke, and SAI finishes a stroke much sooner |
| SAI's drawing threads on the fast cores (*Fast processor cores: Drawing*) | before 0.4.37 | Off needs about twice the processor |
| The app's own threads on the slow cores | before 0.4.37 | leaves both fast cores to SAI |
| Only the changed part of SAI's window goes to the graphics chip, not the whole 2000 × 1200 window | before 0.4.37 | about 3 ms a frame less |
| winhandler no longer looks for SAI's window 10 times a second | before 0.4.37 | together with the previous row, clearly less processor |
| Front buffer (*Screen drawing*): the picture goes straight to the screen instead of waiting in Android's queue | 0.4.29 | the ink shows sooner |
| Our wintab32.dll answers SAI's window-property lookups itself and filters messages without a Wine hook | 0.5.0 | SAI's main thread −21 %, wineserver −33 %, whole app −7 % |
| Our DLL's pen thread sleeps when the pen is idle | 0.4.39 | idle: whole app 29 % → 21 % of a core |
| *Faster ink*: SAI's finished picture leaves Wine at once, and with the front buffer it is drawn when it arrives, not at the next refresh | 0.7.5 | the ink about 10 ms sooner on the glass (typically 56 instead of 66 ms behind the pen, 240 fps video, 32 lines, Galaxy Tab S6 Lite); more frames are drawn while the pen moves |
| *Faster ink*, its second switch: the pen's points go to SAI as they are measured, not together once per refresh, and the newest one no longer waits in the DLL; the cursor stays at one move per refresh | 0.7.5 | calculated: SAI's newest point 9 to 10 ms fresher at 60 Hz, 4 to 6 ms at 120 Hz; not measured on a tablet yet. SAI is woken for every point: more work on a slow tablet |
| Two-finger zoom: steps that go together are one message to SAI, so SAI draws its canvas once and not twice, and the next step goes when SAI has drawn the last one, not after 40 ms without a change in any window | 0.7.5 | a step every 56 to 62 ms instead of 113 to 141 ms (Galaxy Tab S6 Lite, 0.7.5-pretest15) |
| Front buffer copies only the changed piece of the screen (no stripes from the brush circle on slow graphics chips) | 0.7.5 | makes Front buffer usable on weak devices |

## SAI's start

From "Open SAI" until Pen's cover goes, Galaxy Tab S6 Lite (2022), 453 brush files, 2026-12-25:

| | Seconds |
|---|---|
| as it was (`debug.saipen.start_help 0`) | 23.8 and 24.8 |
| with `saistart.dll` (0.7.5-pretest4) | 13.3, 12.0 and 11.7 |
| the same, measured again (0.7.5-pretest6, `debug.saipen.wine_without 0`) | 12.3, 12.3 and 11.8 |
| and without three of Wine's programs (0.7.5-pretest6) | 10.4, 10.3 and 10.5 |
| the same, measured again (0.7.5-pretest10, `debug.saipen.wine_windows 0`) | 10.9, 10.3, 10.2 and 10.5 |
| and Wine asks less about SAI's small windows (0.7.5-pretest10) | 9.9, 9.9, 9.7 and 9.6 |
| the same, measured again (0.7.5-pretest11, `debug.saipen.start_help 3`) | 9.9, 9.4, 9.9 and 10.1 |
| and the folders with shapes and papers are listed ahead (0.7.5-pretest11) | 8.7, 9.3, 9.0 and 8.6 |
| and Android is told only of new drawings (0.7.5-pretest12) | 8.7, 8.5, 8.7 and 8.8 |
| and a quick look into `system.reg` (0.7.5-pretest13) | 8.5, 8.5 and 8.8 |

Rows 3 and 4 were measured in turns, one start each way after the other, and so were rows 5 and 6, and
7 and 8 (2026-12-26). Rows 9 and 10 were measured after them, not in turns. The first start after an
update is slower (10.1, 9.6 and 10.3 s) and is left out.

| Change | Since | Gain |
|---|---|---|
| Pen reads the small files beside the brush shapes and answers SAI's 1356 questions about them. SAI had asked for each file three times, one after another | 0.7.5 | most of it: about 10 s with 450 brush files. With few files of one's own there is less to gain |
| SAI's own notes about its windows stay inside SAI: 20,000 of 21,600 questions no longer go to wineserver | 0.7.5 | not measured on its own |
| The cover goes when SAI says it has nothing left to do, not after a guess | 0.7.5 | not measured on its own |
| Three of Wine's programs that SAI does not use stay out: the start menu builder, the game controller driver, `start.exe` (`WineParts`) | 0.7.5 | 1.7 s. Each left out on its own, one start each, until SAI's window is there: the menu builder about 0.9 s, `start.exe` 0.5 s, the controller driver 0.4 s |
| Wine asks its server up to five things less after each move of one of SAI's 600 small windows (`WineWindows`) | 0.7.5 | 0.7 s, from 10.5 to 9.8 s (four starts each way). SAI's screen is the same to the pixel in all eight. To compare: `debug.saipen.wine_windows 0` |
| SAI lists 2200 brush shapes and papers while it starts, the largest folder twice, and waited about a second for Android's shared storage. `saistart.dll` has Wine list them ahead, while SAI does other things | 0.7.5 | 0.9 s, from 9.8 to 8.9 s (four starts each way). SAI's screen is the same but for its bar for the full storage. To compare: `debug.saipen.start_help 3` |
| Android is told only of new and changed drawings. It was told of all 663 again whenever Pen's start screen came up, and three times when SAI closed, and was still at it when SAI started | 0.7.5 | about 0.2 s, all of it before SAI's window; more after a start right behind the last one. Not measured in turns |
| Pen looks only at the three sections of Wine's `system.reg` it may change, not at all 3 MB (`SystemReg`) | 0.7.5 | 0.12 s: that step takes 0.06 s instead of 0.18 s (three and four starts, from the log's line "before Wine"). Too little to see in the whole start |
| Wine finds its time zone at once: a copy of the one it always takes, the 50th of 139, is first in the list (`WineTimeZone`). And Wine's desktop program and `winhandler.exe`, which never write a letter, start without fonts (`WineFonts`). SAI has all its fonts | 0.7.5 | 0.36 s for both, from 8.31 to 7.95 s, counted from Wine's begin (three starts each way, in turns, 0.7.5-pretest14). SAI's screen is the same to the pixel. To compare: `debug.saipen.wine_zone 0`, `debug.saipen.wine_fonts 0` |
| Box64 keeps the ARM code it made of Wine's files, and the next start reads it instead of making it again (`CodeCache`, in the container's `.cache/box64`). The first five starts after an update fill it, later ones only read | 0.7.5 | 0.7 s with the row below, from the tap on Start: 7.7 instead of 8.4 s (7.63, 7.85, 7.54, 7.70 and 8.42, 8.42, 8.38, 8.26, in turns, 0.7.5-pretest15). The first start after an update is slower (10.5 s, once). SAI's own program cannot be kept: its file is laid out in a way Box64 does not take. To compare: `debug.saipen.code_cache 0` |
| Pen does its work before Wine side by side: the licence search, the fonts for SAI's Text tool; it remembers SAI's list of sizes, and writes no Winlator start menu | 0.7.5 | Wine begins about 0.4 s after the tap, not 0.55 to 0.65 s. Both ways in the row above have it |

What was left in 0.7.5-pretest14: about 4.7 s until SAI's window is there, 4 s for what SAI reads and its panels.
0.7.5-pretest17, the last test build: 8.1 s on average (7.5 to 8.7 s, six starts), 10.7 s for the first start after the update.
In 0.7.5-pretest15 Pen's own work before Wine is 0.11 to 0.16 s, the most of it `system.reg` (0.07 to 0.12 s).

## What did not help

| Tried | Result |
|---|---|
| Box64 flags: `SAFEFLAGS=0`, `AVX=0`, `CALLRET=2`, `DYNACACHE=1` | SAI's processor time while drawing the same within 2 %. `DYNACACHE` does help SAI's start (above) |
| `WINE_CPU_TOPOLOGY` | not in the Wine version SAI Pen uses |
| Each of SAI's two heavy threads pinned to its own fast core | no gain |
| The app's threads moved to the slow cores (an earlier variant) | frames took longer |
| Android performance hints (ADPF) | not supported on the test tablet |
| Higher priority for SAI | a few ms at most, not proven |
| Timelapse off | 0–7 %, within noise: the timelapse is not the cause |
| Samsung Game Booster, heat | not limiting: the fast cores ran at full speed |
| Fewer cursor moves while drawing | no processor saved, and it would look worse: dropped |
| A temporary "wet ink" line under the pen | rejected: it cannot match SAI's brushes, colours and textures |

## Wine on ARM (Arm64EC + FEX), tried 2026-11-28

In SAI Pen all of Wine, wineserver included, is x86-64 code translated by Box64. Some other Winlator
builds run Wine itself natively on ARM (Arm64EC) and translate only the Windows program, with FEX
instead of Box64. If that were faster, SAI Pen could move to it.

Test: Winlator Bionic (a Winlator fork) with Proton 11.0 arm64ec and FEX 2611, SAI only on the two
fast cores, SAI Pen's wintab32.dll for pressure (it needed `WINEDLLOVERRIDES=wintab32=n,b` and the
X11 display server) and a small script that sent the pen samples to the DLL. Then one minute of
drawing by hand with the same brush (Brush, size 300, 1024 × 1024 canvas), compared with SAI Pen
0.5.2 on **Standard** screen drawing (no front buffer):

| | SAI's processor time per minute | Whole app per minute | To the eye |
|---|---|---|---|
| Wine on ARM + FEX | 10.4 core-seconds | 27.6 core-seconds | much slower |
| SAI Pen 0.5.2 (Wine x86-64 + Box64) | 11.7 core-seconds | 22.0 core-seconds | as usual |

- SAI's own brush costs about the same under FEX as under Box64.
- The whole app costs more there, although Wine runs natively: its way of putting the picture on
  the screen is heavier than SAI Pen's.
- It looked much slower. So moving SAI Pen to Arm64EC + FEX would not bring the ink closer to the
  pen. **Not pursued.** It may be worth another look with a later FEX.

## What is left

- **A profile** of where SAI's brush time goes (a profileable build with Box64's perf map and
  `simpleperf`). Never done yet. If part of it is Wine code inside SAI or Box64's own overhead,
  that can be changed; SAI's own code cannot.
- **Newer Box64.** The Box64 authors plan faster SSE translation on ARM64 for a later release.
- **wineserver built natively for ARM** in place of the translated one: maybe 6–9 % less processor
  in total, but hardly any change under the pen.
- After that, the limit is the device: more fast cores and a faster processor lag less.

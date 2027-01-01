# How SAI Pen for Android works

SAI Pen runs PaintTool SAI Ver.2, a Windows program, on an Android tablet or phone, with the S Pen
as a real pen: the cursor sits under the tip, touching draws, and pressure reaches SAI.

## The parts, from the pen to SAI

```
 S Pen on the glass
   │  Android MotionEvent: x, y, pressure, tool type STYLUS, batched samples
   ▼
 TouchpadView (Winlator's touch view, patched)
   │  PenInput: the pen is a pen, not a finger
   ├─────────────► Winlator's X server: cursor under the tip, left button held while touching
   │                 │ X11 protocol
   │                 ▼
   │               Wine (x11 driver, wineserver) ──► SAI: mouse moves and the click that starts a stroke
   │
   └─ PenSampleSender: every sample as a text line over UDP to 127.0.0.1:47800
                     │
                     ▼
                   our wintab32.dll, loaded inside SAI ──► SAI: WinTab packets with x, y and pressure
```

Everything right of Android runs in one Android app: Winlator's X server and renderer are Java
and native code of the app; Wine and SAI are x86-64 Linux and Windows code, run by the Box64
emulator as child processes of the app. All of them share the app's network namespace, which is
why a loopback datagram from the app reaches the DLL inside SAI.

### The pen (`src/main/java/com/winlator/saipen/PenInput.java`)

- A `TOOL_TYPE_STYLUS` or `TOOL_TYPE_ERASER` pointer takes the pen path; fingers keep theirs.
- Pen down: cursor to the tip, then the sample, then the left button (the S Pen's side button
  held at touch-down gives the right button instead, without ink).
- Every sample goes to the DLL, including the ones Android batched into one event, so a quick
  stroke keeps its whole pressure curve.
- While the pen touches, its samples come as they are measured, not once per screen refresh
  (`requestUnbufferedDispatch`; *Faster ink*'s second switch turns this off).
- The Windows cursor moves once per screen refresh, to the newest sample. Each cursor move travels
  the X server, Wine and SAI, emulated; SAI takes the stroke's points from the DLL anyway.
- Hovering (pen near the glass) moves the cursor and sends pressure 0, repeated every 50 ms while
  the pen is still, or SAI loses its brush cursor.

### Fingers (`TwoFingerGesture.java`, patched `TouchpadView`)

- One finger: the cursor jumps under it; a tap clicks there.
- Two fingers moving: the canvas scrolls in any direction. A control line `S <dx> <dy>` goes to
  the DLL for every 100 px, and it presses SAI's own Scroll View keys, the arrows.
- Two fingers spreading or pinching: SAI's own zoom, at the point where the pinch began, with the
  DLL's control line `Z <steps>` (the one the Mac trackpad's pinch uses). One step per SAI zoom
  step (x1.19). SAI redraws its whole canvas after every zoom message, emulated, so steps that
  pile up go together, in one message, and the next ones go the moment SAI has drawn the last: the
  DLL counts the canvases it sees reach SAI's window, in a page of memory it shares with the app
  (`ZoomSignal.java`, `ZoomPacer.java`; "THE INK PAGE" in `wintab_core.h`). Scaling the picture on
  the tablet instead (0.3.0) scaled the whole window, panels too: only SAI knows where its canvas
  is.
- Two fingers turning: SAI's own rotation, Alt+Space and a drag. SAI turns the canvas around the
  middle of its window, by as much as the cursor goes around that middle (seen with SAI under Wine
  on a Mac, 2026-12-31), so the cursor goes on a circle around it. `winhandler.exe` says where that
  window is (`CANVAS_AT`), asked as two fingers land. Up to 0.7.9-pretest1 the circle was around
  the fingers, and away from the middle the canvas turned too little or the other way.
- A two-finger gesture is a scroll, a zoom or a turn: what the fingers do most. No hand does only
  one of them, so nothing is decided before they have gone 30 px, and up to 90 px if nothing is
  clearly ahead. A turn counts both
  fingertips, as a pinch does: up to 0.7.8 it counted one, and turning was hard to start. How much
  each of the three counts, and how long the fingers are watched, can be set in percent (Gestures,
  "How easily each one starts"). Both fingers are looked at together, once per touch event: one
  after the other, a quick scroll was a pinch for a moment.
- It can change to another of the three while the fingers are down (`lookAgain`). Either the first
  was a wrong start: then what little it had done is taken back. Or it was meant: then it stays,
  and the next goes on from there. SAI does one at a time and takes no zoom or key while a drag is
  held, so the first is ended before the next begins, and that one waits until SAI is ready. After
  a drag, zooms and moves go as a mouse's wheel and arrow keys: a line to the DLL would overtake
  the drag's end. "If your fingers go on to do something else" can switch the changing off.
- "Feel", "As up to 0.7.8" hands the whole gesture to the code of 0.7.8 (`TwoFingerGesture078.java`),
  kept as it was for whoever likes that better.
- Each of the three can go another way, or be off (Gestures, "Two fingers"; `TwoFingerWays.java`):
  for whom the standard way is slow or does nothing. The pinch log and Report a problem name the
  ways in use.

### The wire to the DLL (`PenWire.java`, `PenSampleSender.java`)

One UDP datagram per sample, the same text line the Mac helper sends:
`seq p x y w h ev tx n evok`. `p` is 0 for hover and 1..4095 while touching; `x/w`, `y/h` are
the point as a fraction of the Windows desktop with y counted up. The DLL is told the full scale
(4095) through `C:\wt_pmax.txt`. The address is `127.0.0.1` written out: on Android
`InetAddress.getLoopbackAddress()` is `::1`, which the DLL (IPv4 only) never hears.

`tests/fixtures/android-pen-wire.txt` pins the format on both sides: a JVM test checks the app
writes these exact lines, a C test checks the DLL's own parser reads them back.

## What the emulator runs with

| | Value | Where it comes from |
|---|---|---|
| Base | Winlator 11.2, commit `ecd5ab2` | `UPSTREAM` |
| Wine | 10.10, x86-64 | Winlator's `rootfs.tzst` |
| x86 emulator | Box64 0.4.4 with one rule of ours (below), preset Performance | Winlator default (`Box64Preset.DEFAULT`) |
| Box64 preset in numbers | `SAFEFLAGS=1 FASTNAN=1 FASTROUND=1 X87DOUBLE=0 BIGBLOCK=3 STRONGMEM=0 FORWARD=512 CALLRET=1 WAIT=1 NATIVEFLAGS=1 WEAKBARRIER=2` | `Box64PresetManager` |
| Wine screen | the whole display's proportions; 720, 900, 1200 (on a display of 1400 lines or more) or the display's own height (default), chosen as Sharpness on the app's screen (1500x900 on the Galaxy Tab S6 Lite) | `SaiLocator.wineScreenSize`, set at every start |
| Wine desktop | `nogui`: no taskbar, no Start menu | Winlator, for a session started with a program |
| Wine's own programs | without the start menu builder, the game controller driver and `start.exe` | `WineParts`, set at every start |
| Drives | `S:` SAI's folder, `D:` Download, `E:` the app's own storage | `SaiLocator.drives` |
| Graphics | Winlator's choice for the device (Turnip on Adreno); SAI draws with GDI, not 3D | container |
| CPU cores | all | container |
| `WINEDEBUG` | `-all` (Wine's log off) | Winlator |

Before every session (`SaiPenSetup`, launcher):

- `wintab32.dll` from the APK goes to `C:\windows\system32\` and
  `HKCU\Software\Wine\DllOverrides` gets `wintab32=native,builtin`, so Wine loads ours, not its own;
- `C:\wt_pmax.txt` says 4095;
- four places in Wine's `ntdll.so` are changed once (`WineLookup`). Wine read a whole folder again
  for every file name that is not in it, and SAI's Open window asks for `desktop.ini` once per
  entry: 16 s of waiting with 235 drawings. Android's shared storage ignores letter case for
  Latin names by itself, so for those the second look is skipped; Russian, Japanese and short
  (`~1`) names are looked for as before. Another build of Wine is left alone;
- `saistart.dll` goes to `C:\windows\system32\`, and a page Pen shares with it, `C:\saipen_start.bin`,
  is made anew (`StartHelp`). While Wine starts, Pen reads the small `.ini` files beside the person's
  brush shapes (`BrushFiles`): SAI opens each of them three times at every start and looks for a
  section that is hardly ever there, 10 s with 450 of them on a Galaxy Tab S6 Lite.
  `winhandler.exe` brings the DLL into SAI with a Windows hook, before SAI's first window. Inside, it
  answers those questions from Pen's list, has Wine list the folders with shapes and papers while SAI
  still does other things (SAI lists 2200 files, one folder after another, and Android's shared storage
  takes a second for it), keeps SAI's own notes about its windows (SAI asks Wine
  for them some 20,000 times while it builds its panels) and says when SAI has nothing left to do,
  which lifts the cover (`SaiStartup`). If SAI stops with an error in such a start, Pen starts it the
  old way from then on. If SAI does not come up twice in a row, the next start is the old way, and it
  stays so if only that works;
- three of Wine's programs SAI has no use for stay out of the start (`WineParts`):
  `winemenubuilder.exe` (Linux start menus) and the game controller driver `winebus.sys` by their
  entries in `system.reg`, `start.exe` by starting Wine's desktop program with its full name. Buttons
  people draw with do not need that driver: Android gives them to Pen, and Pen presses the keys in SAI.
  A program other than SAI, started from Winlator's screens, gets all three.
  Wine as it was: `adb shell setprop debug.saipen.wine_without 0`;
- six places in Wine's `win32u.so` are changed (`WineWindows`): after every move of a window Wine
  asked wineserver five things it needs only for windows on the desktop or for ones that can be
  seen, and SAI moves some 600 small ones, most of them hidden, before it shows its panels. A start
  the old way, and any program other than SAI, gets Wine's own file back; another build of Wine is
  left alone. Wine as it was: `adb shell setprop debug.saipen.wine_windows 0`;
- Wine's list of time zones gets a copy of the zone Wine always takes, in first place, so no program
  searches the list (`WineTimeZone`); Wine's desktop program and `winhandler.exe` start without fonts,
  SAI has them all (`WineFonts`). A start the old way has neither. Wine as it was:
  `adb shell setprop debug.saipen.wine_zone 0` and `debug.saipen.wine_fonts 0`;
- Box64 in the APK is Winlator's with one addition (`box64/spin-wait.c`): in a block of code with the
  `PAUSE` instruction, which is how x86 programs wait for another thread, every read has a barrier
  before and after it. SAI's drawing threads wait for each other that way, and since SAI 2026.10.19 an ARM
  processor could let one go on with an old value: it waited for good, and SAI was frozen (issues #12
  and #21; likely the cause, not proven). `box64/freeze-test/run.sh` shows it on a device with a small
  program of our own. On a Galaxy Tab S6 Lite, 4 threads: Winlator's Box64 freezes several times in
  10 s, ours never. Nothing in Pen writes to SAI: not to its files, its code or its memory. Where `wintab32.dll` and
  `saistart.dll` answer one of Windows' functions first, they change Wine's function, in memory
  (`wine_redirect.h`); SAI calls the same address as before. `tests/wine/run.sh` compares every byte of
  a stand-in for SAI before and after. If a Wine begins a function in a way our DLLs do not know, that
  function is left alone and only that help is off;
  THE TRAP: Winlator unpacks Box64 only when its version number changes. So ours is noted as
  `0.4.4+spin-wait` (`FreezeFix`), and is unpacked beside the old one, which it replaces when it is whole;
- Box64 keeps the ARM code it made of Wine's files in the container's `.cache/box64` (`CodeCache`).
  THE TRAP: Box64 knows a file again only by its size, so Pen empties the folder itself when Pen, SAI,
  Box64 or one of Wine's files is another one than before, or when SAI did not come up. The first five
  starts fill it, later ones only read. Without it: `adb shell setprop debug.saipen.code_cache 0`;
- a file of SAI's thumbnail store whose sector size is 0 is removed (`ThumbCache`): SAI cannot read
  it, never repairs it and says "Internal state incoherence has occurred" at every Open;
- a SAI licence certificate (`sai*.slc` in Downloads or SAI's folder, or one picked on the screen)
  goes to `C:\users\xuser\Documents\SYSTEMAX Software Development\SAIv2`, where SAI Ver.2 reads it;
- `C:\users\xuser\SAI Drawings` and `C:\users\xuser\Downloads` become links to the tablet's
  `Documents/SAI Drawings` and `Download` (`PrefixLinks`). SAI's save dialog opens in
  `C:\users\xuser`, which is inside the app, out of reach of Android's file managers. SAI2's own
  file browser ("Always Use FileViewer") starts there and keeps its last folder in SAI's
  encrypted settings, so it cannot be pointed at SAI Drawings; Wine's remembered folder
  (`ComDlg32\LastVisitedMRU`) only reaches Windows' standard dialog;
- drawings (SAI's file types) lying right in `C:\users\xuser`, `Desktop`, `Documents`,
  `Pictures` (and `SAI Drawings` or `Downloads` if they are real folders, not links) move to
  `Documents/SAI Drawings` (`DeviceDrawings`), nothing left in their place; also done when SAI's
  process has gone (`SaiSession`). A taken name gives `name (2)`, nothing on the device is
  overwritten. A link to the single file was tried: SAI opened through it but could not save
  again ("Invalid parameter"), while saving into the linked folder works; such links are removed;
- `C:\users\xuser\Documents\SYSTEMAX Software Development\SAIv2\settings` (brushes, textures,
  presets) becomes a link to the same path under the tablet's `Documents`, so a PC's settings
  folder can be copied in. A folder SAI filled inside the app before 0.4.21 is copied out first
  and kept as `SAIv2\settings-inside-the-app`; a folder already on the tablet wins
  (`PrefixLinks.moveIntoAndLink`). The licence stays inside the app. SAI Pen's screen links it
  too (`SaiPenSetup.linkSettings`) before it counts what SAI has or adds to it: `BrushImport`
  sorts a pack's `.bmp`/`.ini` files into SAI's folders by their folder names, and swaps in a
  whole settings folder (the one with `settings2.ssd`) with the old one kept beside it.

## Starting

`SaiLauncherActivity` is the only screen.

1. First run: files permission, then Winlator unpacks Wine (`RootFSInstaller`), then one Wine
   container is made.
2. SAI is looked for on the device: a folder with `sai2.exe`, `sai2.ini` and `init` (Download,
   Telegram's folders, Documents, `Android/media`). A `sai2*.zip` can be unpacked from the screen.
3. When SAI is found, opening the app starts SAI right away (`XServerDisplayActivity` with
   `exec_path`). The very first time without a SAI licence it asks once: choose the file, open
   the SYSTEMAX site, or later. The screen shows only when something is missing, and after SAI
   exits.
4. "Starting SAI" covers the session until SAI's window is up and has stopped drawing
   (`SaiStartup`, `StartupCover`), never longer than 12 s after the window appears. Its bar
   fills by an estimate (to 80 % until SAI's window, then to 100 %) and it says what is happening
   and for how many seconds.

While SAI runs, Winlator's menu (the back gesture) has "SAI Pen: licence and settings", which
closes SAI and opens the app's screen. Winlator's own screens (containers, settings) stay behind
the small "Winlator settings" link there.

## Building

`build.sh` clones Winlator at `UPSTREAM`, applies `patches/winlator.patch`, adds `src/` and
the DLL, and builds with Gradle.

The package name is `sai.penpress` on purpose: exactly as long as `com.winlator`. Winlator's
prebuilt Linux files have `/data/data/com.winlator/` compiled into about 170 binaries (the dynamic
loader, libc, Wine, Box64). `tools/rewrite_tar.py` rewrites that path byte for byte inside the
archives, which only works when the new path has the same length. `build.sh` checks that nothing
of the old path is left.

`build.sh` also compiles `box64/spin-wait.c` with the NDK, and `tools/box64_spin_wait.py` puts it into the
empty bytes behind Box64's own code. It takes only the exact Box64 it was written for (SHA-256): with a
new Winlator, look at "THE TRAP" in that file first.

## When something is wrong

| File (inside Wine) | Written by | Says |
|---|---|---|
| `C:\wt_status.txt` | the DLL, every second | its build, `open=1` once SAI opened the tablet, `recv=` samples received, `ctxopts=` how SAI asked for the tablet (4: its Ver.1 Compatible Method) |
| `C:\saipen_status.txt` | the app, every second | `sent=` samples sent, `failed=` and the last send error |
| `C:\saipen_stuck.txt` | `winhandler.exe`, once a SAI does not answer, and again when "Close SAI" is chosen | in whose code its busiest thread was: SAI's (only its name, `sai2.exe`), or a place in Wine or in Pen's own DLLs, and which of those called |

`sent` growing while `recv` stays 0 means the samples do not reach the DLL; `recv` growing
without pressure in SAI means the problem is further on, in SAI.

When SAI stops answering (`StuckSai`: once it has loaded, one of its threads at a whole core for
30 s, and no touch of the pen shows), `FreezeLog` writes what goes on inside it to `files/saipen-freezes.txt`: which
thread it is, whether the others wait for a core, what the pen and the timelapse are doing. The
last ten are in "Report a problem". Nothing of it runs while SAI draws.

Over USB (`adb`, the APK is debuggable):

```bash
adb shell run-as sai.penpress cat files/rootfs/home/xuser-1/.wine/drive_c/wt_status.txt
```

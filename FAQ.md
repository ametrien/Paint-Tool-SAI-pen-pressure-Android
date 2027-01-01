# Pen: FAQ

[← Pen](README.md) · [Guide](GUIDE.md) · [FAQ](FAQ.md) · [Devices](DEVICES.md) · [For developers](DEVELOPERS.md)

<sub>[Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md): the most important parts</sub>

Questions people asked on Reddit, by topic. Tap a question to open it. **Please look here before
you ask me:** if the answer is already here, I won't reply. Your browser's *Find in
page* helps (search for "right-click", "scaling", "Wacom"…).

[Before you install](#before-you-install) ·
[Licence and SAI versions](#licence-and-sai-versions) ·
[Lag and speed](#lag-and-speed) ·
[Pen, fingers and keyboard](#pen-fingers-and-keyboard) ·
[When SAI misbehaves](#when-sai-misbehaves) ·
[Drawings, brushes and files](#drawings-brushes-and-files) ·
[Language, look and settings](#language-look-and-settings) ·
[Reporting a problem](#reporting-a-problem)

## Before you install

<details>
<summary><b>Will it work on my tablet or pen?</b></summary>

Made and tested for the **Samsung S Pen**. Users also run it on Huawei, Huion, Lenovo, Ugee, Wacom, Xiaomi and
XP-Pen devices ([Tested on](DEVICES.md#tested-on)). Any pen that gives Android its pressure should work: you can
[check a pen in a minute](DEVICES.md#check-a-pen-in-a-minute-without-sai), even in a shop. Passive styluses
(rubber or disc tips) have no pressure. More in [Which devices and pens](DEVICES.md#which-devices-and-pens).

**Quickest answer:** pick your device on [Will it work on my device?](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/), in English, 日本語,
Русский or 中文.

</details>

<details>
<summary><b>The APK won't install</b></summary>

Android only installs apps from outside the Play Store after you allow it: it asks once for your
browser or file manager (Settings > Apps > Special access > **Install unknown apps**). Download
only `SAI-Pen-<version>.apk`, not the `sources.tar`. Pen is not in Google Play: every version
is a [GitHub release](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases).

</details>

<details>
<summary><b>iPad? Mac? Linux?</b></summary>

- **Mac:** yes, [SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix).
- **iPad:** sadly no. iPad apps may not make code while they run (JIT), and a Windows program
  needs that to run fast enough for painting on an ARM chip. Outside the App Store everyone would
  have to sign the app themselves, again every 7 days with a free Apple ID.
- **Linux:** not this project.

</details>

<details>
<summary><b>Does Pen send anything anywhere?</b></summary>

No. Nothing leaves the device: Pen never sends your files or your licence anywhere.

</details>

<details>
<summary><b>Is the APK safe? A virus scanner flagged it</b></summary>

A good question to ask. I'm a software engineer and suspicious of anything I download myself, so
here is how you can check Pen without taking my word for it.

**It's open source.** Everything in the APK is built from the code in this repository and the parts
listed in [THIRD_PARTY.md](THIRD_PARTY.md), and every release has its source archive next to the APK.

**VirusTotal** checks a file with about 60 antivirus scanners. This is the check of an older version, [Pen 0.7.2](https://www.virustotal.com/gui/file/13699707ec3883494e337ed9150951eb9ebc97b3806f4ca5f9faba29bd749293/detection). 60 of 62
found nothing, among them Microsoft, ESET, Malwarebytes, Symantec and Avast Mobile. Two warn, and both
are false alarms that apps like this one usually get:

- **Bitdefender: `Android.Riskware.Repack`.** "Repack" means a changed copy of another app, signed by
  someone else. That's true: Pen is built on Winlator. Bitdefender counts it as an unwanted program
  (PUA), not as malware.
- **Tamiza: `ML:Win64/Generic.T5`.** "ML" means machine learning: a guess from how a file looks, not a
  known virus. "Win64" means a 64-bit Windows file. To run SAI, Pen carries Wine and its Windows files
  (`.exe`, `.dll`). No other scanner agrees.

VirusTotal also checks every file inside the APK. In the 0.7.1 check only one of them got warnings: our
own `winhandler.exe`, from 3 scanners.

**Why is there a Windows `.exe` in an Android app?** SAI is a Windows program, running inside Wine.
Pen itself is an Android app and can't reach into Windows: only a program running inside Wine can
start SAI, find its windows or press a key in it. `winhandler.exe` is that helper. Pen tells it what
to do, and it:

- starts SAI, and tells Pen when Wine is ready;
- closes SAI the way its red ✕ does, so SAI still asks to save (the red **Exit SAI2** in Pen);
- brings SAI's window back when it was minimized or slid off the screen (**Bring SAI back**);
- types what you write on Android's keyboard into SAI, including Japanese and other languages;
- passes text you copied on Android to SAI's clipboard;
- lists Wine's programs and chooses which processor cores SAI runs on (so SAI doesn't freeze the
  device when it gets stuck);
- opens a link that SAI opens (like its help pages) in Android's browser.

It talks to Pen only over the device's own loopback address (127.0.0.1), never the internet.
Winlator, which Pen is built on, ships a `winhandler.exe` without published source. Pen replaces it
with its own, written from scratch, so every program in the APK has its source: the
[`winhandler/`](winhandler) folder.

Listing programs, typing keys, closing programs and changing their processor cores is exactly what a scanner's
guesswork looks for in a small unsigned `.exe`, because malware does those things too. Here it's how
Pen works SAI for you.

**The source of our Windows files in the APK:**

- `winhandler.exe`: [`winhandler/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/winhandler) in this repository. It is compiled from that code at every build.
- `saistart.dll`: [`saistart/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/saistart) in this repository, compiled the same way. It makes SAI
  start faster: `winhandler.exe` brings it into SAI, where it answers questions SAI otherwise asks
  Wine thousands of times.
- `wintab32.dll`, the core of the project. Wine on Android gets no pen pressure on its own, so
  without this DLL SAI would draw every line at the same strength. Its source: [`wintab-src/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix/tree/main/wintab-src) in the Mac version of
  this project. The DLL there may differ slightly from the one in the APK: the exact source of each
  release's DLL is in that release's `sources.tar`, under `wintab-src/`.

**Is your APK the real one?** Download it only from [Releases](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases). Its signing certificate
(SHA-256) is:

`e7beb526bb86b05b0dedf131e0191b42e18a66c2ebaad9b9806d598ce0791e61`

Apps like AppVerifier, or `apksigner verify --print-certs`, show it. Android only installs an update
over Pen when it has the same certificate, so a changed copy can't replace yours unnoticed.

</details>

## Licence and SAI versions

<details>
<summary><b>SAI says my licence certificate is wrong. Do I have to buy SAI again?</b></summary>

No. A certificate is made for one System ID, and SAI on the device has its own, so the `.slc`
from your PC does not work here. Make a new one for the device's System ID with the licence you
already have, for free: [Your SAI licence](GUIDE.md#your-sai-licence).

</details>

<details>
<summary><b>SAI crashes or doesn't start (for example after adding the licence)</b></summary>

Check which SAI you have: its title bar shows it, like *PaintTool SAI Ver.2 (64bit)
Alpha.2026.10.19*.

- **32bit SAI:** use the **64bit** one. 32bit Windows programs are much harder to run on an
  Android device, and a user reported that the 32bit SAI didn't start properly.
- **A build from before 2026:** use a 2026 build. Older ones start but draw without pressure.

See [SAI versions](DEVICES.md#sai-versions).

</details>

<details>
<summary><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a><b>I downloaded a newer SAI, but Pen still opens the old one</b></summary>

Since 0.7.7 Pen tells you on its start screen when a newer SAI2 lies beside the one in use, also
one still in its zip: one tap changes to it. Otherwise Pen stays with the SAI it found first.
To change by hand:

Unzip the new SAI (the whole folder), then on Pen's screen tap **Change SAI2…**: it lists
every SAI on the device, newest first, with the one in use marked. Tap the one you want, or
**Choose the folder myself…** at the end of the list. Your brushes, settings and licence stay.

</details>

## Lag and speed

<details>
<summary><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><b>Why is there lag, and how do I reduce it?</b></summary>

**Why.** SAI is a Windows program for PC processors, and your device has a different kind of
processor (ARM). So Pen runs it through Wine, which stands in for Windows, and Box64, which
translates SAI's code for your processor while it runs. On top of that, every picture SAI draws
goes through a virtual screen before it reaches yours. Each step costs a little time, so a
stroke can't feel as instant as on a PC. How much you notice depends on the device: a newer,
faster processor and more RAM lag less.

**How to reduce it.** Some things you can try:

- **Since 0.4.35:** SAI sees only the device's fast cores (*Speed > Cores SAI2 sees*), set
  by itself. Keep it on the recommended number, and keep **Drawing** under *Fast cores*.
  Why: at the end of this answer.
- **Since 0.4.29:** try **Screen drawing** under **Speed** on Pen's screen: **Front buffer** or **Front buffer
  while drawing**. SAI's picture then goes straight onto the screen instead of waiting in Android's
  queue, so the ink comes sooner. If the picture flickers, jumps or tears on your device, go back to
  **Standard** (the default since 0.4.30). The same if bits of the brush circle stay on the screen
  while the pen hovers (with a big brush, pieces of the old circles are left around the new one):
  on a Galaxy Tab S6 Lite this showed only with the front buffer, and **Standard** made it go away.
  Since 0.5.5 the front buffer copies only the changed piece of the screen, and far less of the
  circle is left behind there.
  It is a trade-off: much sooner ink, some lag and glitches when you drag or scroll. Two short
  clips of both sides are in [the guide](GUIDE.md#good-to-know-on-the-first-day). I use it
  myself; if it bothers you, **Standard** is fine.
- Open **Good to draw** on Pen's start screen: it shows what may slow SAI down right now (memory,
  battery saver, heat, storage) and what helps.
- Try a lower **Screen sharpness** under **Speed** before you tap **Start SAI2**. In theory,
  fewer pixels to draw means faster strokes. In my experience it doesn't change much, but it's
  still worth a try on your device. If everything gets too big, pick another
  **SAI2's UI size** under **Start SAI2**.
- Use a smaller canvas with fewer layers.
- Close other apps before drawing, so that SAI has more RAM.
- Use lighter brushes. The ones with texture or blending are the heaviest, and the plain round
  brush is the lightest (see the next question).

If one thing lags much more than the rest, like a certain brush or zooming, please say which in
[Reporting a problem](#reporting-a-problem).

What has been tried to make SAI faster, what helped and what did not (Box64 flags, cores, Wine on
ARM): [SPEED.md](SPEED.md).

<details>
<summary>Why SAI sees only the fast cores (since 0.4.35)</summary>

SAI splits each
stroke into one piece per processor it sees. By default Pen now shows SAI as many as the
device has fast cores (at least 2), so every piece can run on a fast one. On a Galaxy Tab S6
Lite, SAI needed about 30% less of the processor for the same strokes, and the slowest strokes
caught up with the pen sooner. On a Galaxy Tab S9 FE+, a user said the brushes that used to lag
work much better since then. Nothing changes in how SAI looks or draws.

You can change it under **Speed > Cores SAI2 sees** on Pen's screen, which shows the
device's cores (green fast, yellow slower): another number, or **All** for every core, as before.

<details>
<summary>SAI's own setting, and Pen 0.4.34 or older</summary>

SAI has the same setting itself: **Other > Options > Environment**, *CPU Cores Assignment* **C**
and *Number of CPU Cores Used*. Use one or the other: with Pen 0.4.35 or newer, leave SAI's
own setting on **A** (its default).

With 0.4.34 or older, set it in SAI: choose **C**, set the number of **fast** cores your device
has (at least 2; search the web for your processor and "cores", the Galaxy Tab S6 Lite (2022) has 2, the 2020 model 4),
press **OK** and restart SAI. Keep **Drawing** under *Speed > Fast cores* on
Pen's screen.

<img src="docs/images/sai-pen-fast-cores-drawing.png" width="450" alt="Pen's screen: Fast processor cores, with Drawing chosen out of Drawing, All of SAI and Off">

<img src="docs/images/sai-cpu-cores-c2.png" width="600" alt="SAI's Options, Environment: CPU Cores Assignment set to C, decrease the number of CPU cores used, with 2 of 8 cores">

</details>

</details>

</details>

<details>
<summary><b>Some brushes lag on fast strokes</b></summary>

Brushes with a shape (like Acrylic) make SAI itself do much more work for every stroke than the
round one: about twice the processor and the ink comes later. It is SAI's own brush drawing, not
something Pen adds. The round brush, smudge, transform and lasso fill don't lag.

</details>

<details>
<summary><b>Why does SAI take so long to start?</b></summary>

**Since Pen 0.7.5 it starts much faster,** so update Pen first if you have an older one. How long SAI takes to open
depends mostly on the processor. Measured from tapping **Start SAI2**
until SAI is open:

| Device | Processor | Fastest core | Before (Pen 0.5.5) | Since 0.7.5 |
|---|---|---|---|---|
| Galaxy S24 Ultra | Snapdragon 8 Gen 3 | Cortex-X4, 3.4 GHz | about 5 s | not measured yet |
| Galaxy Tab S6 Lite (2022) | Snapdragon 720G | Cortex-A76, 2.3 GHz (2 fast + 6 slow cores) | about 21 s | **about 8 s** |

The first start after an update takes a little longer.

Why it takes time (our best understanding, not measured step by step yet):

- **Almost all of the start runs on one core at a time.** Wine (the layer that runs Windows
  programs) starts its parts one after another, each waiting for the one before. That's why the
  speed of one core matters, not how many cores there are.
- **SAI's code is translated on every start.** SAI and Wine are made for PC processors (x86), and
  Box64 translates their code for your phone's or tablet's processor (ARM) while they run. Pen keeps
  what was translated of Wine for the next start. SAI's own code is translated again every time, and
  that is heavy work for a slow core.
- **Storage and RAM.** At the start Wine reads hundreds of megabytes of files. Cheaper tablets have
  slower storage (eMMC instead of UFS) and less RAM, so this takes longer too.

**To guess how fast SAI will start on your device**, look up its processor's single-core score,
for example in Geekbench 6, and compare it with the two in the table: the higher the score, the faster
the start. Only a rough guide: storage, RAM and what else is running change it a bit. The same single-core speed also decides how smoothly you draw: see
[Which device should I use](DEVICES.md#which-device-should-i-use-so-that-sai-doesnt-lag).

</details>

<details>
<summary><a id="why-is-sai-slow-after-a-restart"></a><b>Why is SAI so slow to start right after I restart my tablet?</b></summary>

Because Android is still busy starting up itself. In the first minute or so after a restart it opens many
programs of its own in the background, and SAI has to share the processor, the memory and the storage
with them. That is most likely the reason; what we measured is how long it takes, on a Galaxy Tab S6 Lite (2022):

| When SAI is opened | SAI starts in |
|---|---|
| about 1 minute after a restart | 36 to 39 s |
| 2 to 3½ minutes after a restart | about 10 s |
| any other time | about 8 s |

**What to do:** after a restart, wait 2 to 3 minutes before you open SAI. Pen's **Start SAI2** button can
also take longer to appear in that first minute. Nothing is broken, and the next starts are fast again.

These are one or two tries each on one tablet: a faster device will need less time, a slower one more.

</details>
<details>
<summary><b>Which device is fast enough, and which would you choose?</b></summary>

See [How fast is fast enough?](DEVICES.md#how-fast-is-fast-enough).

</details>

## Pen, fingers and keyboard

<details>
<summary><b>One tap with the pen counts as several clicks</b></summary>

Check SAI's pen setting: in SAI open **Options** and look at **Pen Tablet Control API**. It should
be **Use WinTab API**. With **Use WinTab API with Ver.1 Compatible Method** one tap can count as
several clicks (found by a user, thank you!). Change it back to **Use WinTab API**, then restart
SAI.

</details>

<details>
<summary><b>How do I right-click?</b></summary>

**Tap the screen with two fingers at once**, quickly and without moving them (moving two fingers
scrolls the canvas). Or press the pen's side button. The right click goes where the cursor is.
Both can be changed under **Gestures** on Pen's start screen.

</details>

<details>
<summary><b>A Wacom Intuos (or another pen tablet) plugged in by USB does nothing in SAI</b></summary>

One setting in Winlator takes the pen away from SAI. **Since 0.7.2 Pen notices this by itself:** when you tap
**Start SAI2**, touch the square with your pen, then tap **Fix it and start**.

If that didn't come up, turn on **Pen > Other devices > External pen tablet** on Pen's screen, then start SAI again.

In a Pen older than 0.7.2, untick the setting yourself:

1. Close SAI first (**File > Exit**).
2. On Pen's screen tap **More**, then **Winlator settings**.
3. Tap **☰** at the top left, then **Settings**.
4. Untick **Capture pointer on external mouse**.
5. Tap the blue **✓** at the bottom right to save.
6. Close Pen completely (swipe it away from recent apps) and open it again.

The pen then draws in SAI with pressure (a Galaxy S26 Ultra and an Infinix Note 40 so far). The same setting fixes the XP-Pen Magic Drawing Pad: Android treats its own pen like a pen tablet plugged in by USB.

**The pad may not map 1 to 1 to the screen.** On the Infinix the whole pad covers the whole
screen. On the Galaxy S26 Ultra only part of the pad, about a fifth of it, does. That is Android on
the phone: it happens outside SAI too, and this setting doesn't change it. A pen tablet's shape
isn't a phone screen's either, so things can look a little stretched (in ibisPaint as well).

If you also use a mouse, leave the setting ticked while you use the mouse: it gives the mouse its
cursor speed in SAI.

</details>

<details>
<summary><b>Does a game controller like the 8BitDo Micro work?</b></summary>

**Partly, and it's experimental.** I don't have a controller myself, so I built this by simulating
one, and I fix it with your reports. Some things work, some don't yet.

The switch on the back of the controller picks one of two ways:

- **Android mode** (**D** on the 8BitDo Micro): set each button on Pen's screen under
  **Pen > Other devices > Controller**. A button can press a key or a shortcut (such as Ctrl+Z),
  hold Shift, Ctrl or Alt for as long as you hold it, click, or open the keyboard.
  - **Works:** the buttons (A, B, X, Y, L, R, L2, R2, − and +) and, since 0.6.6, the D-pad,
    reported by a Micro user.
  - **Doesn't work: the Star (★) button.** In Android mode it only turns turbo on and off inside
    the controller and sends nothing to the device, so no app can see it.
- **Keyboard mode** (**K**): the controller acts like a keyboard and its keys go straight to SAI.
  Pen's Controller settings don't apply here: set the buttons in 8BitDo's **Ultimate
  Software** app instead. That app can also give the Star button a key, and SAI's own shortcut
  settings decide what the key does.

Some controllers swap A and B, or X and Y: if a button does what another row says, set that row.
If something doesn't work with your controller, please tell me which controller and which mode in
[Reporting a problem](#reporting-a-problem).

</details>

<details>
<summary><b>Zooming with two fingers works badly or not at all</b></summary>

**If zooming lags**, try these from top to bottom, and stop as soon as it feels good. Steps 3 and 5
need Pen 0.7.6 or newer. If one helps, please [tell me](https://www.ametrien.dev/bug-report) which one
and which tablet you have.

1. **Update Pen to the newest version.** Zoom is about twice as fast since 0.7.5, measured on a Galaxy Tab S6 Lite.
2. **Turn battery saver off** (Samsung calls it *Power saving*). With it on, Android slows the processor
   down.
3. **Gestures > Two fingers > Zoom: Without waiting.** Every step goes to SAI at once. To change it while
   you draw, hold four fingers still over SAI.
4. **Speed > Screen sharpness: 1200**, or **900** if 1200 is your display's own. SAI has fewer pixels to
   draw, but the picture gets slightly softer. Then start SAI again.
5. **Gestures > Two fingers > Zoom: When you lift your fingers.** For slow tablets: SAI zooms only once,
   when you let go.

Other zoom trouble:

- **Zoom does nothing, or suddenly stopped working:** check SAI's pen setting first. In SAI open **Other >
  Options > Pen Tablet** and set **Pen Tablet Control API** to **Use WinTab API**, then restart SAI. This brought zoom back for a
  user with a Galaxy Tab S9 FE (Android 16, SAI Alpha.2026.10.19), where it had stopped in Pen 0.7.4 while
  everything else still worked. If it is set that way already, or doesn't help: *Gestures > Two fingers >
  Zoom*, **Like a mouse wheel**.
- **Zoom needs a long pinch:** *Gestures > Two fingers*, **Zoom speed** 1.5× or 2×.
- **Zoom flickers or leaves bits behind:** *Speed > Screen drawing*, **Front buffer while drawing**, then
  start SAI again.

Still laggy? Zoom in and out for a few seconds, then open **Help > Slow or laggy** on Pen's start screen
and send me the report. It shows how fast SAI drew.

**If a pinch does nothing right after a stroke**, check [palm rejection](GUIDE.md#palm-rejection) under **Palm** on Pen's screen: turn off **Ignore fingers
while the pen is near, and a moment after**. While the pen hovers over the glass, and for up to 0.5 s after a stroke,
it ignores every finger, so a pinch right after drawing, with the pen still in your hand, often
doesn't zoom at all.

What works best for me is the other two on and this one off:

- **Ignore touches Android marks as a palm**: on
- **Ignore large touches, like the side of a hand**: on
- **Ignore fingers while the pen is near, and a moment after**: off

I don't recommend that third one: it's an extra check that makes zooming, scrolling and turning
the canvas harder. Turn it on only if your palm still clicks or moves the cursor with the other
two on.

</details>

<details>
<summary><b>Pinching zooms the wrong way round</b></summary>

Spreading two fingers zooms out and pinching them together zooms in? Most likely SAI's option to
reverse the mouse wheel's zoom is ticked. SAI turns the pinch round as well, because Pen sends it
to SAI as wheel turns. The setting can come along when you bring your own SAI folder from a computer.

Either of these fixes it (one, not both):

- **In Pen** (since 0.6.4): open **Pen > Mouse wheel (experimental)** and turn on
  **Pinch zooms the other way**. A mouse wheel stays as you set it in SAI.
- **In SAI:** untick the option that reverses the mouse wheel's zoom.

</details>

<details>
<summary><b>How do I open the keyboard, to type a file name or a canvas size?</b></summary>

1. In SAI, tap the box you want to type in (the file name, the width, the height).
2. **Tap the screen with three fingers at once.** The tablet's keyboard opens.
3. Type. To close the keyboard, use Android's **Back** gesture or button.

If three fingers don't work, **tap with four fingers** and choose **Keyboard** in the menu on the
left. The keyboard can cover a lot of the screen, on phones most of all: since 0.5.2,
[Pen's keyboard](GUIDE.md#pens-keyboard) (the **⌨** among the on-screen keys, or since 0.5.5 a
**⌨** button of its own) floats over SAI instead.

The three-finger tap can be changed under **Gestures** on Pen's start screen.

</details>

<details>
<summary><b>Can I use Ctrl, Alt and shortcuts? (Transform, perspective rulers…)</b></summary>

- **Commands** like Transform, Undo or Save are also in SAI's menus at the top, so you can tap
  them there without a keyboard.
- **Some things need a key held down while you use the pen.** For example, to adjust a
  **perspective ruler** in SAI you hold **Ctrl** or **Alt** while you drag its handles (to move or
  turn the horizon). The tablet's own keyboard can't hold Ctrl or Alt.
- **Since 0.4.28: [on-screen keys](GUIDE.md#on-screen-keys-ctrl-ctrlz-ctrlt).** A small button over SAI
  opens Ctrl to hold and shortcuts like Ctrl+Z, Ctrl+T or Enter, each one tap. You choose them
  yourself under **Keys** on Pen's start screen, or right over SAI with
  their **⚙**. Since 0.5.5 you can also make groups of your own, such as Ctrl+Z and Ctrl+Y, that
  float over SAI by themselves.
- **A Bluetooth keyboard** works much better: since 0.4.24 every shortcut works, with Shift too,
  and since 0.4.27 Tab and Shift+Tab.

</details>

<details>
<summary><b>What's in the menu that opens with four fingers?</b></summary>

**Tap the screen with four fingers at once** and a menu slides in from the left:

- **Pen: licence and settings** closes SAI and opens Pen's screen. SAI asks about unsaved
  drawings first.
- **Keyboard** opens the tablet's keyboard, the same as a three-finger tap.
- **Toggle Fullscreen**, **Magnifier** and **Exit** (closes SAI, which asks about unsaved drawings first), and a few more of Winlator's own
  tools, such as **Task Manager** and **Logs**.

Tap outside the menu, or swipe it back to the left, to close it.

</details>

## When SAI misbehaves

<details>
<summary><b>SAI stopped answering and its red ✕ did nothing</b></summary>

It can happen, rarely, on a device with few fast cores: SAI keeps every core it may use busy
(both of 2, for example) and has nothing left to answer you with, the red **✕** included. It was
seen once on a Galaxy Tab S6 Lite, after a line and an undo on a small sketch.

**From 0.5.4**, Pen notices when SAI has used every core it may use for 10 seconds, lets it
onto all the cores of the device, and says so. SAI may draw a little slower then: **save your
drawing**, and close and start SAI again to get the fast cores back. **Report a problem** now also
lists SAI's processor use a few times per session, so please send it if this happens to you.
To watch it yourself, switch on **Show how busy SAI's cores are**: under **Keys** on Pen's
screen, or in the **Cores** tab of the settings over SAI (hold four fingers still). A small meter
over SAI (bottom right, drag it anywhere) turns yellow as SAI gets busy and red at the limit (the
mark on its bar: 180% when SAI uses 2 cores); the keys' gesture hides and shows it with them. If SAI
stays at the limit even on every core, Pen says so: save and close SAI.

If SAI still doesn't answer after a minute or two, it isn't coming back. Since 0.7.3 Pen offers **Close SAI2** when it
notices this; otherwise swipe Pen away in the recent apps. SAI may have kept its own copy of the drawing: start it
again and look in **Aborted Works**. Don't rely on it, save often.

0.7.3 also fixed a likely cause of SAI freezing, so please use the newest Pen.

</details>

<details>
<summary><b>SAI opens, but ignores the pen and every tap</b></summary>

The cursor may still move, but nothing clicks. Mostly it means that SAI isn't the active window, or that a question
of SAI's is hidden behind it.

1. **Update Pen.** Since 0.7.2 it makes SAI the active window and brings hidden questions to the front, and 0.7.3
   improved that. Install it over your Pen, don't uninstall first.
2. Hold four fingers still over SAI, open the **Windows** tab and tap **Gather SAI2's windows**.
3. Tap **Tab** a few times on the on-screen keys, then tap the canvas.

Still nothing? Send the report from **Help > SAI2 doesn't react to taps**. If only the pen does nothing and your
fingers work, see [A Wacom Intuos (or another pen tablet)](#pen-fingers-and-keyboard).

</details>

<details>
<summary><b>SAI lags after I add my licence</b></summary>

Seen on a few devices and not fixed yet ([#19](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/19)).
What helps for now: switch to another app and back to Pen.

</details>

<details>
<summary><b>SAI forgot my new tools or settings after I closed it</b></summary>

Close SAI with its own red **✕** in the top right corner (or **File > Exit**). SAI saves its
settings only when it closes itself: new tools you added, brushes, the panel layout, the window
size. If you close Pen instead (swiping it away in the recent apps, for example), everything
you changed in SAI since it started is gone. Your drawings are not affected by this, as long as
you saved them.

Since 0.4.33 SAI opens full screen every time, whatever size it remembered.

</details>

<details>
<summary><b>SAI restarts or forgets my brushes, layout or bookmarks when I switch apps</b></summary>

Android closes apps in the background when the device runs low on memory, and SAI only saves its
settings when it is closed properly. What helps:

- **Background protection** keeps SAI open. It is on by default since 0.4.27. To check:
  close SAI, tap **More** on Pen's screen, then **Winlator settings**, then ☰ >
  **Settings** > **System** > **Enable Background Protection**, and tap the blue **✓** to save.
- **Still closes now and then?** Right under it is **Enable wakelock when the device is locked**:
  try it on, then off, and see what works better on your device. When SAI starts, Android may ask
  about notifications: tap **Allow**, the protection runs through a notification.
- Settings > Apps > Pen > **Battery**: **Unrestricted**. Take Pen off the **Sleeping apps**
  lists.
  Since 0.5.2 **Good to draw** on Pen's start screen shows whether it is (*In the background*), and
  after SAI was closed from outside Pen's screen says what closed it: Android to free memory,
  a swipe in the recent apps, an update or an error.
- **Check SAI's pen setting:** in SAI open **Other > Options > Pen Tablet** and set **Pen Tablet
  Control API** to **Use WinTab API**, then restart SAI. A user with a Galaxy Tab S9 FE (Android 16) says Pen and SAI kept closing when
  switching to another app, and that this stopped it. It's one report so far, so check the points above too.
- After setting up your brushes, press SAI's **save tool settings** button, or close SAI once with
  **File > Exit**.

On some phones (seen on a Galaxy S26 Ultra) SAI can still restart. On Samsung tablets it usually
stays open.

</details>

## Drawings, brushes and files

<details>
<summary><b>SAI says it saved my drawing, but I can't find it on my device</b></summary>

It is probably on `C:\`, which only exists inside the app. Save it again with **File > Save As**
on drive **`F:\`**: it shows up in **My Files** (or **Files**) under **Documents/SAI Drawings**.

Pen also copies drawings it finds in `C:\users\xuser` (and its Desktop, Documents and
Pictures) to **Documents/SAI Drawings** when you close SAI. More in
[Where your drawings are](GUIDE.md#where-your-drawings-are--how-drives-work).

</details>

<details>
<summary><b>How do I export a PNG, or share a drawing?</b></summary>

**File > Save As**, choose `.png` or `.jpg` as the file type and save on drive **`F:\`**. Pictures show up in the
device's **Gallery** app (album *SAI Drawings*), and you can share them from there or from
**My Files**. SAI's own `.sai2` files don't show in the Gallery, only in My Files.

</details>

<details>
<summary><b>How do I open a picture from my Gallery in SAI?</b></summary>

Drive **`G:\`** is your gallery (since 0.4.31): the device's `DCIM` (camera, screenshots) and
`Pictures` folders in one place. Drive **`E:\`** is your whole device, for pictures in any other
folder. Or copy the picture into Documents/SAI Drawings and open it from `F:\`.

If you have lots of photos and screenshots, don't be surprised if `G:\` and `E:\` open very
slowly and the CPU works hard: SAI's Open window goes through every file in a big folder.
Pen is made for `F:\`, so copying the pictures you need there is the fastest way.

</details>

<details>
<summary><b>Are my drawings, brushes and licence safe when I update or uninstall?</b></summary>

- **Updating:** install the new APK over the old one. Everything stays. **Save your drawing and
  close SAI first:** installing closes SAI at once, and what you haven't saved is lost.
- **Uninstalling** deletes everything inside the app: drawings on `C:\` and the installed licence.
  Drawings on `F:\`, your brushes and the `.slc` in Downloads stay. If SAI doesn't show your
  brushes after a reinstall, see *SAI's brushes are gone after a reinstall* below.

<details>
<summary>Updating from 0.4.22 or older?</summary>

Before 0.4.23, drawings saved in SAI's own folders (`C:\users\xuser`, its Desktop, Documents or
Pictures) stay inside the app. Installing the new APK over the old one keeps them, and the first
start of 0.4.23 or newer moves them to **Documents/SAI Drawings**. But if the update fails and you
uninstall the app to get it in, they are gone. So first open SAI, save each drawing into the
"SAI Drawings" folder, and check in the Files app that they are there.

</details>

</details>

<details>
<summary><b>Can I bring my brushes and presets from my PC?</b></summary>

Yes: zip SAI's `settings` folder on the PC and add it on Pen's screen. Step by step in
[Bring your tools and presets from a PC](GUIDE.md#bring-your-tools-and-presets-from-a-pc).

</details>

<details>
<summary><b>SAI's brushes are gone after a reinstall (the selection tool still works)</b></summary>

After uninstalling and installing Pen again, SAI may start with an empty brush list: the selection,
move and other fixed tools are there, but no pen, brush or airbrush. Your brushes aren't deleted.
SAI keeps them on the device, outside the app, in *Documents → SYSTEMAX Software Development → SAIv2 → settings*, and that folder stays when you
uninstall. SAI just doesn't show them after the reinstall. To get them back:

1. Close SAI.
2. In **My Files** (or another file manager), open *Documents → SYSTEMAX Software Development → SAIv2*. Long-press the `settings` folder and
   choose **Compress** (it may be under *More*). Leave the zip where it is.
3. Rename the `settings` folder to `settings-old`. Nothing is deleted.
4. Start SAI from Pen. SAI makes a new `settings` folder with its standard brushes, so you can draw
   again. Close SAI.
5. On Pen's screen tap **Brushes**, then **Bring my settings from a PC**, then **Choose it myself**,
   and pick the zip from step 2. Pen puts your old settings back and keeps the standard ones as a
   backup.
6. Start SAI. Your own brushes are back.

To avoid it: update by installing the new APK over the old one. An update never needs an uninstall.

</details>

## Language, look and settings

<details>
<summary><b>SAI in Japanese, or Japanese text shows as boxes or garbled</b></summary>

Pen's screen has **Language** (since 0.4.33), with three rows:

- **Pen**: Pen's own screens and keys in English, Japanese, Russian or Simplified Chinese. It follows
  the device's language, or pick one here or in Android's settings for the app.
- **SAI's menus:** in Japanese on a device set to Japanese, in English on any other, by default.
  You can pick **English** or **日本語** yourself. SAI's menus only come in these two languages.
- **Font for Japanese text**, also for Chinese and Korean (layer names, file names, the Japanese menus):
  pick one of the fonts that come with Android, such as Noto Sans CJK. Pen only points SAI
  at fonts already on your device: no font is included, copied or downloaded.

A change to SAI's menus or the font takes effect the next time SAI starts.

**SAI's Text tool** has its own font engine, so this setting does not change it. With SAI
**Alpha.2026.11.20** or newer the Text tool shows letters (that SAI build added support for CFF
fonts, the kind Android has); with older builds text typed with it shows as empty squares. With
Alpha.2026.11.20 SAI may also show "An exception error has occurred" in the bottom right corner
once the Text tool is picked, and at every start while it stays picked. SAI keeps working
(seen by the author on a Galaxy Tab S6 Lite).

**Your own fonts for the Text tool:** tap **Fonts** on Pen's screen (since 0.7.2) and add them, or put `.ttf` files in **Documents/SAI Drawings/Fonts**
(`F:\Fonts` in SAI; folders inside it work too, two deep), then start SAI again: the Text tool
lists them. Only TrueType fonts: most `.otf` files are CFF fonts, which SAI can't always read,
so Pen leaves them out. Take a file out of the folder and it's gone from SAI at the next start.

> **Have an `.otf` font?** Put it in the folder anyway: some `.otf` files are TrueType inside and
> work as they are. If it doesn't show up in the Text tool, convert it to `.ttf` on a computer,
> for example with the free [FontForge](https://fontforge.org): **File → Open** the `.otf`, then
> **File → Generate Fonts…**, pick **TrueType** and save. Check first that the font's licence
> allows converting it.

Tested by a user on a device set to Japanese: SAI opened in Japanese and
[everything showed correctly](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/). Thank you!

You don't need Winlator's own steps for Japanese.

</details>

<details>
<summary><b>How do I get the dark interface?</b></summary>

That's SAI's own setting, but only in the **Alpha** builds: **Window > Window Color > Dark Colors**.

SYSTEMAX's [download page](https://www.systemax.jp/en/sai/devdept.html) has two SAI Ver.2 builds:

- **Technical Preview Stable Version** (2026-07-02b), at the top: the last one before SAI's big
  renovation. It has no dark colours. Its title bar says *Preview.2026.07.02b*.
- **Technical Preview Major Renovated Version**, lower on the page: the newer line, with the dark
  colours. Its file name and title bar say *Alpha*: **Alpha.2026.10.19** and every newer Alpha
  have them. SYSTEMAX notes that files and shortcut keys saved with it don't work in older builds.

<img src="docs/images/sai-title-alpha.png" width="466" alt="SAI's title bar in dark colours: PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19, with the File, Edit, Canvas, Layer, Selection and Ruler menus">

Both work with Pen. Already using the stable one? Download the Alpha (**64bit**), unzip it,
then tap **Change SAI2…** on Pen's screen (see the answer above).

<img src="docs/images/sai-dark-colors.png" width="600" alt="SAI's Window menu: Window Color, with Dark Colors and Light Colors">

</details>

<details>
<summary><b>What can I change in "Winlator settings"?</b></summary>

Pen is built on Winlator, and some of Winlator's own settings are still there. Close SAI first
(**File > Exit**), then:

1. On Pen's screen, tap **More**, then **Winlator settings**.
2. Tap **☰** at the top left, then **Settings**.
3. Change what you need, then tap the blue **✓** at the bottom right to save.

What's useful there for SAI:

| Setting | What it does |
|---|---|
| **Cursor Speed**, **Cursor Size**, **Color** | how the mouse cursor looks and moves |
| **Move Cursor to Touchpoint** | a finger puts the cursor under itself (on by default in Pen) |
| **Capture pointer on external mouse** | for a mouse connected to the tablet. Untick it for a Wacom Intuos or another pen tablet plugged in by USB, and for the XP-Pen Magic Drawing Pad, or the pen does nothing in SAI |
| **Enable Background Protection** | keeps SAI open when you switch apps (on by default in new versions) |
| **Enable wakelock when the device is locked** | keeps SAI running while the screen is off |
| **Box64 Preset** | how SAI's Windows code is run; leave it as it is unless something is slow or breaks |

Everything else there (containers, shortcuts, Wine and Box64 versions, game controllers) Pen
sets up by itself: better not to change it. Pen's own settings (screen sharpness, palm
rejection, timelapse) are on Pen's screen, not here.

</details>

## Reporting a problem

GitHub issues are closed for now. Please report bugs on the
**[bug report page](https://ametrien.dev/bug-report)** instead, and check this FAQ first. **If the answer is already in the FAQ or the guide, I won't
reply,** so please search them before you ask (your browser's *Find in page*).

**Please give as many details as you can.** I can only fix what I can reproduce, and a short
"it doesn't work" usually isn't enough:

**Report a problem**, under **Help** on Pen's screen, asks what's wrong and shows everything that
helps in one text: the device, Android, its processor cores, SAI's build, Pen's and
Winlator's settings (Box64 too), free memory and storage, battery and temperature, and how fast
SAI drew on your device. Tap **Copy and open the bug report page** and paste it into the Logs field. There is no licence, System
ID or file name in it, and nothing is sent: it is only copied. Then add:

- **SAI's version** (SAI's title bar), if the text says it isn't known;
- **your pen or keyboard**, if the problem is about them;
- **what you did, step by step**, what you expected, and what happened instead;
- **how often** it happens (always, sometimes, once) and **since when** (after an update, from
  the first start, …);
- a **screenshot or screen recording**, if you can.

The best support is simply using Pen and telling me what goes wrong. Thank you for your
patience and understanding!

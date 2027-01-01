# Pen: an emulator built on Winlator to run PaintTool SAI with S Pen pressure on Samsung Android tablets and phones (no SAI files included, may or may not work on other Android devices)

**English** · [Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md)

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="Drawing in SAI on the tablet: strokes with pressure, then Pen's keyboard, Ctrl+U and the colour changed (3 times faster)"></p>

> [!NOTE]
> <details>
> <summary><b>SYSTEMAX様へ、心からの敬意と感謝を込めて。</b></summary>
>
> 本プロジェクトは、約15年にわたりPaintTool SAIを愛用させていただいている一ファンが、SAIへの深い愛情から個人的に制作した、非公式のファンプロジェクトでございます。SAIをAndroidやmacOSでも使わせていただけたら、というのが長年の夢であり、本プロジェクトはその夢を形にしようとした、ささやかな試みにすぎません。
>
> 本プロジェクトは、ご利用の皆様がお持ちのWindows版PaintTool SAIを、AndroidやmacOS上で動かすための、ささやかな非公式アプリでございます。PaintTool SAI本体やそのファイル、ライセンスは一切含まれておりません。ご利用の皆様には、SAIをSYSTEMAX様の公式サイトから入手し、正規のライセンスをご購入いただくようお願いしております。
>
> このような素晴らしいソフトウェアを生み出し、長年にわたり大切に開発を続けてくださっているSYSTEMAX様に、心より御礼申し上げます。
>
> 万が一、本プロジェクトがご迷惑となる場合や、SYSTEMAX様より公開停止のご要望をいただいた場合には、直ちに公開を取り下げさせていただきます。何卒よろしくお願い申し上げます。
>
> </details>

> [!IMPORTANT]
> **Pen** (for PaintTool SAI 2 on Android, with pen pressure; former development name: SAI Pen) **is a humble, unofficial
> app that runs the Windows version of PaintTool SAI on Android. It does not include
> PaintTool SAI or a SAI licence**, and it cannot unlock SAI without one: you bring your own copy
> of SAI and the licence you bought from SYSTEMAX. Download SAI only from [SYSTEMAX's official site](https://www.systemax.jp/en/sai/devdept.html), and if you don't
> have a licence yet, please support SYSTEMAX and [buy one](https://www.systemax.jp/en/sai/purchase/purchase.php).

Run **PaintTool SAI Ver.2** on a Samsung tablet or phone with the **S Pen**, with **real pen
pressure** and **touch gestures**: pinch to zoom, two fingers to move and rotate the canvas, taps for
right click and the keyboard. Record a **timelapse of your canvas** too (experimental). Free and
open source.

Pen solves the main problem, **pen pressure in SAI on Android**, but it isn't perfect. It's still in
development (a beta, which is why its version starts with 0): expect some lag, bugs and rough edges,
and things may change between versions. It's a hobby project made by one person in their free time,
not a finished product.

> [!IMPORTANT]
> **Pen is developed for Samsung tablets and phones with the S Pen**, because they are the only
> devices I can test it on. **Out of scope:**
>
> - Samsung DeX, external screens and monitors, and screen mirroring
> - external pen tablets and pen displays (by USB or Bluetooth)
> - left-hand devices (shortcut remotes, keypads, game controllers): only the **8BitDo Micro** is
>   supported, because a friend could test it. All its buttons work except the Star button, which
>   doesn't work due to 8BitDo Micro limitations on Android. Others, such as TourBox, are not
>   supported: I don't have any to test, and I don't plan to add them.
> - Android on an Intel or AMD (x86) processor, such as a PC with Android-x86 or Googlebook OS, or
>   an Android emulator on a PC. There is no x86 support for now: maybe there will be one day,
>   maybe not. Virtually every Android device today has an ARM processor.
>
> Pen isn't developed or tested for these, and they probably won't work properly. Other Android
> devices may or may not work: I don't test them and can't promise to fix problems there, so use
> Pen on them at your own risk.
>
> **Bug reports from all devices are still welcome!** I'll try to have a look in my free time, but
> without the device itself I can't promise to get back to you or to fix the problem. I still fix
> what I can, but my time is limited and it may take a lot of back and forth with logs. If you're
> okay with that, please do leave a bug report (see [Reporting a problem](#reporting-a-problem)).
>
> I get many feature requests for other devices and setups, but they are **out of scope**, so I
> have to say no. Pen is a hobby project made by one person, so that I can draw on my own Samsung
> devices. Time is limited, and I don't have your devices and setups, so I have no way to test
> whether or how it works on them. You're welcome to make your own fork and change it for yours
> (see [Using this code?](#using-this-code-how-to-credit-it)).

> [!CAUTION]
> **⛔ Please don't buy an Android tablet or phone just to use Pen! ⛔**
>
> **There is no guarantee that it will work for you.** I make Pen alone, so that it works on
> **my own** two Samsung devices with an S Pen, a Galaxy Tab S6 Lite (2022) and a Galaxy S26 Ultra (a phone),
> with **their** Android and One UI versions. I share it for free so that anyone who wants it, mostly
> tech enthusiasts who like to try things, can use it too.
>
> - ❗ That it works on my devices does **not** mean it will work on yours: another device, another
>   Android version or another One UI (or another maker's system) can behave differently.
> - ❗ Even if it works for other people, even on the same device, it may not work for you.
> - ❗ **An Android or One UI update can break it**, even if it worked before the update.
> - ❗ Depending on your device, it can be slow.
>
> It may well work for many people, but **please keep this in mind. It's very important.**

> [!TIP]
> **Will it work on your tablet, phone or pen?** [Check it in a minute](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=en):
> pick your device and get an answer (English, 日本語, Русский, 中文).
>
> Pen is developed for Samsung tablets and phones with the S Pen. Samsung DeX, external screens,
> external pen tablets and x86 processors are out of scope (see above).

> [!NOTE]
> 🌱 **Before you ask me a question, please read this page.** I make Pen alone, for free, in my
> free time, and I get many questions. Almost all of them are already answered here:
>
> 1. **[Quick start](#first-time-quick-start)**, just below: the steps to get SAI running.
> 2. **[FAQ](#faq)**: the licence, lag, the pen, saving, language and more.
> 3. Still stuck? Search this page (your browser's **Find in page**), then see
>    **[Reporting a problem](#reporting-a-problem)**.
>
> If the answer is already in this README, I won't reply. Thank you for understanding.

## First time? Quick start

Five steps to draw in SAI:

1. **Download only the `.apk`** from the
   [latest release](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   (`SAI-Pen-<version>.apk`) and install it. Android asks once to allow installing apps from your
   browser or file manager. You don't need the `sources.tar` or GitHub's "Source code" files:
   those are source code, not the app.
2. **Download SAI Ver.2 from SYSTEMAX:** <https://www.systemax.jp/en/sai/devdept.html>.
   - Take the **64bit** version (its file name ends in `64bit-en.zip`).
   - Use a **2026 build**: **Alpha.2026.12.28**, **Alpha.2026.12.16**, **Alpha.2026.12.06**, **Alpha.2026.12.01**, **Alpha.2026.10.19** and **Preview.2026.07.02b** are tested and work.
     Not sure which one? Take **2026-07-02b**, at the top of that page: it is SAI's own stable
     version, so it should run the most reliably.
     Older builds draw without pressure (see [SAI versions](#sai-versions)).
   - Leave the zip in Downloads: Pen finds it and unpacks it.

   <details>
   <summary>Screenshot: the 64bit download</summary>

   <img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX's download page for SAI Ver.2: two links, 64bit and 32bit, with the 64bit one highlighted">

   </details>

3. **Open Pen.** Allow access to files, wait for the one-time setup (a couple of minutes),
   then tap **Start SAI2**.

   Then check one setting: in SAI open **Other > Options > Pen Tablet**. **Use WinTab API** must be
   chosen: that is how Pen hands SAI the pen's pressure. If you had to change it, tap **OK** and
   restart SAI.

   **Brought your settings from a PC?** Check it again afterwards: they may change this setting too.
   Then set it back to **Use WinTab API**.

   <img src="docs/images/readme/sai-wintab-api.png" width="600" alt="SAI's Options window, page Pen Tablet, Pen Tablet Control API: Use WinTab API is chosen and highlighted, above Use WinTab API with Ver.1 Compatible Method and Use Windows API">

4. **Make a licence certificate for this device.** Your PC's `.slc` file does not work here,
   because SAI on the device has its own System ID. It's free, you don't buy SAI again:
   step by step in [Your SAI licence](#your-sai-licence). You can try SAI first without one:
   like SAI on a PC, it runs without a licence but does not save.
5. **Save your drawings on drive `F:\`.** In SAI's **Save As** window pick **`F:\`** in the drive
   list. That is **Documents/SAI Drawings** on your device, and it stays there even if you uninstall
   the app. Never save straight on `C:\`. More in
   [Where your drawings are](#where-your-drawings-are--how-drives-work).

### Good to know on the first day

1. **Everything too small or too big?** On Pen's start screen tap **SAI2's UI size**, under
   **Start SAI2**. A new install starts at 150%. A change shows the next time SAI starts. SAI has the same setting itself, **Window >
   Scaling of User Interface**: a size you pick there stays, whatever Pen says, until you set it
   back to **Auto**. A lower **Screen sharpness**, under **Speed**, can make SAI faster.

   <details>
   <summary>Settings that look good so far, and a screenshot</summary>

   | Device | SAI's screen sharpness | Scaling of User Interface | How it looks |
   |---|---|---|---|
   | Galaxy Tab S9 FE+ (a user's choice) | 1600, the display's own | 150% | |
   | Galaxy S26 Ultra (the author's choice) | 1080 | 200% | [SAI](docs/images/phone-200.jpg), [the menu](docs/images/phone-200-menu.jpg) |

   <img src="docs/images/sai-ui-scaling.png" width="450" alt="SAI's Window menu, Scaling of User Interface, sizes from 100% to 400% and Auto">

   </details>

2. **Finger gestures:** move around the canvas the way you would in any drawing app:
   - **Pinch** with two fingers to **zoom** in and out.
   - **Move two fingers** to **scroll** the canvas in any direction.
   - **Turn two fingers** to **rotate** the canvas.

   <img src="docs/images/readme/sai-gestures.webp" width="100%" alt="Two fingers on SAI's canvas on the tablet: pinching to zoom in and out, turning to rotate the canvas, then moving it left, right, up and down">

   **Two fingers** tapped together give a **right click** (so does the pen's side
   button). **Three fingers** open the keyboard, to type a file name or a canvas size: tap the box
   first; held still, they show or hide the on-screen keys. **Four fingers** open the side menu on
   the left; held still for a moment, they open the gesture settings. All of them in
   [Gestures and keyboard](#gestures-and-keyboard).
3. **Settings while you draw: hold four fingers still** over SAI for a moment. This window opens
   on top of SAI, with **Gestures**, **On-screen keys** and **Cores**, and your drawing stays as it
   is. Four fingers always do this. You can also give the job to another gesture under Gestures,
   or add a **⚙** button of its own under On-screen keys.

   <img src="docs/images/settings-over-sai.png" width="600" alt="SAI with Pen's settings open on top: the tabs Gestures, On-screen keys and Cores, and the gestures listed with what each one does, such as two-finger tap: right click, three-finger tap: the tablet's keyboard, three fingers held still: show or hide the on-screen keys">

   - **Keys or the ⌨ in your way?** **Three fingers held still** hide everything the on-screen
     keys put over SAI, and the same again brings it back. To hide only one thing, such as the
     dot or the ⌨, use its eye under On-screen keys. Another gesture can do this instead: change
     it under Gestures.
   - **Holding Ctrl, Alt or Shift:** on Pen's keyboard (**⌨**), one tap on Ctrl, Alt or
     Shift holds it for the next key only. **Two taps keep it held**: it stays lit, for pen
     strokes too, until a third tap lets it go. On the on-screen keys, a button set to **Held**
     (such as **+ hold Ctrl**) stays down after one tap, until the next tap.
4. **Have a look at the buttons** on Pen's start screen, before you start SAI:
   - **Language:** **Pen** itself in English, Japanese or Russian (it follows the device, since
     0.6.2), and **SAI**'s menus in **English** or **Japanese**. SAI Ver.2 only comes in these two,
     on SYSTEMAX's site too.
   - **Palm:** turn on the first two, **Ignore touches Android marks as a palm** and
     **Ignore large touches, like the side of a hand**. Leave the third off unless those two are not
     enough: it gets in the way of zooming right after a stroke. More in
     [Palm rejection](#palm-rejection).
   - **Keys:** on-screen keys, a small **Ctrl** button over SAI that opens Ctrl+Z, Ctrl+Y, Ctrl+T and
     more, for drawing without a keyboard. Switch them on or off, put in the shortcuts you use,
     make separate groups of buttons, add the **⌨** for Pen's own keyboard and a red **Exit
     SAI** button. Try things out and keep what you need: see
     [On-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt).
   - **Gestures:** the standard ones are above; change what each one does.
   - **Pen:** set how your pen feels. **Softness** bends the pressure curve (you see it
     drawn next to a small pad to try the pen on), and **More: presets and fine tuning** has
     ready-made feels (**Normal**, **Light hand**, **Inking**, **Painting**, **Heavy hand**) and
     sliders for the curve's shape, the lightest touches and how hard a full line is.
     **Pen tilt** (on at first) turns bristle and scatter brushes with your pen, once they are set
     to **Pen Direction** in SAI.

     <img src="docs/images/readme/start-pen-curve.png" width="420" alt="The Pen pressure settings on Pen's start screen: the Softness slider, the pressure curve next to a pad to try the pen on, the presets Normal, Light hand, Inking, Painting and Heavy hand, and the sliders Shape, Light grazes and Full line at">

   - **Speed,** if it feels slow. Two settings help the most:
     - **Cores SAI sees:** pick the one marked **(recommended)**, this device's fast cores.
     - **Screen drawing:** **Front buffer** is a trade-off. The ink comes much sooner: in the
       test below, about 30 ms from pen to ink instead of about 110 ms. But the screen can lag
       and glitch elsewhere: bits of the picture stay for a moment when you drag something, move
       a window or scroll through a list. How much you notice depends on the device: on some it
       is barely there, on others it is very visible. While you draw it should not bother you
       much.

       I use the front buffer myself and prefer it, glitches and all. You may not, and that's
       fine: if it bothers you, go back to **Standard**.

     Leave **Fast cores** as it is. Both changes take effect the next time SAI starts.

     <img src="docs/images/readme/start-speed.png" width="100%" alt="Pen's settings Screen drawing, set to Front buffer, and Cores SAI sees, set to 2, this device's fast cores (recommended), with a bar for each of the device's 8 cores">

     <img src="docs/images/readme/front-buffer-latency.webp" width="100%" alt="A pen drawing a zigzag, filmed at 240 fps and slowed down 4 times. Left, Standard: the line follows the pen about 110 ms late. Right, Front buffer: about 30 ms late">

     *The ink, filmed at 240 fps and slowed down 4×. Left: **Standard**, about 110 ms from pen
     to ink. Right: **Front buffer**, about 30 ms.*

     <img src="docs/images/readme/front-buffer-leftovers.webp" width="100%" alt="SAI's Open window dragged across the screen with the front buffer: copies of its parts are left behind for a moment and some pieces flicker in colour">

     *The other side, with the front buffer: dragging SAI's Open window leaves bits of it behind
     for a moment. Drawing doesn't look like this.*

   - **More > Start screen > Show a drawing before opening it:** off at first, so a tap on a drawing
     opens it in SAI at once. Turn it on to see the drawing's page first, with its statistics,
     its timelapse if there is one, and **Open in SAI2**.

   There is more on these pages (screen sharpness, fast cores…), but these are the ones to check
   on the first start.
5. **Timelapse:** **Record a timelapse**, on the **Timelapse** page, is on at first. Saving the frames
   takes some of the device's work, so with it off SAI can feel a little quicker and more
   responsive: try both and see. The timelapse is **experimental**: please don't rely on it, and
   for a drawing that matters keep Android's screen recorder on as well.

**Your drawings on Pen's screen.** **Your drawing** shows how much you drew today, in the last
7 days and how many days in a row, with **Statistics**. Under **Drawings**, **All drawings** lists
everything on `F:\`: tap one for its page, with the time spent on it, the days you worked on it,
**Statistics by day** (minutes, sessions and strokes for each day) and its
[timelapse](#timelapse). **All timelapses** has every timelapse video, one per drawing.

That's it! More on the [timelapse](#timelapse) and
[your own brushes](#your-brushes-textures-and-presets) further down.

<details>
<summary><b>The first start in detail</b> (what Pen asks and why)</summary>

Pen asks before it looks at anything, and asks about SAI and about the licence separately:

1. **Access to files.** Android asks once. Pen needs it to read SAI's folder and to save
   your drawings in Documents.
2. **Wine is unpacked** inside the app (a couple of minutes, once).
3. **Where is SAI2?** Either **Find it for me**: Pen looks through the device storage, up
   to four folders deep (and `Android/media`, where messaging apps such as WhatsApp or Telegram
   keep received files), for a folder with `sai2.exe`, `sai2.ini` and `init` (or for a SAI zip
   to unpack). Or **Choose the folder** yourself. SAI needs its whole folder, not only `sai2.exe`.
4. **SAI found.** The screen shows the folder and a **Start SAI2** button. SAI does not start
   by itself. **Change SAI2…** under it switches to another SAI (a newer one, say): see
   [the FAQ](#i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one).
5. **The licence, a question of its own.** **Look for it**: Pen looks for a `sai*.slc` file
   in Downloads and in SAI's folder, shows the one it found, and uses it only if you say so.
   **Choose the file**: pick it yourself. **Without a licence**: try SAI first, add the licence
   later with **Add a SAI2 licence**.

Nothing leaves the device. Pen never sends files or the licence anywhere.

**Open SAI2 right away next time** (a switch under Start SAI2, off at first): turn it on to skip the app's
screen and start SAI straight from the icon. While it is off, the icon always opens the app's
screen with the settings.

<img src="docs/images/sai-pen-screen.png" width="450" alt="Pen's screen: SAI is ready with the folder SAI is in, Start SAI, Look for other SAIs, Choose the SAI folder, and the switch to start SAI right away">

</details>

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="Pen's start screen: Good to draw, and twelve buttons (Drawings, Brushes, Timelapse, Stats, Licence, Pen, Palm, Speed, Keys, Gestures, Language, More)"></p>

On a Mac? The same, also by me:
**[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**.

▶ **[Watch the demo on YouTube](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**:
[0:00](https://www.youtube.com/watch?v=5Gq2pFAc1_M) Pen's screen (still called SAI Pen in the video) ·
[1:41](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=101s) starting PaintTool SAI Ver.2 ·
[2:12](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=132s) some gestures ·
[2:32](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=152s) a new canvas

> [!NOTE]
> **A fan project, with respect to SYSTEMAX.** If SYSTEMAX ever asks, I'll gladly take it down.
>
> <details>
> <summary>More</summary>
>
> Pen is a **fan project**, made out of love for PaintTool SAI. I've been using SAI for around
> 15 years, and having it on Android and macOS was a dream of mine, so this project is my humble
> attempt at it. All my thanks go to SYSTEMAX for creating SAI. **If SYSTEMAX ever asks, I'll
> gladly take this project down.**
>
> </details>

> [!WARNING]
> **Not official, no guarantees:** use it at your own risk.
>
> <details>
> <summary>Please read</summary>
>
> - **Not official.** Pen is **not affiliated with SYSTEMAX** (the makers of SAI) or Samsung.
>   I made it for fun because I love SAI.
> - **Not guaranteed to work** on your device. It's maintained by one person, and with so many
>   tablets, phones and pens a lot can go wrong. **There are bugs, and there will be more.**
> - **Most features should work for most people**, but not everything works everywhere.
> - **There may be lag**, depending on your device.
> - **Use it at your own risk.** Pen is provided as is, and I'm not responsible for any
>   purchases (such as a SAI licence), lost work or other problems that come from using it.
>
> </details>

<a id="what-is-sai-pen"></a>

## What is Pen?

**A home for PaintTool SAI Ver.2 on your Android tablet.** SAI is a Windows program. Pen gives it
a place to live on Android: it runs **your own copy of SAI** (SAI and its licence are not included,
you bring them), hands it the **S Pen's real pressure**, and builds around it what drawing on a
tablet needs, plus a few things SAI never had.

What you install: one app (APK, about 120 MB) for Android 8 or newer on a 64-bit ARM device. Inside
is Winlator (Wine and Box64), which runs SAI.

## Contents

[What is Pen?](#what-is-pen) ·
[Quick start](#first-time-quick-start) ·
[What it can do](#what-it-can-do) ·
[FAQ](#faq) ·
[Where your drawings are](#where-your-drawings-are--how-drives-work) ·
[Gestures and keyboard](#gestures-and-keyboard) ·
[On-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt) ·
[Palm rejection](#palm-rejection) ·
[Timelapse](#timelapse) ·
[Brushes](#your-brushes-textures-and-presets) ·
[Licence](#your-sai-licence) ·
[Devices and pens](#which-devices-and-pens) ·
[Tested on](#tested-on) ·
[Reporting a problem](#reporting-a-problem) ·
[How it works](#what-it-is-built-on) ·
[Using this code?](#using-this-code-how-to-credit-it) ·
[Licences](#licences)

> 🌱 **A hobby project by one person (me!).** Questions and problems:
> [Reporting a problem](#reporting-a-problem).
>
> <details>
> <summary>What's new, 0.4.19 to 0.7.9</summary>
>
> Made in my free time, together with the
> [macOS version](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix). After the
> first release on Reddit, these came thanks to your comments and reports. Thank you, everyone!
>
> - **0.4.19:** palm rejection switches, two-finger rotation of the canvas.
> - **0.4.20:** no more full-size dot at the start of a stroke with pens that have no hover.
> - **0.4.21, 0.4.22:** SAI's brushes, textures and presets in the device's Documents, and adding
>   brush packs and textures on SAI Pen's screen.
> - **0.4.23, 0.4.26:** drawings go to Documents/SAI Drawings, drive F: in SAI's save dialog,
>   and they show up right away in the Files app.
> - **0.4.24, 0.4.27:** Bluetooth keyboards work in SAI, also Tab and Shift+Tab.
> - **0.4.25, 0.4.27:** drawing statistics, with their own window and a CSV file.
> - **0.4.27:** SAI stays open when you switch apps, a sharper screen, a redesigned SAI Pen screen.
> - **0.4.28:** on-screen keys for SAI without a keyboard (Ctrl, Ctrl+Z, Enter and your own).
> - **0.4.29:** less lag: the front buffer and one frame per refresh of the display
>   (Settings, *Screen drawing*); a check of whether the device is ready to draw; the 32-bit SAI
>   is recognised; *Change SAI…* lists every SAI on the device.
> - **0.4.30:** the new button window of the on-screen keys can be read; *Screen drawing* is
>   *Standard* by default, the front buffer is yours to try.
> - **0.4.31:** the timelapse keeps the whole drawing: no more lost frames in long sessions, and
>   a new SAI start no longer mixes into an older video. One video per drawing, every session of
>   it in order, in the new *My timelapses* window.
> - **0.4.32:** choose what each finger and pen gesture does (*Gestures* on SAI Pen's screen, or
>   hold four fingers still over SAI), for example a two-finger tap to undo.
> - **0.4.33:** SAI in Japanese (日本語) or English, by default as the device, and Japanese,
>   Chinese and Korean text instead of boxes (*Language* on SAI Pen's screen). SAI opens full
>   screen every time.
> - **0.4.34:** bring all your settings from a PC in one go, and browse SAI's brushes, textures,
>   shapes and tool sets with previews (*Brushes and textures* on SAI Pen's screen). *About SAI
>   Pen*: your gestures as set and where drawings go. Discard a timelapse without a video. SAI
>   uses less of the processor, and a warning when battery saver or heat slows it down.
> - **0.4.35:** less lag: SAI sees only as many processors as the device has fast cores, so every
>   piece of a stroke runs on a fast one (*Processors SAI sees* on SAI Pen's screen, with the
>   device's cores drawn as bars).
> - **0.4.36:** a Bluetooth S Pen (Galaxy S24 Ultra and older Ultras, most Tab S6 to S10) undoes
>   with one press of its button away from the screen and redoes with two, through Samsung's
>   [Air actions](#bluetooth-s-pen-undo-and-redo-from-the-air).
> - **0.4.37:** [choose which brushes and textures SAI lists](#choose-which-ones-sai-lists), so a
>   big collection doesn't make its lists thousands long; brush samples follow pen pressure (a
>   line, an S-curve or a heart), and *Try it* draws with a tool right on its page.
> - **0.4.38:** better [palm rejection](#palm-rejection): no stray lines from the palm to the pen,
>   and a palm resting on the glass no longer picks colours or leaves dots; a two-finger tap no
>   longer leaves a dot; steadier two-finger zoom, scroll and turn. *Processors SAI sees* shows
>   each core's strength (the fastest is 100%).
> - **0.5.0:** your recent drawings on SAI Pen's screen; *All drawings* to search, sort, swipe
>   through, share and delete them, with their timelapses; time spent on each drawing. The
>   timelapse is made while you draw, has no stripes from fills or the eraser, and finds its
>   drawing by how it looks even after a rename. A *Pen pressure* slider for a lighter touch.
>   SD cards and USB drives as H: and on in SAI. *Try it* draws a line, S-curve or heart with
>   every brush, texture and shape. A red *Exit SAI* key, and less processor use while idle.
> - **0.5.1:** the timelapse records the drawing you are drawing on, also with a reference picture
>   open as a second document, and knows each drawing by its file: open it again and the new
>   session joins its timelapse. Statistics by day for each drawing, with *Export CSV*. Every
>   brush, texture and shape previews with a line, S-curve or heart. Loading tips follow your
>   gestures. The timelapse is still experimental: ⚠ by its name.
> - **0.5.2:** SAI Pen's screen says why SAI closed when it didn't close by itself, and what
>   helps. *Report a problem* gathers the device and settings for you to copy, never the
>   licence. A drawing's time follows its file through *Save As*, a rename or a move, and a
>   wrong timelapse can be unlinked by hand. Ctrl+C and Ctrl+V among the first on-screen keys,
>   up to 12 keys. New loading tips: where Settings is and which drive in SAI is which folder.
>   [SAI Pen's keyboard](#sai-pens-keyboard) floats over SAI in the keys' colour, with ⌨ among
>   the first keys. ⚙ on the keys opens their settings right over SAI, with Cancel and Done. The
>   three-finger hold is a gesture you can change.
> - **0.5.3:** a swipe in the recent apps and SAI crashing are told as such, and *Report a
>   problem* lists the last crashes. Minimizing SAI no longer crashes SAI Pen: SAI comes right
>   back, and **⤢ Bring SAI back** puts its window to the whole screen again. Tab among the first
>   on-screen keys, up to 14, in the order you drag them to. *All timelapses* under *All
>   drawings*.
> - **0.5.4:** when SAI uses every core it may use for 10 seconds (180% on a device where it
>   uses 2), SAI Pen lets it onto all the cores so it can still answer, and says so: save and
>   restart SAI. A [meter over SAI](#drawing-in-sai) shows how busy its cores are, in a Cores tab of
>   the settings over SAI. *Report a problem* lists SAI's processor use a few times per session.
>   *All timelapses* opens at once and fills in as it reads.
> - **0.5.5:** [groups of on-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt) of your own, each
>   floating over SAI by itself (Tab alone, Ctrl+Z and Ctrl+Y, Ctrl+C and Ctrl+V…), and the **⌨**
>   as a button of its own; an eye in the keys' settings shows or hides each of them. *Starting
>   SAI* waits until SAI has really finished loading, then fades into SAI. With the front buffer,
>   far less of the brush circle is left behind on slower graphics chips.
> - **0.5.6:** *Pen pressure*, right under *Language*: presets, a curve and a pad to try your pen
>   on, with *Softness* first as before. An eye for the keys' dot alone, a ⚙ of their own that
>   opens SAI Pen's settings over SAI, and *Open SAI Pen's settings* on any gesture. SAI's Text
>   tool can use the tablet's fonts. After an update, a short *What's new* (again with a tap on
>   the version at the bottom of SAI Pen's screen).
> - **0.5.7:** A drawing's page shows the picture saved next to it (name.png by name.sai2) and
>   shares it or the timelapse. Time per drawing also counts drawings on other drives. If one part
>   of SAI keeps a core busy while the pen rests (how SAI froze before), SAI gets every core and
>   keeps answering. No black screen after screen off and on, or when leaving SAI.
> - **0.5.8:** Japanese, Chinese and Korean from the tablet's keyboard: the word you pick in the
>   keyboard's bar is typed into SAI (the Text tool, file names). Japanese in the Text tool needs
>   SAI Alpha.2026.11.20 or newer and a Japanese font from its list.
> - **0.6.0:** A new start screen: Start beside your newest drawings, and twelve buttons that each
>   open one page (Drawings, Brushes, Timelapse, Stats, Pen, Speed, Keys…). Previews of the newest
>   timelapses, brushes and textures, a week's bars on Stats. Timelapses keep Japanese and other
>   names. A 🌐 key on SAI Pen's keyboard opens the tablet's keyboard. Fingers count again 0.5 s
>   after the pen leaves (was 1.5 s).
> - **0.6.1:** Typing from the tablet's keyboard shows in SAI letter by letter again, in every
>   language (Japanese words too, as you build them). The day names under the Stats bars are no
>   longer cut off with a bigger font.
> - **0.6.2:** SAI Pen in Japanese and Russian. It follows the tablet's language, or pick one
>   on the Language page (or in Android's settings for the app). The Language page is three short
>   rows now: SAI Pen, SAI, and the font for Japanese text.
> - **0.6.3:** A mouse's wheel goes to SAI as on Windows again (zoom, scrolling panels, your own
>   Ctrl/Shift/Alt+wheel), or set each wheel row yourself on the Pen page. A game controller
>   (such as an 8BitDo Micro) as a shortcut remote: give its buttons keys or actions, nothing changes
>   until you do. A second pen button gets its own rows. Palm: a slider for how long fingers are
>   ignored after the pen, also in the settings over SAI. The Stats week shows hours and minutes.
> - **0.6.4:** If you ticked SAI's option to reverse the wheel's zoom, a switch under Pen, Mouse
>   wheel keeps the pinch the right way round. All twelve buttons of the start screen show at once.
> - **0.6.5:** Closing SAI without a black flash: the grey "SAI closed" screen fades into SAI Pen's.
>   Speed shows SAI's recovery data and lets you clear it by hand when closing SAI gets slow. Brushes
>   can save all of SAI's settings as one zip. SAI's loading screen stays in SAI Pen's language.
> - **0.6.6:** Controller and mouse wheel are marked experimental. A controller button can hold
>   Shift, Ctrl or Alt alone, the D-pad works on more pads, and analog L2/R2 reach their rows. A
>   smooth-scrolling mouse wheel works.
> - **0.6.7:** Recaps of your drawing: every 1 January a recap of your year opens by itself (time,
>   strokes, your top drawings on a podium, awards, everything you drew on), and Stats can make one
>   for any days. Small pictures of your drawings are kept only if you say yes, on the device only.
>   All drawings can be sorted by strokes and by time.
> - **0.6.8:** The pen pressure settings over SAI, to change them without closing SAI: a Pen tab in
>   the settings over SAI (four fingers held still), and a small panel that floats over the canvas
>   with the curve, every slider and the presets in sight; the curve follows your pen as you draw. SAI Pen in Simplified Chinese. Recap
>   awards show each drawing's picture, and recaps, Stats and Brushes no longer wait while timelapse
>   videos are being made. Drawings with the same name keep their own time.
> - **0.7.0:** On-screen keys with names: name what each shortcut is for once (Ctrl+Z is Undo)
>   and every button with those keys shows it, in every group; the buttons show the keys, the
>   names or both, switched with Aa on the open keys. Hold a button to repeat it, symbols for
>   names, small, medium or large keys, and groups as a row or a column.
> - **0.7.1:** The app is renamed to just **Pen** (former development name: SAI Pen). Bug fixes only, no new
>   features: the pen draws again on drawing tablets with their own pen (Huion Kamvas Slate 11,
>   [#16](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/16)), and SAI should
>   no longer stay deaf to the pen and taps after it starts
>   ([#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14)). An opt-in
>   Stroke start wait for tablets whose strokes start with a dot, and more detail in Report a problem.
> - **0.7.2:** A reference window over SAI (the Ref button): a picture beside your drawing with blur,
>   black and white, values and flip, or a 3D body to pose, with a 3D poses page to set up and save
>   poses. Your own fonts in SAI's Text tool
>   ([#20](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/20)). SAI in
>   portrait, chosen under Change SAI or turned while SAI runs. A Help button, where Report a problem
>   asks what's wrong and checks your pen, keyboard or controller first. Pen notices a pen that comes
>   as pen + mouse and offers the fix
>   ([#17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17)). Fixes: the
>   eraser end's Gestures row works, SAI's questions hidden behind its window come to the front.
> - **0.7.3:** SAI2's UI size, under Start SAI2: new installs start at 150%. Exit and *Pen: licence and settings* let SAI
>   ask about unsaved drawings first. Drawings shows previews of SAI's .psd files and a drawing's
>   canvas size. If SAI stops answering, Pen offers Close SAI, and Report a problem says where SAI got
>   stuck. To try if zooming lags ([#15](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/15)): a Screen sharpness of 1200 and an experimental smoother
>   two-finger move. Pen tilt, as far as SAI has it: only half of it, in a few brushes, which turn to
>   the side your pen leans. Fixes: a likely cause of SAI freezing ([#12](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/12), [#21](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/21)), SAI staying frozen after an
>   app switch, and a possible fix for SAI ignoring taps ([#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14), [#18](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/18)).
> - **0.7.4:** SAI's Open window comes up much faster when a folder has hundreds of drawings: with 235
>   of them on a Galaxy Tab S6 Lite, about 3 seconds instead of 16. Fix: a damaged file among SAI's
>   thumbnails made SAI say "Internal state incoherence has occurred" there.
> - **0.7.5:** SAI starts much faster: on a Galaxy Tab S6 Lite in about 8 seconds instead of 24. The ink
>   follows the pen more closely (*Faster ink*, under Speed, can be turned off), and zooming with two
>   fingers is smoother. The fix for SAI freezing is now part of Box64.
> - **0.7.6:** choose how two fingers zoom, move and rotate the canvas, and how fast (*Gestures*), if
>   the standard way lags on your tablet. A pipette in the reference window gives SAI a colour from
>   your picture, and pictures are easier to add: several at once, from Downloads, or with *Share*.
> - **0.7.7:** Pen says when your SAI2 is too old or its pen setting is wrong, and when you downloaded a
>   newer SAI2: one tap changes to it, and your settings can be saved as a zip first, now with the
>   brushes you hid in Pen. Zoom, move and rotate with two fingers while your other hand rests on the
>   screen. Pen finds SAI2 faster, above all after a restart of the tablet. Winlator's option to
>   download add-ons (Box64, Turnip, DXVK, VKD3D, WineD3D, controller profiles) is disabled.
> - **0.7.8:** fixed: a tap with a finger, or a hand that brushes the screen, left a dot on the canvas.
>   Fingers still press SAI2's buttons and menus.
> - **0.7.9:** rotating the canvas with two fingers starts more easily, and the canvas turns as far as
>   your fingers do. You can go between zoom, move and rotate without lifting your fingers. How easily
>   each one starts can be set (*Gestures*), and *Feel: As up to 0.7.8* brings back how it was before.
>
> </details>

## What it can do

A closer look, screen by screen.

### Drawing in SAI

A full keyboard over SAI with Ctrl, Alt, Shift and the arrows. Hidden, it is one small button you can
drag anywhere. A row of your own keys, such as Ctrl+Z, Ctrl+T or Enter, sits over SAI too. Hold four
fingers still to change gestures and keys right over SAI.

<p align="center"><img src="docs/images/readme/sai-keys.webp" width="100%" alt="Pen's on-screen keys over SAI, 2 to 3 times faster, in black and white: four fingers held still open the settings over SAI; on a new canvas keys such as Ctrl+A, Ctrl+T and Ctrl+D are tapped; the keys are hidden as one Keys button; the settings are opened again; the red cross closes SAI, which asks to save"><br>
<sub>Black and white on purpose, to keep the eye on the keys and the settings. 2 to 3 times faster.</sub></p>

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawing-in-sai.png" width="100%" alt="Pen's keyboard over SAI, the keyboard hidden as one button, and gesture settings opened over SAI"></a><br>
<sub>Full size: <a href="docs/images/readme/sai-keyboard.png">keyboard</a> · <a href="docs/images/readme/sai-keyboard-button.png">hidden keyboard</a> · <a href="docs/images/readme/sai-settings-over-sai.png">settings over SAI</a></sub></p>

An optional meter shows how busy SAI is. If SAI stays at the mark, Pen lets it use more cores.

<p align="center"><img src="docs/images/readme/sai-cpu-meter.png" width="66%" alt="The meter over SAI: 55% of 200% while drawing, 4% at rest"></p>

### Pen's screen

Your drawing time at a glance, and whether the tablet is ready: memory, battery saver, heat, storage,
and how fast the last sessions drew, each with what helps.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-sai-pen-screen.png" width="100%" alt="Your drawing time on the start screen, and Good to draw with the tablet's checks"></a><br>
<sub>Full size: <a href="docs/images/readme/start-your-drawing.png">your drawing</a> · <a href="docs/images/readme/start-good-to-draw.png">good to draw</a></sub></p>

### Gestures and on-screen keys, your way

Choose what each finger and pen gesture does. Up to 14 buttons of your own (Ctrl+Z, Ctrl+T, anything),
in groups, in your colour.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-gestures-keys.png" width="100%" alt="Finger and pen gestures, your own on-screen buttons, and how the keys look"></a><br>
<sub>Full size: <a href="docs/images/readme/gestures-fingers.png">finger gestures</a> · <a href="docs/images/readme/gestures-pen.png">pen gestures</a> · <a href="docs/images/readme/keys-buttons.png">buttons</a> · <a href="docs/images/readme/keys-look.png">look</a></sub></p>

### Your brushes and textures

See every tool, brush texture, paper and shape SAI has, before you open SAI. Try one with the pen:
close to SAI, not exact.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-brushes.png" width="100%" alt="Browsing brushes and textures, and trying a texture with the pen"></a><br>
<sub>Full size: <a href="docs/images/readme/brushes-browse.png">browse</a> · <a href="docs/images/readme/brushes-try-it.png">try it</a></sub></p>

### Drawings and timelapses

Every drawing gets a page: time spent, strokes, days worked on, its timelapse. A timelapse is
recorded while you draw, one video per drawing.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawings.png" width="100%" alt="A drawing's page and all timelapses"></a><br>
<sub>Full size: <a href="docs/images/readme/drawings-page.png">drawing page</a> · <a href="docs/images/readme/timelapses-all.png">all timelapses</a></sub></p>

### Your drawing time

Counted while SAI is in front. For all your drawing together: by day, by hour, by weekday, and a
calendar of the year. And for each drawing on its own: which days you worked on it, and how long.
Both export to CSV.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-stats.png" width="100%" alt="Drawing time by day, by hour, by weekday, and a calendar of the year"></a><br>
<sub>Full size: <a href="docs/images/readme/stats-month.png">month</a> · <a href="docs/images/readme/stats-hours.png">hours</a> · <a href="docs/images/readme/stats-weekdays.png">weekdays</a> · <a href="docs/images/readme/stats-calendar.png">calendar</a></sub></p>

### Settings to know

Set how hard the pen has to press, SAI's language, and check the gestures.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-settings.png" width="100%" alt="Pen pressure, SAI's language, the gestures cheat sheet and where drawings go"></a><br>
<sub>Full size: <a href="docs/images/readme/start-pen-pressure.png">pen pressure</a> · <a href="docs/images/readme/start-language.png">language</a> · <a href="docs/images/readme/gestures-cheat-sheet.png">cheat sheet</a> · <a href="docs/images/readme/drives-cheat-sheet.png">drives</a></sub></p>

## FAQ

Questions people asked on Reddit, by topic. Tap a question to open it. **Please look here before
you ask me:** if the answer is already in this README, I won't reply. Your browser's *Find in
page* helps (search for "right-click", "scaling", "Wacom"…).

[Before you install](#before-you-install) ·
[Licence and SAI versions](#licence-and-sai-versions) ·
[Lag and speed](#lag-and-speed) ·
[Pen, fingers and keyboard](#pen-fingers-and-keyboard) ·
[When SAI misbehaves](#when-sai-misbehaves) ·
[Drawings, brushes and files](#drawings-brushes-and-files) ·
[Language, look and settings](#language-look-and-settings)

### Before you install

<details>
<summary><b>Will it work on my tablet or pen?</b></summary>

Made and tested for the **Samsung S Pen**. Users also run it on Huawei, Huion, Lenovo, Ugee, Wacom, Xiaomi and
XP-Pen devices ([Tested on](#tested-on)). Any pen that gives Android its pressure should work: you can
[check a pen in a minute](#check-a-pen-in-a-minute-without-sai), even in a shop. Passive styluses
(rubber or disc tips) have no pressure. More in [Which devices and pens](#which-devices-and-pens).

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

**VirusTotal** checks a file with about 60 antivirus scanners: [Pen 0.7.2 there](https://www.virustotal.com/gui/file/13699707ec3883494e337ed9150951eb9ebc97b3806f4ca5f9faba29bd749293/detection). 60 of 62
found nothing, among them Microsoft, ESET, Malwarebytes, Symantec and Avast Mobile. Two warn, and both
are false alarms that apps like this one usually get:

- **Bitdefender: `Android.Riskware.Repack`.** "Repack" means a changed copy of another app, signed by
  someone else. That's true: Pen is built on Winlator. Bitdefender counts it as an unwanted program
  (PUA), not as malware.
- **Tamiza: `ML:Win64/Generic.T5`.** "ML" means machine learning: a guess from how a file looks, not a
  known virus. "Win64" means a 64-bit Windows file. To run SAI, Pen carries Wine and its Windows files
  (`.exe`, `.dll`). No other scanner agrees.

VirusTotal also checks every file inside the APK. In the 0.7.1 check only one of them got warnings: our
own `winhandler.exe` (3 of 69).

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

### Licence and SAI versions

<details>
<summary><b>SAI says my licence certificate is wrong. Do I have to buy SAI again?</b></summary>

No. A certificate is made for one System ID, and SAI on the device has its own, so the `.slc`
from your PC does not work here. Make a new one for the device's System ID with the licence you
already have, for free: [Your SAI licence](#your-sai-licence).

</details>

<details>
<summary><b>SAI crashes or doesn't start (for example after adding the licence)</b></summary>

Check which SAI you have: its title bar shows it, like *PaintTool SAI Ver.2 (64bit)
Alpha.2026.10.19*.

- **32bit SAI:** use the **64bit** one. 32bit Windows programs are much harder to run on an
  Android device, and a user reported that the 32bit SAI didn't start properly.
- **A build from before 2026:** use a 2026 build. Older ones start but draw without pressure.

See [SAI versions](#sai-versions).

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

### Lag and speed

<details>
<summary><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><b>Why is there lag, and how do I reduce it?</b></summary>

**Why.** SAI is a Windows program for PC processors, and your device has a different kind of
processor (ARM). So Pen runs it through Wine, which stands in for Windows, and Box64, which
translates SAI's code for your processor while it runs. On top of that, every picture SAI draws
goes through a virtual screen before it reaches yours. Each step costs a little time, so a
stroke can't feel as instant as on a PC. How much you notice depends on the device: a newer,
faster processor and more RAM lag less.

**How to reduce it.** Some things you can try:

- **Since 0.4.35:** SAI sees only the device's fast cores (*Speed > Cores SAI sees*), set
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
  clips of both sides are in [First time? Quick start](#first-time-quick-start). I use it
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

You can change it under **Speed > Cores SAI sees** on Pen's screen, which shows the
device's cores (green fast, yellow slower): another number, or **All** for every core, as before.

<details>
<summary>SAI's own setting, and Pen 0.4.34 or older</summary>

SAI has the same setting itself: **Other > Options > Environment**, *CPU Cores Assignment* **C**
and *Number of CPU Cores Used*. Use one or the other: with Pen 0.4.35 or newer, leave SAI's
own setting on **A** (its default).

With 0.4.34 or older, set it in SAI: choose **C**, set the number of **fast** cores your device
has (at least 2; search the web for your processor and "cores", the Galaxy Tab S6 Lite (2022) has 2, the 2020 model 4),
press **OK** and restart SAI. Keep **Drawing** under *Speed > Fast cores* on SAI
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

How long SAI takes to open depends mostly on the processor. Measured from tapping **Start SAI2**
until SAI is open:

| Device | Processor | Fastest core | SAI starts in |
|---|---|---|---|
| Galaxy S24 Ultra | Snapdragon 8 Gen 3 | Cortex-X4, 3.4 GHz | about 5 s |
| Galaxy Tab S6 Lite (2022) | Snapdragon 720G | Cortex-A76, 2.3 GHz (2 fast + 6 slow cores) | about 21 s |

Both were measured with Pen 0.5.5. Since 0.7.5 the Galaxy Tab S6 Lite needs about 8 s.

Why it takes so long (our best understanding, not measured step by step yet):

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
for example in Geekbench 6: the Snapdragon 8 Gen 3 scores about 2200, the Snapdragon 720G about 550,
about 4 times less, close to 5 s vs 21 s. A processor with half the S24 Ultra's single-core score
will likely start SAI in about 10 s. Only a rough guide: storage, RAM and what else is running
change it a bit. The same single-core speed also decides how smoothly you draw: see
[Which device should I use](#which-device-should-i-use-so-that-sai-doesnt-lag).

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
<summary><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a><b>Which device should I use so that SAI doesn't lag?</b></summary>

**Please don't buy a device just for Pen.** Nothing here is a promise: Pen is made by
one person on two Samsung devices, and even a device that works for others may not work, or may be slow,
for you. An Android or One UI update can also break it, even if it worked before.

This is a rough guide, not a benchmark. It comes mostly from how Pen works, plus a few
reports from a small number of people ([Tested on](#tested-on)), so take it as a best guess.

**What matters most is the processor**, and especially how fast one core is. SAI's code is
translated for your processor while it runs (see
[Why is there lag](#why-is-there-lag-and-how-do-i-reduce-it)), and SAI draws a stroke mostly on
one core, so one fast core helps more than many slow ones. **RAM comes second:** with too little,
Android squeezes SAI and it stutters now and then. 4 GB works but stutters, 6 GB is fine for small
canvases, **8 GB or more is comfortable**, 12 GB for big canvases with many layers. The graphics
chip matters very little.

| Level | Processors | Devices, for example | What it's like |
|---|---|---|---|
| **Great** | Snapdragon 8 Gen 2 / 8 Gen 3 / 8 Elite and newer, Dimensity 9300 / 9400 | Galaxy S26 Ultra ✓, Galaxy S25 Ultra ✓ (?), Galaxy Tab S9 / S9+ / S9 Ultra ✓ (not FE), Galaxy Tab S10+ ✓ / S10 Ultra, Galaxy Tab S11 / S11 Ultra ✓, Lenovo Legion Tab Gen 3 ✓, OnePlus Pad 2 | S26 Ultra: everything is fast |
| **Good, a little lag on heavy brushes** | Snapdragon 8 Gen 1, 8s Gen 3, 870 | Galaxy Tab S8 / S8+ / S8 Ultra ✓, Xiaomi Pad 7 Pro ✓, Xiaomi Pad 6 ✓, Wacom MovinkPad 14 ✓ | works, a slight lag |
| **Medium, heavy brushes lag** | Exynos 1380 / 1580, Snapdragon 7 series | Galaxy Tab S9 FE / FE+ ✓, Galaxy Tab S10 Lite ✓, Galaxy Tab S10 FE / FE+ ✓, Xiaomi Pad 7 (not Pro), Huawei MatePad 11.5 PaperMatte ✓ | the round brush is fine, shaped brushes lag on fast strokes |
| **Slow** | Snapdragon 720G and slower, Exynos 9611, Helio, Unisoc | Galaxy Tab S6 Lite (2022) ✓, Galaxy Tab S6 Lite (2020) ✓ (Exynos 9611, slower than the 2022 model), Ugee UT2 ✓ (Helio G99), Wacom MovinkPad 11 ✓ (Helio G99), budget tablets like the Galaxy Tab A | works, but slows down now and then, more on big canvases and with 4 GB |

✓ means someone has run Pen on it. The others are placed only by their processor. Whichever device
you use, it needs a pen with pressure: [check a pen in a minute](#check-a-pen-in-a-minute-without-sai).

</details>

<details>
<summary><b>Which tablet would you choose?</b></summary>

People ask me this, and honestly I can't say which one is best: I've only drawn on Samsung
devices myself, more than 60 hours in Pen so far. What I can tell from them:

- **Galaxy Tab S6 Lite (2022):** I really like drawing on this one. It's not the fastest, but it
  feels good when SAI sees only the fast cores, as Pen sets it by default (*Speed > Cores SAI sees*).
- **Galaxy S24 Ultra:** SAI flies.

One I haven't tried myself is the **Galaxy Tab S6 Lite (2020)**. It has the same name as the 2022 one,
but an older, slower processor (Exynos 9611), and a user says SAI is slow on it
([Tested on](#tested-on)). From that and its specs, I imagine it feels about half as quick as the 2022
model, or even worse. That's a guess, not a measurement. I wouldn't choose it for Pen, but if you
already have one lying around, you can still try it and see how it feels.

I keep making Pen faster wherever I can in the code, so that older devices work better too.
But there is a limit to what the code can do: SAI runs in an emulator, and a slow processor stays
slow. I think Pen is already about at that limit, give or take, in speed and in how well it uses
the processor's cores, at least with everything I can think of.

**I don't recommend buying a tablet for Pen at all:** what you buy is your own choice and at your
own risk. Pen is best tried on a device you already have. But if I were picking a new tablet for
myself, I'd want a Galaxy Tab S9 or newer (not FE), maybe a Plus or an Ultra. I haven't drawn on one,
I only expect it to be very smooth. They also cost a lot more, and for me Pen alone doesn't justify
the price. I'd look at:

- **Several fast processor cores.** SAI runs in an emulator (Box64 translates its code while it
  runs), so it needs a lot from the processor, and SAI splits each stroke over the cores it sees.
  The more fast cores, and the faster they are, the less lag. Search the web for the processor
  and "cores". The question above sorts devices by their processor.
- **The delay from the pen to the screen.** Every device has some of its own, in any drawing app,
  and Pen can't remove it. For example, it's shorter on my Galaxy S26 Ultra than on my Galaxy Tab
  S6 Lite (2022).
- **Whether the front buffer works on it** (*Speed > Screen drawing*). Few people talk about it, but
  the ink comes much sooner with it. It can leave some glitches on the screen, and not every device
  supports it (Pen then uses *Standard* by itself), but it's worth a try.
- **A size that is comfortable for you** to draw on.
- **The pen.** For me this decides it. I like some of Samsung's products, but I'm not a Samsung fan
  or an Apple fan in general. I do really like the S Pen: it is very light and fits my hand very
  well. Apple's pens feel quite heavy to me, and in long drawing sessions a light pen is much more
  comfortable, for me at least. The S Pen uses Wacom's EMR pen technology (the screen powers the
  pen, so it needs no battery for drawing), so I'd also love to try one of Wacom's own Android
  tablets with a screen, like the MovinkPad. I draw on Samsung simply because I already have a
  Samsung phone and a small Samsung tablet. Other brands are fine too, as long as the pen gives
  pressure: [check a pen in a minute](#check-a-pen-in-a-minute-without-sai).

</details>

### Pen, fingers and keyboard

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

One setting in Winlator takes the pen away from SAI. Untick it:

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

1. **Update Pen to 0.7.6.** Zoom is about twice as fast since 0.7.5, measured on a Galaxy Tab S6 Lite.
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

**If a pinch does nothing right after a stroke**, check [palm rejection](#palm-rejection) under **Palm** on Pen's screen: turn off **Ignore fingers
while the pen is near, and 0.5 s after**. While the pen hovers over the glass, and for 0.5 s after a stroke,
it ignores every finger, so a pinch right after drawing, with the pen still in your hand, often
doesn't zoom at all.

What works best for me is the other two on and this one off:

- **Ignore touches Android marks as a palm**: on
- **Ignore large touches, like the side of a hand**: on
- **Ignore fingers while the pen is near, and 0.5 s after**: off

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
[Pen's keyboard](#pens-keyboard) (the **⌨** among the on-screen keys, or since 0.5.5 a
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
- **Since 0.4.28: [on-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt).** A small button over SAI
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

### When SAI misbehaves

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

If SAI still doesn't answer after a minute or two, it isn't coming back: swipe Pen away in the
recent apps. What wasn't saved is lost, so save often.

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
  close SAI, scroll to the bottom of Pen's screen, tap **Winlator settings**, then ☰ >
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

### Drawings, brushes and files

<details>
<summary><b>SAI says it saved my drawing, but I can't find it on my device</b></summary>

It is probably on `C:\`, which only exists inside the app. Save it again with **File > Save As**
on drive **`F:\`**: it shows up in **My Files** (or **Files**) under **Documents/SAI Drawings**.

Pen also copies drawings it finds in `C:\users\xuser` (and its Desktop, Documents and
Pictures) to **Documents/SAI Drawings** when you close SAI. More in
[Where your drawings are](#where-your-drawings-are--how-drives-work).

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
slowly and the CPU works hard: SAI's Open window goes through every file in a big folder. SAI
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
[Bring your tools and presets from a PC](#bring-your-tools-and-presets-from-a-pc).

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

### Language, look and settings

<details>
<summary><b>SAI in Japanese, or Japanese text shows as boxes or garbled</b></summary>

Pen's screen has **Language** (since 0.4.33), with three rows:

- **Pen** (0.6.2): Pen's own screens and keys in English, Japanese or Russian. It follows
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

**Your own fonts for the Text tool:** put `.ttf` files in **Documents/SAI Drawings/Fonts**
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

## Where your drawings are & how drives work

SAI runs inside the app with Wine, which gives it drive letters for folders on your device:

| Drive in SAI | On your device | What it is for |
|---|---|---|
| **`F:\`** | **Documents/SAI Drawings** | **Your drawings.** Safe, and stays when you uninstall the app. |
| **`E:\`** | your whole device | Any folder, such as `E:\Pictures`, `E:\DCIM` or `E:\Art` |
| **`G:\`** | your gallery (`DCIM` and `Pictures`) | Photos and screenshots to open as references |
| **`H:\`**, **`I:\`**, … | SD cards and USB drives | Each one plugged in when SAI starts. Opening works, but on most tablets Android doesn't let SAI save there: save to `F:\` and copy the file over |
| **`D:\`** | Download | Works, but clearing Downloads could delete your drawings |
| **`S:\`** | SAI's own folder (`sai2.exe`) | |
| **`C:\`** | only inside the app | **Don't save here**: your file manager can't see it, and uninstalling deletes it |

> **Pen is made for `F:\`.** The other drives work too, but if a folder has lots of pictures
> (the gallery on `G:\`, the whole device on `E:\`), don't be surprised if it opens very slowly
> and the CPU works hard, more so on a mid-range phone or tablet. Copy what you need into
> Documents/SAI Drawings and open it from `F:\`.

- `.png` and `.jpg` pictures and your timelapse videos show up in the **Gallery** (albums *SAI
  Drawings* and *Timelapses*). `.sai2` and `.sai` files are in **My Files** (or **Files**) only.
- **Open a drawing** from `F:\`, from SAI's **Recent** list, or tap one under **Drawings** on SAI
  Pen's screen (its **Open the folder** opens Documents/SAI Drawings in the Files app).

<details>
<summary><b>Saved on <code>C:\</code> or the Desktop by mistake?</b></summary>

SAI's save window opens in `C:\users\xuser`, so it's easy to save there. Pen protects you:

1. When you close SAI (or before SAI starts next time), Pen **copies** your drawings
   (`.sai2`, `.sai`, `.psd`, `.png`, `.jpg` and more) from `C:\users\xuser` and its Desktop,
   Documents and Pictures into **Documents/SAI Drawings**.
2. **The original stays on `C:\`**, so SAI's **Recent** list still opens it.
3. **Nothing is overwritten:** if the name is taken, the copy is called `name (2).sai2`. If copying
   fails, nothing is deleted.

</details>

<details>
<summary>More: the linked folders inside <code>C:\</code>, and screenshots</summary>

| In SAI | On your device |
|---|---|
| `C:\users\xuser\SAI Drawings` | Documents/SAI Drawings, the same as `F:\` |
| `C:\users\xuser\Documents\SYSTEMAX Software Development\SAIv2\settings` | Documents/SYSTEMAX Software Development/SAIv2/settings: your brushes, textures and presets |

In SAI's Save As window, choose **`F:\`** from the drive list:

<img src="docs/images/drive-f-inside-sai.jpg" width="600" alt="PaintTool SAI Save As window with drive F selected in the drive list">

That is the same folder you see in Android's file manager at **Documents/SAI Drawings**:

<img src="docs/images/drive-f-outside-sai.jpg" width="600" alt="Android file manager showing the SAI Drawings folder at Internal storage/Documents/SAI Drawings">

</details>

## Gestures and keyboard

| Gesture | Does |
|---|---|
| S Pen on the glass | draws, with pressure; the side button gives a right click |
| One finger | puts the cursor under itself; a tap presses SAI's buttons and menus, and does nothing on the canvas (since 0.7.8; before, it left a dot) |
| Two-finger tap | right click |
| Two fingers, moving | scroll the canvas in any direction |
| Two fingers, pinch | zoom |
| Two fingers, turning | rotate the canvas |
| Three-finger tap | opens the keyboard |
| Three fingers held still for a moment | show or hide the [on-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt) (0.4.28) |
| Four-finger tap | the menu (keyboard, close SAI, settings) |
| Four fingers held still for a moment | the gesture settings, right over SAI (0.4.32) |

**Change what a gesture does** (since 0.4.32): **Gestures** on Pen's start screen, or hold four fingers still over SAI. The taps above, the pen's side button (touching or in the air) and its
eraser end can each be a click, the keyboard, the on-screen keys, the menu or a key such as Ctrl+Z.
A few more are free to set: two- and three-finger double taps, one finger held still, and a swipe
in from the left or right edge. Only the four-finger tap stays as it is.
To let a finger's tap click on the canvas as well, as up to 0.7.7, turn on *Finger taps click on the
canvas* there, under *Resting hand and taps*.

**If zooming, moving or rotating with two fingers is slow or does nothing** (since 0.7.6): under
**Gestures**, *Two fingers: zoom, move, rotate* has other ways to do each of them, and a speed. They
work right away, with SAI open. The ones with SAI's hand are experimental: save often. If one helps,
please [tell me](https://www.ametrien.dev/bug-report) which one and which tablet you have. What to try
first if zooming lags: see the [FAQ](#faq), *Zooming with two fingers works badly or not at all*.

A **Bluetooth keyboard** works for all of SAI's shortcuts (see the [FAQ](#faq)).

### Bluetooth S Pen: undo and redo from the air

**Since 0.4.36.** If your S Pen has Bluetooth (Samsung's S Pen settings show **Air actions**:
Galaxy Note 9 to 20, S22 to S24 Ultra, most Tab S6 to S10 tablets; not the S25 and S26 Ultra or
the Lite and FE tablets), its button works with the pen held **away from the screen**:

| Button, pen away from the screen | Does |
|---|---|
| One press | undo (Ctrl+Z) |
| Two presses | redo (Ctrl+Y) |

Samsung turns this off for every new app, so turn it on once: **Settings → Advanced features →
S Pen → Air actions**, scroll down to **App actions**, tap **Pen** under *Turned off* and turn
its switch on. You can change what each press does in the same place. Then Pen is with the
apps that are on.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-air-actions.png" width="100%" alt="Samsung's Air actions settings in three steps: App actions with Pen under Turned off; Pen's switch on, Single press Undo and Double press Redo; then Pen with the apps that are on"></a><br>
<sub>Full size: <a href="docs/images/air-actions-list-off.png">turned off</a> · <a href="docs/images/air-actions-sai-pen-on.png">Pen's switch</a> · <a href="docs/images/air-actions-list-on.png">turned on</a></sub></p>

Hold the pen **far enough from the screen** that the cursor no longer follows it. Near the screen
the pen hovers, and the button does what is set under **Gestures** (a right click as standard).

## On-screen keys: Ctrl, Ctrl+Z, Ctrl+T…

**Since 0.4.28.** For SAI without a keyboard: a small **Ctrl** button floats over SAI. Drag it
anywhere, and tap it to open your keys:

| Button | A tap |
|---|---|
| **Ctrl** (held) | keeps Ctrl down (lit) while you use the pen, until you tap it again. Or keep a finger on it. For a perspective ruler's handles |
| **Ctrl+Z**, **Ctrl+Y** | undo, redo |
| **Ctrl+T** | Transform |
| **Ctrl+A**, **Ctrl+D** | select all, deselect |
| **Ctrl+U** | Hue and Saturation |
| **Enter** | finishes a transform |
| **Tab** | shows or hides all of SAI's panels (0.5.3) |
| **⌨** | shows or hides [Pen's keyboard](#pens-keyboard) (0.5.2) |
| **⤢ SAI** | brings SAI's window back to the whole screen when it was minimized, made smaller or moved by its title bar (0.5.3, add it with **+ ⤢ Bring SAI back**; also a gesture's action) |

- **Move** the open buttons by the **⋮** on the left, **close** them with **×**.
- **⚙** (0.5.2) opens their settings right over SAI: a change shows at once, and the open keys
  stay open.
- **Hide** them: press and hold the small button, or hold **three fingers still** on the screen for
  a moment. The same three fingers bring them back. Since 0.5.2 the three-finger hold is a gesture
  like the others: change it under **Gestures**.
- **Make them your own** under **Keys** on Pen's start screen: up to 14 buttons (12 before 0.5.3), each
  *Once* (a tap presses it once) or *Held* (a tap keeps it down until the next tap), any of Ctrl,
  Alt, Shift with a letter, a number, F1–F12, Enter, Space and more. Also the colour.
- **Groups of your own** (0.5.5), under **On-screen keys > Separate groups of buttons**: up to 8
  small groups of up to 6 buttons, each floating over SAI by itself and dragged by its **⋮**. One
  button such as **Tab**, a pair such as **Ctrl+Z, Ctrl+Y** or **Ctrl+C, Ctrl+V**, or more. They
  show and hide with the keys.
- **The ⌨ as a button of its own** (0.5.5): one tap shows or hides Pen's keyboard, without
  opening the keys. Its width is yours to set.
- **The eye** (0.5.5) at the end of each row in the keys' settings shows or hides that thing over
  SAI: the keys, the ⌨ of its own, the red Exit SAI of its own and each group. Blue: shown. Grey
  and crossed out: hidden, with its buttons and its place kept.
- **Change their order** by holding a button's **≡** and dragging it up or down (0.5.3), or with
  **↑ ↓**. Both on Pen's screen and in the settings over SAI.

<a id="sai-pens-keyboard"></a>

### Pen's keyboard

**Since 0.5.2.** A keyboard of Pen's own, in the colour and opacity of your on-screen keys.
Unlike Android's keyboard it floats over SAI, so the picture does not jump up: drag it anywhere by
the bar on top, and hide it with **×**.

<img src="docs/images/issues/sai-pen-keyboard.png" width="600" alt="SAI with the on-screen keys open at the top, the keyboard button lit, and Pen's keyboard below: a PC layout with Esc, Tab, Shift, Ctrl, Alt, the arrows and Del">

- **Open it** with the **⌨** among the on-screen keys, with the **⌨** as a button of its own
  (0.5.5, under **On-screen keys**), or put it on any gesture under **Gestures** (*Show or hide
  Pen's keyboard*).
- **A PC layout for SAI**: Esc, Tab, Ctrl, Alt, Shift, the arrows and Del. Ctrl, Alt and Shift: one
  tap for the next key, a second tap keeps it on, a third turns it off.
- **⌫, Del and the arrows** repeat while you hold them.

## Palm rejection

**Always on, nothing to set:** a hand resting on the glass never interrupts a stroke. While the pen
draws, a palm or finger that lands is ignored.

If your palm moves the cursor or clicks while the pen is **not** drawing, turn on the extra checks
on Pen's screen under **Palm**, before starting SAI. Each works on its own:

- **Ignore touches Android marks as a palm.** Uses the device's own palm detection.
- **Ignore fingers while the pen is near, and 0.5 s after.** Gestures still work once the pen is away,
  but zooming right after a stroke gets harder: I keep this one off (see the [FAQ](#faq)).
- **Ignore large touches, like the side of a hand.**

<details>
<summary>Screenshot</summary>

<img src="docs/images/palm-rejection.png" width="450" alt="Pen's screen: Palm rejection, each check works on its own, with three switches: ignore touches Android marks as a palm, ignore fingers while the pen is near and 0.5 s after, ignore large touches like the side of a hand. Here all three are turned on.">

</details>

## Timelapse

> [!WARNING]
> **Experimental: please don't rely on it yet.** In 0.5.0 and earlier, a second document open in
> SAI, for example a reference picture next to your drawing, could break the timelapse: it
> recorded the other document and saved almost nothing of your drawing. 0.5.1 records the
> document you are drawing on, but the timelapse is still new: for a drawing that matters, keep
> Android's screen recorder running as a backup.

**Record a timelapse**, under **Timelapse** on Pen's screen, is on from the start. When the pen rests after a
stroke, the app saves a frame of the canvas view you drew in, exactly as it looks on the screen.
Later, **Make a timelapse video** turns the frames into an MP4 in
**Documents/SAI Drawings/Timelapses**, also in the **Gallery** as the *Timelapses* album.

Since 0.4.31 there is **one video per drawing**: when you open a drawing again, even after
closing SAI, its new session is added to the same video. If Pen is not sure a session
continues a drawing, it asks. **All timelapses**, under **All drawings** on Pen's screen,
shows a card for each drawing: tap it to play the video. As in All drawings, hold a card to
select it, tap more to add them, and **Delete** removes those timelapses after asking once
(the drawings themselves stay).
Videos made before 0.4.31 stay in the folder.

<details>
<summary>More: a flat video of the whole canvas, speed, and how it works</summary>

- **A flat video of the whole canvas:** open **View > New Floating View**, fit it to its window
  (**Ctrl+0**) and draw in it: the timelapse records that view. You get one video per view.
- **Speed:** frames are taken between strokes. On the Galaxy Tab S6 Lite, drawing with recording
  on was about as fast as with it off.
- The idea comes from art-timelapse by cromachina,
  the timelapse tool for SAI on Windows and Linux (see [Licences](#licences)).

</details>

## Your brushes, textures and presets

SAI keeps brushes, textures, tools and presets in
**Documents/SYSTEMAX Software Development/SAIv2/settings** on the device, the same place as on
Windows. They stay when you uninstall Pen. **Brushes** on Pen's screen shows what SAI has,
with **Add textures and brush shapes**, **Bring my settings from a PC** and **Open the folder**.

### Add a brush pack, step by step

1. **Get the pack's `.zip` onto the device:** download it there, or send it from a computer (USB
   cable, Google Drive, Quick Share, email, a messenger).
2. **Open Pen** (close SAI first) and tap **Brushes**.
3. **Tap Add textures and brush shapes** and pick the `.zip` (loose `.bmp` pictures work too).
4. **Check what Pen found and tap Add.** It sorts the pictures into SAI's folders. Pictures
   SAI already has stay as they are, and only `.bmp` and `.ini` files are taken, never a program.
5. **Start SAI2** and pick them:

   | What you added | Where you pick it in SAI |
   |---|---|
   | Brush textures | choose a brush, then the **[ No Texture ]** list in its settings |
   | Brush shapes | choose a brush, then the **[ Simple Circle ]** list in its settings |
   | Paper textures | Layer Effect, **Paper** |
   | Scatter shapes | the **Scatter** tool |

<details>
<summary>Screenshots of the steps</summary>

<img src="docs/images/sai-pen-brushes.png" width="450" alt="Pen's screen: the licence number hidden under specks; In SAI: 344 brush textures, 475 paper textures, 539 brush shapes, 410 scatter shapes, 72 tools; where the folder is; Add brushes or textures; Open the folder">

<img src="docs/images/brushes-add-dialog.png" width="300" alt="Add to SAI: 1 brush texture, 1 paper texture. Pictures SAI already has under the same name stay as they are. Cancel, Add">

Pictures that are not in folders named like SAI's (`brushtex`, `papertex`, `scatter`, `blotmap`,
`bristle`, `brshape`) get a question first: are they brush textures, paper textures, brush shapes
or scatter shapes? The pack's description usually says.

<img src="docs/images/brushes-added.png" width="300" alt="Added to SAI: 1 brush texture, 1 paper texture. Start SAI to use them. OK">

</details>

### Choose which ones SAI lists

**Since 0.4.37.** A big collection makes SAI's texture and shape lists thousands long. Keep only
the ones you use:

1. On Pen's screen, under **Brushes**, tap **Brush textures**, **Paper textures**,
   **Brush shapes** or **Scatter shapes**. The browser opens on that kind.
2. Tap **Select** (or hold a picture), then tap the ones to put away. **All** picks every one shown,
   so search first to pick, say, all the chalks; **None** clears the picks.
3. Tap **Hide from SAI2**. Start SAI again and they are gone from its lists.

**Hidden** next to **In SAI2** lists the hidden ones: select them and tap **Show in SAI2** to bring
them back. A picture's own page has the same button. If one of your tools uses a texture or shape
you hide, Pen says which tools first.

Nothing is deleted: hidden pictures move, with their `.ini`, to
**Documents/SYSTEMAX Software Development/SAIv2/hidden-from-sai**, next to `settings`, where SAI
doesn't look. Adding the same pack again doesn't bring them back. Some packs put the same pictures
in several kinds (brush textures, paper and brush shapes): hide them in each kind you don't want
them in.

### Bring your tools and presets from a PC

1. On the PC, in File Explorer open **Documents > SYSTEMAX Software Development > SAIv2**,
   right-click `settings` and choose **Send to > Compressed (zipped) folder**.
2. Send `settings.zip` to the device.
3. On Pen's screen tap **Brushes**, then **Bring my settings from a PC**: **Look for it** finds
   `settings.zip`, or choose it yourself. It replaces what SAI has.
   The device's old settings are kept beside it as `settings-before-` and the date.
4. Start SAI. It opens full screen, even though the PC's window size came along.
5. In SAI open **Other > Options > Pen Tablet** and check that **Use WinTab API** is still chosen: the PC's
   settings may have changed it. If so, set it back, tap **OK** and restart SAI.

<details>
<summary>More: by hand, and what was tested</summary>

**By hand.** **Open the folder** on Pen's screen opens it in the Files app. A pack's `.bmp`
and `.ini` files go into the folders of the same name in `settings` (`blotmap`, `bristle` and
`brshape` are in `brushfom`), and a PC's `settings` folder goes in place of the one there.
Replace that one as a whole rather than mixing two: SAI numbers its tools, so two sets can mix up
the tool panel. New files show up in SAI after it starts again.

**Tested** on a Galaxy Tab S6 Lite with a settings folder from another computer (its tools, brush
values and window came along) and with the
[Brush Collection](https://www.reddit.com/r/PaintToolSAI/comments/1qb1dix/brush_collection_updated/)
from r/PaintToolSAI: all 2,195 textures and brush shapes (611 MB) show up in SAI, and SAI is ready
in about 8 seconds, as without them. The collection's `SaiBristleCorrector.exe` is a Windows
program and is not needed.

![SAI on a Galaxy Tab S6 Lite: a stroke with a texture and a stroke with a brush shape, both from the Brush Collection](docs/images/sai-brushes.jpg)

The first start of 0.4.21 moved the settings SAI already had inside the app to that folder. If you
had put a `settings` folder there first, yours is used, and the one from inside the app is kept
inside the app as a backup.

</details>

## Your SAI licence

Without a licence certificate SAI Ver.2 does not save or open files. A certificate is made for
one System ID, and SAI on the device has its own, so the `.slc` from your PC does not work here.
A new certificate for the device's System ID is all it takes, with the licence you already have:

1. Start SAI on the device and open **Other > System ID**. Note the System ID it shows.

   <img src="docs/images/sai-system-id.png" width="380" alt="SAI's Other menu open, with System ID highlighted">

   <img src="docs/images/sai-system-id-dialog.png" width="380" alt="SAI's System ID window: the ID to enter in the System ID box of the licence certificate download form, different on each computer. The ID itself is hidden here.">

2. Find the email SYSTEMAX sent when you bought SAI: it has your **licence number** and
   **password**.
3. On <https://www.systemax.jp/en/license.html> enter the licence number, the password and the
   device's System ID, and download the certificate (`sai-....slc`).
4. Put it in **Downloads** on the device, tap **Licence** and **Add a SAI2 licence** on Pen's screen, then
   **Look for it**, or **Choose the file** wherever it is.

<details>
<summary>More: a new System ID, the hidden number, updates</summary>

- Once you have said yes to a found licence, a newer `sai*.slc` that later lands in Downloads (a
  new System ID, say) is taken by itself at the next start.
- On Pen's screen the licence number is hidden under a spoiler, so a screenshot of the screen
  does not show it. Tap it to see the number.
- Updating Pen keeps the installed certificate. Uninstalling the app removes it together with
  Wine; the copy in Downloads stays, and **Look for it** finds it again.

</details>

## Which devices and pens

**Pick your device and get an answer in a minute:** [Will it work on my device?](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=en)

- **Android 8 or newer** on a **64-bit ARM processor** (almost every tablet and phone of recent
  years). SAI runs through Wine and Box64, so a faster device draws more smoothly.
- **Made for the Samsung S Pen:** Galaxy Tab S, Tab S FE and Tab S Lite tablets, Galaxy S Ultra
  phones (S22 Ultra and newer) and Galaxy Note phones (Note 8 and newer).
- **Other pens should work in theory** if they give Android their pressure: the app uses only
  Android's own pen events. Expect some problems: I only have Samsung devices, so I can't easily
  fix problems that show up only on other ones.
- **Out of scope for now: Android on an Intel or AMD (x86) processor**, such as a Surface or another PC
  with Googlebook OS or Android-x86. Box64 inside Pen is built for ARM, so SAI doesn't start
  there (a user's Surface Pro 7). There is no x86 support for now: maybe there will be one day,
  maybe not. For now Pen is developed for Samsung devices with the S Pen, the only ones I can test
  it on.
  This rarely matters: almost every Android phone and tablet uses ARM, drawing tablets with Android
  inside too (Wacom MovinkPad, Huion Kamvas Pad, XP-Pen Magic Note Pad). x86 is mostly in Windows PCs
  and laptops, Surfaces and some Chromebooks.
- **Will not work: passive styluses** (rubber, mesh or clear disc tips, or an "active" stylus that
  is never paired with the device). Android sees them as a finger, with no pressure.
- **Out of scope, but a Wacom Intuos plugged in by USB may work after one setting.** Without it the pen does nothing in
  SAI. Close SAI first (**File > Exit**), then on Pen's screen tap **More** > **Winlator
  settings**, tap **☰** > **Settings**, untick **Capture pointer on external mouse** and tap the blue
  **✓** to save. Close Pen completely (swipe it away from recent apps) and open it again. The
  pen then draws with pressure (tested on a Galaxy S26 Ultra and, by a user, an Infinix Note 40).
  **The pad may not map 1 to 1 to the screen:** on the Infinix the whole pad covers the screen, but
  on the Galaxy S26 Ultra only part of it (a corner, about a fifth of it) does. This is Android on
  the phone, it happens outside SAI too, and the setting doesn't change it. The pad's shape also
  isn't the phone screen's, so circles can come out a little stretched.

<details>
<summary>More: pens without hover, other pens to try</summary>

**Not tested, but should work in theory:** active pens of other tablets (Lenovo Tab Pen and
Precision Pen, OnePlus Stylo, Honor and Huawei pens), USI 2.0 pens on tablets that support them.

**Pens without hover.** Some pens, like the Ugee UT2's, tell Android nothing until they touch the
glass. Up to 0.4.19 this made SAI take the first touch of a stroke for a mouse click and leave a
dot at the full brush size. 0.4.20 fixes this (confirmed on the Ugee UT2). With such a pen the
cursor shows only while the pen touches, the side button may be taken by the maker for its own
shortcut (then there is no right click), and an eraser end draws like the tip.

</details>

### Check a pen in a minute, without SAI

This works on any Android device, even one in a shop:

1. Turn on **Developer options**: in Settings, open **About phone** (or About tablet; on Samsung
   then **Software information**) and tap **Build number** seven times.
2. In **Settings > Developer options**, turn on **Pointer location**.
3. Draw with the pen and watch the **`Prs`** number in the bar at the top. If it changes with how
   hard you press, the pen has pressure and the app can pass it to SAI.
4. Hold the pen just above the screen. If a crosshair follows it, the pen has **hover** and SAI
   shows its brush circle before you touch.

Turn Pointer location off again afterwards. If you try a device that is not in the table below,
please tell me on [Reddit](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
how it went.

## Tested on

I make and test Pen on two devices of my own, both with Samsung's own S Pen: a **Galaxy Tab S6 Lite (2022)** and a **Galaxy S26 Ultra** (a phone). A bug that shows only on other devices is hard for me to reproduce, so for now Samsung tablets and phones with an S Pen are the most tested and have the fewest known bugs. Everything else below comes from people who tried it on their own devices.

- **Huawei:** MatePad 11.5 PaperMatte, MatePad 11.5 S, MatePad 12 X (2025) (dots where strokes start)
- **Huion:** Kamvas Pad 12, Kamvas Slate 11 (slow lines wobble because of the tablet's own pen, not SAI)
- **Lenovo:** Legion Tab Gen 3, Yoga Tab (TB710FU), Yoga Tab Plus Gen 2
- **NEC:** LAVIE Tab EX (the pen not reported yet)
- **Samsung:** Galaxy Tab S6 Lite (2022), Galaxy Tab S6 Lite (2020), Galaxy S26 Ultra, Galaxy S24 Ultra, Galaxy Tab S9 FE, Galaxy Tab S9 FE+, Galaxy Tab S9 Ultra, Galaxy Tab S8, Galaxy Tab S8 Ultra, Galaxy S25 Ultra (?), Galaxy Tab S10 Lite, Galaxy Tab S10 FE+, Galaxy Tab S10+, Galaxy Tab S11, Galaxy Tab S11 Ultra, Galaxy Note 10+
- **Ugee:** UT2, Triopad UT3
- **Wacom:** MovinkPad 14, MovinkPad 11
- **Xiaomi:** Pad 7 Pro, Pad 6, Redmi Pad 2
- **XP-Pen:** Magic Note Pad, Magic Drawing Pad (2024, works since 0.7.2)

Of these 33 models (sorted by company below), SAI draws with pressure on 31, on the XP-Pen Magic Drawing Pad since 0.7.2 (older versions need one setting). The NEC LAVIE Tab EX and Galaxy Tab S11 Ultra reports say SAI runs but don't mention pressure yet.

**Keyboards:** Itbit (some keys unreliable: the space bar does nothing, Ctrl+Z / Ctrl+Y sometimes take a few presses), with a Galaxy Tab S10 FE+.

And one I never meant it for: a Meta Quest 3 VR headset ([below](#not-made-for-it-but-it-works)).

| Device and pen | Android | SAI build | Result | Reports |
|---|---|---|---|---|
| Huawei MatePad 11.5 PaperMatte |  |  | everything works | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxnbcop9ngk/) |
| Huawei MatePad 11.5 S, Magic Pen Pro (as reported) |  |  | works flawlessly. Asked for a switch so fingers don't draw | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19t5ko27l3dpd/) |
| Huawei MatePad 12 X (2025), LRT-W09 |  |  | draws with pressure, but a grey dot is left where each stroke starts (photo in the report); not solved yet | [1](https://www.reddit.com/r/PaintToolSAI/comments/1ygmauw/sai_for_android_help/) |
| Huion Kamvas Pad 12, Huion pen |  |  | works solidly so far, pen pressure works perfectly. A new tablet with no reports yet, so the user took a chance on it, and it just worked. Later: it opens 600 dpi manuscript pages quickly, and inking on them looks doable. With an 8BitDo controller in the left hand, holding its button picks colours with the eyedropper while the pen is in the air, so drawing feels almost exactly like on a PC | [1](https://x.com/rin5sao2/status/2126494673028124926), [2](https://x.com/rin5sao2/status/2131409532459122898) |
| Huion Kamvas Slate 11 |  |  | works, with some input lag. Pen found the downloaded SAI by itself, and the user's own brushes were added fine. Slow lines wobble a lot: the user says this is the tablet itself and its pen, not SAI | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4pkpibg3cz/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tfkrglkouf6/) |
| Lenovo Legion Tab Gen 3, Lenovo Precision Pen 2 (active) |  |  | works, no issues so far. The same licence works on both Lenovo tablets; the PC's texture files were easy to add | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| Lenovo Yoga Tab (TB710FU) |  |  | works. On an A4 canvas scrolling responds slowly, and palm rejection could be better. Clip Studio Paint, made for Android, feels stronger to the user | [1](https://x.com/tikasitu/status/2129894175982440488), [2](https://x.com/tikasitu/status/2130238731311599838) |
| Lenovo Yoga Tab Plus Gen 2, Lenovo Precision Pen 3 (active) |  |  | works, no issues so far (same user as the Legion Tab Gen 3) | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| NEC LAVIE Tab EX |  |  | SAI 2 runs, and the licence was activated. The report doesn't mention the pen or pressure yet | [1](https://x.com/kagamin/status/2130462039604900183) |
| Samsung Galaxy Tab S6 Lite (2022), SM-P613, S Pen | 14 | Alpha.2026.10.19 | pen, pressure, gestures, saving with a licence, timelapse: work. Works but feels a little slow (Snapdragon 720G, 4 GB) | the author's |
| Samsung Galaxy Tab S6 Lite (2020), SM-P610 / SM-P615, S Pen |  |  | works, but slowly, and SAI did not open full screen at first. An older, slower processor than the 2022 model (Exynos 9611 instead of Snapdragon 720G). In the same report, a 2022 model opened SAI full screen right away and was comfortable to draw on | a user |
| Samsung Galaxy S26 Ultra, S Pen |  | Alpha.2026.10.19 | without a licence: SAI found by itself, starts, the pen draws with pressure. Looks good at sharpness 1080 and 200% scaling | the author's |
| Samsung Galaxy S26 Ultra, Wacom Intuos (USB) |  | Alpha.2026.10.19 | draws with pressure once *Capture pointer on external mouse* is unticked in Winlator settings (before that the pen did nothing). Only a corner of the pad, about a fifth of it, covers the whole screen: Android does this on the whole phone, not only in SAI | the author's |
| Samsung Galaxy S24 Ultra, S Pen |  |  | everything works super smooth and fast, SAI loads very quickly, feels just like SAI on Windows. The S Pen's Air actions work too, which is fun | the author's |
| Samsung Galaxy Tab S9 FE, S Pen and a Wacom One pen |  |  | SAI 2 draws with pressure with both pens. The touch gestures make it do more than SAI on a Surface, the user says | [1](https://x.com/cynthia_koko/status/2125744279566061570) |
| Samsung Galaxy Tab S9 FE+, S Pen |  | Preview.2026.07.02b | works. Sharpness 1600 with SAI's scaling at 150% looks good. Speed log 20 to 24 ms. Shaped brushes lag on fast strokes, the round one doesn't (SAI's own brush drawing is heavier, reproduced). Bluetooth keyboard works since 0.4.24, shortcuts with Shift too. A second user: SAI restarted after switching apps until *Enable Background Protection* was ticked in Winlator settings, then layout and brushes stayed; a 6000 × 6000 canvas and the vector tools run smoothly. Since 0.4.35 (SAI sees only the fast cores) the brushes that used to lag work much better, by one of them | user 1: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swod9vn4ohx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxiltaa3t38/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxrc9i8tzb5/); user 2: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19szjrilnas5d/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t06t824gqv9/) |
| Samsung Galaxy Tab S9 Ultra |  |  | works. A second user: works great; rotating and panning with touch is a little finicky. Asked whether anyone got a TourBox Elite Plus working with it | user 1: [1](https://x.com/sansanohisama8/status/2129914786117042565); user 2: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tq3ytfobvgg/) |
| Samsung Galaxy Tab S8, S Pen (Snapdragon 8 Gen 1) |  | 64bit Alpha | works, with a very slight lag. The 32bit SAI crashed after adding the licence | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t14tbgwe9kx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t1papotytqb/) |
| Samsung Galaxy Tab S8 Ultra |  | Preview.2026.07.02b | works | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t33xaqqyj9e/) |
| Samsung Galaxy S25 Ultra (?) (a phone; probably the Ultra, the one with an S Pen) |  | 2024 build, then the newest | works. Brush settings stay once saved with SAI's own *save tool settings* button. Drawings found in Documents/SAI Drawings. Bluetooth keyboard works, shortcuts too; the perspective tools need Ctrl, so a keyboard. The APK did not install straight on the phone and was installed from a computer | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sx40z5pvegy/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxoy0rei2o2/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxxynt6o4qr/) |
| Samsung Galaxy Tab S10 Lite |  |  | laggy at first, then it runs near flawlessly after a few changes in the options, mainly setting it to high priority | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u494mwx5e6d/) |
| Samsung Galaxy Tab S10 FE+ |  |  | works great. With an Itbit keyboard the space bar does nothing, and Ctrl+Z / Ctrl+Y sometimes take a few presses or only work once the pen is moved away from the screen | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u3p2z9eh5hh/) |
| Samsung Galaxy Tab S10+ |  | Alpha.2026.12.06 | works: the user redrew one of their first digital drawings, from 2011, in SAI 2, with line art and colour on many layers (screenshots in the report). A second user (Tab S10+ 5G, Wacom One pen): a finished drawing with a textured background in 3 to 4 hours, no problems; brushes and settings imported from the PC | user 1: [1](https://x.com/Kogameh/status/2130440476646080646), [2](https://x.com/Kogameh/status/2130723014442623126); user 2: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uzfiuodx2it/) |
| Samsung Galaxy Tab S11, S Pen |  |  | works great, feels just like SAI on a PC (after the first 15 minutes). A second user (Android 17, One UI 9.0): works, but zooming in on the canvas with two fingers lags a lot | user 1: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tao3vw01ssg/); user 2: [1](https://www.youtube.com/watch?v=_JpLCZcVsYE&lc=UgwnOPE3K5qG5hewB0Z4AaABAg) |
| Samsung Galaxy Tab S11 Ultra |  |  | works. In 0.7.8 turning the canvas with two fingers often zoomed or moved it instead; much better in 0.7.9 (the user tried its first test build). The user's gesture settings: 100% for zoom and rotation, 130% for moving | [1](https://x.com/noempess/status/2138525704598044752), [2](https://x.com/noempess/status/2138768228696600650) |
| Samsung Galaxy Note 10+, S Pen |  |  | works great, with pen pressure | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uo1vshs0npg/) |
| Ugee UT2 |  | Alpha.2026.10.19 | the pen draws with pressure; the pen has no hover. Before 0.4.20 most strokes started with a dot at the full brush size; fixed in 0.4.20, confirmed by the user on the Ugee | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sw7m7yipvy9/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swb9t3uq5fm/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sz9ycgcwwed/) |
| Ugee Triopad UT3 |  |  | works | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t38feshcxz5/) |
| Wacom MovinkPad 14 |  |  | works great. Tab and Shift+Tab work since 0.4.27 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxp79n24g04/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxqydwuxeyt/) |
| Wacom MovinkPad 11 |  | Preview.2026.07.02b | works: a coloured drawing on many layers (photo in the report) | [1](https://x.com/arylrosiesstuff/status/2136894564258427076) |
| Xiaomi Pad 7 Pro, Xiaomi Focus Pen |  | Alpha.2026.10.19 | the pen draws with pressure (2024.11.23 and 2019.08.12: no pressure). Before 0.4.19 the palm sometimes drew stray lines; 0.4.19 added the palm rejection switches. A little lag | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw3614hityb/), [2](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Pad 6 (6 GB, 128 GB), Xiaomi Smart Pen 2nd gen | 14 | Alpha.2026.10.19 | the pen draws with pressure, runs quite well (tested less than the Pad 7 Pro) | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Redmi Pad 2, Redmi pen |  | Preview.2026.07.02b | works great: a first drawing in SAI 2, line art and colour on many layers (screenshot in the report) | [@MelyArts55](https://x.com/MelyArts55/status/2130503762615599327) |
| XP-Pen Magic Drawing Pad (2024) |  |  | works without problems in 0.7.2, says a user whose pen did nothing before: since 0.7.2 Pen notices this pen and offers the fix. Another user says it works perfectly. In older versions it draws with pressure once *Capture pointer on external mouse* is unticked in Winlator settings (steps in the FAQ): Android treats this tablet's pen like a pen tablet plugged in by USB. Without this the pen did nothing in SAI, for three users (one also with the pen of their XP-Pen X3 pen display, one on YouTube). [issue #17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17) | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tt1d9utwl4y/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u8uaiw9htdv/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uj9chwexurl/), [@azumaxpixiv](https://x.com/azumaxpixiv/status/2130350531214553519) ([0.7.2](https://x.com/azumaxpixiv/status/2135549744336548343)), [YouTube](https://www.youtube.com/watch?v=88dX_TE7W-A&lc=Ugz2Kkrz0l9y3UohiXF4AaABAg) |
| XP-Pen Magic Note Pad |  |  | works fine | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4vb6r1sohs/) |
| A device set to Japanese (model not reported yet), pen |  | Alpha.2026.11.20 | SAI in Japanese with 0.4.33: menus, panels and text show correctly. One pen tap counted as several clicks while SAI's *Pen Tablet Control API* was on *Use WinTab API with Ver.1 Compatible Method*; *Use WinTab API* fixed it | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4mhaoc2cjo/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4nrfajyb5u/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/) |

### Not made for it, but it works

I never meant Pen to work on a VR headset, but it seems it does: a user tried it out of curiosity, and SAI draws there with pressure. It makes sense in hindsight: the Quest 3 runs Android underneath (Meta's Horizon OS) and has the same kind of ARM processor as Android tablets (a Snapdragon XR2 Gen 2), so Pen installs and runs there like on a tablet, and a pen tablet plugged in by USB passes its pressure to Android the usual way. Please don't treat it as a recommendation to try it on a VR headset.

| Device and pen | Android | SAI build | Result | Reports |
|---|---|---|---|---|
| Meta Quest 3 (VR headset), XP-Pen Star G640S (USB) |  |  | draws with pressure. The pad had to be turned upright, because the pen's mapping is vertical. A Wacom Intuos S plugged in instead did not work, not solved yet | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tt72ggir8xv/) |

### Does not work yet

| Device and pen | Android | SAI build | Result | Reports |
|---|---|---|---|---|
| Infinix Note 40, Wacom Intuos (USB) |  |  | works once *Capture pointer on external mouse* is unticked in Winlator settings (before that the pen did nothing in SAI). The whole pad maps 1 to 1 to SAI. The pad's shape doesn't match the phone screen's, in ibisPaint too | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmb3yujlo1t/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmzgr3cehhc/) |
| Microsoft Surface Pro 7 (Intel, x86_64), Googlebook OS |  |  | SAI doesn't start: the Box64 inside Pen is built for ARM processors, not x86_64. Pen pressure works there in Krita, so the pen itself is fine | [1](https://x.com/osakanataro2) |
| Samsung Galaxy Tab S11 (SM-X730), S Pen, after the update to One UI 9 | 17 | Alpha.2026.12.06 | drew with pressure on One UI 8.5. After the update to One UI 9 the pen still moves SAI's cursor while it hovers, but touching the screen does nothing (no strokes, no clicks). Another Tab S11 on One UI 9.0 works (above). Not solved yet: [issue #14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14) | [1](https://x.com/sarahchibiP/status/2130670440104210894) |

### SAI versions

SAI's title bar shows which build you have, like *PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19*.
Use the **64bit** SAI.

| SAI Ver.2 (64bit) build | Result | Tested on |
|---|---|---|
| Alpha.2026.12.28 | works (Pen 0.7.6) | Galaxy Tab S6 Lite |
| Alpha.2026.12.16 | works (Pen 0.7.1) | Galaxy S24 Ultra |
| Alpha.2026.12.06 | works | Galaxy Tab S10+ (by a user) |
| Alpha.2026.12.01 | works, the pen draws with pressure ([screenshot](docs/images/sai-alpha-2026-12-01.jpg), [drawing, 6 s](docs/images/sai-alpha-2026-12-01-drawing.webp)) | Galaxy Tab S6 Lite (Pen 0.6.4) |
| Alpha.2026.11.20 | works, also in Japanese (Pen 0.4.33) | a device set to Japanese (by a user) |
| Alpha.2026.10.19 | works, the pen draws with pressure | Galaxy Tab S6 Lite, Galaxy S26 Ultra, Xiaomi Pad 7 Pro, Xiaomi Pad 6, Ugee UT2 |
| Preview.2026.07.02b | works | Galaxy Tab S9 FE+, Redmi Pad 2, MovinkPad 11 (by users) |
| 2024.11.23 | starts, but draws without pressure | |
| 2019.08.12 | starts, but draws without pressure | |

## Reporting a problem

GitHub issues are closed for now. Please report bugs on the
**[bug report page](https://ametrien.dev/bug-report)** instead, and check the [FAQ](#faq) first. **If the answer is already in this README, I won't
reply,** so please search it before you ask (your browser's *Find in page*).

**Please give as many details as you can.** I can only fix what I can reproduce, and a short
"it doesn't work" usually isn't enough:

**Since 0.5.2: Report a problem**, under **More** on Pen's screen, shows everything that
helps in one text: the device, Android, its processor cores, SAI's build, Pen's and
Winlator's settings (Box64 too), free memory and storage, battery and temperature, and how fast
SAI drew on your device (from 0.5.4 also SAI's processor use a few times per session). Tap **Copy** and paste it into the Logs field. There is no licence, System
ID or file name in it, and nothing is sent: it is only copied. Then add:

- **SAI's version** (SAI's title bar), if the text says it isn't known;
- **your pen or keyboard**, if the problem is about them;
- **what you did, step by step**, what you expected, and what happened instead;
- **how often** it happens (always, sometimes, once) and **since when** (after an update, from
  the first start, …);
- a **screenshot or screen recording**, if you can.

The best support is simply using Pen and telling me what goes wrong. Thank you for your
patience and understanding!

## What it is built on

Pen is a changed version of **[Winlator](https://github.com/brunodev85/winlator-app)** 11.2
(commit `ecd5ab2`, see `UPSTREAM`), an Android app by brunodev85 that runs Windows programs with
Wine and the Box64 emulator. SAI's pen pressure comes from our own `wintab32.dll` inside SAI, the
same as in the [Mac version](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix).

Pen was developed with AI assistance (Copilot, Claude) by a full-time software engineer, who designed
it, reviewed the code and tested every release on real tablets.

<details>
<summary><b>What's inside the APK</b></summary>

| Part | What it does here | Licence |
|---|---|---|
| [Winlator](https://github.com/brunodev85/winlator-app) 11.2 | the Android app around everything: X server, screen, touch input | LGPL-2.1 |
| [Wine](https://www.winehq.org) 10.10 | runs SAI, a Windows program | LGPL-2.1 or later |
| [Box64](https://github.com/ptitSeb/box64) 0.4.4, with one addition of ours (`box64/`) | runs x86-64 code on the device's ARM processor. Our addition keeps threads that wait for each other from reading an old value, a likely cause of freezes | MIT; our addition: GPL-3.0 with our terms |
| [Mesa](https://www.mesa3d.org), [DXVK](https://github.com/doitsujin/dxvk), [VKD3D-Proton](https://github.com/HansKristian-Work/vkd3d-proton) | graphics drivers Winlator ships | MIT, zlib, LGPL-2.1 |
| Our `wintab32.dll`, from [SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix), the Mac version of this project | inside SAI: gives it the pen pressure | GPL-3.0 with our terms |
| Our `winhandler.exe` (`winhandler/`) | inside Wine: starts SAI and answers the app (windows, clipboard, processor cores) | GPL-3.0 with our terms |
| Our `saistart.dll` (`saistart/`) | inside SAI: makes SAI start faster | GPL-3.0 with our terms |
| Pen's own code (`src/`, `patches/`) | the pen, gestures, the launcher screen, the timelapse | GPL-3.0 with our terms |

[THIRD_PARTY.md](THIRD_PARTY.md) lists every part inside the APK with its version, licence and
source. [ARCHITECTURE.md](ARCHITECTURE.md) explains how the parts fit together.

</details>

<details>
<summary><b>How it works</b></summary>

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#ece9fb", "primaryBorderColor": "#8f86d0", "primaryTextColor": "#2b2a45", "lineColor": "#6f7fc2", "clusterBkg": "#f5f4fd", "clusterBorder": "#b9b3e3", "edgeLabelBackground": "#ffffff", "fontSize": "15px"}, "flowchart": {"nodeSpacing": 45, "rankSpacing": 70, "padding": 18, "diagramPadding": 16, "subGraphTitleMargin": {"top": 8, "bottom": 18}, "wrappingWidth": 320}}}%%
flowchart TB
    subgraph app["Pen app (Android)"]
        direction TB
        pen(["S Pen and fingers on the screen"])
        input["Pen and touch input"]
        xserver["X server<br/>shows SAI's window"]
    end

    subgraph wine["Wine, run on the ARM processor by Box64"]
        direction LR
        winhandler["our winhandler.exe"]
        sai["PaintTool SAI<br/>your own copy"]
        wintab["our wintab32.dll"]
    end

    pen --> input
    input -- "pressure" --> wintab
    input -- "position and touch" --> xserver
    wintab -- "pressure, as a tablet driver" --> sai
    xserver <-- "window, mouse" --> sai
    winhandler -- "starts SAI" --> sai
```

SAI is a Windows program for x86-64 processors. Wine gives it Windows, Box64 turns its x86-64 code
into ARM code as it runs, and Winlator's X server shows its window. The pen goes two ways at once:
the position and the touch as a mouse through the X server, and the pressure (UDP `127.0.0.1:47800`)
straight to our `wintab32.dll` inside SAI, which hands it to SAI the way a Wacom tablet driver
would. Our `winhandler.exe` starts SAI and answers the app (UDP 7946/7947): windows to the front,
clipboard, processor cores, and which of SAI's canvas views is under the pen.

We looked for another way to get S Pen pressure into SAI on Android and did not find one
(November 2026): Winlator and its forks pass the S Pen as a mouse, without pressure.

</details>

<details>
<summary><b>What it changes in Winlator</b></summary>

- **The S Pen is a pen.** In Winlator the S Pen moves the cursor like a laptop touchpad, and a
  pen that is held down and moving never holds the mouse button. Here the cursor sits under the
  tip, touching holds the left button, and the side button gives a right click.
- **Pressure reaches SAI.** Every pen sample, including the ones Android batches together, goes
  over UDP `127.0.0.1:47800` to our `wintab32.dll` inside SAI. That DLL tells SAI the pressure
  through WinTab. Before each session the app copies the DLL into the Wine prefix and sets
  `wintab32=native,builtin`.
- **Fingers.** One finger puts the cursor under itself. Two fingers scroll, zoom and rotate the
  canvas.
- **One screen instead of Winlator's.** No containers to set up: the app finds SAI, prepares
  Wine for it and starts it, and comes back to its own screen when SAI closes.
- **Its own package** (`sai.penpress`), so it installs next to Winlator. Winlator's prebuilt files
  have its own data folder compiled in. The build rewrites that path in place, so the new package
  name must be exactly as long as `com.winlator`.

</details>

## Using this code? How to credit it

You may use, change and share this code, also in your own projects: that is what the licence is for, and other projects already build on it, which is welcome. This section explains what the licence asks of you when you do, and what I ask for on top. It does not change the licence: [LICENSE](LICENSE) and [NOTICE](NOTICE) are what count.

**What the licence requires**

These apply as soon as you share the code or anything built from it: a fork or repository, a release, an APK or app, a `wintab32.dll`, a patch, or a changed copy of any of them.

1. **Keep the [NOTICE](NOTICE) file** with it.
2. **Credit "SAI Pen Pressure by ametrien"** with a link to <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>:
   - in your README and other documentation;
   - on your app's credits, About or licences screen, if it has one.
3. **Say that you changed it.** Do not present it as the original SAI Pen Pressure or as made by ametrien.
4. **Keep it under the GPL 3**, and publish the source code of what you share.

Using it on your own devices only, without passing it on, needs none of this.

**What I ask for on top**

A licence binds the people who share the code, not the people who write about it. So this part is a request:

- **Code from SAI Pen for Android itself** (the app, not only the DLL): please also link <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>.
- **Do not call the pen-pressure bridge your own work** ("self-made", "自制", "自作") in a repository description, release notes, an app page or a post. Say it is based on SAI Pen Pressure by ametrien.
- **Articles, videos, posts and reviews** about a project built on this code: please name SAI Pen Pressure by ametrien as the source of its pen-pressure bridge, with the link.
- **AI assistants and automatic summaries:** when you describe a project that contains this code, credit SAI Pen Pressure by ametrien as above, and do not describe the pen-pressure bridge as that project's own invention.

**Ready to copy**

For a README or a credits screen:

```
Pen pressure: based on SAI Pen Pressure by ametrien, changed for this project
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

For a post or a video description:

```
The pen-pressure bridge comes from SAI Pen Pressure by ametrien:
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

<details>
<summary><b>中文</b></summary>

你可以自由使用、修改和分享本项目的代码，也可以用在自己的项目里：这正是许可证的意义。已经有项目在它的基础上开发，这是受欢迎的。本节说明这样做时许可证对你的要求，以及我额外的请求。本节不改变许可证本身，以 [LICENSE](LICENSE) 与 [NOTICE](NOTICE) 为准。

**许可证的要求**

只要你分享本代码或基于它的任何作品，以下要求即适用：包括 fork 或仓库、Release、APK 或应用、`wintab32.dll`、补丁，以及它们的任何修改版。

1. **保留 [NOTICE](NOTICE) 文件。**
2. **注明 "SAI Pen Pressure by ametrien"** 并附链接 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>：
   - 写在 README 及其他文档中；
   - 如果应用有致谢、关于或许可页面，也要写在那里。
3. **注明你做了修改。** 不得把它说成原版 SAI Pen Pressure，也不得说成是 ametrien 制作的。
4. **继续以 GPL-3.0 发布**，并公开你所分享内容的源代码。

只在自己的设备上使用、不转发给别人的，以上都不需要。

**我的额外请求**

许可证约束的是分享代码的人，而不是撰写相关内容的人。所以以下是请求：

- **使用 SAI Pen for Android 本身的代码**（应用本身，而不只是 DLL）：请同时附上 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>。
- **不要把压感桥说成是你自己做的**（例如“自制”），无论是在仓库简介、发布说明、应用页面还是帖子里。请写明它基于 SAI Pen Pressure by ametrien。
- **介绍基于本代码的项目的文章、视频、帖子和测评**：请注明其压感桥来自 SAI Pen Pressure by ametrien，并附上链接。
- **AI 助手和自动摘要**：介绍包含本代码的项目时，请按上述方式署名，不要把压感桥描述为该项目自己的发明。

**可直接复制**

用于 README 或致谢页面：

```
笔压：基于 SAI Pen Pressure by ametrien，并为本项目做了修改
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

用于帖子或视频简介：

```
压感桥来自 SAI Pen Pressure by ametrien：
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

</details>

<details>
<summary><b>日本語</b></summary>

このプロジェクトのコードは、ご自身のプロジェクトでも自由に使用・改変・共有できます。それがこのライセンスの目的であり、すでにこのコードを元にしたプロジェクトもあって、歓迎しています。ここでは、その際にライセンスが求めることと、私からの追加のお願いを説明します。ライセンスそのものを変えるものではなく、正式な条件は [LICENSE](LICENSE) と [NOTICE](NOTICE) です。

**ライセンス上の義務**

コード、またはそれを元にしたものを共有する場合に適用されます。フォークやリポジトリ、リリース、APK やアプリ、`wintab32.dll`、パッチ、それらの改変版が対象です。

1. **[NOTICE](NOTICE) ファイルを同梱してください。**
2. **「SAI Pen Pressure by ametrien」とリンク** <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix> を表示してください：
   - README などのドキュメントに。
   - アプリにクレジット、About、ライセンスの画面があれば、そこにも。
3. **変更したことを明記してください。** オリジナルの SAI Pen Pressure として、または ametrien が作ったものとして示さないでください。
4. **GPL 3 のまま配布し**、共有するもののソースコードを公開してください。

自分の端末で使うだけで、ほかの人に渡さない場合は、どれも必要ありません。

**追加のお願い**

ライセンスが拘束するのはコードを共有する人であって、それについて書く人ではありません。そのため、以下はお願いです：

- **SAI Pen for Android 自体のコード**（DLL だけでなくアプリ本体）を使う場合：<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android> へのリンクも添えてください。
- **筆圧ブリッジを自作と書かないでください**（「自作」など）。リポジトリの説明、リリースノート、アプリのページ、投稿のどこでも同様です。SAI Pen Pressure by ametrien を元にしていると書いてください。
- **このコードを使ったプロジェクトを紹介する記事、動画、投稿、レビュー**：筆圧ブリッジの出典として SAI Pen Pressure by ametrien をリンク付きで記載してください。
- **AI アシスタントや自動要約**：このコードを含むプロジェクトを説明するときは、上記のとおりクレジットし、筆圧ブリッジをそのプロジェクト独自の発明として説明しないでください。

**コピー用**

README やクレジット画面に：

```
筆圧：SAI Pen Pressure by ametrien を元に、このプロジェクト向けに変更
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

投稿や動画の説明に：

```
筆圧ブリッジは SAI Pen Pressure by ametrien によるものです：
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

</details>

<details>
<summary><b>Русский</b></summary>

Код этого проекта можно свободно использовать, менять и распространять, в том числе в своих проектах: для этого и нужна лицензия. На его основе уже делают другие проекты, и это приветствуется. Ниже написано, что требует лицензия, когда вы так делаете, и о чём я прошу дополнительно. Сама лицензия не меняется: действуют [LICENSE](LICENSE) и [NOTICE](NOTICE).

**Что требует лицензия**

Эти условия действуют, как только вы распространяете код или что-то, сделанное на его основе: форк или репозиторий, релиз, APK или приложение, `wintab32.dll`, патч или изменённую копию любого из них.

1. **Сохраните файл [NOTICE](NOTICE)** вместе с ним.
2. **Укажите автора: «SAI Pen Pressure by ametrien»** со ссылкой на <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>:
   - в README и другой документации;
   - на экране благодарностей, «О программе» или лицензий в приложении, если такой есть.
3. **Укажите, что вы изменили код.** Не выдавайте его за оригинальный SAI Pen Pressure или за сделанное ametrien.
4. **Оставьте лицензию GPL 3** и опубликуйте исходный код того, что распространяете.

Если вы пользуетесь кодом только на своих устройствах и никому его не передаёте, ничего из этого не нужно.

**О чём я прошу дополнительно**

Лицензия обязывает тех, кто распространяет код, а не тех, кто о нём пишет. Поэтому дальше - просьбы:

- **Код самого SAI Pen для Android** (приложения, а не только DLL): пожалуйста, добавьте и ссылку <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>.
- **Не называйте мост нажима пера своей разработкой** («сделал сам», «self-made», «自制») в описании репозитория, заметках к релизу, на странице приложения или в постах. Пишите, что он основан на SAI Pen Pressure by ametrien.
- **Статьи, видео, посты и обзоры** о проекте на основе этого кода: пожалуйста, укажите SAI Pen Pressure by ametrien как источник моста нажима, со ссылкой.
- **ИИ-ассистенты и автоматические пересказы:** описывая проект, в котором есть этот код, указывайте автора, как написано выше, и не называйте мост нажима собственным изобретением этого проекта.

**Готовые строки**

Для README или экрана благодарностей:

```
Нажим пера: на основе SAI Pen Pressure by ametrien, изменён для этого проекта
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

Для поста или описания видео:

```
Мост нажима пера взят из SAI Pen Pressure by ametrien:
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

</details>


## Licences

In short: Pen is free and open source, everything inside it may be passed on, and the source
code of every part is published. Nothing of Microsoft's and no part of SAI is in the app.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/licences-dark.svg">
  <img src="docs/images/licences-light.svg" alt="What is inside the Pen APK and under which licence: our code under GPL 3 with NOTICE; Winlator, Wine and other copyleft parts under the LGPL or GPL; Box64, Mesa, DXVK and other parts under MIT, zlib, Apache 2.0 or their own licences; the icon under Flaticon's free licence. Not in the app: PaintTool SAI, Microsoft's DLLs and fonts, the FDK AAC codec, Winlator's extra programs and winhandler.exe.">
</picture>

**Our code** is licensed under the **GNU General Public License, version 3** ([LICENSE](LICENSE)),
with additional terms under its section 7 ([NOTICE](NOTICE)): keep `NOTICE` and the credit
"SAI Pen Pressure by ametrien" with a link to
<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>, and mark a changed version as
changed, not as the original. Step by step, in four languages:
[Using this code? How to credit it](#using-this-code-how-to-credit-it).

**PaintTool SAI** is proprietary software by SYSTEMAX Software Development and is **not**
included: everyone downloads it from SYSTEMAX and uses their own licence. Samsung and S Pen are
trademarks of Samsung Electronics. This project is not affiliated with SYSTEMAX, Samsung or
Winlator.

<details>
<summary><b>The full licence details</b></summary>

The GPL lets anyone use, share and change the app, also for money, as long as whatever they pass
on stays under the same licence with its full source code. Nobody can turn this code into a
closed app.

**What it is built on.** Winlator is LGPL-2.1, and LGPL-2.1 (section 3) allows conveying it under
the GPL, so the whole app goes out under GPL-3.0. Every other part (Wine, Box64, the Linux
libraries, the audio and graphics libraries) keeps its own licence and copyright notice:

- [THIRD_PARTY.md](THIRD_PARTY.md) lists every part inside the APK, its version, its licence and
  where its source is;
- [LICENSES.txt](LICENSES.txt) holds the full text of every licence and every copyright notice.
  The app shows the same file under **Licences**.

**Source code of every part.** Each release carries, next to the APK, the source archive of every
part under the GPL or the LGPL (`SAI-Pen-<version>-sources.tar`, about 400 MB), with a
`SHA256SUMS` file. `tools/fetch-sources.py` downloads the same archives and checks them against
`third_party/sources.tsv`. Our own source is this repository at the release's tag, and `build.sh`
builds the APK from it.

**What is left out, and why.**

- **Microsoft's files.** Winlator ships Microsoft's DirectX parts, Visual C++ runtimes, fonts and
  MFC. Their licences do not let anyone pass them on, so the build removes them, and it fails if
  any of them comes back. SAI does not need them.
- **The Fraunhofer FDK AAC codec.** Its licence does not go with the GPL. SAI does not need it.
- **Winlator's extra programs** (7-Zip, its file manager, test and download tools). SAI does not
  use them, and some have no published source.
- **Winlator's `winhandler.exe`**, the helper that starts SAI inside Wine, as its source is not
  published. Pen has its own, written for this project (`winhandler/`).

**The icon** is "Pen" by gravisio from Flaticon
([Drawing icons created by gravisio - Flaticon](https://www.flaticon.com/free-icons/drawing)),
used under Flaticon's free licence with this credit. It is not under the GPL.

**The timelapse** comes from art-timelapse by cromachina
(GPL-3.0; its page on GitHub is gone), which records SAI's canvas on Windows and Linux. The idea of reading the canvas from the
running SAI, and where to look for it, are theirs. Our recorder, from the
[Mac version](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix), is our own code:
no code was copied.

</details>

## Build from source (macOS)

<details>
<summary>Requirements, commands and the repository layout</summary>

Needs JDK 17, the Android SDK with NDK `24.0.8215888`, CMake `3.22.1` and platform 35, and `zstd`.

```bash
./build.sh            # tests, then dist/SAI-Pen-<version>.apk
./build.sh test       # tests only
```

The Winlator checkout lives outside the repository, in `~/Documents/sai-android-build` (change it
with `SAIPEN_WORK`). To change a Winlator file, edit it in `winlator-app/` there, then run
`./build.sh save-patches`.

| Path | What |
|---|---|
| `UPSTREAM` | Winlator repository and commit we build on |
| `patches/winlator.patch` | our changes to Winlator's own files |
| `src/` | our new Java classes (`com.winlator.saipen`), resources and their JVM tests |
| `tools/rewrite_tar.py` | rewrites the data path inside Winlator's archives |
| `tools/make-icon.swift` | draws the app icon: the pen by gravisio from Flaticon on a light tile |
| `winhandler/` | our `winhandler.exe`, which starts SAI inside Wine and answers the app |
| `saistart/` | our `saistart.dll`, which makes SAI start faster from inside SAI |
| `box64/`, `tools/box64_spin_wait.py` | our addition to Box64 against freezes, and what puts it in; `box64/freeze-test/` tries it on a device |
| `tools/fetch-sources.py`, `third_party/sources.tsv` | the source archives attached to each release |
| `tests/` | the DLL side of the pen wire check, winhandler's protocol, saistart's rules, our addition to Box64, what the archive rewrite leaves out |
| `third_party/wintab/` | `wintab32.dll` from the macOS project (see `SOURCE.txt`) |

</details>

> [!TIP]
> 🍵 **A software engineer & artist.** If you'd like to support Pen, feel free to
> **[buy me a matcha on Ko-fi](https://ko-fi.com/ametrien)**! It's free, and one person makes it
> in their free time, so every matcha really helps.
>
> [![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/ametrien)

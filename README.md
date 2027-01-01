# Pen: run PaintTool SAI on Android with S Pen pressure

**English** · [Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md)

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

**Pen is an unofficial port to run the Windows version of PaintTool SAI Ver.2 on Samsung tablets and
phones, with real S Pen pressure.** It's free, open source, and made by one person in their free time.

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

**[Quick start](#first-time-quick-start)** ·
**[Will it work on my device?](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=en)** ·
**[Guide](GUIDE.md)** ·
**[FAQ](FAQ.md)** ·
**[Watch the demo](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**

<a id="what-is-pen"></a><a id="what-is-sai-pen"></a><a id="contents"></a>

## Before you start

- **Bring your own SAI.** Pen includes neither SAI nor a licence, and doesn't crack SAI or get around its licence. Get
  both only from SYSTEMAX: [download](https://www.systemax.jp/en/sai/devdept.html),
  [buy a licence](https://www.systemax.jp/en/sai/purchase/purchase.php). You buy it once: SYSTEMAX
  [lets you use it](https://www.systemax.jp/en/sai/purchase/purchase.php) on all your own PCs, as long as only
  you use it.
- **It's made for Samsung devices with the S Pen,** the only ones I can test. Other Android devices may
  or may not work: see [what people have tried](DEVICES.md#tested-on). DeX, external screens, pen tablets and
  x86 processors are [out of scope](DEVICES.md#out-of-scope).
- **⛔ Please don't buy a device just for Pen.** There is no guarantee that it will work for you, and an
  Android or One UI update can break it. [Why](DEVICES.md#please-dont-buy-a-device-just-for-pen)
- **It's a beta.** Expect some lag, bugs and rough edges, and save often. You use it at
  your own risk: I'm not responsible for lost work, purchases (such as a SAI licence) or other problems.

**How does it feel?** Very, very smooth on a Galaxy S26 Ultra and S24 Ultra: 10 out of 10. My Galaxy Tab S6 Lite
(2022) gets 7.5 out of 10. It's much slower, but still good for most things: I've drawn on it for about 60 hours, and you can
definitely finish a whole illustration. Think of a B5 page at 300 dpi with a normal number of layers;
big or textured brushes get slow. [More about speed](DEVICES.md#how-fast-is-fast-enough)

I draw with the [front buffer](GUIDE.md#good-to-know-on-the-first-day) on (*Speed > Screen drawing*). The ink follows
the pen much sooner, but moving windows or scrolling can leave [glitches like these](docs/images/readme/front-buffer-leftovers.webp)
for a moment. That's fine with me. Overall I'm very, very pleased, and the only thing I wish for is a little more
performance. People have asked me which tablet I'd pick: here is [what matters to me after all those hours](DEVICES.md#which-tablet-would-you-choose).
Those are only my own thoughts, not advice to buy one.

## First time? Quick start

1. **Install Pen.** Download only the `.apk` from the
   [latest release](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   (about 120 MB, for Android 8 or newer on a 64-bit ARM device), not the "Source code" files or
   `sources.tar`. It's named `SAI-Pen-<version>.apk`, after Pen's old name.
2. **Download SAI Ver.2, 64bit,** from [SYSTEMAX](https://www.systemax.jp/en/sai/devdept.html) and leave
   the zip in Downloads. Not sure which build? Take **2026-07-02b**. Builds from before 2026 draw
   [without pressure](DEVICES.md#sai-versions).
3. **Open Pen,** allow access to files, wait a couple of minutes for the one-time setup, and tap **Start
   SAI2**. In SAI, check that **Other > Options > Pen Tablet** is set to **Use WinTab API**: that's
   where the pressure comes from. Check it again if you bring your settings from a PC.
4. **Add your licence.** SAI has its own System ID on this device, so your PC's certificate doesn't work
   here. Make a new one for free with the licence you own, no need to buy SAI again:
   [step by step](GUIDE.md#your-sai-licence). Without a licence you can try SAI, but not save.
5. **Save on drive `F:\`,** never on `C:\`. `F:\` is **Documents/SAI Drawings** on your device, and it
   stays there even if you uninstall Pen.

<details>
<summary>Screenshots: the right download, and the WinTab setting</summary>

<img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX's download page for SAI Ver.2: two links, 64bit and 32bit, with the 64bit one highlighted">

<img src="docs/images/readme/sai-wintab-api.png" width="600" alt="SAI's Options window, page Pen Tablet, Pen Tablet Control API: Use WinTab API is chosen and highlighted, above Use WinTab API with Ver.1 Compatible Method and Use Windows API">

</details>

**Good to know right away:** pinch to zoom, move or turn two fingers to move or rotate the canvas, tap
two fingers for a right click, and hold four fingers still for Pen's settings. If everything is too
small or too big, change **SAI2's UI size** on Pen's screen. More in
[the first day](GUIDE.md#good-to-know-on-the-first-day).

## What it can do

- **Pen pressure** you can adjust, and [palm rejection](GUIDE.md#palm-rejection)
- **[Touch gestures](GUIDE.md#gestures-and-keyboard)** to zoom, move and rotate the canvas
- **[Virtual keyboard](GUIDE.md#pens-keyboard)** and your own [shortcut buttons](GUIDE.md#on-screen-keys-ctrl-ctrlz-ctrlt) over SAI
- **Bluetooth keyboard** support
- **Left-hand device:** the [8BitDo Micro](FAQ.md#pen-fingers-and-keyboard) (experimental). Others, such as TourBox, are not supported
- **[Your own brushes, textures and settings](GUIDE.md#your-brushes-textures-and-presets)** from your PC
- **[Photo and 3D references](GUIDE.md#references-and-3d-poses)** beside your drawing
- **Detailed statistics,** overall and per drawing
- **[Timelapse](GUIDE.md#timelapse)** of each drawing (experimental)

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="Pen's start screen: Good to draw, and twelve buttons (Drawings, Brushes, Timelapse, Stats, Licence, Pen, Palm, Speed, Keys, Gestures, Language, More), in an older version"><br>
<sub>Newer versions also have Fonts, 3D poses and Help.</sub></p>

[See every screen](GUIDE.md#pen-screen-by-screen) · [What's new](GUIDE.md#whats-new)

## Find your answer

| I want to know about | It's in |
|---|---|
| <a id="good-to-know-on-the-first-day"></a>[Settings for the first day](GUIDE.md#good-to-know-on-the-first-day) | Guide |
| <a id="drawing-in-sai"></a><a id="pens-screen"></a><a id="gestures-and-on-screen-keys-your-way"></a><a id="your-brushes-and-textures"></a><a id="drawings-and-timelapses"></a><a id="your-drawing-time"></a><a id="settings-to-know"></a>[Pen, screen by screen](GUIDE.md#pen-screen-by-screen) | Guide |
| <a id="where-your-drawings-are--how-drives-work"></a>[Where your drawings are, and drives](GUIDE.md#where-your-drawings-are--how-drives-work) | Guide |
| <a id="gestures-and-keyboard"></a><a id="bluetooth-s-pen-undo-and-redo-from-the-air"></a>[Gestures, keyboard and S Pen button](GUIDE.md#gestures-and-keyboard) | Guide |
| <a id="on-screen-keys-ctrl-ctrlz-ctrlt"></a><a id="pens-keyboard"></a><a id="sai-pens-keyboard"></a>[On-screen keys and Pen's keyboard](GUIDE.md#on-screen-keys-ctrl-ctrlz-ctrlt) | Guide |
| <a id="palm-rejection"></a>[Palm rejection](GUIDE.md#palm-rejection) | Guide |
| <a id="timelapse"></a>[Timelapse](GUIDE.md#timelapse) | Guide |
| <a id="your-brushes-textures-and-presets"></a><a id="add-a-brush-pack-step-by-step"></a><a id="choose-which-ones-sai-lists"></a><a id="bring-your-tools-and-presets-from-a-pc"></a>[Brushes, textures and presets](GUIDE.md#your-brushes-textures-and-presets) | Guide |
| <a id="your-sai-licence"></a>[Your SAI licence, step by step](GUIDE.md#your-sai-licence) | Guide |
| <a id="lag-and-speed"></a><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><a id="why-is-sai-slow-after-a-restart"></a>[Lag, and how to reduce it](FAQ.md#lag-and-speed) | FAQ |
| <a id="when-sai-misbehaves"></a>[SAI freezes, restarts or forgets things](FAQ.md#when-sai-misbehaves) | FAQ |
| <a id="pen-fingers-and-keyboard"></a>[Pen, fingers and keyboard problems](FAQ.md#pen-fingers-and-keyboard) | FAQ |
| <a id="faq"></a><a id="before-you-install"></a><a id="licence-and-sai-versions"></a><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a><a id="drawings-brushes-and-files"></a><a id="language-look-and-settings"></a>[All other questions](FAQ.md) | FAQ |
| <a id="which-devices-and-pens"></a><a id="check-a-pen-in-a-minute-without-sai"></a>[Devices and pens that work](DEVICES.md#which-devices-and-pens) | Devices |
| <a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a>[Which device is fast enough](DEVICES.md#how-fast-is-fast-enough) | Devices |
| <a id="tested-on"></a><a id="not-made-for-it-but-it-works"></a><a id="does-not-work-yet"></a>[Tested on: 33 models](DEVICES.md#tested-on) | Devices |
| <a id="sai-versions"></a>[SAI versions that work](DEVICES.md#sai-versions) | Devices |
| <a id="what-it-is-built-on"></a><a id="build-from-source-macos"></a>[How Pen works, and building it](DEVELOPERS.md) | For developers |
| <a id="using-this-code-how-to-credit-it"></a><a id="licences"></a>[Using this code, and licences](DEVELOPERS.md#using-this-code-how-to-credit-it) | For developers |

On a Mac? See **[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**, also by me.

<a id="reporting-a-problem"></a>

**Found a bug?** Look in the [FAQ](FAQ.md) first: I make Pen alone, so I don't reply when the answer is
already there. Then tell me on the **[bug report page](https://ametrien.dev/bug-report)**, with
[these details](FAQ.md#reporting-a-problem). Reports from every device are welcome, but I can't promise a
fix for the ones I don't have.

## Credits and licences

Pen is a **fan project**, made out of love for PaintTool SAI, which I've used for around 15 years. It is
**not affiliated with SYSTEMAX, Samsung or Winlator**. All my thanks go to SYSTEMAX for creating SAI. If
SYSTEMAX ever asks, I'll gladly take this project down.

Pen is built on [Winlator](https://github.com/brunodev85/winlator-app), Wine and Box64. Our code is under
the **GPL 3** ([LICENSE](LICENSE)) with additional terms ([NOTICE](NOTICE)): if you share it or something
built from it, keep `NOTICE`, credit "SAI Pen Pressure by ametrien" with a
[link](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix), and say what you changed.
[How to credit it](DEVELOPERS.md#using-this-code-how-to-credit-it) · [All licences](DEVELOPERS.md#licences)

**AI disclosure:** Pen was developed with AI assistance (Copilot, Claude) by a full-time software engineer,
who designed it, reviewed the code and tested every release on real tablets.

PaintTool SAI is proprietary software by SYSTEMAX and is not included. Samsung and S Pen are trademarks
of Samsung Electronics.

🍵 If you'd like to support Pen, you can **[buy me a matcha on Ko-fi](https://ko-fi.com/ametrien)**.

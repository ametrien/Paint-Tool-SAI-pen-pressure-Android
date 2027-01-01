# Pen: for developers

[← Pen](README.md) · [Guide](GUIDE.md) · [FAQ](FAQ.md) · [Devices](DEVICES.md) · [For developers](DEVELOPERS.md)

<sub>[Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md): the most important parts</sub>

[How it works](#what-it-is-built-on) ·
[Using this code?](#using-this-code-how-to-credit-it) ·
[Licences](#licences) ·
[Build from source](#build-from-source-macos)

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

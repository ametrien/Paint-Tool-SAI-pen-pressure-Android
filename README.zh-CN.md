# Pen：基于 Winlator 的模拟器，在三星安卓平板和手机上运行 PaintTool SAI，支持 S Pen 压感（不含 SAI 文件，在其他安卓设备上不一定能运行）

[English](README.md) · [Русский](README.ru.md) · **中文** · [日本語](README.ja.md)

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="在平板上用 SAI 作画：带压感的笔触，然后是 Pen 的键盘、Ctrl+U 和更换颜色（3 倍速）"></p>

> [!NOTE]
> **本页是英文 [README](README.md) 的译文，内容对应 Pen 0.6.7**（2026 年 12 月）。
> 如果已经有更新的版本，请查看英文 README，那里的内容最新。
> 译文与原文如有出入，以英文为准。
> Pen 的界面暂无中文，所以下文中的按钮和设置名称保留英文，并在括号中附上中文说明。

> [!IMPORTANT]
> **Pen**（用于在安卓上使用 PaintTool SAI 2，支持压感；开发时的暂定名：SAI Pen）**是一个小小的非官方应用，用来在安卓上运行 Windows 版 PaintTool SAI，不包含 PaintTool SAI 本体和 SAI 授权**，
> 没有授权也无法解锁 SAI：您需要自备 SAI，以及从 SYSTEMAX 购买的授权。
> 请只从 [SYSTEMAX 官方网站](https://www.systemax.jp/en/sai/devdept.html) 下载 SAI；如果您还没有授权，
> 请[购买正版授权](https://www.systemax.jp/en/sai/purchase/purchase.php)，支持 SYSTEMAX。

在带 **S Pen** 的三星平板或手机上运行 **PaintTool SAI Ver.2**，支持**真实笔压**和**触控手势**：
双指捏合缩放，双指移动和旋转画布，轻点实现右键和键盘。还可以录制**画布的延时视频**（实验性功能）。
免费、开源。

Pen 解决了最主要的问题：**在 Android 上的 SAI 里使用笔压**，但它并不完美。它仍在开发中（测试版，所以版本号以 0 开头）：
可能会有延迟、bug 和不够完善的地方，不同版本之间也可能有变化。这是一个人利用业余时间做的爱好项目，而不是成熟的产品。

> [!IMPORTANT]
> **Pen 是为带 S Pen 的三星平板和手机开发的**，因为我只能在这些设备上测试。**以下不在项目范围内：**
>
> - 三星 DeX、外接屏幕和显示器、屏幕镜像
> - 外接数位板或数位屏（USB 或蓝牙连接）
> - 左手设备（快捷键遥控器、小键盘、游戏手柄）：只支持 **8BitDo Micro**，因为有朋友帮忙测试过。除 Star 键外，它的所有按键都能用（由于 8BitDo Micro 在 Android 上的限制，Star 键无法使用）。其他设备（例如 TourBox）不支持：我没有可以测试的设备，也不打算添加支持。
> - Intel 或 AMD（x86）处理器上的 Android，例如装了 Android-x86 或 Googlebook OS 的电脑，或电脑上的安卓模拟器。目前不支持 x86：以后也许会支持，也许不会。如今几乎所有安卓设备都是 ARM 处理器。
>
> Pen 没有为这些开发或测试，它们很可能无法正常使用。其他安卓设备不一定能用：我不做测试，也不能保证修复那里出现的问题，使用风险请自负。
>
> **仍然欢迎来自任何设备的 bug 报告！** 我会尽量在业余时间查看，但手上没有这台设备，我不能保证一定能回复您或修好问题。我仍然会修能修的，但我的精力有限，可能需要带着日志来回沟通很多次。如果您能接受，欢迎提交 bug 报告（见[报告问题](#报告问题)）。
>
> 我收到了很多针对其他设备和配置的功能请求，但它们**不在项目范围内**，所以我只能拒绝。Pen 是一个人做的业余项目，为的是在我自己的三星设备上画画。我的时间有限，手上也没有大家的设备和配置，所以没办法测试它在上面能不能用、用起来怎么样。
> 欢迎您自己 fork 一份，按您的配置修改（见[使用这些代码？如何署名](#使用这些代码如何署名)）。

> [!CAUTION]
> **⛔ 请不要只为了使用 Pen 而购买安卓平板或手机！⛔**
>
> **不保证能在您的设备上运行。** Pen 由我一个人开发，目标是让它在**我自己的**两台带 S Pen 的三星设备（Galaxy Tab S6 Lite (2022) 和 Galaxy S26 Ultra 手机）以及**它们的** Android 和 One UI 版本上运行。
> 我把它免费分享出来，让想用的人，主要是喜欢尝试新东西的技术爱好者，也能使用。
>
> - ❗ 在我的设备上能用，**并不**代表在您的设备上也能用：设备、Android 或 One UI 版本不同（或者是其他厂商的系统），表现都可能不同。
> - ❗ 即使别人能用，哪怕是同一款设备，您那里也不一定能用。
> - ❗ **Android 或 One UI 的更新可能会让它无法使用**，即使更新前一切正常。
> - ❗ 根据设备不同，运行可能会很慢。
>
> 它在很多人的设备上可能都能用，但**请务必考虑到这些，这一点非常重要。**

> [!TIP]
> **您的平板、手机或笔能用吗？** [一分钟查一查](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=zh)：
> 选择您的设备即可得到答案（English、日本語、Русский、中文）。
>
> Pen 是为带 S Pen 的三星平板和手机开发的。三星 DeX、外接屏幕、外接数位板和 x86 处理器都不在项目范围内（见上文）。

> [!NOTE]
> 🌱 **向我提问之前，请先读完这一页。** Pen 是我一个人用业余时间免费制作的，收到的问题很多，
> 而几乎所有问题在这里都已经有答案：
>
> 1. **[快速上手](#第一次使用快速上手)**，就在下方：运行 SAI 的步骤。
> 2. **[常见问题](#常见问题)**：授权、延迟、笔、保存、语言等。
> 3. 还是解决不了？先在本页中搜索（浏览器的**在页面中查找**），再看
>    **[反馈问题](#报告问题)**。
>
> 如果答案已经写在这份 README 里，我就不再回复了。感谢理解。

## 第一次使用？快速上手

在 SAI 中画画只需五步：

1. 从[最新发布](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   **只下载 `.apk`**（`SAI-Pen-<版本>.apk`）并安装。Android 会询问一次，是否允许从浏览器或文件管理器安装应用。
   `sources.tar` 和 GitHub 的 “Source code” 文件不需要：那是源代码，不是应用。
2. **从 SYSTEMAX 官网下载 SAI Ver.2：** <https://www.systemax.jp/en/sai/devdept.html>。
   - 选择 **64bit** 版本（文件名以 `64bit-en.zip` 结尾）。
   - 请使用 **2026 年的版本**：**Alpha.2026.12.28**、**Alpha.2026.12.16**、**Alpha.2026.12.06**、**Alpha.2026.12.01**、**Alpha.2026.10.19** 和 **Preview.2026.07.02b** 已测试可用。
     不确定选哪个？请选页面顶部的 **2026-07-02b**：它是 SAI 自己的稳定版，运行应该最稳定。
     更早的版本没有压感（见 [SAI 版本](#sai-版本)）。
   - zip 文件留在“下载”文件夹中即可：Pen 会自动找到并解压。

   <details>
   <summary>截图：下载 64bit 版本</summary>

   <img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX 的 SAI Ver.2 下载页面：64bit 和 32bit 两个链接，64bit 已高亮">

   </details>

3. **打开 Pen。** 允许访问文件，等待一次性的初始设置完成（几分钟），然后点按 **Start SAI2**（启动 SAI）。

   接着检查一项设置：在 SAI 中打开 **Other > Options > Pen Tablet**，必须选中 **Use WinTab API**：
   Pen 就是通过它把笔的压感传给 SAI 的。如果您改动了这项设置，请点 **OK** 并重启 SAI。

   **从电脑导入了设置？** 导入后请再检查一次：这项设置可能也会跟着改变。
   如果变了，请改回 **Use WinTab API**。

   <img src="docs/images/readme/sai-wintab-api.png" width="600" alt="SAI 的 Options 窗口，Pen Tablet 页，Pen Tablet Control API：已选中并高亮 Use WinTab API，下面是 Use WinTab API with Ver.1 Compatible Method 和 Use Windows API">

4. **为这台设备生成授权证书。** 电脑上的 `.slc` 文件在这里不能用，因为设备上的 SAI 有自己的 System ID。
   这是免费的，不需要重新购买 SAI：详细步骤见[您的 SAI 授权](#您的-sai-授权)。
   也可以先不用授权试用 SAI：和电脑上一样，没有授权时 SAI 可以运行，但无法保存。
5. **把作品保存到 `F:\` 盘。** 在 SAI 的 **Save As**（另存为）窗口中，从驱动器列表里选择 **`F:\`**。
   它就是设备上的 **Documents/SAI Drawings** 文件夹，即使卸载应用也会保留。千万不要直接保存到 `C:\`。
   详见[作品保存在哪里](#作品保存在哪里驱动器是怎么回事)。

### 第一天就该知道的事

1. **界面太小或太大？** 在 Pen 的起始界面点 **Start SAI2**（启动 SAI）下面的
   **SAI2 界面大小**。新安装时从 150% 开始。更改会在下次启动 SAI 时生效。SAI 自己也有同样的设置
   **Window > Scaling of User Interface**：在那里选过的大小优先于 Pen 的设置，直到您把它改回 **Auto**。
   在 **Speed**（速度）里，降低 **Screen sharpness**（屏幕清晰度）可能会让 SAI 更快。

   <details>
   <summary>目前看起来效果不错的设置，以及截图</summary>

   | 设备 | SAI 画面清晰度 | Scaling of User Interface | 效果 |
   |---|---|---|---|
   | Galaxy Tab S9 FE+（一位用户的选择） | 1600，屏幕原生值 | 150% | |
   | Galaxy S26 Ultra（作者的选择） | 1080 | 200% | [SAI](docs/images/phone-200.jpg)、[菜单](docs/images/phone-200-menu.jpg) |

   <img src="docs/images/sai-ui-scaling.png" width="450" alt="SAI 的 Window 菜单，Scaling of User Interface，尺寸从 100% 到 400% 以及 Auto">

   </details>

2. **手指手势：** 和任何绘画应用一样在画布上移动：
   - 双指**捏合**来**放大**或**缩小**。
   - **双指移动**，向任意方向**平移**画布。
   - **双指转动**来**旋转**画布。

   <img src="docs/images/readme/sai-gestures.webp" width="100%" alt="平板上 SAI 画布上的两根手指：捏合放大缩小，转动旋转画布，然后向左右上下移动">

   **双指**同时轻点是**右键**（笔的侧键也是）。**三指**打开键盘，用来输入文件名或画布尺寸：先点一下输入框；
   三指按住不动则显示或隐藏屏幕按键。**四指**打开左侧的侧边菜单；按住片刻则打开手势设置。
   全部手势见[手势与键盘](#手势和键盘)。
3. **画画时打开设置：四指在 SAI 上按住片刻。** 这个窗口会在 SAI 上方打开，包含 **Gestures**（手势）、
   **On-screen keys**（屏幕按键）和 **Cores**（核心）三个标签，您的画保持原样。四指永远可以做到这一点。
   也可以在 Gestures 中把这项功能交给另一个手势，或在 On-screen keys 中添加一个专门的 **⚙** 按钮。

   <img src="docs/images/settings-over-sai.png" width="600" alt="SAI 上方打开的 Pen 设置：Gestures、On-screen keys 和 Cores 标签，以及手势列表和各自的功能，例如双指轻点：右键，三指轻点：平板键盘，三指按住不动：显示或隐藏屏幕按键">

   - **按键或 ⌨ 挡住了？** **三指按住不动**会隐藏屏幕按键放在 SAI 上的所有东西，再做一次就恢复。
     只想隐藏其中一样，例如圆点或 ⌨，请用 On-screen keys 中它旁边的眼睛图标。也可以换成别的手势：
     在 Gestures 中修改。
   - **按住 Ctrl、Alt 或 Shift：** 在 Pen 的键盘（**⌨**）上，点一下 Ctrl、Alt 或 Shift 只对下一个键有效。
     **点两下则保持按住**：它会一直亮着，对笔画也有效，直到第三次点击才松开。在屏幕按键中，
     设为 **Held**（按住）的按钮（例如 **+ hold Ctrl**）点一下后会保持按下，直到下一次点击。
4. 启动 SAI 之前，**先看看 Pen 开始界面上的按钮**：
   - **Language**（语言）：**Pen** 本身可用英语、日语或俄语（从 0.6.2 起跟随设备语言），
     **SAI** 的菜单可用**英语**或**日语**。SAI Ver.2 只有这两种语言，SYSTEMAX 官网上也是如此。
   - **Palm**（手掌）：打开前两项，**Ignore touches Android marks as a palm**（忽略 Android 判定为手掌的触摸）和
     **Ignore large touches, like the side of a hand**（忽略手侧等大面积触摸）。除非这两项不够用，第三项请保持关闭：
     它会妨碍落笔后马上缩放。详见[防误触](#防误触)。
   - **Keys**（按键）：屏幕按键，即 SAI 上方的一个小 **Ctrl** 按钮，点开后有 Ctrl+Z、Ctrl+Y、Ctrl+T 等，
     不用键盘也能画画。可以开关它们、放入您常用的快捷键、分成不同的按钮组，添加打开 Pen 自带键盘的
     **⌨** 和红色的 **Exit SAI2**（退出 SAI）按钮。多试试，留下需要的：见[屏幕按键](#屏幕按键ctrlctrlzctrlt)。
   - **Gestures**（手势）：标准手势见上文；每个手势的功能都可以修改。
   - **Pen**（笔）：设置笔的手感。**Softness**（柔软度）会弯曲压感曲线（曲线就画在一块试笔小区域旁边），
     **More: presets and fine tuning**（更多：预设与微调）中有现成的手感（**Normal**、**Light hand**、
     **Inking**、**Painting**、**Heavy hand**），以及调节曲线形状、最轻触碰和多大力度画出满线的滑块。
     **笔的倾斜**（默认开启）会让在 SAI 里设为 **Pen Direction** 的鬃毛笔刷和散布笔刷跟着笔转动。

     <img src="docs/images/readme/start-pen-curve.png" width="420" alt="Pen 的笔压设置：Softness 滑块、试笔区域旁的压感曲线、预设 Normal、Light hand、Inking、Painting 和 Heavy hand，以及滑块 Shape、Light grazes 和 Full line at">

   - **Speed**（速度），如果感觉慢。最有用的是两项设置：
     - **Cores SAI2 sees**（SAI 可见的核心）：选择标有 **(recommended)**（推荐）的那项，即本设备的高速核心。
     - **Screen drawing**（屏幕绘制）：**Front buffer**（前台缓冲）是一种取舍。笔迹出现得快得多：
       在下面的测试里，从笔到笔迹大约 30 毫秒，而不是大约 110 毫秒。但别的地方画面可能会卡顿、出错：
       拖动东西、移动窗口或滚动列表时，画面的一些小块会停留片刻。明显程度取决于设备：有的几乎看不出来，
       有的非常明显。画画时应该不会太打扰您。

       我自己在用前台缓冲，即使有这些小毛病也更喜欢它。您可能不喜欢，这也完全没关系：
       如果介意，就改回 **Standard**（标准）。

     **Fast cores**（高速核心）保持原样即可。两项改动都在下次启动 SAI 时生效。

     <img src="docs/images/readme/start-speed.png" width="100%" alt="Pen 的设置 Screen drawing 设为 Front buffer，Cores SAI sees 设为 2, this device's fast cores (recommended)，设备 8 个核心各有一条进度条">

     <img src="docs/images/readme/front-buffer-latency.webp" width="100%" alt="用笔画锯齿线，以每秒 240 帧拍摄并放慢 4 倍。左边是 Standard：笔迹比笔慢约 110 毫秒。右边是 Front buffer：约 30 毫秒">

     *以每秒 240 帧拍摄、放慢 4 倍的笔迹。左边：**Standard**（标准），从笔到笔迹约 110 毫秒。
     右边：**Front buffer**（前台缓冲），约 30 毫秒。*

     <img src="docs/images/readme/front-buffer-leftovers.webp" width="100%" alt="开启前台缓冲时在屏幕上拖动 SAI 的 Open 窗口：窗口各部分的副本会短暂留在后面，一些小块闪着彩色">

     *前台缓冲的另一面：拖动 SAI 的 Open 窗口时，窗口的碎片会短暂留在屏幕上。画画时不会这样。*

   - **More > Start screen > Show a drawing before opening it**（更多 > 开始界面 > 打开前先显示作品）：
     默认关闭，点一下作品就会直接在 SAI 中打开。打开它，就会先看到作品页面，包括统计、
     延时视频（如果有）和 **Open in SAI2**（在 SAI 中打开）按钮。

   这些页面上还有更多设置（画面清晰度、高速核心……），但第一次启动时检查这几项就够了。
5. **延时视频：** **Timelapse** 页面上的 **Record a timelapse**（录制延时视频）默认开启。保存帧会占用设备的一部分性能，
   所以关掉后 SAI 可能会稍微快一点、响应更灵敏：两种都试试看。延时视频是**实验性功能**：请不要完全依赖它，
   重要的作品请同时打开 Android 的屏幕录制。

**Pen 界面上的作品。** **Your drawing**（您的绘画）显示您今天、最近 7 天画了多久，以及连续画了几天，
并有 **Statistics**（统计）按钮。在 **Drawings**（作品）下，**All drawings**（全部作品）列出 `F:\` 上的所有作品：
点开一幅即可看到它的页面，包括花费的时间、画过的日子、**Statistics by day**（按日统计：每天的分钟数、
次数和笔画数）以及它的[延时视频](#延时视频)。**All timelapses**（全部延时视频）中有所有延时视频，每幅作品一个。

就这些！关于[延时视频](#延时视频)和[您自己的笔刷](#您的笔刷纹理和预设)，请看下文。

<details>
<summary><b>第一次启动详解</b>（Pen 会问什么、为什么）</summary>

Pen 在查看任何东西之前都会先询问，并且把 SAI 和授权分开询问：

1. **访问文件。** Android 只问一次。Pen 需要它来读取 SAI 的文件夹，并把作品保存到“文档”中。
2. **解压 Wine**，在应用内部进行（几分钟，仅一次）。
3. **SAI2 在哪里？** 选择 **Find it for me**（帮我找）：Pen 会在设备存储中最多向下查找四层文件夹
   （以及 `Android/media`，WhatsApp、Telegram 等聊天应用把收到的文件放在这里），寻找含有 `sai2.exe`、
   `sai2.ini` 和 `init` 的文件夹（或者可以解压的 SAI zip）。或者选择 **Choose the folder**（选择文件夹）自己指定。
   SAI 需要整个文件夹，而不仅仅是 `sai2.exe`。
4. **找到 SAI。** 界面上显示文件夹和 **Start SAI2** 按钮。SAI 不会自动启动。下面的 **Change SAI2…**（更换 SAI）
   可以切换到另一个 SAI（比如更新的版本）：见[常见问题](#i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one)。
5. **授权，单独询问。** **Look for it**（查找）：Pen 会在“下载”和 SAI 文件夹中查找 `sai*.slc` 文件，
   显示找到的文件，只有您同意才会使用。**Choose the file**（选择文件）：自己选择。**Without a licence**（不用授权）：
   先试用 SAI，以后再用 **Add a SAI2 licence**（添加 SAI 授权）加上。

所有内容都不会离开设备。Pen 从不把文件或授权发送到任何地方。

**Open SAI2 right away next time**（下次直接打开 SAI，Start SAI2 下方的开关，默认关闭）：打开后会跳过应用界面，
点图标直接启动 SAI。关闭时，图标总是打开带有设置的应用界面。

<img src="docs/images/sai-pen-screen.png" width="450" alt="Pen 的界面：SAI 已就绪，显示 SAI 所在的文件夹、Start SAI、Look for other SAIs、Choose the SAI folder，以及直接启动 SAI 的开关">

</details>

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="Pen 的开始界面：Good to draw 和十二个按钮（Drawings、Brushes、Timelapse、Stats、Licence、Pen、Palm、Speed、Keys、Gestures、Language、More）"></p>

使用 Mac？同样是我做的：
**[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**。

▶ **[在 YouTube 上观看演示](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**（英文）：
[0:00](https://www.youtube.com/watch?v=5Gq2pFAc1_M) Pen 的界面（视频中还是旧名 SAI Pen） ·
[1:41](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=101s) 启动 PaintTool SAI Ver.2 ·
[2:12](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=132s) 一些手势 ·
[2:32](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=152s) 新建画布

> [!NOTE]
> **爱好者项目，向 SYSTEMAX 致敬。** 如果 SYSTEMAX 提出要求，我会欣然下架。
>
> <details>
> <summary>更多</summary>
>
> Pen 是一个**爱好者项目**，出于对 PaintTool SAI 的喜爱而做。我用 SAI 大约 15 年了，
> 能在 Android 和 macOS 上使用它一直是我的梦想，这个项目就是我实现它的一次小小尝试。
> 衷心感谢 SYSTEMAX 创造了 SAI。**如果 SYSTEMAX 提出要求，我会欣然下架本项目。**
>
> </details>

> [!WARNING]
> **非官方，不提供保证：** 使用风险自负。
>
> <details>
> <summary>请阅读</summary>
>
> - **非官方。** Pen **与 SYSTEMAX**（SAI 的开发商）及三星**均无关联**。我做它是为了好玩，因为我喜欢 SAI。
> - **不保证能在您的设备上运行。** 它由一个人维护，平板、手机和笔的种类那么多，很多地方都可能出问题。
>   **现在有 bug，以后还会有更多。**
> - **大多数功能对大多数人应该都能用**，但并非所有功能在所有设备上都能用。
> - **可能会有延迟**，取决于您的设备。
> - **使用风险自负。** Pen 按原样提供，对于因使用它而产生的任何购买（例如 SAI 授权）、作品丢失或其他问题，
>   我概不负责。
>
> </details>

<a id="sai-pen-是什么"></a>

## Pen 是什么？

**PaintTool SAI Ver.2 在您安卓平板上的家。** SAI 是一个 Windows 程序。Pen 让它在 Android 上安家：
运行**您自己的 SAI**（不包含 SAI 本体及其授权，需要您自备），把 **S Pen 的真实笔压**传给它，
并围绕它补上在平板上画画所需的功能，还有一些 SAI 从来没有过的东西。

您要安装的是：一个应用（APK，约 120 MB），适用于 Android 8 或更高版本、64 位 ARM 设备。
里面是运行 SAI 的 Winlator（Wine 与 Box64）。

## 目录

[Pen 是什么？](#pen-是什么) ·
[快速上手](#第一次使用快速上手) ·
[功能](#功能) ·
[常见问题](#常见问题) ·
[作品保存在哪里](#作品保存在哪里驱动器是怎么回事) ·
[手势与键盘](#手势和键盘) ·
[屏幕按键](#屏幕按键ctrlctrlzctrlt) ·
[防误触](#防误触) ·
[延时视频](#延时视频) ·
[笔刷](#您的笔刷纹理和预设) ·
[授权](#您的-sai-授权) ·
[设备与触控笔](#支持哪些设备和笔) ·
[已测试设备](#已测试的设备) ·
[反馈问题](#报告问题) ·
[工作原理](#它基于什么) ·
[使用这份代码？](#使用这些代码如何署名) ·
[许可证](#许可证)

> 🌱 **一个人（我！）的业余项目。** 问题与反馈：[反馈问题](#报告问题)。
>
> <details>
> <summary>更新内容，0.4.19 至 0.7.9</summary>
>
> 利用业余时间制作，与 [macOS 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)一起。
> 在 Reddit 上首次发布之后，这些改进都来自大家的评论和反馈。谢谢各位！
>
> - **0.4.19：** 防误触开关，双指旋转画布。
> - **0.4.20：** 使用没有悬停功能的笔时，笔画开头不再出现满尺寸的圆点。
> - **0.4.21、0.4.22：** SAI 的笔刷、纹理和预设放在设备的“文档”中，并可在 SAI Pen 界面上添加笔刷包和纹理。
> - **0.4.23、0.4.26：** 作品保存到 Documents/SAI Drawings，SAI 的保存对话框中有 F: 盘，
>   并且会立即出现在“文件”应用中。
> - **0.4.24、0.4.27：** 蓝牙键盘可以在 SAI 中使用，Tab 和 Shift+Tab 也可以。
> - **0.4.25、0.4.27：** 绘画统计，有自己的窗口和 CSV 文件。
> - **0.4.27：** 切换应用时 SAI 保持打开，画面更清晰，SAI Pen 界面重新设计。
> - **0.4.28：** 屏幕按键，不用键盘也能使用 SAI（Ctrl、Ctrl+Z、Enter 和自定义按键）。
> - **0.4.29：** 延迟更低：前台缓冲，以及屏幕每次刷新只画一帧（设置中的 *Screen drawing*）；
>   检查设备是否适合画画；能识别 32 位 SAI；*Change SAI…* 列出设备上所有的 SAI。
> - **0.4.30：** 屏幕按键的新按钮窗口更易读；*Screen drawing* 默认为 *Standard*，前台缓冲可自行尝试。
> - **0.4.31：** 延时视频保留整幅作品：长时间作画不再丢帧，新启动的 SAI 不会再混进旧视频。
>   每幅作品一个视频，所有作画时段按顺序排列，在新的 *My timelapses* 窗口中。
> - **0.4.32：** 选择每个手指和笔的手势做什么（SAI Pen 界面上的 *Gestures*，或在 SAI 上四指按住不动），
>   例如双指轻点撤销。
> - **0.4.33：** SAI 可用日语（日本語）或英语，默认跟随设备，日文、中文和韩文不再显示为方框
>   （SAI Pen 界面上的 *Language*）。SAI 每次都全屏打开。
> - **0.4.34：** 一次性导入电脑上的所有设置，并可带预览浏览 SAI 的笔刷、纹理、形状和工具组
>   （SAI Pen 界面上的 *Brushes and textures*）。*About SAI Pen*：显示您设置的手势和作品保存位置。
>   可以丢弃延时视频而不生成视频。SAI 占用的处理器更少，省电模式或发热导致变慢时会有提醒。
> - **0.4.35：** 延迟更低：SAI 只看到与设备高速核心数量相同的处理器，所以笔画的每一部分都在高速核心上运行
>   （SAI Pen 界面上的 *Processors SAI sees*，设备的核心以条形显示）。
> - **0.4.36：** 蓝牙 S Pen（Galaxy S24 Ultra 及更早的 Ultra，大多数 Tab S6 至 S10）在远离屏幕时
>   按一下按钮撤销、按两下重做，通过三星的 [Air actions](#蓝牙-s-pen隔空撤销和重做)。
> - **0.4.37：** [选择 SAI 列出哪些笔刷和纹理](#选择-sai-列表中显示哪些)，大型收藏不会让列表变成上千项；
>   笔刷示例跟随笔压（直线、S 形曲线或爱心），*Try it* 可以在工具页面上直接试画。
> - **0.4.38：** 更好的[防误触](#防误触)：不再有从手掌到笔的多余线条，手掌放在屏幕上也不会再吸取颜色或留下圆点；
>   双指轻点不再留下圆点；双指缩放、平移和旋转更稳定。*Processors SAI sees* 显示每个核心的性能（最快的为 100%）。
> - **0.5.0：** SAI Pen 界面上显示最近的作品；*All drawings* 可以搜索、排序、滑动浏览、分享和删除作品及其延时视频；
>   显示每幅作品花费的时间。延时视频在作画时生成，没有填充或橡皮擦造成的条纹，即使重命名后也能根据外观找到对应的作品。
>   *Pen pressure* 滑块，让下笔更轻。SD 卡和 USB 驱动器在 SAI 中显示为 H: 及之后的盘符。
>   *Try it* 用每种笔刷、纹理和形状画出直线、S 形曲线或爱心。红色的 *Exit SAI* 按键，空闲时处理器占用更少。
> - **0.5.1：** 延时视频记录您正在画的作品，即使另外打开了一张参考图作为第二个文档；并按文件识别每幅作品：
>   再次打开它，新的作画时段会接到它的延时视频后面。每幅作品的按日统计，可 *Export CSV*。
>   每种笔刷、纹理和形状都用直线、S 形曲线或爱心预览。加载提示跟随您的手势设置。
>   延时视频仍是实验性功能：名称旁有 ⚠。
> - **0.5.2：** SAI 不是自己关闭时，SAI Pen 界面会说明原因以及解决办法。*Report a problem* 会收集设备信息和设置供您复制，
>   绝不包含授权。作品的时间会跟随文件，经过 *Save As*、重命名或移动也不会丢失，错误的延时视频可以手动解除关联。
>   Ctrl+C 和 Ctrl+V 进入最前面的屏幕按键，最多 12 个按键。新的加载提示：设置在哪里，SAI 中哪个盘对应哪个文件夹。
>   [SAI Pen 的键盘](#sai-pen-的键盘)以按键的颜色浮在 SAI 上方，⌨ 位于最前面的按键之中。
>   按键上的 ⚙ 可在 SAI 上方直接打开按键设置，带有 Cancel 和 Done。三指按住成为可修改的手势。
> - **0.5.3：** 能区分在最近任务中划掉和 SAI 崩溃，*Report a problem* 列出最近的崩溃。最小化 SAI 不再导致 SAI Pen 崩溃：
>   SAI 会马上回来，**⤢ Bring SAI back** 让窗口重新铺满全屏。Tab 进入最前面的屏幕按键，最多 14 个，按您拖动的顺序排列。
>   *All timelapses* 放在 *All drawings* 下。
> - **0.5.4：** 当 SAI 占满它可用的所有核心达 10 秒时（在只给它 2 个核心的设备上为 180%），SAI Pen 会让它使用所有核心，
>   以便它仍能响应，并给出提示：请保存并重启 SAI。[SAI 上方的指示器](#在-sai-中画画)显示其核心的繁忙程度，
>   位于 SAI 上方设置的 Cores 标签中。*Report a problem* 在每次作画时段记录几次 SAI 的处理器占用。
>   *All timelapses* 立即打开，边读取边填充。
> - **0.5.5：** [自定义的屏幕按键组](#屏幕按键ctrlctrlzctrlt)，每组单独浮在 SAI 上方
>   （单独的 Tab、Ctrl+Z 和 Ctrl+Y、Ctrl+C 和 Ctrl+V……），**⌨** 也成为独立的按钮；按键设置中的眼睛图标可显示或隐藏每一组。
>   *Starting SAI* 会等到 SAI 真正加载完成再淡入 SAI。使用前台缓冲时，在较慢的图形芯片上留下的笔刷圆圈残影少得多。
> - **0.5.6：** *Pen pressure* 就在 *Language* 下方：预设、曲线和试笔区域，*Softness* 仍然在最前面。
>   单独控制按键圆点的眼睛图标，专属的 ⚙ 可在 SAI 上方打开 SAI Pen 的设置，任何手势都可以设为 *Open SAI Pen's settings*。
>   SAI 的 Text 工具可以使用平板的字体。更新后会显示简短的 *What's new*（点按 SAI Pen 界面底部的版本号可再次打开）。
> - **0.5.7：** 作品页面显示保存在它旁边的图片（name.sai2 旁边的 name.png），并可分享图片或延时视频。
>   每幅作品的时间也会统计其他盘上的作品。如果 SAI 的某一部分在笔静止时一直占用一个核心（SAI 以前就是这样卡死的），
>   SAI 会获得所有核心并继续响应。关闭再打开屏幕或离开 SAI 时不再黑屏。
> - **0.5.8：** 可以用平板键盘输入日文、中文和韩文：在键盘候选栏中选中的词会输入到 SAI 中（Text 工具、文件名）。
>   在 Text 工具中输入日文需要 SAI Alpha.2026.11.20 或更新版本，并从字体列表中选择日文字体。
> - **0.6.0：** 新的开始界面：Start 按钮旁边是您最新的作品，十二个按钮各打开一个页面
>   （Drawings、Brushes、Timelapse、Stats、Pen、Speed、Keys……）。显示最新延时视频、笔刷和纹理的预览，
>   Stats 中有一周的柱状图。延时视频保留日文及其他语言的名称。SAI Pen 键盘上的 🌐 键可打开平板键盘。
>   笔离开 0.5 秒后手指重新生效（原为 1.5 秒）。
> - **0.6.1：** 用平板键盘输入时，文字再次逐字显示在 SAI 中，所有语言都可以（日文单词在组词时也会显示）。
>   字体较大时，Stats 柱状图下方的星期名称不再被截断。
> - **0.6.2：** SAI Pen 提供日语和俄语界面。它跟随平板的语言，也可以在 Language 页面（或 Android 的应用设置）中选择。
>   Language 页面现在只有简短的三行：SAI Pen、SAI 和日文字体。
> - **0.6.3：** 鼠标滚轮在 SAI 中再次像在 Windows 上一样工作（缩放、滚动面板、自定义的 Ctrl/Shift/Alt+滚轮），
>   也可以在 Pen 页面自己设置滚轮的每一行。游戏手柄（例如 8BitDo Micro）可作为快捷键遥控器：
>   给它的按钮分配按键或动作，在您设置之前什么都不会改变。笔的第二个按钮有了自己的设置行。
>   Palm：一个滑块，设置落笔后多长时间内忽略手指，在 SAI 上方的设置中也有。Stats 的一周显示小时和分钟。
> - **0.6.4：** 如果您在 SAI 中勾选了反转滚轮缩放方向，Pen 中 Mouse wheel 下的开关会让捏合缩放保持正确的方向。
>   开始界面的十二个按钮一次全部显示。
> - **0.6.5：** 关闭 SAI 时不再黑屏闪烁：灰色的 “SAI closed” 界面会淡入 SAI Pen 的界面。
>   Speed 显示 SAI 的恢复数据，关闭 SAI 变慢时可以手动清除。Brushes 可以把 SAI 的所有设置保存为一个 zip。
>   SAI 的加载界面保持 SAI Pen 的语言。
> - **0.6.6：** 游戏手柄和鼠标滚轮标记为实验性功能。手柄按钮可以单独按住 Shift、Ctrl 或 Alt，
>   方向键在更多手柄上可用，模拟 L2/R2 也能对应到它们的设置行。支持平滑滚动的鼠标滚轮。
> - **0.6.7：** 绘画年度回顾：每年 1 月 1 日会自动打开您这一年的回顾（时间、笔画、领奖台上的最佳作品、奖项、
>   您画过的所有作品），Stats 也可以为任意日期范围生成回顾。只有在您同意时才会保留作品的小图，且仅保存在设备上。
>   All drawings 可以按笔画数和时间排序。
> - **0.6.8：** 不关闭 SAI 就能调整笔压：「笔」标签（在 SAI 上四指按住不动）和浮在画布上的小面板。支持简体中文。
>   回顾中的奖项会显示作品的图片。同名的作品会各自记录时间。
> - **0.7.0：** 屏幕按键可以起名：为快捷键起一次名称（Ctrl+Z 是撤销），所有使用这些按键的按钮都会显示。按钮可显示按键、
>   名称或两者，按住会重复，大小可选小、中、大，分组可以横排或竖排。
> - **0.7.1：** 应用改名为 **Pen**（原名 SAI Pen）。只修复问题：在带有自己笔的数位屏上，笔又能画了（Huion Kamvas Slate 11，
>   [#16](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/16)）；SAI 启动后
>   应该不会再对笔和点击没有反应（[#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14)）。
> - **0.7.2：** SAI 上方的参考窗口（Ref 按钮）：在画作旁显示参考图，或可摆姿势的 3D 人体。在 SAI 的 Text 工具中使用自己的字体
>   （[#20](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/20)）。竖屏 SAI。
>   带「报告问题」的帮助按钮。Pen 会发现以笔加鼠标形式出现的笔并提供修复
>   （[#17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17)）。
> - **0.7.3：** 「启动 SAI2」下面的「SAI2 界面大小」：
>   新安装时从 150% 开始。选择 Exit 或「Pen：授权和设置」时，SAI 会先询问未保存的作品。作品列表中显示 .psd 预览图和画布尺寸。
>   SAI 停止响应时，Pen 会提供「关闭 SAI」，「报告问题」会说明 SAI 卡在哪里。如果缩放卡顿
>   （[#15](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/15)），可以试试
>   屏幕清晰度 1200 和双指平滑移动画布（实验性）。笔的倾斜：SAI 本身只支持一半，只有少数笔刷会朝笔倾斜的方向转动。修复：可能导致 SAI 卡死的一个问题
>   （[#12](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/12), [#21](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/21)），
>   以及切换应用后 SAI 一直卡住的问题。SAI 对点按没有反应的问题也可能已修复
>   （[#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14), [#18](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/18)）。
> - **0.7.4：** 文件夹里有几百幅作品时，SAI 的 Open 窗口快得多：在 Galaxy Tab S6 Lite 上有 235 幅作品时，
>   从约 16 秒缩短到约 3 秒。修复：SAI 的缩略图中有文件损坏时，SAI 会在那里显示
>   「Internal state incoherence has occurred」。
> - **0.7.5：** SAI 启动快得多：在 Galaxy Tab S6 Lite 上从约 24 秒缩短到约 8 秒。线条更紧跟笔尖（可在“速度”中
>   关闭），双指缩放更流畅。针对 SAI 卡死的修复现在内置于 Box64。
> - **0.7.6：** 如果标准方式在您的平板上卡顿，可以在“手势”中选择双指缩放、移动和旋转画布的方式及速度。
>   参考图窗口新增吸管，可以把图片里的颜色交给 SAI；添加图片也更方便：一次多张、从“下载”中选取，或通过“分享”。
> - **0.7.7：** SAI2 版本太旧、笔设置不对，或者您下载了更新的 SAI2 时，Pen 会提醒您。点一下即可切换，切换前可以先把设置
>   保存为 zip（现在也包括在 Pen 中隐藏的笔刷）。一只手放在屏幕上时，也可以用另一只手的两根手指缩放、移动和旋转。
>   Pen 能更快找到 SAI2，平板重启后尤其明显。已停用 Winlator 下载附加组件（Box64、Turnip、DXVK、VKD3D、WineD3D、
>   手柄配置）的功能。
> - **0.7.8：** 已修复：手指轻点或手碰到屏幕时，画布上会留下圆点。SAI2 的按钮和菜单仍然可以用手指点按。
> - **0.7.9：** 双指旋转画布更容易触发，手指转多少，画布就转多少。不用抬起手指，就能在缩放、移动和旋转之间切换。
>   各手势的触发难易可以在“手势”中调整；“手感”中的“与 0.7.8 及之前相同”可以恢复以前的手感。
>
> </details>

## 功能

逐个界面仔细看看。

### 在 SAI 中画画

SAI 上方的完整键盘，带 Ctrl、Alt、Shift 和方向键。收起后只是一个小按钮，可以拖到任何地方。
一排您自己的按键（例如 Ctrl+Z、Ctrl+T 或 Enter）也放在 SAI 上方。四指按住不动，即可直接在 SAI 上方修改手势和按键。

<p align="center"><img src="docs/images/readme/sai-keys.webp" width="100%" alt="SAI 上方的 Pen 屏幕按键，2 至 3 倍速，黑白：四指按住不动打开 SAI 上方的设置；在新画布上点按 Ctrl+A、Ctrl+T 和 Ctrl+D 等按键；按键收起为一个 Keys 按钮；再次打开设置；红色叉号关闭 SAI，SAI 询问是否保存"><br>
<sub>特意做成黑白，让视线集中在按键和设置上。2 至 3 倍速。</sub></p>

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawing-in-sai.png" width="100%" alt="SAI 上方的 Pen 键盘、收起为一个按钮的键盘，以及在 SAI 上方打开的手势设置"></a><br>
<sub>原尺寸：<a href="docs/images/readme/sai-keyboard.png">键盘</a> · <a href="docs/images/readme/sai-keyboard-button.png">收起的键盘</a> · <a href="docs/images/readme/sai-settings-over-sai.png">SAI 上方的设置</a></sub></p>

可选的指示器显示 SAI 有多忙。如果 SAI 一直停在标记处，Pen 会让它使用更多核心。

<p align="center"><img src="docs/images/readme/sai-cpu-meter.png" width="66%" alt="SAI 上方的指示器：画画时为 200% 中的 55%，静止时为 4%"></p>

### Pen 的界面

一眼看到您的绘画时间，以及平板是否准备就绪：内存、省电模式、发热、存储空间，以及最近几次作画的速度，
每一项都附有改善建议。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-sai-pen-screen.png" width="100%" alt="开始界面上的绘画时间，以及 Good to draw 和平板检查"></a><br>
<sub>原尺寸：<a href="docs/images/readme/start-your-drawing.png">您的绘画</a> · <a href="docs/images/readme/start-good-to-draw.png">适合画画</a></sub></p>

### 手势与屏幕按键，随您设置

选择每个手指和笔的手势做什么。最多 14 个自定义按钮（Ctrl+Z、Ctrl+T，什么都行），可分组，颜色随您定。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-gestures-keys.png" width="100%" alt="手指与笔的手势、自定义屏幕按钮，以及按键的外观"></a><br>
<sub>原尺寸：<a href="docs/images/readme/gestures-fingers.png">手指手势</a> · <a href="docs/images/readme/gestures-pen.png">笔手势</a> · <a href="docs/images/readme/keys-buttons.png">按钮</a> · <a href="docs/images/readme/keys-look.png">外观</a></sub></p>

### 您的笔刷与纹理

在打开 SAI 之前，就能看到 SAI 的所有工具、笔刷纹理、纸张和形状。用笔试画一下：接近 SAI 的效果，但不完全一样。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-brushes.png" width="100%" alt="浏览笔刷与纹理，并用笔试画纹理"></a><br>
<sub>原尺寸：<a href="docs/images/readme/brushes-browse.png">浏览</a> · <a href="docs/images/readme/brushes-try-it.png">试画</a></sub></p>

### 作品与延时视频

每幅作品都有自己的页面：花费的时间、笔画数、画过的日子、延时视频。延时视频在您作画时录制，每幅作品一个视频。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawings.png" width="100%" alt="作品页面与全部延时视频"></a><br>
<sub>原尺寸：<a href="docs/images/readme/drawings-page.png">作品页面</a> · <a href="docs/images/readme/timelapses-all.png">全部延时视频</a></sub></p>

### 您的绘画时间

SAI 在前台时计时。所有绘画合在一起：按日、按小时、按星期，以及全年日历。每幅作品单独：
哪些天画过它、画了多久。两者都可以导出为 CSV。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-stats.png" width="100%" alt="按日、按小时、按星期的绘画时间，以及全年日历"></a><br>
<sub>原尺寸：<a href="docs/images/readme/stats-month.png">月</a> · <a href="docs/images/readme/stats-hours.png">小时</a> · <a href="docs/images/readme/stats-weekdays.png">星期</a> · <a href="docs/images/readme/stats-calendar.png">日历</a></sub></p>

### 值得了解的设置

设置下笔需要多大力度、SAI 的语言，并查看手势。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-settings.png" width="100%" alt="笔压、SAI 的语言、手势速查表和作品保存位置"></a><br>
<sub>原尺寸：<a href="docs/images/readme/start-pen-pressure.png">笔压</a> · <a href="docs/images/readme/start-language.png">语言</a> · <a href="docs/images/readme/gestures-cheat-sheet.png">速查表</a> · <a href="docs/images/readme/drives-cheat-sheet.png">驱动器</a></sub></p>

## 常见问题

大家在 Reddit 上问过的问题，按主题分类。点按问题即可展开。**向我提问之前，请先在这里找一找：**
如果答案已经写在这份 README 里，我就不再回复了。浏览器的*在页面中查找*很有用（搜索“右键”“缩放”“Wacom”……）。

[安装之前](#安装之前) ·
[授权与 SAI 版本](#授权和-sai-版本) ·
[延迟与速度](#延迟和速度) ·
[笔、手指与键盘](#笔手指和键盘) ·
[SAI 出问题时](#sai-出问题时) ·
[作品、笔刷与文件](#作品笔刷和文件) ·
[语言、外观与设置](#语言外观和设置)

### 安装之前

<details>
<summary><b>我的平板或笔能用吗？</b></summary>

本应用为 **Samsung S Pen** 制作并测试。也有用户在华为、绘王（Huion）、联想、友基（Ugee）、Wacom、小米和
XP-Pen 的设备上使用（[已测试设备](#已测试的设备)）。只要笔能把压感传给 Android，应该就能用：您可以
[一分钟内检查一支笔](#一分钟检查一支笔无需-sai)，在商店里也可以。被动式触控笔
（橡胶头或圆片头）没有压感。更多内容见[哪些设备和笔可以用](#支持哪些设备和笔)。

**最快的答案：** 在[我的设备能用吗？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/)页面选择您的设备，有 English、日本語、
Русский 和中文版本。

</details>

<details>
<summary><b>APK 装不上</b></summary>

Android 只有在您允许之后，才会安装 Play 商店以外的应用：它会针对您的浏览器或文件管理器询问一次
（设置 > 应用 > 特殊访问权限 > **Install unknown apps**（安装未知应用））。只下载
`SAI-Pen-<version>.apk`，不要下载 `sources.tar`。Pen 不在 Google Play 上：每个版本
都是一个 [GitHub release](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)。

</details>

<details>
<summary><b>iPad？Mac？Linux？</b></summary>

- **Mac：** 可以，[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)。
- **iPad：** 很遗憾，不行。iPad 应用在运行时不允许生成代码（JIT），而 Windows 程序要在 ARM 芯片上
  跑得足够快、能用来画画，就需要这一点。在 App Store 之外，每个人都得自己给应用签名，而且用免费
  Apple ID 的话，每 7 天就要重新签一次。
- **Linux：** 不在这个项目的范围内。

</details>

<details>
<summary><b>Pen 会把什么发送到别处吗？</b></summary>

不会。什么都不会离开设备：Pen 从不把您的文件或授权发送到任何地方。

</details>

<details>
<summary><b>APK 安全吗？杀毒软件报了警告</b></summary>

这个问题问得很好。作为软件工程师，我自己对网上下载的东西也很警惕，所以下面是不用相信我、您自己就能检查的方法。

**开源。** APK 里的一切都来自本仓库的代码和 [THIRD_PARTY.md](THIRD_PARTY.md) 列出的组件，每个版本的 APK
旁边都有对应的源码压缩包。

**VirusTotal** 会用约 60 款杀毒软件检查一个文件：[Pen 0.7.2 的结果](https://www.virustotal.com/gui/file/13699707ec3883494e337ed9150951eb9ebc97b3806f4ca5f9faba29bd749293/detection)。62 款中有 60 款没有发现任何问题，
包括 Microsoft、ESET、Malwarebytes、Symantec 和 Avast Mobile。另外两款给出警告，都是这类应用常见的误报：

- **Bitdefender：`Android.Riskware.Repack`。** “Repack”指的是由别人修改并重新签名的另一个应用。这没错：
  Pen 是在 Winlator 的基础上做的。Bitdefender 把它归为可能不需要的程序（PUA），而不是病毒。
- **Tamiza：`ML:Win64/Generic.T5`。** “ML”指机器学习：根据文件的样子做出的猜测，不是已知病毒。
  “Win64”指 64 位 Windows 文件。为了运行 SAI，Pen 带有 Wine 及其 Windows 文件（`.exe`、`.dll`）。
  其他杀毒软件都不认同。

VirusTotal 还会检查 APK 里的每个文件。在 0.7.1 的检查中，只有一个文件有警告：我们自己的 `winhandler.exe`（69 款中 3 款）。

**为什么 Android 应用里会有 Windows 的 `.exe`？** SAI 是 Windows 程序，运行在 Wine 里。Pen 是 Android 应用，
够不到 Windows 内部：只有在 Wine 里运行的程序才能启动 SAI、找到它的窗口或在里面按键。`winhandler.exe` 就是这个助手。
Pen 告诉它做什么，它会：

- 启动 SAI，并告诉 Pen Wine 已就绪；
- 像 SAI 的红色 ✕ 那样关闭 SAI，所以 SAI 仍会询问是否保存（Pen 里红色的 **Exit SAI2**）；
- 在 SAI 的窗口被最小化或移出屏幕时把它找回来（**Bring SAI back**）；
- 把您在 Android 键盘上输入的文字打进 SAI，包括中文、日文等；
- 把您在 Android 上复制的文字放进 SAI 的剪贴板；
- 列出 Wine 里的程序，并选择 SAI 使用哪些处理器核心（这样 SAI 卡住时不会拖垮整台设备）；
- 在 Android 浏览器里打开 SAI 打开的链接（比如它的帮助页面）。

它只通过设备自己的本机地址（127.0.0.1）与 Pen 通信，从不连接互联网。Pen 所基于的 Winlator 自带一个未公开源码的
`winhandler.exe`。Pen 用自己从零写的版本替换了它，所以 APK 里的每个程序都有源码：[`winhandler/`](winhandler) 文件夹。

列出程序、输入文字、关闭程序、更改处理器核心，正是杀毒软件在小型未签名 `.exe` 里会怀疑的行为，因为恶意软件也会这么做。
在这里，这是 Pen 替您操作 SAI 的方式。

**APK 里我们自己的 Windows 文件的源码：**

- `winhandler.exe`：本仓库的 [`winhandler/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/winhandler)。每次构建都由这些代码编译而成。
- `saistart.dll`：本仓库的 [`saistart/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/saistart)，编译方式相同。它让 SAI 启动更快：
  `winhandler.exe` 把它载入 SAI，由它在 SAI 内部直接回答 SAI 原本要问 Wine 成千上万次的问题。
- `wintab32.dll`，本项目的核心。Android 上的 Wine 本身拿不到笔的压感，没有这个 DLL，SAI 画的每条线都是同样的力度。
  源码：本项目 Mac 版的 [`wintab-src/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix/tree/main/wintab-src)。那里的 DLL 可能与 APK 里的略有不同：每个版本 DLL 的确切源码在该版本 `sources.tar` 的 `wintab-src/` 里。

**您的 APK 是真的吗？** 请只从 [Releases](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases) 下载。它的签名证书（SHA-256）是：

`e7beb526bb86b05b0dedf131e0191b42e18a66c2ebaad9b9806d598ce0791e61`

可以用 AppVerifier 等应用或 `apksigner verify --print-certs` 查看。Android 只会在证书相同时把更新装在 Pen 上，
所以被改过的副本无法悄悄替换您的 Pen。

</details>

### 授权和 SAI 版本

<details>
<summary><b>SAI 说我的授权证书不对。我必须再买一次 SAI 吗？</b></summary>

不用。证书是针对一个 System ID 生成的，而设备上的 SAI 有它自己的 System ID，所以您电脑上的 `.slc`
在这里用不了。用您已有的授权，为设备的 System ID 免费生成一个新证书即可：[您的 SAI 授权](#您的-sai-授权)。

</details>

<details>
<summary><b>SAI 崩溃或无法启动（例如添加授权之后）</b></summary>

看看您用的是哪个 SAI：标题栏上会显示，比如 *PaintTool SAI Ver.2 (64bit)
Alpha.2026.10.19*。

- **32bit SAI：** 请使用 **64bit** 版本。32 位 Windows 程序在 Android 设备上运行要困难得多，
  而且有用户反馈 32bit SAI 无法正常启动。
- **2026 年之前的版本：** 请使用 2026 年的版本。更早的版本能启动，但画画时没有笔压。

见 [SAI 版本](#sai-版本)。

</details>

<details>
<summary><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a><b>我下载了更新的 SAI，但 Pen 还是打开旧的</b></summary>

从 0.7.7 起，如果正在使用的 SAI2 旁边有更新的版本（还没解压的 zip 也算），Pen 会在开始屏幕上提醒您，点一下即可切换。
除此之外，Pen 会继续使用它最先找到的 SAI。手动更换的方法：

解压新的 SAI（整个文件夹），然后在 Pen 的界面上点 **Change SAI2…**（更换 SAI）：它会列出
设备上的所有 SAI，最新的在前，并标出当前正在使用的那个。点您想用的那个，或者点列表末尾的
**Choose the folder myself…**（自己选择文件夹）。您的笔刷、设置和授权都会保留。

</details>

### 延迟和速度

<details>
<summary><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><b>为什么会有延迟，怎样减少？</b></summary>

**原因。** SAI 是为电脑处理器编写的 Windows 程序，而您的设备用的是另一种处理器（ARM）。
所以 Pen 通过 Wine（代替 Windows）和 Box64（在运行时把 SAI 的代码翻译成您的处理器能执行的代码）
来运行它。除此之外，SAI 画出的每一帧画面都要先经过一个虚拟屏幕，才能到达您的屏幕。每一步都要花一点时间，
所以笔画不可能像在电脑上那样即时。您能感觉到多少延迟取决于设备：处理器越新越快、内存越大，延迟就越小。

**怎样减少。** 您可以试试这些：

- **从 0.4.35 起：** SAI 只看到设备的快速核心（*Speed > Cores SAI sees*（速度 > SAI 可见的核心）），这是
  自动设置的。保持推荐的数量，并在 *Fast cores*（快速核心）下保持选择 **Drawing**（绘画）。
  原因：见本条回答的末尾。
- **从 0.4.29 起：** 在 Pen 界面的 **Speed**（速度）下试试 **Screen drawing**（屏幕绘制）：**Front buffer**（前缓冲）或 **Front buffer
  while drawing**（绘画时使用前缓冲）。这样 SAI 的画面会直接显示到屏幕上，而不用在 Android 的队列里等待，
  墨迹就会更早出现。如果在您的设备上画面闪烁、跳动或撕裂，请改回
  **Standard**（标准，从 0.4.30 起为默认值）。如果笔悬停时笔刷圆圈的残片留在屏幕上
  （用大笔刷时，新圆圈周围会留下旧圆圈的碎片），也同样改回：
  在 Galaxy Tab S6 Lite 上这只在使用前缓冲时出现，改成 **Standard** 后就消失了。
  从 0.5.5 起，前缓冲只复制屏幕上变化的那一块，留下的圆圈残片少了很多。
  这是一种取舍：笔迹快得多，但拖动或滚动时会有些卡顿和小毛病。两方面的短片在
  [第一次使用？快速上手](#第一次使用快速上手)里。我自己在用；如果您介意，**Standard**（标准）也很好。
- 打开 Pen 开始界面上的 **Good to draw**（适合画画）：它会显示此刻可能拖慢 SAI 的因素（内存、
  省电模式、发热、存储空间）以及有帮助的做法。
- 在点 **Start SAI2**（启动 SAI）之前，试试降低 **Speed**（速度）下的 **Screen sharpness**（屏幕清晰度）。理论上，要绘制的像素越少，
  笔画就越快。根据我的经验，差别不大，但仍值得在你的设备上试一试。如果所有东西都变得太大，就在 **Start SAI2**（启动 SAI）下面的
  **SAI2 界面大小** 里换一个大小。
- 使用较小的画布和较少的图层。
- 画画前关闭其他应用，让 SAI 有更多内存。
- 使用较轻的笔刷。带纹理或混色的笔刷最重，普通圆形笔刷最轻（见下一个问题）。

如果某一样东西比其他的卡得多，比如某个笔刷或缩放，请在
[报告问题](#报告问题)中说明是哪个。

为了让 SAI 更快尝试过哪些方法，哪些有用、哪些没用（Box64 参数、核心、ARM 上的 Wine）：
[SPEED.md](SPEED.md)。

<details>
<summary>为什么 SAI 只看到快速核心（从 0.4.35 起）</summary>

SAI 会把每一笔
按它看到的处理器数量分成几份。现在 Pen 默认让 SAI 看到的核心数等于
设备的快速核心数（至少 2 个），这样每一份都能在快速核心上运行。在 Galaxy Tab S6
Lite 上，同样的笔画 SAI 所需的处理器少了约 30%，最慢的笔画也更快跟上了笔。
在 Galaxy Tab S9 FE+ 上，有用户说以前会卡的笔刷从那以后好用多了。SAI 的外观和画法都没有任何变化。

您可以在 Pen 界面的 **Speed > Cores SAI sees**（速度 > SAI 可见的核心）下修改，那里会显示
设备的核心（绿色为快速，黄色为较慢）：改成别的数量，或选 **All**（全部）使用所有核心，和以前一样。

<details>
<summary>SAI 自己的设置，以及 Pen 0.4.34 或更早版本</summary>

SAI 本身也有同样的设置：**Other > Options > Environment**，*CPU Cores Assignment* **C**
和 *Number of CPU Cores Used*。两者只用其一：使用 Pen 0.4.35 或更新版本时，请把 SAI
自己的设置保持为 **A**（默认值）。

使用 0.4.34 或更早版本时，请在 SAI 里设置：选择 **C**，设为您设备的**快速**核心数
（至少 2 个；在网上搜索您的处理器和“cores”（核心），Galaxy Tab S6 Lite (2022) 有 2 个，2020 款有 4 个），
按 **OK** 并重启 SAI。在 Pen 界面的 *Speed > Fast cores*（速度 > 快速核心）下保持选择 **Drawing**（绘画）。

<img src="docs/images/sai-pen-fast-cores-drawing.png" width="450" alt="Pen 的界面：快速处理器核心，在 Drawing、All of SAI 和 Off 中选择了 Drawing">

<img src="docs/images/sai-cpu-cores-c2.png" width="600" alt="SAI 的 Options、Environment：CPU Cores Assignment 设为 C，减少使用的 CPU 核心数，8 个核心中使用 2 个">

</details>

</details>

</details>

<details>
<summary><b>有些笔刷在快速画线时会卡</b></summary>

带形状的笔刷（比如 Acrylic）每画一笔，SAI 自己要做的工作都比圆形笔刷多得多：
处理器占用大约两倍，墨迹也出现得更晚。这是 SAI 自己的笔刷绘制，而不是
Pen 额外加上的。圆形笔刷、涂抹、变形和套索填充都不会卡。

</details>

<details>
<summary><b>为什么 SAI 启动这么慢？</b></summary>

SAI 打开需要多长时间，主要取决于处理器。从点 **Start SAI2**（启动 SAI）
到 SAI 打开的实测时间：

| 设备 | 处理器 | 最快的核心 | SAI 启动用时 |
|---|---|---|---|
| Galaxy S24 Ultra | Snapdragon 8 Gen 3 | Cortex-X4, 3.4 GHz | 约 5 秒 |
| Galaxy Tab S6 Lite (2022) | Snapdragon 720G | Cortex-A76, 2.3 GHz（2 个快速核心 + 6 个慢速核心） | 约 21 秒 |

两个数字都是用 Pen 0.5.5 测的。从 0.7.5 起，Galaxy Tab S6 Lite 约需 8 秒。

为什么这么慢（这是我们目前最好的理解，还没有逐步测量过）：

- **启动过程几乎全部一次只在一个核心上运行。** Wine（运行 Windows 程序的那一层）
  一个接一个地启动它的各个部分，每一部分都要等前一部分完成。所以重要的是单个核心的速度，
  而不是核心有多少。
- **每次启动都要翻译 SAI 的代码。** SAI 和 Wine 是为电脑处理器（x86）编写的，
  Box64 在它们运行时把代码翻译给您手机或平板的处理器（ARM）。两次启动之间什么都不保留，
  所以每次都要重来一遍，对慢核心来说这是很重的工作。
- **存储和内存。** 启动时 Wine 要读取几百兆字节的文件。便宜的平板存储更慢
  （eMMC 而不是 UFS），内存也更少，所以这一步也更久。

**想估计 SAI 在您的设备上启动有多快**，可以查一下它的处理器的单核分数，
例如 Geekbench 6：Snapdragon 8 Gen 3 约 2200 分，Snapdragon 720G 约 550 分，
大约少 4 倍，和 5 秒对 21 秒差不多。单核分数是 S24 Ultra 一半的处理器，
启动 SAI 大概需要 10 秒左右。这只是粗略的参考：存储、内存以及同时运行的其他程序
会让结果有些变化。同样的单核速度也决定了您画画有多流畅：见
[应该用哪台设备](#which-device-should-i-use-so-that-sai-doesnt-lag)。

</details>

<details>
<summary><a id="why-is-sai-slow-after-a-restart"></a><b>为什么刚重启平板后 SAI 启动特别慢？</b></summary>

因为 Android 自己还没有完全启动好。重启后的大约第一分钟里，它会在后台打开很多自己的程序，
SAI 只能和它们分用处理器、内存和存储。这是最可能的原因；我们实际测量的是启动用时，
设备是 Galaxy Tab S6 Lite (2022)：

| 什么时候打开 SAI | SAI 启动用时 |
|---|---|
| 重启后约 1 分钟 | 36 到 39 秒 |
| 重启后 2 到 3 分半钟 | 约 10 秒 |
| 其他时候 | 约 8 秒 |

**怎么办：** 重启后等 2 到 3 分钟再打开 SAI。在这第一分钟里，Pen 的 **Start SAI2**（启动 SAI）按钮
也可能要过一会儿才出现。这不是故障，之后的启动又会变快。

这些数字是在一台平板上每种情况测一两次得到的：更快的设备用时更短，更慢的设备用时更长。

</details>

<details>
<summary><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a><b>用哪台设备 SAI 才不卡？</b></summary>

**请不要只为了 Pen 而购买设备。** 这里写的都不是承诺：Pen 由一个人在两台三星设备上开发，
别人能用的设备，到您手上也可能用不了或者很慢。另外，Android 或 One UI 的更新也可能让它无法使用，即使之前一切正常。

这是粗略的参考，不是跑分。它主要来自 Pen 的工作原理，再加上少数几个人的
一些反馈（[已测试设备](#已测试的设备)），所以请把它当作一个最佳猜测。

**最重要的是处理器**，尤其是单个核心有多快。SAI 的代码在运行时会被
翻译给您的处理器（见[为什么会有延迟](#why-is-there-lag-and-how-do-i-reduce-it)），而 SAI 画一笔主要用
一个核心，所以一个快速核心比很多慢速核心更有用。**内存其次：** 内存太少时，
Android 会挤压 SAI，它就会时不时卡一下。4 GB 能用但会卡顿，6 GB 用小画布没问题，
**8 GB 或以上就很舒服**，12 GB 适合有很多图层的大画布。显卡芯片的影响很小。

| 等级 | 处理器 | 设备举例 | 使用感受 |
|---|---|---|---|
| **很好** | Snapdragon 8 Gen 2 / 8 Gen 3 / 8 Elite 及更新，Dimensity 9300 / 9400 | Galaxy S26 Ultra ✓，Galaxy S25 Ultra ✓ (?)，Galaxy Tab S9 / S9+ / S9 Ultra ✓（不是 FE），Galaxy Tab S10+ ✓ / S10 Ultra，Galaxy Tab S11 / S11 Ultra ✓，Lenovo Legion Tab Gen 3 ✓，OnePlus Pad 2 | S26 Ultra：一切都很快 |
| **不错，重笔刷有一点延迟** | Snapdragon 8 Gen 1，8s Gen 3，870 | Galaxy Tab S8 / S8+ / S8 Ultra ✓，Xiaomi Pad 7 Pro ✓，Xiaomi Pad 6 ✓，Wacom MovinkPad 14 ✓ | 能用，有轻微延迟 |
| **中等，重笔刷会卡** | Exynos 1380 / 1580，Snapdragon 7 系列 | Galaxy Tab S9 FE / FE+ ✓，Galaxy Tab S10 Lite ✓, Galaxy Tab S10 FE / FE+ ✓，Xiaomi Pad 7（不是 Pro），Huawei MatePad 11.5 PaperMatte ✓ | 圆形笔刷没问题，带形状的笔刷快速画线时会卡 |
| **慢** | Snapdragon 720G 及更慢，Exynos 9611，Helio，Unisoc | Galaxy Tab S6 Lite (2022) ✓，Galaxy Tab S6 Lite (2020) ✓（Exynos 9611，比 2022 款更慢），Ugee UT2 ✓ (Helio G99)，Wacom MovinkPad 11 ✓ (Helio G99)，Galaxy Tab A 等入门平板 | 能用，但时不时会变慢，大画布和 4 GB 内存时更明显 |

✓ 表示有人在上面运行过 Pen。其他设备只是按处理器归类的。无论您用哪台设备，
都需要一支有压感的笔：[一分钟内检查一支笔](#一分钟检查一支笔无需-sai)。

</details>

<details>
<summary><b>您会选哪款平板？</b></summary>

常有人问我这个问题，老实说我说不出哪款最好：我自己只在三星
设备上画过。根据我自己的设备，我能说的是：

- **Galaxy Tab S6 Lite (2022)：** 有点慢，但当 SAI 只看到快速核心时就没问题，Pen
  默认就是这样设置的（*Speed > Cores SAI sees*（速度 > SAI 可见的核心））。注意：同名的 2020 款处理器更老、更慢（Exynos 9611），
  SAI 在上面也更慢（[已测试的设备](#已测试的设备)）。
- **Galaxy S24 Ultra：** SAI 飞快。

我一直在代码里尽可能地让 Pen 更快，让旧设备也能用得更好。
但代码能做到的有个极限：SAI 运行在模拟器里，慢的处理器依然是慢的。
我认为 Pen 在速度和对处理器核心的利用上，已经差不多到了这个极限，
至少就我能想到的所有办法而言。

我不是在劝任何人买平板或者买任何东西：买什么是您自己的选择，风险也由您自己承担。
不过如果我要给自己挑一台新平板，我会看这些：

- **多个快速处理器核心。** SAI 运行在模拟器里（Box64 在它运行时翻译它的代码），
  所以它对处理器要求很高，而且 SAI 会把每一笔分配到它看到的核心上。
  快速核心越多、越快，延迟就越小。在网上搜索处理器和“cores”（核心）。
  上面那个问题按处理器对设备做了分类。
- **适合您画画的尺寸。**
- **笔。** 对我来说这是决定性的：我很喜欢三星的 S Pen，因为它非常轻。Apple 的
  笔我拿着觉得挺重，长时间画画时，轻的笔要舒服得多，
  至少对我来说是这样。其他品牌也可以，只要笔有压感：
  [一分钟内检查一支笔](#一分钟检查一支笔无需-sai)。

</details>

### 笔、手指和键盘

<details>
<summary><b>用笔点一下被算成了好几次点击</b></summary>

检查 SAI 的笔设置：在 SAI 中打开 **Options**，看 **Pen Tablet Control API**。它应该是
**Use WinTab API**。如果选的是 **Use WinTab API with Ver.1 Compatible Method**，点一下可能会被算成
好几次点击（这是一位用户发现的，谢谢！）。改回 **Use WinTab API**，然后重启
SAI。

</details>

<details>
<summary><b>怎样点右键？</b></summary>

**用两根手指同时点一下屏幕**，要快，手指不要移动（移动两根手指会
滚动画布）。或者按笔的侧键。右键点击会发生在光标所在的位置。
两者都可以在 Pen 开始界面的 **Gestures**（手势）下更改。

</details>

<details>
<summary><b>用 USB 连接的 Wacom Intuos（或其他数位板）在 SAI 里没反应</b></summary>

Winlator 的一个设置会把笔从 SAI 那里拿走。取消勾选它：

1. 先关闭 SAI（**File > Exit**）。
2. 在 Pen 的界面上点 **More**（更多），然后点 **Winlator settings**（Winlator 设置）。
3. 点左上角的 **☰**，然后点 **Settings**。
4. 取消勾选 **Capture pointer on external mouse**。
5. 点右下角蓝色的 **✓** 保存。
6. 完全关闭 Pen（从最近使用的应用中划掉），然后重新打开。

这样笔就能在 SAI 里带压感画画了（目前在 Galaxy S26 Ultra 和 Infinix Note 40 上可以）。XP-Pen Magic Drawing Pad 用同样的设置也能解决：Android 把它的笔当作通过 USB 连接的数位板。

**数位板可能不是和屏幕 1:1 对应的。** 在 Infinix 上，整个数位板对应整个
屏幕。在 Galaxy S26 Ultra 上，只有数位板的一部分（大约五分之一）对应。这是手机上的
Android 造成的：在 SAI 之外也会这样，这个设置改变不了。数位板的形状
也和手机屏幕不同，所以画面可能看起来有点被拉伸（在 ibisPaint 里也一样）。

如果您也用鼠标，用鼠标的时候请保持勾选这个设置：它让鼠标在 SAI 里有正常的
光标速度。

</details>

<details>
<summary><b>8BitDo Micro 这样的游戏手柄能用吗？</b></summary>

**部分能用，而且是实验性的。** 我自己没有手柄，所以是靠模拟手柄来做这个功能的，
再根据您的反馈来修复。有些功能能用，有些暂时还不行。

手柄背面的开关可以在两种方式之间选择：

- **Android 模式**（8BitDo Micro 上的 **D**）：在 Pen 界面的
  **Pen > Other devices > Controller**（笔 > 其他设备 > 手柄）下设置每个按键。一个按键可以按下某个键或快捷键（比如 Ctrl+Z），
  在您按住时一直按住 Shift、Ctrl 或 Alt，点击，或者打开键盘。
  - **能用：** 各个按键（A、B、X、Y、L、R、L2、R2、− 和 +），以及从 0.6.6 起的十字键，
    这是一位 Micro 用户反馈的。
  - **不能用：Star（★）键。** 在 Android 模式下，它只在手柄内部开关连发功能，
    不会向设备发送任何东西，所以没有应用能看到它。
- **键盘模式**（**K**）：手柄像键盘一样工作，它的按键直接发送给 SAI。
  Pen 的 Controller（手柄）设置在这里不起作用：请改在 8BitDo 的 **Ultimate
  Software** 应用里设置按键。那个应用还能给 Star 键分配一个键，而这个键做什么由 SAI 自己的快捷键
  设置决定。

有些手柄会把 A 和 B，或者 X 和 Y 对调：如果某个按键做的是另一行写的事，就设置那一行。
如果您的手柄有什么不能用，请在[报告问题](#报告问题)中告诉我是哪款手柄、
哪种模式。

</details>

<details>
<summary><b>两指缩放很不好用，或者完全不能用</b></summary>

**如果缩放卡顿**，请从上往下试，觉得顺畅了就可以停。第 3 和第 5 步需要 Pen 0.7.6 或更新版本。如果某一步有帮助，请
[告诉我](https://www.ametrien.dev/bug-report)是哪一步，以及您用的是哪款平板。

1. **把 Pen 更新到 0.7.6。** 从 0.7.5 起，缩放大约快一倍（在 Galaxy Tab S6 Lite 上测得）。
2. **关闭省电模式。** 开启时，Android 会降低处理器速度。
3. **手势 > 双指 > 缩放：不等待。** 每一级都立即发给 SAI。想边画边改，就把四根手指按在 SAI 上不动。
4. **速度 > 屏幕清晰度：1200**，如果屏幕原生就是 1200，请选 **900**。SAI 要画的像素更少，但画面会稍微模糊。然后重新启动 SAI。
5. **手势 > 双指 > 缩放：抬起手指时。** 适合较慢的平板：松开手指时，SAI 只缩放一次。

缩放的其他问题：

- **缩放完全没反应，或突然失灵**：先检查 SAI 的笔设置。在 SAI 中打开 **Other > Options > Pen Tablet**，把 **Pen Tablet Control API** 设为
  **Use WinTab API**，然后重启 SAI。一位 Galaxy Tab S9 FE（Android 16，SAI Alpha.2026.10.19）用户在 Pen 0.7.4 中缩放突然失灵，
  其他功能都正常，这样设置后就恢复了。如果已经是这个设置，或者没有用：在手势 > 双指 > 缩放中选择**像鼠标滚轮一样**。
- **手指要张得很开才缩放**：在手势 > 双指中，把**缩放速度**调到 1.5× 或 2×。
- **缩放时闪烁或留下残影**：在速度 > 屏幕绘制中选择**绘画时使用前缓冲**，然后重新启动 SAI。

还是卡？缩放几秒钟，然后在 Pen 的开始界面打开**帮助 > 慢或卡顿**，把报告发给我。从中能看出 SAI 画得有多快。

**如果刚画完时双指缩放没反应**，请检查 Pen 界面 **Palm**（手掌）下的[防误触](#防误触)：关闭 **Ignore fingers
while the pen is near, and 0.5 s after**（笔靠近时及之后 0.5 秒内忽略手指）。笔悬停在屏幕上方时，以及一笔画完后的 0.5 秒内，
它会忽略所有手指，所以刚画完、笔还在手里时用两指捏合，经常
完全缩放不了。

对我来说效果最好的是另外两项打开、这一项关闭：

- **Ignore touches Android marks as a palm**（忽略 Android 标记为手掌的触摸）：打开
- **Ignore large touches, like the side of a hand**（忽略大面积触摸，比如手的侧面）：打开
- **Ignore fingers while the pen is near, and 0.5 s after**（笔靠近时及之后 0.5 秒内忽略手指）：关闭

我不推荐第三项：它是一个额外的检查，会让缩放、滚动和旋转
画布变得更难。只有在另外两项打开后手掌仍然会点击或移动光标时，才打开它。

</details>

<details>
<summary><b>双指缩放的方向反了</b></summary>

两指张开反而缩小，两指捏合反而放大？很可能是 SAI 中勾选了反转鼠标滚轮缩放方向的选项。
Pen 把双指缩放作为滚轮转动发送给 SAI，所以 SAI 也会把它反过来。
如果您使用从电脑复制来的 SAI 文件夹，这个设置可能也一起带过来了。

用下面任意一种方法即可（不要两种都用）：

- **在 Pen 中**（从 0.6.4 起）：打开 **Pen > Mouse wheel (experimental)**（笔 > 鼠标滚轮（实验性）），
  开启 **Pinch zooms the other way**（反向双指缩放）。鼠标滚轮仍保持您在 SAI 中的设置。
- **在 SAI 中：** 取消勾选反转鼠标滚轮缩放方向的选项。

</details>

<details>
<summary><b>怎样打开键盘，来输入文件名或画布尺寸？</b></summary>

1. 在 SAI 里，点您想输入的框（文件名、宽度、高度）。
2. **用三根手指同时点一下屏幕。** 平板的键盘就会打开。
3. 输入。要关闭键盘，用 Android 的 **Back**（返回）手势或按钮。

如果三指不行，就**用四根手指点一下**，在左侧菜单里选择 **Keyboard**。
键盘可能会挡住屏幕的一大块，在手机上尤其如此：从 0.5.2 起，
[Pen 的键盘](#pen-的键盘)（屏幕按键中的 **⌨**，或从 0.5.5 起单独的
**⌨** 按钮）会改为浮在 SAI 上方。

三指点击可以在 Pen 开始界面的 **Gestures**（手势）下更改。

</details>

<details>
<summary><b>能用 Ctrl、Alt 和快捷键吗？（变形、透视尺……）</b></summary>

- **命令**，比如 Transform、Undo 或 Save，在 SAI 顶部的菜单里也有，所以不用键盘
  也能在那里点。
- **有些操作需要在用笔时按住某个键。** 例如，要在 SAI 中调整
  **透视尺**，就要在拖动它的控制点时（移动或旋转地平线）按住 **Ctrl** 或 **Alt**。
  平板自带的键盘无法按住 Ctrl 或 Alt。
- **从 0.4.28 起：[屏幕按键](#屏幕按键ctrlctrlzctrlt)。** SAI 上方的一个小按钮
  可以打开可按住的 Ctrl，以及 Ctrl+Z、Ctrl+T 或 Enter 等快捷键，每个点一下就行。具体要哪些由您
  自己在 Pen 开始界面的 **Keys**（按键）下选择，或者直接在 SAI 上方用
  它们的 **⚙** 选择。从 0.5.5 起，您还可以自己建分组，比如 Ctrl+Z 和 Ctrl+Y，让它们
  单独浮在 SAI 上方。
- **蓝牙键盘**好用得多：从 0.4.24 起所有快捷键都能用，包括带 Shift 的，
  从 0.4.27 起 Tab 和 Shift+Tab 也能用。

</details>

<details>
<summary><b>四指打开的菜单里有什么？</b></summary>

**用四根手指同时点一下屏幕**，一个菜单会从左边滑出来：

- **Pen: licence and settings**（Pen：授权和设置）会关闭 SAI 并打开 Pen 的界面。SAI 会先
  询问未保存的作品。
- **Keyboard** 打开平板的键盘，和三指点击一样。
- **Toggle Fullscreen**（切换全屏）、**Magnifier**（放大镜）和 **Exit**（关闭 SAI，SAI 会先询问未保存的作品），还有几个 Winlator 自己的
  工具，比如 **Task Manager**（任务管理器）和 **Logs**（日志）。

点菜单外面，或者把它向左划回去，就能关闭它。

</details>

### SAI 出问题时

<details>
<summary><b>SAI 没有响应，点它的红色 ✕ 也没用</b></summary>

这种情况很少见，可能发生在快速核心很少的设备上：SAI 让它能用的每个核心都满负荷运行
（比如 2 个核心都占满），没有余力再响应您，包括红色的 **✕**。这曾在
Galaxy Tab S6 Lite 上出现过一次，是在一张小草图上画了一条线并撤销之后。

**从 0.5.4 起**，当 SAI 用满它能用的所有核心达 10 秒时，Pen 会察觉到，让它
使用设备的全部核心，并告诉您。这时 SAI 画起来可能会稍慢一点：请**保存您的
作品**，然后关闭并重新启动 SAI，就能重新只用快速核心。**Report a problem**（报告问题）现在也会
在每次使用中记录几次 SAI 的处理器占用，所以如果您遇到这种情况，请把它发过来。
想自己观察的话，打开 **Show how busy SAI's cores are**（显示 SAI 核心的繁忙程度）：在 Pen 界面的 **Keys**（按键）下，
或者在 SAI 上方设置的 **Cores**（核心）标签页里（四根手指按住不动）。SAI 上方会出现一个小仪表
（在右下角，可以拖到任何地方），SAI 变忙时变黄，到达上限时变红（上限就是条上的
标记：SAI 使用 2 个核心时为 180%）；按键的手势会把它和按键一起隐藏、显示。如果 SAI
即使用上所有核心也一直处于上限，Pen 会告诉您：请保存并关闭 SAI。

如果过了一两分钟 SAI 还是没有响应，它就不会恢复了：在最近使用的应用中划掉 Pen。
没保存的内容会丢失，所以请经常保存。

</details>

<details>
<summary><b>关闭 SAI 后，它忘了我新加的工具或设置</b></summary>

请用 SAI 右上角它自己的红色 **✕**（或 **File > Exit**）关闭 SAI。SAI 只有在自己关闭时
才保存设置：您新加的工具、笔刷、面板布局、窗口
大小。如果您改为关闭 Pen（比如在最近使用的应用中把它划掉），那么自 SAI 启动以来
您在 SAI 里改的所有东西都会消失。这不会影响您的作品，只要
您保存过它们。

从 0.4.33 起，无论 SAI 记住的是什么尺寸，它每次都会全屏打开。

</details>

<details>
<summary><b>切换应用时，SAI 会重启，或者忘了我的笔刷、布局或书签</b></summary>

设备内存不足时，Android 会关闭后台应用，而 SAI 只有在正常关闭时
才保存设置。有帮助的做法：

- **Background protection**（后台保护）能让 SAI 保持打开。从 0.4.27 起默认开启。检查方法：
  关闭 SAI，滚动到 Pen 界面的最下方，点 **Winlator settings**（Winlator 设置），然后点 ☰ >
  **Settings** > **System** > **Enable Background Protection**，再点蓝色的 **✓** 保存。
- **还是时不时被关闭？** 它的正下方有 **Enable wakelock when the device is locked**（设备锁定时启用唤醒锁）：
  先打开试试，再关闭试试，看哪种在您的设备上效果更好。SAI 启动时，Android 可能会询问
  通知权限：请点 **Allow**（允许），这个保护是通过通知来运行的。
- 设置 > 应用 > Pen > **Battery**（电池）：选 **Unrestricted**（不受限制）。把 Pen 从 **Sleeping apps**（休眠应用）
  列表中移除。
  从 0.5.2 起，Pen 开始界面上的 **Good to draw**（适合画画）会显示它是否受限（*In the background*（在后台）），而且
  当 SAI 在 Pen 界面之外被关闭后，会告诉您是什么关闭了它：Android 为了释放内存、
  在最近使用的应用中划掉、更新，或是出错。
- **检查 SAI 的笔设置**：在 SAI 中打开 **Other > Options > Pen Tablet**，把 **Pen Tablet Control API** 设为 **Use WinTab API**，然后重启 SAI。
  一位 Galaxy Tab S9 FE（Android 16）用户说，以前切换到其他应用时，Pen 和 SAI 会反复关闭，这样设置后就不再发生了。
  目前只有这一个反馈，所以上面几点也请检查一下。
- 设置好笔刷后，按 SAI 的 **save tool settings**（保存工具设置）按钮，或者用
  **File > Exit** 关闭一次 SAI。

在某些手机上（在 Galaxy S26 Ultra 上见过），SAI 仍然可能重启。在三星平板上它通常会一直保持
打开。

</details>

### 作品、笔刷和文件

<details>
<summary><b>SAI 说已经保存了我的作品，但我在设备上找不到</b></summary>

它很可能在 `C:\` 上，这个盘只存在于应用内部。请用 **File > Save As**
再保存一次到 **`F:\`** 盘：它会出现在 **My Files**（我的文件）（或 **Files**（文件））的 **Documents/SAI Drawings** 下。

关闭 SAI 时，Pen 也会把它在 `C:\users\xuser`（及其 Desktop、Documents 和
Pictures）里找到的作品复制到 **Documents/SAI Drawings**。更多内容见
[您的作品在哪里](#作品保存在哪里驱动器是怎么回事)。

</details>

<details>
<summary><b>怎样导出 PNG，或者分享作品？</b></summary>

**File > Save As**，选择 `.png` 或 `.jpg` 作为文件类型，保存到 **`F:\`** 盘。图片会出现在
设备的 **Gallery**（图库）应用里（相册 *SAI Drawings*），您可以从那里或从
**My Files**（我的文件）分享。SAI 自己的 `.sai2` 文件不会显示在图库里，只在 My Files 里。

</details>

<details>
<summary><b>怎样在 SAI 里打开图库中的图片？</b></summary>

**`G:\`** 盘就是您的图库（从 0.4.31 起）：设备的 `DCIM`（相机、截图）和
`Pictures` 文件夹都在这一处。**`E:\`** 盘是您的整个设备，用来打开其他任何
文件夹里的图片。或者把图片复制到 Documents/SAI Drawings，然后从 `F:\` 打开。

如果您有很多照片和截图，`G:\` 和 `E:\` 打开得很慢、
CPU 很忙，也不必惊讶：SAI 的 Open 窗口会遍历大文件夹里的每一个文件。SAI
Pen 是为 `F:\` 设计的，所以把需要的图片复制到那里是最快的办法。

</details>

<details>
<summary><b>更新或卸载时，我的作品、笔刷和授权安全吗？</b></summary>

- **更新：** 把新的 APK 直接安装在旧版本上。所有东西都会保留。**请先保存作品并
  关闭 SAI：** 安装会立刻关闭 SAI，没保存的内容会丢失。
- **卸载**会删除应用内部的所有东西：`C:\` 上的作品和已安装的授权。
  `F:\` 上的作品、您的笔刷和“下载”中的 `.slc` 会保留。如果重新安装后 SAI 不显示您的笔刷，
  请看下面的*重新安装后 SAI 的笔刷不见了*。

<details>
<summary>从 0.4.22 或更早版本更新？</summary>

在 0.4.23 之前，保存在 SAI 自己文件夹（`C:\users\xuser` 及其 Desktop、Documents 或
Pictures）里的作品会留在应用内部。把新的 APK 安装在旧版本上会保留它们，而 0.4.23 或更新版本
第一次启动时会把它们移到 **Documents/SAI Drawings**。但如果更新失败，您为了装上新版本
卸载了应用，它们就没了。所以请先打开 SAI，把每个作品都保存到
“SAI Drawings”文件夹，并在“文件”应用里确认它们在那里。

</details>

</details>

<details>
<summary><b>能把电脑上的笔刷和预设带过来吗？</b></summary>

可以：在电脑上把 SAI 的 `settings` 文件夹压缩成 zip，然后在 Pen 的界面上添加。详细步骤见
[从电脑带来您的工具和预设](#从电脑导入您的工具和预设)。

</details>

<details>
<summary><b>重新安装后 SAI 的笔刷不见了（选区工具还能用）</b></summary>

卸载后重新安装 Pen，SAI 可能会以空的笔刷列表启动：选区、移动等固定工具都在，却没有铅笔、笔刷和喷枪。
您的笔刷并没有被删除。SAI 把它们存在设备上、应用之外的 *Documents → SYSTEMAX Software Development → SAIv2 → settings* 里，卸载时这个文件夹会保留。
只是重新安装后 SAI 没有显示它们。找回的方法：

1. 关闭 SAI。
2. 在 **My Files**（我的文件）或其他文件管理器里打开 *Documents → SYSTEMAX Software Development → SAIv2*。长按 `settings` 文件夹，选择 **压缩**
   （Compress，可能在 *更多* 里）。zip 留在原处。
3. 把 `settings` 文件夹改名为 `settings-old`。不会删除任何东西。
4. 从 Pen 启动 SAI。SAI 会新建一个带标准笔刷的 `settings` 文件夹，这样就能画画了。关闭 SAI。
5. 在 Pen 界面依次点按 **笔刷**（Brushes）、**从电脑导入我的设置**（Bring my settings from a PC）、
   **自己选择**（Choose it myself），选中第 2 步的 zip。Pen 会放回您原来的设置，并把标准设置留作备份。
6. 启动 SAI。您自己的笔刷就回来了。

避免这种情况：更新时把新的 APK 直接装在旧版本上。更新从不需要卸载。

</details>

### 语言、外观和设置

<details>
<summary><b>日文版 SAI，或者日文显示为方框或乱码</b></summary>

Pen 的界面上有 **Language**（语言）（从 0.4.33 起），包含三行：

- **Pen**（0.6.2）：Pen 自己的界面和按键，可以是英语、日语或俄语。它跟随
  设备的语言，您也可以在这里或在 Android 的应用设置里选择。
- **SAI's menus**（SAI 的菜单）：默认情况下，设备设为日语时是日文，其他语言时是英文。
  您也可以自己选择 **English** 或 **日本語**。SAI 的菜单只有这两种语言。
- **Font for Japanese text**（日文字体），也用于中文和韩文（图层名、文件名、日文菜单）：
  从 Android 自带的字体中选一个，比如 Noto Sans CJK。Pen 只是让 SAI 使用
  您设备上已有的字体：不包含、不复制、也不下载任何字体。

对 SAI 菜单或字体的更改，会在下次启动 SAI 时生效。

**SAI 的 Text 工具**有自己的字体引擎，所以这个设置不会影响它。使用 SAI
**Alpha.2026.11.20** 或更新版本时，Text 工具能显示文字（这个 SAI 版本加入了对 CFF
字体的支持，也就是 Android 上的那种字体）；使用更早的版本时，用它输入的文字会显示为空白方块。使用
Alpha.2026.11.20 时，一旦选中 Text 工具，SAI 还可能在右下角显示“An exception error has occurred”，
而且只要它保持选中，每次启动都会显示。SAI 仍能继续正常工作
（作者在 Galaxy Tab S6 Lite 上见过）。

**在 Text 工具中使用自己的字体：**把 `.ttf` 文件放进 **Documents/SAI Drawings/Fonts**
（在 SAI 中是 `F:\Fonts`；里面的文件夹也可以，最多两层），然后重新启动 SAI，Text 工具的列表里就会出现它们。
只支持 TrueType 字体：大多数 `.otf` 文件是 CFF 字体，SAI 不一定能读取，所以 Pen 不会加入它们。
把文件从文件夹中移走后，下次启动时它也会从 SAI 中消失。

> **只有 `.otf` 字体？** 先直接放进文件夹试试：有些 `.otf` 文件内部是 TrueType，可以直接使用。
> 如果它没有出现在 Text 工具中，请在电脑上把它转换为 `.ttf`，例如用免费的
> [FontForge](https://fontforge.org)：**File → Open** 打开 `.otf`，然后 **File → Generate Fonts…**，
> 选择 **TrueType** 并保存。转换前请先确认字体的许可证允许这样做。

一位用户在设为日语的设备上测试过：SAI 以日文打开，并且
[一切都显示正常](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/)。谢谢！

您不需要按照 Winlator 自己的日文设置步骤去做。

</details>

<details>
<summary><b>怎样使用深色界面？</b></summary>

这是 SAI 自己的设置，但只在 **Alpha** 版本里有：**Window > Window Color > Dark Colors**。

SYSTEMAX 的[下载页面](https://www.systemax.jp/en/sai/devdept.html)上有两个 SAI Ver.2 版本：

- **Technical Preview Stable Version**（2026-07-02b），在页面顶部：SAI 大改版之前的
  最后一个版本。它没有深色配色。它的标题栏写着 *Preview.2026.07.02b*。
- **Technical Preview Major Renovated Version**，在页面靠下的位置：更新的版本线，有深色
  配色。它的文件名和标题栏写着 *Alpha*：**Alpha.2026.10.19** 及之后的每个 Alpha
  都有深色配色。SYSTEMAX 提醒，用它保存的文件和快捷键在旧版本中无法使用。

<img src="docs/images/sai-title-alpha.png" width="466" alt="深色配色的 SAI 标题栏：PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19，带有 File、Edit、Canvas、Layer、Selection 和 Ruler 菜单">


两者都能和 Pen 一起用。已经在用稳定版？下载 Alpha（**64bit**），解压，
然后在 Pen 的界面上点 **Change SAI2…**（更换 SAI）（见上面的回答）。

<img src="docs/images/sai-dark-colors.png" width="600" alt="SAI 的 Window 菜单：Window Color，其中有 Dark Colors 和 Light Colors">

</details>

<details>
<summary><b>“Winlator settings”里能改什么？</b></summary>

Pen 是基于 Winlator 制作的，Winlator 自己的一些设置还保留着。请先关闭 SAI
（**File > Exit**），然后：

1. 在 Pen 的界面上点 **More**（更多），然后点 **Winlator settings**（Winlator 设置）。
2. 点左上角的 **☰**，然后点 **Settings**。
3. 修改您需要的设置，然后点右下角蓝色的 **✓** 保存。

其中对 SAI 有用的：

| 设置 | 作用 |
|---|---|
| **Cursor Speed**、**Cursor Size**、**Color** | 鼠标光标的外观和移动方式 |
| **Move Cursor to Touchpoint** | 手指会把光标移到自己下方（Pen 中默认开启） |
| **Capture pointer on external mouse** | 用于连接到平板的鼠标。用 USB 连接 Wacom Intuos 或其他数位板时，以及 XP-Pen Magic Drawing Pad，请取消勾选，否则笔在 SAI 里没有反应 |
| **Enable Background Protection** | 切换应用时让 SAI 保持打开（新版本中默认开启） |
| **Enable wakelock when the device is locked** | 屏幕关闭时让 SAI 继续运行 |
| **Box64 Preset** | SAI 的 Windows 代码如何运行；除非有什么变慢或出错，否则保持原样 |

那里的其他所有东西（容器、快捷方式、Wine 和 Box64 版本、游戏手柄）都由 Pen
自动设置好：最好不要改。Pen 自己的设置（屏幕清晰度、防误触、
延时视频）在 Pen 的界面上，不在这里。

</details>

## 作品保存在哪里，驱动器是怎么回事

SAI 通过 Wine 在应用中运行，Wine 会把设备上的文件夹映射成驱动器盘符：

| SAI 中的驱动器 | 在您的设备上 | 用途 |
|---|---|---|
| **`F:\`** | **Documents/SAI Drawings** | **您的作品。** 安全，卸载应用后也会保留。 |
| **`E:\`** | 整个设备 | 任意文件夹，例如 `E:\Pictures`、`E:\DCIM` 或 `E:\Art` |
| **`G:\`** | 您的图库（`DCIM` 和 `Pictures`） | 用作参考图打开的照片和截图 |
| **`H:\`**、**`I:\`**、… | SD 卡和 U 盘 | SAI 启动时已插入的每一个设备。可以打开文件，但在大多数平板上 Android 不允许 SAI 在那里保存：请保存到 `F:\`，再把文件复制过去 |
| **`D:\`** | Download（下载） | 可以用，但清理“下载”文件夹时可能会删掉您的作品 |
| **`S:\`** | SAI 自己的文件夹（`sai2.exe`） | |
| **`C:\`** | 只在应用内部 | **不要保存在这里**：文件管理器看不到它，卸载应用时会被删除 |

> **Pen 是为 `F:\` 设计的。** 其他驱动器也能用，但如果某个文件夹里有很多图片
> （`G:\` 上的图库、`E:\` 上的整个设备），打开得非常慢、CPU 负载很高也不奇怪，在中端手机或平板上更是如此。
> 请把需要的文件复制到 Documents/SAI Drawings，再从 `F:\` 打开。

- `.png` 和 `.jpg` 图片以及您的延时视频会出现在**图库**（Gallery）中（相册 *SAI
  Drawings* 和 *Timelapses*）。`.sai2` 和 `.sai` 文件只在**我的文件**（My Files，或**文件** Files）中。
- **打开作品**：可以从 `F:\` 打开，也可以从 SAI 的 **Recent**（最近）列表打开，或者在 SAI
  Pen 界面的 **Drawings**（作品）下点按一个作品（其中的 **Open the folder**（打开文件夹）会在“文件”应用中打开 Documents/SAI Drawings）。

<details>
<summary><b>不小心保存到了 <code>C:\</code> 或桌面？</b></summary>

SAI 的保存窗口默认打开 `C:\users\xuser`，所以很容易保存到那里。Pen 会保护您的作品：

1. 当您关闭 SAI 时（或下次 SAI 启动之前），Pen 会把 `C:\users\xuser` 及其 Desktop、
   Documents 和 Pictures 中的作品（`.sai2`、`.sai`、`.psd`、`.png`、`.jpg` 等）**复制**到
   **Documents/SAI Drawings**。
2. **原文件仍留在 `C:\`**，所以 SAI 的 **Recent** 列表仍然可以打开它。
3. **不会覆盖任何文件：** 如果文件名已被占用，副本会命名为 `name (2).sai2`。如果复制失败，
   也不会删除任何文件。

</details>

<details>
<summary>更多：<code>C:\</code> 中的链接文件夹，以及截图</summary>

| 在 SAI 中 | 在您的设备上 |
|---|---|
| `C:\users\xuser\SAI Drawings` | Documents/SAI Drawings，与 `F:\` 相同 |
| `C:\users\xuser\Documents\SYSTEMAX Software Development\SAIv2\settings` | Documents/SYSTEMAX Software Development/SAIv2/settings：您的笔刷、纹理和预设 |

在 SAI 的 Save As（另存为）窗口中，从驱动器列表里选择 **`F:\`**：

<img src="docs/images/drive-f-inside-sai.jpg" width="600" alt="PaintTool SAI 的 Save As 窗口，驱动器列表中选中了 F 盘">

这就是您在 Android 文件管理器中 **Documents/SAI Drawings** 看到的同一个文件夹：

<img src="docs/images/drive-f-outside-sai.jpg" width="600" alt="Android 文件管理器显示位于 内部存储/Documents/SAI Drawings 的 SAI Drawings 文件夹">

</details>

## 手势和键盘

| 手势 | 作用 |
|---|---|
| S Pen 接触屏幕 | 带笔压绘画；侧键相当于右键 |
| 单指 | 把光标移到手指下；轻点可以按下 SAI 的按钮和菜单，在画布上不起作用（自 0.7.8 起；以前会留下圆点） |
| 双指轻点 | 右键 |
| 双指移动 | 向任意方向滚动画布 |
| 双指捏合 | 缩放 |
| 双指转动 | 旋转画布 |
| 三指轻点 | 打开键盘 |
| 三指按住不动片刻 | 显示或隐藏[屏幕按键](#屏幕按键ctrlctrlzctrlt)（0.4.28） |
| 四指轻点 | 菜单（键盘、关闭 SAI、设置） |
| 四指按住不动片刻 | 直接在 SAI 上方打开手势设置（0.4.32） |

**更改手势的作用**（自 0.4.32 起）：在 Pen 的开始界面点按 **Gestures**（手势），或在 SAI 上用四指按住不动。上面的轻点手势、笔的侧键（接触屏幕时或悬空时）以及
笔的橡皮擦端，都可以分别设为点击、键盘、屏幕按键、菜单，或某个按键（例如 Ctrl+Z）。
还有几个可以自由设置的手势：双指和三指双击、单指按住不动，以及从屏幕左边缘或右边缘向内滑动。
只有四指轻点保持不变。

**如果双指缩放、移动或旋转很慢或没有反应**（自 0.7.6 起）：在**手势**的“双指：缩放、移动、旋转”中，每一项都有其他方式和速度可选。
选择后立即生效，不用关闭 SAI。使用 SAI 抓手工具的方式是实验性的，请经常保存。如果某种方式有帮助，请
[告诉我](https://www.ametrien.dev/bug-report)是哪一种，以及您用的是哪款平板。
缩放卡顿时先试什么，见常见问题中的“两指缩放很不好用，或者完全不能用”。

**蓝牙键盘**可以使用 SAI 的所有快捷键（见[常见问题](#常见问题)）。

### 蓝牙 S Pen：隔空撤销和重做

**自 0.4.36 起。** 如果您的 S Pen 支持蓝牙（三星的 S Pen 设置中有 **Air actions**（隔空操作）：
Galaxy Note 9 至 20、S22 至 S24 Ultra、大多数 Tab S6 至 S10 平板；S25 和 S26 Ultra 以及
Lite 和 FE 平板不支持），那么笔**离开屏幕**时也可以使用它的按键：

| 按键（笔离开屏幕） | 作用 |
|---|---|
| 按一下 | 撤销（Ctrl+Z） |
| 按两下 | 重做（Ctrl+Y） |

三星对每个新应用默认关闭此功能，所以请开启一次：**Settings → Advanced features →
S Pen → Air actions**（设置 → 高级功能 → S Pen → 隔空操作），向下滚动到 **App actions**（应用操作），在 *Turned off*（已关闭）下点按 **Pen**，然后打开
它的开关。您也可以在同一处更改每种按法的作用。之后 Pen 就会出现在已开启的应用中。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-air-actions.png" width="100%" alt="三星隔空操作设置的三个步骤：App actions 中 Pen 位于 Turned off 之下；Pen 的开关打开，按一下为 Undo，按两下为 Redo；然后 Pen 出现在已开启的应用中"></a><br>
<sub>原尺寸：<a href="docs/images/air-actions-list-off.png">已关闭</a> · <a href="docs/images/air-actions-sai-pen-on.png">Pen 的开关</a> · <a href="docs/images/air-actions-list-on.png">已开启</a></sub></p>

请把笔拿得**离屏幕足够远**，直到光标不再跟随它。笔靠近屏幕时处于悬停状态，此时按键执行的是 **Gestures** 中设置的操作（默认是右键）。

## 屏幕按键：Ctrl、Ctrl+Z、Ctrl+T…

**自 0.4.28 起。** 为没有键盘时使用 SAI 而设计：一个小小的 **Ctrl** 按钮悬浮在 SAI 上方。可以把它拖到
任意位置，点按它即可打开您的按键：

| 按钮 | 点按一下 |
|---|---|
| **Ctrl**（保持） | 在您用笔操作时保持 Ctrl 按下（亮起），直到再次点按。也可以一直用手指按住它。用于透视尺的控制点 |
| **Ctrl+Z**、**Ctrl+Y** | 撤销、重做 |
| **Ctrl+T** | 变形（Transform） |
| **Ctrl+A**、**Ctrl+D** | 全选、取消选择 |
| **Ctrl+U** | 色相和饱和度（Hue and Saturation） |
| **Enter** | 完成变形 |
| **Tab** | 显示或隐藏 SAI 的所有面板（0.5.3） |
| **⌨** | 显示或隐藏 [Pen 的键盘](#pen-的键盘)（0.5.2） |
| **⤢ SAI** | 当 SAI 的窗口被最小化、缩小或被标题栏拖动后，让它重新占满整个屏幕（0.5.3，用 **+ ⤢ Bring SAI back**（找回 SAI）添加；也可作为手势的操作） |

- **移动**打开的按钮：拖动左侧的 **⋮**；用 **×** **关闭**它们。
- **⚙**（0.5.2）直接在 SAI 上方打开它们的设置：更改会立即生效，打开的按键也
  保持打开。
- **隐藏**它们：长按那个小按钮，或者用**三根手指在屏幕上按住不动**片刻。
  同样的三指手势可以让它们重新出现。自 0.5.2 起，三指按住和其他手势一样，
  可以在 **Gestures** 中更改。
- **自定义按键**：在 Pen 开始界面的 **Keys**（按键）中设置：最多 14 个按钮（0.5.3 之前为 12 个），每个可设为
  *Once*（一次：点按一下就按一次）或 *Held*（保持：点按一下保持按下，直到下次点按），可以是 Ctrl、
  Alt、Shift 加字母、数字、F1–F12、Enter、Space 等。颜色也可以改。
- **自己的按键组**（0.5.5），在 **On-screen keys > Separate groups of buttons**（屏幕按键 > 单独的按钮组）中：最多 8 个
  小组，每组最多 6 个按钮，每组单独悬浮在 SAI 上方，拖动它的 **⋮** 即可移动。可以是一个
  按钮（例如 **Tab**），一对按钮（例如 **Ctrl+Z, Ctrl+Y** 或 **Ctrl+C, Ctrl+V**），或者更多。它们
  随按键一起显示和隐藏。
- **单独的 ⌨ 按钮**（0.5.5）：点按一下即可显示或隐藏 Pen 的键盘，无需
  打开按键。宽度可以自己设置。
- **眼睛图标**（0.5.5）位于按键设置中每一行的末尾，用来显示或隐藏 SAI 上方的对应项：
  按键、单独的 ⌨、单独的红色 Exit SAI（退出 SAI）按钮，以及每个按键组。蓝色：显示。灰色
  并带删除线：隐藏，其按钮和位置都会保留。
- **调整顺序**：按住按钮的 **≡** 上下拖动（0.5.3），或者使用
  **↑ ↓**。Pen 界面和 SAI 上方的设置中都可以。

<a id="sai-pen-的键盘"></a>

### Pen 的键盘

**自 0.5.2 起。** Pen 自带的键盘，颜色和不透明度与您的屏幕按键相同。
与 Android 键盘不同，它悬浮在 SAI 上方，所以画面不会往上跳：拖动顶部的横条可以把它移到
任意位置，用 **×** 隐藏。

<img src="docs/images/issues/sai-pen-keyboard.png" width="600" alt="SAI 顶部打开了屏幕按键，键盘按钮亮起，下方是 Pen 的键盘：电脑布局，带 Esc、Tab、Shift、Ctrl、Alt、方向键和 Del">

- **打开键盘**：点按屏幕按键中的 **⌨**，或单独的 **⌨** 按钮
  （0.5.5，在 **On-screen keys**（屏幕按键）中），也可以在 **Gestures** 中把它设为任意手势的操作（*Show or hide
  Pen's keyboard*，显示或隐藏 Pen 的键盘）。
- **为 SAI 准备的电脑布局**：Esc、Tab、Ctrl、Alt、Shift、方向键和 Del。Ctrl、Alt 和 Shift：点按一次
  作用于下一个按键，点按两次保持按下，点按第三次关闭。
- **⌫、Del 和方向键**按住时会连续重复。

## 防误触

**始终开启，无需设置：** 手放在屏幕上永远不会打断笔画。笔在绘画时，
落在屏幕上的手掌或手指都会被忽略。

如果笔**没有**在绘画时，您的手掌会移动光标或产生点击，请在启动 SAI 之前，
在 Pen 界面的 **Palm**（防误触）中打开额外的检查。每项检查都可以单独使用：

- **Ignore touches Android marks as a palm.**（忽略 Android 标记为手掌的触摸。）使用设备自带的手掌检测。
- **Ignore fingers while the pen is near, and 0.5 s after.**（笔靠近时及之后 0.5 秒内忽略手指。）笔离开后手势仍然可用，
  但画完一笔后马上缩放会变得更难：我自己没有开这一项（见[常见问题](#常见问题)）。
- **Ignore large touches, like the side of a hand.**（忽略大面积触摸，例如手的侧面。）

<details>
<summary>截图</summary>

<img src="docs/images/palm-rejection.png" width="450" alt="Pen 界面：Palm rejection（防误触），每项检查单独生效，有三个开关：忽略 Android 标记为手掌的触摸、笔靠近时及之后 0.5 秒内忽略手指、忽略大面积触摸（例如手的侧面）。这里三项都已打开。">

</details>

## 延时视频

> [!WARNING]
> **实验性功能：请暂时不要依赖它。** 在 0.5.0 及更早版本中，如果 SAI 里还打开了另一个文档，
> 例如作品旁边的参考图，延时视频可能会出错：它录下的是另一个文档，
> 您的作品几乎什么都没保存。0.5.1 会录制您正在画的
> 文档，但延时视频功能仍然很新：对于重要的作品，请同时开着
> Android 的屏幕录制作为备份。

Pen 界面 **Timelapse**（延时视频）下的 **Record a timelapse**（录制延时视频）默认开启。每画完一笔、笔停下来时，
应用会保存一帧您正在绘画的画布视图，和屏幕上看到的完全一样。
之后，**Make a timelapse video**（生成延时视频）会把这些帧合成一个 MP4，保存在
**Documents/SAI Drawings/Timelapses**，也会出现在**图库**的 *Timelapses* 相册中。

自 0.4.31 起，**每个作品对应一个视频**：当您再次打开一个作品时，即使中间
关闭过 SAI，新的绘画过程也会加到同一个视频里。如果 Pen 不确定某次绘画是否
是在继续某个作品，它会询问您。Pen 界面 **All drawings**（所有作品）中的 **All timelapses**（所有延时视频）
为每个作品显示一张卡片：点按即可播放视频。和 All drawings 中一样，长按一张卡片
可以选中它，点按其他卡片可以加选，**Delete**（删除）会在询问一次后删除这些延时视频
（作品本身保留）。
0.4.31 之前生成的视频仍保留在文件夹中。

<details>
<summary>更多：整张画布的平面视频、速度，以及工作原理</summary>

- **整张画布的平面视频：** 打开 **View > New Floating View**（视图 > 新建浮动视图），让画布适应窗口
  （**Ctrl+0**），然后在其中绘画：延时视频会录制这个视图。每个视图生成一个视频。
- **速度：** 帧是在笔画之间截取的。在 Galaxy Tab S6 Lite 上，开启录制时的绘画速度
  与关闭时差不多。
- 这个想法来自 cromachina 的 art-timelapse，
  一个用于 Windows 和 Linux 上 SAI 的延时视频工具（见[许可证](#许可证)）。

</details>

## 您的笔刷、纹理和预设

SAI 把笔刷、纹理、工具和预设保存在设备上的
**Documents/SYSTEMAX Software Development/SAIv2/settings**，与
Windows 上的位置相同。卸载 Pen 后它们也会保留。Pen 界面的 **Brushes**（笔刷）会显示 SAI 中已有的内容，
并提供 **Add textures and brush shapes**（添加纹理和笔刷形状）、**Bring my settings from a PC**（从电脑导入我的设置）和 **Open the folder**（打开文件夹）。

### 添加笔刷包：分步说明

1. **把笔刷包的 `.zip` 放到设备上：** 直接在设备上下载，或者从电脑发送过来（USB
   数据线、Google Drive、Quick Share、电子邮件、聊天软件）。
2. **打开 Pen**（先关闭 SAI），点按 **Brushes**。
3. **点按 Add textures and brush shapes**，然后选择这个 `.zip`（单独的 `.bmp` 图片也可以）。
4. **检查 Pen 找到的内容，然后点按 Add**（添加）。它会把图片分类放进 SAI 的文件夹。SAI
   已有的图片保持不变，并且只会导入 `.bmp` 和 `.ini` 文件，绝不会导入程序。
5. **启动 SAI2**，然后选择它们：

   | 您添加的内容 | 在 SAI 中的位置 |
   |---|---|
   | 笔刷纹理（Brush textures） | 选择一个笔刷，然后在其设置中的 **[ No Texture ]** 列表里选择 |
   | 笔刷形状（Brush shapes） | 选择一个笔刷，然后在其设置中的 **[ Simple Circle ]** 列表里选择 |
   | 纸张纹理（Paper textures） | Layer Effect（图层效果）中的 **Paper** |
   | 散布形状（Scatter shapes） | **Scatter** 工具 |

<details>
<summary>各步骤截图</summary>

<img src="docs/images/sai-pen-brushes.png" width="450" alt="Pen 界面：授权号码被斑点遮住；SAI 中已有：344 个笔刷纹理、475 个纸张纹理、539 个笔刷形状、410 个散布形状、72 个工具；文件夹的位置；添加笔刷或纹理；打开文件夹">

<img src="docs/images/brushes-add-dialog.png" width="300" alt="添加到 SAI：1 个笔刷纹理、1 个纸张纹理。SAI 中已有的同名图片保持不变。取消、添加">

如果图片不在与 SAI 同名的文件夹中（`brushtex`、`papertex`、`scatter`、`blotmap`、
`bristle`、`brshape`），会先询问您：它们是笔刷纹理、纸张纹理、笔刷形状
还是散布形状？笔刷包的说明里通常会写明。

<img src="docs/images/brushes-added.png" width="300" alt="已添加到 SAI：1 个笔刷纹理、1 个纸张纹理。启动 SAI 即可使用。OK">

</details>

### 选择 SAI 列表中显示哪些

**自 0.4.37 起。** 收藏太多时，SAI 的纹理和形状列表会长达几千项。只保留
您用得到的：

1. 在 Pen 界面的 **Brushes** 下，点按 **Brush textures**（笔刷纹理）、**Paper textures**（纸张纹理）、
   **Brush shapes**（笔刷形状）或 **Scatter shapes**（散布形状）。浏览器会打开该类别。
2. 点按 **Select**（选择，或长按一张图片），然后点按要收起的图片。**All**（全部）会选中当前显示的所有图片，
   所以可以先搜索，比如选中所有粉笔类；**None**（无）会清除选择。
3. 点按 **Hide from SAI2**（在 SAI 中隐藏）。重新启动 SAI，它们就不会再出现在列表中。

**In SAI2**（SAI 中）旁边的 **Hidden**（已隐藏）列出隐藏的图片：选中它们并点按 **Show in SAI2**（在 SAI 中显示）即可
恢复。每张图片自己的页面上也有同样的按钮。如果您的某个工具用到了要隐藏的纹理或形状，
Pen 会先告诉您是哪些工具。

不会删除任何东西：隐藏的图片连同它们的 `.ini` 会移动到
**Documents/SYSTEMAX Software Development/SAIv2/hidden-from-sai**，位于 `settings` 旁边，SAI
不会去那里查找。再次添加同一个笔刷包也不会让它们回来。有些笔刷包会把同样的图片
放进好几个类别（笔刷纹理、纸张和笔刷形状）：请在每个不需要它们的类别中分别隐藏。

### 从电脑导入您的工具和预设

1. 在电脑上的文件资源管理器中打开 **Documents > SYSTEMAX Software Development > SAIv2**，
   右键点击 `settings`，选择 **Send to > Compressed (zipped) folder**（发送到 > 压缩(zipped)文件夹）。
2. 把 `settings.zip` 发送到设备上。
3. 在 Pen 界面点按 **Brushes**，然后点按 **Bring my settings from a PC**：**Look for it**（帮我找）会找到
   `settings.zip`，您也可以自己选择。它会替换 SAI 现有的设置。
   设备上原来的设置会保留在旁边，名称为 `settings-before-` 加日期。
4. 启动 SAI。即使电脑上的窗口大小也一起导入了，它仍会全屏打开。
5. 在 SAI 中打开 **Other > Options > Pen Tablet**，检查是否仍然选中 **Use WinTab API**：电脑上的设置可能改变了它。
   如果变了，请改回来，点 **OK** 并重启 SAI。

<details>
<summary>更多：手动操作，以及测试情况</summary>

**手动操作。** Pen 界面的 **Open the folder** 会在“文件”应用中打开该文件夹。笔刷包的 `.bmp`
和 `.ini` 文件放进 `settings` 中同名的文件夹（`blotmap`、`bristle` 和
`brshape` 在 `brushfom` 里），电脑上的 `settings` 文件夹则整个替换掉原有的那个。
请整体替换，不要把两套混在一起：SAI 会给工具编号，两套混用可能会打乱
工具面板。新文件在 SAI 重新启动后才会出现。

**测试情况：** 在 Galaxy Tab S6 Lite 上，用另一台电脑的 settings 文件夹测试过（工具、笔刷
参数和窗口都一起导入了），也测试了 r/PaintToolSAI 上的
[Brush Collection](https://www.reddit.com/r/PaintToolSAI/comments/1qb1dix/brush_collection_updated/)：
全部 2,195 个纹理和笔刷形状（611 MB）都出现在 SAI 中，SAI 大约 8 秒就能启动完成，
和没有它们时一样。合集中的 `SaiBristleCorrector.exe` 是 Windows
程序，不需要。

![Galaxy Tab S6 Lite 上的 SAI：一笔带纹理的笔画和一笔带笔刷形状的笔画，都来自 Brush Collection](docs/images/sai-brushes.jpg)

0.4.21 首次启动时，会把应用内部 SAI 已有的设置移动到该文件夹。如果您
事先已经在那里放了一个 `settings` 文件夹，则会使用您的那个，应用内部的那份会作为备份
保留在应用内部。

</details>

## 您的 SAI 授权

没有授权证书，SAI Ver.2 无法保存或打开文件。授权证书是针对
某一个 System ID 生成的，而设备上的 SAI 有自己的 System ID，所以电脑上的 `.slc` 在这里不能用。
只需用您已有的授权，为设备的 System ID 生成一个新证书即可：

1. 在设备上启动 SAI，打开 **Other > System ID**（其他 > System ID）。记下显示的 System ID。

   <img src="docs/images/sai-system-id.png" width="380" alt="SAI 的 Other 菜单已打开，System ID 高亮显示">

   <img src="docs/images/sai-system-id-dialog.png" width="380" alt="SAI 的 System ID 窗口：需要在授权证书下载表单的 System ID 栏中填写的 ID，每台电脑都不同。ID 本身在这里被隐藏。">

2. 找到购买 SAI 时 SYSTEMAX 发给您的邮件：里面有您的**授权号码**和
   **密码**。
3. 在 <https://www.systemax.jp/en/license.html> 输入授权号码、密码和
   设备的 System ID，然后下载证书（`sai-....slc`）。
4. 把它放进设备上的 **Downloads**（下载）文件夹，在 Pen 界面点按 **Licence**（授权）和 **Add a SAI2 licence**（添加 SAI 授权），然后点按
   **Look for it**（帮我找），或者用 **Choose the file**（选择文件）从任意位置选择。

<details>
<summary>更多：新的 System ID、隐藏的号码、更新</summary>

- 一旦您确认使用过一次找到的授权，之后放进“下载”文件夹的更新的 `sai*.slc`（比如
  对应新的 System ID）会在下次启动时自动导入。
- 在 Pen 界面上，授权号码被遮挡隐藏，所以界面截图
  不会露出它。点按它即可查看号码。
- 更新 Pen 会保留已安装的证书。卸载应用会把它和
  Wine 一起删除；“下载”文件夹中的副本仍然保留，**Look for it** 可以再次找到它。

</details>

## 支持哪些设备和笔

**选择您的设备，一分钟得到答案：** [我的设备能用吗？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=zh)

- **Android 8 或更高版本**，**64 位 ARM 处理器**（近几年几乎所有平板和手机
  都是）。SAI 通过 Wine 和 Box64 运行，所以设备越快，画起来越流畅。
- **为三星 S Pen 而做：** Galaxy Tab S、Tab S FE 和 Tab S Lite 平板，Galaxy S Ultra
  手机（S22 Ultra 及更新机型）以及 Galaxy Note 手机（Note 8 及更新机型）。
- **其他笔理论上应该也能用**，只要它们把笔压传给 Android：应用只使用
  Android 自己的笔事件。不过可能会遇到一些问题：我只有三星设备，所以只在其他设备上出现的问题
  我很难修复。
- **目前不在项目范围内：Intel 或 AMD（x86）处理器上的 Android**，例如装了 Googlebook OS 或 Android-x86 的
  Surface 等电脑。Pen 里的 Box64 是为 ARM 处理器构建的，所以 SAI 无法启动（一位用户的 Surface Pro 7）。
  目前不支持 x86：以后也许会支持，也许不会。现在 Pen 是为带 S Pen 的三星设备开发的，因为我只能在这些设备上测试。
  这很少会影响到大家：几乎所有 Android 手机和平板都是 ARM，内置 Android 的数位屏（Wacom MovinkPad、
  Huion Kamvas Pad、XP-Pen Magic Note Pad）也是。x86 主要在 Windows 电脑和笔记本、Surface
  以及部分 Chromebook 上。
- **不能用：被动式触控笔**（橡胶头、网布头或透明圆盘头，或者从未与设备配对的“主动式”
  触控笔）。Android 会把它们当作手指，没有笔压。
- **不在项目范围内，但通过 USB 连接的 Wacom Intuos 改一个设置后也许可以使用。** 不改的话，笔在 SAI 中
  没有任何反应。先关闭 SAI（**File > Exit**），然后在 Pen 界面点按 **More**（更多）> **Winlator
  settings**（Winlator 设置），点按 **☰** > **Settings**，取消勾选 **Capture pointer on external mouse**（捕获外接鼠标指针），然后点按蓝色的
  **✓** 保存。彻底关闭 Pen（从最近使用的应用中划掉），再重新打开。
  之后笔就能带笔压绘画了（在 Galaxy S26 Ultra 上测试过，另有用户在 Infinix Note 40 上测试过）。
  **数位板可能不会与屏幕 1:1 对应：** 在 Infinix 上整个数位板对应整个屏幕，但
  在 Galaxy S26 Ultra 上只有一部分（一个角，大约五分之一）对应屏幕。这是手机上 Android 的行为，
  在 SAI 之外也一样，这个设置改变不了它。数位板的形状也和手机屏幕不同，
  所以画出来的圆可能会被稍微拉伸。

<details>
<summary>更多：没有悬停功能的笔，可以尝试的其他笔</summary>

**未测试，但理论上应该能用：** 其他平板的主动式笔（Lenovo Tab Pen 和
Precision Pen、OnePlus Stylo、荣耀和华为的笔），以及在支持 USI 2.0 的平板上使用的 USI 2.0 笔。

**没有悬停功能的笔。** 有些笔（例如 Ugee UT2 的笔）在接触屏幕之前不会向 Android 发送任何信息。
在 0.4.19 及之前，这会让 SAI 把一笔的第一次接触当作鼠标点击，留下一个
笔刷最大尺寸的点。0.4.20 修复了这个问题（已在 Ugee UT2 上确认）。使用这类笔时，
光标只在笔接触屏幕时显示，侧键可能被厂商占用为自己的快捷功能
（这时就没有右键），橡皮擦端画出来的效果和笔尖一样。

</details>

### 一分钟检查一支笔，无需 SAI

这个方法适用于任何 Android 设备，即使是店里的样机：

1. 打开 **Developer options**（开发者选项）：在“设置”中打开 **About phone**（关于手机，或关于平板；三星设备
   再打开 **Software information**（软件信息）），然后连续点按 **Build number**（版本号）七次。
2. 在 **Settings > Developer options**（设置 > 开发者选项）中打开 **Pointer location**（指针位置）。
3. 用笔画画，观察顶部栏中的 **`Prs`** 数值。如果它随着您按压的力度变化，
   说明这支笔有笔压，Pen 可以把它传给 SAI。
4. 把笔悬在屏幕上方一点点。如果有十字准线跟着它移动，说明这支笔支持**悬停**，SAI
   会在笔接触屏幕之前显示笔刷圆圈。

用完后请关闭 Pointer location。如果您试用的设备不在下面的表格中，
请在 [Reddit](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
上告诉我结果如何。

## 已测试的设备

我在自己的两台设备上开发和测试 Pen，都配有三星原装 S Pen：**Galaxy Tab S6 Lite (2022)** 和 **Galaxy S26 Ultra**（手机）。只在其他设备上出现的问题我很难复现，所以目前带 S Pen 的三星平板和手机测试得最多，已知的问题也最少。下面其余的结果来自在自己设备上试用过的用户。

- **Huawei:** MatePad 11.5 PaperMatte, MatePad 11.5 S, MatePad 12 X (2025)（笔画起点留下小点）
- **Huion:** Kamvas Pad 12, Kamvas Slate 11（慢速线条会抖动，原因是平板自带的笔，不是 SAI）
- **Lenovo:** Legion Tab Gen 3, Yoga Tab (TB710FU), Yoga Tab Plus Gen 2
- **NEC:** LAVIE Tab EX（还没有关于笔的反馈）
- **Samsung:** Galaxy Tab S6 Lite (2022), Galaxy Tab S6 Lite (2020), Galaxy S26 Ultra, Galaxy S24 Ultra, Galaxy Tab S9 FE, Galaxy Tab S9 FE+, Galaxy Tab S9 Ultra, Galaxy Tab S8, Galaxy Tab S8 Ultra, Galaxy S25 Ultra (?), Galaxy Tab S10 Lite, Galaxy Tab S10 FE+, Galaxy Tab S10+, Galaxy Tab S11, Galaxy Tab S11 Ultra, Galaxy Note 10+
- **Ugee:** UT2, Triopad UT3
- **Wacom:** MovinkPad 14, MovinkPad 11
- **Xiaomi:** Pad 7 Pro, Pad 6, Redmi Pad 2
- **XP-Pen:** Magic Note Pad, Magic Drawing Pad（2024 年版，0.7.2 起可用）

在这 33 个型号中（下表按厂商排序），SAI 能在 31 个上带笔压绘画，其中 XP-Pen Magic Drawing Pad 从 0.7.2 起可用（更早的版本需要改一项设置）。NEC LAVIE Tab EX 和 Galaxy Tab S11 Ultra 的反馈说 SAI 能运行，但还没有提到笔压。

**键盘：** Itbit（部分按键不灵：空格键没反应，Ctrl+Z / Ctrl+Y 有时要按几次才生效），搭配 Galaxy Tab S10 FE+。

| 设备和笔 | Android | SAI 版本 | 结果 | 反馈 |
|---|---|---|---|---|
| Huawei MatePad 11.5 PaperMatte |  |  | 一切正常 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxnbcop9ngk/) |
| Huawei MatePad 11.5 S, Magic Pen Pro（据用户报告） |  |  | 运行完美。用户希望加一个开关，让手指不画线 | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19t5ko27l3dpd/) |
| Huawei MatePad 12 X (2025), LRT-W09 |  |  | 能带笔压绘画，但每一笔的起点都会留下一个灰点（反馈里有照片）；尚未解决 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1ygmauw/sai_for_android_help/) |
| Huion Kamvas Pad 12, Huion 笔 |  |  | 目前运行稳定，笔压完美。这是一款还没有任何反馈的新平板，用户抱着试试看的心态装上，结果直接就能用。之后：600dpi 的原稿文件也能很快打开，勾线看起来也没问题。左手拿着 8BitDo 手柄，按住按键就能在笔悬空时用吸管取色，画起来几乎和电脑上一样 | [1](https://x.com/rin5sao2/status/2126494673028124926), [2](https://x.com/rin5sao2/status/2131409532459122898) |
| Huion Kamvas Slate 11 |  |  | 能用，有一些输入延迟。Pen 自己找到了下载好的 SAI，用户自己的笔刷也顺利添加。慢速线条抖动很明显：用户说这是平板本身和它的笔的问题，不是 SAI | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4pkpibg3cz/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tfkrglkouf6/) |
| Lenovo Legion Tab Gen 3, Lenovo Precision Pen 2（主动笔） |  |  | 能用，目前没有问题。同一个授权在两台 Lenovo 平板上都能用；电脑上的纹理文件很容易添加 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| Lenovo Yoga Tab (TB710FU) |  |  | 能用。A4 画布上滚动等操作响应较慢，防手掌误触也还不够好。用户觉得为 Android 优化的 Clip Studio Paint 更强 | [1](https://x.com/tikasitu/status/2129894175982440488), [2](https://x.com/tikasitu/status/2130238731311599838) |
| Lenovo Yoga Tab Plus Gen 2, Lenovo Precision Pen 3（主动笔） |  |  | 能用，目前没有问题（与 Legion Tab Gen 3 是同一位用户） | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| NEC LAVIE Tab EX |  |  | SAI 2 能运行，许可证也激活成功了。反馈里还没有提到笔和压感 | [1](https://x.com/kagamin/status/2130462039604900183) |
| Samsung Galaxy Tab S6 Lite (2022), SM-P613, S Pen | 14 | Alpha.2026.10.19 | 笔、笔压、手势、带授权保存、延时视频：都正常。能用，但感觉有点慢（Snapdragon 720G，4 GB） | 作者本人 |
| Samsung Galaxy Tab S6 Lite (2020), SM-P610 / SM-P615, S Pen |  |  | 能用，但很慢，而且 SAI 一开始没有全屏打开。处理器比 2022 款更老、更慢（Exynos 9611，而不是 Snapdragon 720G）。同一份反馈里说，2022 款上 SAI 一打开就是全屏，画起来也很舒服 | 用户反馈 |
| Samsung Galaxy S26 Ultra, S Pen |  | Alpha.2026.10.19 | 未添加授权：自动找到 SAI，能启动，笔能带笔压绘画。清晰度 1080、缩放 200% 时效果很好 | 作者本人 |
| Samsung Galaxy S26 Ultra, Wacom Intuos (USB) |  | Alpha.2026.10.19 | 在 Winlator 设置中取消勾选 *Capture pointer on external mouse*（捕获外接鼠标指针）后，可以带笔压绘画（在此之前笔没有任何反应）。只有数位板的一个角，大约五分之一的面积，对应整个屏幕：这是 Android 在整部手机上的行为，不只是在 SAI 中 | 作者本人 |
| Samsung Galaxy S24 Ultra, S Pen |  |  | 一切都非常流畅快速，SAI 加载很快，感觉就像在 Windows 上用 SAI。S Pen 的隔空操作也能用，很好玩 | 作者本人 |
| Samsung Galaxy Tab S9 FE, S Pen 和 Wacom One 笔 |  |  | SAI 2 用两支笔都能带笔压绘画。用户说，有了触控手势，它比在 Surface 上用 SAI 还要方便 | [1](https://x.com/cynthia_koko/status/2125744279566061570) |
| Samsung Galaxy Tab S9 FE+, S Pen |  | Preview.2026.07.02b | 能用。清晰度 1600、SAI 缩放 150% 时效果很好。速度日志 20 到 24 ms。异形笔刷在快速笔画时有延迟，圆形笔刷没有（SAI 自身绘制这类笔刷更吃力，已复现）。从 0.4.24 起蓝牙键盘可用，带 Shift 的快捷键也可以。第二位用户：切换应用后 SAI 会重启，直到在 Winlator 设置中勾选 *Enable Background Protection*（启用后台保护），之后布局和笔刷都保留了；6000 × 6000 的画布和矢量工具都运行流畅。从 0.4.35 起（SAI 只看到快速核心），以前有延迟的笔刷好用了很多（其中一位用户的反馈） | 用户 1：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swod9vn4ohx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxiltaa3t38/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxrc9i8tzb5/)；用户 2：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19szjrilnas5d/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t06t824gqv9/) |
| Samsung Galaxy Tab S9 Ultra |  |  | 能用。第二位用户：运行得很好；用触控旋转和平移画布有点不顺手。用户问有没有人让 TourBox Elite Plus 用起来 | 用户 1：[1](https://x.com/sansanohisama8/status/2129914786117042565)；用户 2：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tq3ytfobvgg/) |
| Samsung Galaxy Tab S8, S Pen (Snapdragon 8 Gen 1) |  | 64bit Alpha | 能用，有非常轻微的延迟。32bit 的 SAI 在添加授权后崩溃了 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t14tbgwe9kx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t1papotytqb/) |
| Samsung Galaxy Tab S8 Ultra |  | Preview.2026.07.02b | 能用 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t33xaqqyj9e/) |
| Samsung Galaxy S25 Ultra (?)（一部手机；很可能是 Ultra，即带 S Pen 的那款） |  | 2024 版，之后是最新版 | 能用。用 SAI 自己的 *save tool settings*（保存工具设置）按钮保存后，笔刷设置会保留。作品在 Documents/SAI Drawings 中找到。蓝牙键盘可用，快捷键也可以；透视工具需要 Ctrl，所以需要键盘。APK 无法直接在手机上安装，是通过电脑安装的 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sx40z5pvegy/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxoy0rei2o2/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxxynt6o4qr/) |
| Samsung Galaxy Tab S10 Lite |  |  | 一开始很卡，改了几项设置（主要是设为高优先级）之后，运行得几乎完美 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u494mwx5e6d/) |
| Samsung Galaxy Tab S10 FE+ |  |  | 运行很好。用 Itbit 键盘时空格键完全没反应，Ctrl+Z / Ctrl+Y 有时要按几次，或者把笔从屏幕上方移开才生效 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u3p2z9eh5hh/) |
| Samsung Galaxy Tab S10+ |  | Alpha.2026.12.06 | 能用：用户在 SAI 2 里重画了自己 2011 年最早的数字绘画作品之一，线稿和上色分了很多图层（反馈里有截图）。第二位用户（Tab S10+ 5G，Wacom One 笔）：用 3 到 4 小时完成了一幅带纹理背景的画，没有遇到问题；笔刷和设置从电脑导入 | 用户 1：[1](https://x.com/Kogameh/status/2130440476646080646), [2](https://x.com/Kogameh/status/2130723014442623126); 用户 2：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uzfiuodx2it/) |
| Samsung Galaxy Tab S11, S Pen |  |  | 非常好用，感觉就像在电脑上用 SAI（用了最初 15 分钟之后）。 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tao3vw01ssg/) |
| Samsung Galaxy Tab S11 Ultra |  |  | 能用。在 0.7.8 中，用双指旋转画布时常常变成缩放或移动；0.7.9 中好了很多（该用户试用的是它的第一个测试版）。该用户的手势设置：缩放和旋转 100%，移动 130% | [1](https://x.com/noempess/status/2138525704598044752), [2](https://x.com/noempess/status/2138768228696600650) |
| Samsung Galaxy Note 10+, S Pen |  |  | 运行很好，支持笔压 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uo1vshs0npg/) |
| Ugee UT2 |  | Alpha.2026.10.19 | 笔能带笔压绘画；这支笔没有悬停功能。0.4.20 之前，大多数笔画开头会有一个笔刷最大尺寸的圆点；0.4.20 已修复，用户在 Ugee 上确认 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sw7m7yipvy9/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swb9t3uq5fm/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sz9ycgcwwed/) |
| Ugee Triopad UT3 |  |  | 能用 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t38feshcxz5/) |
| Wacom MovinkPad 14 |  |  | 非常好用。从 0.4.27 起 Tab 和 Shift+Tab 可用 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxp79n24g04/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxqydwuxeyt/) |
| Wacom MovinkPad 11 |  | Preview.2026.07.02b | 能用：一幅上了色的画，分了很多图层（反馈里有照片） | [1](https://x.com/arylrosiesstuff/status/2136894564258427076) |
| Xiaomi Pad 7 Pro, Xiaomi Focus Pen |  | Alpha.2026.10.19 | 笔能带笔压绘画（2024.11.23 和 2019.08.12：没有笔压）。0.4.19 之前手掌有时会画出多余的线；0.4.19 加入了防误触开关。有一点延迟 | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw3614hityb/), [2](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Pad 6 (6 GB, 128 GB), Xiaomi Smart Pen 第 2 代 | 14 | Alpha.2026.10.19 | 笔能带笔压绘画，运行相当不错（测试得比 Pad 7 Pro 少） | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Redmi Pad 2, Redmi 笔 |  | Preview.2026.07.02b | 非常好用：在 SAI 2 里画的第一幅画，线稿和上色分了很多图层（反馈里有截图） | [@MelyArts55](https://x.com/MelyArts55/status/2130503762615599327) |
| XP-Pen Magic Drawing Pad (2024) |  |  | 一位之前笔没有反应的用户反馈，0.7.2 已经可以正常使用：从 0.7.2 起，Pen 会发现这种笔并提供修复。另一位用户说运行得非常好。更早的版本中，在 Winlator 设置中取消勾选 *Capture pointer on external mouse*（捕获外接鼠标指针）后，可以带笔压绘画（步骤见 FAQ）：Android 把这款平板的笔当作通过 USB 连接的数位板。不这样做时，三位用户的笔在 SAI 里都没有反应（一位用 XP-Pen X3 数位屏的笔也一样，一位在 YouTube 上反馈）。[issue #17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17) | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tt1d9utwl4y/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u8uaiw9htdv/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uj9chwexurl/), [@azumaxpixiv](https://x.com/azumaxpixiv/status/2130350531214553519) ([0.7.2](https://x.com/azumaxpixiv/status/2135549744336548343)), [YouTube](https://www.youtube.com/watch?v=88dX_TE7W-A&lc=Ugz2Kkrz0l9y3UohiXF4AaABAg) |
| XP-Pen Magic Note Pad |  |  | 运行良好 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4vb6r1sohs/) |
| 一台设为日语的设备（型号尚未报告），笔 |  | Alpha.2026.11.20 | 日语版 SAI 配合 0.4.33：菜单、面板和文字都显示正确。当 SAI 的 *Pen Tablet Control API* 设为 *Use WinTab API with Ver.1 Compatible Method* 时，笔点一下会被算成好几次点击；改成 *Use WinTab API* 后解决 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4mhaoc2cjo/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4nrfajyb5u/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/) |

### 暂时还不能用

| 设备和笔 | Android | SAI 版本 | 结果 | 反馈 |
|---|---|---|---|---|
| Infinix Note 40, Wacom Intuos (USB) |  |  | 在 Winlator 设置中取消勾选 *Capture pointer on external mouse*（捕获外接鼠标指针）后能用（在此之前笔在 SAI 中没有任何反应）。整个数位板 1:1 对应 SAI。数位板的形状与手机屏幕不一致，在 ibisPaint 中也是如此 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmb3yujlo1t/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmzgr3cehhc/) |
| Microsoft Surface Pro 7（Intel，x86_64），Googlebook OS |  |  | SAI 无法启动：Pen 的 Box64 是为 ARM 处理器构建的，不是 x86_64。在 Krita 中压感可以用，所以笔本身没问题 | [1](https://x.com/osakanataro2) |
| Samsung Galaxy Tab S11 (SM-X730)，S Pen，升级到 One UI 9 之后 | 17 | Alpha.2026.12.06 | 在 One UI 8.5 上能带笔压绘画。升级到 One UI 9 之后，笔悬停时 SAI 的光标会跟着动，但碰到屏幕却没有任何反应（画不出线，也点不了按钮）。另一台 One UI 9.0 的 Tab S11 能用。尚未解决：[issue #14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14) | [1](https://x.com/sarahchibiP/status/2130670440104210894) |

### SAI 版本

SAI 的标题栏会显示您用的是哪个版本，例如 *PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19*。
请使用 **64bit** 的 SAI。

| SAI Ver.2 (64bit) 版本 | 结果 | 测试设备 |
|---|---|---|
| Alpha.2026.12.28 | 能用（Pen 0.7.6） | Galaxy Tab S6 Lite |
| Alpha.2026.12.16 | 能用（Pen 0.7.1） | Galaxy S24 Ultra |
| Alpha.2026.12.06 | 能用 | Galaxy Tab S10+（用户测试） |
| Alpha.2026.12.01 | 能用，笔能带笔压绘画（[截图](docs/images/sai-alpha-2026-12-01.jpg)，[绘画过程，6 秒](docs/images/sai-alpha-2026-12-01-drawing.webp)） | Galaxy Tab S6 Lite（Pen 0.6.4） |
| Alpha.2026.11.20 | 能用，日语版也可以（Pen 0.4.33） | 一台设为日语的设备（用户测试） |
| Alpha.2026.10.19 | 能用，笔能带笔压绘画 | Galaxy Tab S6 Lite, Galaxy S26 Ultra, Xiaomi Pad 7 Pro, Xiaomi Pad 6, Ugee UT2 |
| Preview.2026.07.02b | 能用 | Galaxy Tab S9 FE+、Redmi Pad 2、MovinkPad 11（用户测试） |
| 2024.11.23 | 能启动，但绘画时没有笔压 | |
| 2019.08.12 | 能启动，但绘画时没有笔压 | |

## 报告问题

GitHub issues 目前已关闭。请改到
**[错误报告页面](https://ametrien.dev/bug-report)**（英文）
报告问题，并先查看 [常见问题](#常见问题)。**如果答案已经在这份 README 里，我不会
回复，** 所以提问前请先搜索一下（用浏览器的 *在页面中查找* 功能）。

**请尽可能提供详细信息。** 我只能修复我能复现的问题，一句简短的
“不能用”通常是不够的：

**从 0.5.2 起：** Pen 界面上 **More**（更多）里的 **Report a problem**（报告问题）会把所有
有用的信息汇总成一段文字：设备、Android 版本、处理器核心、SAI 的版本、Pen 和
Winlator 的设置（包括 Box64）、可用内存和存储空间、电量和温度，以及 SAI 在您的设备上
绘画有多快（从 0.5.4 起，还包括每次使用中几次记录的 SAI 处理器占用）。点 **Copy**（复制），然后粘贴到 Logs 栏中。里面不含授权、System
ID 或文件名，也不会发送任何东西：只是复制而已。然后再补充：

- **SAI 的版本**（看 SAI 的标题栏），如果那段文字里显示未知；
- **您的笔或键盘**，如果问题与它们有关；
- **您一步一步做了什么**、您期望发生什么，以及实际发生了什么；
- 发生的**频率**（总是、有时、只有一次）以及**从什么时候开始**（某次更新之后、从
  第一次启动起……）；
- 如果可以，附上**截图或录屏**。

最好的支持就是使用 Pen，并告诉我哪里出了问题。感谢您的
耐心和理解！

## 它基于什么

Pen 是 **[Winlator](https://github.com/brunodev85/winlator-app)** 11.2 的修改版
（commit `ecd5ab2`，见 `UPSTREAM`）。Winlator 是 brunodev85 开发的 Android 应用，用
Wine 和 Box64 模拟器运行 Windows 程序。SAI 的笔压来自我们自己放在 SAI 里的 `wintab32.dll`，
与 [Mac 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix) 中的相同。

Pen 是由一位全职软件工程师在 AI 辅助下（Copilot、Claude）开发的。这位工程师负责设计，
审查了代码，并在真实的平板上测试了每一个版本。

<details>
<summary><b>APK 里有什么</b></summary>

| 部分 | 在这里的作用 | 许可证 |
|---|---|---|
| [Winlator](https://github.com/brunodev85/winlator-app) 11.2 | 包裹一切的 Android 应用：X server、屏幕、触控输入 | LGPL-2.1 |
| [Wine](https://www.winehq.org) 10.10 | 运行 SAI 这个 Windows 程序 | LGPL-2.1 或更高版本 |
| [Box64](https://github.com/ptitSeb/box64) 0.4.4 | 在设备的 ARM 处理器上运行 x86-64 代码 | MIT |
| [Mesa](https://www.mesa3d.org), [DXVK](https://github.com/doitsujin/dxvk), [VKD3D-Proton](https://github.com/HansKristian-Work/vkd3d-proton) | Winlator 自带的图形驱动 | MIT, zlib, LGPL-2.1 |
| 我们的 `wintab32.dll`，来自本项目的 Mac 版 [SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix) | 在 SAI 内部：为它提供笔压 | GPL-3.0 加我们的附加条款 |
| 我们的 `winhandler.exe`（`winhandler/`） | 在 Wine 内部：启动 SAI 并回应应用（窗口、剪贴板、处理器核心） | GPL-3.0 加我们的附加条款 |
| 我们的 `saistart.dll`（`saistart/`） | 在 SAI 内部：让 SAI 启动更快 | GPL-3.0 加我们的附加条款 |
| Pen 自己的代码（`src/`、`patches/`） | 笔、手势、启动界面、延时视频 | GPL-3.0 加我们的附加条款 |

[THIRD_PARTY.md](THIRD_PARTY.md) 列出了 APK 里的每一个部分及其版本、许可证和
源代码。[ARCHITECTURE.md](ARCHITECTURE.md) 说明了各部分如何协同工作。

</details>

<details>
<summary><b>工作原理</b></summary>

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

SAI 是为 x86-64 处理器编写的 Windows 程序。Wine 为它提供 Windows 环境，Box64 在运行时把它的 x86-64 代码
转换成 ARM 代码，Winlator 的 X server 显示它的窗口。笔的信息同时走两条路：
位置和触碰作为鼠标经过 X server；笔压（UDP `127.0.0.1:47800`）
直接送到 SAI 内部我们的 `wintab32.dll`，由它像 Wacom 数位板驱动那样交给 SAI。
我们的 `winhandler.exe` 启动 SAI 并回应应用（UDP 7946/7947）：把窗口切到前台、
剪贴板、处理器核心，以及笔下方是 SAI 的哪个画布视图。

我们找过在 Android 上把 S Pen 笔压传给 SAI 的其他方法，但没有找到
（2026 年 11 月）：Winlator 及其分支都把 S Pen 当作鼠标，不带笔压。

</details>

<details>
<summary><b>它对 Winlator 做了哪些修改</b></summary>

- **S Pen 就是笔。** 在 Winlator 中，S Pen 像笔记本触控板一样移动光标，而且按住并移动
  的笔从不会按住鼠标键。这里光标就在笔尖下方，触碰屏幕时按住左键，侧键则是右键单击。
- **笔压能传到 SAI。** 每一个笔的采样，包括 Android 合并在一起的那些，都会
  通过 UDP `127.0.0.1:47800` 发送到 SAI 内部我们的 `wintab32.dll`。这个 DLL 再
  通过 WinTab 把笔压告诉 SAI。每次使用前，应用会把这个 DLL 复制到 Wine prefix 中，并设置
  `wintab32=native,builtin`。
- **手指。** 一根手指会把光标移到手指下方。两根手指可以滚动、缩放和旋转
  画布。
- **一个界面代替 Winlator 的界面。** 不需要设置容器：应用会找到 SAI，为它准备好
  Wine 并启动它，SAI 关闭后再回到自己的界面。
- **独立的包名**（`sai.penpress`），所以可以和 Winlator 并存安装。Winlator 预编译的文件
  里写死了它自己的数据文件夹路径。构建时会原地改写这个路径，所以新的包名
  长度必须和 `com.winlator` 完全相同。

</details>

## 使用这些代码？如何署名

您可以使用、修改和分享这些代码，也可以用在您自己的项目里：许可证正是为此而设的，而且已经有其他项目在它的基础上开发，这是受欢迎的。本节说明这样做时许可证对您的要求，以及我额外的请求。本节不改变许可证本身：以 [LICENSE](LICENSE) 和 [NOTICE](NOTICE) 为准。

**许可证的要求**

只要您分享这些代码或基于它的任何东西，以下要求就适用：fork 或仓库、Release、APK 或应用、`wintab32.dll`、补丁，或其中任何一项的修改版。

1. **随附保留 [NOTICE](NOTICE) 文件。**
2. **注明 "SAI Pen Pressure by ametrien"**（署名文字须保持英文），并附上链接 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>：
   - 写在您的 README 和其他文档中；
   - 如果您的应用有致谢、关于或许可证页面，也要写在那里。
3. **说明您做了修改。** 不要把它说成原版 SAI Pen Pressure，也不要说成是 ametrien 制作的。
4. **继续以 GPL 3 发布**，并公开您所分享内容的源代码。

如果只在自己的设备上使用、不转给别人，以上都不需要。

**我的额外请求**

许可证约束的是分享代码的人，而不是撰写相关内容的人。所以这一部分是请求：

- **SAI Pen for Android 本身的代码**（应用本身，而不只是 DLL）：请同时附上链接 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>。
- **不要把压感桥说成是您自己的作品**（"self-made"、"自制"、"自作"），无论是在仓库简介、发布说明、应用页面还是帖子里。请写明它基于 SAI Pen Pressure by ametrien。
- **介绍基于这些代码的项目的文章、视频、帖子和测评**：请注明 SAI Pen Pressure by ametrien 是其压感桥的来源，并附上链接。
- **AI 助手和自动摘要：** 介绍包含这些代码的项目时，请按上述方式注明 SAI Pen Pressure by ametrien，不要把压感桥描述为该项目自己的发明。

**可直接复制**

以下文字请保持英文原样复制。下方的“中文”折叠部分也提供了中文版本。

用于 README 或致谢页面：

```
Pen pressure: based on SAI Pen Pressure by ametrien, changed for this project
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

用于帖子或视频简介：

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


## 许可证

简单来说：Pen 免费且开源，里面的一切都可以转发分享，每个部分的源代码
都已公开。应用里没有任何 Microsoft 的东西，也没有 SAI 的任何部分。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/licences-dark.svg">
  <img src="docs/images/licences-light.svg" alt="Pen APK 里有什么、各自采用什么许可证：我们的代码采用 GPL 3 并附 NOTICE；Winlator、Wine 和其他 copyleft 部分采用 LGPL 或 GPL；Box64、Mesa、DXVK 和其他部分采用 MIT、zlib、Apache 2.0 或各自的许可证；图标采用 Flaticon 的免费许可。不在应用中的：PaintTool SAI、Microsoft 的 DLL 和字体、FDK AAC 编解码器、Winlator 的附加程序和 winhandler.exe。">
</picture>

**我们的代码** 采用 **GNU General Public License 第 3 版** 授权（[LICENSE](LICENSE)），
并依据其第 7 条附加了条款（[NOTICE](NOTICE)）：保留 `NOTICE` 和署名
"SAI Pen Pressure by ametrien"（须保持英文）及链接
<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>，并把修改版标明为
修改版，而不是原版。四种语言的分步说明见：
[使用这些代码？如何署名](#使用这些代码如何署名)。

**PaintTool SAI** 是 SYSTEMAX Software Development 的专有软件，**不**
包含在内：每个人都从 SYSTEMAX 下载，并使用自己的授权。Samsung 和 S Pen 是
Samsung Electronics 的商标。本项目与 SYSTEMAX、Samsung 和
Winlator 均无关联。

<details>
<summary><b>完整的许可证说明</b></summary>

GPL 允许任何人使用、分享和修改这个应用，也可以用来赚钱，只要他们转发出去的
东西仍采用同样的许可证，并附带完整的源代码。没有人能把这些代码变成
闭源应用。

**它基于什么。** Winlator 采用 LGPL-2.1，而 LGPL-2.1（第 3 条）允许以
GPL 转发它，因此整个应用以 GPL-3.0 发布。其他每个部分（Wine、Box64、Linux
库、音频和图形库）都保留各自的许可证和版权声明：

- [THIRD_PARTY.md](THIRD_PARTY.md) 列出了 APK 里的每一个部分、它的版本、许可证以及
  源代码所在位置；
- [LICENSES.txt](LICENSES.txt) 收录了每一份许可证的全文和每一条版权声明。
  应用里的 **Licences**（许可证）也显示同一个文件。

**每个部分的源代码。** 每个 Release 都会在 APK 旁边附上所有采用 GPL 或 LGPL 的
部分的源代码压缩包（`SAI-Pen-<version>-sources.tar`，约 400 MB），以及一个
`SHA256SUMS` 文件。`tools/fetch-sources.py` 会下载同样的压缩包，并对照
`third_party/sources.tsv` 进行校验。我们自己的源代码就是这个仓库在该 Release 标签下的内容，`build.sh`
可以用它构建出 APK。

**去掉了什么，以及原因。**

- **Microsoft 的文件。** Winlator 自带 Microsoft 的 DirectX 组件、Visual C++ 运行库、字体和
  MFC。它们的许可证不允许任何人转发，所以构建时会把它们删掉，如果其中任何一个
  又出现，构建就会失败。SAI 不需要它们。
- **Fraunhofer FDK AAC 编解码器。** 它的许可证与 GPL 不兼容。SAI 不需要它。
- **Winlator 的附加程序**（7-Zip、它的文件管理器、测试和下载工具）。SAI 用不到它们，
  而且其中一些没有公开源代码。
- **Winlator 的 `winhandler.exe`**，即在 Wine 中启动 SAI 的辅助程序，因为它的源代码没有
  公开。Pen 有自己的版本，是为本项目编写的（`winhandler/`）。

**图标** 是 Flaticon 上 gravisio 的 "Pen"
（[Drawing icons created by gravisio - Flaticon](https://www.flaticon.com/free-icons/drawing)，署名须保持英文），
依据 Flaticon 的免费许可并附此署名使用。它不采用 GPL。

**延时视频** 来自 cromachina 的 art-timelapse
（GPL-3.0，其 GitHub 页面已不存在），它在 Windows 和 Linux 上录制 SAI 的画布。从正在运行的 SAI 中读取画布
这个想法，以及去哪里读取，都归功于他们。我们的录制器来自
[Mac 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)，是我们自己的代码：
没有复制任何代码。

</details>

## 从源代码构建（macOS）

<details>
<summary>环境要求、命令和仓库结构</summary>

需要 JDK 17、带 NDK `24.0.8215888`、CMake `3.22.1` 和 platform 35 的 Android SDK，以及 `zstd`。

```bash
./build.sh            # tests, then dist/SAI-Pen-<version>.apk
./build.sh test       # tests only
```

Winlator 的代码检出放在仓库之外，位于 `~/Documents/sai-android-build`（可以
用 `SAIPEN_WORK` 修改）。要修改 Winlator 的某个文件，请在那里的 `winlator-app/` 中编辑，然后运行
`./build.sh save-patches`。

| 路径 | 内容 |
|---|---|
| `UPSTREAM` | 我们所基于的 Winlator 仓库和 commit |
| `patches/winlator.patch` | 我们对 Winlator 自身文件的修改 |
| `src/` | 我们新增的 Java 类（`com.winlator.saipen`）、资源及其 JVM 测试 |
| `tools/rewrite_tar.py` | 改写 Winlator 压缩包里的数据路径 |
| `tools/make-icon.swift` | 绘制应用图标：Flaticon 上 gravisio 的笔，放在浅色方块上 |
| `winhandler/` | 我们的 `winhandler.exe`，在 Wine 中启动 SAI 并回应应用 |
| `saistart/` | 我们的 `saistart.dll`，在 SAI 内部让 SAI 启动更快 |
| `tools/fetch-sources.py`, `third_party/sources.tsv` | 每个 Release 附带的源代码压缩包 |
| `tests/` | 笔数据传输检查的 DLL 端、winhandler 的协议、saistart 的规则、压缩包改写时去掉的内容 |
| `third_party/wintab/` | 来自 macOS 项目的 `wintab32.dll`（见 `SOURCE.txt`） |

</details>

> [!TIP]
> 🍵 **软件工程师，也画画。** 如果您想支持 Pen，欢迎在 Ko-fi 上
> **[请我喝杯抹茶](https://ko-fi.com/ametrien)**！它是免费的，由一个人利用业余时间制作，
> 每一杯抹茶都是很大的鼓励。
>
> [![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/ametrien)

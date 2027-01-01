# Pen：在安卓上使用 PaintTool SAI，支持 S Pen 压感

[English](README.md) · [Русский](README.ru.md) · **中文** · [日本語](README.ja.md)

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

**Pen 是一个非官方应用，用来在三星平板和手机上运行 Windows 版 PaintTool SAI Ver.2，支持 S Pen 的真实压感。**
免费、开源，由一个人利用业余时间制作。

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="在平板上用 SAI 作画：带压感的笔触，然后是 Pen 的键盘、Ctrl+U 和更换颜色（3 倍速）"></p>

**[快速上手](#第一次使用快速上手)** ·
**[我的设备能用吗？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=zh)** ·
**[授权](#您的-sai-授权)** ·
**[视频](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**

<sub>本页用中文写了最重要的内容，详细说明请看下面的英文链接。如有出入，以英文为准。</sub>

<a id="pen-是什么"></a><a id="目录"></a><a id="sai-pen-是什么"></a>

## 开始之前

**Pen 是做什么的：** 在带 S Pen 的三星平板或手机上，用您自己的 SAI 画画，支持压感、手势和屏幕按键。

**Pen 不是什么：** 它不能代替 SAI，也不是免费获得 SAI 的办法。三星 DeX、外接屏幕、数位板和 x86（Intel、AMD）处理器[不在项目范围内](DEVICES.md#out-of-scope)。其他安卓设备不一定能用。

- **SAI 和授权都需要您自备。** Pen 不包含 SAI，也不包含授权，不会破解 SAI 或绕过它的授权。请只从 SYSTEMAX 获取：[下载 SAI](https://www.systemax.jp/en/sai/devdept.html)，[购买授权](https://www.systemax.jp/en/sai/purchase/purchase.php)。
- **授权只需购买一次。** 按照 [SYSTEMAX 的使用条款](https://www.systemax.jp/en/sai/purchase/purchase.php)，个人授权可以用在您自己的任意多台电脑上，前提是只有您本人使用。每台设备都需要单独的证书：[获取方法](#您的-sai-授权)。
- **⛔ 请不要只为了 Pen 而购买设备。** 不保证在您那里能用，而且 Android 或 One UI 的更新可能会让它无法使用。
- **这是测试版。** 可能会有延迟和 bug，请经常保存。使用风险自负：对于丢失的作品、购买的东西（例如 SAI 授权）或其他问题，我不承担责任。

**用起来怎么样？** 在 Galaxy S26 Ultra 和 S24 Ultra 上非常非常流畅：满分 10 分，我给 10 分。我的 Galaxy Tab S6 Lite (2022) 我给 7.5 分。它慢得多，但大多数情况下都够用：我在上面画了大约 60 个小时，完全可以画完一整幅插画。大致是 B5、300 dpi、图层数量正常；大笔刷或带纹理的笔刷会变慢。

我画画时开着**前缓冲**（Front buffer，在“速度”页面）。线条跟笔快得多，但移动窗口或滚动列表时，可能会短暂留下[这样的残影](docs/images/readme/front-buffer-leftovers.webp)。我觉得没关系。总的来说我非常非常满意，只希望性能再好一点点。有人问过我会选哪款平板，我把[画了这么久之后觉得重要的几点](DEVICES.md#which-tablet-would-you-choose)（英文）写了下来。这只是我个人的想法，并不是建议购买。

## 第一次使用？快速上手

1. **安装 Pen。** 从[最新发布](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)只下载 `.apk`（约 120 MB，需要 Android 8 或更高版本、64 位 ARM），不要下载 “Source code” 或 `sources.tar`。文件名沿用旧名：`SAI-Pen-<版本>.apk`。
2. **从 [SYSTEMAX](https://www.systemax.jp/en/sai/devdept.html) 下载 64bit 的 SAI Ver.2，** zip 留在“下载”文件夹中即可。不确定选哪个？请选 **2026-07-02b**。2026 年以前的版本[没有压感](#sai-版本)。
3. **打开 Pen，** 允许访问文件，等几分钟完成初始设置，然后点按 **启动 SAI2**。在 SAI 的 **Other > Options > Pen Tablet** 中确认选中了 **Use WinTab API**：压感就是从这里来的。如果从电脑导入了设置，请再检查一次。
4. **添加授权。** 设备上的 SAI 有自己的 System ID，所以电脑上的证书在这里不能用。用您已有的授权免费生成一个新证书即可，不需要重新购买 SAI：[详细步骤](#您的-sai-授权)。没有授权也可以试用，但无法保存。
5. **保存到 `F:\` 盘，** 千万不要保存到 `C:\`。`F:\` 就是设备上的 **Documents/SAI Drawings** 文件夹，即使卸载 Pen 也会保留。

<details>
<summary>截图：该下载哪个，以及 WinTab 设置</summary>

<img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX 的 SAI Ver.2 下载页面：64bit 和 32bit 两个链接，64bit 已高亮">

<img src="docs/images/readme/sai-wintab-api.png" width="600" alt="SAI 的 Options 窗口，Pen Tablet 页，Pen Tablet Control API：已选中并高亮 Use WinTab API，下面是 Use WinTab API with Ver.1 Compatible Method 和 Use Windows API">

</details>

**马上用得到：** 双指捏合缩放，双指移动和旋转画布，双指轻点是右键，四指按住不动打开 Pen 的设置。界面太小或太大时，请在 Pen 的界面上修改 **SAI2 界面大小**。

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
4. 把它放进设备上的 **Downloads**（下载）文件夹，在 Pen 界面点按 **授权**（Licence）和 **添加 SAI2 授权**（Add a SAI2 licence），然后点按
   **帮我找**（Look for it），或者用 **选择文件**（Choose the file）从任意位置选择。

<details>
<summary>更多：新的 System ID、隐藏的号码、更新</summary>

- 一旦您确认使用过一次找到的授权，之后放进“下载”文件夹的更新的 `sai*.slc`（比如
  对应新的 System ID）会在下次启动时自动导入。
- 在 Pen 界面上，授权号码被遮挡隐藏，所以界面截图
  不会露出它。点按它即可查看号码。
- 更新 Pen 会保留已安装的证书。卸载应用会把它和
  Wine 一起删除；“下载”文件夹中的副本仍然保留，**帮我找**（Look for it）可以再次找到它。

</details>

## SAI 版本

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

## 功能

- **画画：** 可调的压感曲线、防误触、可以自己修改的手势。
- **不用键盘：** Ctrl+Z、Ctrl+T 等任意按键都可以放在 SAI 上方，还有完整的键盘。
- **用自己的东西：** 电脑上的笔刷、纹理和设置；作品旁边还可以放参考图或 3D 人体模型。
- **回顾：** 每幅作品的延时视频（实验性功能）和绘画时间。

## 其他说明（英文）

| 想了解什么 |
|---|
| <a id="第一天就该知道的事"></a><a id="在-sai-中画画"></a><a id="pen-的界面"></a><a id="手势与屏幕按键随您设置"></a><a id="您的笔刷与纹理"></a><a id="作品与延时视频"></a><a id="您的绘画时间"></a><a id="值得了解的设置"></a>[第一天的设置和所有界面](GUIDE.md) |
| <a id="作品保存在哪里驱动器是怎么回事"></a>[作品保存在哪里，驱动器是怎么回事](GUIDE.md#where-your-drawings-are--how-drives-work) |
| <a id="手势和键盘"></a><a id="蓝牙-s-pen隔空撤销和重做"></a><a id="屏幕按键ctrlctrlzctrlt"></a><a id="pen-的键盘"></a><a id="防误触"></a><a id="sai-pen-的键盘"></a>[手势、屏幕按键、键盘和防误触](GUIDE.md#gestures-and-keyboard) |
| <a id="延时视频"></a>[延时视频](GUIDE.md#timelapse) |
| <a id="您的笔刷纹理和预设"></a><a id="添加笔刷包分步说明"></a><a id="选择-sai-列表中显示哪些"></a><a id="从电脑导入您的工具和预设"></a>[笔刷、纹理和预设](GUIDE.md#your-brushes-textures-and-presets) |
| <a id="延迟和速度"></a><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><a id="why-is-sai-slow-after-a-restart"></a>[延迟，以及怎样减少](FAQ.md#lag-and-speed) |
| <a id="sai-出问题时"></a><a id="笔手指和键盘"></a>[SAI 卡死，笔或键盘不正常](FAQ.md#when-sai-misbehaves) |
| <a id="常见问题"></a><a id="安装之前"></a><a id="授权和-sai-版本"></a><a id="作品笔刷和文件"></a><a id="语言外观和设置"></a><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a>[其他所有问题（FAQ）](FAQ.md) |
| <a id="支持哪些设备和笔"></a><a id="一分钟检查一支笔无需-sai"></a><a id="已测试的设备"></a><a id="暂时还不能用"></a><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a>[设备和笔：哪些测试过，哪些够快](DEVICES.md) |
| <a id="它基于什么"></a><a id="使用这些代码如何署名"></a><a id="许可证"></a><a id="从源代码构建macos"></a>[Pen 的原理、代码、署名和许可证](DEVELOPERS.md) |

[以前的完整中文翻译](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/blob/0bceafeec99012e3d9d9e7d6fc80e023560f9bd3/README.zh-CN.md)（对应 Pen 0.7.9）仍可阅读，但不再更新。

用 Mac？请看 **[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**。

<a id="报告问题"></a>

**发现 bug？** 请先看 [FAQ](FAQ.md)（英文）：已经有答案的问题我不会回复。然后到 **[错误报告页面](https://ametrien.dev/bug-report)**（英文）告诉我，并附上 Pen 里 **帮助 > 报告问题** 中的文字。

## 致谢与许可证

Pen 是出于对 PaintTool SAI 的热爱而做的**粉丝项目**，**与 SYSTEMAX、三星和 Winlator 均无关联**。衷心感谢 SYSTEMAX 创造了 SAI。如果 SYSTEMAX 提出要求，我会立即下架本项目。

Pen 基于 [Winlator](https://github.com/brunodev85/winlator-app)、Wine 和 Box64。我们的代码采用 **GPL 3**（[LICENSE](LICENSE)）并附有额外条款（[NOTICE](NOTICE)）：[如何署名](DEVELOPERS.md#using-this-code-how-to-credit-it)（有中文）。PaintTool SAI 是 SYSTEMAX 的专有软件，不包含在 Pen 中。Samsung 和 S Pen 是 Samsung Electronics 的商标。

**AI 使用说明：** Pen 是由一位全职软件工程师在 AI 辅助下（Copilot、Claude）开发的。这位工程师负责设计，审查了代码，并在真实的平板上测试了每一个版本。

🍵 如果您想支持 Pen，可以在 **[Ko-fi](https://ko-fi.com/ametrien)** 上请我喝杯抹茶。

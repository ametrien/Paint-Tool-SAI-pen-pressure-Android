# SAI Pen for Android：支持 S Pen 压感的 PaintTool SAI

[English](README.md) · [Русский](README.ru.md) · **中文** · [日本語](README.ja.md)

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)

**PaintTool SAI Ver.2** Android 版：一款适用于配备绘画触控笔（例如三星 S Pen）的三星 Android 平板或手机的
应用，可将**真实的笔压**传递给 SAI，并支持**触控手势**：双指捏合可缩放，双指拖动可平移画布，双指转动
可旋转画布。另附带实验性的**画布延时摄影**功能。免费、开源。

> [!TIP]
> **能在您的平板、手机或触控笔上用吗？**[一分钟查一查](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=zh)：
> 选择您的设备即可得到答案。

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="在平板上用 SAI 作画：带压感的笔触，随后打开 SAI Pen 的键盘、按下 Ctrl+U 并更换颜色（3 倍速）"></p>

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="SAI Pen 的开始界面：Good to draw 和十二个按钮（Drawings、Brushes、Timelapse、Stats、Licence、Pen、Palm、Speed、Keys、Gestures、Language、More）"></p>

> [!NOTE]
> 本页为中文简要版（译文）。包括常见问题在内的完整说明目前仅有英文版：[README](README.md)。
> 如有出入，请以英文版为准。SAI Pen 的界面暂时只有英文，因此下文中的按钮名称均保留英文原文。

在 macOS 上使用 SAI v2？我也做了一个类似的项目：
**[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**。

▶ **[YouTube 演示视频](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**（英文）。

> [!WARNING]
> **非官方项目，不作任何保证。** SAI Pen 与 SYSTEMAX（SAI 的开发商）及三星均无关联。这是一个人出于对
> SAI 的喜爱而制作的爱好者项目，难免存在问题，在部分设备上也可能出现延迟。使用风险需由您自行承担。
> 如 SYSTEMAX 提出要求，我会第一时间下架本项目。

## SAI Pen 是什么？

SAI 是一款 Windows 程序。SAI Pen 为它在 Android 上安了一个家：运行**您自己的 SAI**（本项目不包含 SAI
本体及其授权，需要您自备），将 **S Pen 的真实笔压**传递给它，并补充了在平板上绘画所需的各项功能。

您需要安装的是一个应用（APK，约 120 MB），适用于 Android 8 及以上版本、64 位 ARM 处理器的设备。
应用内置 Winlator（Wine 与 Box64），用于运行 SAI。

## 快速上手

1. 请从[最新发布](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   **仅下载 `.apk` 文件**（`SAI-Pen-<版本>.apk`）并安装。Android 会询问一次是否允许通过浏览器或文件
   管理器安装应用。`sources.tar` 和 “Source code” 无需下载（它们是源代码，而不是应用）。
2. **从 SYSTEMAX 官网下载 SAI Ver.2：** <https://www.systemax.jp/en/sai/devdept.html>。
   - 请选择 **64bit** 版本（文件名以 `64bit-en.zip` 结尾）。
   - 请使用 **2026 年的版本**：**Alpha.2026.12.01**、**Alpha.2026.10.19** 与 **Preview.2026.07.02b** 均已测试可用。更早的
     版本绘画时没有压感。
   - 将 zip 文件留在“下载”文件夹中即可，SAI Pen 会自动找到并解压。
3. **打开 SAI Pen。** 允许访问文件，等待首次设置完成（约需几分钟，仅需一次），然后点按 **Start SAI**。
4. **为这台设备生成授权证书**（详见下文）。电脑上的 `.slc` 文件在此无法使用。没有授权时也可以先试用，
   与电脑上相同：可以绘画，但无法保存。
5. **界面太小或太大？** 请在 SAI 中打开 **Window > Scaling of User Interface**。SAI Pen 的界面上还有
   **SAI's screen sharpness** 选项：数值越低，界面越大，运行也越流畅。
6. **手势：** **双指**轻点为右键（笔的侧键亦然）。**三指**轻点可打开键盘（请先点一下输入框）。
   **四指在 SAI 上按住不动**，即可直接在画面上方打开手势与屏幕按键的设置。
7. **请将作品保存到 `F:\` 盘。** 在 SAI 的 **Save As** 窗口中选择 **`F:\`**。它对应设备上的
   **Documents/SAI Drawings** 文件夹，即使卸载应用，其中的文件也会保留。请勿直接保存到 `C:\`。
8. **启动 SAI 之前，建议先看一下 SAI Pen 开始界面上的按钮：**
   - **Language：** SAI Pen 本身可选英文、日文或俄文（0.6.2 起），SAI 的菜单可选**英文**或**日文**（SAI Ver.2 仅提供这两种语言）。
   - **防误触（Palm）：** 建议开启前两项：**Ignore touches Android marks as a palm** 与
     **Ignore large touches, like the side of a hand**。
   - **Keys：** 显示在 SAI 上方的小 **Ctrl** 按钮，内含 Ctrl+Z、Ctrl+Y、Ctrl+T 等快捷键，
     没有键盘也能顺畅绘画。
   - **Pen：** 调整下笔所需的力度。
9. **延时摄影：** **Timelapse** 页面中的 **Record a timelapse** 默认开启。该功能仍处于实验阶段：绘制重要作品时，建议同时开启
   Android 自带的屏幕录制。

## 主要功能

- 在 SAI 中使用 **S Pen 压感**；笔悬停时会显示笔刷圆圈。
- 显示在 SAI 上方的**键盘**（含 Ctrl、Alt、Shift 及方向键），以及可自定义的**屏幕按键**（Ctrl+Z、
  Ctrl+T 等，最多 14 个，可分组）。
- 手指与笔的**手势**，每个手势的功能均可自行设定。
- **蓝牙 S Pen：** 隔空按一下侧键即可撤销，按两下即可重做。
- **防误触。**
- **笔刷与纹理：** 可预览 SAI 的全部笔刷、纹理、纸张与形状，并用笔试画。电脑上的设置可通过一个 zip
  文件一次性导入。
- **作品与延时摄影：** 每幅作品都有专属页面，显示用时、笔画数、绘制日期以及延时视频。
- **绘画统计：** 按日、按小时、按星期及全年日历查看，并可导出 CSV。

## SAI 授权

没有授权证书时，SAI Ver.2 无法保存或打开文件。证书与 System ID 绑定，而设备上的 SAI 拥有独立的
System ID。您只需使用已有的授权为设备另行生成一个证书，无需重新购买 SAI：

1. 在设备上启动 SAI，打开 **Other > System ID**，记下显示的 System ID。
2. 找到购买 SAI 时 SYSTEMAX 发送的邮件，其中包含您的**授权号**和**密码**。
3. 在 <https://www.systemax.jp/en/license.html> 输入授权号、密码及设备的 System ID，下载证书
   （`sai-....slc`）。
4. 将证书放入设备的“下载”文件夹，在 SAI Pen 界面点按 **Add a SAI licence**，再点按 **Look for it**；
   也可以通过 **Choose the file** 手动选择。

## 设备与触控笔

**选择您的设备，一分钟得到答案：**[SAI Pen 能在我的设备上用吗？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=zh)

- **Android 8 及以上版本**，**64 位 ARM** 处理器（近几年的平板和手机基本都符合）。设备性能越强，
  SAI 运行越流畅。
- **专为三星 S Pen 设计：** Galaxy Tab S、Tab S FE、Tab S Lite 系列平板，Galaxy S Ultra 系列手机
  （S22 Ultra 及更新机型），以及 Galaxy Note 系列手机（Note 8 及更新机型）。
- **其他主动式触控笔同样可用**，前提是它能将压感传递给 Android。
- **所谓的“被动式”触控笔无法使用**（橡胶头、导电布头或透明圆盘头）：Android 会将其视为手指，
  无法获取压感。

用户已在以下设备上测试过 SAI Pen：

- **三星（Samsung）：** Galaxy Tab S6 Lite、Galaxy Tab S8、Galaxy Tab S8 Ultra、Galaxy Tab S9 FE、Galaxy Tab S9 FE+、
  Galaxy Tab S11、Galaxy S24 Ultra、Galaxy S25 Ultra、Galaxy S26 Ultra
- **小米（Xiaomi）：** Pad 6（Xiaomi Smart Pen 第二代）、Pad 7 Pro（Xiaomi Focus Pen）
- **联想（Lenovo）：** Legion Tab Gen 3（Lenovo Precision Pen 2）、Yoga Tab Plus Gen 2（Lenovo Precision Pen 3）
- **华为（Huawei）：** MatePad 11.5 PaperMatte、MatePad 11.5 S
- **绘王（Huion）：** Kamvas Pad 12、Kamvas Slate 11
- **友基（Ugee）：** UT2、Triopad UT3
- **Wacom：** MovinkPad 14
- **XP-Pen：** Magic Note Pad

在以上所有设备上，SAI 均能识别压感；部分设备可能会有轻微延迟。各设备的详细情况（SAI 版本、可用功能、
用户反馈链接）请参阅 [Tested on](README.md#tested-on)。

**一分钟检测您的触控笔（无需 SAI）：** 打开“开发者选项”（在“版本号”上连续点按七次），开启
**“指针位置”**，然后用笔书写。如果屏幕顶部的 **`Prs`** 数值随按压力度变化，说明这支笔支持压感，
SAI Pen 便能将其传递给 SAI。

## 遇到问题

请先查阅 [FAQ](README.md#faq)（英文）。GitHub issues 暂时关闭，欢迎在
[Reddit 帖子](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
下留言，最好使用英文。

SAI Pen 界面 **More** 中的 **Report a problem** 会将设备与设置信息整理成一段文字。请点按 **Copy**，然后粘贴到
[Reddit 帖子](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)的留言中（最好使用英文）。
这段文字不包含授权、System ID 或文件名，也不会被发送到任何地方。另外，烦请补充 SAI 的版本、所用的
触控笔、具体操作步骤以及问题出现的频率。

## 许可

GPL-3.0，并附有关于署名的附加条款：详见 [LICENSE](LICENSE) 与 [Licences](README.md#licences)。
PaintTool SAI 是 SYSTEMAX 的商业软件，不包含在本项目中。

### 使用本项目的代码？请这样署名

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

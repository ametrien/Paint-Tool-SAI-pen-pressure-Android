# Pen: devices and pens

[← Pen](README.md) · [Guide](GUIDE.md) · [FAQ](FAQ.md) · [Devices](DEVICES.md) · [For developers](DEVELOPERS.md)

<sub>[Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md): the most important parts</sub>

Does it work on yours? [Pick your device and get an answer in a minute](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=en).

[Devices and pens](#which-devices-and-pens) ·
[Check a pen](#check-a-pen-in-a-minute-without-sai) ·
[Out of scope](#out-of-scope) ·
[How fast is fast enough?](#how-fast-is-fast-enough) ·
[Tested on](#tested-on) ·
[SAI versions](#sai-versions)

## Please don't buy a device just for Pen

**There is no guarantee that it will work for you.** I make Pen alone, so that it works on
**my own** two Samsung devices with an S Pen, a Galaxy Tab S6 Lite (2022) and a Galaxy S26 Ultra (a phone),
with **their** Android and One UI versions. I share it for free so that anyone who wants it, mostly
tech enthusiasts who like to try things, can use it too.

- ❗ That it works on my devices does **not** mean it will work on yours: another device, another
  Android version or another One UI (or another maker's system) can behave differently.
- ❗ Even if it works for other people, even on the same device, it may not work for you.
- ❗ **An Android or One UI update can break it**, even if it worked before the update.
- ❗ Depending on your device, it can be slow.

It may well work for many people, but **please keep this in mind. It's very important.**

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
  SAI. Since 0.7.2 Pen notices such a pen when you tap **Start SAI2**: touch the square with the pen, then tap **Fix it and
  start**. To change it by hand, turn on **Pen > Other devices > External pen tablet** on Pen's screen and start SAI
  again (in older versions: [the FAQ](FAQ.md#pen-fingers-and-keyboard)). The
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
shortcut (then there is no right click), and up to 0.7.9 an eraser end draws like the tip.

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

## Out of scope

**Pen is developed for Samsung tablets and phones with the S Pen**, because they are the only
devices I can test it on. These are **out of scope**:

- Samsung DeX, external screens and monitors, and screen mirroring
- external pen tablets and pen displays (by USB or Bluetooth)
- left-hand devices (shortcut remotes, keypads, game controllers): only the **8BitDo Micro** is
  supported, because a friend could test it. All its buttons work except the Star button, which
  doesn't work due to 8BitDo Micro limitations on Android. Others, such as TourBox, are not
  supported: I don't have any to test, and I don't plan to add them.
- Android on an Intel or AMD (x86) processor, such as a PC with Android-x86 or Googlebook OS, or
  an Android emulator on a PC. There is no x86 support for now: maybe there will be one day,
  maybe not. Virtually every Android device today has an ARM processor.

Pen isn't developed or tested for these, and they probably won't work properly. Other Android
devices may or may not work: I don't test them and can't promise to fix problems there, so use
Pen on them at your own risk.

**Bug reports from all devices are still welcome!** I'll try to have a look in my free time, but
without the device itself I can't promise to get back to you or to fix the problem. I still fix
what I can, but my time is limited and it may take a lot of back and forth with logs. If you're
okay with that, please do leave a bug report (see [Reporting a problem](FAQ.md#reporting-a-problem)).

I get many feature requests for other devices and setups, but they are **out of scope**, so I
have to say no. Pen is a hobby project made by one person, so that I can draw on my own Samsung
devices. Time is limited, and I don't have your devices and setups, so I have no way to test
whether or how it works on them. You're welcome to make your own fork and change it for yours
(see [Using this code?](DEVELOPERS.md#using-this-code-how-to-credit-it)).

## How fast is fast enough?

<details>
<summary><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a><b>Which device should I use so that SAI doesn't lag?</b></summary>

**Please don't buy a device just for Pen.** Nothing here is a promise: Pen is made by
one person on two Samsung devices, and even a device that works for others may not work, or may be slow,
for you. An Android or One UI update can also break it, even if it worked before.

This is a rough guide, not a benchmark. It comes mostly from how Pen works, plus a few
reports from a small number of people ([Tested on](#tested-on)), so take it as a best guess.

**What matters most is the processor**, and especially how fast one core is. SAI's code is
translated for your processor while it runs (see
[Why is there lag](FAQ.md#why-is-there-lag-and-how-do-i-reduce-it)), and SAI draws a stroke mostly on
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
<summary><a id="which-tablet-would-you-choose"></a><b>Which tablet would you choose?</b></summary>

People ask me this, and honestly I can't say which one is best: I've only drawn on Samsung
devices myself. What I can tell from them:

- **Galaxy S26 Ultra and S24 Ultra: 10 out of 10 from me.** SAI feels very, very smooth, thanks to their strong hardware.
- **Galaxy Tab S6 Lite (2022): between 7 and 8 out of 10.** For me it's an 8, for people who use textured brushes and big
  canvases maybe a 7 or a 6. By the end of 2026 I had drawn with Pen and SAI2 on this tablet for about 60 hours, and I really like it. It
  isn't fast, but it feels good for most things, and you can definitely finish a whole illustration
  on it. What it's comfortable with depends on how you work: about a B5 page at 300 dpi, a normal
  number of layers, brushes that aren't too big, and not too many with textures. Big or textured
  brushes get slow. Keep SAI on the fast cores only, as Pen sets it by default (*Speed > Cores SAI2 sees*).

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
own risk. Pen is best tried on a device you already have. These are only my own thoughts, because
people have asked me.

If I were upgrading, I'd want a tablet with a processor close to the Galaxy S24 Ultra's (Snapdragon 8
Gen 3). Going by published single-core scores, that is about a Galaxy Tab S10+ or S10 Ultra, or newer. The
Galaxy Tab S9, S9+ and S9 Ultra (not FE) come close, and would be the least I'd go for. I haven't drawn on
any of them, I only expect them to be very smooth. They also cost a lot more, and for me Pen alone doesn't
justify the price. What matters to me, after all those hours of drawing:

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

And two I never meant it for: a Meta Quest 3 VR headset and an Infinix Note 40 with a Wacom Intuos ([below](#not-made-for-it-but-it-works)).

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
| Samsung Galaxy Tab S6 Lite (2022), Kindle Scribe Premium Pen |  |  | the pen draws normally, its side button is a right click with the default settings. The eraser end erases with *Gestures > Pen's eraser end* set to E, held while drawing (the default after 0.7.9) | the author's |
| Samsung Galaxy Tab S6 Lite (2020), SM-P610 / SM-P615, S Pen |  |  | works, but slowly, and SAI did not open full screen at first. An older, slower processor than the 2022 model (Exynos 9611 instead of Snapdragon 720G). In the same report, a 2022 model opened SAI full screen right away and was comfortable to draw on | a user |
| Samsung Galaxy S26 Ultra, S Pen |  | Alpha.2026.10.19 | without a licence: SAI found by itself, starts, the pen draws with pressure. Looks good at sharpness 1080 and 200% scaling | the author's |
| Samsung Galaxy S26 Ultra, Wacom Intuos (USB) |  | Alpha.2026.10.19 | draws with pressure after one setting. Since 0.7.2 Pen notices such a pen when you tap Start and offers the fix; in older versions untick *Capture pointer on external mouse* in Winlator settings (before that the pen did nothing). Only a corner of the pad, about a fifth of it, covers the whole screen: Android does this on the whole phone, not only in SAI | the author's |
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
| Samsung Galaxy Tab S11, S Pen |  |  | works great, feels just like SAI on a PC (after the first 15 minutes). A second user (Android 17, One UI 9.0): works, but zooming in on the canvas with two fingers lags a lot. A third user (SM-X730, Android 17): works again. For a while SAI ignored every tap of the pen. It started right after the update to One UI 9, but the update most likely wasn't the cause: SAI just wasn't the active window. Since 0.7.2 Pen takes care of that, and 0.7.3 improved it ([issue #14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14)) | user 1: [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tao3vw01ssg/); user 2: [1](https://www.youtube.com/watch?v=_JpLCZcVsYE&lc=UgwnOPE3K5qG5hewB0Z4AaABAg); user 3: [1](https://x.com/sarahchibiP/status/2130670440104210894) |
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
| Infinix Note 40, Wacom Intuos (USB) |  |  | works after one setting. Since 0.7.2 Pen notices such a pen when you tap Start and offers the fix; in older versions untick *Capture pointer on external mouse* in Winlator settings (before that the pen did nothing in SAI). The whole pad maps 1 to 1 to SAI. The pad's shape doesn't match the phone screen's, in ibisPaint too | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmb3yujlo1t/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmzgr3cehhc/) |

### Does not work yet

| Device and pen | Android | SAI build | Result | Reports |
|---|---|---|---|---|
| Any device whose processor isn't ARM: Intel or AMD (x86), such as a Surface or another PC with Googlebook OS or Android-x86 |  |  | SAI doesn't start: the Box64 inside Pen is built for ARM processors. Tried by a user on a Microsoft Surface Pro 7 with Googlebook OS. Pen pressure works there in Krita, so the pen itself is fine | [1](https://x.com/osakanataro2) |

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

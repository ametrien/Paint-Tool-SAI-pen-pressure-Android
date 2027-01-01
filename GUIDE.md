# Pen: the guide

[← Pen](README.md) · [Guide](GUIDE.md) · [FAQ](FAQ.md) · [Devices](DEVICES.md) · [For developers](DEVELOPERS.md)

<sub>[Русский](README.ru.md) · [中文](README.zh-CN.md) · [日本語](README.ja.md): the most important parts</sub>

Everything Pen can do and how to set it up. New here? Start with the [quick start](README.md#first-time-quick-start).

▶ **[Watch the demo on YouTube](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**:
[0:00](https://www.youtube.com/watch?v=5Gq2pFAc1_M) Pen's screen (still called SAI Pen in the video) ·
[1:41](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=101s) starting PaintTool SAI Ver.2 ·
[2:12](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=132s) some gestures ·
[2:32](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=152s) a new canvas

[First day](#good-to-know-on-the-first-day) ·
[Screen by screen](#pen-screen-by-screen) ·
[Where your drawings are](#where-your-drawings-are--how-drives-work) ·
[Gestures](#gestures-and-keyboard) ·
[On-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt) ·
[Palm rejection](#palm-rejection) ·
[Timelapse](#timelapse) ·
[Brushes](#your-brushes-textures-and-presets) ·
[Licence](#your-sai-licence) ·
[What's new](#whats-new)

## Good to know on the first day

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
   on top of SAI, with the tabs **Gestures**, **On-screen keys**, **Cores**, **Palm**, **Pen**, **Windows** and
   **Faster ink** (the picture shows an older version with three), and your drawing stays as it is. Four fingers always do this. You can also give the job to another gesture under Gestures,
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
   - **Language:** **Pen** itself in English, Japanese, Russian or Simplified Chinese (it
     follows the device), and **SAI**'s menus in **English** or **Japanese**. SAI Ver.2 only comes in these two,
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
     - **Cores SAI2 sees:** pick the one marked **(recommended)**, this device's fast cores.
     - **Screen drawing:** **Front buffer** is a trade-off. The ink comes much sooner: in the
       test below, about 30 ms from pen to ink instead of about 110 ms. But the screen can lag
       and glitch elsewhere: bits of the picture stay for a moment when you drag something, move
       a window or scroll through a list. How much you notice depends on the device: on some it
       is barely there, on others it is very visible. While you draw it should not bother you
       much.

       I use the front buffer myself and prefer it, glitches and all. You may not, and that's
       fine: if it bothers you, go back to **Standard**.

     Leave **Fast cores** as it is. Both changes take effect the next time SAI starts.

     <img src="docs/images/readme/start-speed.png" width="100%" alt="Pen's settings Screen drawing, set to Front buffer, and Cores SAI2 sees, set to 2, this device's fast cores (recommended), with a bar for each of the device's 8 cores">

     <img src="docs/images/readme/front-buffer-latency.webp" width="100%" alt="A pen drawing a zigzag, filmed at 240 fps and slowed down 4 times. Left, Standard: the line follows the pen about 110 ms late. Right, Front buffer: about 30 ms late">

     *The ink, filmed at 240 fps and slowed down 4×. Left: **Standard**, about 110 ms from pen
     to ink. Right: **Front buffer**, about 30 ms.*

     <img src="docs/images/readme/front-buffer-leftovers.webp" width="100%" alt="SAI's Open window dragged across the screen with the front buffer: copies of its parts are left behind for a moment and some pieces flicker in colour">

     *The other side, with the front buffer: dragging SAI's Open window leaves bits of it behind
     for a moment. Drawing doesn't look like this.*

   - **More > Start screen > Show a drawing before opening it:** on at first, so a tap on a drawing
     opens its page, with its statistics, its timelapse if there is one, and **Open in SAI2**.
     Turn it off to open drawings in SAI at once.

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
[your own brushes](#your-brushes-textures-and-presets) below.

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
   [the FAQ](FAQ.md#i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one).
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

## Pen, screen by screen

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
Both export to CSV. **Recaps**, under **Stats**, sum up a month, a year or any days you pick, and every
1 January a recap of your year opens by itself. All of it stays on your device.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-stats.png" width="100%" alt="Drawing time by day, by hour, by weekday, and a calendar of the year"></a><br>
<sub>Full size: <a href="docs/images/readme/stats-month.png">month</a> · <a href="docs/images/readme/stats-hours.png">hours</a> · <a href="docs/images/readme/stats-weekdays.png">weekdays</a> · <a href="docs/images/readme/stats-calendar.png">calendar</a></sub></p>

### References and 3D poses

Tap **Ref** over SAI for a small window beside your drawing (since 0.7.2):

- **A picture:** paste it, drop it from another app, pick it from Downloads, or use **Share > Pen: reference** in
  another app. Pictures are kept in **Documents/SAI Drawings/References**. Blur it, make it black and white, show its
  values, flip it or make it see-through.
- **The pipette:** tap it, then a colour in the picture, and SAI gets that colour (since 0.7.6).
- **A 3D body:** tap **3D** for a woman or a man. Drag a part with the pen, or start from a ready pose, and set the
  view, lens and light. **3D poses** on Pen's start screen saves poses before you start SAI. Your own `.glb` models
  can be turned and lit, but not posed.

### Fonts and portrait

- **Your own fonts** in SAI's Text tool: tap **Fonts** on Pen's start screen and add `.ttf` files, then start SAI again.
- **SAI in portrait:** choose it under **Change SAI2…**. While SAI runs, hold four fingers still, open the **Windows**
  tab and tap **Turn SAI2 to portrait**: SAI closes, asks to save first, and starts again turned.

### Settings to know

Set how hard the pen has to press, SAI's language, and check the gestures.

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-settings.png" width="100%" alt="Pen pressure, SAI's language, the gestures cheat sheet and where drawings go"></a><br>
<sub>Full size: <a href="docs/images/readme/start-pen-pressure.png">pen pressure</a> · <a href="docs/images/readme/start-language.png">language</a> · <a href="docs/images/readme/gestures-cheat-sheet.png">cheat sheet</a> · <a href="docs/images/readme/drives-cheat-sheet.png">drives</a></sub></p>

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
- **Open a drawing** from `F:\`, from SAI's **Recent** list, or tap one under **Drawings** on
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
| Four fingers held still for a moment | Pen's settings, right over SAI |

**Change what a gesture does** (since 0.4.32): **Gestures** on Pen's start screen, or hold four fingers still over SAI. The taps above, the pen's side button (touching or in the air) and its
eraser end can each be a click, the keyboard, the on-screen keys, the menu or a key such as Ctrl+Z.
The pen's eraser end draws like the tip until you set it: give *Pen's eraser end* the key E, the eraser's key in SAI.
A few more are free to set: two- and three-finger double taps, one finger held still, and a swipe
in from the left or right edge. Only the four-finger tap stays as it is.
To let a finger's tap click on the canvas as well, as up to 0.7.7, turn on *Finger taps click on the
canvas* there, under *Resting hand and taps*.

**If zooming, moving or rotating with two fingers is slow or does nothing** (since 0.7.6): under
**Gestures**, *Two fingers: zoom, move, rotate* has other ways to do each of them, and a speed. They
work right away, with SAI open. The ones with SAI's hand are experimental: save often. If one helps,
please [tell me](https://www.ametrien.dev/bug-report) which one and which tablet you have. What to try
first if zooming lags: see the [FAQ](FAQ.md#pen-fingers-and-keyboard), *Zooming with two fingers works badly or not at all*.

A **Bluetooth keyboard** works for all of SAI's shortcuts (see the [FAQ](FAQ.md#pen-fingers-and-keyboard)).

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
- **Names** (0.7.0), under **Shortcut names**: call Ctrl+Z "Undo" once, and every button with those keys shows
  it. **Aa** on the open keys switches between keys, names or both. The keys can be small, medium or large, and a
  group can be a row or a column.
- **Hold a button to repeat it** (0.7.0), such as Undo, or `[` and `]` for the brush size.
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
- **🌐** opens the tablet's own keyboard, for other languages. Hold it for the list of keyboards.

## Palm rejection

**Always on, nothing to set:** a hand resting on the glass never interrupts a stroke. While the pen
draws, a palm or finger that lands is ignored.

If your palm moves the cursor or clicks while the pen is **not** drawing, turn on the extra checks
under **Palm**, on Pen's screen or over SAI (hold four fingers still). Each works on its own:

- **Ignore touches Android marks as a palm.** Uses the device's own palm detection.
- **Ignore fingers while the pen is near, and a moment after.** A slider sets how long, from 0.05 to 0.5 s. Gestures still work once the pen is away,
  but zooming right after a stroke gets harder: I keep this one off (see the [FAQ](FAQ.md#pen-fingers-and-keyboard)).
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
  the timelapse tool for SAI on Windows and Linux (see [Licences](DEVELOPERS.md#licences)).

</details>

## Your brushes, textures and presets

SAI keeps brushes, textures, tools and presets in
**Documents/SYSTEMAX Software Development/SAIv2/settings** on the device, the same place as on
Windows. They stay when you uninstall Pen. **Brushes** on Pen's screen shows what SAI has,
with **Add textures and brush shapes**, **Bring my settings from a PC**, **Save all my settings as a zip** (a
backup, or to take them to another device) and **Open the folder**.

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
A new certificate for the device's System ID is all it takes, with the licence you already have.
You don't buy SAI again: [SYSTEMAX's terms](https://www.systemax.jp/en/sai/purchase/purchase.php) say one
licence covers all of your own PCs, as long as only you use it, and each one needs its own certificate.
(Seen in January 2027. Their page is what counts, if they change it.)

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

## What's new

<details>
<summary>0.4.19 to 0.7.9</summary>

Made in my free time, together with the
[macOS version](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix). After the
first release on Reddit, these came thanks to your comments and reports. Thank you, everyone!

- **0.4.19:** palm rejection switches, two-finger rotation of the canvas.
- **0.4.20:** no more full-size dot at the start of a stroke with pens that have no hover.
- **0.4.21, 0.4.22:** SAI's brushes, textures and presets in the device's Documents, and adding
  brush packs and textures on SAI Pen's screen.
- **0.4.23, 0.4.26:** drawings go to Documents/SAI Drawings, drive F: in SAI's save dialog,
  and they show up right away in the Files app.
- **0.4.24, 0.4.27:** Bluetooth keyboards work in SAI, also Tab and Shift+Tab.
- **0.4.25, 0.4.27:** drawing statistics, with their own window and a CSV file.
- **0.4.27:** SAI stays open when you switch apps, a sharper screen, a redesigned SAI Pen screen.
- **0.4.28:** on-screen keys for SAI without a keyboard (Ctrl, Ctrl+Z, Enter and your own).
- **0.4.29:** less lag: the front buffer and one frame per refresh of the display
  (Settings, *Screen drawing*); a check of whether the device is ready to draw; the 32-bit SAI
  is recognised; *Change SAI…* lists every SAI on the device.
- **0.4.30:** the new button window of the on-screen keys can be read; *Screen drawing* is
  *Standard* by default, the front buffer is yours to try.
- **0.4.31:** the timelapse keeps the whole drawing: no more lost frames in long sessions, and
  a new SAI start no longer mixes into an older video. One video per drawing, every session of
  it in order, in the new *My timelapses* window.
- **0.4.32:** choose what each finger and pen gesture does (*Gestures* on SAI Pen's screen, or
  hold four fingers still over SAI), for example a two-finger tap to undo.
- **0.4.33:** SAI in Japanese (日本語) or English, by default as the device, and Japanese,
  Chinese and Korean text instead of boxes (*Language* on SAI Pen's screen). SAI opens full
  screen every time.
- **0.4.34:** bring all your settings from a PC in one go, and browse SAI's brushes, textures,
  shapes and tool sets with previews (*Brushes and textures* on SAI Pen's screen). *About SAI
  Pen*: your gestures as set and where drawings go. Discard a timelapse without a video. SAI
  uses less of the processor, and a warning when battery saver or heat slows it down.
- **0.4.35:** less lag: SAI sees only as many processors as the device has fast cores, so every
  piece of a stroke runs on a fast one (*Processors SAI sees* on SAI Pen's screen, with the
  device's cores drawn as bars).
- **0.4.36:** a Bluetooth S Pen (Galaxy S24 Ultra and older Ultras, most Tab S6 to S10) undoes
  with one press of its button away from the screen and redoes with two, through Samsung's
  [Air actions](#bluetooth-s-pen-undo-and-redo-from-the-air).
- **0.4.37:** [choose which brushes and textures SAI lists](#choose-which-ones-sai-lists), so a
  big collection doesn't make its lists thousands long; brush samples follow pen pressure (a
  line, an S-curve or a heart), and *Try it* draws with a tool right on its page.
- **0.4.38:** better [palm rejection](#palm-rejection): no stray lines from the palm to the pen,
  and a palm resting on the glass no longer picks colours or leaves dots; a two-finger tap no
  longer leaves a dot; steadier two-finger zoom, scroll and turn. *Processors SAI sees* shows
  each core's strength (the fastest is 100%).
- **0.5.0:** your recent drawings on SAI Pen's screen; *All drawings* to search, sort, swipe
  through, share and delete them, with their timelapses; time spent on each drawing. The
  timelapse is made while you draw, has no stripes from fills or the eraser, and finds its
  drawing by how it looks even after a rename. A *Pen pressure* slider for a lighter touch.
  SD cards and USB drives as H: and on in SAI. *Try it* draws a line, S-curve or heart with
  every brush, texture and shape. A red *Exit SAI* key, and less processor use while idle.
- **0.5.1:** the timelapse records the drawing you are drawing on, also with a reference picture
  open as a second document, and knows each drawing by its file: open it again and the new
  session joins its timelapse. Statistics by day for each drawing, with *Export CSV*. Every
  brush, texture and shape previews with a line, S-curve or heart. Loading tips follow your
  gestures. The timelapse is still experimental: ⚠ by its name.
- **0.5.2:** SAI Pen's screen says why SAI closed when it didn't close by itself, and what
  helps. *Report a problem* gathers the device and settings for you to copy, never the
  licence. A drawing's time follows its file through *Save As*, a rename or a move, and a
  wrong timelapse can be unlinked by hand. Ctrl+C and Ctrl+V among the first on-screen keys,
  up to 12 keys. New loading tips: where Settings is and which drive in SAI is which folder.
  [SAI Pen's keyboard](#sai-pens-keyboard) floats over SAI in the keys' colour, with ⌨ among
  the first keys. ⚙ on the keys opens their settings right over SAI, with Cancel and Done. The
  three-finger hold is a gesture you can change.
- **0.5.3:** a swipe in the recent apps and SAI crashing are told as such, and *Report a
  problem* lists the last crashes. Minimizing SAI no longer crashes SAI Pen: SAI comes right
  back, and **⤢ Bring SAI back** puts its window to the whole screen again. Tab among the first
  on-screen keys, up to 14, in the order you drag them to. *All timelapses* under *All
  drawings*.
- **0.5.4:** when SAI uses every core it may use for 10 seconds (180% on a device where it
  uses 2), SAI Pen lets it onto all the cores so it can still answer, and says so: save and
  restart SAI. A [meter over SAI](#drawing-in-sai) shows how busy its cores are, in a Cores tab of
  the settings over SAI. *Report a problem* lists SAI's processor use a few times per session.
  *All timelapses* opens at once and fills in as it reads.
- **0.5.5:** [groups of on-screen keys](#on-screen-keys-ctrl-ctrlz-ctrlt) of your own, each
  floating over SAI by itself (Tab alone, Ctrl+Z and Ctrl+Y, Ctrl+C and Ctrl+V…), and the **⌨**
  as a button of its own; an eye in the keys' settings shows or hides each of them. *Starting
  SAI* waits until SAI has really finished loading, then fades into SAI. With the front buffer,
  far less of the brush circle is left behind on slower graphics chips.
- **0.5.6:** *Pen pressure*, right under *Language*: presets, a curve and a pad to try your pen
  on, with *Softness* first as before. An eye for the keys' dot alone, a ⚙ of their own that
  opens SAI Pen's settings over SAI, and *Open SAI Pen's settings* on any gesture. SAI's Text
  tool can use the tablet's fonts. After an update, a short *What's new* (again with a tap on
  the version at the bottom of SAI Pen's screen).
- **0.5.7:** A drawing's page shows the picture saved next to it (name.png by name.sai2) and
  shares it or the timelapse. Time per drawing also counts drawings on other drives. If one part
  of SAI keeps a core busy while the pen rests (how SAI froze before), SAI gets every core and
  keeps answering. No black screen after screen off and on, or when leaving SAI.
- **0.5.8:** Japanese, Chinese and Korean from the tablet's keyboard: the word you pick in the
  keyboard's bar is typed into SAI (the Text tool, file names). Japanese in the Text tool needs
  SAI Alpha.2026.11.20 or newer and a Japanese font from its list.
- **0.6.0:** A new start screen: Start beside your newest drawings, and twelve buttons that each
  open one page (Drawings, Brushes, Timelapse, Stats, Pen, Speed, Keys…). Previews of the newest
  timelapses, brushes and textures, a week's bars on Stats. Timelapses keep Japanese and other
  names. A 🌐 key on SAI Pen's keyboard opens the tablet's keyboard. Fingers count again 0.5 s
  after the pen leaves (was 1.5 s).
- **0.6.1:** Typing from the tablet's keyboard shows in SAI letter by letter again, in every
  language (Japanese words too, as you build them). The day names under the Stats bars are no
  longer cut off with a bigger font.
- **0.6.2:** SAI Pen in Japanese and Russian. It follows the tablet's language, or pick one
  on the Language page (or in Android's settings for the app). The Language page is three short
  rows now: SAI Pen, SAI, and the font for Japanese text.
- **0.6.3:** A mouse's wheel goes to SAI as on Windows again (zoom, scrolling panels, your own
  Ctrl/Shift/Alt+wheel), or set each wheel row yourself on the Pen page. A game controller
  (such as an 8BitDo Micro) as a shortcut remote: give its buttons keys or actions, nothing changes
  until you do. A second pen button gets its own rows. Palm: a slider for how long fingers are
  ignored after the pen, also in the settings over SAI. The Stats week shows hours and minutes.
- **0.6.4:** If you ticked SAI's option to reverse the wheel's zoom, a switch under Pen, Mouse
  wheel keeps the pinch the right way round. All twelve buttons of the start screen show at once.
- **0.6.5:** Closing SAI without a black flash: the grey "SAI closed" screen fades into SAI Pen's.
  Speed shows SAI's recovery data and lets you clear it by hand when closing SAI gets slow. Brushes
  can save all of SAI's settings as one zip. SAI's loading screen stays in SAI Pen's language.
- **0.6.6:** Controller and mouse wheel are marked experimental. A controller button can hold
  Shift, Ctrl or Alt alone, the D-pad works on more pads, and analog L2/R2 reach their rows. A
  smooth-scrolling mouse wheel works.
- **0.6.7:** Recaps of your drawing: every 1 January a recap of your year opens by itself (time,
  strokes, your top drawings on a podium, awards, everything you drew on), and Stats can make one
  for any days. Small pictures of your drawings are kept only if you say yes, on the device only.
  All drawings can be sorted by strokes and by time.
- **0.6.8:** The pen pressure settings over SAI, to change them without closing SAI: a Pen tab in
  the settings over SAI (four fingers held still), and a small panel that floats over the canvas
  with the curve, every slider and the presets in sight; the curve follows your pen as you draw. SAI Pen in Simplified Chinese. Recap
  awards show each drawing's picture, and recaps, Stats and Brushes no longer wait while timelapse
  videos are being made. Drawings with the same name keep their own time.
- **0.7.0:** On-screen keys with names: name what each shortcut is for once (Ctrl+Z is Undo)
  and every button with those keys shows it, in every group; the buttons show the keys, the
  names or both, switched with Aa on the open keys. Hold a button to repeat it, symbols for
  names, small, medium or large keys, and groups as a row or a column.
- **0.7.1:** The app is renamed to just **Pen** (former development name: SAI Pen). Bug fixes only, no new
  features: the pen draws again on drawing tablets with their own pen (Huion Kamvas Slate 11,
  [#16](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/16)), and SAI should
  no longer stay deaf to the pen and taps after it starts
  ([#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14)). An opt-in
  Stroke start wait for tablets whose strokes start with a dot, and more detail in Report a problem.
- **0.7.2:** A reference window over SAI (the Ref button): a picture beside your drawing with blur,
  black and white, values and flip, or a 3D body to pose, with a 3D poses page to set up and save
  poses. Your own fonts in SAI's Text tool
  ([#20](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/20)). SAI in
  portrait, chosen under Change SAI or turned while SAI runs. A Help button, where Report a problem
  asks what's wrong and checks your pen, keyboard or controller first. Pen notices a pen that comes
  as pen + mouse and offers the fix
  ([#17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17)). Fixes: the
  eraser end's Gestures row works, SAI's questions hidden behind its window come to the front.
- **0.7.3:** SAI2's UI size, under Start SAI2: new installs start at 150%. Exit and *Pen: licence and settings* let SAI
  ask about unsaved drawings first. Drawings shows previews of SAI's .psd files and a drawing's
  canvas size. If SAI stops answering, Pen offers Close SAI, and Report a problem says where SAI got
  stuck. To try if zooming lags ([#15](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/15)): a Screen sharpness of 1200 and an experimental smoother
  two-finger move. Pen tilt, as far as SAI has it: only half of it, in a few brushes, which turn to
  the side your pen leans. Fixes: a likely cause of SAI freezing ([#12](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/12), [#21](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/21)), SAI staying frozen after an
  app switch, and a possible fix for SAI ignoring taps ([#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14), [#18](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/18)).
- **0.7.4:** SAI's Open window comes up much faster when a folder has hundreds of drawings: with 235
  of them on a Galaxy Tab S6 Lite, about 3 seconds instead of 16. Fix: a damaged file among SAI's
  thumbnails made SAI say "Internal state incoherence has occurred" there.
- **0.7.5:** SAI starts much faster: on a Galaxy Tab S6 Lite in about 8 seconds instead of 24. The ink
  follows the pen more closely (*Faster ink*, under Speed, can be turned off), and zooming with two
  fingers is smoother. The fix for SAI freezing is now part of Box64.
- **0.7.6:** choose how two fingers zoom, move and rotate the canvas, and how fast (*Gestures*), if
  the standard way lags on your tablet. A pipette in the reference window gives SAI a colour from
  your picture, and pictures are easier to add: several at once, from Downloads, or with *Share*.
- **0.7.7:** Pen says when your SAI2 is too old or its pen setting is wrong, and when you downloaded a
  newer SAI2: one tap changes to it, and your settings can be saved as a zip first, now with the
  brushes you hid in Pen. Zoom, move and rotate with two fingers while your other hand rests on the
  screen. Pen finds SAI2 faster, above all after a restart of the tablet. Winlator's option to
  download add-ons (Box64, Turnip, DXVK, VKD3D, WineD3D, controller profiles) is disabled.
- **0.7.8:** fixed: a tap with a finger, or a hand that brushes the screen, left a dot on the canvas.
  Fingers still press SAI2's buttons and menus.
- **0.7.9:** rotating the canvas with two fingers starts more easily, and the canvas turns as far as
  your fingers do. You can go between zoom, move and rotate without lifting your fingers. How easily
  each one starts can be set (*Gestures*), and *Feel: As up to 0.7.8* brings back how it was before.

</details>

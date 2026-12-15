<div align="center">

# Nothing Colorizer

**An Xposed module that paints Nothing OS 4 in your accent colour.**

[![Русский](https://img.shields.io/badge/🇷🇺_Русский-README.ru.md-1f6feb?style=for-the-badge)](README.ru.md)
[![Android 16](https://img.shields.io/badge/Android-16-3ddc84?style=for-the-badge&logo=android&logoColor=white)](#requirements)
[![Vector](https://img.shields.io/badge/Vector%20%2F%20LSPosed-module-8b5cf6?style=for-the-badge)](#requirements)
[![License: MIT](https://img.shields.io/badge/License-MIT-f0c674?style=for-the-badge)](LICENSE)

<img src="docs/img/app.png" width="24%" alt="Nothing Colorizer Elements screen in English with the Global colour panel" /> <img src="docs/img/shade.png" width="24%" alt="Quick settings tinted with the accent" /> <img src="docs/img/volume.png" width="13%" alt="Volume panel tinted with the accent" />

*The Elements screen — one accent for every element — then the shade and the volume panel.*

<img src="docs/img/home.png" width="30%" alt="App drawer with folder dot covers tinted by the accent and a custom notification dot" /> <img src="docs/img/lockscreen.jpg" width="30%" alt="Lockscreen clock, date and status bar tinted with the accent" />

*Folder covers and notification dots on the home screen, then the lockscreen.*

</div>

> [!WARNING]
> **Verified on exactly one device.** Everything here was built and checked on a single
> Nothing Phone (1) — model `A001`, Nothing OS 4 (`B4.1-261028-1604`), Android 16, owner
> profile. It hooks SystemUI and Nothing Launcher internals, which are proprietary and
> change between Nothing OS builds. On another phone or another build it may do nothing,
> or tint the wrong elements. Keep a way to disable the module before you rely on it.

> [!NOTE]
> This is a personal, test-grade project. It is not on Google Play, it is not a theme
> engine, and it does not touch the wallpaper, photos or album artwork in widgets.

## What it is

Nothing OS already publishes a system accent that Iconify (or any Monet-style colour
source) can set. The accent reaches app icons, but many system surfaces keep their own
hard-coded colours: the battery glyph while charging, the volume panel, the quick-settings
header, widget text, notification dots, the Bluetooth tile container. **Nothing Colorizer**
hooks those surfaces and repaints the *foreground* colours with the accent — text, icons,
slider fills, dot matrices — while leaving backgrounds, photos, artwork and gradients
alone.

<table>
<tr><th>Element</th><th>What happens</th></tr>
<tr><td>Status bar and shade</td><td>Icons, shade clock and date, battery percentage, active tiles, brightness and volume fills; state colours (red errors, power-save yellow) stay</td></tr>
<tr><td>Battery glyph (status bar and panel)</td><td>Palette replaced where the ROM applies it, including the charging state</td></tr>
<tr><td>Volume panel</td><td>Slider fill, icons, selected ringer background</td></tr>
<tr><td>Bluetooth tile</td><td>Container becomes a slightly darker step of the same accent</td></tr>
<tr><td>Nothing widgets</td><td>Date, weather, clocks, pedometer figure, calendar, screen-time dots</td></tr>
<tr><td>Notification dots</td><td>App and folder dots follow their own row in the app</td></tr>
<tr><td>Lockscreen</td><td>Clock, date, unlock hint, fingerprint messages, charging label, scanning dots</td></tr>
</table>

## Requirements

| | |
|---|---|
| Device | Nothing Phone (1) on Nothing OS 4 — the only device this was tested on |
| Android | 16 (`minSdk 36`), owner user profile |
| Framework | [Vector](https://github.com/JingMatrix/Vector) (libxposed) or LSPosed, module enabled |
| Scope | `com.android.systemui` **and** `com.nothing.launcher` |
| Colour source | [Iconify](https://github.com/F-i-x/Iconify) in BASIC mode, or any system palette (Monet / ColorBlendr) |
| Language | Follows the system language: English and Russian are both translated (per-app language is supported too) |
| Build | JDK 17, Android SDK 36, Gradle 8.14 |

## Installation

1. Build the APK or download it from the [Releases](https://github.com/saneclacibos19/NothingColorizer/releases) page.
2. Install it and enable the module in Vector / LSPosed.
3. In the module's scope list tick **System UI** and **Nothing Launcher**.
4. Restart SystemUI and the Launcher once (Vector's *reboot* for those processes, or
   reboot the phone). Group colours are read when a process starts.
5. Open **Nothing Colorizer**, pick colours, press **Save and apply** — the app restarts only
   the processes it affected.

> [!IMPORTANT]
> Do not enable ColorBlendr's auto-apply at the same time as another palette writer, and
> do not clear the Launcher's data.

## Usage

The app has one screen: **Elements**.

```
Save and apply
Tint elements            [switch]
── Global tint ───────────────────────────────────
● All elements at once
  One colour and saturation for every element that has no own colour
── Lockscreen ────────────────────────────────────
  Clock · Date · Fingerprint ring · Fingerprint messages · Unlock hint · Padlock · Scanning dots · Alarm · Charging
── Home screen ───────────────────────────────────
  App icons · Folder dot covers · Emoji covers · Notification dots · Gesture bar
── Quick settings ────────────────────────────────
  Active tiles · Header · Status bar · Battery · Brightness · Volume
── Widgets ───────────────────────────────────────
  Clocks · Weather · Photo · Calendar · Steps · Battery · Music · News · Compass · Recorder · Screen time
Hide the work profile badge        [switch]
```

**Hide the work profile badge** is the only switch at the bottom: it is not a colour and keeps
working with tinting off. The launcher stops drawing the work profile badge on its apps; instant
and cloned app badges stay.

**Status bar icons follow the background.** An own colour is not used unchanged on both light and
dark screens: the hue stays, the luminance is bounded to a legible band, like Android tones. The
accent and theme families already arrive per background, and the status bar clock follows the
same rule.

Every row opens the same three choices:

- **Choose a theme colour** — the Android theme families as a list of colour circles:
  primary, secondary, tertiary, neutral 1 and neutral 2, plus the live Iconify / system
  accent. The element is painted with that family, so the accent stops being the only option;
- **Own colour** — HSV and HEX editor with a saturation slider, stored as `#rrggbb`;
- **Do not repaint** — keep the stock colour.

**All elements at once** is a shortcut: one colour and one saturation for everything that
still follows the global mode; a theme family chosen there reaches every row that has no
colour of its own. Rows with their own colour keep it, so the panel works as a "repaint
everything, then fine-tune" switch.

**Collections** sit above the global colour: each card shows the collection's colour and
name, and loads it into the draft. **Create a collection** opens the same screen with
**Save collection** at the bottom, asks for a name and stores the current settings; a
long-press puts a small ✕ on every card's corner and deletes after confirmation. The gear in the
top-right corner keeps a draft reset, a backup export/import (one file with the current
element settings and every collection) and **Check for updates**. The app also checks
GitHub Releases on launch and updates itself: silently via root when available, otherwise
through the system package installer.

Press **Save and apply**. The app writes the snapshot and signals only the affected
process, which restarts itself with the new settings.

## How it works

The module runs inside SystemUI and the Launcher and intercepts the points where colours
actually reach the screen:

- `Resources.getColor` / `getColorStateList` / `TypedArray.getColor` for resource-driven
  colours, matched by resource name and only when the stock value is a light neutral;
- `BatteryLayersDrawable.updateColorProfile` for the battery palette, because the status
  bar never calls `setColors` on this ROM;
- `ImageView` draw paths and widget view trees for colours that are painted from code,
  including animation-list frames (`PorterDuffColorFilter` with `SRC_IN`);
- `LockIcon`, `DarkIconDispatcher`, `DualToneHandler`, `TintIconManager` for system bars
  and the lockscreen.

Neutrality matters: Nothing themes tint their "white" warm (`#feeee4`, `#ffeee4`). A
chroma allowance of 32 accepts those while still rejecting saturated state colours, so
red errors and the power-save yellow stay meaningful. Accents selected in the app are
replaced, never blended.

Nothing here writes to the system palette, so the module needs no
`WRITE_SECURE_SETTINGS`.

## What was actually verified

Measured from real screenshots on the test device, after the last build:

| Surface | Before | After |
|---|---|---|
| Quick-settings header, date | `#feeee4` | `#ffdcc5` |
| Status bar icons | `#feeee4` | `#ffdcc5` |
| Battery glyph (charging) | `#1db159` | `#ffdcc5` |
| Volume slider fill | `#ffeee4` | `#f5d5c1` |
| Date widget "5" | `#feeee4` | `#ffdcc5` |
| Weather text | `#feeee4` | `#ffdcc5` |
| Pedometer walking figure | `#feeee4` | `#ffdcc5` |
| Bluetooth tile container | `#ffede3` | `#e5c6b1` on `#ffdcc5` |

Build, `lintDebug`, 16 host Java test suites, 18 Python tests and five on-device
instrumentation suites pass.

### Known gaps

- **Lockscreen padlock.** A colour row exists, but the glyph still renders white on this
  ROM: `LockIcon` does not drive its colour. The row currently has no visible effect.
- **One device only.** No light-theme pass, no second Nothing OS build, no long-run CPU or
  battery measurement.
- **Warm-theme heuristic.** The chroma allowance is tuned for Iconify's warm neutrals; a
  theme with a strong tint may tint more or less than expected.

## Building

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug
bash test.sh                     # 16 host Java suites, no device needed
```

Device instrumentation (optional, needs the phone):

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e mode widget_scope \
  dev.astra.nothingaccenticons.test/dev.astra.nothingaccenticons.SettingsInstrument
```

## Project layout

```
app/src/main/java/dev/astra/nothingaccenticons/
  IconTintModule.java      module entry, launcher resource hooks
  StatusBarTint.java       status bar, battery palette, two-tone icons
  QuickSettingsTint.java   tiles, header, volume, brightness, Bluetooth tile
  WidgetViews.java         widget view trees, paints, animation frames
  WidgetTint.java          neutrality rules and colour maths
  ColorSettings.java       settings snapshot, groups, widgets
  MainActivity.java        the Elements screen
  LockPadlockTint.java     lockscreen padlock (see known gaps)
tests/                     host Java suites and device checks
releases/                  device reports and packaged APKs
```

## Credits

Built on the shoulders of: [libxposed](https://github.com/libxposed) / Vector,
[Iconify](https://github.com/F-i-x/Iconify), and the Nothing OS SystemUI itself, which
this module is reverse-engineered against.

## License

[MIT](LICENSE). Nothing OS, Nothing Widgets and their resources belong to Nothing
Technology Ltd. This project ships no proprietary assets.

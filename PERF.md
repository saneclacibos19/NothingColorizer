# Performance notes

## Widget appearance — 0.8.0

Only a screen-time PointsProgressView draw reads its two role Paints and the
configured progress color through pre-resolved fields, adjusts RGB, then restores
the Paint colors in finally. Cached circle references stay valid. No circle-list
traversal, offscreen layer, bitmap filtering, added invalidation, polling or service
is introduced. Settings are still a process-start snapshot; explicit save sends
the existing per-user apply event. This is a code-path constraint, not a measured
CPU/GPU/battery improvement. Long-run measurements have not been performed.

The remaining sections are historical reports for earlier versions.

# Conservative optimization — 0.3.1

Baseline: `releases/baseline-before-optimization/NothingAccentIcons-0.3.0.apk`.
Its matching sources are saved alongside it. Do not delete this rollback point.

## Scope

Only `QuickSettingsTint.java` changes at runtime:

- Unrelated light resources no longer generate diagnostic messages or timestamp-map
  entries. Successful tint events are logged once per name, not every 30 seconds.
- TypedArray hooks return before reading the resource ID for colors and state lists
  that the old implementation already left unchanged.
- Resource lists, theme accent lookup, brightness layers, hook installation,
  deoptimization, and stateful-color preservation remain unchanged.
- Icon and widget implementation files are byte-identical to the baseline sources.

No measured boot-time, frame-rate, CPU, or memory improvement is claimed. Device
verification after restarting SystemUI is still required. Host tests and lint do
not establish visual equivalence or faster boot.

## Rejected for this slice

A new resource-name cache was removed before installation: its benefit was not
measured, and it added mutable state and synchronization. Do not reintroduce it
without profiling. Do not remove drawing hooks or deoptimization as cleanup:
previous attempts broke widget rendering.

## 0.3.2 — news line reflection

Baseline: `releases/baseline-0.3.1/` contains the APK and runtime sources.

Only the news-line hook changes: `LineData.paint` is resolved and made accessible
once per installed drawLine hook, rather than once per tinted line draw. The
callback still reads the current Paint and color for each line and restores the
original color in the same finally block. No palette, Paint, view, or bitmap is
cached by this change. The captured Field lives as long as its hook.

For N eligible line draws, the field lookup/accessibility setup count changes
from N to 1 per installed hook. This is a removed repeated operation, not a
measurement of frame-rate, boot-time, GPU load, or overall memory savings.

The device log validator now rejects `Widget view tint skipped` from the current
launcher PID, including when a successful tint event precedes the error. A
regression test failed before this validator fix and passed afterward.

No working hook, deoptimization, resource whitelist, or drawing path was removed.

Verification: Java policy tests, 8 Python tests, assembleDebug and lintDebug pass.
The installed 0.3.2 launcher passed `verify-device.py --graphic lv_news` with
`Widget graphic applied: lv_news; cached line paint` from PID 28555 and no
reported widget-tint error in that capture. The later screenshot showed the icon
page, not the news widget; visual equivalence of news is not claimed from it.
SystemUI was not restarted for this launcher-only change; its captured logs still
contain diagnostic messages from the previously loaded module implementation.

## Compact volume slider

The device's NothingSystemUI APK uses `volume_slider_color` for the fill in
`volume_row_seekbar_progress.xml`: neutral1_50 at night, neutral1_800 by day.
The resource whitelist now maps this color and `volume_select_bg_color` to
`system_accent1_50`. XML resolves these aliases before the existing TypedArray
hooks see them, so the resource entry alone only changed the media row, whose
tint is explicitly updated by the firmware (confirmed by the user's screenshot).

Lifecycle hooks handle XML-created shapes: after `initRow` for initial rows,
after `setupSeekbar` for replacement drawables, and after `initDialog` for the
selected ringer background and compact icons. The first attempt only hooked
`setupSeekbar`; the user's later screenshots proved initial non-media rows still
stayed white. The actual `initRow` path is now covered too.

The selected ringer's scalar `volume_drawer_icon_color` is accented; inactive
drawer buttons retain their XML tint. A hook after `updateVolumeRowTintH` updates
only the row icon on stock state changes: accent when collapsed or active and
enabled, stock grey when expanded and inactive/disabled. Color-warning red and
stateful row tints are preserved. Reflection fields are resolved at installation;
callbacks examine only the specific row or fixed dialog controls, never the tree.
Only light neutral fills change; dark daytime fills and later stock super-volume
red tint/animations remain untouched. No timers, drawing callbacks, caches, or
background work are added. CPU and battery impact have not been measured.

Verification: five Java policy suites (including collapsed/expanded row-icon
transitions and warning-red preservation), eight Python tests, assembleDebug and
lintDebug pass. Visual verification requires loading this APK into a new
SystemUI process; the existing host tests do not exercise Android resource hooks.

## Shade header text after reopening

The device APK's `ShadeHeaderController.updateNTFontStyle` posts separate clock
and date `setTextAppearance` calls. `BatteryMeterView.lambda$addPercentView$1`
likewise reapplies the QS battery style after the percent view's color was set.
Their XML color aliases bypass the existing exact-resource whitelist and can
restore neutral white after the controller's accent color update.

One `TextView.setTextAppearance(Context, int)` hook corrects neutral text only for
the three exact SystemUI styles `TextAppearance.QS.Status.NT_CLOCK`, `NT_DATE`
and `NT_BATTERY`. The Android 16 AOSP implementation confirms the one-argument
overload delegates here. Unrelated styles, stateful colors, transparent text and
semantic warning colors are left alone. Equal colors do not trigger another
setTextColor. The callback runs on style changes, not on drawing, layout, scrolling
or animation frames; there are no added timers, posted tasks, caches or broad
deoptimization. The hook still adds overhead to SystemUI text-style changes;
CPU and battery impact have not been measured.

The new style-scope tests failed before the policy was implemented and now pass.
All five Java suites, eight Python tests, assembleDebug and lintDebug pass.
Visual verification of repeated shade close/open and full expansion is pending
after restarting SystemUI with the new APK. Volume code is unchanged by this fix.

## 0.4.1 — measured, conservative widget changes

Baseline: `releases/baseline-0.4.0-before-safe-optimization/`. The APK was pulled
from the connected device and matches the last local debug APK byte-for-byte
(SHA-256 `55340fe16193dec7f64cf5da990e2ccc6fb5dbd9027aabca49a6e1ec253bad8e`).
The older releases/NothingAccentIcons-0.4.0.apk is different; do not use it as
the reference for this experiment. Matching sources and checksums are archived.

### Scope and lifecycle

Only WidgetViews changes among the existing runtime classes. The new
LastColorValue helper retains one replacement filter per tracked original
PorterDuff filter or live Lottie Paint, replacing it when the requested ARGB
color changes. Owner tables have weak keys; values/factories do not reference
their owner, View, Bitmap or Context. There is no palette history or bitmap
cache added. A slot is synchronized to publish color/value together; factories
are stored once, not recreated by a capturing lambda on every get.

This trades a small amount of retained metadata/filter memory per live owner
for fewer temporary Java/native filter objects. It is not a demonstrated
reduction in whole-process PSS. If the firmware recreates the original filter
object each frame, its per-owner cache cannot eliminate that source allocation.

DrawMethodLookup uses Android's ClassValue for successful and absent declared
onDraw methods. It avoids repeated reflection/NoSuchMethodException on layouts
and attachments without a global strong-key class cache. Core Canvas is the
only captured parameter type. New classes/loaders are distinct keys.

Graphic report names have their own set; repeated checks no longer construct
`"graphic:" + name`. Existing message text and first-report semantics remain.
inspectTree also checks widget membership once rather than twice per node;
the full traversal is deliberately retained.

**Dynamic:** all clock/TextView, news, ImageView, custom widget, Paint and Lottie
draw hooks remain installed, with the same original calls and finally blocks.
Palette colors are still read from the current context. Each tick/frame still
runs; only reusable filter objects and fixed method metadata are reused.
Stock Lottie color-filter animations/non-null filters are still excluded.

**Static:** existing drawable tint guards remain; no new first-frame-only flag
is introduced. No AnimationDrawable frame traversal is removed, since replacing
or changing frames must remain correct without a separate invalidation design.

**Unchanged:** IconTintModule, ForegroundTint, WidgetTint, QuickSettingsTint,
StatusBarTint, StatusBarColors, VolumeColors, resources, manifest, scope,
deoptimization, battery state logic, and SystemUI hooks. No dependencies,
services, timers, permanent instrumentation or new application processes added.

### Android checks and measurements

`tests/run-device-filter-check.sh` compiles a small standalone dex and runs it
in a temporary shell app_process on the connected device, then deletes that
test zip. It does not restart/disable the launcher/SystemUI or install a test
service. The test code is outside app/src and is not packaged in the module.

Both real LightingColorFilter and PorterDuffColorFilter paths drew 360 software
frames each across three palette transitions, with exact pixel checks on every
draw and original-filter restoration. Each path created three replacement
filters, not 360. Class lookup tests also ran on Android, including absent
methods, inheritance and newly encountered widget classes.

CPU time measured with Debug.threadCpuTimeNanos; five warm-up pairs and nine
measured pairs, alternating baseline/candidate order. Median [minimum, maximum],
microseconds per batch on the connected CMF Phone 2 Pro:

| Work | Baseline | Candidate |
|---|---:|---:|
| 10,000 2×2 software draws, Lighting filter | 14273 [13813,16269] | 9479 [9361,9887] |
| 10,000 2×2 software draws, PorterDuff filter | 13901 [13644,14488] | 9431 [9330,9546] |
| 10,000 declared onDraw lookups, method exists | 1319 [1297,1329] | 170 [102,195] |
| 10,000 declared onDraw lookups, method absent | 37520 [37417,38760] | 101 [98,104] |
| 100,000 repeated diagnostic-key checks | 10034 [9948,11602] | 1252 [1243,1264] |

The filter candidate includes a synchronized weak-owner-table lookup and
synchronized last-color slot. These are isolated software-rendering/metadata
microbenchmarks, not injected Xposed callback timing, hardware GPU timing,
whole-app frame rate, RAM reduction or battery measurements. They demonstrate
a gain outside sample spread for the work changed, not a 30% phone speedup.
Full controlled module-off / baseline / candidate UI traces remain pending.

Host verification: seven Java suites, eight Python tests; assembleDebug and
lintDebug pass. Tests cover repeated ticks, independent cache owners, changing
back to an old palette without retaining color history, failed-factory recovery
and concurrent publication. No checks were disabled.

The per-view diagnostic-name cache considered during this slice was removed
before installation: it added weak-map lookups and retained metadata without
an isolated measurement. Resource-name caches, battery Proxy changes, removal
of draw hooks and changes to deoptimization are deferred, not silently shipped.

### Installation and functional spot check

0.4.1 (versionCode 15) was installed successfully and only user 0's launcher was
restarted. The new launcher PID was 16249; SystemUI was intentionally not restarted.
A home-screen capture showed accented app icons/calendar. The owner then
confirmed clocks and animated widgets continue updating without losing color.
A second capture showed both analog clocks, red semantic hands/marks, the
animated walking figure, weather, photo tint, music note and sound graphic in
the expected colors. This is not a long-run test, a news-widget check, or an
installed ColorBlendr palette-change test. No module log entries were available
from the new launcher PID in the queried logcat stream, so no log-based hook
coverage or crash-free guarantee is claimed from that capture.

A mutation check changed the color comparison only in a temporary copy of
LastColorValue; LastColorValueTest failed on repeated-frame reuse as expected.
The production source was not altered by the mutation test.

Published APK: `releases/NothingAccentIcons-0.4.1.apk`, SHA-256
`5bb1657b32d2ae870c64fbadf66b38e168b49dda502c3a0be0edf2b1a179a0f4`.
Raw isolated-device results: `releases/NothingAccentIcons-0.4.1-device-check.txt`.
The installed baseline/archive checksums were checked again after installation.

## 0.4.2 / 0.4.3 — folder covers

Installed launcher's decompiled CoverView.updateValue replaces the built-in
symbol tint after obtaining its drawable. The picker uses a separate stateful
nt_custom_image_color list. 0.4.2 overrides only that exact resource list and
retints the compound drawable after updateValue for 19 known built-in covers.
The owner confirmed the symbols work, then requested emoji covers as well.
0.4.3 also sets the text color for CoverView's non-custom, nonempty text path.
The launcher uses this path for emoji; no bitmap/background tint is applied.

No draw hooks, timers, services, traversal caches or dependencies were added.
Existing widget optimizations and SystemUI/battery code were not changed.
The new hook runs when stock code binds/measures a cover; it does not itself
schedule updates. Android Drawable.mutate isolates symbol tint state.
Both picker states intentionally use the accent; other stateful lists retain
the previous guard. After launcher updates, the named class/method may change;
installation failure is logged separately and does not disable existing hooks.

0.4.3 installed successfully; only Nothing Launcher restarted. Before/after
screenshots showed a white globe emoji in 0.4.2 and an accented globe in 0.4.3,
with its dark circular background preserved. Seven Java suites, eight Python
tests, assembleDebug and lintDebug passed. Policy tests were added before the
implementation and failed to compile until the corresponding methods existed.
No new device performance benchmark, exhaustive emoji check, or installed
palette-transition check was performed for this change. Existing 0.4.1 APK
and its checksum remain intact for rollback.

## Application 0.5.x and 0.6.0 candidate

Added one immutable ColorSettings snapshot per hooked process, read once via
libxposed remote preferences at startup. Group selection/ARGB lookup in existing
callbacks is in-memory; no preference polling or per-frame Binder/disk access.
Disabled groups bypass our coloring (some hook families are not installed).
Changing group modes requires target-process restart to restore stock objects.

The app uses native views and an on-demand single worker whose thread expires
after three idle seconds. There is no app service, periodic task, timer or
idle animation. libxposed service 101.0.0 is the only added runtime dependency;
102.0.0 required SDK 37, so no SDK/AAR check was weakened to use it.

Native seed/style application uses WRITE_SECURE_SETTINGS granted explicitly
over ADB. Only the fixed theme_customization_overlay_packages key is changed;
other JSON fields are preserved. A private journal permits guarded rollback;
external changes are not blindly overwritten. Manual shade overlays still
require su and are not verified on this device. No ColorBlendr state/overlay
is disabled by this app. Import is capped at 32 KiB, typed/allowlisted, and
never executes commands from imported content.

0.5.1 instrumentation proved that successful settings readback was not enough:
system_accent1_100 remained ffb5f1bc after a blue seed. SystemUI logs received
the new seed but skipped overlay creation. Its dump had mIsMonetEnabled=false
and mColorScheme=null. Test cleanup restored the original setting. 0.5.2 adds
a narrow NativePaletteTint hook: temporarily permit the existing native engine
only for our marked theme and its next rollback. The owner confirmed manual
color application now works. The automated post-hook roundtrip is still pending.

For the owner's mixed red/green status-bar screenshot, 0.6.0 keeps original
dispatcher endpoints rather than retaining an initial accent. A single native
ComponentCallbacks configuration event refreshes existing DualToneHandlers and
dispatchers on the main thread. Weak owner maps do not retain their targets;
there is no new drawing callback or periodic invalidation. The shared resource
replacement for light_mode_icon_color_single_tone was removed to avoid passing
already-tinted colors as another component's stock input. This is a source-level
fix with host coverage, not yet a verified screenshot/power claim.

0.6.0 also makes built-in preset confirmation apply native seed/style and
publish group settings, with a clear partial-success error if Vector fails.
Presets use live system accent rather than a fixed previous theme color.
Native UI, color samples and three tabs were added at the owner's request.
Eleven host Java suites, eight Python tests, assembleDebug,
assembleDebugAndroidTest and lintDebug pass. ADB disconnected before 0.6.0 could
be installed or visually checked. Last installed candidate is 0.5.2.

The local ProtectedPermissions lint exception is deliberate, not a global
suppression: AOSP declares WRITE_SECURE_SETTINGS as signature|privileged|
development|role|installer. The development bit permits adb pm grant; the app
checks the actual grant before writing. Source:
https://github.com/aosp-mirror/platform_frameworks_base/blob/master/core/res/AndroidManifest.xml

No controlled whole-device CPU/GPU/PSS or battery comparison was performed for
these app changes. Full ColorBlendr parity remains on tasks/application-plan.md.

### 0.6.1 runtime follow-up

ADB reconnected; 0.6.0 UI was installed and viewed. Process start timestamps
confirmed the first mixed screenshot still used pre-update SystemUI. After its
restart, initial color matched, but another palette change exposed that
ComponentCallbacks alone did not run on the asset-path-only update.

New sequence instrumentation reproduced this: Android became ffd8e2ff while
the existing dispatcher remained fff6d9ff. Cleanup restored the pre-test theme
and journal, not the oldest user theme. 0.6.1 subscribes once to the protected
OVERLAY_CHANGED broadcast for package:android and refreshes through the same
native event-driven path. It does not poll or add a permanent service.

Widget resource/literal paths now use the attached host Application for the
current system accent, rather than RemoteViews' local wallpaper palette. The
Application is captured once after attach; no per-frame context traversal or
preference I/O is added. Existing clocks/animations/drawing callbacks remain.

The same device sequence test passed after 0.6.1 was installed and both target
processes restarted. Android and dispatcher matched ffd8e2ff during the test;
independent lookup/dump after cleanup both reported ffefdbff. The home capture
showed coherent purple status, icons, folder emoji, calendar, weather, graphics
and photo tint. The owner confirmed everything works. Raw summary is in
releases/NothingAccentIcons-0.6.1-device-check.txt. Long-run memory, GPU and
battery behavior and all widget types are still not exhaustively measured.

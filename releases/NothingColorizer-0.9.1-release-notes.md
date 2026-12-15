# 0.9.1 — auto-update, adaptive status bar, work badge

## What's new

**Updates from GitHub.** Settings now has **Check for updates**. The app also checks GitHub
Releases on launch, compares the numeric version and downloads the non-debug APK of a newer
release. With root it installs silently via `pm install -r`; without root it opens the
system package installer (asking for install permission when needed).

**Status bar and shade adapt to light/dark.** Every status bar and shade colour keeps its
hue but stays inside a legible luminance band (0.45 on dark, 0.08 on light). The shade's
own status bar row and header clock pick the tone by the current light/dark mode.

**Hide the work profile badge.** A switch at the bottom of the Elements screen makes the
launcher skip the work-profile badge drawable; it works with the master switch off and
restarts only the launcher.

## Install

- `NothingColorizer-0.9.1.apk` — normal build, signed with the same debug key as earlier
  releases, so it installs over 0.8.8;
- `NothingColorizer-0.9.1-debug.apk` — debug build.

Checksums: `NothingColorizer-0.9.1.SHA256SUMS`. After updating the module, restart SystemUI
and Launcher once.

## Checks

`test.sh` (21 host suites), `assembleDebug`, `assembleRelease`, `lintDebug`. The debug APK
was installed on the test phone; the manual update check reported that no update was
available (latest GitHub release at the time was 0.8.8). Not verified: downloading and
installing a real newer release, silent root install, system installer fallback.

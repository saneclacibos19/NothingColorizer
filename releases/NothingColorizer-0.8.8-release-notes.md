# 0.8.8 — theme colours, collections, backup

## What's new

**Theme colour per element.** Every element row opens "Choose a theme colour": primary,
secondary, tertiary, neutral 1, neutral 2 and the live Iconify/system accent, each with its
colour circle. A choice made in "All elements at once" reaches every row that has no colour
of its own, and those rows show the followed colour and name instead of "accent".

**Shade.** Tiles, the page indicator, the footer and the brightness/volume fills no longer
depend on the source colour being a light neutral, so they follow the chosen colour on a
tinted palette. The shade clock, date and battery percentage are repainted too, behind the
"Shade header" and "Battery" rows.

**Dot-matrix widgets.** The theme's white (`#d6ddf8`) is no longer rejected by the neutrality
test, so the screen-time, battery and date dots follow the accent again.

**Collections.** Saved collections appear above the global colour as cards with their colour
and name; tapping one loads it into the draft. "Create a collection" opens the same screen
with "Save collection" at the bottom and asks for a name; a matching name overwrites the
collection. A long press puts a small white cross in a thin ring on every card, and the
cross deletes after confirmation.

**Settings.** Three cards with one-line explanations: reset element settings, export and
import. One backup file holds the current element settings and every collection; import
fills the draft and adds the collections. Older collection-only files are still accepted.

**English.** The screens were already translated; the validation messages of the model
classes are now bilingual as well, so the English UI no longer shows Russian errors.

## Install

Two APKs:

- `NothingColorizer-0.8.8.apk` — regular build, signed with the debug key like the previous
  releases, so it installs over 0.8.7;
- `NothingColorizer-0.8.8-debug.apk` — debug build.

Checksums: `NothingColorizer-0.8.8.SHA256SUMS`. After updating the module, restart SystemUI
and the Launcher once.

## Verified on the phone

Nothing Phone (1), Nothing OS 4 (`B4.1-261028-1604`), Android 16: theme roles (app icons,
notification dots, dot-matrix widgets, status bar, shade clock/date/battery percentage,
tiles, fills), collections (create, load, delete), backup (settings and collection
round-trip, old format, foreign file rejected). Details in
`NothingColorizer-0.8.8-device-check.txt`.

Checks: 20 host suites (`test.sh`), `assembleDebug`, `assembleRelease`,
`assembleDebugAndroidTest`, `lintDebug`.

Not verified: the SAF file picker flow for export/import, the screen-time widget on the home
screen (not added), the day theme.

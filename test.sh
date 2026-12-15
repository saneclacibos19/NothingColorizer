#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/tests
"${JAVA_HOME:?Set JAVA_HOME to a JDK}/bin/javac" -d build/tests \
    app/src/main/java/dev/astra/nothingaccenticons/ForegroundTint.java \
    app/src/main/java/dev/astra/nothingaccenticons/WidgetTint.java \
    app/src/main/java/dev/astra/nothingaccenticons/StatusBarColors.java \
    app/src/main/java/dev/astra/nothingaccenticons/VolumeColors.java \
    app/src/main/java/dev/astra/nothingaccenticons/LastColorValue.java \
    app/src/main/java/dev/astra/nothingaccenticons/DrawMethodLookup.java \
    app/src/main/java/dev/astra/nothingaccenticons/LockscreenClockState.java tests/LockscreenClockStateTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/Messages.java \
    app/src/main/java/dev/astra/nothingaccenticons/ColorSettings.java \
    app/src/main/java/dev/astra/nothingaccenticons/PaletteSource.java tests/PaletteSourceTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/NativePaletteGuard.java tests/NativePaletteGuardTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/PaletteRoles.java tests/PaletteRolesTest.java \
    app/src/debug/java/dev/astra/nothingaccenticons/ThemeProbeCommand.java tests/ThemeProbeCommandTest.java \
    app/src/debug/java/dev/astra/nothingaccenticons/PaletteProbeRequest.java tests/PaletteProbeRequestTest.java \
    tests/ColorSettingsTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/PaletteCommands.java tests/PaletteCommandsTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/StatusBarPalette.java tests/StatusBarPaletteTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/ColorPreset.java tests/ColorPresetTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/WidgetKinds.java tests/WidgetKindsTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/PointsColors.java tests/PointsColorsTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/ApplyTargets.java app/src/main/java/dev/astra/nothingaccenticons/ApplyToken.java tests/ApplyTargetsTest.java \
    app/src/main/java/dev/astra/nothingaccenticons/UpdateVersion.java tests/UpdateVersionTest.java \
    tests/ForegroundTintTest.java tests/ColorResourceTest.java tests/WidgetTintTest.java tests/StatusBarColorsTest.java tests/VolumeColorsTest.java tests/LastColorValueTest.java tests/DrawMethodLookupTest.java
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ForegroundTintTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ColorResourceTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.WidgetTintTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.StatusBarColorsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.VolumeColorsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.LastColorValueTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.DrawMethodLookupTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.LockscreenClockStateTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ColorSettingsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.PaletteSourceTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.NativePaletteGuardTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.PaletteRolesTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.PaletteCommandsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.StatusBarPaletteTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ColorPresetTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.WidgetKindsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ApplyTargetsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.UpdateVersionTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.PointsColorsTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.ThemeProbeCommandTest
"$JAVA_HOME/bin/java" -cp build/tests dev.astra.nothingaccenticons.PaletteProbeRequestTest

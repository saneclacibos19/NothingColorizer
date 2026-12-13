#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="${JAVA_HOME:?Set JAVA_HOME to a JDK}/bin:$PATH"
sdk="${ANDROID_HOME:?Set ANDROID_HOME to Android SDK}"
adb="${ADB:-adb}"
out="build/device-settings-check"
remote="/data/local/tmp/nothing-accent-settings-check-$$.zip"
mkdir -p "$out/classes"
javac --release 17 -cp "$sdk/platforms/android-36/android.jar" -d "$out/classes" \
    app/src/main/java/dev/astra/nothingaccenticons/Messages.java \
    app/src/main/java/dev/astra/nothingaccenticons/ColorSettings.java \
    app/src/main/java/dev/astra/nothingaccenticons/PointsColors.java \
    app/src/main/java/dev/astra/nothingaccenticons/WidgetKinds.java \
    app/src/main/java/dev/astra/nothingaccenticons/WidgetTint.java \
    app/src/main/java/dev/astra/nothingaccenticons/PaletteCommands.java \
    app/src/main/java/dev/astra/nothingaccenticons/PaletteController.java \
    app/src/main/java/dev/astra/nothingaccenticons/SettingsDocument.java \
    tests/SettingsDocumentDeviceTest.java
jar --create --file "$out/classes.jar" -C "$out/classes" .
"$sdk/build-tools/36.0.0/d8" --min-api 36 --lib "$sdk/platforms/android-36/android.jar" \
    --output "$out/check.zip" "$out/classes.jar"
trap '"$adb" shell rm -f "$remote" >/dev/null 2>&1 || true' EXIT
"$adb" push "$out/check.zip" "$remote"
"$adb" shell "CLASSPATH=$remote app_process /system/bin dev.astra.nothingaccenticons.SettingsDocumentDeviceTest"

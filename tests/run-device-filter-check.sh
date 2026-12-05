#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export PATH="${JAVA_HOME:?Set JAVA_HOME to a JDK}/bin:$PATH"
sdk="${ANDROID_HOME:?Set ANDROID_HOME to Android SDK}"
adb="${ADB:-adb}"
out="build/device-filter-check"
remote="/data/local/tmp/nothing-accent-filter-check-$$.zip"
mkdir -p "$out/classes"
javac --release 17 -cp "$sdk/platforms/android-36/android.jar" -d "$out/classes" \
    app/src/main/java/dev/astra/nothingaccenticons/LastColorValue.java \
    app/src/main/java/dev/astra/nothingaccenticons/DrawMethodLookup.java \
    tests/DrawMethodLookupTest.java \
    tests/FilterReuseDeviceTest.java
jar --create --file "$out/classes.jar" -C "$out/classes" .
"$sdk/build-tools/36.0.0/d8" --min-api 36 --lib "$sdk/platforms/android-36/android.jar" \
    --output "$out/check.zip" "$out/classes.jar"
trap '"$adb" shell rm -f "$remote" >/dev/null 2>&1 || true' EXIT
"$adb" push "$out/check.zip" "$remote"
"$adb" shell "CLASSPATH=$remote app_process /system/bin dev.astra.nothingaccenticons.FilterReuseDeviceTest"

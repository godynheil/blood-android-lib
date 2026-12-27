#!/bin/sh
# Maintainer build for all three shells from one Blood package.
# Run from lib/blood-checksum (Git Bash on Windows).
# Prereqs: blood on PATH, ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle wrapper in android/.
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

# Android: cdylib -> jniLibs -> AAR. This is the only deliverable.
blood build shared_core --emit cdylib --target android-arm64 -o libshared_core.so
mkdir -p android/sharedlib/src/main/jniLibs/arm64-v8a
cp libshared_core.so android/sharedlib/src/main/jniLibs/arm64-v8a/libshared_core.so
(cd android && ./gradlew :sharedlib:assembleRelease)

# Test oracles only (Android-only decision in PLAN.md): the same package
# built for the desktop and for Wasm, so a checksum computed anywhere
# can be cross-checked. Needs host clang.exe / BLOOD_CC and wasm-ld.
# A failure here does not block the Android AAR above.
if [ -n "${ORACLES:-}" ]; then
    blood build shared_core.main --emit exe -o desktop/shared_core
    blood build shared_core.checksum_export --emit cdylib --target wasm32 -o wasm/shared_core.wasm
    echo "built oracles: desktop/shared_core, wasm/shared_core.wasm"
fi

echo "built: android/sharedlib/build/outputs/aar/sharedlib-release.aar"

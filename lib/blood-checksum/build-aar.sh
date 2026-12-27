#!/bin/sh
# Maintainer build: Blood cdylib -> jniLibs -> AAR.
# Run from lib/blood-checksum (Git Bash on Windows).
# Prereqs: blood on PATH, ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle wrapper in android/.
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

# 1. Build the native library once. This is the only place `blood` runs.
blood build shared_core --emit cdylib --target android-arm64 -o libshared_core.so

# 2. Stage it where the library module looks for native libraries. Gradle
#    packs everything under jniLibs into the AAR as jni/arm64-v8a/.
mkdir -p android/sharedlib/src/main/jniLibs/arm64-v8a
cp libshared_core.so android/sharedlib/src/main/jniLibs/arm64-v8a/libshared_core.so

# 3. Assemble the AAR. Output: android/sharedlib/build/outputs/aar/sharedlib-release.aar
cd android
./gradlew :sharedlib:assembleRelease

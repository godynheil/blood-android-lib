#!/bin/sh
# Maintainer build: Kotlin-only library -> AAR. No Blood cdylib, so no
# `blood` invocation and no jniLibs staging. Run from lib/blood-platform
# (Git Bash on Windows).
# Prereqs: ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle wrapper in android/.
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

cd android
./gradlew :platform-lib:assembleRelease

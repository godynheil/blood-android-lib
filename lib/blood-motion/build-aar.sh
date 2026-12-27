#!/bin/sh
# Maintainer build: Blood cdylib -> jniLibs -> AAR. Run from lib/blood-motion
# (Git Bash on Windows).
# Prereqs: blood on PATH, ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle
# wrapper in android/ (which also includes :corelib from ../blood-core).
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

# 1. Build the native library once. This is the only place `blood` runs.
blood build blood_motion --emit cdylib --target android-arm64 -o libmotion.so

# 2. Stage it where the library module looks for native libraries.
mkdir -p android/motionlib/src/main/jniLibs/arm64-v8a
cp libmotion.so android/motionlib/src/main/jniLibs/arm64-v8a/libmotion.so

# 3. Assemble the AAR. Output: android/motionlib/build/outputs/aar/motionlib-release.aar
cd android
./gradlew :motionlib:assembleRelease

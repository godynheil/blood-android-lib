#!/bin/sh
# Builds the Blood cdylib for android-arm64 and packages it into the Kotlin app's APK.
# Run from apps/blood-parser (Git Bash on Windows).
# Prereqs: blood on PATH, ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle wrapper in android/.
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

blood build parser_jni --emit cdylib --target android-arm64 -o libparser_jni.so

mkdir -p android/app/src/main/jniLibs/arm64-v8a
cp libparser_jni.so android/app/src/main/jniLibs/arm64-v8a/libparser_jni.so

cd android
./gradlew assembleDebug

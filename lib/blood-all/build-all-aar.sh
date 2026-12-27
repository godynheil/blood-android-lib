#!/bin/sh
# Maintainer build: three Blood cdylibs -> one jniLibs -> one combined AAR.
# Run from lib/blood-all (Git Bash on Windows).
# Prereqs: blood on PATH, ANDROID_NDK_HOME (or ANDROID_HOME) set, Gradle wrapper in android/.
set -euo pipefail

if [ ! -f android/gradlew ]; then
    echo "error: android/gradlew missing - run 'gradle wrapper' in android/ once (or open the folder in Android Studio)" >&2
    exit 1
fi

# 1. Build each native library in its own package directory. This is the
#    only place `blood` runs; blood-all has no package.blood of its own,
#    so the builds must run where each package.blood lives.
(cd ../blood-hello && blood build hello_jni --emit cdylib --target android-arm64 -o libhello_jni.so)
(cd ../blood-parser && blood build parser_jni --emit cdylib --target android-arm64 -o libparser_jni.so)
(cd ../blood-checksum && blood build shared_core --emit cdylib --target android-arm64 -o libshared_core.so)

# 2. Stage all three where the combined library module looks for native
#    libraries. Gradle packs everything under jniLibs into the AAR as
#    jni/arm64-v8a/, so the consumer never sees the .so files.
mkdir -p android/alllib/src/main/jniLibs/arm64-v8a
cp ../blood-hello/libhello_jni.so ../blood-parser/libparser_jni.so ../blood-checksum/libshared_core.so \
   android/alllib/src/main/jniLibs/arm64-v8a/

# 3. Assemble the combined AAR.
#    Output: android/alllib/build/outputs/aar/blood-all-release.aar
cd android
./gradlew :alllib:assembleRelease

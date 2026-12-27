# blood-core SDK (AAR)

The shared entry point for the Blood SDK family: SDK initialization,
capability detection, native-library loading, and the common error
shape every facade maps its status codes into.

**Status: Kotlin only, no native code.** This module has no Blood
package and no `.so`. It is the contract the native modules inherit,
not a wrapper around one. `ph.quisto.bloodlib:core:0.1.0`.

## What it provides

- `BloodCore.initialize()` — idempotent, returns `true` only on the first call.
- `BloodCore.capabilities()` — `supportedAbi` (`arm64-v8a` present),
  `sdkAtLeastMinimum` (API 28+), `nativeSupported`, `sdkInt`, `abis`.
- `BloodCore.loadNative(name)` — loads a library once; returns `true`
  only when this call performed the load.
- `BloodError` — `Ok`, `TooShort`, `BadFormat`, `Oversized`, `Trap`,
  `UnsupportedDevice`, `NativeLoad`, plus `fromCode(code)` mapping the
  shared status codes.
- `BloodCore.trapCode()` — a placeholder returning `0L` until the
  `blood-jni` module ships the real `blood_last_trap_code()` symbol.

## Layout

```text
lib/blood-core/
├── README.md
├── build-aar.sh              # maintainer: ./gradlew :corelib:assembleRelease
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes only :corelib
│   └── corelib/
│       ├── build.gradle.kts  # com.android.library; Kotlin only, no jni.srcDirs
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/core/{BloodCore,BloodError}.kt
└── consumer/                 # proof app: depends only on :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:core:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/core/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-core
./build-aar.sh                 # assembleRelease -> corelib-release.aar
```

Output: `android/corelib/build/outputs/aar/corelib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `version`, `firstInit`, `secondInit`, `nativeSupported`,
`sdkInt`, and `abis`. A native module that depends on `:corelib` can call
`BloodCore.loadNative` instead of declaring `System.loadLibrary` itself.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

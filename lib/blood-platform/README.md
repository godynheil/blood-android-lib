# blood-platform SDK (AAR)

Device and OS capability policy for the Blood SDK family: the
arm64-only / API 28+ gate as a decision a caller can act on, plus a
thin lifecycle adapter that initializes `blood-core` and enters the
runtime for each activity.

**Status: Kotlin only, no native code.** This module has no Blood
package and no `.so`. It depends on `blood-core` (detection) and
`blood-runtime` (thread entry). `ph.quisto.bloodlib:platform:0.1.0`.

## What it provides

- `Platform.isNativeSupported()` — `arm64-v8a` present and API 28+.
- `Platform.requireSupported()` — throws
  `Platform.UnsupportedDeviceException` instead of letting a
  `System.loadLibrary` crash do it.
- `Platform.fallback(native, fallback)` — runs the native path when the
  device supports it, otherwise the pure-Kotlin path.
- `Platform.abis()`, `Platform.sdkInt()`, `Platform.model()` — device
  facts for diagnostics.
- `BloodLifecycle.attach(application)` — registers one activity
  lifecycle callback set that initializes `BloodCore` and enters the
  runtime on `onCreate`, leaving it on `onDestroy`. No AndroidX
  Lifecycle dependency.

## Layout

```text
lib/blood-platform/
├── README.md
├── build-aar.sh              # maintainer: ./gradlew :platform-lib:assembleRelease
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :platform-lib, :corelib, :runtime-lib
│   └── platform-lib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib, :runtime-lib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/platform/{Platform,BloodLifecycle}.kt
└── consumer/                 # proof app: depends on the three modules
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:platform:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/platform/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-platform
./build-aar.sh                 # assembleRelease -> platform-lib-release.aar
```

Output: `android/platform-lib/build/outputs/aar/platform-lib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `supported`, `sdk`, `model`, `abis`, `thrown`, and
`picked` (the fallback choice).

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

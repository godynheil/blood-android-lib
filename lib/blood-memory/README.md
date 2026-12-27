# blood-memory SDK (AAR)

Ownership tracking for native handles: one Kotlin owner per native
handle, released exactly once, with double-release and use-after-release
caught before they corrupt the native heap.

**Status: Kotlin only, no native code.** This module has no Blood
package and no `.so`. `ph.quisto.bloodlib:memory:0.1.0`.

## What it provides

- `NativeHandleRegistry.register(id, owner)` — registers a native handle
  and returns a [NativeHandle](android/memory-lib/src/main/java/ph/quisto/bloodlib/memory/NativeHandle.kt)
  that owns it. Registering the same id twice throws.
- `NativeHandle.release()` — releases exactly once; a second call
  returns `false` instead of freeing twice.
- `NativeHandle.requireLive()` — fails fast on use after release.
- `NativeHandleRegistry.liveCount()` / `createdCount()` — for leak
  reporting in tests.

Native allocation itself stays in Blood (`Vec`, `std.bytes.Bytes`); this
module tracks who owns the result.

## Layout

```text
lib/blood-memory/
├── README.md
├── build-aar.sh              # maintainer: ./gradlew :memory-lib:assembleRelease
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes only :memory-lib
│   └── memory-lib/
│       ├── build.gradle.kts  # com.android.library; Kotlin only
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/memory/NativeHandle.kt
└── consumer/                 # proof app: depends only on :memory-lib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:memory:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/memory/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-memory
./build-aar.sh                 # assembleRelease -> memory-lib-release.aar
```

Output: `android/memory-lib/build/outputs/aar/memory-lib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It registers two handles, releases one, and prints
`liveCount`, `createdCount`, and the double-release result.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

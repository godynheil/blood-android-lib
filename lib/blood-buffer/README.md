# blood-buffer SDK (AAR)

Direct buffers for Blood native calls, with the defensive cap the
native modules use when unmarshalling `jbyteArray` handles.

**Status: Kotlin only, no native code.** This module has no Blood
package and no `.so`. `ph.quisto.bloodlib:buffer:0.1.0`.

## What it provides

- `NativeBuffer.toDirect(bytes)` — copies a `ByteArray` into a flipped
  direct `ByteBuffer` backed by native memory.
- `NativeBuffer.allocate(size)` — a zero-filled direct buffer.
- `NativeBuffer.read(buffer, offset, length)` — reads a slice back into
  a new array without moving the buffer's position.
- `NativeBuffer.isDirect(buffer)` — true if the buffer is direct.
- `MAX_ARRAY_BYTES` — 1,048,576, the same cap `blood-parser` and
  `blood-checksum` apply to unmarshalled arrays.

A `ByteArray` arrives in Blood as a `jbyteArray` handle, not a
`(ptr, size_t)` slice, so native modules unmarshal it through a local
`JniCall` vtable service. When Kotlin already holds a direct buffer,
`toDirect` is the way to give native code a real address without a
copy on the other side.

## Layout

```text
lib/blood-buffer/
├── README.md
├── build-aar.sh              # maintainer: ./gradlew :buffer-lib:assembleRelease
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes only :buffer-lib
│   └── buffer-lib/
│       ├── build.gradle.kts  # com.android.library; Kotlin only
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/buffer/NativeBuffer.kt
└── consumer/                 # proof app: depends only on :buffer-lib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:buffer:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/buffer/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-buffer
./build-aar.sh                 # assembleRelease -> buffer-lib-release.aar
```

Output: `android/buffer-lib/build/outputs/aar/buffer-lib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `direct`, `roundTrip`, `allocated direct`, and
`allocated capacity`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

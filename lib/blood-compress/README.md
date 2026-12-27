# blood-compress SDK (AAR)

Deflate round-trips via `std.compress.deflate`, and ZIP entry listing
via the `zip` package, with a local JNI vtable layer for `jbyteArray`
handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (4/4) pass, and the consumer on an arm64
device (arm64 device) printed `input=23 compressed=9 roundTrip=23 bad=-1`.
`ph.quisto.bloodlib:compress:0.1.0`.

## What it provides

- `CompressLib.deflateLength(data)` — compressed size.
- `CompressLib.inflateLength(data)` — decompressed size, or `-1` when
  the input is not valid deflate data.
- `CompressLib.deflateBytes(data)` / `CompressLib.inflateBytes(data)` —
  byte-level round trip, `null` on bad input.
- `CompressLib.zipList(data)` — one entry path per line, or `null`
  when the input is not a valid archive or exceeds the `zip`
  package's safety limits.

`std.compress.deflate` is the only codec the std exposes in v0.0.25:
there is no `std.compress.gzip` and no `zstd` package upstream. ZIP
archives are never extracted to disk; only entry names are listed.

## Layout

```text
lib/blood-compress/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── compress.blood            # deflate + zip exports, local JniCall vtable service
├── package.blood             # deps: zip
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :compresslib and :corelib
│   └── compresslib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/compress/CompressLib.kt
└── consumer/                 # proof app: depends on :compresslib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:compress:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/compress/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio). The `zip` dependency is resolved by `blood pkg add`
and locked in `package.lock`.

```sh
cd lib/blood-compress
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/compresslib/build/outputs/aar/compresslib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `input`, `compressed`, `roundTrip`, and `bad input`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

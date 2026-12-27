# blood-msgpack SDK (AAR)

MessagePack encoding and decoding backed by upstream `pkg/msgpack`,
with a local JNI vtable layer for `jbyteArray` handles. Pure compute:
no networking, no auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check`,
`blood lint` (0 findings), and `blood test --engine vm` (5/5) pass;
the cdylib exports `encodeRecord`, `decodeId`, `readU64Field`, and
`encodeTimestampHex` (verified with `llvm-nm`). The
`:msgpacklib:assembleRelease` AAR publishes to `mavenLocal()` and the
consumer builds from `ph.quisto.bloodlib:msgpack:0.1.0` only. On
an arm64 device the consumer printed
`encoded hex: 82a269642aa46e616d65a3416461`, `decoded id: 42`,
`bad input: -1`, `field id: 42`, `missing field: -1`,
`timestamp hex: d6ff00000000`, `bad timestamp: null`, with no crash
or `UnsatisfiedLinkError`. Coordinate:
`ph.quisto.bloodlib:msgpack:0.1.0`.

## What it provides

- `MsgpackLib.encode(record)` — MessagePack wire bytes for a typed
  `Record` (`{"id":<u64>,"name":"<str>"}`), or `null` when the name is
  not valid UTF-8.
- `MsgpackLib.decodeId(input)` — decodes wire bytes and returns the
  `id` field, or `-1` when the input is malformed.
- `MsgpackLib.readU64Field(input, field)` — reads one `u64` field
  through the upstream `Doc` DOM, or `-1` when it is missing or
  malformed.
- `MsgpackLib.encodeTimestamp(seconds, nanoseconds)` — MessagePack
  Timestamp (ext `-1`) wire bytes, or `null` when `nanoseconds` is
  outside `0..=999_999_999`.

Encode exports return lowercase hex of the wire bytes as a `jstring`
(MessagePack output is binary, not text); the facade converts hex
back to bytes with `hexToBytes`. Malformed input fails with
`msgpack.Error` on the Blood side and maps to `null`/`-1` on the
Kotlin side; it never traps.

## Layout

```text
lib/blood-msgpack/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── msgpack.blood             # upstream pkg/msgpack exports + local JniCall vtable service
├── package.blood             # name "blood_msgpack", dep on upstream msgpack
├── package.lock
├── libmsgpack.so             # built cdylib (committed build artifact)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :msgpacklib and :corelib
│   └── msgpacklib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/msgpack/MsgpackLib.kt
└── consumer/                 # proof app: depends only on the published coordinate
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:msgpack:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/msgpack/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` is already included.

```sh
cd lib/blood-msgpack
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/msgpacklib/build/outputs/aar/msgpacklib-release.aar`.

Publish to `mavenLocal()` (the consumer resolves from there):

```sh
cd android
./gradlew :msgpacklib:assembleRelease :msgpacklib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `encoded hex`, `decoded id`,
`bad input`, `field id`, `missing field`, `timestamp hex`, and
`bad timestamp`. Expected: `822a64a46e616d65a3416461`, `42`, `-1`,
`42`, `-1`, `d6ff00000000`, `null`.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in
Blood code. Traps return zero; the caller checks
`blood_last_trap_code()`.

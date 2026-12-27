# blood-cbor SDK (AAR)

CBOR (RFC 8949) encoding and decoding backed by upstream `pkg/cbor`,
with a local JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` (0 findings) pass, and `blood test --engine vm` passes
7/7. The cdylib exports `encodeRecord`, `decodeId`, `decodeName`, and
`readU64Field`. The consumer on an arm64 device printed
`encoded hex: a2 62 69 64 18 2a 64 6e 61 6d 65 63 41 64 61`,
`decoded: Record(id=42, name=Ada)`, `decoded id: 42`,
`decoded name: Ada`, `bad input: -1`, `field id: 42`, and
`missing field: -1`, with no crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:cbor:0.1.0`.

## What it provides

- `CborLib.encode(record)` — CBOR wire bytes for a typed `Record`
  (`{"id":<u64>,"name":"<str>"}` as a definite two-pair map).
- `CborLib.decode(wire)` — decodes wire bytes into a `Record`, or
  `null` when the input is malformed.
- `CborLib.decodeId(wire)` — decodes and returns the `id` field, or
  `-1` when the input is malformed.
- `CborLib.decodeName(wire)` — decodes and returns the `name` field,
  or `null` when the input is malformed.
- `CborLib.readU64FieldBytes(wire, field)` — streaming `Doc` tape-DOM
  read of one `u64` field, or `-1` when it is missing or malformed.

The wire surface is a fixed `Record` model. Malformed input fails
with `cbor.Error` on the Blood side and maps to `null`/`-1` on the
Kotlin side; it never traps. Pure compute only: no networking, no
auth, no crypto, no TLS.

## Layout

```text
lib/blood-cbor/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── cbor.blood                # pkg/cbor exports + local JniCall vtable service
├── package.blood             # blood_cbor 0.1.0, dep: cbor (allow_ffi)
├── package.lock
└── android/                  # the library module, built on its own
    ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
    ├── settings.gradle.kts   # includes :cborlib and :corelib
    └── cborlib/
        ├── build.gradle.kts  # com.android.library; depends on :corelib
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/cbor/CborLib.kt
└── consumer/                 # proof app: mavenLocal() only, :app included
    ├── build.gradle.kts
    ├── settings.gradle.kts
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:cbor:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/cbor/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-cbor
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/cborlib/build/outputs/aar/cborlib-release.aar`.
Publish to `~/.m2` with `./gradlew :cborlib:publishToMavenLocal` from
`android/`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.cbor.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `encoded hex`, `decoded`,
`decoded id`, `decoded name`, `bad input`, `field id`, and
`missing field`.

## Gates

Arm64 only (`android-arm64`, NDK API 28+), no Gradle plugin, no
auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller
checks `blood_last_trap_code()` on the same thread.

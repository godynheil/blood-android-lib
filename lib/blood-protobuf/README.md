# blood-protobuf SDK (AAR)

Hand-written Protobuf wire codecs over the upstream `proto` package:
`Writer` for encoding, `Reader` for decoding. No schema parser in this
module; codecs are written per message type.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (3/3) pass, and the cdylib exports
`encodeRecord`, `decodeId`, and `decodeName`. The consumer on an arm64 device
printed `wireBytes=7 decoded=Record(id=42, name=Ada) bad=null`.
Coordinate: `ph.quisto.bloodlib:protobuf:0.1.0`.

## What it provides

- `ProtoLib.encode(record)` — encodes a `Record` (`id` field 1,
  `name` field 2) to Protobuf wire bytes.
- `ProtoLib.decode(wire)` — decodes a wire message into a `Record`,
  or `null` when the input is malformed.
- `ProtoLib.decodeId` / `decodeName` — single-field reads.

Unknown fields are skipped. `ByteArray` parameters arrive as
`jbyteArray` handles and are unmarshalled through a local `JniCall`
vtable service.

## Layout

```text
lib/blood-protobuf/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── protobuf.blood            # hand-written Record codec over the proto package
├── package.blood             # deps: proto
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :protolib and :corelib
│   └── protolib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/protobuf/ProtoLib.kt
└── consumer/                 # proof app: depends on :protolib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:protobuf:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/protobuf/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio). The `proto` dependency is resolved by `blood pkg add`
and locked in `package.lock`.

```sh
cd lib/blood-protobuf
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/protolib/build/outputs/aar/protolib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `wire bytes`, `decoded`, and `bad input`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

# blood-json SDK (AAR)

JSON encoding, decoding, pretty-printing, and streaming field reads
backed by `std.json`, with a local JNI vtable layer for `jbyteArray`
handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (5/5) pass, and the cdylib exports
`encodeRecord`, `decodeId`, `prettyPrint`, and `readU64Field`. The consumer
on an arm64 device printed `encoded={"id":42,"name":"Ada"} decoded=42`,
`bad=null`, `field=42`, `missing=-1`.
Coordinate: `ph.quisto.bloodlib:json:0.1.0`.

## What it provides

- `JsonLib.encode(record)` — compact JSON for a typed `Record`.
- `JsonLib.decodeId(input)` — decodes a document and returns its `id`
  field, or `-1` when the input is malformed.
- `JsonLib.prettyPrintText(input)` — two-space pretty-printing, or
  `null` when the input is not valid JSON.
- `JsonLib.readU64FieldText(input, field)` — streaming cursor read of
  one `u64` field, or `-1` when it is missing or malformed.

`std.json` has no generic value type in the pinned compiler, so the
typed surface is a fixed `Record` model. Malformed input fails with
`std.json.Bad` on the Blood side and maps to `null`/`-1` on the Kotlin
side; it never traps.

## Layout

```text
lib/blood-json/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── json.blood                # std.json exports + local JniCall vtable service
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :jsonlib and :corelib
│   └── jsonlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/json/JsonLib.kt
└── consumer/                 # proof app: depends on :jsonlib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:json:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/json/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-json
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/jsonlib/build/outputs/aar/jsonlib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints `encoded`, `decoded id`, `pretty`, `bad input`, `field id`,
and `missing field`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

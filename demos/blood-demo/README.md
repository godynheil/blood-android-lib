# blood-demo

One demo app that consumes all three Blood SDKs. It depends on three
AAR-packaged libraries and never touches a `.so`.

**Status: device-verified on Blood v0.0.25.** The three underlying Blood
packages pass `blood check`, `blood lint`, and `blood test --engine vm`,
their cdylibs build, and the demo printed all five expected values on
an arm64 device (SDK 37, arm64-v8a). The demo builds from Maven coordinates
(`ph.quisto.bloodlib:hello:0.1.0`, `:parser:0.1.0`, `:checksum:0.1.0`)
published to the local Maven repository; no `project(...)` dependency.

## What it does

`MainActivity` calls one method from each facade and prints the results:

| SDK | Facade | Call | Expected |
|---|---|---|---|
| `lib/blood-hello` | `BloodLib.add(20L, 22L)` | arithmetic through JNI | `42` |
| `lib/blood-parser` | `ParserLib.parseHeader(valid, 1024)` | 12-byte wire header check | `0` (OK) |
| `lib/blood-parser` | `ParserLib.parseHeader(short, 1024)` | fewer than 12 bytes | `-1` (TOO_SHORT) |
| `lib/blood-parser` | `ParserLib.parseHeader(badMagic, 1024)` | wrong magic | `-2` (BAD_MAGIC) |
| `lib/blood-checksum` | `SharedCore.checksum("foobar".toByteArray())` | FNV-1a 64-bit | `9625390261332436968` |

## What it does not do

- No `blood` invocation, no `build.sh` / `build-aar.sh`, no `jniLibs/`, no
  `System.loadLibrary`, no `external fun`. All of that lives in the SDKs.
- No UI beyond one `TextView`. This is a wiring proof, not a product screen.

## Layout

```text
demos/blood-demo/
├── README.md
├── build.gradle.kts          # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
├── settings.gradle.kts       # mavenLocal() first; only :app is included
└── app/
    ├── build.gradle.kts      # implementation("ph.quisto.bloodlib:hello:0.1.0") x3
    └── src/main/
        ├── AndroidManifest.xml
        └── java/ph/quisto/bloodlib/demo/MainActivity.kt
```

## Build

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
set; the three AARs published to the local Maven repository first.

```sh
# 1. Publish the three AARs to ~/.m2 (once per clean tree).
cd ../../lib/blood-hello/android   && ./gradlew.bat :bloodlib:publishToMavenLocal
cd ../../lib/blood-parser/android  && ./gradlew.bat :parserlib:publishToMavenLocal
cd ../../lib/blood-checksum/android && ./gradlew.bat :sharedlib:publishToMavenLocal

# 2. Build and install the demo.
cd ../../demos/blood-demo
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`settings.gradle.kts` resolves `ph.quisto.bloodlib:*` from `mavenLocal()`,
so the demo compiles against the published artifacts, not source directories.
The demo code does not change when the artifacts move to a remote repository.

## Caveats

- The two `ByteArray` facades (`ParserLib`, `SharedCore`) pass a `(ptr,
  size_t)` slice on a C-ABI export, not through upstream `pkg/jni`
  (`blood check` refuses the fetched package in v0.0.24). This demo is the
  first place that marshalling gets exercised on a device; if it fails, a
  small C glue layer is the fallback and the demo code stays unchanged.
- The three libraries each call `System.loadLibrary` in their own `init`.
  Loading order does not matter; each library name is distinct
  (`hello_jni`, `parser_jni`, `shared_core`).
- All three libraries target `arm64-v8a` only, minSdk 28. A device without
  `arm64-v8a` in `ro.product.cpu.abilist` cannot load any of them.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

# blood-ansi SDK (AAR)

ANSI/VT control-sequence stripping and counting backed by upstream
`pkg/ansi`, with a local JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (8/8) pass. The cdylib exports
`stripAnsiCodes`, `countSequences`, and `firstSequenceEnd`. The consumer on
the device printed `stripped: red plain green`, `count: 4`,
`first sequence end: 7`, `plain: plain text`, `plain count: 0`,
`plain first sequence end: -1`, with no crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:ansi:0.1.0`.

## What it provides

- `AnsiLib.stripAnsiCodesText(input)` — removes every ANSI/VT control
  sequence (CSI, OSC, DCS/APC, C1 controls) from a string and returns the
  plain text, or `null` when the input is not valid UTF-8 or exceeds the
  1 MiB cap.
- `AnsiLib.countSequencesText(input)` — counts control sequences, or `-1`
  when the input is not valid UTF-8 or exceeds the 1 MiB cap.
- `AnsiLib.firstSequenceEndText(input)` — byte offset just past the first
  control sequence, or `-1` when there is no sequence or the input is
  not valid UTF-8 / exceeds the 1 MiB cap.

The native side uses only `pkg/ansi` entry points: `strip_into`,
`sequence_end`, and `find_control` (with `is_control` in tests). This is
a parse/strip surface, not a terminal renderer: it does not render
colours, spans, or a grid, and it does not claim coloured log rendering.
`pkg/vt` was probed (a `Terminal.new`/`feed_str`/`row_text` scratch test
checked clean) and is deliberately not wired in: it is a full paged
VT500 emulator, and no honest small export surface over it was probed
for JNI. Pure compute only: no networking, no auth, no crypto, no TLS.
Exports return 0 (null `jstring`) or -1 on bad input and never trap.

## Layout

```text
lib/blood-ansi/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── ansi.blood                # pkg/ansi exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libansi.so                # built cdylib (android-arm64)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :ansilib and :corelib
│   └── ansilib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/ansi/AnsiLib.kt
│           └── jniLibs/arm64-v8a/libansi.so
└── consumer/                 # proof app: depends on the published AAR
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:ansi:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/ansi/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; Gradle wrapper in `android/`.

```sh
cd lib/blood-ansi
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/ansilib/build/outputs/aar/ansilib-release.aar`.

Publish to the local Maven repository for the consumer:

```sh
cd android
./gradlew :ansilib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.ansi.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `stripped`, `count`,
`first sequence end`, `plain`, `plain count`, and
`plain first sequence end`.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in
Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

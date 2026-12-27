# blood-binfmt SDK (AAR)

Offline binary inspection backed by upstream `pkg/binfmt`: ELF64 header
and table decoding, `ar` / thin-`ar` archive walking, and DWARF line
tables for resolving crash addresses to source positions. Parse/convert
only; no rendering claims. Pure compute: no networking, no auth, no
crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`,
and `blood test --engine vm` (4/4) pass, and the cdylib exports
`identifyFormat`, `elfEntryPoint`, `countArchiveMembers`, and
`lookupDebugLine`. The consumer on an arm64 device printed
`format: ELF64`, `entry: 4096`, `bad entry: -1`, `ar format: ar`,
`ar members: 0`, `debug line: src/a.blood:10:0`, and `debug miss: null`,
with no crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:binfmt:0.1.0`.

## What it provides

- `BinfmtLib.identifyFormat(input)` — names a buffer by magic bytes:
  `"ELF64"`, `"ar"`, `"thin-ar"`, or `"unknown"` for anything else,
  including truncated input.
- `BinfmtLib.elfEntryPoint(input)` — the ELF64 entry point, or `-1`
  when `input` is not a parseable ELF64 image.
- `BinfmtLib.countArchiveMembers(input)` — the member count of an `ar`
  / thin-`ar` archive, or `-1` when `input` is not a parseable archive.
- `BinfmtLib.lookupDebugLine(section, address)` — resolves `address` in
  a `.debug_line` section to `"path:line:column"`, or `null` when the
  section does not parse or no sequence covers the address. This is the
  offline crash-symbolication lookup for `.so` stack traces.

The Blood side is `binfmt.blood` over upstream `pkg/binfmt`
(`parse_elf64`, `parse_ar`, `parse_debug_line`, `line_for_address`).
Malformed input answers `None` upstream and maps to `null`/`-1` on the
Kotlin side; it never traps. Inputs arrive as a Kotlin `ByteArray`
(`jbyteArray` handle) and are unmarshalled through a local `JniCall`
vtable service with a 1 MiB cap.

## Layout

```text
lib/blood-binfmt/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── binfmt.blood              # binfmt exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libbinfmt.so              # built cdylib (arm64-v8a)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :binfmtlib and :corelib
│   └── binfmtlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/binfmt/BinfmtLib.kt
└── consumer/                 # proof app: depends on :binfmtlib via mavenLocal()
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:binfmt:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/binfmt/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-binfmt
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/binfmtlib/build/outputs/aar/binfmtlib-release.aar`.
Publish with `:binfmtlib:publishToMavenLocal` before building the
consumer, which resolves `ph.quisto.bloodlib:binfmt:0.1.0` from
`mavenLocal()` only.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `format`, `entry`, `bad entry`,
`ar format`, `ar members`, `debug line`, and `debug miss`.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in
Blood code. Traps return zero; the caller checks
`blood_last_trap_code()`.

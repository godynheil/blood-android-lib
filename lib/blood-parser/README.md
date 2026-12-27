# blood-parser SDK (AAR)

Isolation-worthy parsing logic written in Blood, tested with `blood test`,
then shipped to Android as an AAR. The direct `jniLibs` sample under
`apps/blood-parser` is the same parser packaged by hand.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`, and
`blood test --engine vm` (5/5) pass, and
`blood build parser_jni --emit cdylib --target android-arm64` produces
`libparser_jni.so` exporting
`Java_ph_quisto_bloodlib_parser_ParserLib_parseHeader`. The consumer printed
`valid: 0, short: -1, badMagic: -2, oversized: -4` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:parser:0.1.0`.

## Wire format

A packet is a fixed 12-byte header, all little-endian:

| Offset | Field | Bytes |
|---|---|---|
| 0 | magic `0xB1AD` as `u32` | `4` |
| 4 | version `u16` (must be `1`) | `2` |
| 6 | flags `u16` | `2` |
| 8 | payload length `u32` | `4` |

The parser returns one `i64` status code:

- `0` — valid header
- `-1` — too short (fewer than 12 bytes)
- `-2` — bad magic
- `-3` — unsupported version
- `-4` — payload length exceeds the caller-supplied maximum

Only the header is read, never the payload. One export:
`(ptr, size_t) -> i64`, so no string or array marshalling is needed.

## Layout

```text
lib/blood-parser/
├── README.md
├── build-aar.sh               # maintainer: blood build -> .so -> gradlew assembleRelease
├── parser.blood               # parse_header + desktop property tests
├── package.blood
├── android/
│   ├── build.gradle.kts       # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts    # includes only :parserlib
│   └── parserlib/
│       ├── build.gradle.kts  # com.android.library; jni.srcDirs("src/main/jniLibs")
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/parser/ParserLib.kt
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts    # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:parser:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/parser/consumer/MainActivity.kt
```

## How it works

1. `ParserLib.parseHeader` takes a `ByteArray` and a maximum payload length and
   calls one native export. The Kotlin `ByteArray` is passed as a `(ptr,
   size_t)` slice on the C-ABI export, not through upstream `pkg/jni`:
   `blood check` refuses the fetched `pkg/jni` in v0.0.24 (its `from_raw`
   helpers need `std.Unsafe`). The VM tests cover `parse_header_inner` on the
   same bytes. No C glue layer.
2. `parser.blood` exports `parse_header(env, thiz, packet, max_payload) -> i64`
   (the `env`/`thiz` pointers are opaque `u64`s, ignored; the packet is a
   `(ptr, size_t)` slice). It checks the fixed header only. The pure
   `parse_header_inner` does the work, so desktop tests exercise the same
   logic without a `JNIEnv`. `ffi.symbols` in `package.blood` restricts the
   JVM to `Java_ph_quisto_bloodlib_parser_ParserLib_*`.
3. `build-aar.sh` builds the `cdylib` once, stages `libparser_jni.so` under
   `android/parserlib/src/main/jniLibs/arm64-v8a/`, and runs
   `:parserlib:assembleRelease`.
4. The consumer declares `implementation("ph.quisto.bloodlib:parser:0.1.0")` and
   resolves it from `mavenLocal()`. Gradle unpacks the AAR's
   `jni/arm64-v8a/libparser_jni.so` into the APK at build time.

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
set.

```sh
cd lib/blood-parser
blood test --engine vm         # parser tests on the pure inner function
./build-aar.sh                 # .so -> jniLibs -> parserlib-release.aar
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/`, and no `System.loadLibrary` call.
If it builds and prints the four status codes for valid, short, bad-magic, and
oversized packets, the AAR path works end to end.

## Gates

See root `README.md` → Gates. The status codes above are parser results, not trap codes.

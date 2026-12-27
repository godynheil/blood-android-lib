# blood-csv SDK (AAR)

CSV record counting, first-row field counts, cell reads, and TSV-to-CSV
transcoding backed by upstream `pkg/csv`, with a local JNI vtable layer
for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (7/7) pass. The cdylib exports
`countRows`, `firstRowFieldCount`, `readCell`, and `tsvToCsv`. On
an arm64 device (SDK 37, arm64-v8a) the consumer printed `rows: 3`,
`first row fields: 3`, `cell(1,1): Ada`, `bad input: -1`, and
`tsv to csv: id,name` / `42,Ada` / `7,Bob`, with no crash and no
`UnsatisfiedLinkError` in logcat.
Coordinate: `ph.quisto.bloodlib:csv:0.1.0`.

## What it provides

- `CsvLib.countRows(input)` — number of records in CSV input. A quoted
  newline is not a record break; empty input is `0`. Returns `-1` on
  malformed input (unclosed quote, field/row limits).
- `CsvLib.firstRowFieldCount(input)` — field count of the first record,
  or `-1` when there is no first record or the input is malformed.
- `CsvLib.readCell(input, row, column)` — cell at zero-based `row` /
  `column`, with `""` escapes collapsed. Returns `null` when the row
  or column is out of range, the cell is not valid UTF-8, or the input
  is malformed.
- `CsvLib.tsvToCsv(input)` — transcodes tab-delimited input to RFC 4180
  CSV (comma delimiter, LF terminators). Returns `null` on malformed
  input or when the result is not valid UTF-8.

`CsvLib` also exposes `*Text` convenience wrappers that take Kotlin
`String`s. A single leading UTF-8 BOM is skipped on input, per
`csv.bom_len`. Malformed input never traps; numeric methods return `-1`
and string methods return `null`.

## Layout

```text
lib/blood-csv/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── csv.blood                 # pkg/csv exports + local JniCall vtable service
├── package.blood             # blood_csv, ffi symbols, dep on upstream csv
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :csvlib and :corelib
│   └── csvlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/csv/CsvLib.kt
└── consumer/                 # proof app: depends only on ph.quisto.bloodlib:csv:0.1.0
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/csv/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Run from `lib/blood-csv` in Git Bash:

```sh
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/csvlib/build/outputs/aar/csvlib-release.aar`.

Publish to the local Maven repository, then build the consumer:

```sh
cd android && ./gradlew :csvlib:publishToMavenLocal
cd ../consumer && ./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `rows`, `first row fields`,
`cell(1,1)`, `bad input`, and `tsv to csv`.

## Gates

arm64 only (`android-arm64`, NDK API 28+), no Gradle plugin, no
auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller
checks `blood_last_trap_code()`. The `jbyteArray` input cap is 1 MiB
and `Vec.filled` is used for the vtable copy.

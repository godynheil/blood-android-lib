# blood-pdf SDK (AAR)

PDF parse, page-count, structural validation, and raw text extraction
backed by upstream `pkg/pdf`, with a local JNI vtable layer for
`jbyteArray` handles. Parse/convert only: no rendering, no networking,
no auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`,
and `blood test --engine vm` (7/7) pass, and the cdylib exports
`pageCount`, `extractText`, `validate`, and `extractPageText`. The
consumer on an arm64 device, captured by uiautomator
dump after `adb install -r` and launching
`ph.quisto.bloodlib.pdf.consumer/.MainActivity`, printed the result
card verbatim:

    pages: 1
    text: Hello
    World
    .
    page 1: Hello
    World
    .
    validate: pdf 1.4: pages=1 objects=4 streams=1 compressed_objects=0
    bad pages: -1
    bad text: null

(the trailing `.` is the `\x0c` form-feed `extract_all_text` emits
after each page, rendered by the TextView). The activity stayed
`topResumedActivity`, the crash buffer held no `pdf.consumer` entry,
and logcat showed no `FATAL EXCEPTION` or `UnsatisfiedLinkError`
for the module. Coordinate: `ph.quisto.bloodlib:pdf:0.1.0`.

## What it provides

- `PdfLib.pageCount(input)` — page count declared by the `/Pages`
  root `/Count`, or `-1` when the input does not parse.
- `PdfLib.extractText(input)` — raw text from every page, in
  content-stream order, with `\n` line breaks and a `\x0c`
  form-feed after each page, or `null` when the input does not
  parse or extraction fails.
- `PdfLib.validate(input)` — structural validation via upstream
  `check_doc`, returning a one-line summary such as
  `pdf 1.4: pages=1 objects=4 streams=1 compressed_objects=0`, or
  `null` when the input is not a valid document.
- `PdfLib.extractPageText(input, page)` — raw text from one
  1-based page, or `null` when the page is out of range or
  extraction fails.

`pkg/pdf` is a foundational, alpha PDF 1.4–1.7 subset (`caps: []`,
zero `unsafe`, zero FFI). This wrapper inherits its limits and does
not claim more: encrypted documents fail, Type0/Type3/embedded and
`/ToUnicode` fonts fail text extraction, bytes >= 0x80 are emitted
raw (not transcoded to UTF-8), and `validate` is structural
validation only, not PDF/A or PDF/UA conformance. Inputs are capped
at 1 MiB on the JNI boundary, tighter than upstream's 512 MiB file
limit. Malformed input fails on the Blood side and maps to `null`
or `-1` on the Kotlin side; it never traps.

## Layout

```text
lib/blood-pdf/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── pdf.blood                 # pkg/pdf exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :pdflib and :corelib
│   └── pdflib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/pdf/PdfLib.kt
│           └── jniLibs/arm64-v8a/libpdf.so
└── consumer/                 # proof app: mavenLocal() only, :app included
    ├── build.gradle.kts
    ├── settings.gradle.kts
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:pdf:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/pdf/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-pdf
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/pdflib/build/outputs/aar/pdflib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It builds a small generated PDF (classic xref table, one page,
`Hello` / `World` content stream) and prints `pages`, `text`,
`page 1`, `validate`, `bad pages`, and `bad text`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

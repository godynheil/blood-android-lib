# blood-svg SDK (AAR)

SVG parsing and CPU rendering backed by upstream `pkg/svg`
(`svg.render`, `svg.probe_svg_viewport`) and `pkg/xml` (`xml.Scanner`),
with a local JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25, an arm64 device.**
`blood check`, `blood lint`, and `blood test --engine vm` (8/8) pass.
`./build-aar.sh` builds the cdylib and assembles the AAR, and the
consumer's `:app:assembleDebug` succeeds from `mavenLocal()`. The
consumer on device printed:

```text
describe: width=100 height=50 elements=2 attrs=4 max_depth=1
elements: 2
valid: true
bad input: null
bad valid: false
bad elements: -1
render: len=262144 center=255,0,0,255
```

Coordinate: `ph.quisto.bloodlib:svg:0.1.0`.

## Discipline: parse first, rendering after fidelity

Upstream `pkg/svg` has no strict validate entry point:
`probe_svg_viewport` falls back to a 300x150 viewport when the
document has no `<svg>` root, and `render` tolerates malformed XML.
This module therefore gates every call on its own parse step first:

1. `scan_svg` scans the document with `pkg/xml`, requires the first
   element to be `<svg>`, and propagates scanner errors (malformed
   XML, duplicate attributes, oversized tokens).
2. Only documents that pass the gate are described, counted, or
   rendered. Bad input returns `null`/`-1`/`false` on the Kotlin side;
   it never traps.

Rendering claims stay narrow until fidelity is proven on device:
`renderPixels` renders only gate-passing documents to a fixed
256x256 straight RGBA8 buffer, and the device evidence above proves
only the solid red-rect fill (center pixel 255,0,0,255). Broader
visual fidelity is not claimed.

## What it provides

- `SvgLib.describe(input)` — `width=W height=H elements=N attrs=A
  max_depth=D`, with dimensions from `probe_svg_viewport` at the
  document's intrinsic size, or `null` when the document is not a
  well-formed SVG document.
- `SvgLib.countElements(input)` — element count, or `-1` when the
  input fails the parse gate.
- `SvgLib.isValid(input)` — `true` when the input is well-formed XML
  whose first element is `<svg>`.
- `SvgLib.renderPixels(input)` — 256x256 straight RGBA8 `ByteArray`
  (4 bytes per pixel, top-to-bottom, left-to-right), or `null` when
  the input fails the parse gate.

Inputs are capped at 1 MiB. Pure compute: no networking, no auth,
no crypto, no TLS in Blood code.

## Layout

```text
lib/blood-svg/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── svg.blood                 # pkg/svg + pkg/xml exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libsvg.so                 # committed build artifact (android-arm64 cdylib)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :svglib and :corelib
│   └── svglib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── jniLibs/arm64-v8a/libsvg.so
│           └── java/ph/quisto/bloodlib/svg/SvgLib.kt
└── consumer/                 # proof app: depends on :svglib via mavenLocal
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:svg:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/svg/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-svg
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/svglib/build/outputs/aar/svglib-release.aar`.

To publish for the consumer:

```sh
cd android
./gradlew :svglib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.svg.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `describe`, `elements`, `valid`,
`bad input`, `bad valid`, `bad elements`, and `render`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle
plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero;
the caller checks `blood_last_trap_code()`.

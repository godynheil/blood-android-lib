# blood-image SDK (AAR)

On-device image pipeline backed by upstream `pkg/image` (decode,
inspect, resize, PNG + JPEG encode) and `pkg/color` (sRGB <-> linear
conversion, exposure), with a local JNI vtable layer for `jbyteArray`
handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (7/7) pass, and the cdylib exports `probe`,
`pngRoundTripLength`, `jpegRoundTripLength`, and
`resizeExposurePngLength`. The consumer on an arm64 device printed
`probe packed: 4294967297`, `probe width: 1`, `probe height: 1`,
`png round trip: 69`, `jpeg round trip: 631`,
`resize+exposure png: 73`, and `bad input: -1`, with no crash and no
`UnsatisfiedLinkError` in logcat. Coordinate:
`ph.quisto.bloodlib:image:0.1.0`.

## What it provides

- `ImageLib.probe(input)` — reads the header of an encoded image and
  packs `width << 32 | height` into one `Long`, or `-1` when the bytes
  are not a readable header. A header alone does not certify the
  raster. `probeWidth` / `probeHeight` unpack a result.
- `ImageLib.pngRoundTripLength(input)` — decodes `input`, re-encodes
  it as PNG, and decodes the PNG again. Returns the PNG byte length
  when the second decode is pixel-exact and dimension-identical,
  `-1` otherwise.
- `ImageLib.jpegRoundTripLength(input, quality)` — decodes `input`,
  encodes it as a baseline JPEG at quality 1-100, and decodes the
  JPEG again. JPEG is lossy, so this only proves the magic bytes and
  dimensions survive. Returns the JPEG byte length, `-1` otherwise.
- `ImageLib.resizeExposurePngLength(input, outWidth, outHeight, stops)`
  — decodes `input`, resizes it to the requested dimensions, applies
  an exposure filter of `stops` stops (`color.exposure`), encodes as
  PNG, and decodes the PNG again. Returns the PNG byte length when
  the re-decode has the requested dimensions, `-1` otherwise.
  Dimensions are capped at 4096 on either side.

`ByteArray` parameters arrive as `jbyteArray` handles, unmarshalled
through a local `JniCall` vtable service. Exports return `i64` and
never trap; bad input maps to `-1`. No networking, no auth, no
crypto, no TLS.

## Fidelity limits

PNG round trips are pixel-exact: the second decode is compared
pixel-for-pixel before a length is returned. JPEG is lossy: the
export proves only that the `0xff 0xd8` / `0xff 0xd9` magic bytes
and the dimensions survive; pixel fidelity is not claimed. Probe
reads a header only and does not certify the raster. Resize uses
upstream `image.resize` and the exposure filter converts through
linear sRGB with `color`; neither quality property beyond the
dimension and round-trip checks above is claimed.

## Layout

```text
lib/blood-image/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── image.blood               # image/color exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libimage.so               # built cdylib (arm64-v8a)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :imagelib and :corelib
│   └── imagelib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/image/ImageLib.kt
│           └── jniLibs/arm64-v8a/libimage.so
└── consumer/                 # proof app: depends on mavenLocal image 0.1.0
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:image:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/image/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run
`gradle wrapper` there once, or open the folder in Android Studio).

```sh
cd lib/blood-image
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/imagelib/build/outputs/aar/imagelib-release.aar`.
Publish with `:imagelib:publishToMavenLocal` from `android/`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It feeds the exports a hand-built 1x1
P6 PPM and prints `probe packed`, `probe width`, `probe height`,
`png round trip`, `jpeg round trip`, `resize+exposure png`, and
`bad input`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no
Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return
zero; the caller checks `blood_last_trap_code()`.

## Deferred

`pkg/shader` is deferred. `blood pkg add shader` fails in v0.0.24:
the upstream `shader -> color` edge does not declare `allow_ffi`, so
adding `shader` (with or without `--allow-ffi`) is rejected as an
incompatible authority for `color`. The module ships `image` and
`color` only.

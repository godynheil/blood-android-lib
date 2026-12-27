# blood-codecs SDK (AAR)

Lossless audio and frame codecs backed by upstream `pkg/flac` (RFC 9639)
and `pkg/ffv1` (RFC 9043 v3), with a local JNI vtable layer for
`jbyteArray` handles. Pure compute: no file I/O in the codec layer, no
networking, no auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check` passes,
`blood lint` reports 0 findings, `blood test --engine vm` passes 6/6,
and the cdylib exports `flacEncodePcm`, `flacDecodePcm`,
`ffv1EncodeFrame`, and `ffv1DecodeFrame`. On an arm64 device the
consumer printed `flac stream bytes: 68`, `flac round trip: true`,
`flac bad input: null`, `ffv1 packet bytes: 464`, `ffv1 round trip: true`
with no crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:codecs:0.1.0`.

## What it provides

- `CodecsLib.flacEncodePcm(pcm)` — mono, 8,000 Hz, 16-bit signed
  little-endian PCM into a native `fLaC` stream. Returns `null` on empty
  or odd-length input or encoder failure.
- `CodecsLib.flacDecodePcm(stream)` — decodes a native `fLaC` stream to
  signed interleaved little-endian PCM (capped at 1 MiB), or `null` when
  the input is not a valid stream.
- `CodecsLib.ffv1EncodeFrame(pixels)` — one 16x16 YUV 4:2:0 frame
  (384 bytes, planar Y/Cb/Cr) into an FFV1 packet, or `null` on a wrong
  length or encoder failure.
- `CodecsLib.ffv1DecodeFrame(packet)` — decodes one FFV1 packet for a
  16x16 YUV 4:2:0 frame using the default `ffv1.configuration()` record,
  or `null` when the packet is invalid.

Only the probed one-shot entry points are exposed: `flac.encode`,
`flac.decode`, `flac.probe`, `ffv1.encode`, `ffv1.configuration`, and
`ffv1.Decoder.new` + `ffv1.Decoder.decode`. The formats are fixed on
purpose (one FLAC format, one FFV1 frame size); wider formats, streaming
`flac.Encoder`/`Decoder` frames, and `ffv1` GOP state are deferred.
Bad input and codec errors map to `null`; exports never trap.

## Layout

```text
lib/blood-codecs/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── codecs.blood              # flac/ffv1 exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :codecsLib and :corelib
│   └── codecsLib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/codecs/CodecsLib.kt
└── consumer/                 # proof app: depends on :codecsLib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:codecs:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/codecs/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-codecs
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/codecsLib/build/outputs/aar/codecsLib-release.aar`.
Publishing to the local Maven repository:

```sh
cd android
./gradlew :codecsLib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints the FLAC stream size and round-trip result, the bad-input
result, and the FFV1 packet size and round-trip result.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

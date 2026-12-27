# blood-sketch SDK (AAR)

On-device telemetry aggregation backed by upstream `sketch` (HyperLogLog,
Bloom, Count-Min) and `metrics` (Prometheus text exposition), with a local
JNI vtable layer for `jbyteArray` handles. Every export is single-shot:
it builds a sketch from the input, answers one question, and drops the
sketch. No sketch state survives a call. The upload stays in Kotlin —
this module does no networking, and the Blood code has no auth, tokens,
crypto, or TLS.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (7/7) pass, and the cdylib
exports `estimateDistinct`, `bloomContains`, `countMinEstimate`, and
`prometheusText`. The consumer on an arm64 device printed
`distinct estimate: 99`, `bloom hit: 1`, `bloom miss: 0`,
`count-min apple: 10`, `count-min bad: -1`,
`prometheus: # HELP clicks_total Telemetry events / # TYPE clicks_total
counter / clicks_total 3 / # HELP events_total Telemetry events /
# TYPE events_total counter / events_total 7`, and
`prometheus bad: null`. No crash and no `UnsatisfiedLinkError` in
logcat.
Coordinate: `ph.quisto.bloodlib:sketch:0.1.0`.

## What it provides

- `SketchLib.estimateDistinctText(input)` — HyperLogLog distinct-count
  estimate (precision 12, seed 42) over newline-separated tokens, via
  `sketch.HyperLogLog.new` / `add_bytes` / `estimate`. Empty input is 0.
  An estimate, not an exact count.
- `SketchLib.bloomContainsText(tokens, query)` — `1` for
  possibly-present, `0` for absent, `-1` if the filter cannot be built.
  `sketch.Bloom.with_fpr(1024, 0.01, 42)` / `insert_bytes` /
  `contains_bytes`. Inserted tokens always return `1`; absent tokens
  return `1` at roughly the 1% false-positive rate.
- `SketchLib.countMinEstimateText(lines, query)` — Count-Min estimate
  (width 256, depth 4, seed 42) over `key:count` lines, via
  `sketch.CountMin.with_dimensions` / `add_bytes` / `estimate_bytes`.
  Estimates never underestimate the true count; `-1` on any malformed
  line.
- `SketchLib.prometheusTextText(lines)` — Prometheus 0.0.4 text
  exposition with one counter per `name,count` line, via
  `metrics.Registry.counter` and `Registry.export_prometheus`. `null` on
  malformed, invalid, or duplicate input.

`pkg/jni` is not used: it does not `blood check` in v0.0.24, so the
exports unmarshal `jbyteArray` handles through a local `JniCall` vtable
service (slots 171 `GetArrayLength`, 200 `GetByteArrayRegion`, 167
`NewStringUTF`), capped at 1 MiB via `Vec.filled`. Bad input maps to
`-1` / `null` and never traps. KLL and cuckoo were probed in the
upstream `sketch` cache but are not exposed here.

## Layout

```text
lib/blood-sketch/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── sketch.blood              # sketch/metrics exports + local JniCall vtable service
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :sketchlib and :corelib
│   └── sketchlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/sketch/SketchLib.kt
└── consumer/                 # proof app: depends on the published AAR only
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:sketch:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/sketch/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio). Set `JAVA_HOME` to a
JDK 17 before Gradle runs.

```sh
cd lib/blood-sketch
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/sketchlib/build/outputs/aar/sketchlib-release.aar`.
Publish with:

```sh
cd android
./gradlew :sketchlib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints the distinct estimate, Bloom hit
and miss, Count-Min estimate and bad-input `-1`, and Prometheus text
and bad-input `null`.

## Gates

arm64 only (`android-arm64`, NDK API 28+), no Gradle plugin, no
auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller
checks `blood_last_trap_code()`.

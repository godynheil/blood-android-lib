# blood-decimal SDK (AAR)

Exact decimal money math backed by upstream `pkg/decimal`, with a local
JNI vtable layer for `jbyteArray` handles. Operands arrive as decimal
strings and results leave as decimal strings, so no float ever touches
the computation.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (6/6) pass, and the cdylib
exports `add`, `multiplyCents`, `roundTo`, and `compare`. The consumer
on an arm64 device (SDK 37, arm64-v8a) printed:

```text
add 0.1 + 0.2: 0.3
multiply 19.99 x 3.500: 69.96
round 2.345 to 2 places: 2.34
compare 1.20 vs 1.2: 0
compare 1.19 vs 1.2: -1
bad input: null
bad compare: -2
```

Coordinate: `ph.quisto.bloodlib:decimal:0.1.0`.

## What it provides

- `DecimalLib.addText(a, b)` — exact sum as a decimal string, or `null`
  when either operand is malformed or the sum overflows.
- `DecimalLib.multiplyCentsText(a, b)` — product rounded once, directly
  to 2 fractional places (cents) with banker's rounding, or `null` when
  either operand is malformed or the product overflows.
- `DecimalLib.roundToText(input, places)` — round to `places`
  fractional places (0..=28) with banker's rounding, or `null` when the
  input is malformed or `places` is out of range.
- `DecimalLib.compareText(a, b)` — `-1` / `0` / `1` by mathematical
  value (scale is ignored, so `1.20` equals `1.2`), and `-2` when
  either operand is malformed.

`pkg/decimal` is a fixed 96-bit mantissa with scale 0..=28. Bad input
fails with `std.Malformed` / `std.Overflow` on the Blood side and maps
to `null` / `-2` on the Kotlin side; it never traps. Pure compute: no
host caps, no networking, no auth, no crypto, no TLS. `pkg/jni` is not
used; JNI dispatch is a local `JniCall` vtable service.

## Layout

```text
lib/blood-decimal/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── decimal.blood             # pkg/decimal exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :decimallib and :corelib
│   └── decimallib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/decimal/DecimalLib.kt
└── consumer/                 # proof app: depends only on the published AAR
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:decimal:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/decimal/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; `JAVA_HOME` pointing at JDK 17.

```sh
cd lib/blood-decimal
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/decimallib/build/outputs/aar/decimallib-release.aar`.
Publish to the local Maven repository before building the consumer:

```sh
cd android
./gradlew :decimallib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.decimal.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `add 0.1 + 0.2`, `multiply
19.99 x 3.500`, `round 2.345 to 2 places`, two comparisons, and the
bad-input results.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no
Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return
zero; the caller checks `blood_last_trap_code()`.

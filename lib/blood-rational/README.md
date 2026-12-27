# blood-rational SDK (AAR)

Exact rational arithmetic backed by upstream `pkg/rational`, with a local
JNI vtable layer for `jbyteArray` handles. Every result is an exact
normalized fraction reduced to lowest terms — no floats anywhere in the
path. Coordinate: `ph.quisto.bloodlib:rational:0.1.0`.

**Status: device-verified on Blood v0.0.25.** `blood check`,
`blood lint` (0 findings), and `blood test --engine vm` (8/8) pass, and
`blood build blood_rational --emit cdylib --target android-arm64`
produces `librational.so` exporting `reduce`, `add`, `multiply`,
`divide`, `compare`, and `parseText`. The consumer printed `1/3 + 1/6: 1/2`,
`2/3 * 4/5: 8/15`, `2/3 / 4/5: 5/6`, and `parse 0.25: 1/4` on an arm64
device.

## What it provides

- `RationalLib.reduce(num, den)` — canonical `"num"` or `"num/den"`,
  or `null` when `den` is zero.
- `RationalLib.add(aNum, aDen, bNum, bDen)` / `multiply(...)` /
  `divide(...)` — exact `add`/`mul`/`div` on numerator/denominator
  pairs, reduced to lowest terms; `null` on a zero denominator or a
  zero divisor.
- `RationalLib.compare(aNum, aDen, bNum, bDen)` — -1 / 0 / 1 exact
  ordering, -2 on a zero denominator.
- `RationalLib.parseText(input)` / `parseTextString(text)` — parses
  integers, `"num/den"`, decimals, and scientific notation, and
  returns the canonical form; `null` when the text is malformed or has
  a zero denominator.

Fractions arrive as `Long` numerator/denominator pairs. The only
`jbyteArray` input is text for `parseText`. A zero denominator fails
with `std.DivByZero` on the Blood side and maps to `null`/`-2` on the
Kotlin side; it never traps.

## Layout

```text
lib/blood-rational/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── rational.blood            # pkg/rational exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :rationallib and :corelib
│   └── rationallib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/rational/RationalLib.kt
└── consumer/                 # proof app: depends only on the published AAR
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:rational:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/rational/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-rational
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/rationallib/build/outputs/aar/rationallib-release.aar`.
Publish with `./gradlew :rationallib:publishToMavenLocal` from
`android/` for the consumer.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `reduced 2/4`, `1/3 + 1/6`,
`2/3 * 4/5`, `2/3 / 4/5`, two `compare` results, `parse 0.25`, and
`bad input`.

## Gates

Android only, arm64 only (`android-arm64`, NDK API 28+), cdylib output
only. No Gradle plugin: `blood build` is a separate manual step. No
auth, tokens, crypto, or TLS in Blood code. Traps return zero; the
caller checks `blood_last_trap_code()`.

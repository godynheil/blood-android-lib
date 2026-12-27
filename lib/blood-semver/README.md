# blood-semver SDK (AAR)

Strict SemVer 2.0.0 validation, precedence ordering, and Cargo-dialect
requirement matching, plus exact 128-bit unsigned addition — backed by
upstream `pkg/semver` and `pkg/uint`, with a local JNI vtable layer for
`jbyteArray` handles. Pure compute: no host caps, no networking, no
auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (4/4) pass, and `blood lint` reports 0 findings.
The cdylib exports `isValid`, `compare`, `satisfies`, and `addU128`.
The consumer on an arm64 device printed `isValid 1.2.3-alpha.1: 1`,
`isValid v1.2.3: 0`, `compare 1.2.3 vs 1.2.4: -1`,
`satisfies 1.3.0 ^1.2.0: 1`, `satisfies bad req: -1`,
`addU128 2^64 + 1: 18446744073709551617`, and `addU128 MAX + 1: null`.
Coordinate: `ph.quisto.bloodlib:semver:0.1.0`.

## What it provides

- `SemverLib.isValidText(input)` — 1 when `input` parses as a strict
  SemVer 2.0.0 version (`major.minor.patch[-pre][+build]`, no `v`
  prefix, no leading zeros), 0 otherwise.
- `SemverLib.compareText(a, b)` — SemVer 2.0.0 §11 precedence, ignoring
  build metadata: -1 when `a < b`, 0 when equal, 1 when `a > b`. Returns
  -1 when either side fails to parse; validate first when the
  distinction matters.
- `SemverLib.satisfiesText(version, req)` — 1 when `version` satisfies
  the Cargo-dialect requirement `req` (`^`, `~`, `>=`, `<`, `<=`,
  wildcards, comma-separated), 0 when both parse but it does not, -1
  when either side fails to parse.
- `SemverLib.addU128Text(a, b)` — exact addition of two `U128` values
  (decimal, with `0x`/`0b`/`0o` prefixes accepted by upstream `parse`),
  returned as a decimal string, or `null` on malformed input or when
  the sum overflows `2^128 - 1`.

Upstream entry points used, probed from the fetched cache (Blood
v0.0.24, tag `v0.0.24`): `semver.Version.parse`,
`semver.Version.cmp_precedence`, `semver.VersionReq.parse`,
`semver.VersionReq.matches`, `uint.U128.parse`, `uint.U128.checked_add`,
and `std.Show` for `U128` formatting. Malformed input fails on the Blood
side and maps to `0` / `-1` / `null` on the Kotlin side; it never traps.

`pkg/uint` ships `U128`, `U256`, and `U512` with a clean parse /
checked-arithmetic / format surface at every width. Only `U128` is
wrapped here; `U256` and `U512` are **deferred** — they need a limb-pair
or hex-string Kotlin surface that has not been designed or tested yet,
so no big-int claim is made for them.

## Layout

```text
lib/blood-semver/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── semver.blood              # semver/uint exports + local JniCall vtable service
├── package.blood             # blood_semver, deps semver + uint
├── package.lock
├── libsemver.so               # built cdylib (committed, like libjson.so)
├── android/                   # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :semverlib and :corelib
│   └── semverlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/semver/SemverLib.kt
│           └── jniLibs/arm64-v8a/libsemver.so
└── consumer/                 # proof app: depends on ph.quisto.bloodlib:semver:0.1.0
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts
        └── src/main/
            ├── AndroidManifest.xml
            ├── java/ph/quisto/bloodlib/semver/consumer/MainActivity.kt
            └── java/ph/quisto/bloodlib/semver/consumer/BloodTestLayout.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; `JAVA_HOME` pointing at JDK 17.

```sh
cd lib/blood-semver
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Then publish for the consumer:

```sh
cd android
./gradlew :semverlib:publishToMavenLocal
```

Output: `android/semverlib/build/outputs/aar/semverlib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.semver.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `isValid`, `compare`, `satisfies`,
and `addU128` results.

## Gates

arm64 only (`android-arm64`, NDK API 28+), no Gradle plugin, no
auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller
checks `blood_last_trap_code()`.

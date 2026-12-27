# blood-regex SDK (AAR)

Pattern matching over local text, backed by upstream `pkg/regex`, with a
local JNI vtable layer for `jbyteArray` handles. Pure compute: no host
capabilities, no networking, no auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check`,
`blood lint` (0 findings), and `blood test --engine vm` (8/8) pass,
and the cdylib exports `isMatch`, `findOffset`, and `countMatches`.
The consumer on an arm64 device printed `isMatch a+b: true`,
`isMatch acb: false`, `findOffset: 3`, `countMatches: 3`, and for the
bad pattern `[`: `isMatch: false`, `offset: -1`, `count: -1` — no
crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:regex:0.1.0`.

## What it provides

- `RegexLib.isMatch(pattern, text)` — whether `pattern` matches
  anywhere in `text` (a search, not a whole-input match). The
  `ByteArray` overload returns the raw code: `1` match, `0` no
  match, `-1` refused pattern or non-UTF-8 input.
- `RegexLib.findOffsetText(pattern, text)` — byte offset of the
  first match, or `-1` when there is no match or the pattern is
  refused.
- `RegexLib.countMatchesText(pattern, text)` — number of
  non-overlapping matches, or `-1` when the pattern is refused.

All three compile the pattern on every call with
`regex.Matcher.compile` and default `CompileOptions {}`. A refused
pattern fails with `regex.Refused` on the Blood side and maps to
`-1` (or `false` from `isMatch`) on the Kotlin side; it never traps.
Inputs are capped at 1 MiB on the JNI side.

`pkg/fuzzy` is deferred. A probe in this package showed
`fuzzy.Matcher.score_only` and `fuzzy.is_subseq` are usable in
principle, but this module ships the regex surface only; fuzzy
scoring is a follow-up, not part of the 0.1.0 API.

## Layout

```text
lib/blood-regex/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── regex.blood               # pkg/regex exports + local JniCall vtable service
├── package.blood
├── libregex.so               # built cdylib (also staged under android/regexlib/)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :regexlib and :corelib
│   └── regexlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/regex/RegexLib.kt
└── consumer/                 # proof app: depends only on the published AAR
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:regex:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/regex/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; JDK 17 for Gradle.

```sh
cd lib/blood-regex
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Then publish and build the proof consumer:

```sh
cd android && ./gradlew :regexlib:publishToMavenLocal
cd ../consumer && ./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Output: `android/regexlib/build/outputs/aar/regexlib-release.aar`.

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `isMatch a+b`, `isMatch acb`,
`findOffset`, `countMatches`, and the three bad-pattern lines.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

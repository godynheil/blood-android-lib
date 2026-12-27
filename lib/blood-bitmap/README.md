# blood-bitmap SDK (AAR)

Compact set and segment math over `u64` IDs: popcounts, membership, and
AND / OR / XOR / difference between ID sets, backed by upstream
`pkg/bitmap`'s `Roaring64`, with a local JNI vtable layer for
`jbyteArray` handles. Pure compute: no host caps, no networking, no
auth, no crypto, no TLS.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` pass with 0 findings, and `blood test --engine vm` passes
6/6. The consumer on an arm64 device printed `popcount: 3`, `bad input: -1`,
`contains 2: 1`, `contains 9: 0`, `and: 2,3`, `or: 1,2,3,4`,
`xor: 1,4`, and `diff: 1`, with the process staying resumed and no
crash or `UnsatisfiedLinkError` in logcat.
Coordinate: `ph.quisto.bloodlib:bitmap:0.1.0`.

## What it provides

- `BitmapLib.popcount(ids)` — distinct count of a comma-separated ID
  list such as `"1,2,3"`; duplicates collapse. Returns `-1` on
  malformed input (empty token, trailing comma, non-digit, or a value
  above `u64.MAX`). Empty input counts as `0`.
- `BitmapLib.contains(ids, id)` — `1` when `id` is in the set, `0`
  when absent, `-1` on malformed input or a negative `id`.
- `BitmapLib.combine(a, b, op)` — set operation between two
  comma-separated ID lists. `op` is `"and"` (intersection), `"or"`
  (union), `"xor"` (symmetric difference), or `"diff"` (`a` minus
  `b`). Returns the resulting IDs sorted ascending, comma-separated, or
  `null` on malformed input or an unknown op.

Every export is single-shot: it builds both bitmaps from text, runs the
operation, and returns one result. The native side uses only the
probed `Roaring64` entry points (`new`, `insert`, `contains`, `len`,
`to_vec`, `union`, `intersection`, `difference`,
`symmetric_difference`); `from_sorted` is not used because it traps on
unsorted input, and inputs here are arbitrary text. Malformed input
maps to `-1` / `null`; it never traps.

## Layout

```text
lib/blood-bitmap/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── bitmap.blood              # Roaring64 exports + local JniCall vtable service
├── package.blood             # blood_bitmap 0.1.0, dep: bitmap 0.1.0 (pkg/bitmap)
├── package.lock
├── libbitmap.so              # built cdylib (arm64-v8a)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :bitmaplib and :corelib
│   └── bitmaplib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── jniLibs/arm64-v8a/libbitmap.so
│           └── java/ph/quisto/bloodlib/bitmap/BitmapLib.kt
└── consumer/                 # proof app: depends on the published AAR only
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:bitmap:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/bitmap/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-bitmap
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/bitmaplib/build/outputs/aar/bitmaplib-release.aar`.
To publish for the consumer, run
`./gradlew :bitmaplib:publishToMavenLocal` from `android/`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.bitmap.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `popcount`, `bad input`,
`contains 2`, `contains 9`, `and`, `or`, `xor`, and `diff`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle
plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the
caller checks `blood_last_trap_code()`.

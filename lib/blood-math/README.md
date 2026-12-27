# blood-math SDK (AAR)

Linear algebra for games, graphics, and signal work: 3-vector dot
products and lengths, diagonal matrix-vector multiplication, and 2D/3D
rotation about the Y and Z axes, backed by upstream `pkg/math`
(`Vec3`/`Mat3`) and `pkg/blas` (`blas.Ref`, the reference BLAS provider
for `Blas.snrm2`). Pure compute, CPU-only, no networking, no auth, no
crypto, no TLS. Numbers cross JNI as milli-integers (`x * 1000`); the
Kotlin facade divides by 1000f.

**Status: device-verified on Blood v0.0.25.** `blood check`,
`blood lint` (0 findings), and `blood test --engine vm` (9/9) pass, and
the cdylib exports `dotVec3`, `lengthVec3`, `mulDiagonal`,
`mulDiagonalZ`, `rotateZ`, `rotateZZ`, `rotateY`, `rotateYZ`, and
`describeRotateZ`. The consumer on an arm64 device printed
`dot: 32.0`, `length: 5.0`, `scaled: Vec3(x=2.0, y=3.0, z=4.0)`,
`rotated Z: Vec3(x=0.0, y=0.999, z=0.0)`, `rotated Y: Vec3(x=0.999,
y=0.0, z=0.0)`, `described: 0,999,0` with `libmath.so` loaded from the
APK (`Load .../lib/arm64-v8a/libmath.so ...: ok`) and no crash or
`UnsatisfiedLinkError` in logcat. No performance or benchmark claim is
made: no device timing measurement was taken.
Coordinate: `ph.quisto.bloodlib:math:0.1.0`.

## What it provides

- `MathLib.dot(a, b)` — 3-vector dot product via `math.Vec3.dot`.
- `MathLib.length(v)` — Euclidean length via `blas.Blas.snrm2` (the
  overflow/underflow-scaled norm), not `Vec3.length`.
- `MathLib.mulDiagonal(scale, v)` — `diag(sx, sy, sz) * v` via
  `math.Mat3.from_diagonal` + `Mat3.mul_vec3`.
- `MathLib.rotateZ(angleRad, v)` — [v] rotated by `angleRad` about +Z
  via `math.Mat3.from_rotation_z`.
- `MathLib.rotateY(angleRad, v)` — [v] rotated by `angleRad` about +Y
  via `math.Mat3.from_rotation_y`.
- `MathLib.describeRotateZ(angleRad, v)` — `"x_milli,y_milli,z_milli"`
  for the Z rotation, for display/debugging.

Upstream `pkg/math` is `f32`-only and the C ABI has no `f32`
parameter form for these exports, so every float crosses JNI as an `i64`
milli-integer. Vector results that do not fit one `i64` come back
packed: the high 32 bits hold x, the low 32 bits hold y (both milli,
sign-extended on unpack), and the z component is a separate call.
Non-finite results return `-1` from the numeric methods and `null`
from `describeRotateZ`; exports never trap. A legitimate result of
exactly `-1` milli (`x = -0.001`) is indistinguishable from the error
sentinel — callers that need that precision should not use the milli
wire form.

## Layout

```text
lib/blood-math/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── math.blood                # pkg/math + blas.Ref exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libmath.so                # committed build artifact: the cdylib
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :mathlib and :corelib
│   └── mathlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/math/MathLib.kt
│           └── jniLibs/arm64-v8a/libmath.so
└── consumer/                 # proof app: depends on the published AAR only
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:math:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/math/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-math
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/mathlib/build/outputs/aar/mathlib-release.aar`.

Publish the AAR to `~/.m2` so the consumer can resolve it:

```sh
cd android
./gradlew :mathlib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `dot`, `length`, `scaled`,
`rotated Z`, `rotated Y`, and `described`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no
Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return
zero; the caller checks `blood_last_trap_code()`.

## Deferred

- `blas` beyond Level 1: the probe found the `pkg/blas` surface usable
  (`blas.Blas` service + `blas.Ref` provider, `sdot`/`snrm2` verified
  by scratch probe). Only `snrm2` is used on the wire so far;
  `sgemv`/`sgemm` and the remaining Level 1/2/3 operations are not
  exposed. `pkg/blas/cblas` (native CBLAS acceleration) is not used:
  it targets macOS Accelerate / Linux OpenBLAS, not Android.
- General `Mat3`/`Mat4` and quaternion exports, and `f32`/`f64`
  vector types beyond `Vec3`: not exposed; the facade covers the
  diagonal/rotation subset only.
- `blood_last_trap_code()` is not yet read on the Kotlin side;
  numeric callers check the `-1` sentinel instead.

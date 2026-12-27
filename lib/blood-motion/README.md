# blood-motion SDK (AAR)

Deterministic animation solvers backed by upstream `pkg/motion`:
closed-form springs, analytic easing curves, and sequence
interpolation, with a local JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (9/9) pass. The cdylib exports
`easeAt`, `springPosition`, `springVelocity`, `interpolate`, and
`springPoseText`. The consumer on an arm64 device printed
`ease quintOut @0.5: 0.968`, `ease snap @0.5: 0.971`, `ease unknown: -1.0`,
`spring @0.15s: 82.102`, `spring @4s: 100.0`, `spring vel @0.15s: 284.336`,
`POP spring @4s: 100.0`, `interpolate linear @0.5: 50.0`, and
`pose text @4s: 100000,0` with no crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:motion:0.1.0`.

## What it provides

- `MotionLib.easeAt(name, u)` - eased value of a named curve at normalized
  `u` in `[0, 1]`, or `-1f` for an unknown name or out-of-range `u`.
  Names: `linear`, `smoothstep`, `cubicIn`, `cubicOut`, `cubicInOut`,
  `expoOut`, `quadOut`, `quadInOut`, `quartOut`, `quartInOut`,
  `quintOut`, `quintInOut`, `expoIn`, `expoInOut`, `circOut`, `circInOut`,
  `backOut`, plus upstream presets `snap`, `whip`, `glide`, `crisp`, `exit`.
- `MotionLib.springPosition(duration, bounce, from, to, t)` - closed-form
  spring position `t` seconds after leaving `from` at rest toward `to`.
- `MotionLib.springVelocity(duration, bounce, from, to, t)` - spring
  velocity (units/second) at the same pose.
- `MotionLib.interpolate(from, to, name, u)` - `from + (to - from) * ease(u)`.
- `MotionLib.springPoseText(...)` - `"x_milli,v_milli"` for a spring pose.

All results are pure functions of their inputs: the same arguments always
give the same pose, in any order. Numbers cross JNI as milli-integers
(x1000) because the C ABI has no `f32` form used by these exports; the
facade takes and returns `Float`. Pure compute: no host caps, no
networking, no auth, no crypto, no TLS.

## Layout

```text
lib/blood-motion/
|-- README.md
|-- build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
|-- motion.blood               # pkg/motion exports + local JniCall vtable service
|-- package.blood
|-- package.lock
|-- libmotion.so               # committed build artifact (arm64-v8a cdylib)
|-- android/                   # the library module, built on its own
|   |-- build.gradle.kts        # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
|   |-- settings.gradle.kts     # includes :motionlib and :corelib
|   `-- motionlib/
|       |-- build.gradle.kts    # com.android.library; depends on :corelib
|       `-- src/main/
|           |-- AndroidManifest.xml
|           |-- java/ph/quisto/bloodlib/motion/MotionLib.kt
|           `-- jniLibs/arm64-v8a/libmotion.so
`-- consumer/                   # proof app: mavenLocal() only, :app
    |-- build.gradle.kts
    |-- settings.gradle.kts
    `-- app/
        |-- build.gradle.kts     # implementation("ph.quisto.bloodlib:motion:0.1.0")
        `-- src/main/
            |-- AndroidManifest.xml
            `-- java/ph/quisto/bloodlib/motion/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-motion
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/motionlib/build/outputs/aar/motionlib-release.aar`.
Publish with `./gradlew :motionlib:publishToMavenLocal` from `android/`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. It prints the eased values, spring positions/velocity, the POP-token
spring, the interpolation, and the pose text.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code.
Traps return zero; the caller checks `blood_last_trap_code()`.

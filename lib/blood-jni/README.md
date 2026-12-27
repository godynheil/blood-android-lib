# blood-jni SDK (AAR)

The JNI interop layer for the Blood SDK family: the trap-code reader
every native facade needs, plus the documented `jbyteArray` marshalling
contract.

**Status: device-verified on Blood v0.0.25.** `blood check` passes and
`blood build blood_jni --emit cdylib --target android-arm64` exports
`Java_ph_quisto_bloodlib_jni_JniTrap_trapCode`. The VM engine refuses the
export's test (host effects require native execution), so the consumer is
the verification: it printed `trapCode() = 0` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:jni:0.1.0`.

## What it provides

- `JniTrap.trapCode()` — reads the Blood runtime's thread-local trap
  code immediately after a native call. A non-zero value means the
  export trapped and returned zero; the caller must not trust the
  return value.
- `JniBytes` — documents the vtable slots (`GetArrayLength` 171,
  `GetByteArrayRegion` 200) and the defensive array cap used by the
  native modules that unmarshal `jbyteArray` handles.
- A dependency on `blood-core`, so `JniTrap` loads its library through
  `BloodCore.loadNative` instead of declaring `System.loadLibrary`.

The native side is `jni.blood` in this directory. It imports
`blood_last_trap_code` through an `extern service`; every Blood cdylib
exports that symbol.

## Why the marshalling is not here

`pkg/jni` cannot be used as a checked dependency in v0.0.24: `blood
check` refuses the fetched package because its `from_raw` helpers need
`std.Unsafe`, which an external dependency may never hold. The two
vtable calls are therefore reimplemented inside each native package
(`blood-parser`, `blood-checksum`), where `ffi` admits `std.Unsafe`
and `@indirect`. Factoring them into this package is deferred until a
pinned compiler version checks `pkg/jni` cleanly; the contract is
documented in `JniBytes` until then.

## Layout

```text
lib/blood-jni/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── jni.blood                 # trap-code export via extern service
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :jnilib and :corelib (../blood-core)
│   └── jnilib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/jni/{JniTrap,JniBytes}.kt
└── consumer/                 # proof app: depends on :jnilib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:jni:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/jni/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (run `gradle wrapper` there once, or open the folder in
Android Studio).

```sh
cd lib/blood-jni
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/jnilib/build/outputs/aar/jnilib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. If it installs and prints `trapCode() = 0` (no prior trap on this
thread), the interop path works end to end.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

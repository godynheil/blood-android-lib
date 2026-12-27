# blood-checksum

Phase 5 sample: the direct `jniLibs` form of the `lib/blood-checksum`
library. Same FNV-1a checksum, packaged by hand into the app's APK
instead of an AAR.

**Proves:** the Android cross-build (`blood build --target android-arm64`),
manual packaging (no Gradle plugin exists), and the JNI calling
convention for a `jbyteArray` argument.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`,
and `blood test --engine vm` (2/2) pass; `build.sh` assembles the debug
APK; installed on an arm64 device and printed
`checksum("foobar") = 9625390261332436968`. For the AAR-packaged form of
this library, see `lib/blood-checksum`.

## Files

| File | What it is |
|---|---|
| `package.blood` | Library package `shared_core`; `ffi.symbols` lists the JNI names the JVM may call, plus `"@indirect"` for the vtable service |
| `core.blood` | One `@export` function with its JNI symbol name, plus the pure `checksum` and its tests |
| `build.sh` | Builds the `.so`, copies it into `jniLibs/arm64-v8a/`, assembles the debug APK |
| `android/` | Minimal Kotlin app — plain `android.app.Activity`, no AndroidX |

## Build

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
Gradle wrapper in `android/` (generated once with `gradle wrapper`, or open the folder in
Android Studio and let it generate one).

```sh
cd apps/blood-checksum
blood test --engine vm   # runs the FNV-1a vectors (no host clang needed)
./build.sh               # device: .so -> jniLibs -> assembleDebug (Git Bash on Windows)
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

Check the device can load arm64 first: `adb shell getprop ro.product.cpu.abilist` must
list `arm64-v8a` (native or translated).

## JNI notes

- Kotlin `external fun checksumNative(data: ByteArray): Long` maps to symbol
  `Java_ph_quisto_bloodlib_checksum_sample_MainActivity_checksumNative`, which the JVM
  calls as `(JNIEnv* env, jobject thiz, jbyteArray data) -> jlong`. The Blood export
  takes `env`/`thiz` as opaque `u64` and `data` as the raw array handle, then
  unmarshals the bytes through a local `JniCall` vtable service
  (`GetArrayLength` slot 171, `GetByteArrayRegion` slot 200). A `jbyteArray` is a
  handle, not a `(ptr, size_t)` slice, so it cannot be passed as one.
- Upstream `pkg/jni` cannot be used here: `blood check` refuses the fetched
  package because its `from_raw` helpers need `std.Unsafe`, which an external
  dependency may never hold. The two vtable calls are reimplemented locally,
  where `ffi` admits `std.Unsafe` and `@indirect`.
- The result is returned as `i64` (jlong) with the bit pattern preserved, so
  callers read it as `ULong` — FNV-1a values routinely exceed `Long.MAX_VALUE`.
- A trap in an export returns zero; check `blood_last_trap_code()` on the same thread
  immediately after the call.
- Release builds with R8 may need a keep rule for classes with native methods;
  debug builds do not run R8.


## Gates

Gates: see root `README.md` -> Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

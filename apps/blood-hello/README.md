# blood-hello

Phase 1 sample: a Blood `cdylib` called from a Kotlin Activity through JNI.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`, and
`blood test --engine vm` (1/1) pass; `blood build hello_jni --emit cdylib
--target android-arm64` produces `libhello_jni.so`. `build.sh` assembles the
debug APK and the device printed `bloodAdd(20, 22) = 42` on an arm64 device.
For the AAR-packaged form, see `lib/blood-hello`.

## Files

| File | What it is |
|---|---|
| `package.blood` | Library package `hello_jni`; `ffi.symbols` lists the JNI names the JVM may call |
| `hello.blood` | One `@export` function with its JNI symbol name, plus a desktop-runnable test |
| `build.sh` | Builds the `.so`, copies it into `jniLibs/arm64-v8a/`, assembles the debug APK |
| `android/` | Minimal Kotlin app, plain `android.app.Activity`, no AndroidX |

## Build

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd apps/blood-hello
blood test --engine vm   # runs the Blood test against the export
./build.sh               # .so -> jniLibs -> assembleDebug (Git Bash on Windows)
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

Check the device can load arm64 first: `adb shell getprop ro.product.cpu.abilist` must
list `arm64-v8a` (native or translated).

## JNI notes

- Kotlin `external fun bloodAdd(a: Long, b: Long): Long` maps to symbol
  `Java_ph_quisto_bloodlib_hello_sample_MainActivity_bloodAdd`, which the JVM
  calls as `(JNIEnv* env, jobject thiz, jlong a, jlong b) -> jlong`. The Blood
  export takes the leading `env`/`thiz` as opaque `u64` and ignores them.
  `jlong`/`jint` map to `i64`/`i32`.
- A trap in an export returns zero; check `blood_last_trap_code()` on the same
  thread immediately after the call. Upstream `examples/c-host/README.md`
  documents the host rules (buffers, threads, traps), read it before adding
  string or array args.
- Strings and arrays need real `JNIEnv*` work (upstream `pkg/jni`, labeled
  "early") or C glue; this sample sticks to primitives.
- Release builds with R8 may need a keep rule for classes with native methods;
  debug builds do not run R8.
- If a pure-arithmetic export links oddly, upstream's
  `compiler/drive_core/toolchain/android_cdylib_e2e_tests.blood` allocates a
  `Vec` deliberately to keep `std.rt` and Bionic `errno` linked. Copy that trick
  if needed.


## Gates

Gates: see root `README.md` -> Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

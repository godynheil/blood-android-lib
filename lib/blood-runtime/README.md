# blood-runtime SDK (AAR)

Thread entry/exit for Blood native code. Every cdylib built by
`blood build` exports `blood_thread_enter` and `blood_thread_leave`, and
Kotlin threads that call into a Blood library have to enter the runtime
first and leave it when they are done.

**Status: device-verified on Blood v0.0.25.** `blood check` and `blood lint`
pass, and `blood build blood_runtime --emit cdylib --target android-arm64`
exports `Java_ph_quisto_bloodlib_runtime_Runtime_threadEnter` and
`Java_ph_quisto_bloodlib_runtime_Runtime_threadLeave`. The consumer printed
`depth before=0 inside=1 scoped=2 after=0 net=0` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:runtime:0.1.0`.

## What it provides

- `Runtime.enter()` / `Runtime.leave()` — enter and leave the runtime on the
  current thread, in LIFO order. `leave()` throws when the depth is already 0.
- `Runtime.depth()` — current entry depth on this thread.
- `Runtime.scope { ... }` — runs a block inside the runtime and leaves on
  exit, including on exception.
- `Runtime.netEntries` — total enters minus leaves across all threads, for
  leak detection.

`runtime.blood` imports `blood_thread_enter` / `blood_thread_leave` through
an `extern service`. The package has no other native code. It depends on
`blood-core`, so `Runtime` loads its library through
`BloodCore.loadNative` instead of declaring `System.loadLibrary`.

No test suite: the only code here is the `extern service` import, and the
symbols it names are defined by the cdylib runtime glue, not by a linkable
library. The VM engine refuses host effects, and the native test harness
links only the test object, so `blood test` reports "no matching tests" on
both engines. Verification is on device, through the consumer.

## Layout

```text
lib/blood-runtime/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── runtime.blood             # thread entry/exit exports via extern service
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :runtime-lib and :corelib (../blood-core)
│   └── runtime-lib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/runtime/Runtime.kt
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:runtime:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/runtime/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
set.

```sh
cd lib/blood-runtime
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/runtime-lib/build/outputs/aar/runtime-lib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `depth before`, `depth inside`,
`depth in scope`, `depth after`, and `net`.

## Gates

See root `README.md` → Gates.

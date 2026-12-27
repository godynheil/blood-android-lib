# blood-checksum SDK

One Blood package, `core.blood`, with an Android AAR as the deliverable. The
desktop and WebAssembly shells in this directory are maintainer test oracles:
they run the same pure function on other hosts. They are not released. The
direct sample under `apps/blood-checksum` is the same package packaged by
hand.

**Status: device-verified on Blood v0.0.25.** `blood check` and `blood lint`
pass, `blood test --engine vm` is 2/2, and
`blood build shared_core --emit cdylib --target android-arm64` produces
`libshared_core.so` exporting
`Java_ph_quisto_bloodlib_checksum_SharedCore_checksumNative`. The consumer
printed `checksum("foobar") = 9625390261332436968` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:checksum:0.1.0`.

## The shared logic

`core.blood` exposes one pure function, `checksum(data: [u8]) -> u64`: a
FNV-1a 64-bit hash. It takes a byte slice and returns a single integer, so
every platform shell is trivial:

| Platform | Shell | Entry point | Status |
|---|---|---|---|
| Android | `SharedCore` facade + JNI | `checksum_native(env, thiz, data: [u8]) -> i64` | Deliverable |
| Desktop | `main.blood` | `main()` reads a file path and prints the checksum | Test oracle only |
| WebAssembly | `wasm_main.blood` | `checksum_export(data: [u8]) -> u64` behind a JS host | Test oracle only |

Non-UI logic only. There is no rendering, no file I/O in the shared package,
and no platform-specific dependency in `core.blood`.

## Layout

```text
lib/blood-checksum/
├── README.md
├── build-all.sh              # maintainer: Android AAR; ORACLES=1 also builds desktop/wasm oracles
├── core.blood                # shared checksum logic + tests
├── package.blood
├── android/
│   ├── build.gradle.kts
│   ├── settings.gradle.kts   # includes only :sharedlib
│   └── sharedlib/
│       ├── build.gradle.kts  # com.android.library; jni.srcDirs("src/main/jniLibs")
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/checksum/SharedCore.kt
├── consumer/
│   ├── build.gradle.kts
│   ├── settings.gradle.kts   # mavenLocal(); only :app is included
│   └── app/
│       ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:checksum:0.1.0")
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/checksum/consumer/MainActivity.kt
├── desktop/
│   └── main.blood            # test oracle: exe shell, checksum a file from argv
└── wasm/
    └── wasm_main.blood       # test oracle: wasm cdylib shell, JS-callable export
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.
`ANDROID_HOME`) set.

```sh
cd lib/blood-checksum
blood test --engine vm        # FNV-1a vectors on the shared logic
./build-all.sh                # Android cdylib -> AAR
ORACLES=1 ./build-all.sh      # plus desktop exe and wasm test oracles
```

`build-all.sh` writes the Android AAR:

- `android/sharedlib/build/outputs/aar/sharedlib-release.aar`

With `ORACLES=1` it additionally writes `desktop/shared_core` and
`wasm/shared_core.wasm`. The oracles need host `clang.exe` / `BLOOD_CC`
and `wasm-ld`; the Android AAR does not.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/`, and no `System.loadLibrary`
call. If it builds and prints the same checksum as `blood test` reports for
the same bytes, the shared package and the AAR path both work.

## Gates

See root `README.md` → Gates. WebAssembly is single-threaded (`Tasks.width() == 1`), so `core.blood` must not depend on `PoolTasks` or `Channel`.

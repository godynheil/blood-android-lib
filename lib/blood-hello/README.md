# blood-hello SDK (AAR)

The AAR-packaged form of the `apps/blood-hello` sample. Same Blood library,
packaged as an Android library (`.aar`) so a consumer app depends on the AAR
instead of building the `.so` itself.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`, and
`blood test --engine vm` (1/1) pass, and
`blood build hello_jni --emit cdylib --target android-arm64` produces
`libhello_jni.so` exporting `Java_ph_quisto_bloodlib_hello_BloodLib_bloodAdd`.
The consumer prints `bloodAdd(20, 22) = 42` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:hello:0.1.0`.

## What changes vs `apps/blood-hello`

| | `apps/blood-hello` | this SDK |
|---|---|---|
| Who builds the `.so` | the app author, every time | the SDK maintainer, once per release |
| Where the `.so` goes | `app/src/main/jniLibs/arm64-v8a/` by hand | `bloodlib/src/main/jniLibs/arm64-v8a/`, then Gradle packs it into the AAR |
| Who calls JNI | `MainActivity` declares `external fun` and `System.loadLibrary` | `BloodLib` facade declares the `external fun` and loads the library once |
| Consumer | copies `build.sh` and runs it | adds `implementation("ph.quisto.bloodlib:hello:0.1.0")` and calls `BloodLib.add(...)` |

The `.so` is still in the APK, packed inside the AAR. Gradle unpacks it; the
maintainer still runs `blood build`. There is no `staticlib` for
`android-arm64`, and no Gradle plugin upstream, so the Blood build stays a
separate step.

## Layout

```text
lib/blood-hello/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes only :bloodlib
│   └── bloodlib/
│       ├── build.gradle.kts  # com.android.library; jni.srcDirs("src/main/jniLibs")
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/hello/BloodLib.kt
└── consumer/                 # proof app: depends only on :bloodlib, no .so, no build.sh
    ├── build.gradle.kts
    ├── settings.gradle.kts    # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:hello:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/hello/consumer/MainActivity.kt
```

## How it works

1. `BloodLib` is the only class that knows about JNI. It declares
   `external fun bloodAdd` bound to the same `Java_ph_quisto_bloodlib_hello_BloodLib_bloodAdd`
   symbol and loads `libhello_jni.so` in an `init` block.
2. The Blood side is unchanged in shape: `hello.blood` exports a function taking
   `env` and `thiz` as opaque `u64` and returns `i64`. The export name is the only
   thing that differs from `apps/blood-hello` (the Java class moved).
3. `jni.srcDirs("src/main/jniLibs")` in `bloodlib/build.gradle.kts` tells Gradle to
   look for native libraries under `bloodlib/src/main/jniLibs/arm64-v8a/`, the
   directory `build-aar.sh` copies into. Gradle then packs them into the AAR as
   `jni/arm64-v8a/libhello_jni.so`.
4. The consumer declares `implementation("ph.quisto.bloodlib:hello:0.1.0")` and
   resolves it from `mavenLocal()`. Gradle unpacks the AAR's native libraries
   into the APK at build time. The consumer never sees `libhello_jni.so` in its
   own source tree.

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-hello
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/bloodlib/build/outputs/aar/bloodlib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no `System.loadLibrary`
call. If it builds and prints `bloodAdd(20, 22) = 42`, the AAR path works end to
end.

## Publish

`bloodlib/build.gradle.kts` already has a `maven-publish` publication for
`ph.quisto.bloodlib:hello:0.1.0` (the `local` repository block is unused;
`publishToMavenLocal` writes to `~/.m2`). Publishing to a real repository
needs a signing key and a repository decision, which belongs to the maintainer.
Until then, consumers use `mavenLocal()`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

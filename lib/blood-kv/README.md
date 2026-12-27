# blood-kv SDK (AAR)

Key-value store over the upstream `kv` LSM engine, shipped as an Android
AAR. Each call opens the store, does one operation, and closes it, so no
handle escapes a call.

**Status: device-verified on Blood v0.0.25.** `blood check` and `blood lint`
pass, and the consumer printed `put: true, get: hello, count: 1,
deleted: true, count after delete: 0` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:kv:0.1.0`.

## What it provides

- `KvLib.put(dir, key, value)` — stores bytes under a byte key.
- `KvLib.get(dir, key)` — reads the value, or `null` when the key is missing
  or the store cannot be opened.
- `KvLib.delete(dir, key)` — deletes the key. Returns `true` only when the
  key existed.
- `KvLib.count(dir)` — number of entries, or `-1` when the store cannot be
  opened.

Pass an absolute directory from `getFilesDir()`. The store is created on
first use. `ByteArray` parameters arrive as `jbyteArray` handles and are
unmarshalled through a local JNI vtable service. Failures return
`false` / `null` / `-1`; they never trap.

## Layout

```text
lib/blood-kv/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── kv.blood                  # KvDb exports via provide { std.sys.SystemFs }
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :kvlib and :corelib (../blood-core)
│   └── kvlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/kv/KvLib.kt
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:kv:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/kv/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-kv
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/kvlib/build/outputs/aar/kvlib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `put`, `get`, `count`, `deleted`, and
`count after delete`.

## Gates

See root `README.md` → Gates. The exports `provide { std.sys.SystemFs }`
inside the export body; they take no `needs` row. Absolute paths only:
relative paths resolve against the process working directory, which is
not the app's files directory.

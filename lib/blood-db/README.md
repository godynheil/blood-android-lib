# blood-db SDK (AAR)

SQLite over the upstream `bsqlite` engine, shipped as an Android AAR.
Each call opens the database, runs one statement with bound parameters,
and closes it, so no handle escapes a call.

**Status: device-verified on Blood v0.0.25.** `blood check` and `blood lint`
pass, and the consumer printed `put: true, get: hello, count: 1,
deleted: true, count after delete: 0` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:db:0.1.0`.

## What it provides

- `DbLib.put(path, key, value)` — stores bytes under a byte key.
- `DbLib.get(path, key)` — reads the value, or `null` when the key is
  missing or the database cannot be opened.
- `DbLib.delete(path, key)` — deletes the key. Returns `true` only when
  the key existed.
- `DbLib.count(path)` — number of entries, or `-1` when the database
  cannot be opened.

Pass an absolute file path from `getFilesDir()`; the parent directory
is created on first use. All SQL goes through `exec_params` /
`query_params` with `OwnedVal` parameters. No string interpolation of
user data into SQL text anywhere in this module. `ByteArray` parameters
arrive as `jbyteArray` handles and are unmarshalled through a local
JNI vtable service. Failures return `false` / `null` / `-1`; they never
trap.

## Layout

```text
lib/blood-db/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── db.blood                  # bsqlite exports via provide { std.sys.SystemFs, std.sys.Clock.Live }
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :dblib and :corelib (../blood-core)
│   └── dblib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/db/DbLib.kt
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:db:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/db/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-db
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/dblib/build/outputs/aar/dblib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `put`, `get`, `count`, `deleted`,
and `count after delete`.

## Gates

See root `README.md` → Gates. The exports `provide { std.sys.SystemFs,
std.sys.Clock.Live }` inside the export body; they take no `needs` row.
`Database.open` is read-only; use `Database.open_rw` for writes.
Absolute paths only: relative paths resolve against the process working
directory, not the app's files directory.

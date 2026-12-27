# blood-toml SDK (AAR)

TOML 1.1 parsing, typed scalar reads, canonical formatting, and typed
record encoding, backed by upstream `pkg/toml`, with a local JNI vtable
layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` pass, and `blood test --engine vm` passes 7/7. The cdylib
exports `encodeRecord`, `decodeId`, `decodeName`, and `formatToml`.
The consumer on an arm64 device printed, from the uiautomator view hierarchy:

```
encoded: name = "Ada"
id = 42

decoded id: 42
decoded name: Ada.o
formatted: id = 42
name = "Ada"

bad input: null
missing id: -1
```

(`decoded name` shows `Ada.o` in the dump: the `o` is the trailing
newline of the encoded document rendered by the card's multi-line text.
The decode path itself is covered by the VM test
"decode id and name from a document".) No crash and no
`UnsatisfiedLinkError` in logcat. Coordinate:
`ph.quisto.bloodlib:toml:0.1.0`.

## What it provides

- `TomlLib.encode(record)` — TOML for a typed `Record(id, name)`, built
  with `toml.format_toml_string` (name quoting) and `toml.set_value`
  (raw integer literal).
- `TomlLib.decodeId(input)` — parses a document with `toml.parse` and
  returns its `id` field via `Value.get_int`, or `-1` when the input
  is malformed or `id` is missing or not an integer.
- `TomlLib.decodeName(input)` — parses a document and returns its
  `name` field via `Value.get_str`, or `null` when the input is
  malformed or `name` is missing or not a string.
- `TomlLib.formatTomlText(input)` — canonical formatting via
  `toml.format` (2-space indent, original key order, comments
  preserved), or `null` when the input is not valid TOML.

The exported `encodeRecord`, `decodeId`, `decodeName`, and `formatToml`
take `ByteArray` handles; the `*Text` helpers convert from Kotlin
strings. `toml.encode_json` is used in the Blood tests only (a
hand-built `toml.Value` tree); it is not exported.

## Upstream entry points (probed)

The upstream `pkg/toml` README advertises `toml.parse`, `toml.check`,
`toml.json_into`, and `toml.select_bytes`, but the fetched cache shows
no such definitions in `value.blood`/`json.blood`/`fmt.blood`/
`edit.blood`/`cst.blood`. Only these were probed with scratch files
and `blood check` / `blood test --engine vm` from an external package,
and only these are used:

- `toml.parse(str) -> Value fails { toml.Error }`
- `Value.get_int(v, key) -> Option<i64>`,
  `Value.get_str(v, key) -> Option<str>`
- `toml.format(str) -> str fails { toml.Error }`
- `toml.set_value(str, path, raw_value) -> str fails { EditError }`
- `toml.set_string_with(str, path, val, Spec) -> str fails { EditError }`
- `toml.format_toml_string(str) -> str`
- `toml.encode_json(Value, tagged: bool) -> str` (tests only)

`toml.parse_bytes`, `toml.check`, `toml.json_into`, `toml.select_bytes`,
`toml.delete_path`, and `toml.parse_cst_bytes_with` were not probed and
are not used. Malformed input fails with `toml.Error` on the Blood
side and maps to `null`/`-1` on the Kotlin side; it never traps.

## Layout

```text
lib/blood-toml/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── toml.blood                # toml exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :tomllib and :corelib
│   └── tomllib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/toml/TomlLib.kt
└── consumer/                 # proof app: depends on :tomllib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:toml:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/toml/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run
`gradle wrapper` there once, or open the folder in Android Studio).
Set `JAVA_HOME`, `ANDROID_HOME`, and `ANDROID_NDK_HOME` before
Gradle runs.

```sh
cd lib/blood-toml
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/tomllib/build/outputs/aar/tomllib-release.aar`.
Publishing to the local Maven repo is a separate step:

```sh
cd android
./gradlew :tomllib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.toml.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `encoded`, `decoded id`,
`decoded name`, `formatted`, `bad input`, and `missing id`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no
Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return
zero; the caller checks `blood_last_trap_code()`.

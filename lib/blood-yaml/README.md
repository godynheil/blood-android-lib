# blood-yaml SDK (AAR)

YAML parsing and encoding backed by upstream `pkg/yaml` (YAML 1.2.2 Core
Schema), with a local JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood test --engine vm` (6/6) pass, and the cdylib exports
`encodeRecord`, `decodeId`, `formatDocument`, and `readI64Field`. The
consumer on an arm64 device printed `encoded=id: 42`,
`name: Ada`, `decoded id: 42`, `formatted=id: 42`, `name: Ada`,
`bad input: null`, `field id: 42`, `missing field: -1`, with no crash
and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:yaml:0.1.0`.

## What it provides

- `YamlLib.encode(record)` — YAML for a typed `Record`, re-emitted
  through `yaml.emit` so the wire form is canonical
  (`id: <u64>\nname: "<str>"\n`).
- `YamlLib.decodeId(input)` — decodes a document and returns its `id`
  field, or `-1` when the input is malformed or `id` is missing or
  non-integer.
- `YamlLib.formatDocumentText(input)` — re-emits a YAML document through
  `yaml.emit`, or `null` when the input is not valid YAML.
- `YamlLib.readI64FieldText(input, field)` — reads one `i64` field via
  `Doc.get` + `Doc.as_i64`, or `-1` when it is missing, non-integer, or
  the document is malformed.

Malformed input fails the parse on the Blood side and maps to
`null`/`-1` on the Kotlin side; it never traps. Pure compute only: parse
and encode. No rendering, no networking, no auth, no crypto, no TLS.

## Layout

```text
lib/blood-yaml/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── yaml.blood                # pkg/yaml exports + local JniCall vtable service
├── package.blood             # blood_yaml, depends on upstream pkg/yaml
├── package.lock              # pinned to refs/tags/v0.0.25
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :yamllib and :corelib
│   └── yamllib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/yaml/YamlLib.kt
└── consumer/                 # proof app: depends on :yamllib and :corelib
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:yaml:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/yaml/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; `JAVA_HOME` set to a JDK 17. The Gradle wrapper in
`android/` also includes `:corelib` from `../blood-core`.

```sh
cd lib/blood-yaml
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/yamllib/build/outputs/aar/yamllib-release.aar`.
Publish to the local Maven repository for the consumer with
`cd android && ./gradlew :yamllib:publishToMavenLocal`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.yaml.consumer/.MainActivity
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `encoded`, `decoded id`,
`formatted`, `bad input`, `field id`, and `missing field`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle
plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the
caller checks `blood_last_trap_code()`.

# blood-all: one AAR + a BOM

Two ways to take the three libraries as a single dependency:

1. **One AAR** (`blood-all`): all three facades and all three `.so` files
   in a single `blood-all-release.aar`.
2. **A BOM** (`bom`): a platform that pins `hello`, `parser`, and `checksum`
   to one version, so a consumer adds version-less dependencies.

**Status: device-verified on Blood v0.0.25.** The three native libraries this
bundles build and pass `blood test` (hello 1/1, parser 5/5, checksum 2/2).
This module itself has no Blood package of its own, so there is nothing to
`blood test` here. The combined AAR and the BOM publish to `~/.m2` as
`ph.quisto.bloodlib:all:0.1.0` and `ph.quisto.bloodlib:bom:0.1.0`, and the
consumer prints all three results on an arm64 device.

## Why both

- The **BOM** is the recommended path. The three libraries are independent
  (no inter-library dependencies), so consumers can take just `parser` or
  just `checksum`, and versions stay aligned.
- The **combined AAR** exists for consumers who want one artifact and one
  `implementation(...)` line. It re-publishes the same three `.so` files
  under one namespace. If a library is ever split, versioned, or used alone,
  the BOM path wins.

## What the combined AAR contains

| Facade | Class | Native library |
|---|---|---|
| `ph.quisto.bloodlib.hello.BloodLib` | `BloodLib` | `libhello_jni.so` |
| `ph.quisto.bloodlib.parser.ParserLib` | `ParserLib` | `libparser_jni.so` |
| `ph.quisto.bloodlib.checksum.SharedCore` | `SharedCore` | `libshared_core.so` |

`alllib` copies the three facades verbatim; `BloodLib` loads all three
libraries in one place.

## Layout

```text
lib/blood-all/
├── README.md
├── build-all-aar.sh        # maintainer: 3x blood build -> jniLibs -> assembleRelease
├── android/
│   ├── build.gradle.kts
│   ├── settings.gradle.kts # includes only :alllib
│   └── alllib/
│       ├── build.gradle.kts
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/
│               ├── all/BloodLib.kt
│               ├── hello/BloodLib.kt
│               ├── parser/ParserLib.kt
│               └── checksum/SharedCore.kt
├── bom/
│   └── build.gradle.kts    # java-platform BOM: ph.quisto.bloodlib:hello, :parser, :checksum
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:all:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/all/consumer/MainActivity.kt
```

## Use the combined AAR (consumer)

```kotlin
dependencies {
    implementation("ph.quisto.bloodlib:all:0.1.0")
}
```

## Use the BOM instead (recommended)

```kotlin
dependencies {
    // Import the BOM for the Blood platform
    implementation(platform("ph.quisto.bloodlib:bom:0.1.0"))

    // Declare the dependencies for the Blood libraries you want to use.
    // For example, declare the dependencies for hello, parser, and checksum.
    implementation("ph.quisto.bloodlib:hello")
    implementation("ph.quisto.bloodlib:parser")
    implementation("ph.quisto.bloodlib:checksum")
}
```

The BOM is a `java-platform` publication (see `bom/build.gradle.kts`). It
manages only the three `ph.quisto.bloodlib` artifacts; it does not pin Kotlin
or the Android Gradle plugin. It is not an AAR and ships no native code, and
it cannot be combined with the `blood-all` AAR in the same app: that AAR
re-publishes the same three facades, so the two would clash on class names.
Pick one. It also does not cover the other 37 libs; those need an explicit
`:0.1.0` version.

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-all
./build-all-aar.sh           # 3x blood build -> jniLibs -> alllib-release.aar
```

Output: `android/alllib/build/outputs/aar/blood-all-release.aar`.

The BOM is published separately, and nothing else publishes it:

```sh
cd lib/blood-all/bom
./gradlew.bat publishToMavenLocal
```

That writes `bom-0.1.0.pom` and `bom-0.1.0.module` to `~/.m2`. The
`settings.gradle.kts` in this directory puts `mavenLocal()` first, because
the constraints in `build.gradle.kts` reference the three AARs already
published there. Without this step a consumer that declares
`implementation(platform("ph.quisto.bloodlib:bom:0.1.0"))` fails to
resolve; the AAR build scripts do not publish the BOM.

The consumer in `consumer/` exercises the combined AAR, not the BOM. To
prove the BOM path instead, copy that consumer and change its dependency
to the platform plus the three versionless artifacts, as in "Use the BOM
instead" above. `apps/blood-bench` already does exactly that and is the
live proof that versionless resolution works.

The individual libraries are unaffected: `lib/blood-hello`, `lib/blood-parser`,
and `lib/blood-checksum` still build their own AARs with their own scripts.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

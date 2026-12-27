# blood-archive SDK (AAR)

On-device archives for Android: list ZIP and TAR entries and read one
entry's bytes, backed by upstream `pkg/zip` and `pkg/tar`, with a local
JNI vtable layer for `jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` (0 findings) pass, and `blood test --engine vm` passes
7/7. The cdylib exports `zipList`, `zipEntryBytes`, `tarList`, and
`tarEntryBytes`. The consumer on an arm64 device printed
`zip entries: hello.txt, notes/today`, `zip hello.txt: hello`,
`zip missing: null`, `zip bad input: null`, `tar entries: notes/today`,
`tar notes/today: hello`, `tar bad input: null`.
Coordinate: `ph.quisto.bloodlib:archive:0.1.0`.

## What it provides

- `ArchiveLib.zipList(data)` — entry paths of a ZIP archive, one per
  line, in central-directory order, or `null` when the input is not a
  valid archive or exceeds the safety limits.
- `ArchiveLib.zipEntryBytesText(data, path)` — one ZIP entry's bytes by
  exact path, or `null` when the archive is invalid, the entry is
  missing, or it exceeds the limits. The decode verifies declared size
  and CRC-32 before the bytes are returned.
- `ArchiveLib.tarList(data)` — entry paths of a TAR archive, one per
  line, in archive order, or `null` when the input is not a valid
  archive, contains an unsafe path, or exceeds the limits.
- `ArchiveLib.tarEntryBytesText(data, path)` — one regular-file TAR
  entry's bytes by exact path, or `null` when the archive is invalid,
  the entry is missing or not a regular file, or it exceeds the
  limits. Every path in the archive is validated before the named
  entry is returned.

`ByteArray` parameters arrive as `jbyteArray` handles and are
unmarshalled through a local `JniCall` vtable service (slots 171/200/
167, plus 176/208 for byte results). Invalid input returns `null`;
the native exports never trap.

## Safety

Nothing here touches the filesystem. An archive is read from memory
and at most one entry's bytes are returned, so extraction cannot
write outside a target directory — there is no path resolution, no
file creation, and no symlink following. The caller owns any
on-disk writes and must re-check returned paths before using them.

Limits enforced natively, tighter than the upstream defaults:

| Limit | Value |
|---|---|
| Input archive size | 1 MiB |
| Entry count | 1024 |
| One entry's uncompressed bytes | 1 MiB |
| Aggregate declared ZIP sizes | 4 MiB |

TAR paths are validated with `tar.Options.extract()`: absolute paths,
drive prefixes, NUL bytes, backslashes, and every `..` component are
refused, as are duplicate paths and writes through symlink ancestors.
ZIP parsing refuses encryption, split archives, and compression
methods other than stored and raw DEFLATE, and refuses duplicate or
non-UTF-8 names.

`lz4`, `snappy`, `brotli`, and `xz` were probed and dropped: they are
standalone codecs (lz4/snappy/xz round-trip in memory; brotli is
decode-only), not archive containers, and nothing in this module
consumes them. There is no `zstd` package upstream. No networking, no
auth, no crypto, no TLS.

## Layout

```text
lib/blood-archive/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── archive.blood             # zip/tar exports + local JniCall vtable service
├── package.blood
├── package.lock
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :archivelib and :corelib
│   └── archivelib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/archive/ArchiveLib.kt
└── consumer/                 # proof app: mavenLocal only, :app only
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:archive:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/archive/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set; JDK 17.

```sh
cd lib/blood-archive
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Then publish to the local Maven repository:

```sh
cd android
./gradlew :archivelib:publishToMavenLocal
```

Output: `android/archivelib/build/outputs/aar/archivelib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It builds a stored ZIP and a USTAR TAR in
memory and prints the `zip entries`, `zip hello.txt`, `zip missing`,
`zip bad input`, `tar entries`, `tar notes/today`, and `tar bad input`
lines.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no
Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return
zero; the caller checks `blood_last_trap_code()`.

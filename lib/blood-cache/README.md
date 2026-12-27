# blood-cache SDK (AAR)

Bounded in-memory cache with deterministic eviction, backed by upstream
`pkg/cache` (`Lru` and `Cache`), with a local JNI vtable layer for
`jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check`, `blood lint`
(0 findings), and `blood test --engine vm` (8/8) pass, and the cdylib
exports `runLruOps`, `runCacheOps`, `runTinyLfuOps`, and `lruSizeAfter`.
The consumer on an arm64 device printed the LRU eviction trace
(`GET 1 hit 10`, `GET 2 miss`, `hits=2 misses=1 size=2 capacity=2`),
TTL expiry on the logical clock (`hits=1 misses=1`), the TinyLFU
trace, `size after 3 puts (cap 2): 2`, and `bad input: null`, with no
crash and no `UnsatisfiedLinkError`.
Coordinate: `ph.quisto.bloodlib:cache:0.1.0`.

This is an in-memory cache only. Every export builds a fresh cache
from a `ByteArray` op list and returns the result in one call; nothing
is persisted and no state survives between calls. Pure compute: no
host caps, no networking, no auth, no crypto, no TLS.

## What it provides

- `CacheLib.runLruOpsText(capacity, script)` — replays an op list
  against a fresh `cache.Lru<u64, u64>` and returns one line per
  `GET`/`DEL` plus a final `hits=… misses=… size=… capacity=…` summary,
  or `null` when the capacity is not positive or the op list is
  malformed.
- `CacheLib.runCacheOpsText(capacity, script)` — same replay against a
  fresh `cache.Cache<u64, u64>` with the `Lru` policy, including
  `PUT_TTL` and `ADVANCE` on a logical clock that starts at 0.
- `CacheLib.runTinyLfuOpsText(capacity, script)` — same replay against
  a fresh `Cache` with the `TinyLfu` policy.
- `CacheLib.lruSizeAfterText(capacity, script)` — replays an LRU op
  list and returns the final size, or `-1` when the capacity is
  invalid or the op list is malformed.

The op list is one op per line:

```text
PUT key value            put (LRU and Cache)
PUT_TTL key value ttl   put_with_ttl (Cache only; ttl in logical ns)
GET key                 lookup; a hit promotes the entry (LRU)
ADVANCE delta           advance the logical clock (Cache only)
DEL key                 remove
```

Keys and values are `u64`. TTL expiry is driven only by `ADVANCE`, so
results are deterministic. Malformed input returns `null`/`-1` on the
Blood side; exports never trap.

## Layout

```text
lib/blood-cache/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── cache.blood               # pkg/cache exports + local JniCall vtable service
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :cachelib and :corelib
│   └── cachelib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/cache/CacheLib.kt
└── consumer/                 # proof app: depends on the published AAR only
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:cache:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/cache/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-cache
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
./gradlew -p android :cachelib:publishToMavenLocal
```

Output: `android/cachelib/build/outputs/aar/cachelib-release.aar`, and
`ph.quisto.bloodlib:cache:0.1.0` in the local Maven repository.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints the LRU, TTL, TinyLFU, and size
results plus the `null` for malformed input.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in
Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

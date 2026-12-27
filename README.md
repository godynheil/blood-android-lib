# blood-android-lib

Website: https://blood-lib.quisto.ph/

AAR-packaged SDKs and sample apps for using the [Blood](https://github.com/anomalyco/blood)
language on Android. This is a **consumer** project, not a fork: it pins upstream
Blood and builds Android artifacts with the upstream compiler. The libraries in `lib/`
are the deliverable; the apps in `apps/` show the same libraries used directly.

> **Android only, MIT, device-verified on Blood v0.0.25.** Forty AARs in
> `lib/` are published to the local Maven repository
> (`ph.quisto.bloodlib:<short>:0.1.0`), every consumer and the demo build
> from those coordinates with no `project(...)` dependency, and each has
> been installed and run on an arm64 device (SDK 37, arm64-v8a). The
> BOM (`ph.quisto.bloodlib:bom:0.1.0`) is a 41st artifact: a
> `java-platform` that pins `hello`, `parser`, and `checksum` to one
> version. It is not an AAR; it publishes as a POM only.
> Blood itself is pre-alpha: no backward compatibility before 1.0. The
> AARs are published on GitHub (GitHub Packages) for testing and
> evaluation only, not as a production distribution, which is why they
> are not published to Maven Central. Gated modules (`blood-http`,
> `blood-db`, `blood-kv`) are built too: their exports `provide`
> concrete host layers
> (`std.sys.SystemFs`, `std.sys.Clock.Live`, `std.sys.Host`) inside the
> export, which v0.0.25 allows. Only `blood-audio`, `blood-ui`,
> `blood-grpc`, and `blood-tls` stay deferred: `grpc` and `tls` cannot be
> added at all, and `audio`/`ui` are out of scope for now.

## Gates (verified against upstream docs; v0.0.23 snapshot at `1da1b07`, CI pins v0.0.25)

- **arm64 only.** The only Android target is `android-arm64`
  (`aarch64-unknown-linux-android28`). Before installing, `adb shell getprop
  ro.product.cpu.abilist` must list `arm64-v8a` — native or translated.
- **NDK API 28+.** `android` defaults to API 28; `android<N>` requires N >= 28. Set
  `ANDROID_NDK_HOME`, `ANDROID_HOME` or `BLOOD_CC` when linking.
- **Outputs:** `exe`, `cdylib`, `dylib`, `ir`. No `staticlib` on Android.
- **No Gradle plugin.** For direct samples, packaging is manual: `blood build` produces
  the `.so`, you copy it into `jniLibs/`, and Gradle assembles the APK. The `lib/` libraries pre-package that `.so` into an AAR so consumers only add a dependency:
  `implementation("ph.quisto.bloodlib:hello:0.1.0")`. The AAR cannot eliminate the
  `.so`; it hides it under `jni/arm64-v8a/` inside the AAR, and the Kotlin facade
  calls `System.loadLibrary` for the consumer.
- **No auth, tokens, crypto or TLS in Blood code.** Upstream's crypto/TLS is unaudited and
  the ownership checker has known gaps. Even after verification, keep auth and
  secrets in Kotlin; Blood code here handles parsing, checksums, and native
  compute only.
- **Host caveat.** Upstream's Windows host is experimental; the tested cross-build path is
  macOS/Linux. CI builds on Linux only. This scaffold was written on Windows —
  expect friction.
- **Pin and changelog every compiler bump.** See "Upstream tracking" below.

## Plan and CI

Phases and tasks, with exit criteria and a verified toolchain baseline,
are tracked in the project history. Phases 0–7 pass on device; Phase 8
(gated foundations) is blocked by the v0.0.25 export-capability rule.

CI lives in `.github/workflows/`: `docs.yml` runs static checks today
(stale names, false claims, audit inventory completeness); `build.yml`
builds the AARs and the demo on Linux. A local git repository exists in
this folder, but nothing has been pushed to GitHub yet, so no workflow
has run; run `.github/scripts/build-all.sh` locally until a remote is
decided on.

## Layout

```text
blood-android-lib/
├── README.md
├── LICENSE
├── SECURITY.md
├── USE_CASES.md
├── .gitignore
├── pkg/                        # shared Blood packages
├── apps/                       # one standalone sample per use case (direct .so via jniLibs)
│   ├── blood-hello/              # Phase 1 — device-verified
│   ├── blood-parser/             # Phase 5 — device-verified
│   └── blood-checksum/           # Phase 5 — device-verified
├── lib/                        # AAR-packaged libraries (device-verified)
│   ├── blood-hello/              # AAR form of apps/blood-hello
│   ├── blood-parser/             # AAR form of apps/blood-parser
│   ├── blood-checksum/            # AAR form of apps/blood-checksum; desktop/wasm are test oracles only
│   ├── blood-all/           # one combined AAR (all three) + a BOM
│   ├── blood-core/              # Kotlin-only init, errors, capability detection
│   ├── blood-jni/                # trap-code check over the C-ABI slice
│   ├── blood-runtime/            # thread enter/leave, lifecycle
│   ├── blood-memory/             # NativeHandleRegistry ownership tracking
│   ├── blood-buffer/             # NativeBuffer direct buffers
│   ├── blood-platform/          # ABI/API gate, lifecycle adapters
│   ├── blood-json/               # std.json encode/decode behind a Kotlin facade
│   ├── blood-compress/           # deflate + zip list
│   └── blood-protobuf/           # proto encode/decode behind a Kotlin facade
│   └── blood-kv/                 # kv LSM store: put / get / delete / count
│   └── blood-db/                 # bsqlite key/value store: put / get / delete / count
│   └── blood-http/               # http client: getStatus / getBody / postStatus
├── tools/                      # desktop-only maintainer tools (not Android deliverables)
│   ├── verify-parser/           # property tests for the 12-byte header
│   └── packager/                # tar + deflate asset packager
└── demos/                      # consumer apps over the libraries (device-verified)
    └── blood-demo/               # one app calling all three library facades
```

Each unit is **standalone** — its own `package.blood`, README and build steps — following
upstream's `examples/` convention. Run `blood` commands from inside a sample or SDK
directory. There is no root `workspace.blood` yet; a root workspace can be added later,
once every `apps/` directory holds a real package.

## SDKs

| SDK | Overview | Coordinate | Status | README |
|---|---|---|---|---|
| [blood-hello](lib/blood-hello/) | Arithmetic through JNI: `bloodAdd` | `ph.quisto.bloodlib:hello:0.1.0` | Device-verified | [README](lib/blood-hello/README.md) |
| [blood-parser](lib/blood-parser/) | 12-byte wire header parser (magic, version, payload length) | `ph.quisto.bloodlib:parser:0.1.0` | Device-verified | [README](lib/blood-parser/README.md) |
| [blood-checksum](lib/blood-checksum/) | FNV-1a 64-bit checksum; desktop and wasm shells are test oracles | `ph.quisto.bloodlib:checksum:0.1.0` | Device-verified | [README](lib/blood-checksum/README.md) |
| [blood-all](lib/blood-all/) | One combined AAR with all three facades, plus a BOM | `ph.quisto.bloodlib:all:0.1.0` / `ph.quisto.bloodlib:bom:0.1.0` | Device-verified | [README](lib/blood-all/README.md) |
| [blood-core](lib/blood-core/) | Kotlin-only init, errors, capability detection | `ph.quisto.bloodlib:core:0.1.0` | Device-verified | [README](lib/blood-core/README.md) |
| [blood-jni](lib/blood-jni/) | Trap-code check over the C-ABI slice | `ph.quisto.bloodlib:jni:0.1.0` | Device-verified | [README](lib/blood-jni/README.md) |
| [blood-runtime](lib/blood-runtime/) | Thread enter/leave, lifecycle | `ph.quisto.bloodlib:runtime:0.1.0` | Device-verified | [README](lib/blood-runtime/README.md) |
| [blood-memory](lib/blood-memory/) | Native handle ownership tracking | `ph.quisto.bloodlib:memory:0.1.0` | Device-verified | [README](lib/blood-memory/README.md) |
| [blood-buffer](lib/blood-buffer/) | `NativeBuffer` direct buffers | `ph.quisto.bloodlib:buffer:0.1.0` | Device-verified | [README](lib/blood-buffer/README.md) |
| [blood-platform](lib/blood-platform/) | ABI/API gate, lifecycle adapters | `ph.quisto.bloodlib:platform:0.1.0` | Device-verified | [README](lib/blood-platform/README.md) |
| [blood-json](lib/blood-json/) | `std.json` encode/decode behind a Kotlin facade | `ph.quisto.bloodlib:json:0.1.0` | Device-verified | [README](lib/blood-json/README.md) |
| [blood-compress](lib/blood-compress/) | Deflate round-trips and ZIP entry listing | `ph.quisto.bloodlib:compress:0.1.0` | Device-verified | [README](lib/blood-compress/README.md) |
| [blood-protobuf](lib/blood-protobuf/) | `proto` wire codecs behind a Kotlin facade | `ph.quisto.bloodlib:protobuf:0.1.0` | Device-verified | [README](lib/blood-protobuf/README.md) |
| [blood-kv](lib/blood-kv/) | `kv` LSM store: `put` / `get` / `delete` / `count` | `ph.quisto.bloodlib:kv:0.1.0` | Device-verified | [README](lib/blood-kv/README.md) |
| [blood-db](lib/blood-db/) | `bsqlite` key/value store with bound parameters | `ph.quisto.bloodlib:db:0.1.0` | Device-verified | [README](lib/blood-db/README.md) |
| [blood-http](lib/blood-http/) | `http` client: `getStatus` / `getBody` / `postStatus` | `ph.quisto.bloodlib:http:0.1.0` | Device-verified | [README](lib/blood-http/README.md) |
| [blood-ansi](lib/blood-ansi/) | Strip and count ANSI control sequences | `ph.quisto.bloodlib:ansi:0.1.0` | Device-verified | [README](lib/blood-ansi/README.md) |
| [blood-archive](lib/blood-archive/) | ZIP/TAR list and single-entry read, with path-traversal limits | `ph.quisto.bloodlib:archive:0.1.0` | Device-verified | [README](lib/blood-archive/README.md) |
| [blood-binfmt](lib/blood-binfmt/) | ELF / ar identification, entry point, DWARF line lookup | `ph.quisto.bloodlib:binfmt:0.1.0` | Device-verified | [README](lib/blood-binfmt/README.md) |
| [blood-bitmap](lib/blood-bitmap/) | Dense and Roaring bitmap set math: AND / OR / XOR | `ph.quisto.bloodlib:bitmap:0.1.0` | Device-verified | [README](lib/blood-bitmap/README.md) |
| [blood-cbor](lib/blood-cbor/) | CBOR encode/decode and field reads | `ph.quisto.bloodlib:cbor:0.1.0` | Device-verified | [README](lib/blood-cbor/README.md) |
| [blood-codecs](lib/blood-codecs/) | FLAC and FFV1 lossless encode/decode | `ph.quisto.bloodlib:codecs:0.1.0` | Device-verified | [README](lib/blood-codecs/README.md) |
| [blood-csv](lib/blood-csv/) | CSV row/column counts, cell reads, row writing | `ph.quisto.bloodlib:csv:0.1.0` | Device-verified | [README](lib/blood-csv/README.md) |
| [blood-image](lib/blood-image/) | PNG/JPEG decode, resize, encode, color filtering | `ph.quisto.bloodlib:image:0.1.0` | Device-verified | [README](lib/blood-image/README.md) |
| [blood-lua](lib/blood-lua/) | Sandboxed Lua 5.1 eval and script runs | `ph.quisto.bloodlib:lua:0.1.0` | Device-verified | [README](lib/blood-lua/README.md) |
| [blood-motion](lib/blood-motion/) | Springs, easing, and sequence interpolation | `ph.quisto.bloodlib:motion:0.1.0` | Device-verified | [README](lib/blood-motion/README.md) |
| [blood-msgpack](lib/blood-msgpack/) | MessagePack encode/decode, field reads, timestamps | `ph.quisto.bloodlib:msgpack:0.1.0` | Device-verified | [README](lib/blood-msgpack/README.md) |
| [blood-pdf](lib/blood-pdf/) | PDF page count and text extraction | `ph.quisto.bloodlib:pdf:0.1.0` | Device-verified | [README](lib/blood-pdf/README.md) |
| [blood-semver](lib/blood-semver/) | Semver parse/compare/match, U128 add | `ph.quisto.bloodlib:semver:0.1.0` | Device-verified | [README](lib/blood-semver/README.md) |
| [blood-sketch](lib/blood-sketch/) | HLL, Bloom, Count-Min, KLL, Prometheus text | `ph.quisto.bloodlib:sketch:0.1.0` | Device-verified | [README](lib/blood-sketch/README.md) |
| [blood-svg](lib/blood-svg/) | SVG parse, describe, and 256x256 render | `ph.quisto.bloodlib:svg:0.1.0` | Device-verified | [README](lib/blood-svg/README.md) |
| [blood-toml](lib/blood-toml/) | TOML parse and encode | `ph.quisto.bloodlib:toml:0.1.0` | Device-verified | [README](lib/blood-toml/README.md) |
| [blood-yaml](lib/blood-yaml/) | YAML parse and field reads | `ph.quisto.bloodlib:yaml:0.1.0` | Device-verified | [README](lib/blood-yaml/README.md) |
| [blood-decimal](lib/blood-decimal/) | Exact decimal arithmetic, no floats | `ph.quisto.bloodlib:decimal:0.1.0` | Device-verified | [README](lib/blood-decimal/README.md) |
| [blood-rational](lib/blood-rational/) | Exact rational arithmetic | `ph.quisto.bloodlib:rational:0.1.0` | Device-verified | [README](lib/blood-rational/README.md) |
| [blood-math](lib/blood-math/) | Vectors, rotations, dot product, length | `ph.quisto.bloodlib:math:0.1.0` | Device-verified | [README](lib/blood-math/README.md) |
| [blood-regex](lib/blood-regex/) | Regex match, find, and count | `ph.quisto.bloodlib:regex:0.1.0` | Device-verified | [README](lib/blood-regex/README.md) |
| [blood-jsonrpc](lib/blood-jsonrpc/) | JSON-RPC message shaping only | `ph.quisto.bloodlib:jsonrpc:0.1.0` | Device-verified | [README](lib/blood-jsonrpc/README.md) |
| [blood-cache](lib/blood-cache/) | LRU / TTL / TinyLFU in-memory cache | `ph.quisto.bloodlib:cache:0.1.0` | Device-verified | [README](lib/blood-cache/README.md) |
| [blood-graph](lib/blood-graph/) | Graph algorithms: shortest path, reachability, BFS | `ph.quisto.bloodlib:graph:0.1.0` | Device-verified | [README](lib/blood-graph/README.md) |

## BOM: one version for hello, parser, and checksum

`ph.quisto.bloodlib:bom:0.1.0` is a `java-platform` publication that pins
exactly those three artifacts to `0.1.0`. It is the recommended way to take
the three as a group: declare the platform once and the three artifacts
versionless, so a version bump lands in one place.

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

What the BOM does and does not do:

- **Pins only `hello`, `parser`, and `checksum`.** The other 37 libs are
  not managed by it; depend on them with an explicit `:0.1.0` version.
  `apps/blood-bench` is the proof: it consumes the three versionless
  through the BOM and the rest explicitly.
- **It is not an AAR.** No `.so` ships in it, and it cannot be combined
  with the `blood-all` AAR in the same app, because `blood-all` re-publishes
  the same three facades. Pick one: the BOM for independent libraries, or
  `ph.quisto.bloodlib:all:0.1.0` for a single artifact.
- **It does not pin Kotlin or the Android Gradle plugin.** Those stay
  pinned per project, as in every consumer here.
- **It publishes separately from the AARs.** Run
  `./gradlew.bat publishToMavenLocal` in `lib/blood-all/bom/` once before
  building a consumer that uses it; the AAR build scripts do not publish it.
  Its `settings.gradle.kts` resolves `mavenLocal()` first, because the
  constraints reference the three AARs already in `~/.m2`.

## Samples and tools

| Sample | Use case | Status |
|---|---|---|
| `apps/blood-hello` | JNI native core: Blood `cdylib` called from Kotlin, direct `.so` | Device-verified |
| `apps/blood-parser` | Isolation-worthy logic (parser/codec) + desktop property tests | Device-verified |
| `apps/blood-checksum` | One Blood package → Android cdylib, direct `.so` | Device-verified |
| `apps/bloodview-demo` | Blood `ui` View embedded in a Kotlin app | Not built: `ui` is gated and its entry points need host capabilities `@export` cannot declare |
| `apps/native-activity` | Zero-Java NativeActivity + Vulkan renderer | Not built |
| `demos/blood-demo` | One consumer app calling all three library facades | Device-verified |
| `tools/verify-parser` | Desktop property tests for the 12-byte header | 6/6 vm tests |
| `tools/packager` | Desktop tar + deflate asset packager | 4/4 vm tests |

## Upstream tracking

| Date | Upstream | Notes |
|---|---|---|
| 2026-12-27 | v0.0.23 (`1da1b07`) | Initial scaffold. Verified in upstream docs: `android-arm64` target (`docs/targets.md`), C-ABI exports (`docs/guide/ffi.md`), `pkg/jni` (labeled "early"), `pkg/ui/android` (BloodView, NativeActivity, Vulkan host). |
| 2026-12-27 | v0.0.25 | Upstream published a real release (macOS, Linux x86_64/arm64, Windows archives + `SHA256SUMS.txt`). Installed on this machine; all four original packages pass `blood check` / `blood lint` / `blood test --engine vm`, the three Android cdylibs build with their JNI symbols exported, Gradle wrappers assemble every AAR, and all 40 AARs are device-verified on an arm64 device. |
| 2026-12-27 | v0.0.25 | Upgrade from v0.0.24: targeted patch release, no breaking changes (`api-diff.txt`: 0 removed, 0 changed, 0 added). Installed via the verified Windows installer (SHA-256 `5a1b0c39…`); `blood pkg update` moved every `package.lock` from `refs/tags/v0.0.24` to `refs/tags/v0.0.25` (`427981f4`). All 34 native modules pass `blood check` / `blood lint` / `blood test --engine vm` / cdylib build, all 40 AARs and consumers rebuilt, and `blood-all` and `blood-json` run on device. The `pkg/jni` and `pkg/shader` gates still hold. |

## References

- Website: https://blood-lib.quisto.ph/
- License: MIT (`LICENSE`, Copyright (c) 2026 Quisto)
- Security policy: `SECURITY.md`
- Use cases: `USE_CASES.md`
- Upstream repo: https://github.com/anomalyco/blood (MIT; upstream does not take outside PRs)
- Targets: `docs/targets.md` · FFI / C ABI: `docs/guide/ffi.md`
- Android UI host: `pkg/ui/android/README.md` · JNI bindings: `pkg/jni/README.md`
- Host-side rules (buffers, threads, traps): `examples/c-host/README.md`

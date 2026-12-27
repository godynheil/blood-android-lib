# Use cases

What Blood is good at on Android, and what it is not. Each entry names the
SDK that serves it, the upstream capability behind it, and the gate that
limits it. As of 2026-12-27, all 40 libraries in `lib/` are device-verified on
an arm64 device (arm64-v8a) on Blood v0.0.25, including the gated
modules `blood-http`, `blood-db`, and `blood-kv`: their exports `provide`
concrete host layers (`std.sys.SystemFs`, `std.sys.Clock.Live`,
`std.sys.Host`) inside the export, which v0.0.25 allows. Android only;
license MIT.

## 1. JNI native core library

Write isolation-worthy logic in Blood, compile to an arm64 `cdylib`, and
call it from Kotlin through JNI. `lib/blood-hello` proves the boundary;
`lib/blood-parser` and `lib/blood-checksum` show the shape for real logic.

- Protocol/wire/snapshot parsers and validators (untrusted-input parsing)
- Compression, archive, image/audio codecs
- Dictionary, text, scoring, or math-heavy logic
- Deterministic simulation / game rules shared with a server or desktop
- Hot loops where Kotlin/JVM overhead matters

Gate: arm64 only, NDK API 28+, traps return zero. Strings and arrays use
the C-ABI `(ptr, size_t)` slice form, not `pkg/jni`: `blood check`
refuses the fetched `pkg/jni` in v0.0.25.

## 2. Shared logic, one package

One Blood package for the same logic on Android, with thin shells around
the pure function. `lib/blood-checksum` does this for an FNV-1a checksum:
the Android AAR is the deliverable, and the desktop `exe` and WebAssembly
`cdylib` shells are maintainer test oracles only. This project is
Android-only; iOS, desktop, and browser builds are not deliverables.

Non-UI logic only. WebAssembly is single-threaded.

## 3. Native UI module inside a Kotlin app (BloodView)

Blood renders a self-contained GPU surface/screen (own layout, text,
controls via `ui.kit`) hosted in a normal Activity; Kotlin owns the rest
of the app. Planned as `apps/bloodview-demo` (gated: `blood pkg add ui`
returns "authority approval required").

Gate: requires copying upstream's C23 host files. Compile SDK 30+,
min SDK 28, R8 keep rule, `JNI_OnLoad` registration.

## 4. Standalone Blood app (zero-Java NativeActivity)

One APK with just the Blood `.so` plus the Vulkan renderer: demos,
prototypes, kiosk/internal tools, small games. Planned as
`apps/native-activity`.

Niche by design: no AndroidX, Compose, or Play ecosystem.

## 5. Verifiers, reference implementations, test oracles

Desktop builds of protocol parsers, rule engines, or model-checked state
machines (`pkg/verify`: exhaustive exploration, liveness, conformance,
linearizability, property testing) to cross-check a production Android
implementation. `verify` is fetchable in v0.0.25 (dry-run would add); the
first use is a property-test oracle for `lib/blood-parser`. Desktop-only.
An oracle, not an Android feature.

## 6. Desktop asset tooling

CLIs for APK asset conversion, dictionary/pak building, and integrity
checks, using Blood's zip, tar, brotli, lz4, xz, snappy, image, and
audio code. Planned as `tools/*`. All of `zip`, `tar`,
`lz4`, `snappy`, `brotli`, and `xz` are fetchable in v0.0.25; `audio` is
gated on authority approval; `std.compress` exists but with a nested
API (`std.compress.deflate.*`), not a flat name. The on-device form of
this entry is entry 13.

No `zstd`: there is no upstream package. Desktop-only.

## 7. Embedded local store (offline-first)

An on-device SQLite/KV data layer shipped as a `cdylib`, with Kotlin
owning the UI and lifecycle. `lib/blood-db` wraps `pkg/bsqlite` and
`lib/blood-kv` wraps `pkg/kv`; both are device-verified. `pkg/sql` is
also gated but needs a `Db` driver layer that does not exist for SQLite
yet, so it is not used. `pkg/cache`, `pkg/parquet`, and `pkg/arrow` are
fetchable but not built.

Not a Room replacement claim. Persistence across process death and
storage relocation must be tested, not assumed: the crash-recovery
test set (termination mid-write, disk-full) is still open.

## 8. Offline document and data-format import

Parse, inspect, and convert local files without uploading them: CSV, TOML,
YAML, XML, Markdown, PDF, SVG, HTML, CBOR, MessagePack, protobuf, config
files. Candidate packages: `pkg/csv`, `pkg/toml`, `pkg/yaml`, `pkg/xml`,
`pkg/md`, `pkg/pdf`, `pkg/svg`, `pkg/html`, `pkg/cbor`, `pkg/msgpack`,
`pkg/proto`, `pkg/config`, `pkg/binfmt`. All are fetchable in v0.0.25
(exit 0, no caps needed); `pkg/config` needs caps. None is built yet.

Not built yet. Parser coverage and fidelity are unproven; claim
parse/convert only, not rendering.

## 9. Offline text and code search

Fuzzy search, syntax-aware diff, and indexing over bundled or local
documents and code, with Kotlin rendering the UI. Candidate packages:
`pkg/trie`, `pkg/fuzzy`, `pkg/regex`, `pkg/tree_sitter`, `pkg/grammar`,
`pkg/syntax`, `pkg/diff`, `pkg/sketch`, `pkg/graph`.

Not built yet. Grammar coverage is unverified.

## 10. Deterministic local numeric analytics

On-device record processing without uploading data: linear algebra,
clustering, exact decimal/rational math, schedules. Candidate packages:
`pkg/math`, `pkg/blas`, `pkg/kmeans`, `pkg/decimal`, `pkg/rational`,
`pkg/noise`, `pkg/timeline`, `pkg/schedule`, plus `PoolTasks`/`par_map`
for batches.

Not built yet. CPU-only; no Android performance evidence. `pkg/gguf`
alone is not an inference engine.

## 11. Bounded local work pool and scheduler

Kotlin/WorkManager owns lifecycle and wake decisions; Blood does queue,
deadline, and retry math. Candidate: `scope`/`fork`/`PoolTasks`,
`Channel`, `Mutex`, `Shared`, `pkg/schedule`, `pkg/timeline`, `pkg/time`,
`pkg/ratelimit`.

Not built yet. Cannot override Doze or background restrictions.
Synchronous `@export` only.

## 12. On-device image pipeline

Decode, resize, and encode images natively, then hand Kotlin a `ByteArray`.
`pkg/image` ships `image.cabi`, a C ABI that is JNI-friendly, so the
`jbyteArray` unmarshalling already used by `blood-parser` applies.
`pkg/color` adds color spaces, corrections, and `.cube` LUTs; `pkg/shader`
runs CPU fragment effects. Thumbnails, pre-upload transcode, and offline
photo filters. This serves the spec's absent `thumbnail` name.

Not built yet. The fidelity gate applies: decode/encode round-trip and
resize quality must be proven on device before any claim.

## 13. On-device archives (import/export bundles)

Open and build ZIP/TAR archives natively: `pkg/zip`, `pkg/tar`, `pkg/lz4`,
`pkg/snappy`, `pkg/brotli`, `pkg/xz` are all fetchable. CBZ readers,
document packs, mod packs, and share-blobs. The desktop form of this is
already covered by `tools/packager`; the on-device form is missing.

Not built yet. Archive extraction enforces path-traversal prevention,
entry-count, and size limits, the same rule `tools/packager` uses.

## 14. Offline audio codecs

Lossless recording compression and archival with `pkg/flac` (read and
write) and `pkg/ffv1` (lossless video frames). No `pkg/opus`: it is not
fetchable. Audio synthesis (`pkg/audio`, `pkg/audio.sfx`) is gated on
authority approval and is a separate entry below.

Not built yet. No `pkg/audio` dependency; the codecs are pure compute.

## 15. Compact set and segment math

Dense and Roaring bitmaps from `pkg/bitmap` for offline audience
segments, blocklists, and permission/ID sets with AND/OR ops. `pkg/trie`
covers radix tries and IP routing tables.

Not built yet. Pure compute, no host caps.

## 16. Local telemetry aggregation

Collect on-device, ship compact summaries: `pkg/sketch` (HyperLogLog,
KLL, Count-Min, Bloom/cuckoo) plus `pkg/metrics` for Prometheus
formats. The upload stays in Kotlin.

Not built yet. Pure compute, no host caps.

## 17. Sandboxed embedded scripting

`pkg/lua` (Lua 5.1) for plugin/user-script engines, game modding, and
automation rules. Upstream marks it "early": expect bugs and changes.
The sandbox boundary is the package's own; it is not a security claim.

Not built yet. A script that can write files needs `std.sys.Fs`, which
the export provides only through a concrete layer, as in `blood-kv`.

## 18. On-device binary inspection

`pkg/binfmt` reads ELF, archives, and DWARF line tables. Offline crash
symbolication of `.so` stack traces and in-app dev tools.

Not built yet. Parse/convert only; no rendering claim.

## 19. Version and compatibility math

`pkg/semver` for plugin/update compatibility checks and `pkg/uint` for
exact 128/256/512-bit unsigned math. Both add cleanly (dry-run exit 0,
probed 2026-12-27). `pkg/bigint` does not exist; do not claim it.

Not built yet. Pure compute, no host caps.

## 20. Native motion math

`pkg/motion` (springs, easing, sequences) for deterministic animation
solvers that drive Compose UI. `pkg/timeline` covers frame and shutter
timing for video.

Not built yet. CPU-only; no Android performance evidence.

## 21. ANSI and terminal text

`pkg/ansi` finds terminal control sequences in text, for rendering
ANSI-colored logs in-app. `pkg/vt` also adds cleanly (dry-run exit 0,
probed 2026-12-27), so both are fetchable; neither is built yet.

Not built yet. Parse only; rendering claims need device proof.

## 22. Offline vector rendering

`pkg/svg` parses SVG and draws it on the CPU. Parse/convert first;
rendering claims only after fidelity is proven on device, the same
discipline as entry 8.

Not built yet.

## 23. Offline math layout

`pkg/math.tex` parses and lays out LaTeX math. Education and science
apps that need offline typesetting. It adds cleanly (dry-run exit 0,
probed 2026-12-27).

Not built yet. Pure compute, no host caps.

## Real but gated (Phase-8-style candidates)

These need caps or callbacks, like `blood-http`/`blood-db`/`blood-kv`
did before the `provide`-inside-export pattern was proven. Each is a
candidate only; none is built.

- **`pkg/git`** — offline repo browsing: log/status/diff apps. Pairs
  with entry 20's motion math only in the sense that both are
  on-device; the pair is `git` with a UI shell in Kotlin.
- **`pkg/audio` / `pkg/audio.sfx`** — sound synthesis and ready-made
  effects for smaller game APKs. Gated on authority approval.
- **`pkg/diff`** — three-way merges and patches. Gated; entry 9 lists
  it as a candidate, but the probe says it is gated.
- **`pkg/log`** — native log sinks (stderr, files, memory). Gated.
  Needed before any of the above can log from native code.
- **`pkg/terminal` / `pkg/tui`** — terminal screens and full-screen
  terminal apps. Gated.

## What is not a use case here

- **Auth, tokens, crypto, TLS, JWT.** Unaudited upstream (`std.crypto`,
  `pkg/tls`, `pkg/jwt`, `pkg/bls`, `pkg/secp256k1`, `pkg/merkle`); keep
  in Kotlin. `blood-http` uses the upstream TLS layer for transport
  only and accepts no headers or credentials.
- **Networking beyond the client.** `pkg/http` is client-only here.
  `pkg/grpc`, `pkg/pg`, `pkg/redis`, `pkg/quic`, `pkg/http3`, and
  `pkg/mqtt` are double-blocked: the no-TLS/auth gate and the
  export-capability rule. The only offline slice is `pkg/jsonrpc`
  message shaping, which is fetchable.
- **A replacement for Android Services / WorkManager.** Blood is not a
  lifecycle or scheduling framework for the OS.
- **A Gradle plugin.** None exists upstream.
- **32-bit or x86 targets.** Android is `android-arm64` only.
- **`zstd` compression.** No upstream package.
- **Inference.** `pkg/gguf` reads model headers and tensors; it is not
  an inference engine.
- **Absent spec names.** `exif`, `qr`, `ocr`, `waveform`, `embedding`,
  `rag`, `camera`, `thumbnail`, `opus`, `video`, `player`, `recorder`:
  no upstream package exists, so there is no claim. Entry 12 covers
  thumbnails through `pkg/image`; entry 14 covers `opus` through
  `pkg/flac` and `pkg/ffv1`.
- **Production UI surfaces.** BloodView and NativeActivity are
  pre-alpha; treat them as prototypes until a device verifies them.

## Choosing between the forms

- **Direct `apps/`**: you need to see the JNI boundary, `ffi.symbols`,
  and manual `jniLibs` packaging.
- **Individual `lib/` AARs**: you want one library, published separately.
- **`lib/blood-all`**: one combined AAR, one dependency.
- **BOM**: individual libraries with aligned versions.

## Next: the fetchable candidates, in order

All of these are fetchable today (exit 0, no caps needed) and pure
compute, so they fit the existing AAR pattern. Each still needs the
device gate before it is published: `blood check`, an `android-arm64`
cdylib, and a device run. Until then they are doc entries and Phase 9
candidates, not buildable modules.

1. **Image pipeline** (entry 12) — `pkg/image`, `pkg/color`, `pkg/shader`.
2. **On-device archives** (entry 13) — `pkg/zip`, `pkg/tar`, `pkg/lz4`,
   `pkg/snappy`, `pkg/brotli`, `pkg/xz`. No `zstd`.
3. **Telemetry aggregation** (entry 16) — `pkg/sketch`, `pkg/metrics`.
4. **Embedded Lua** (entry 17) — `pkg/lua`, upstream "early".
5. **Bitmap segments** (entry 15) — `pkg/bitmap`, `pkg/trie`.

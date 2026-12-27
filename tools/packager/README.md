# packager

Desktop-only asset packager: build and inspect TAR archives with
deflate compression, using the upstream `tar` package.

**Status: desktop-only, no Android target.** It imports the `tar`
package (bounded USTAR/PAX/GNU reader and writer, `caps: []`) and
`std.compress.deflate`. It has no AAR and no device test.

## What it provides

- `pack(entries)` — builds a TAR archive from `(path, bytes)` entries,
  rejecting unsafe paths (`..`, absolute, empty segments) and entries
  over 64 MiB or a total over 128 MiB.
- `pack_with_caps(entries, max_entry, max_total)` — the same with
  explicit caps, so the limits are testable without allocating 64 MiB.
- `inspect(archive)` — lists entry paths without extracting anything.
  The reader streams, so entry data is never held in memory, and the
  reader's own safety limits apply on top.
- `is_safe_path(path)` — the path gate both functions share.

Compression is deflate via `std.compress.deflate`. There is no
`zstd` (no upstream package) and no `gzip` wrapper
(`std.compress.gzip` does not exist in v0.0.24). Extraction to disk
is deliberately not done here: the `tar` reader already bounds
entries, and path traversal is rejected before any byte is returned.

## Build (maintainer)

Prereqs: `blood` on PATH. No Android SDK, no `blood build`, no device.

```sh
cd tools/packager
blood test --engine vm   # 4 tests: round trip, unsafe paths, deflate, cap
```

The `tar` dependency is resolved by `blood pkg add tar` and locked in
`package.lock`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

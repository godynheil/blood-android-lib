# Security

## Scope

This project ships AAR-packaged Blood libraries for Android. Blood code
here handles parsing, checksums, and native compute only. It is not a
cryptography, networking, or authentication library, and it must never be
used for those purposes.

## What is not safe to do

- **Do not put auth, tokens, secrets, crypto, or TLS in Blood code.**
  Upstream Blood's crypto/TLS (`std.crypto`, `pkg/tls`, `pkg/jwt`,
  `pkg/secp256k1`) is unaudited, and the ownership checker has known gaps.
  Keep authentication and secrets in Kotlin.
- **Do not treat any SDK here as production-ready.** The compiler is
  pre-alpha with no backward compatibility before 1.0. The AARs are
  device-verified against Blood v0.0.25 on one arm64 device
  (arm64-v8a); that is verification, not a production audit.
  They are published on GitHub (GitHub Packages) for testing and
  evaluation only, not as a production distribution, which is why
  they are not published to Maven Central. Re-verify after every
  compiler bump.
- **Do not trust a trap return.** A native export returns zero on a trap.
  Callers check `blood_last_trap_code()` on the same thread. The facades
  do not hide this.
- **Do not ship a `.so` built from an unpinned compiler.** Pin the upstream
  version and changelog every bump (see "Upstream tracking" in
  `README.md`).

## Reporting a vulnerability

Report security issues privately, not in a public issue:

- Use GitHub's private vulnerability reporting on this repository once it
  is pushed, or contact the maintainer directly.
- Include the affected file, the upstream Blood version, and a minimal
  reproduction. Do not include secrets or device identifiers.
- Do not open a public issue for a vulnerability until it is fixed.

Until a remote exists, report by email to the maintainer and keep the
report private.

## Dependencies

The only external dependency is the upstream Blood compiler, pinned to
v0.0.25. Gradle plugin versions are pinned in each project
(AGP 8.7.3, Kotlin 2.0.21). The Android SDK and NDK are installed
locally and are not vendored here.

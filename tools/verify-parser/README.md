# verify-parser

Desktop-only property-test oracle for the 12-byte wire header in
`lib/blood-parser`.

**Status: desktop-only, no Android target.** It imports the `verify`
package (property testing over `std.Tape`) and exercises a pure copy of
`parse_header_inner`, so a regression in the header logic is caught
before it reaches a device.

## What it proves

- Fewer than 12 bytes always returns `TOO_SHORT`.
- A wrong magic always returns `BAD_MAGIC`.
- A wrong version always returns `BAD_VERSION`.
- A payload length above `max_payload` always returns `OVERSIZED`.
- A valid packet always returns `OK`.
- Random bytes never panic and always return a known code.

The copy in `main.blood` must stay in sync with
`lib/blood-parser/parser.blood`. If the two diverge, the oracle proves
nothing about the shipped code.

## Build (maintainer)

Prereqs: `blood` on PATH. No Android SDK, no `blood build`, no device.

```sh
cd tools/verify-parser
blood test --engine vm   # 6 property tests, 100 trials each by default
```

The `verify` dependency is resolved by `blood pkg add verify` and
locked in `package.lock`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

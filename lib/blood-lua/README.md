# blood-lua SDK (AAR)

Sandboxed Lua 5.1 scripting backed by upstream `pkg/lua`, with a local
JNI vtable layer for `jbyteArray` handles. Use cases: plugin/user-script
engines, game modding, and automation rules — one script in, one result
out.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` pass (0 findings), `blood test --engine vm` is 10/10, and
the cdylib exports `evalNumber`, `evalString`, and `runScript`. On
an arm64 device the consumer printed `arith=14`,
`bad input=-1`, `fractional=-1`, `string=hello from lua`,
`sorted=1,2,3`, `run ok=1`, `run bad=-1`, with no crash and no
`UnsatisfiedLinkError` (`liblua.so` loaded ok). Coordinate:
`ph.quisto.bloodlib:lua:0.1.0`.

**Early upstream — not a security boundary.** Upstream `pkg/lua` marks
itself *early*: a pure-Blood, sandboxed Lua 5.1 interpreter with
`caps: []`, zero FFI, and zero `unsafe`, bounded by `lua.Limits`.
`io`, `os`, `debug`, `package`, `dofile`, `loadfile`, `load`, and
`loadstring` are omitted upstream. The sandbox boundary is the upstream
package's own; it is **not** a security claim. No file access is
promised: scripts that need file IO would need `std.sys.Fs` provided by
a concrete host layer inside the export, which these exports do not do.
No networking, no auth, no crypto, no TLS.

## What it provides

- `LuaLib.evalNumber(script)` — evaluates a Lua 5.1 script in a fresh
  sandboxed VM and returns the first returned value as an integer, or
  `-1` when the script fails, returns a non-number, or returns a
  fractional number.
- `LuaLib.evalString(script)` — evaluates a script and returns the
  first returned value as a `String`, or `null` when the script fails,
  returns a non-string, or returns bytes that are not valid UTF-8 (Lua
  strings are 8-bit clean).
- `LuaLib.runScript(script)` — compiles and runs a script in a fresh
  sandboxed VM for its side effects and returns `1` on success or `-1`
  on any failure. `print` output is discarded: there is no host
  `print` sink on the JNI side.

Bad script input fails with `lua.Error` on the Blood side and maps to
`-1`/`null` on the Kotlin side; it never traps. Each call creates a
fresh VM with the standard limits — no state is carried between calls.

## Layout

```text
lib/blood-lua/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── lua.blood                 # lua exports + local JniCall vtable service
├── package.blood
├── package.lock
├── liblua.so                 # committed build artifact (proof the cdylib builds)
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :lualib and :corelib
│   └── lualib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/ph/quisto/bloodlib/lua/LuaLib.kt
│           └── jniLibs/arm64-v8a/liblua.so
└── consumer/                 # proof app: depends on ph.quisto.bloodlib:lua via mavenLocal()
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:lua:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/lua/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Set `JAVA_HOME`, `ANDROID_HOME`, and
`ANDROID_NDK_HOME` before any Gradle run.

```sh
cd lib/blood-lua
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/lualib/build/outputs/aar/lualib-release.aar`.

Publish for the consumer:

```sh
cd android
./gradlew :lualib:assembleRelease :lualib:publishToMavenLocal
```

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `arith`, `bad input`, `fractional`,
`string`, `sorted`, `run ok`, and `run bad`.

## Gates

arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in
Blood code. Traps return zero; the caller checks
`blood_last_trap_code()`. `pkg/jni` does not `blood check` in v0.0.24, so
the exports use the local `JniCall` vtable service in `lua.blood`
(C-ABI slice form), not `pkg/jni`.

# blood-jsonrpc SDK (AAR)

JSON-RPC 2.0 message shaping — building request, notification, and error
response strings, and extracting `method` / `error.code` from wire text —
backed by upstream `pkg/jsonrpc`, with a local JNI vtable layer for
`jbyteArray` handles.

**Scope: message shaping only.** This module has no transport, no
networking, no server, no client, no auth, no tokens, no crypto, and no
TLS. Every facade method takes bytes or scalars in and returns a shaped
JSON string or a number. Upstream `Server<H>` and `Client` are not used.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` (0 findings) pass, and `blood test --engine vm` (9/9) passes.
The cdylib exports `buildRequest`, `buildNotification`,
`buildErrorResponse`, `requestMethod`, and `responseErrorCode`. The
consumer on an arm64 device (SDK 37, arm64-v8a) printed:

```
request: {"jsonrpc":"2.0","method":"add","params":[1,2,3],"id":42}
request no params: {"jsonrpc":"2.0","method":"ping","id":7}
notification: {"jsonrpc":"2.0","method":"log","params":["hi"]}
error response: {"jsonrpc":"2.0","error":{"code":-32601,"message":"Method not found"},"id":3}
method: ping
bad method: null
error code: -32601
ok response code: -1
```

with no crash and no `UnsatisfiedLinkError` in logcat.
Coordinate: `ph.quisto.bloodlib:jsonrpc:0.1.0`.

## What it provides

- `JsonRpcLib.buildRequest(id, method, params?)` — a JSON-RPC 2.0 request
  string. `params` is optional raw JSON (array or object); when omitted
  the wire form has no `params` field. Returns `null` when `params` is
  not a JSON array or object.
- `JsonRpcLib.buildNotification(method, params?)` — a notification
  string (no `id`); same `params` rule as `buildRequest`.
- `JsonRpcLib.buildErrorResponse(id, code, message)` — an error response
  string carrying a `code` and `message`.
- `JsonRpcLib.requestMethod(input)` — the `method` name from a request or
  notification string, or `null` when the input is malformed.
- `JsonRpcLib.responseErrorCode(input)` — the `error.code` of a response,
  or `-1` when the input is malformed or carries a `result`.

Malformed input fails with `jsonrpc.Error` on the Blood side and maps to
`null`/`-1` on the Kotlin side; the exports never trap. Upstream
`pkg/jsonrpc` parses with strict RFC 8259 + JSON-RPC 2.0 validation
(`"jsonrpc": "2.0"` enforced, duplicate envelope keys rejected, integer
ids and error codes only).

## Layout

```text
lib/blood-jsonrpc/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── jsonrpc.blood             # upstream pkg/jsonrpc exports + local JniCall vtable service
├── package.blood
├── package.lock
├── libjsonrpc.so             # built cdylib (arm64-v8a), committed as build proof
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :jsonrpclib and :corelib
│   └── jsonrpclib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/jsonrpc/JsonRpcLib.kt
└── consumer/                 # proof app: depends on the published AAR from mavenLocal
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:jsonrpc:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/jsonrpc/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set.

```sh
cd lib/blood-jsonrpc
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Then publish to mavenLocal so the consumer can resolve the coordinate:

```sh
cd android
./gradlew :jsonrpclib:publishToMavenLocal
```

Output: `android/jsonrpclib/build/outputs/aar/jsonrpclib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `request`, `request no params`,
`notification`, `error response`, `method`, `bad method`, `error code`,
and `ok response code`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle
plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the
caller checks `blood_last_trap_code()`.

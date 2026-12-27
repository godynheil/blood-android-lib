# blood-http SDK (AAR)

HTTP client over the upstream `http` package, shipped as an Android
AAR. Client-only: `GET` and `POST`, no server, no headers, no auth,
no tokens.

**Status: device-verified on Blood v0.0.25.** `blood check` and `blood lint`
pass, and the consumer printed `status: 200, body bytes: 577,
dead port: -1` on an arm64 device.
Coordinate: `ph.quisto.bloodlib:http:0.1.0`.

## What it provides

- `HttpLib.getStatus(url)` — performs a GET and returns the status
  code, or `-1` when the request fails.
- `HttpLib.getBody(url)` — performs a GET and returns the response
  body, or `null` when the request fails.
- `HttpLib.postStatus(url, body)` — performs a POST with `body` as
  the payload and returns the status code, or `-1`.

Each call provides the live host stack inside the export
(`std.sys.Host`, `std.tasks.PoolTasks`, `http.DnsLookup`,
`http.Client.Live`), then runs one request. TLS goes through the
upstream `http.tls` layer, which is unaudited, so nothing secret
rides along: this module accepts no headers and no credentials.

## Layout

```text
lib/blood-http/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── http.blood                # http.Client exports via provide { std.sys.Host, ... }
├── package.blood
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :httplib and :corelib (../blood-core)
│   └── httplib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/http/HttpLib.kt
└── consumer/
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts  # implementation("ph.quisto.bloodlib:http:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/http/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or `ANDROID_HOME`) set.

```sh
cd lib/blood-http
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/httplib/build/outputs/aar/httplib-release.aar`.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `status`, `body bytes`, and
`dead port`. The consumer manifest declares `android.permission.INTERNET`.

## Gates

See root `README.md` → Gates. The exports `provide { std.sys.Host,
std.tasks.PoolTasks, http.DnsLookup, http.Client.Live }` inside the
export body; they take no `needs` row. `http`'s own caps are
Clock/Fs/Net/Process/Random/Scheduler with grants for `schedule`,
`tls`, and `tls.io`.

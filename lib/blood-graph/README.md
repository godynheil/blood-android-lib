# blood-graph SDK (AAR)

Graph algorithms — weighted shortest paths, reachability, and BFS depth —
backed by upstream `pkg/graph`, with a local JNI vtable layer for
`jbyteArray` handles.

**Status: device-verified on Blood v0.0.25.** `blood check` and
`blood lint` (0 findings) pass, `blood test --engine vm` passes 8/8, and
the cdylib exports `shortestPathLength`, `shortestPath`,
`reachableCount`, and `bfsDepth`. The consumer on an arm64 device printed
`shortest path length: 7`, `shortest path: 0,1,2`,
`reachable from 0: 4`, `bfs depth to 3: 2`, and
`reverse (unreachable): -1`.
Coordinate: `ph.quisto.bloodlib:graph:0.1.0`.

## What it provides

- `GraphLib.shortestPathLength(edges, start, goal)` — weighted shortest-path
  cost via `graph.DiGraph.dijkstra_u64_to`, or `-1` when the edge list is
  malformed, an id is invalid, or `goal` is unreachable.
- `GraphLib.shortestPath(edges, start, goal)` — the path as a comma-joined
  node-id string (e.g. `"0,1,2"`), or `null` under the same conditions.
- `GraphLib.reachableCount(edges, start)` — number of nodes reachable from
  `start` (including `start`), via `graph.DiGraph.bfs_tree`, or `-1` on
  malformed input or an invalid start id.
- `GraphLib.bfsDepth(edges, start, goal)` — BFS depth (edge count) from
  `start` to `goal`, via `graph.DiGraph.bfs_tree`, or `-1` when `goal`
  is unreachable.

Every call is single-shot: the `edges` argument is a UTF-8 edge list, one
edge per line as `from,to,weight` (`weight` optional, default 1). Node ids
are dense `u64` indices; the graph gets `max_id + 1` nodes. Edges are
directed, so `0,1` does not imply `1,0`. Each export builds a fresh
`graph.DiGraph<(), u64>`, answers one query, and drops the graph. `*Text`
convenience overloads take a Kotlin `String` instead of a `ByteArray`.

Malformed input, invalid ids, and unreachable goals map to `-1`/`null` on
the Kotlin side; exports never trap.

## Layout

```text
lib/blood-graph/
├── README.md
├── build-aar.sh              # maintainer: blood build -> .so -> gradlew assembleRelease
├── graph.blood               # pkg/graph exports + local JniCall vtable service
├── package.blood             # blood_graph, dep graph, ffi symbols
├── android/                  # the library module, built on its own
│   ├── build.gradle.kts      # plugin versions (AGP 8.7.3, Kotlin 2.0.21)
│   ├── settings.gradle.kts   # includes :graphlib and :corelib
│   └── graphlib/
│       ├── build.gradle.kts  # com.android.library; depends on :corelib
│       └── src/main/
│           ├── AndroidManifest.xml
│           └── java/ph/quisto/bloodlib/graph/GraphLib.kt
└── consumer/                 # proof app: depends on the published AAR
    ├── build.gradle.kts
    ├── settings.gradle.kts   # mavenLocal(); only :app is included
    └── app/
        ├── build.gradle.kts   # implementation("ph.quisto.bloodlib:graph:0.1.0")
        └── src/main/
            ├── AndroidManifest.xml
            └── java/ph/quisto/bloodlib/graph/consumer/MainActivity.kt
```

## Build (maintainer)

Prereqs: `blood` on PATH; Android NDK with `ANDROID_NDK_HOME` (or
`ANDROID_HOME`) set. Gradle wrapper in `android/` (run `gradle wrapper`
there once, or open the folder in Android Studio).

```sh
cd lib/blood-graph
./build-aar.sh                 # blood build -> .so -> jniLibs -> assembleRelease
```

Output: `android/graphlib/build/outputs/aar/graphlib-release.aar`.
Publish to `~/.m2` with `./gradlew :graphlib:publishToMavenLocal` from
`android/` before building the consumer.

## Run the consumer (proof)

```sh
cd consumer
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The consumer has no `build.sh`, no `jniLibs/` directory, and no
`System.loadLibrary` call. It prints `shortest path length`,
`shortest path`, `reachable from 0`, `bfs depth to 3`, and
`reverse (unreachable)` for the edge list
`0,1,3 / 1,2,4 / 0,2,10 / 2,3,2`.

## Gates

Gates: see root `README.md` → Gates. arm64 only, NDK API 28+, no Gradle plugin, no auth/tokens/crypto/TLS in Blood code. Traps return zero; the caller checks `blood_last_trap_code()`.

#!/usr/bin/env bash
# Build every AAR and the demo. Requires: blood on PATH, JDK 17, Gradle
# wrappers in each Gradle project, and ANDROID_NDK_HOME set.
# Usage: .github/scripts/build-all.sh [--skip-demo]
#
# This is the same sequence the per-SDK scripts run, in one place, so CI and
# local builds cannot drift. A failure stops the run; nothing is reported as
# built that was not.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

command -v blood >/dev/null || { echo "blood not on PATH (run .github/scripts/install-blood.sh)"; exit 1; }
command -v java  >/dev/null || { echo "java not on PATH"; exit 1; }
[ -n "${ANDROID_NDK_HOME:-}" ] || { echo "ANDROID_NDK_HOME is not set"; exit 1; }

for dir in lib/blood-hello lib/blood-parser lib/blood-checksum lib/blood-all demos/blood-demo; do
  for gradle_dir in "$dir/android" "$dir/consumer"; do
    if [ -d "$gradle_dir" ] && [ ! -x "$gradle_dir/gradlew" ]; then
      echo "missing gradle wrapper: $gradle_dir/gradlew"
      echo "generate it once with: (cd $gradle_dir && gradle wrapper)"
      exit 1
    fi
  done
done

echo "== blood tests =="
for dir in lib/blood-hello lib/blood-parser lib/blood-checksum; do
  echo "-- $dir"
  (cd "$dir" && blood test)
done

echo "== blood-hello AAR =="
( cd lib/blood-hello && ./build-aar.sh )
test -f lib/blood-hello/android/bloodlib/build/outputs/aar/bloodlib-release.aar \
  || { echo "missing blood-hello AAR"; exit 1; }

echo "== blood-parser AAR =="
( cd lib/blood-parser && ./build-aar.sh )
test -f lib/blood-parser/android/parserlib/build/outputs/aar/parserlib-release.aar \
  || { echo "missing blood-parser AAR"; exit 1; }

echo "== blood-checksum (Android AAR) =="
( cd lib/blood-checksum && ./build-all.sh )
test -f lib/blood-checksum/android/sharedlib/build/outputs/aar/sharedlib-release.aar \
  || { echo "missing blood-checksum AAR"; exit 1; }
# Desktop exe and wasm are maintainer test oracles, not deliverables
# (Android-only, PLAN.md Phase 3). Build them only when ORACLES=1.
if [ "${ORACLES:-}" = "1" ]; then
  ( cd lib/blood-checksum && ORACLES=1 ./build-all.sh )
  test -x lib/blood-checksum/desktop/shared_core \
    || { echo "missing desktop exe"; exit 1; }
  test -f lib/blood-checksum/wasm/shared_core.wasm \
    || { echo "missing wasm cdylib"; exit 1; }
fi

echo "== blood-all (combined AAR + BOM) =="
( cd lib/blood-all && ./build-all-aar.sh )
test -f lib/blood-all/android/alllib/build/outputs/aar/alllib-release.aar \
  || { echo "missing blood-all AAR"; exit 1; }
( cd lib/blood-all/bom && ./gradlew publishToMavenLocal )
test -f "$HOME/.m2/repository/ph/quisto/bloodlib/bom/0.1.0/bom-0.1.0.pom" \
  || { echo "missing BOM publication"; exit 1; }

if [ "${1:-}" != "--skip-demo" ]; then
  echo "== publish hello, parser, checksum to mavenLocal for the demo =="
  ( cd lib/blood-hello/android && ./gradlew publishToMavenLocal )
  ( cd lib/blood-parser/android && ./gradlew publishToMavenLocal )
  ( cd lib/blood-checksum/android && ./gradlew publishToMavenLocal )

  echo "== blood-demo =="
  ( cd demos/blood-demo && ./gradlew assembleDebug )
  test -f demos/blood-demo/app/build/outputs/apk/debug/app-debug.apk \
    || { echo "missing demo APK"; exit 1; }
fi

echo "build-all: OK"

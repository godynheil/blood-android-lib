# blood-bom-consumer

The BOM path, proved. This app depends on the three libraries versionless
through the BOM instead of on the combined `blood-all` AAR:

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

It runs the same checks as `lib/blood-all/consumer` (add, parseHeader,
checksum) and prints the same results. It deliberately does **not**
depend on `ph.quisto.bloodlib:all:0.1.0`: that AAR re-publishes the same
three facades, so the two cannot sit in the same APK.

## Build

The BOM must be published to `~/.m2` first, and the three AARs must
already be there:

```sh
cd lib/blood-all/bom
./gradlew.bat publishToMavenLocal

cd apps/blood-bom-consumer
./gradlew.bat :app:assembleDebug
```

Then install and run on an arm64 device:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n ph.quisto.bloodlib.bom.consumer/.MainActivity
```

The result screen shows `bloodAdd(20, 22) = 42`, the three parser status
codes, and `checksum("foobar") = 9625390261332436968`.

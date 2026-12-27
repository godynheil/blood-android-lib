plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ph.quisto.bloodlib.bench"
    compileSdk = 35

    defaultConfig {
        applicationId = "ph.quisto.bloodlib.bench"
        minSdk = 28 // Inherited from the Blood library's android-arm64 floor
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // The BOM pins hello, parser, and checksum to 0.1.0. Consuming them
    // versionless proves the BOM works. The other 36 libs pin 0.1.0
    // explicitly; the BOM does not cover them.
    //
    // blood-all is deliberately NOT a dependency: its AAR duplicates the
    // hello/parser/checksum classes, so it cannot sit in the same APK as
    // those artifacts. It is covered by its own consumer instead.
    // blood-http is a dependency (it compiles and loads) but its cases are
    // excluded from timing: it does network I/O, not local compute.
    implementation(platform("ph.quisto.bloodlib:bom:0.1.0"))
    implementation("ph.quisto.bloodlib:hello")
    implementation("ph.quisto.bloodlib:parser")
    implementation("ph.quisto.bloodlib:checksum")
    implementation("ph.quisto.bloodlib:core:0.1.0")
    implementation("ph.quisto.bloodlib:jni:0.1.0")
    implementation("ph.quisto.bloodlib:runtime:0.1.0")
    implementation("ph.quisto.bloodlib:memory:0.1.0")
    implementation("ph.quisto.bloodlib:buffer:0.1.0")
    implementation("ph.quisto.bloodlib:platform:0.1.0")
    implementation("ph.quisto.bloodlib:json:0.1.0")
    implementation("ph.quisto.bloodlib:toml:0.1.0")
    implementation("ph.quisto.bloodlib:yaml:0.1.0")
    implementation("ph.quisto.bloodlib:cbor:0.1.0")
    implementation("ph.quisto.bloodlib:msgpack:0.1.0")
    implementation("ph.quisto.bloodlib:protobuf:0.1.0")
    implementation("ph.quisto.bloodlib:csv:0.1.0")
    implementation("ph.quisto.bloodlib:kv:0.1.0")
    implementation("ph.quisto.bloodlib:db:0.1.0")
    implementation("ph.quisto.bloodlib:compress:0.1.0")
    implementation("ph.quisto.bloodlib:archive:0.1.0")
    implementation("ph.quisto.bloodlib:image:0.1.0")
    implementation("ph.quisto.bloodlib:codecs:0.1.0")
    implementation("ph.quisto.bloodlib:pdf:0.1.0")
    implementation("ph.quisto.bloodlib:svg:0.1.0")
    implementation("ph.quisto.bloodlib:bitmap:0.1.0")
    implementation("ph.quisto.bloodlib:semver:0.1.0")
    implementation("ph.quisto.bloodlib:motion:0.1.0")
    implementation("ph.quisto.bloodlib:binfmt:0.1.0")
    implementation("ph.quisto.bloodlib:rational:0.1.0")
    implementation("ph.quisto.bloodlib:decimal:0.1.0")
    implementation("ph.quisto.bloodlib:math:0.1.0")
    implementation("ph.quisto.bloodlib:graph:0.1.0")
    implementation("ph.quisto.bloodlib:cache:0.1.0")
    implementation("ph.quisto.bloodlib:regex:0.1.0")
    implementation("ph.quisto.bloodlib:lua:0.1.0")
    implementation("ph.quisto.bloodlib:http:0.1.0")
    implementation("ph.quisto.bloodlib:jsonrpc:0.1.0")
    implementation("ph.quisto.bloodlib:ansi:0.1.0")
    implementation("ph.quisto.bloodlib:sketch:0.1.0")
}

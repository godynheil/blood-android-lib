package ph.quisto.bloodlib.semver

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood SemVer library (libsemver.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `semver.blood` in this directory's parent, backed by
 * upstream `pkg/semver` (strict SemVer 2.0.0 parsing, precedence, and
 * Cargo-dialect requirement matching) and `pkg/uint` (`U128` only).
 * A `ByteArray` arrives as a `jbyteArray` handle, so the exports
 * unmarshal it through a local JNI vtable service; results that are
 * strings come back as `jstring` handles, which the JVM converts to
 * Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `0` / `-1` from the numeric ones. It never traps.
 */
object SemverLib {

    init {
        BloodCore.loadNative("semver")
    }

    /**
     * 1 when [input] parses as a strict SemVer 2.0.0 version
     * (`major.minor.patch[-pre][+build]`, no `v` prefix, no leading
     * zeros), 0 otherwise.
     */
    @JvmStatic
    external fun isValid(input: ByteArray): Long

    /** Convenience: validate a Kotlin string. */
    @JvmStatic
    fun isValidText(input: String): Long = isValid(input.toByteArray(Charsets.UTF_8))

    /**
     * Compares two versions by SemVer 2.0.0 section 11 precedence,
     * ignoring build metadata: -1 when `a < b`, 0 when equal, 1 when
     * `a > b`. When either side fails to parse, also returns -1, so
     * validate first with [isValid] when the distinction matters.
     */
    @JvmStatic
    external fun compare(a: ByteArray, b: ByteArray): Long

    /** Convenience: compare two Kotlin strings. */
    @JvmStatic
    fun compareText(a: String, b: String): Long =
        compare(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    /**
     * 1 when [version] satisfies the Cargo-dialect requirement [req]
     * (`^`, `~`, `>=`, `<`, wildcards, comma-separated), 0 when both
     * parse but it does not, -1 when either side fails to parse.
     */
    @JvmStatic
    external fun satisfies(version: ByteArray, req: ByteArray): Long

    /** Convenience: test a Kotlin string against a Kotlin requirement. */
    @JvmStatic
    fun satisfiesText(version: String, req: String): Long =
        satisfies(version.toByteArray(Charsets.UTF_8), req.toByteArray(Charsets.UTF_8))

    /**
     * Adds two `U128` values exactly and returns the decimal sum, or
     * `null` on malformed input or when the sum overflows `2^128 - 1`.
     */
    @JvmStatic
    external fun addU128(a: ByteArray, b: ByteArray): String?

    /** Convenience: add two decimal `U128` strings. */
    @JvmStatic
    fun addU128Text(a: String, b: String): String? =
        addU128(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}

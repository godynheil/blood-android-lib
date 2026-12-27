package ph.quisto.bloodlib.decimal

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood decimal library (libdecimal.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `decimal.blood` in this directory's parent, backed
 * by upstream `pkg/decimal` (exact base-10 arithmetic). Operands arrive
 * as decimal strings and results leave as decimal strings, so money
 * math never touches a float. A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; results that are strings come back as `jstring` handles, which
 * the JVM converts to Kotlin `String` automatically.
 *
 * Bad input or overflow returns `null` from the string-returning methods
 * and `-2` from [compare]. It never traps.
 */
object DecimalLib {

    init {
        BloodCore.loadNative("decimal")
    }

    /**
     * Adds two decimal strings exactly and returns the sum as a decimal
     * string, or `null` when either operand is malformed or the sum
     * overflows.
     */
    @JvmStatic
    external fun add(a: ByteArray, b: ByteArray): String?

    /** Convenience: add two Kotlin strings. */
    @JvmStatic
    fun addText(a: String, b: String): String? =
        add(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    /**
     * Multiplies two decimal strings and returns the product rounded
     * once, directly to 2 fractional places (cents) with banker's
     * rounding, or `null` when either operand is malformed or the
     * product overflows.
     */
    @JvmStatic
    external fun multiplyCents(a: ByteArray, b: ByteArray): String?

    /** Convenience: multiply two Kotlin strings, rounded to cents. */
    @JvmStatic
    fun multiplyCentsText(a: String, b: String): String? =
        multiplyCents(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    /**
     * Rounds [input] to [places] fractional places (0..28) with banker's
     * rounding, or `null` when the input is malformed or `places` is
     * out of range.
     */
    @JvmStatic
    external fun roundTo(input: ByteArray, places: Int): String?

    /** Convenience: round a Kotlin string. */
    @JvmStatic
    fun roundToText(input: String, places: Int): String? =
        roundTo(input.toByteArray(Charsets.UTF_8), places)

    /**
     * Compares two decimal strings by mathematical value: `-1` for
     * less, `0` for equal, `1` for greater, and `-2` when either
     * operand is malformed. Scale is ignored, so `1.20` equals `1.2`.
     */
    @JvmStatic
    external fun compare(a: ByteArray, b: ByteArray): Long

    /** Convenience: compare two Kotlin strings. */
    @JvmStatic
    fun compareText(a: String, b: String): Long =
        compare(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}

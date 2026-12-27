package ph.quisto.bloodlib.rational

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood rational library (librational.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `rational.blood` in this directory's parent, backed
 * by upstream `pkg/rational`. Fractions are passed as numerator /
 * denominator `Long` pairs; every result is an exact normalized fraction
 * reduced to lowest terms, never a float. Text parsing arrives as a
 * `ByteArray` and is unmarshalled through a local JNI vtable service;
 * results that are strings come back as `jstring` handles, which the JVM
 * converts to Kotlin `String` automatically.
 *
 * A zero denominator (or a zero divisor) returns `null` from the
 * string-returning methods and `-2` from [compare]. It never traps.
 */
object RationalLib {

    init {
        BloodCore.loadNative("rational")
    }

    /**
     * Reduces `num/den` to lowest terms and returns the canonical
     * `"num"` or `"num/den"` form, or `null` when `den` is zero.
     */
    @JvmStatic
    external fun reduce(num: Long, den: Long): String?

    /**
     * Adds two fractions and returns the reduced `"num"` or `"num/den"`,
     * or `null` when either denominator is zero.
     */
    @JvmStatic
    external fun add(aNum: Long, aDen: Long, bNum: Long, bDen: Long): String?

    /**
     * Multiplies two fractions and returns the reduced `"num"` or
     * `"num/den"`, or `null` when either denominator is zero.
     */
    @JvmStatic
    external fun multiply(aNum: Long, aDen: Long, bNum: Long, bDen: Long): String?

    /**
     * Divides two fractions and returns the reduced `"num"` or
     * `"num/den"`, or `null` when either denominator is zero or the
     * divisor is zero.
     */
    @JvmStatic
    external fun divide(aNum: Long, aDen: Long, bNum: Long, bDen: Long): String?

    /**
     * Compares two fractions exactly: -1 when the first is smaller,
     * 0 when they are equal, 1 when the first is larger, -2 when either
     * denominator is zero.
     */
    @JvmStatic
    external fun compare(aNum: Long, aDen: Long, bNum: Long, bDen: Long): Long

    /**
     * Parses a text fraction (integers, `"num/den"`, decimals, scientific
     * notation) and returns its canonical `"num"` or `"num/den"` form, or
     * `null` when the text is malformed or has a zero denominator.
     */
    @JvmStatic
    external fun parseText(input: ByteArray): String?

    /** Convenience: parse a Kotlin string. Distinct name on purpose:
     *  overloading the native `parseText` would make the JVM mangle the
     *  `ByteArray` export name and miss the `Java_..._parseText` symbol. */
    @JvmStatic
    fun parseTextString(text: String): String? = parseText(text.toByteArray(Charsets.UTF_8))
}

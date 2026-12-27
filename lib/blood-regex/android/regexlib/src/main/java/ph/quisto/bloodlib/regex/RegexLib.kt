package ph.quisto.bloodlib.regex

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood regex library (libregex.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `regex.blood` in this directory's parent, backed by
 * upstream `pkg/regex` (`regex.Matcher.compile`, `regex.is_match`,
 * `regex.find`, `regex.find_all`). A `ByteArray` arrives as a
 * `jbyteArray` handle, so the exports unmarshal it through a local JNI
 * vtable service. `isMatch` is a search anywhere in the input, not a
 * whole-input match.
 *
 * A refused pattern (bad syntax, unknown property, or a pattern the
 * engine refuses to compile) returns -1 from every method. A real
 * non-match returns 0 from [isMatch], -1 from [findOffset], and 0 from
 * [countMatches]. Nothing traps on bad input.
 */
object RegexLib {

    init {
        BloodCore.loadNative("regex")
    }

    /**
     * Whether [pattern] matches anywhere in [text]. Returns true on a
     * match and false on no match or on a refused pattern. Use the
     * `ByteArray` overload when a refused pattern must be told apart
     * from a non-match.
     */
    @JvmStatic
    fun isMatch(pattern: String, text: String): Boolean =
        isMatch(pattern.toByteArray(Charsets.UTF_8), text.toByteArray(Charsets.UTF_8)) == 1L

    /**
     * Raw search result: 1 on a match, 0 on no match, -1 when the
     * pattern is refused or the input is not valid UTF-8. The export
     * is `Java_ph_quisto_bloodlib_regex_RegexLib_isMatch`, so this
     * external method must carry that exact name.
     */
    @JvmStatic
    external fun isMatch(pattern: ByteArray, text: ByteArray): Long

    /**
     * Byte offset of the first match of [pattern] in [text], or -1
     * when there is no match or the pattern is refused.
     */
    @JvmStatic
    external fun findOffset(pattern: ByteArray, text: ByteArray): Long

    /** Convenience: first match offset for Kotlin strings. */
    @JvmStatic
    fun findOffsetText(pattern: String, text: String): Long =
        findOffset(pattern.toByteArray(Charsets.UTF_8), text.toByteArray(Charsets.UTF_8))

    /**
     * Number of non-overlapping matches of [pattern] in [text], or -1
     * when the pattern is refused.
     */
    @JvmStatic
    external fun countMatches(pattern: ByteArray, text: ByteArray): Long

    /** Convenience: match count for Kotlin strings. */
    @JvmStatic
    fun countMatchesText(pattern: String, text: String): Long =
        countMatches(pattern.toByteArray(Charsets.UTF_8), text.toByteArray(Charsets.UTF_8))
}

package ph.quisto.bloodlib.ansi

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood ANSI library (libansi.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `ansi.blood`, backed by upstream `pkg/ansi`
 * (`strip_into`, `sequence_end`, `find_control`). A `ByteArray` arrives as
 * a `jbyteArray` handle, so the exports unmarshal it through a local JNI
 * vtable service; results that are strings come back as `jstring` handles,
 * which the JVM converts to Kotlin `String` automatically.
 *
 * This is a parse/strip surface, not a renderer: it removes control
 * sequences from text so callers can show plain text in-app. It does not
 * render colours, spans, or a terminal grid.
 *
 * Invalid UTF-8 or oversized input (over 1 MiB) returns `null` from
 * [stripAnsiCodesText] and `-1` from the numeric methods. It never traps.
 */
object AnsiLib {

    init {
        BloodCore.loadNative("ansi")
    }

    /**
     * Strips every ANSI/VT control sequence (CSI, OSC, DCS/APC, C1
     * controls) from [input] and returns the plain text, or `null` when
     * the input is not valid UTF-8 or exceeds the 1 MiB cap.
     */
    @JvmStatic
    external fun stripAnsiCodes(input: ByteArray): String?

    /**
     * Counts control sequences in [input], or `-1` when the input is not
     * valid UTF-8 or exceeds the 1 MiB cap.
     */
    @JvmStatic
    external fun countSequences(input: ByteArray): Long

    /**
     * Returns the byte offset just past the first control sequence in
     * [input], or `-1` when there is no control sequence or the input is
     * not valid UTF-8 / exceeds the 1 MiB cap.
     */
    @JvmStatic
    external fun firstSequenceEnd(input: ByteArray): Long

    /** Convenience: strip control sequences from a Kotlin string. */
    @JvmStatic
    fun stripAnsiCodesText(input: String): String? =
        stripAnsiCodes(input.toByteArray(Charsets.UTF_8))

    /** Convenience: count control sequences in a Kotlin string. */
    @JvmStatic
    fun countSequencesText(input: String): Long =
        countSequences(input.toByteArray(Charsets.UTF_8))

    /** Convenience: first sequence end offset for a Kotlin string. */
    @JvmStatic
    fun firstSequenceEndText(input: String): Long =
        firstSequenceEnd(input.toByteArray(Charsets.UTF_8))
}

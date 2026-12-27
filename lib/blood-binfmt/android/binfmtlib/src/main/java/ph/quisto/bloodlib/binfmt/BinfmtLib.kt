package ph.quisto.bloodlib.binfmt

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood binary-format library (libbinfmt.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `binfmt.blood`, backed by upstream `pkg/binfmt`:
 * `parse_elf64` for ELF64 headers, `parse_ar` for `ar` / thin-`ar`
 * archives, and `parse_debug_line` + `line_for_address` for DWARF line
 * tables. A `ByteArray` arrives as a `jbyteArray` handle, so the exports
 * unmarshal it through a local JNI vtable service; results that are
 * strings come back as `jstring` handles, which the JVM converts to
 * Kotlin `String` automatically.
 *
 * Malformed input returns `null` (or `unknown` from [identifyFormat]) and
 * `-1` from the numeric methods. It never traps. Parse/convert only: this
 * SDK does not render anything.
 */
object BinfmtLib {

    init {
        BloodCore.loadNative("binfmt")
    }

    /**
     * Names [input] by its magic bytes: `"ELF64"`, `"ar"`, `"thin-ar"`,
     * or `"unknown"` for anything else, including truncated input.
     */
    @JvmStatic
    external fun identifyFormat(input: ByteArray): String

    /**
     * The ELF64 entry point of [input], or `-1` when [input] is not a
     * parseable ELF64 image.
     */
    @JvmStatic
    external fun elfEntryPoint(input: ByteArray): Long

    /**
     * The number of members in an `ar` / thin-`ar` archive, or `-1` when
     * [input] is not a parseable archive.
     */
    @JvmStatic
    external fun countArchiveMembers(input: ByteArray): Long

    /**
     * Resolves [address] in a `.debug_line` section and returns the hit
     * as `"path:line:column"`, or `null` when the section does not parse
     * or no sequence covers the address.
     */
    @JvmStatic
    external fun lookupDebugLine(section: ByteArray, address: Long): String?

    /** Convenience: identify a Kotlin string's bytes. */
    @JvmStatic
    fun identifyFormatText(input: String): String =
        identifyFormat(input.toByteArray(Charsets.UTF_8))
}

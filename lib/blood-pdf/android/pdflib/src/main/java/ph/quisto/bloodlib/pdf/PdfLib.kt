package ph.quisto.bloodlib.pdf

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood PDF library (libpdf.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `pdf.blood` in this directory's parent, backed by
 * upstream `pkg/pdf` only: `parse_doc`, `quick_page_count`,
 * `collect_pages`, `check_doc`, and `extract_all_text`. Parse/convert
 * only: no rendering, no networking, no auth, no crypto, no TLS.
 *
 * A `ByteArray` arrives as a `jbyteArray` handle, so the exports
 * unmarshal it through a local JNI vtable service; results that are
 * strings come back as `jstring` handles, which the JVM converts to
 * Kotlin `String` automatically. Inputs are capped at 1 MiB on the
 * native side, tighter than upstream's 512 MiB file limit.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from `pageCount`. It never traps.
 */
object PdfLib {

    init {
        BloodCore.loadNative("pdf")
    }

    /**
     * Returns the page count declared by the `/Pages` root `/Count`,
     * or `-1` when the input does not parse. Fast structural query;
     * it does not walk the page tree.
     */
    @JvmStatic
    external fun pageCount(input: ByteArray): Long

    /**
     * Extracts raw text from every page, in content-stream order,
     * with `\n` line breaks and a `\x0c` form-feed after each page,
     * or `null` when the input does not parse or extraction fails.
     * Only single-byte ASCII fonts are decoded upstream; selecting a
     * Type0, Type3, embedded, or `/ToUnicode` font fails the whole
     * call rather than returning partial text.
     */
    @JvmStatic
    external fun extractText(input: ByteArray): String?

    /**
     * Validates the document structure with upstream `check_doc` and
     * returns a one-line summary such as
     * `pdf 1.4: pages=1 objects=4 streams=1 compressed_objects=0`,
     * or `null` when the input is not a valid document. Structural
     * validation only, not PDF/A or PDF/UA conformance.
     */
    @JvmStatic
    external fun validate(input: ByteArray): String?

    /**
     * Extracts raw text from one 1-based page, or `null` when the
     * page is out of range or extraction fails.
     */
    @JvmStatic
    external fun extractPageText(input: ByteArray, page: Long): String?

    /** Convenience: page count from a Kotlin string. */
    @JvmStatic
    fun pageCountText(input: String): Long = pageCount(input.toByteArray(Charsets.UTF_8))

    /** Convenience: extract all text from a Kotlin string. */
    @JvmStatic
    fun extractTextText(input: String): String? = extractText(input.toByteArray(Charsets.UTF_8))

    /** Convenience: validate a Kotlin string. */
    @JvmStatic
    fun validateText(input: String): String? = validate(input.toByteArray(Charsets.UTF_8))

    /** Convenience: extract one 1-based page from a Kotlin string. */
    @JvmStatic
    fun extractPageTextText(input: String, page: Long): String? =
        extractPageText(input.toByteArray(Charsets.UTF_8), page)
}

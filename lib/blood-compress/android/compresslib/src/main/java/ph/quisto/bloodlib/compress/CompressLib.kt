package ph.quisto.bloodlib.compress

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood compression library (libcompress.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `compress.blood` in this directory's parent:
 * deflate via `std.compress.deflate`, ZIP via the `zip` package.
 * `ByteArray` parameters arrive as `jbyteArray` handles and are
 * unmarshalled through a local JNI vtable service.
 *
 * Deflate is one-shot only. There is no `zstd` (no upstream package)
 * and no `gzip` wrapper (no `std.compress.gzip` in v0.0.24).
 */
object CompressLib {

    init {
        BloodCore.loadNative("compress")
    }

    /**
     * Compresses [data] with deflate and returns the compressed length.
     * Pair with [inflateLength] to verify a round trip.
     */
    @JvmStatic
    external fun deflateLength(data: ByteArray): Long

    /**
     * Decompresses deflate data and returns its length, or `-1` when the
     * input is not valid deflate data.
     */
    @JvmStatic
    external fun inflateLength(data: ByteArray): Long

    /**
     * Compresses [data] with deflate and returns the compressed bytes.
     * The native side builds a `jbyteArray` and hands it back; the JVM
     * converts it to a Kotlin `ByteArray`.
     */
    @JvmStatic
    external fun deflateBytes(data: ByteArray): ByteArray

    /**
     * Decompresses deflate data and returns the decompressed bytes, or
     * `null` when the input is not valid deflate data.
     */
    @JvmStatic
    external fun inflateBytes(data: ByteArray): ByteArray?

    /**
     * Lists the entries of a ZIP archive, one `path` per line, or `null`
     * when the input is not a valid archive or exceeds the `zip`
     * package's safety limits. The archive is never extracted to disk.
     */
    @JvmStatic
    external fun zipList(data: ByteArray): String?

    /** Convenience: deflate length from a Kotlin string. */
    @JvmStatic
    fun deflateLengthText(input: String): Long =
        deflateLength(input.toByteArray(Charsets.UTF_8))

    /** Convenience: inflate length from a Kotlin string. */
    @JvmStatic
    fun inflateLengthText(input: String): Long =
        inflateLength(input.toByteArray(Charsets.UTF_8))
}

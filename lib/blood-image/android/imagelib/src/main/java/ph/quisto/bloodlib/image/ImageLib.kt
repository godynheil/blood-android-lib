package ph.quisto.bloodlib.image

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood image library (libimage.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `image.blood` in this directory's parent, backed by
 * upstream `pkg/image` (decode, inspect, resize, PNG/JPEG encode) and
 * `pkg/color` (sRGB <-> linear conversion, exposure). A `ByteArray`
 * arrives as a `jbyteArray` handle, so the exports unmarshal it through a
 * local JNI vtable service; results are `Long` lengths / packed
 * dimensions, or -1 on bad input. It never traps.
 *
 * Fidelity: PNG round trips are pixel-exact. JPEG is lossy; its export
 * only proves the magic bytes and dimensions survive. Probe reads a
 * header only and does not certify the raster.
 */
object ImageLib {

    init {
        BloodCore.loadNative("image")
    }

    /**
     * Reads the header of [input] and packs `width << 32 | height` into
     * one Long, or -1 when the bytes are not a readable image header.
     */
    @JvmStatic
    external fun probe(input: ByteArray): Long

    /**
     * Decodes [input], re-encodes it as PNG, and decodes the PNG again.
     * Returns the PNG byte length when the second decode is pixel-exact
     * and dimension-identical, or -1 otherwise.
     */
    @JvmStatic
    external fun pngRoundTripLength(input: ByteArray): Long

    /**
     * Decodes [input], encodes it as a baseline JPEG at [quality]
     * (1-100), and decodes the JPEG again. Lossy: only magic bytes and
     * dimensions are proved. Returns the JPEG byte length, or -1.
     */
    @JvmStatic
    external fun jpegRoundTripLength(input: ByteArray, quality: Long): Long

    /**
     * Decodes [input], resizes it to [outWidth] x [outHeight], applies
     * an exposure filter of [stops] stops, encodes as PNG, and decodes
     * the PNG again. Returns the PNG byte length when the re-decode has
     * the requested dimensions, or -1. Dimensions are capped at 4096.
     */
    @JvmStatic
    external fun resizeExposurePngLength(input: ByteArray, outWidth: Long, outHeight: Long, stops: Long): Long

    /** Convenience: unpack the width from a [probe] result. */
    @JvmStatic
    fun probeWidth(packed: Long): Long = if (packed < 0) -1 else packed ushr 32

    /** Convenience: unpack the height from a [probe] result. */
    @JvmStatic
    fun probeHeight(packed: Long): Long = if (packed < 0) -1 else packed and 0xffff_ffffL
}

package ph.quisto.bloodlib.codecs

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood codecs library (libcodecs.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `codecs.blood` in this directory's parent, backed by
 * upstream `flac` (RFC 9639) and `ffv1` (RFC 9043 v3). A `ByteArray`
 * arrives as a `jbyteArray` handle, so the exports unmarshal it through a
 * local JNI vtable service; results that are bytes come back as
 * `jbyteArray` handles, which the JVM converts to Kotlin `ByteArray`
 * automatically.
 *
 * Bad input, a wrong buffer length, or a codec error returns `null` from
 * every method. It never traps.
 */
object CodecsLib {

    init {
        BloodCore.loadNative("codecs")
    }

    /**
     * Encodes mono 16-bit PCM (signed little-endian, 2 bytes per sample)
     * at 8,000 Hz into a native `fLaC` stream, or returns `null` when the
     * input is empty, has an odd length, or the encoder fails.
     */
    @JvmStatic
    external fun flacEncodePcm(pcm: ByteArray): ByteArray?

    /**
     * Decodes a native `fLaC` stream into signed interleaved little-endian
     * PCM, capped at 1 MiB, or returns `null` when the input is not a
     * valid stream.
     */
    @JvmStatic
    external fun flacDecodePcm(stream: ByteArray): ByteArray?

    /**
     * Encodes one 16x16 YUV 4:2:0 frame (384 bytes, planar Y/Cb/Cr) into
     * an FFV1 packet, or returns `null` when the input length is wrong or
     * the encoder fails.
     */
    @JvmStatic
    external fun ffv1EncodeFrame(pixels: ByteArray): ByteArray?

    /**
     * Decodes one FFV1 packet for a 16x16 YUV 4:2:0 frame using the
     * default configuration record, or returns `null` when the packet is
     * invalid.
     */
    @JvmStatic
    external fun ffv1DecodeFrame(packet: ByteArray): ByteArray?
}

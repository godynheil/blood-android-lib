package ph.quisto.bloodlib.msgpack

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood MessagePack library (libmsgpack.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `msgpack.blood` in this directory's parent, backed
 * by upstream `pkg/msgpack`. A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; encode results come back as `jstring` handles carrying
 * lowercase hex of the wire bytes (MessagePack output is binary, not
 * text), which [hexToBytes] converts back to bytes.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object MsgpackLib {

    init {
        BloodCore.loadNative("msgpack")
    }

    /** A record the SDK can encode and decode. Wire form: `{"id":<u64>,"name":"<str>"}`. */
    data class Record(val id: ULong, val name: String)

    /**
     * Encodes [record] as MessagePack wire bytes. Returns `null` when the
     * name is not valid UTF-8 (the native side rejects it before writing).
     */
    @JvmStatic
    fun encode(record: Record): ByteArray? {
        val hex = encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))
        return hex?.let { hexToBytes(it) }
    }

    // The export is Java_ph_quisto_bloodlib_msgpack_MsgpackLib_encodeRecord,
    // so the external method must carry that exact name. It returns
    // lowercase hex of the wire bytes, or null on bad input.
    @JvmStatic
    external fun encodeRecord(id: Long, name: ByteArray): String?

    /**
     * Decodes MessagePack wire bytes and returns the `id` field, or `-1`
     * when the input is not a valid record. The full record is re-decoded
     * by callers that need the name.
     */
    @JvmStatic
    external fun decodeId(input: ByteArray): Long

    /**
     * Reads one `u64` field from MessagePack wire bytes through the
     * `Doc` DOM, or `-1` when the field is missing or the input is
     * malformed.
     */
    @JvmStatic
    external fun readU64Field(input: ByteArray, field: ByteArray): Long

    /** Convenience: read a `u64` field from wire bytes and a Kotlin string field name. */
    @JvmStatic
    fun readU64Field(input: ByteArray, field: String): Long =
        readU64Field(input, field.toByteArray(Charsets.UTF_8))

    /**
     * Encodes a MessagePack Timestamp (ext `-1`) as wire bytes, or
     * `null` when [nanoseconds] is outside `0..=999_999_999`.
     */
    @JvmStatic
    fun encodeTimestamp(seconds: Long, nanoseconds: Long): ByteArray? {
        val hex = encodeTimestampHex(seconds, nanoseconds)
        return hex?.let { hexToBytes(it) }
    }

    // The export is Java_ph_quisto_bloodlib_msgpack_MsgpackLib_encodeTimestampHex.
    @JvmStatic
    external fun encodeTimestampHex(seconds: Long, nanoseconds: Long): String?

    /** Lowercase hex to bytes. Odd-length or non-hex input yields `null`. */
    @JvmStatic
    fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        var i = 0
        while (i < out.size) {
            val hi = hexValue(hex[i * 2]) ?: return null
            val lo = hexValue(hex[i * 2 + 1]) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
            i += 1
        }
        return out
    }

    private fun hexValue(c: Char): Int? = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> c - 'a' + 10
        in 'A'..'F' -> c - 'A' + 10
        else -> null
    }
}

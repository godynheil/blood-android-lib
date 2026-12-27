package ph.quisto.bloodlib.cbor

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood CBOR library (libcbor.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `cbor.blood` in this directory's parent, backed by
 * upstream `pkg/cbor`. A `ByteArray` arrives as a `jbyteArray` handle, so
 * the exports unmarshal it through a local JNI vtable service; results
 * that are bytes come back as `jbyteArray` handles, and results that are
 * strings come back as `jstring` handles, which the JVM converts to
 * Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object CborLib {

    init {
        BloodCore.loadNative("cbor")
    }

    /** A record the SDK can encode and decode. Wire form: `{"id":<u64>,"name":"<str>"}` as CBOR. */
    data class Record(val id: ULong, val name: String)

    /** Encodes [record] as CBOR wire bytes. */
    @JvmStatic
    fun encode(record: Record): ByteArray =
        encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_cbor_CborLib_encodeRecord, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun encodeRecord(id: Long, name: ByteArray): ByteArray

    /**
     * Decodes [wire] and returns the `id` field, or `-1` when the input
     * is not a valid record. The full record is re-decoded by callers
     * that need the name.
     */
    @JvmStatic
    external fun decodeId(wire: ByteArray): Long

    /**
     * Decodes [wire] and returns the `name` field, or `null` when the
     * input is malformed.
     */
    @JvmStatic
    external fun decodeName(wire: ByteArray): String?

    /**
     * Reads one `u64` field from [wire] through the `Doc` tape DOM, or
     * `-1` when the field is missing or the document is malformed.
     */
    @JvmStatic
    external fun readU64Field(wire: ByteArray, field: ByteArray): Long

    /** Convenience: read a `u64` field from a Kotlin byte array. */
    @JvmStatic
    fun readU64FieldBytes(wire: ByteArray, field: String): Long =
        readU64Field(wire, field.toByteArray(Charsets.UTF_8))

    /** Decodes [wire] into a [Record], or `null` when malformed. */
    @JvmStatic
    fun decode(wire: ByteArray): Record? {
        val id = decodeId(wire)
        if (id < 0) return null
        val name = decodeName(wire) ?: return null
        return Record(id.toULong(), name)
    }
}

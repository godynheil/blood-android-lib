package ph.quisto.bloodlib.json

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood JSON library (libjson.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `json.blood` in this directory's parent, backed by
 * `std.json`. A `ByteArray` arrives as a `jbyteArray` handle, so the
 * exports unmarshal it through a local JNI vtable service; results that
 * are strings come back as `jstring` handles, which the JVM converts to
 * Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object JsonLib {

    init {
        BloodCore.loadNative("json")
    }

    /** A record the SDK can encode and decode. Wire form: `{"id":<u64>,"name":"<str>"}`. */
    data class Record(val id: ULong, val name: String)

    /** Encodes [record] as compact JSON. Never returns null. */
    @JvmStatic
    fun encode(record: Record): String =
        encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_json_JsonLib_encodeRecord, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun encodeRecord(id: Long, name: ByteArray): String

    /**
     * Decodes [input] and returns the `id` field, or `-1` when the input
     * is not a valid record. The full record is re-decoded by callers
     * that need the name.
     */
    @JvmStatic
    external fun decodeId(input: ByteArray): Long

    /**
     * Pretty-prints [input] with two-space indentation, or returns `null`
     * when the input is not valid JSON.
     */
    @JvmStatic
    external fun prettyPrint(input: ByteArray): String?

    /**
     * Reads one `u64` field from [input] through the streaming cursor,
     * or `-1` when the field is missing or the document is malformed.
     */
    @JvmStatic
    external fun readU64Field(input: ByteArray, field: ByteArray): Long

    /** Convenience: pretty-print a Kotlin string. */
    @JvmStatic
    fun prettyPrintText(input: String): String? = prettyPrint(input.toByteArray(Charsets.UTF_8))

    /** Convenience: read a `u64` field from a Kotlin string. */
    @JvmStatic
    fun readU64FieldText(input: String, field: String): Long =
        readU64Field(input.toByteArray(Charsets.UTF_8), field.toByteArray(Charsets.UTF_8))
}

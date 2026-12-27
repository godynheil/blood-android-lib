package ph.quisto.bloodlib.yaml

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood YAML library (libyaml.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `yaml.blood` in this directory's parent, backed by
 * upstream `pkg/yaml` (YAML 1.2.2 Core Schema). A `ByteArray` arrives as a
 * `jbyteArray` handle, so the exports unmarshal it through a local JNI
 * vtable service; results that are strings come back as `jstring` handles,
 * which the JVM converts to Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object YamlLib {

    init {
        BloodCore.loadNative("yaml")
    }

    /** A record the SDK can encode and decode. Wire form: `id: <u64>\nname: "<str>"\n`. */
    data class Record(val id: ULong, val name: String)

    /** Encodes [record] as YAML. Never returns null. */
    @JvmStatic
    fun encode(record: Record): String =
        encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_yaml_YamlLib_encodeRecord, so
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
     * Re-emits [input] through `yaml.emit`, or returns `null` when the
     * input is not valid YAML.
     */
    @JvmStatic
    external fun formatDocument(input: ByteArray): String?

    /**
     * Reads one `i64` field from [input] through `Doc.get`, or `-1` when
     * the field is missing, non-integer, or the document is malformed.
     */
    @JvmStatic
    external fun readI64Field(input: ByteArray, field: ByteArray): Long

    /** Convenience: re-emit a Kotlin string. */
    @JvmStatic
    fun formatDocumentText(input: String): String? = formatDocument(input.toByteArray(Charsets.UTF_8))

    /** Convenience: read an `i64` field from a Kotlin string. */
    @JvmStatic
    fun readI64FieldText(input: String, field: String): Long =
        readI64Field(input.toByteArray(Charsets.UTF_8), field.toByteArray(Charsets.UTF_8))
}
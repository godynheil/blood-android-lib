package ph.quisto.bloodlib.toml

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood TOML library (libtoml.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `toml.blood` in this directory's parent, backed by
 * upstream `pkg/toml`. A `ByteArray` arrives as a `jbyteArray` handle, so
 * the exports unmarshal it through a local JNI vtable service; results
 * that are strings come back as `jstring` handles, which the JVM converts
 * to Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object TomlLib {

    init {
        BloodCore.loadNative("toml")
    }

    /** A record the SDK can encode. Wire form: `id = <u64>\nname = "<str>"\n`. */
    data class Record(val id: ULong, val name: String)

    /** Encodes [record] as TOML. Never returns null. */
    @JvmStatic
    fun encode(record: Record): String =
        encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_toml_TomlLib_encodeRecord, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun encodeRecord(id: Long, name: ByteArray): String

    /**
     * Parses [input] and returns the `id` field, or `-1` when the input
     * is not valid TOML or `id` is missing or not an integer.
     */
    @JvmStatic
    external fun decodeId(input: ByteArray): Long

    /**
     * Parses [input] and returns the `name` field, or `null` when the
     * input is not valid TOML or `name` is missing or not a string.
     */
    @JvmStatic
    external fun decodeName(input: ByteArray): String?

    /**
     * Canonically formats [input] with `toml.format` (2-space indent,
     * original key order, comments preserved), or returns `null` when
     * the input is not valid TOML.
     */
    @JvmStatic
    external fun formatToml(input: ByteArray): String?

    /** Convenience: decode the `id` field from a Kotlin string. */
    @JvmStatic
    fun decodeIdText(input: String): Long =
        decodeId(input.toByteArray(Charsets.UTF_8))

    /** Convenience: decode the `name` field from a Kotlin string. */
    @JvmStatic
    fun decodeNameText(input: String): String? =
        decodeName(input.toByteArray(Charsets.UTF_8))

    /** Convenience: format a Kotlin string as TOML. */
    @JvmStatic
    fun formatTomlText(input: String): String? =
        formatToml(input.toByteArray(Charsets.UTF_8))
}

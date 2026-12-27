package ph.quisto.bloodlib.protobuf

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood Protobuf wire codec (libprotobuf.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `protobuf.blood` in this directory's parent, over
 * the upstream `proto` wire package. One message type ships here:
 * `Record` (`id` field 1, `name` field 2). There is no schema parser;
 * codecs are hand-written per message.
 *
 * `ByteArray` parameters arrive as `jbyteArray` handles and are
 * unmarshalled through a local JNI vtable service. Malformed input
 * returns `null` / `-1`; it never traps.
 */
object ProtoLib {

    init {
        BloodCore.loadNative("protobuf")
    }

    /** The one message type shipped here. Wire form: `id` field 1, `name` field 2. */
    data class Record(val id: ULong, val name: String)

    /** Encodes [record] to Protobuf wire bytes. */
    @JvmStatic
    fun encode(record: Record): ByteArray =
        encodeRecord(record.id.toLong(), record.name.toByteArray(Charsets.UTF_8))

    /** Decodes [wire] and returns the `id` field, or `-1` when malformed. */
    @JvmStatic
    external fun decodeId(wire: ByteArray): Long

    /**
     * Decodes [wire] and returns the `name` field, or `null` when the
     * input is malformed.
     */
    @JvmStatic
    external fun decodeName(wire: ByteArray): String?

    /**
     * Decodes [wire] into a [Record], or `null` when malformed. The
     * name is re-decoded from the same bytes; a second decode is cheap
     * for the message sizes this codec targets.
     */
    @JvmStatic
    fun decode(wire: ByteArray): Record? {
        val id = decodeId(wire)
        if (id < 0) return null
        val name = decodeName(wire) ?: return null
        return Record(id.toULong(), name)
    }

    private external fun encodeRecord(id: Long, name: ByteArray): ByteArray
}

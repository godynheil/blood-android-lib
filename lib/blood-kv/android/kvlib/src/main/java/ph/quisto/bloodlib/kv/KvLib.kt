package ph.quisto.bloodlib.kv

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood key-value store (libblood_kv.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `kv.blood` in this directory's parent, over the
 * upstream `kv` LSM engine. Each call opens the store, does one
 * operation, and closes it, so no handle escapes a call. Pass an
 * absolute directory from `getFilesDir()`; the store is created on
 * first use.
 *
 * `ByteArray` parameters arrive as `jbyteArray` handles and are
 * unmarshalled through a local JNI vtable service. Failures return
 * `false` / `null` / `-1`; they never trap.
 */
object KvLib {

    init {
        BloodCore.loadNative("blood_kv")
    }

    /** Stores [value] under [key]. Returns `true` on success. */
    @JvmStatic
    fun put(dir: String, key: ByteArray, value: ByteArray): Boolean =
        putNative(dir.toByteArray(Charsets.UTF_8), key, value)

    /** Reads [key], or `null` when the key is missing or the store cannot be opened. */
    @JvmStatic
    fun get(dir: String, key: ByteArray): ByteArray? =
        getNative(dir.toByteArray(Charsets.UTF_8), key)

    /** Deletes [key]. Returns `true` when the key existed and was removed. */
    @JvmStatic
    fun delete(dir: String, key: ByteArray): Boolean =
        deleteNative(dir.toByteArray(Charsets.UTF_8), key)

    /** Number of entries in the store, or `-1` when the store cannot be opened. */
    @JvmStatic
    fun count(dir: String): Long =
        countNative(dir.toByteArray(Charsets.UTF_8))

    private external fun putNative(dir: ByteArray, key: ByteArray, value: ByteArray): Boolean

    private external fun getNative(dir: ByteArray, key: ByteArray): ByteArray?

    private external fun deleteNative(dir: ByteArray, key: ByteArray): Boolean

    private external fun countNative(dir: ByteArray): Long
}

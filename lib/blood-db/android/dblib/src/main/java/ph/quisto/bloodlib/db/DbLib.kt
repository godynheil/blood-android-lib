package ph.quisto.bloodlib.db

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood SQLite store (libblood_db.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `db.blood` in this directory's parent, over the
 * upstream `bsqlite` engine. Each call opens the database, runs one
 * statement with bound parameters, and closes it, so no handle escapes
 * a call. Pass an absolute file path from `getFilesDir()`; the parent
 * directory is created on first use.
 *
 * `ByteArray` parameters arrive as `jbyteArray` handles and are
 * unmarshalled through a local JNI vtable service. Failures return
 * `false` / `null` / `-1`; they never trap.
 */
object DbLib {

    init {
        BloodCore.loadNative("blood_db")
    }

    /** Stores [value] under [key] in the database at [path]. Returns `true` on success. */
    @JvmStatic
    fun put(path: String, key: ByteArray, value: ByteArray): Boolean =
        putNative(path.toByteArray(Charsets.UTF_8), key, value)

    /** Reads [key], or `null` when the key is missing or the database cannot be opened. */
    @JvmStatic
    fun get(path: String, key: ByteArray): ByteArray? =
        getNative(path.toByteArray(Charsets.UTF_8), key)

    /** Deletes [key]. Returns `true` when the key existed and was removed. */
    @JvmStatic
    fun delete(path: String, key: ByteArray): Boolean =
        deleteNative(path.toByteArray(Charsets.UTF_8), key)

    /** Number of entries in the database at [path], or `-1` when it cannot be opened. */
    @JvmStatic
    fun count(path: String): Long =
        countNative(path.toByteArray(Charsets.UTF_8))

    private external fun putNative(path: ByteArray, key: ByteArray, value: ByteArray): Boolean

    private external fun getNative(path: ByteArray, key: ByteArray): ByteArray?

    private external fun deleteNative(path: ByteArray, key: ByteArray): Boolean

    private external fun countNative(path: ByteArray): Long
}
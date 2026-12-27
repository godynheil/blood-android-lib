package ph.quisto.bloodlib.bitmap

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood bitmap library (libbitmap.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `bitmap.blood`, backed by upstream `pkg/bitmap`'s
 * `Roaring64`. Inputs are comma-separated `u64` ids; a `ByteArray`
 * arrives as a `jbyteArray` handle, so the exports unmarshal it through
 * a local JNI vtable service; string results come back as `jstring`
 * handles, which the JVM converts to Kotlin `String` automatically.
 *
 * Malformed input returns `null` from the string-returning method and
 * `-1` from the numeric ones. It never traps. Pure compute: no host
 * caps, no networking, no auth, no crypto, no TLS.
 */
object BitmapLib {

    init {
        BloodCore.loadNative("bitmap")
    }

    /**
     * Popcount of a comma-separated id list such as `"1,2,3"`.
     * Duplicates collapse. Returns the distinct count, or `-1` when the
     * input is malformed (empty token, trailing comma, non-digit, or a
     * value above `u64.MAX`). Empty input counts as `0`.
     */
    @JvmStatic
    fun popcount(ids: String): Long = popcount(ids.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_bitmap_BitmapLib_popcount, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun popcount(ids: ByteArray): Long

    /**
     * `1` when [id] is in the comma-separated set, `0` when absent,
     * `-1` on malformed input or a negative [id].
     */
    @JvmStatic
    fun contains(ids: String, id: Long): Long =
        contains(ids.toByteArray(Charsets.UTF_8), id)

    @JvmStatic
    external fun contains(ids: ByteArray, id: Long): Long

    /**
     * Set operation between two comma-separated id lists. [op] is one of
     * `"and"` (intersection), `"or"` (union), `"xor"` (symmetric
     * difference), or `"diff"` ([a] minus [b]). Returns the resulting ids
     * sorted ascending, comma-separated, or `null` on malformed input or
     * an unknown op.
     */
    @JvmStatic
    fun combine(a: String, b: String, op: String): String? =
        combine(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8),
            op.toByteArray(Charsets.UTF_8))

    @JvmStatic
    external fun combine(a: ByteArray, b: ByteArray, op: ByteArray): String?
}

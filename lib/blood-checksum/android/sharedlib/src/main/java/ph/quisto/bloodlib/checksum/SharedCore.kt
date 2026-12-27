package ph.quisto.bloodlib.checksum

/**
 * Kotlin facade over the shared Blood checksum (libshared_core.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * [checksum] and never declare `external fun` or `System.loadLibrary`
 * themselves.
 *
 * The native side is `core.blood` in this directory's parent. It exports
 * `Java_ph_quisto_bloodlib_checksum_SharedCore_checksumNative` taking
 * (JNIEnv* env, jobject thiz, ptr, size_t) -> jlong, with the bit pattern
 * preserved. The desktop and WebAssembly shells that remain are maintainer
 * test oracles only; Android is the deliverable.
 */
object SharedCore {

    init {
        // The .so arrives inside the AAR (jni/arm64-v8a/libshared_core.so).
        // Gradle unpacks it into the consumer APK at build time.
        System.loadLibrary("shared_core")
    }

    /**
     * FNV-1a 64-bit checksum of [data]. Matches `core.blood` and the desktop
     * exe. Returns `ULong`: the native side returns a `jlong` bit pattern,
     * and FNV-1a values routinely exceed `Long.MAX_VALUE`.
     */
    @JvmStatic
    fun checksum(data: ByteArray): ULong = checksumNative(data).toULong()

    private external fun checksumNative(data: ByteArray): Long
}

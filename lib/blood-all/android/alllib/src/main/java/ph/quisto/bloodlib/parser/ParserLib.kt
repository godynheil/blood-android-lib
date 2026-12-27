package ph.quisto.bloodlib.parser

/**
 * Kotlin facade over the Blood wire header parser (libparser_jni.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * [parseHeader] and never declare `external fun` or `System.loadLibrary`
 * themselves.
 *
 * The native side is `parser.blood` in this directory's parent. Its
 * `@export("Java_ph_quisto_bloodlib_parser_ParserLib_parseHeader")` maps to
 * this method's signature: (JNIEnv* env, jobject thiz, jbyteArray, jint) -> jlong.
 * The export unmarshals at most 12 bytes of the array through a local JNI
 * vtable service; a `jbyteArray` is a handle, not a native address, so it
 * cannot be passed as a `(ptr, size_t)` slice.
 */
object ParserLib {

    init {
        // The .so arrives inside the AAR (jni/arm64-v8a/libparser_jni.so).
        // Gradle unpacks it into the consumer APK at build time.
        System.loadLibrary("parser_jni")
    }

    /** Status codes returned by [parseHeader]. */
    const val OK: Long = 0L
    const val TOO_SHORT: Long = -1L
    const val BAD_MAGIC: Long = -2L
    const val BAD_VERSION: Long = -3L
    const val OVERSIZED: Long = -4L

    /**
     * Parses a 12-byte little-endian packet header. Returns one of the
     * status constants above; payload bytes are never read.
     * `maxPayload` is `i32` on the Blood side, hence `Int` (jint) here.
     * The export unmarshals at most 12 bytes of [packet].
     */
    @JvmStatic
    external fun parseHeader(packet: ByteArray, maxPayload: Int): Long
}

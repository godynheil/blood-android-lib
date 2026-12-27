package ph.quisto.bloodlib.hello

/**
 * Kotlin facade over the Blood cdylib (libhello_jni.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * [add] and never declare `external fun` or `System.loadLibrary` themselves.
 *
 * The native side is `hello.blood` in this directory's parent. Its
 * `@export("Java_ph_quisto_bloodlib_hello_BloodLib_bloodAdd")` maps to this
 * method's signature: (JNIEnv* env, jobject thiz, jlong a, jlong b) -> jlong,
 * with env/thiz modeled as opaque u64 on the Blood side.
 */
object BloodLib {

    init {
        // The .so arrives inside the AAR (jni/arm64-v8a/libhello_jni.so).
        // Gradle unpacks it into the consumer APK at build time.
        System.loadLibrary("hello_jni")
    }

    /** Adds two numbers. Primitive-only by design; strings/arrays need pkg/jni. */
    @JvmStatic
    fun add(a: Long, b: Long): Long = bloodAdd(a, b)

    private external fun bloodAdd(a: Long, b: Long): Long
}

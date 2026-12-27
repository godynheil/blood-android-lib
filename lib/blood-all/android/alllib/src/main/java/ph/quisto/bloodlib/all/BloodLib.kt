package ph.quisto.bloodlib.all

/**
 * Entry point for the combined AAR. Loads all three native libraries in one
 * place so a consumer can call [initialize] once instead of relying on the
 * facade `init` blocks to fire lazily.
 *
 * The facades themselves still load their own library in their `init`
 * blocks; calling [initialize] first is optional but makes load order
 * explicit and fails fast if a `.so` is missing from the APK.
 */
object BloodLib {

    @JvmStatic
    fun initialize() {
        System.loadLibrary("hello_jni")
        System.loadLibrary("parser_jni")
        System.loadLibrary("shared_core")
    }
}

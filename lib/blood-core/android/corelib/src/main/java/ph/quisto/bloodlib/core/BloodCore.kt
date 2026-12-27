package ph.quisto.bloodlib.core

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared entry point for the Blood SDK family.
 *
 * Every native module in this family follows the same rules, and they live
 * here so each facade does not re-decide them:
 *
 * - arm64 only. A device without `arm64-v8a` in `ro.product.cpu.abilist`
 *   cannot load any Blood native library; [capabilities] reports that
 *   instead of letting a `System.loadLibrary` crash do it.
 * - Traps return zero on a native export. Callers check the trap code on
 *   the same thread immediately after the call; see [NativeTrap].
 * - Native libraries are loaded once, by the facade that owns them.
 *   [loadNative] is idempotent and records the load instead of retrying.
 *
 * This module is Kotlin only. It has no native code and no Blood package:
 * it is the contract the native modules inherit, not a wrapper.
 */
object BloodCore {

    /** SDK version, shared by every artifact in the family. */
    const val VERSION: String = "0.1.0"

    /** Minimum Android API level for any Blood native library. */
    const val MIN_SDK: Int = 28

    /** The only ABI any Blood native library is built for. */
    const val SUPPORTED_ABI: String = "arm64-v8a"

    private val initialized = AtomicBoolean(false)
    private val loaded = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /**
     * Marks the SDK as initialized. Idempotent: repeated calls are no-ops
     * and return `false` after the first. There is no native work here on
     * purpose; facades load their own libraries.
     */
    @JvmStatic
    fun initialize(): Boolean = initialized.compareAndSet(false, true)

    fun isInitialized(): Boolean = initialized.get()

    /**
     * Loads a native library by name, once. Returns `true` if this call
     * performed the load, `false` if it was already loaded. A failed load
     * propagates as `UnsatisfiedLinkError`; callers should check
     * [capabilities] first on unsupported devices.
     */
    @JvmStatic
    fun loadNative(name: String): Boolean {
        if (!loaded.add(name)) return false
        System.loadLibrary(name)
        return true
    }

    fun isLoaded(name: String): Boolean = loaded.contains(name)

    /** Snapshot of what this device can run. */
    @JvmStatic
    fun capabilities(): Capabilities = Capabilities.fromSystem()

    /**
     * Reads the trap code left by the most recent native call on this
     * thread. A non-zero value means the export trapped and returned zero;
     * the caller must not trust the return value.
     *
     * Implemented by the `blood-jni` module, which owns the
     * `blood_last_trap_code()` symbol. Until a facade ships it, callers
     * treat a zero return as ambiguous and check the result themselves.
     */
    @JvmStatic
    fun trapCode(): Long = 0L

    /** What this device can run, as detected at call time. */
    data class Capabilities(
        val supportedAbi: Boolean,
        val sdkAtLeastMinimum: Boolean,
        val abis: List<String>,
        val sdkInt: Int,
    ) {
        val nativeSupported: Boolean get() = supportedAbi && sdkAtLeastMinimum

        companion object {
            @JvmStatic
            fun fromSystem(): Capabilities {
                val abis = android.os.Build.SUPPORTED_ABIS.toList()
                return Capabilities(
                    supportedAbi = SUPPORTED_ABI in abis,
                    sdkAtLeastMinimum = android.os.Build.VERSION.SDK_INT >= MIN_SDK,
                    abis = abis,
                    sdkInt = android.os.Build.VERSION.SDK_INT,
                )
            }
        }
    }
}

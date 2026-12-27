package ph.quisto.bloodlib.platform

import android.app.Application
import android.os.Build
import ph.quisto.bloodlib.core.BloodCore

/**
 * Device and OS capability checks for the Blood SDK family.
 *
 * Blood native code only runs on `arm64-v8a` devices at API 28 or
 * higher. This module turns that gate into a decision a caller can act
 * on: [requireSupported] throws a typed [UnsupportedDeviceException]
 * instead of letting a `System.loadLibrary` crash do it, and
 * [fallback] lets a caller pick a pure-Kotlin path when the device
 * cannot run native code.
 *
 * The underlying detection lives in [BloodCore.capabilities]; this
 * module adds the policy on top of it.
 */
object Platform {

    /** True when this device can load any Blood native library. */
    @JvmStatic
    fun isNativeSupported(): Boolean = BloodCore.capabilities().nativeSupported

    /** The device's ABI list, in priority order. */
    @JvmStatic
    fun abis(): List<String> = Build.SUPPORTED_ABIS.toList()

    /** The device's API level. */
    @JvmStatic
    fun sdkInt(): Int = Build.VERSION.SDK_INT

    /** The device model, for diagnostics only. */
    @JvmStatic
    fun model(): String = Build.MODEL

    /**
     * Throws [UnsupportedDeviceException] when this device cannot run
     * native Blood code. Call it before loading a library.
     */
    @JvmStatic
    fun requireSupported() {
        val caps = BloodCore.capabilities()
        if (!caps.nativeSupported) {
            throw UnsupportedDeviceException(
                "device cannot run Blood native code: abis=${caps.abis}, sdk=${caps.sdkInt}, " +
                    "need ${BloodCore.SUPPORTED_ABI} and API >= ${BloodCore.MIN_SDK}",
            )
        }
    }

    /**
     * Runs [native] when the device supports native code, otherwise
     * [fallback]. The fallback is a pure-Kotlin path that must produce
     * the same result; callers keep it small and honest.
     */
    @JvmStatic
    fun <T> fallback(native: () -> T, fallback: () -> T): T =
        if (isNativeSupported()) native() else fallback()

    /** Thrown by [requireSupported] when the device cannot run native code. */
    class UnsupportedDeviceException(message: String) : IllegalStateException(message)
}

package ph.quisto.bloodlib.core

/**
 * Error mapping shared by every Blood SDK facade.
 *
 * Native exports return status codes, not exceptions. A facade maps a code
 * to one of these values instead of inventing its own meaning per module.
 * The concrete codes are defined per module (for example `ParserLib`'s
 * `OK`/`TOO_SHORT`/`BAD_MAGIC`/`OVERSIZED`); this type is the common
 * shape they translate into.
 */
sealed interface BloodError {

    /** The native call succeeded. */
    data object Ok : BloodError

    /** The input was too short to parse. */
    data object TooShort : BloodError

    /** The input did not match the expected format. */
    data object BadFormat : BloodError

    /** The input was well-formed but exceeded a caller-supplied limit. */
    data object Oversized : BloodError

    /** The native export trapped and returned zero. See [BloodCore.trapCode]. */
    data class Trap(val code: Long) : BloodError

    /** The device cannot run native Blood code at all. */
    data class UnsupportedDevice(val reason: String) : BloodError

    /** The native library could not be loaded. */
    data class NativeLoad(val name: String, val cause: Throwable) : BloodError

    companion object {
        /** Maps a signed status code to the generic shape. */
        @JvmStatic
        fun fromCode(code: Long): BloodError = when (code) {
            0L -> Ok
            -1L -> TooShort
            -2L -> BadFormat
            -3L -> BadFormat
            -4L -> Oversized
            else -> Trap(code)
        }
    }
}

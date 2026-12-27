package ph.quisto.bloodlib.jni

import ph.quisto.bloodlib.core.BloodCore

/**
 * Trap-code reader for Blood native exports.
 *
 * A native export that traps returns zero, so a caller cannot tell a
 * genuine zero from a failure. `trapCode()` reads the runtime's
 * thread-local trap code immediately after the call; a non-zero value
 * means the call trapped and its return value must not be trusted.
 *
 * The native side is `jni.blood` in this directory's parent, which
 * imports `blood_last_trap_code` from the Blood runtime. It loads through
 * [BloodCore.loadNative], so the library is loaded once per process.
 */
object JniTrap {

    init {
        BloodCore.loadNative("blood_jni")
    }

    // The export is Java_ph_quisto_bloodlib_jni_JniTrap_trapCode, so the
    // external method must carry that exact name.
    @JvmStatic
    external fun trapCode(): Long
}

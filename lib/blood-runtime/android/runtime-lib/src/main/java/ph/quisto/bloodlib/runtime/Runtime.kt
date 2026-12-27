package ph.quisto.bloodlib.runtime

import ph.quisto.bloodlib.core.BloodCore
import java.util.concurrent.atomic.AtomicInteger

/**
 * Thread entry/exit for Blood native code.
 *
 * Every Blood cdylib exports `blood_thread_enter` and `blood_thread_leave`
 * (see `blood guide ffi`). A Kotlin thread that calls into a Blood
 * library must enter the runtime first and leave it when done; the
 * runtime tracks per-thread state and traps.
 *
 * Use [enter] / [leave] directly, or [scope] which pairs them and
 * restores the previous depth on exit, including on exception.
 *
 * The native side is `runtime.blood` in this directory's parent, which
 * imports the two runtime symbols through an `extern service`.
 */
object Runtime {

    init {
        BloodCore.loadNative("blood_runtime")
    }

    private val depth = ThreadLocal.withInitial { 0 }

    /** Enters the runtime on the current thread. Pair with [leave]. */
    @JvmStatic
    fun enter() {
        threadEnter()
        depth.set(depth.get() + 1)
        netEntries.incrementAndGet()
    }

    /** Leaves the runtime on the current thread. */
    @JvmStatic
    fun leave() {
        val current = depth.get()
        if (current <= 0) {
            throw IllegalStateException("Runtime.leave() called without a matching enter()")
        }
        depth.set(current - 1)
        netEntries.decrementAndGet()
        threadLeave()
    }

    /** Current entry depth on this thread. */
    @JvmStatic
    fun depth(): Int = depth.get()

    /** Runs [block] inside the runtime, leaving on exit even on exception. */
    @JvmStatic
    fun <T> scope(block: () -> T): T {
        enter()
        try {
            return block()
        } finally {
            leave()
        }
    }

    private external fun threadEnter()

    private external fun threadLeave()

    /** Total enters minus leaves across all threads, for leak detection. */
    @JvmStatic
    val netEntries: AtomicInteger = AtomicInteger(0)
}

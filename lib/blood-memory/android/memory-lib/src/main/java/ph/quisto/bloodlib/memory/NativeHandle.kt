package ph.quisto.bloodlib.memory

import java.util.concurrent.atomic.AtomicLong

/**
 * Ownership tracking for native handles.
 *
 * A Blood native module that allocates a handle on the native side must
 * have exactly one owner on the Kotlin side. This registry makes that
 * explicit instead of relying on convention: a handle is registered once
 * when it is created, released once when it is freed, and any attempt to
 * release it twice or use it after release is caught here rather than
 * corrupting the native heap.
 *
 * Handles are opaque `Long` values (the native pointer or object id).
 * This module is Kotlin only; it tracks ownership, it does not allocate.
 */
object NativeHandleRegistry {

    private val live = java.util.concurrent.ConcurrentHashMap<Long, Handle>()

    /** Total handles created and not yet released. */
    @JvmStatic
    fun liveCount(): Int = live.size

    /** Total handles ever registered, including released ones. */
    private val created = AtomicLong(0)

    @JvmStatic
    fun createdCount(): Long = created.get()

    /**
     * Registers a native handle. Returns a [Handle] that owns it; the
     * handle must be released exactly once.
     */
    @JvmStatic
    fun register(nativeId: Long, owner: String): Handle {
        require(nativeId != 0L) { "native handle id must not be 0" }
        require(!live.containsKey(nativeId)) {
            "native handle $nativeId is already registered (owner: ${live[nativeId]?.owner})"
        }
        created.incrementAndGet()
        val handle = Handle(nativeId, owner)
        live[nativeId] = handle
        return handle
    }

    /** Releases a handle registered through [register]. */
    @JvmStatic
    fun release(handle: Handle): Boolean = live.remove(handle.id, handle)

    /** True if the handle is still registered and owned. */
    @JvmStatic
    fun isLive(handle: Handle): Boolean = live[handle.id] === handle

    /** Snapshot of live handles, for leak reporting. */
    @JvmStatic
    fun liveHandles(): List<Handle> = live.values.toList()

    /** A single owned native handle. */
    class Handle internal constructor(val id: Long, val owner: String) {

        @Volatile
        private var released = false

        val isReleased: Boolean get() = released

        /** Releases this handle. Returns `false` if it was already released. */
        fun release(): Boolean {
            synchronized(this) {
                if (released) return false
                released = true
            }
            return NativeHandleRegistry.release(this)
        }

        /** Fails fast if the handle was already released. */
        fun requireLive() {
            if (released) {
                throw IllegalStateException("native handle $id ($owner) was already released")
            }
        }

        override fun toString(): String = "NativeHandle(id=$id, owner=$owner, released=$released)"
    }
}

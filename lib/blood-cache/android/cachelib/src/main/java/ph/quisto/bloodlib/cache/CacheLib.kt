package ph.quisto.bloodlib.cache

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood in-memory cache library (libcache.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `cache.blood` in this module's parent, backed by
 * upstream `pkg/cache`. Cache state is a problem for stateless exports,
 * so every native export is single-shot: it builds a fresh cache from
 * a `ByteArray` op list and returns the final result in one call.
 * Nothing persists between calls and nothing is stored on disk. The op
 * list is one op per line:
 *
 *     PUT key value            put (LRU and Cache)
 *     PUT_TTL key value ttl   put_with_ttl (Cache only; ttl in logical ns)
 *     GET key                 lookup; a hit promotes the entry (LRU)
 *     ADVANCE delta           advance the logical clock (Cache only)
 *     DEL key                 remove
 *
 * The logical clock starts at 0 and moves only via `ADVANCE`, so TTL
 * results are deterministic. A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; results that are strings come back as `jstring` handles,
 * which the JVM converts to Kotlin `String` automatically.
 *
 * Malformed op lists and non-positive capacities return `null` from
 * the string-returning methods and `-1` from `lruSizeAfter`. It never
 * traps.
 */
object CacheLib {

    init {
        BloodCore.loadNative("cache")
    }

    /**
     * Replays [script] against a fresh LRU cache of [capacity] entries
     * and returns one line per `GET`/`DEL` plus a final summary line
     * (`hits=… misses=… size=… capacity=…`), or `null` when the
     * capacity is not positive or the op list is malformed.
     * `PUT_TTL` and `ADVANCE` are Cache-only ops and make the whole
     * replay fail.
     */
    @JvmStatic
    external fun runLruOps(capacity: Long, script: ByteArray): String?

    /**
     * Replays [script] against a fresh `Cache` with the `Lru` policy
     * and returns one line per `GET`/`DEL` plus a final summary line,
     * or `null` on invalid capacity or a malformed op list. The
     * logical clock starts at 0 and moves only via `ADVANCE`.
     */
    @JvmStatic
    external fun runCacheOps(capacity: Long, script: ByteArray): String?

    /**
     * Replays [script] against a fresh `Cache` with the `TinyLfu`
     * policy and returns one line per `GET`/`DEL` plus a final summary
     * line, or `null` on invalid capacity or a malformed op list.
     */
    @JvmStatic
    external fun runTinyLfuOps(capacity: Long, script: ByteArray): String?

    /**
     * Replays an LRU op list and returns the final size, or `-1` when
     * the capacity is invalid or the op list is malformed.
     */
    @JvmStatic
    external fun lruSizeAfter(capacity: Long, script: ByteArray): Long

    /** Convenience: replay an LRU op list from a Kotlin string. */
    @JvmStatic
    fun runLruOpsText(capacity: Long, script: String): String? =
        runLruOps(capacity, script.toByteArray(Charsets.UTF_8))

    /** Convenience: replay a Cache/LRU op list from a Kotlin string. */
    @JvmStatic
    fun runCacheOpsText(capacity: Long, script: String): String? =
        runCacheOps(capacity, script.toByteArray(Charsets.UTF_8))

    /** Convenience: replay a Cache/TinyLFU op list from a Kotlin string. */
    @JvmStatic
    fun runTinyLfuOpsText(capacity: Long, script: String): String? =
        runTinyLfuOps(capacity, script.toByteArray(Charsets.UTF_8))

    /** Convenience: final LRU size after replaying a Kotlin string. */
    @JvmStatic
    fun lruSizeAfterText(capacity: Long, script: String): Long =
        lruSizeAfter(capacity, script.toByteArray(Charsets.UTF_8))
}

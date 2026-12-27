package ph.quisto.bloodlib.http

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood HTTP client (libblood_http.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `http.blood` in this directory's parent, over the
 * upstream `http` client. Each call provides the live host stack
 * (`std.sys.Host`, `std.tasks.PoolTasks`, `http.DnsLookup`,
 * `http.Client.Live`) inside the export, then runs one request.
 *
 * Client-only. No server, no headers, no auth, no tokens: nothing
 * secret can ride along. Failures return `-1` / `null`; they never trap.
 */
object HttpLib {

    init {
        BloodCore.loadNative("blood_http")
    }

    /** Performs a GET and returns the status code, or `-1` when the request fails. */
    @JvmStatic
    fun getStatus(url: String): Long =
        getStatusNative(url.toByteArray(Charsets.UTF_8))

    /** Performs a GET and returns the response body, or `null` when the request fails. */
    @JvmStatic
    fun getBody(url: String): ByteArray? =
        getBodyNative(url.toByteArray(Charsets.UTF_8))

    /** Performs a POST with [body] as the payload and returns the status code, or `-1`. */
    @JvmStatic
    fun postStatus(url: String, body: ByteArray): Long =
        postStatusNative(url.toByteArray(Charsets.UTF_8), body)

    private external fun getStatusNative(url: ByteArray): Long

    private external fun getBodyNative(url: ByteArray): ByteArray?

    private external fun postStatusNative(url: ByteArray, body: ByteArray): Long
}
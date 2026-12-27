package ph.quisto.bloodlib.jsonrpc

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood JSON-RPC 2.0 message-shaping library
 * (libjsonrpc.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `jsonrpc.blood` in this directory's parent, backed
 * by upstream `pkg/jsonrpc` (message shaping only). A `ByteArray`
 * arrives as a `jbyteArray` handle, so the exports unmarshal it through
 * a local JNI vtable service; results that are strings come back as
 * `jstring` handles, which the JVM converts to Kotlin `String`
 * automatically.
 *
 * Message shaping only: no transport, no networking, no server, no
 * auth, no tokens, no crypto, no TLS. Every method takes bytes or
 * scalars and returns a shaped JSON string or a number.
 *
 * Malformed input returns `null` from the string-returning methods and
 * `-1` from the numeric ones. It never traps.
 */
object JsonRpcLib {

    init {
        BloodCore.loadNative("jsonrpc")
    }

    /**
     * Builds a JSON-RPC 2.0 request string for [id] and [method], with
     * optional raw JSON [params]. Pass `null` or an empty [params] for
     * no params (the wire form then omits `params`). [params] must be a
     * JSON array or object; anything else returns `null`.
     */
    @JvmStatic
    fun buildRequest(id: Long, method: String, params: String? = null): String? =
        buildRequest(id, method.toByteArray(Charsets.UTF_8),
            params?.toByteArray(Charsets.UTF_8) ?: ByteArray(0))

    // The export is Java_ph_quisto_bloodlib_jsonrpc_JsonRpcLib_buildRequest,
    // so the external method must carry that exact name.
    @JvmStatic
    external fun buildRequest(id: Long, method: ByteArray, params: ByteArray): String?

    /**
     * Builds a JSON-RPC 2.0 notification string for [method], with
     * optional raw JSON [params] (pass `null` for none). Notifications
     * have no `id`. Returns `null` when [params] is not a JSON array or
     * object.
     */
    @JvmStatic
    fun buildNotification(method: String, params: String? = null): String? =
        buildNotification(method.toByteArray(Charsets.UTF_8),
            params?.toByteArray(Charsets.UTF_8) ?: ByteArray(0))

    // The export is Java_ph_quisto_bloodlib_jsonrpc_JsonRpcLib_buildNotification.
    @JvmStatic
    external fun buildNotification(method: ByteArray, params: ByteArray): String?

    /**
     * Builds a JSON-RPC 2.0 error response string for [id], [code], and
     * [message]. Returns `null` when the message cannot be carried as a
     * `jstring`.
     */
    @JvmStatic
    fun buildErrorResponse(id: Long, code: Int, message: String): String? =
        buildErrorResponse(id, code, message.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_jsonrpc_JsonRpcLib_buildErrorResponse.
    @JvmStatic
    external fun buildErrorResponse(id: Long, code: Int, message: ByteArray): String?

    /**
     * Extracts the `method` name from a JSON-RPC 2.0 request or
     * notification string, or `null` when the input is malformed.
     */
    @JvmStatic
    fun requestMethod(input: String): String? =
        requestMethod(input.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_jsonrpc_JsonRpcLib_requestMethod.
    @JvmStatic
    external fun requestMethod(input: ByteArray): String?

    /**
     * Reads the `error.code` of a JSON-RPC 2.0 response, or `-1` when the
     * input is malformed or carries a `result` instead of an `error`.
     */
    @JvmStatic
    fun responseErrorCode(input: String): Long =
        responseErrorCode(input.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_jsonrpc_JsonRpcLib_responseErrorCode.
    @JvmStatic
    external fun responseErrorCode(input: ByteArray): Long
}

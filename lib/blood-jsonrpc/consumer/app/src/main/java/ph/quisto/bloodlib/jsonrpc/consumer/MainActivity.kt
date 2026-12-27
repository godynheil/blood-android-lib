package ph.quisto.bloodlib.jsonrpc.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.jsonrpc.JsonRpcLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val request = JsonRpcLib.buildRequest(42L, "add", "[1,2,3]")
        val noParams = JsonRpcLib.buildRequest(7L, "ping")
        val notification = JsonRpcLib.buildNotification("log", "[\"hi\"]")
        val errorResponse = JsonRpcLib.buildErrorResponse(3L, -32601, "Method not found")
        val method = JsonRpcLib.requestMethod("{\"jsonrpc\":\"2.0\",\"method\":\"ping\",\"id\":7}")
        val badMethod = JsonRpcLib.requestMethod("{not json")
        val errorCode = JsonRpcLib.responseErrorCode(errorResponse ?: "")
        val okCode = JsonRpcLib.responseErrorCode("{\"jsonrpc\":\"2.0\",\"result\":42,\"id\":9}")
        val result = """
            request: $request
            request no params: $noParams
            notification: $notification
            error response: $errorResponse
            method: $method
            bad method: $badMethod
            error code: $errorCode
            ok response code: $okCode
        """.trimIndent()
        BloodTestLayout.show(this, "blood-jsonrpc", result)
    }
}

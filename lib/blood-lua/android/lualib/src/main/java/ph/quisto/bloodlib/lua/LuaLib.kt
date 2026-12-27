package ph.quisto.bloodlib.lua

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood Lua library (liblua.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `lua.blood` in this directory's parent, backed by
 * upstream `pkg/lua` — a pure-Blood, sandboxed Lua 5.1 interpreter that
 * upstream marks "early". A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; string results come back as `jstring` handles, which the JVM
 * converts to Kotlin `String` automatically.
 *
 * Every export runs the script in a fresh sandboxed VM with the
 * standard limits. Bad script input returns `-1` from the numeric
 * methods and `null` from the string method; it never traps. The
 * sandbox boundary is the upstream package's own — it is not a
 * security claim. `io`, `os`, `debug`, `package`, `dofile`,
 * `loadfile`, `load`, and `loadstring` are omitted upstream, and
 * scripts that need file access would need `std.sys.Fs` provided by a
 * concrete host layer, which these exports do not do. No networking,
 * no auth, no crypto, no TLS.
 */
object LuaLib {

    init {
        BloodCore.loadNative("lua")
    }

    /**
     * Evaluates [script] (UTF-8 Lua 5.1 source) in a fresh sandboxed VM
     * and returns the first returned value as an integer, or `-1` when
     * the script fails, returns a non-number, or returns a fractional
     * number.
     */
    @JvmStatic
    fun evalNumber(script: String): Long =
        evalNumber(script.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_lua_LuaLib_evalNumber, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun evalNumber(script: ByteArray): Long

    /**
     * Evaluates [script] (UTF-8 Lua 5.1 source) in a fresh sandboxed VM
     * and returns the first returned value as a string, or `null` when
     * the script fails, returns a non-string, or returns bytes that are
     * not valid UTF-8.
     */
    @JvmStatic
    fun evalString(script: String): String? =
        evalString(script.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_lua_LuaLib_evalString, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun evalString(script: ByteArray): String?

    /**
     * Compiles and runs [script] (UTF-8 Lua 5.1 source) in a fresh
     * sandboxed VM for its side effects and returns `1` on success or
     * `-1` on any failure. `print` output is discarded: there is no
     * host `print` sink on the JNI side.
     */
    @JvmStatic
    fun runScript(script: String): Long =
        runScript(script.toByteArray(Charsets.UTF_8))

    // The export is Java_ph_quisto_bloodlib_lua_LuaLib_runScript, so
    // the external method must carry that exact name.
    @JvmStatic
    external fun runScript(script: ByteArray): Long
}

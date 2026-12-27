package ph.quisto.bloodlib.msgpack.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.msgpack.MsgpackLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val encoded = MsgpackLib.encode(MsgpackLib.Record(42u, "Ada"))
        val encodedHex = encoded?.joinToString("") { "%02x".format(it) }
        val decoded = if (encoded != null) MsgpackLib.decodeId(encoded) else -1L
        val bad = MsgpackLib.decodeId(byteArrayOf(0xc1.toByte()))
        val field = if (encoded != null) MsgpackLib.readU64Field(encoded, "id") else -1L
        val missing = if (encoded != null) MsgpackLib.readU64Field(encoded, "nope") else -1L
        val ts = MsgpackLib.encodeTimestamp(0L, 0L)
        val tsHex = ts?.joinToString("") { "%02x".format(it) }
        val tsBad = MsgpackLib.encodeTimestamp(0L, 1_000_000_000L)
        val result = """
            encoded hex: $encodedHex
            decoded id: $decoded
            bad input: $bad
            field id: $field
            missing field: $missing
            timestamp hex: $tsHex
            bad timestamp: $tsBad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-msgpack", result)
    }
}

package ph.quisto.bloodlib.protobuf.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.protobuf.ProtoLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val wire = ProtoLib.encode(ProtoLib.Record(42u, "Ada"))
        val decoded = ProtoLib.decode(wire)
        val bad = ProtoLib.decode("not protobuf".toByteArray(Charsets.UTF_8))
        val result ="""
            wire bytes: ${wire.size}
            decoded: $decoded
            bad input: $bad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-protobuf", result)
    }
}

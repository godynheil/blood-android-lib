package ph.quisto.bloodlib.cbor.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.cbor.CborLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val encoded = CborLib.encode(CborLib.Record(42u, "Ada"))
        val decoded = CborLib.decode(encoded)
        val decodedId = CborLib.decodeId(encoded)
        val decodedName = CborLib.decodeName(encoded)
        val bad = CborLib.decodeId(byteArrayOf(0x6e, 0x6f, 0x74, 0x20, 0x63, 0x62, 0x6f, 0x72))
        val field = CborLib.readU64FieldBytes(encoded, "id")
        val missing = CborLib.readU64FieldBytes(encoded, "nope")
        val hex = encoded.joinToString(" ") { "%02x".format(it) }
        val result = """
            encoded hex: $hex
            decoded: $decoded
            decoded id: $decodedId
            decoded name: $decodedName
            bad input: $bad
            field id: $field
            missing field: $missing
        """.trimIndent()
        BloodTestLayout.show(this, "blood-cbor", result)
    }
}

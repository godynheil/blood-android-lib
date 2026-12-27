package ph.quisto.bloodlib.json.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.json.JsonLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val encoded = JsonLib.encode(JsonLib.Record(42u, "Ada"))
        val decoded = JsonLib.decodeId(encoded.toByteArray(Charsets.UTF_8))
        val pretty = JsonLib.prettyPrintText("{\"id\":42,\"name\":\"Ada\"}")
        val bad = JsonLib.prettyPrintText("{not json")
        val field = JsonLib.readU64FieldText("{\"id\":42}", "id")
        val missing = JsonLib.readU64FieldText("{\"id\":42}", "nope")
        val result ="""
            encoded: $encoded
            decoded id: $decoded
            pretty: $pretty
            bad input: $bad
            field id: $field
            missing field: $missing
        """.trimIndent()
        BloodTestLayout.show(this, "blood-json", result)
    }
}

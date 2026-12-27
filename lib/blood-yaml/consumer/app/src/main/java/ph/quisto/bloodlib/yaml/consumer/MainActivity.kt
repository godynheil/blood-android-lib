package ph.quisto.bloodlib.yaml.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.yaml.YamlLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val encoded = YamlLib.encode(YamlLib.Record(42u, "Ada"))
        val decoded = YamlLib.decodeId(encoded.toByteArray(Charsets.UTF_8))
        val formatted = YamlLib.formatDocumentText("id: 42\nname: Ada\n")
        val bad = YamlLib.formatDocumentText("id: [unclosed\n")
        val field = YamlLib.readI64FieldText("id: 42\nname: Ada\n", "id")
        val missing = YamlLib.readI64FieldText("id: 42\n", "nope")
        val result ="""
            encoded: $encoded
            decoded id: $decoded
            formatted: $formatted
            bad input: $bad
            field id: $field
            missing field: $missing
        """.trimIndent()
        BloodTestLayout.show(this, "blood-yaml", result)
    }
}
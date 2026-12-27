package ph.quisto.bloodlib.toml.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.toml.TomlLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val encoded = TomlLib.encode(TomlLib.Record(42u, "Ada"))
        val decodedId = TomlLib.decodeIdText(encoded)
        val decodedName = TomlLib.decodeNameText(encoded)
        val formatted = TomlLib.formatTomlText("id=42\nname=\"Ada\"\n")
        val bad = TomlLib.formatTomlText("id = \n")
        val missing = TomlLib.decodeIdText("name = \"Ada\"\n")
        val result = """
            encoded: $encoded
            decoded id: $decodedId
            decoded name: $decodedName
            formatted: $formatted
            bad input: $bad
            missing id: $missing
        """.trimIndent()
        BloodTestLayout.show(this, "blood-toml", result)
    }
}

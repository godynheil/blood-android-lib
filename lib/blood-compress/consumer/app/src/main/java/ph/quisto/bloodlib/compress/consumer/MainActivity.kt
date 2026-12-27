package ph.quisto.bloodlib.compress.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.compress.CompressLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val input = "hello hello hello hello"
        val compressed = CompressLib.deflateLengthText(input)
        // Inflate needs the compressed bytes, which the length-only API
        // cannot hand back; use the raw byte API through the same facade.
        val raw = CompressLib.inflateLength(
            CompressLib.deflateBytes(input.toByteArray(Charsets.UTF_8)),
        )
        val bad = CompressLib.inflateLength("not deflate".toByteArray(Charsets.UTF_8))
        val result ="""
            input: ${input.length}
            compressed: $compressed
            roundTrip: $raw
            bad input: $bad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-compress", result)
    }
}

package ph.quisto.bloodlib.svg.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.svg.SvgLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val doc = "<svg width=\"100\" height=\"50\"><rect width=\"10\" height=\"10\"/></svg>"
        val described = SvgLib.describeText(doc)
        val elements = SvgLib.countElementsText(doc)
        val valid = SvgLib.isValid(doc)
        val bad = SvgLib.describeText("{not svg")
        val badValid = SvgLib.isValid("{not svg")
        val badElements = SvgLib.countElementsText("{not svg")
        val pixels = SvgLib.renderPixelsText("<svg width=\"8\" height=\"8\"><rect width=\"8\" height=\"8\" fill=\"#ff0000\"/></svg>")
        val pixelSummary = if (pixels == null) {
            "null"
        } else {
            val off = (128 * 256 + 128) * 4
            "len=${pixels.size} center=${pixels[off].toInt() and 0xFF},${pixels[off + 1].toInt() and 0xFF},${pixels[off + 2].toInt() and 0xFF},${pixels[off + 3].toInt() and 0xFF}"
        }
        val result = """
            describe: $described
            elements: $elements
            valid: $valid
            bad input: $bad
            bad valid: $badValid
            bad elements: $badElements
            render: $pixelSummary
        """.trimIndent()
        BloodTestLayout.show(this, "blood-svg", result)
    }
}

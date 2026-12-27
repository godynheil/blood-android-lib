package ph.quisto.bloodlib.decimal.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.decimal.DecimalLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val sum = DecimalLib.addText("0.1", "0.2")
        val line = DecimalLib.multiplyCentsText("19.99", "3.500")
        val rounded = DecimalLib.roundToText("2.345", 2)
        val eq = DecimalLib.compareText("1.20", "1.2")
        val lt = DecimalLib.compareText("1.19", "1.2")
        val bad = DecimalLib.addText("oops", "1")
        val badCompare = DecimalLib.compareText("oops", "1.2")
        val result = """
            add 0.1 + 0.2: $sum
            multiply 19.99 x 3.500: $line
            round 2.345 to 2 places: $rounded
            compare 1.20 vs 1.2: $eq
            compare 1.19 vs 1.2: $lt
            bad input: $bad
            bad compare: $badCompare
        """.trimIndent()
        BloodTestLayout.show(this, "blood-decimal", result)
    }
}

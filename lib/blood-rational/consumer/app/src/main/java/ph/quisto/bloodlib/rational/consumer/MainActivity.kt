package ph.quisto.bloodlib.rational.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.rational.RationalLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val reduced = RationalLib.reduce(2, 4)
        val sum = RationalLib.add(1, 3, 1, 6)
        val product = RationalLib.multiply(2, 3, 4, 5)
        val quotient = RationalLib.divide(2, 3, 4, 5)
        val cmpLess = RationalLib.compare(1, 2, 2, 3)
        val cmpEqual = RationalLib.compare(1, 2, 2, 4)
        val parsed = RationalLib.parseTextString("0.25")
        val bad = RationalLib.parseTextString("{not a fraction")
        val result ="""
            reduced 2/4: $reduced
            1/3 + 1/6: $sum
            2/3 * 4/5: $product
            2/3 / 4/5: $quotient
            compare 1/2 vs 2/3: $cmpLess
            compare 1/2 vs 2/4: $cmpEqual
            parse 0.25: $parsed
            bad input: $bad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-rational", result)
    }
}

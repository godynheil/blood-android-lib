package ph.quisto.bloodlib.bitmap.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.bitmap.BitmapLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val a = "1,2,3,3"
        val b = "2,3,4"
        val popcount = BitmapLib.popcount(a)
        val bad = BitmapLib.popcount("1,,2")
        val contains = BitmapLib.contains(a, 2L)
        val absent = BitmapLib.contains(a, 9L)
        val andResult = BitmapLib.combine(a, b, "and")
        val orResult = BitmapLib.combine(a, b, "or")
        val xorResult = BitmapLib.combine(a, b, "xor")
        val diffResult = BitmapLib.combine(a, b, "diff")
        val result = """
            popcount: $popcount
            bad input: $bad
            contains 2: $contains
            contains 9: $absent
            and: $andResult
            or: $orResult
            xor: $xorResult
            diff: $diffResult
        """.trimIndent()
        BloodTestLayout.show(this, "blood-bitmap", result)
    }
}

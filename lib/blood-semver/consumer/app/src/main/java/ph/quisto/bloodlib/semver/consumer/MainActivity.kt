package ph.quisto.bloodlib.semver.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.semver.SemverLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val valid = SemverLib.isValidText("1.2.3-alpha.1")
        val bad = SemverLib.isValidText("v1.2.3")
        val before = SemverLib.compareText("1.2.3", "1.2.4")
        val after = SemverLib.compareText("2.0.0", "1.9.9")
        val equal = SemverLib.compareText("1.2.3+build.a", "1.2.3+build.b")
        val caretOk = SemverLib.satisfiesText("1.3.0", "^1.2.0")
        val caretNo = SemverLib.satisfiesText("2.0.0", "^1.2.0")
        val rangeOk = SemverLib.satisfiesText("1.5.0", ">=1.2.3, <1.8.0")
        val rangeBad = SemverLib.satisfiesText("1.2.3", "not-a-req")
        val sum = SemverLib.addU128Text("18446744073709551616", "1")
        val overflow = SemverLib.addU128Text("340282366920938463463374607431768211455", "1")
        val result ="""
            isValid 1.2.3-alpha.1: $valid
            isValid v1.2.3: $bad
            compare 1.2.3 vs 1.2.4: $before
            compare 2.0.0 vs 1.9.9: $after
            compare build metadata: $equal
            satisfies 1.3.0 ^1.2.0: $caretOk
            satisfies 2.0.0 ^1.2.0: $caretNo
            satisfies 1.5.0 range: $rangeOk
            satisfies bad req: $rangeBad
            addU128 2^64 + 1: $sum
            addU128 MAX + 1: $overflow
        """.trimIndent()
        BloodTestLayout.show(this, "blood-semver", result)
    }
}

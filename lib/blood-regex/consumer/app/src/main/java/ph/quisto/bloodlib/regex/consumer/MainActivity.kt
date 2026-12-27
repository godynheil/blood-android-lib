package ph.quisto.bloodlib.regex.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.regex.RegexLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val isMatch = RegexLib.isMatch("a+b", "xxaabyy")
        val noMatch = RegexLib.isMatch("a+b", "acb")
        val offset = RegexLib.findOffsetText("[0-9]+", "abc123def")
        val count = RegexLib.countMatchesText("\\d+", "a1 b22 c333")
        val bad = RegexLib.isMatch("[", "abc")
        val badOffset = RegexLib.findOffsetText("[", "abc")
        val badCount = RegexLib.countMatchesText("[", "abc")
        val result = """
            isMatch a+b: $isMatch
            isMatch acb: $noMatch
            findOffset: $offset
            countMatches: $count
            bad pattern isMatch: $bad
            bad pattern offset: $badOffset
            bad pattern count: $badCount
        """.trimIndent()
        BloodTestLayout.show(this, "blood-regex", result)
    }
}

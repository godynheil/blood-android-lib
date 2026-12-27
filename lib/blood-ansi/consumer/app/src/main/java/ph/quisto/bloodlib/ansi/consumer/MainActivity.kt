package ph.quisto.bloodlib.ansi.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.ansi.AnsiLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val styled = "\u001b[1;31mred\u001b[0m plain \u001b[1;32mgreen\u001b[0m"
        val stripped = AnsiLib.stripAnsiCodesText(styled)
        val count = AnsiLib.countSequencesText(styled)
        val firstEnd = AnsiLib.firstSequenceEndText(styled)
        val plain = AnsiLib.stripAnsiCodesText("plain text")
        val plainCount = AnsiLib.countSequencesText("plain text")
        val plainEnd = AnsiLib.firstSequenceEndText("plain text")
        val result = """
            stripped: $stripped
            count: $count
            first sequence end: $firstEnd
            plain: $plain
            plain count: $plainCount
            plain first sequence end: $plainEnd
        """.trimIndent()
        BloodTestLayout.show(this, "blood-ansi", result)
    }
}

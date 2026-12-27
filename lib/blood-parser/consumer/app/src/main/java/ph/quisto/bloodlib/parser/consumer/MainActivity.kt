package ph.quisto.bloodlib.parser.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.parser.ParserLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // ParserLib loads the library from the AAR it ships in.
        val valid = byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 4, 0, 0, 0)
        val short = byteArrayOf(0xad.toByte(), 0xb1.toByte())
        val badMagic = byteArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0)
        val oversized = byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 8, 0, 0, 0)

        val result ="""
            valid: ${ParserLib.parseHeader(valid, 1024)}
            short: ${ParserLib.parseHeader(short, 1024)}
            badMagic: ${ParserLib.parseHeader(badMagic, 1024)}
            oversized: ${ParserLib.parseHeader(oversized, 4)}
        """.trimIndent()
        BloodTestLayout.show(this, "blood-parser", result)
    }
}

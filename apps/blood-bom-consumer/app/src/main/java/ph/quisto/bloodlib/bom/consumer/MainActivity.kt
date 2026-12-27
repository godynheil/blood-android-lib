package ph.quisto.bloodlib.bom.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.checksum.SharedCore
import ph.quisto.bloodlib.hello.BloodLib
import ph.quisto.bloodlib.parser.ParserLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)

        // Three separate AARs, versionless through the BOM
        // (ph.quisto.bloodlib:bom:0.1.0). Each facade loads its own .so
        // in its init block. No external fun, no System.loadLibrary, no
        // .so in this module, and no blood-all AAR.
        val sum = BloodLib.add(20L, 22L)
        val valid = byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 4, 0, 0, 0)
        val short = byteArrayOf(0xad.toByte(), 0xb1.toByte())
        val badMagic = byteArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0)
        val checksum = SharedCore.checksum("foobar".toByteArray())

        val result = """
            blood-hello:  bloodAdd(20, 22) = $sum
            blood-parser: valid = ${ParserLib.parseHeader(valid, 1024)}
            blood-parser: short = ${ParserLib.parseHeader(short, 1024)}
            blood-parser: badMagic = ${ParserLib.parseHeader(badMagic, 1024)}
            blood-checksum: checksum("foobar") = $checksum
        """.trimIndent()
        BloodTestLayout.show(this, "blood-bom", result)
    }
}

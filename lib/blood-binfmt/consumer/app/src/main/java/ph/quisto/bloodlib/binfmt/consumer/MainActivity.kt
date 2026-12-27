package ph.quisto.bloodlib.binfmt.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.binfmt.BinfmtLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // Synthetic fixtures: an ELF64-LE header (ET_DYN, EM_AARCH64,
        // entry 0x1000), an ar magic, and a hand-assembled DWARF
        // .debug_line unit whose first row is src/a.blood:10 at 0x1000.
        val elf = ByteArray(64)
        elf[0] = 0x7F
        elf[1] = 'E'.code.toByte()
        elf[2] = 'L'.code.toByte()
        elf[3] = 'F'.code.toByte()
        elf[4] = 2
        elf[5] = 1
        elf[6] = 1
        elf[16] = 3
        elf[18] = 183.toByte()
        elf[24] = 0x00
        elf[25] = 0x10
        elf[52] = 64
        elf[54] = 56
        elf[58] = 64
        val ar = byteArrayOf(0x21, 0x3C, 'a'.code.toByte(), 'r'.code.toByte(), 'c'.code.toByte(), 'h'.code.toByte(), 0x3E, 0x0A)
        // 78-byte DWARF v4 .debug_line unit, byte-for-byte the fixture the
        // Blood VM tests build: unit_length 74, header_length 48,
        // include_dir "src", files a.blood (dir 1) and b.blood (dir 0),
        // set_address 0x1000, advance_line 9, copy, special 34,
        // advance_pc 2, end_sequence. First hit: src/a.blood:10:0.
        val debugLine = byteArrayOf(
            'J'.code.toByte(), 0x00, 0x00, 0x00, 0x04, 0x00, '0'.code.toByte(), 0x00,
            0x00, 0x00, 0x04, 0x01, 0x01, 0xFB.toByte(), 0x0E, 0x0D,
            0x00, 0x01, 0x01, 0x01, 0x01, 0x00, 0x00, 0x00,
            0x01, 0x00, 0x00, 0x01, 's'.code.toByte(), 'r'.code.toByte(), 'c'.code.toByte(), 0x00,
            0x00, 'a'.code.toByte(), '.'.code.toByte(), 'b'.code.toByte(), 'l'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'd'.code.toByte(),
            0x00, 0x01, 0x00, 0x00, 0x00, 'b'.code.toByte(), '.'.code.toByte(), 'b'.code.toByte(),
            'l'.code.toByte(), 'o'.code.toByte(), 'o'.code.toByte(), 'd'.code.toByte(), 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x09, 0x02, 0x00, 0x10, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x03, 0x09, 0x01,
            '"'.code.toByte(), 0x02, 0x02, 0x00, 0x01, 0x01
        )
        val format = BinfmtLib.identifyFormat(elf)
        val entry = BinfmtLib.elfEntryPoint(elf)
        val badEntry = BinfmtLib.elfEntryPoint(byteArrayOf(0, 1, 2))
        val arFormat = BinfmtLib.identifyFormat(ar)
        val members = BinfmtLib.countArchiveMembers(ar)
        val lookup = BinfmtLib.lookupDebugLine(debugLine, 0x1000L)
        val miss = BinfmtLib.lookupDebugLine(debugLine, 0x1010L)
        val result = """
            format: $format
            entry: $entry
            bad entry: $badEntry
            ar format: $arFormat
            ar members: $members
            debug line: $lookup
            debug miss: $miss
        """.trimIndent()
        BloodTestLayout.show(this, "blood-binfmt", result)
    }
}

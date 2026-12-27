package ph.quisto.bloodlib.archive.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.archive.ArchiveLib
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // The archives below are built in memory as stored (method 0)
        // ZIPs and plain 512-byte-block TARs, so the proof needs no
        // extra fixture files. The native side only ever reads them.
        val zipBytes = storedZip(
            "hello.txt" to "hello".toByteArray(Charsets.UTF_8),
            "notes/today" to "today".toByteArray(Charsets.UTF_8),
        )
        val zipEntries = ArchiveLib.zipList(zipBytes)
        val zipHello = ArchiveLib.zipEntryBytesText(zipBytes, "hello.txt")?.let { String(it, Charsets.UTF_8) }
        val zipMissing = ArchiveLib.zipEntryBytesText(zipBytes, "missing.txt")
        val zipBad = ArchiveLib.zipList("not a zip".toByteArray(Charsets.UTF_8))

        val tarBytes = tarArchive(
            "notes/today" to "hello".toByteArray(Charsets.UTF_8),
        )
        val tarEntries = ArchiveLib.tarList(tarBytes)
        val tarToday = ArchiveLib.tarEntryBytesText(tarBytes, "notes/today")?.let { String(it, Charsets.UTF_8) }
        val tarBad = ArchiveLib.tarList("not a tar".toByteArray(Charsets.UTF_8))

        val result = """
            zip entries: $zipEntries
            zip hello.txt: $zipHello
            zip missing: $zipMissing
            zip bad input: $zipBad
            tar entries: $tarEntries
            tar notes/today: $tarToday
            tar bad input: $tarBad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-archive", result)
    }

    // Stored-only ZIP: local header + data, central directory, EOCD.
    private fun storedZip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        val centrals = mutableListOf<ByteArray>()
        for ((name, data) in entries) {
            val offset = out.size()
            val crc = CRC32().apply { update(data) }.value
            fun u16(v: Int) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()
            fun u32(v: Long) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v.toInt()).array()
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            out.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
            out.write(u16(20)); out.write(u16(0x0800)); out.write(u16(0))
            out.write(u16(0)); out.write(u16(0x21)); out.write(u32(crc))
            out.write(u32(data.size.toLong())); out.write(u32(data.size.toLong()))
            out.write(u16(nameBytes.size)); out.write(u16(0))
            out.write(nameBytes); out.write(data)
            val central = ByteArrayOutputStream().apply {
                write(byteArrayOf(0x50, 0x4B, 0x01, 0x02))
                write(u16(20)); write(u16(20)); write(u16(0x0800)); write(u16(0))
                write(u16(0)); write(u16(0x21)); write(u32(crc))
                write(u32(data.size.toLong())); write(u32(data.size.toLong()))
                write(u16(nameBytes.size)); write(u16(0)); write(u16(0))
                write(u16(0)); write(u16(0)); write(u32(0)); write(u32(offset.toLong()))
                write(nameBytes)
            }.toByteArray()
            centrals += central
        }
        val cdStart = out.size()
        for (c in centrals) out.write(c)
        val cdSize = out.size() - cdStart
        fun u16(v: Int) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()
        fun u32(v: Long) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v.toInt()).array()
        out.write(byteArrayOf(0x50, 0x4B, 0x05, 0x06))
        out.write(u16(0)); out.write(u16(0)); out.write(u16(centrals.size))
        out.write(u16(centrals.size)); out.write(u32(cdSize.toLong())); out.write(u32(cdStart.toLong()))
        out.write(u16(0))
        return out.toByteArray()
    }

    // One regular-file USTAR entry per pair, plus the two zero blocks.
    private fun tarArchive(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        for ((name, data) in entries) {
            val block = ByteArray(512)
            val nameBytes = name.toByteArray(Charsets.UTF_8)
            nameBytes.copyInto(block, 0, 0, minOf(nameBytes.size, 100))
            fun octal(field: Int, value: Long, width: Int) {
                val digits = value.toString(8).padStart(width - 1, '0')
                for (i in 0 until width - 1) block[field + i] = '0'.code.toByte()
                val s = digits.toByteArray(Charsets.US_ASCII)
                s.copyInto(block, field, 0, minOf(s.size, width - 1))
                block[field + width - 1] = 0
            }
            octal(100, 420, 8)   // mode 0644
            octal(108, 0, 8)     // uid
            octal(116, 0, 8)     // gid
            octal(124, data.size.toLong(), 12) // size
            octal(136, 0, 12)    // mtime
            for (i in 148..155) block[i] = ' '.code.toByte()
            block[156] = '0'.code.toByte() // typeflag regular
            val magic = "ustar  ".toByteArray(Charsets.US_ASCII)
            magic.copyInto(block, 257, 0, minOf(magic.size, 8))
            var sum = 0
            for (b in block) sum += b.toInt() and 0xFF
            val chk = sum.toString(8).padStart(6, '0')
            val chkBytes = chk.toByteArray(Charsets.US_ASCII)
            chkBytes.copyInto(block, 148, 0, minOf(chkBytes.size, 6))
            block[154] = 0; block[155] = ' '.code.toByte()
            out.write(block)
            out.write(data)
            val pad = (512 - (data.size % 512)) % 512
            out.write(ByteArray(pad))
        }
        out.write(ByteArray(1024))
        return out.toByteArray()
    }
}

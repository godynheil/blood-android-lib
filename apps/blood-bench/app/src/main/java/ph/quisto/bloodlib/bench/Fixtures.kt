package ph.quisto.bloodlib.bench

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/** Fixtures copied from the lib consumers and Blood tests, so every gate
 *  checks against the same inputs the device-verification runs used. */

fun elfFixture(): ByteArray {
    // ELF64-LE header, ET_DYN, EM_AARCH64, entry 0x1000 (consumer fixture).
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
    return elf
}

fun ppmFixture(): ByteArray =
    "P6\n1 1\n255\n".toByteArray(Charsets.US_ASCII) + byteArrayOf(255.toByte(), 0, 0)

fun pcmFixture(): ByteArray = byteArrayOf(
    0, 0, 1, 0, -1, 0, 100, 0, (-100).toByte(), 0, -1, 127, 0, (-128).toByte(), 210.toByte(), 4
)

fun samplePdf(): ByteArray {
    // Same generated PDF as the blood-pdf consumer: one page, xref table.
    val out = StringBuilder()
    out.append("%PDF-1.4\n")
    val offsets = mutableListOf(0)
    val objects = listOf(
        "<< /Type /Catalog /Pages 2 0 R >>",
        "<< /Type /Pages /Count 1 /MediaBox [0 0 612 792] /Kids [3 0 R] >>",
        "<< /Type /Page /Parent 2 0 R /Contents 4 0 R >>",
        "<< /Length 46 >>\nstream\nBT /F1 12 Tf (Hello) Tj 0 -14 Td (World) Tj ET\nendstream",
    )
    objects.forEachIndexed { i, body ->
        offsets.add(out.length)
        out.append(i + 1).append(" 0 obj\n").append(body).append("\nendobj\n")
    }
    val xrefOff = out.length
    val size = offsets.size
    out.append("xref\n0 $size\n0000000000 65535 f \n")
    for (i in 1 until size) {
        out.append(offsets[i].toString().padStart(10, '0')).append(" 00000 n \n")
    }
    out.append("trailer\n<< /Size $size /Root 1 0 R >>\nstartxref\n$xrefOff\n%%EOF\n")
    return out.toString().toByteArray(Charsets.US_ASCII)
}

/** Stored-only (method 0) ZIP, same builder as the blood-archive consumer. */
fun storedZip(vararg entries: Pair<String, ByteArray>): ByteArray {
    val out = ByteArrayOutputStream()
    val centrals = mutableListOf<ByteArray>()
    fun u16(v: Int) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()
    fun u32(v: Long) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v.toInt()).array()
    for ((name, data) in entries) {
        val offset = out.size()
        val crc = CRC32().apply { update(data) }.value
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
    out.write(byteArrayOf(0x50, 0x4B, 0x05, 0x06))
    out.write(u16(0)); out.write(u16(0)); out.write(u16(centrals.size))
    out.write(u16(centrals.size)); out.write(u32(cdSize.toLong())); out.write(u32(cdStart.toLong()))
    out.write(u16(0))
    return out.toByteArray()
}

fun checksumData(size: Int): ByteArray = ByteArray(size) { (it % 251).toByte() }

fun kotlinFnv(data: ByteArray): ULong {
    var h = 14695981039346656037uL
    for (b in data) {
        h = (h xor b.toUByte().toULong()) * 1099511628211uL
    }
    return h
}

fun kotlinParseHeader(packet: ByteArray, maxPayload: Int): Long {
    fun u16(o: Int) = (packet[o].toInt() and 0xFF) or ((packet[o + 1].toInt() and 0xFF) shl 8)
    fun u32(o: Int) = (packet[o].toInt() and 0xFF) or
        ((packet[o + 1].toInt() and 0xFF) shl 8) or
        ((packet[o + 2].toInt() and 0xFF) shl 16) or
        ((packet[o + 3].toInt() and 0xFF) shl 24)
    if (packet.size < 12) return -1L
    if (u32(0) != 45485) return -2L
    if (u16(4) != 1) return -3L
    if (maxPayload < 0 || u32(8).toLong() and 0xFFFFFFFFL > maxPayload.toLong()) return -4L
    return 0L
}

fun kotlinCsvRows(input: String): Long {
    var rows = 0L
    var inQuotes = false
    var i = 0
    while (i < input.length) {
        val c = input[i]
        if (c == '"') {
            if (inQuotes && i + 1 < input.length && input[i + 1] == '"') {
                i += 2
                continue
            }
            inQuotes = !inQuotes
        } else if (c == '\n' && !inQuotes) {
            rows++
        }
        i++
    }
    return rows
}

fun kotlinDijkstra(edges: String, start: Long, goal: Long): Long {
    val adj = mutableMapOf<Long, MutableList<Pair<Long, Long>>>()
    for (line in edges.lines()) {
        if (line.isBlank()) continue
        val parts = line.split(",")
        val from = parts[0].trim().toLong()
        val to = parts[1].trim().toLong()
        val w = if (parts.size > 2) parts[2].trim().toLong() else 1L
        adj.getOrPut(from) { mutableListOf() }.add(to to w)
    }
    val dist = mutableMapOf<Long, Long>()
    val visited = mutableSetOf<Long>()
    dist[start] = 0L
    while (true) {
        val current = dist.entries
            .filter { it.key !in visited }
            .minByOrNull { it.value } ?: break
        if (current.key == goal) return current.value
        visited.add(current.key)
        for ((next, w) in adj[current.key].orEmpty()) {
            if (next in visited) continue
            val nd = current.value + w
            if (nd < (dist[next] ?: Long.MAX_VALUE)) dist[next] = nd
        }
    }
    return -1L
}

fun kotlinLruSizeAfter(capacity: Long, script: String): Long {
    val cap = capacity.toInt()
    val cache = object : LinkedHashMap<Long, Long>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Long>?): Boolean =
            size > cap
    }
    for (line in script.lines()) {
        if (line.isBlank()) continue
        val parts = line.split(" ")
        when (parts[0]) {
            "PUT" -> cache[parts[1].toLong()] = parts[2].toLong()
            "GET" -> cache[parts[1].toLong()]
        }
    }
    return cache.size.toLong()
}

fun kotlinRationalAdd(aNum: Long, aDen: Long, bNum: Long, bDen: Long): String {
    var num = aNum * bDen + bNum * aDen
    var den = aDen * bDen
    if (den < 0) { den = -den; num = -num }
    val g = gcd(kotlin.math.abs(num), den)
    num /= g; den /= g
    return if (den == 1L) num.toString() else "$num/$den"
}

fun gcd(a: Long, b: Long): Long {
    var x = a; var y = b
    while (y != 0L) { val t = x % y; x = y; y = t }
    return if (x == 0L) 1L else x
}

fun kotlinCborRecord(id: Long, name: String): ByteArray {
    fun encInt(v: Long): ByteArray = when {
        v in 0..23 -> byteArrayOf(v.toByte())
        v in 24..255 -> byteArrayOf(0x18, v.toByte())
        v in 256..65535 -> byteArrayOf(0x19, (v shr 8).toByte(), v.toByte())
        else -> byteArrayOf(0x1A, (v shr 24).toByte(), (v shr 16).toByte(), (v shr 8).toByte(), v.toByte())
    }
    fun encText(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        val head = when {
            b.size < 24 -> byteArrayOf((0x60 + b.size).toByte())
            b.size < 256 -> byteArrayOf(0x78, b.size.toByte())
            else -> byteArrayOf(0x79, (b.size shr 8).toByte(), b.size.toByte())
        }
        return head + b
    }
    return byteArrayOf(0xA2.toByte()) + encText("id") + encInt(id) + encText("name") + encText(name)
}

fun kotlinMsgpackRecord(id: Long, name: String): ByteArray {
    fun encInt(v: Long): ByteArray = when {
        v in 0..127 -> byteArrayOf(v.toByte())
        v in 128..255 -> byteArrayOf(0xCC.toByte(), v.toByte())
        v in 256..65535 -> byteArrayOf(0xCD.toByte(), (v shr 8).toByte(), v.toByte())
        else -> byteArrayOf(0xCE.toByte(), (v shr 24).toByte(), (v shr 16).toByte(), (v shr 8).toByte(), v.toByte())
    }
    fun encStr(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        val head = when {
            b.size < 32 -> byteArrayOf((0xA0 + b.size).toByte())
            b.size < 256 -> byteArrayOf(0xD9.toByte(), b.size.toByte())
            else -> byteArrayOf(0xDA.toByte(), (b.size shr 8).toByte(), b.size.toByte())
        }
        return head + b
    }
    return byteArrayOf(0x82.toByte()) + encStr("id") + encInt(id) + encStr("name") + encStr(name)
}

fun kotlinProtobufRecord(id: Long, name: String): ByteArray {
    fun varint(v: Long): ByteArray {
        var n = v
        val out = mutableListOf<Byte>()
        do {
            var b = (n and 0x7FL).toByte()
            n = n ushr 7
            if (n != 0L) b = (b.toInt() or 0x80).toByte()
            out.add(b)
        } while (n != 0L)
        return out.toByteArray()
    }
    val nameBytes = name.toByteArray(Charsets.UTF_8)
    return byteArrayOf(0x08) + varint(id) +
        byteArrayOf(0x12, nameBytes.size.toByte()) + nameBytes
}

fun kotlinTomlDecodeId(text: String): Long =
    Regex("(?m)^id\\s*=\\s*(-?\\d+)").find(text)?.groupValues?.get(1)?.toLongOrNull() ?: -1L

fun kotlinYamlReadI64(text: String, field: String): Long {
    for (line in text.lines()) {
        val m = Regex("^${Regex.escape(field)}:\\s*(-?\\d+)\\s*$").matchEntire(line.trim())
        if (m != null) return m.groupValues[1].toLong()
    }
    return -1L
}

fun kotlinSemverCompare(a: String, b: String): Long {
    val pa = a.substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
    val pb = b.substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val x = pa.getOrElse(i) { 0 }; val y = pb.getOrElse(i) { 0 }
        if (x != y) return if (x < y) -1L else 1L
    }
    return 0L
}

fun kotlinQuintOutMilli(u: Float): Long {
    val v = 1f - Math.pow(1.0 - u.toDouble(), 5.0).toFloat()
    return (v * 1000f).toLong()
}

fun kotlinElfEntryPoint(input: ByteArray): Long {
    var v = 0L
    for (i in 0 until 8) v = v or ((input[24 + i].toLong() and 0xFF) shl (8 * i))
    return v
}

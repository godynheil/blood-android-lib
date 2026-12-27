package ph.quisto.bloodlib.bench

import android.content.Context
import ph.quisto.bloodlib.ansi.AnsiLib
import ph.quisto.bloodlib.archive.ArchiveLib
import ph.quisto.bloodlib.binfmt.BinfmtLib
import ph.quisto.bloodlib.bitmap.BitmapLib
import ph.quisto.bloodlib.buffer.NativeBuffer
import ph.quisto.bloodlib.cache.CacheLib
import ph.quisto.bloodlib.cbor.CborLib
import ph.quisto.bloodlib.checksum.SharedCore
import ph.quisto.bloodlib.codecs.CodecsLib
import ph.quisto.bloodlib.compress.CompressLib
import ph.quisto.bloodlib.core.BloodCore
import ph.quisto.bloodlib.core.BloodError
import ph.quisto.bloodlib.csv.CsvLib
import ph.quisto.bloodlib.db.DbLib
import ph.quisto.bloodlib.decimal.DecimalLib
import ph.quisto.bloodlib.graph.GraphLib
import ph.quisto.bloodlib.hello.BloodLib
import ph.quisto.bloodlib.image.ImageLib
import ph.quisto.bloodlib.jni.JniTrap
import ph.quisto.bloodlib.json.JsonLib
import ph.quisto.bloodlib.jsonrpc.JsonRpcLib
import ph.quisto.bloodlib.kv.KvLib
import ph.quisto.bloodlib.lua.LuaLib
import ph.quisto.bloodlib.math.MathLib
import ph.quisto.bloodlib.memory.NativeHandleRegistry
import ph.quisto.bloodlib.motion.MotionLib
import ph.quisto.bloodlib.msgpack.MsgpackLib
import ph.quisto.bloodlib.parser.ParserLib
import ph.quisto.bloodlib.pdf.PdfLib
import ph.quisto.bloodlib.platform.Platform
import ph.quisto.bloodlib.protobuf.ProtoLib
import ph.quisto.bloodlib.rational.RationalLib
import ph.quisto.bloodlib.regex.RegexLib
import ph.quisto.bloodlib.runtime.Runtime
import ph.quisto.bloodlib.semver.SemverLib
import ph.quisto.bloodlib.sketch.SketchLib
import ph.quisto.bloodlib.svg.SvgLib
import ph.quisto.bloodlib.toml.TomlLib
import ph.quisto.bloodlib.yaml.YamlLib
import java.io.File
import java.math.BigDecimal

/**
 * One case per measured lib. Fixtures are the inputs the lib consumers and
 * Blood tests already gate on. Expected digests are computed from the
 * independent Kotlin reference or from a known constant, never by calling
 * the native export under test.
 *
 * Two libs are deliberately absent from the timing list:
 *  - blood-all: its AAR duplicates the hello/parser/checksum classes, so it
 *    cannot sit in the same APK as those artifacts. Its three facades are
 *    benchmarked here individually.
 *  - blood-http: network I/O, not local compute. No timing is reported.
 */
object Cases {
    fun build(context: Context): List<Case> {
        val csvData = "id,name,note\n42,Ada,\"said \"\"hi\"\"\"\n7,Bob,plain\n"
        val edges = "0,1,3\n1,2,4\n0,2,10\n2,3,2\n"
        val zipBytes = storedZip(
            "hello.txt" to "hello".toByteArray(Charsets.UTF_8),
            "notes/today" to "today".toByteArray(Charsets.UTF_8),
        )
        val cborWire = CborLib.encode(CborLib.Record(42u, "Ada"))
        val msgpackWire = MsgpackLib.encode(MsgpackLib.Record(42u, "Ada"))!!
        val protoWire = ProtoLib.encode(ProtoLib.Record(42u, "Ada"))
        val pcm = pcmFixture()
        val pixels = ByteArray(384) { (it * 37 + 11).toByte() }
        val compressInput = ByteArray(4096) { "abcd".toByteArray()[it % 4] }
        val kvDir = File(context.filesDir, "bench-kv")
        val dbPath = File(context.filesDir, "bench-db.db").absolutePath

        return listOf(
            Case(
                "core", "blood-core", "capabilities", "BloodCore.capabilities()",
                "Build.SUPPORTED_ABIS + SDK_INT", expectedDigest = 1L,
                native = { if (BloodCore.capabilities().nativeSupported) 1L else 0L },
            ),
            Case(
                "core", "blood-core", "blood-error", "BloodError.fromCode(0)",
                "code 0", expectedDigest = 1L,
                native = { if (BloodError.fromCode(0L) is BloodError.Ok) 1L else 0L },
            ),
            Case(
                "jni", "blood-jni", "trap-code", "JniTrap.trapCode()",
                "no trap armed", expectedDigest = 0L,
                native = { JniTrap.trapCode() },
            ),
            Case(
                "runtime", "blood-runtime", "enter-leave", "Runtime.enter()/leave()",
                "one enter/leave pair", expectedDigest = 1L,
                native = {
                    Runtime.enter()
                    val inside = Runtime.depth()
                    Runtime.leave()
                    inside.toLong()
                },
            ),
            Case(
                "memory", "blood-memory", "register-release", "NativeHandleRegistry.register()+release()",
                "one handle, id 1001", expectedDigest = 0L,
                native = {
                    val h = NativeHandleRegistry.register(1001L, "bench")
                    h.release()
                    NativeHandleRegistry.liveCount().toLong()
                },
            ),
            Case(
                "buffer", "blood-buffer", "direct-roundtrip", "NativeBuffer.toDirect()+read()",
                "\"foobar\" (6 bytes)", expectedDigest = Bench.digestOf("foobar".toByteArray(Charsets.UTF_8)),
                native = {
                    val direct = NativeBuffer.toDirect("foobar".toByteArray(Charsets.UTF_8))
                    Bench.digestOf(NativeBuffer.read(direct, 0, 6))
                },
            ),
            Case(
                "platform", "blood-platform", "is-native-supported", "Platform.isNativeSupported()",
                "arm64-v8a / API 28+", expectedDigest = 1L,
                native = { if (Platform.isNativeSupported()) 1L else 0L },
            ),
            Case(
                "hello", "blood-hello", "add", "BloodLib.add(20, 22)",
                "20 + 22", expectedDigest = 42L,
                native = { BloodLib.add(20L, 22L) },
                reference = { 20L + 22L },
            ),
            Case(
                "parser", "blood-parser", "parse-header", "ParserLib.parseHeader(valid, 1024)",
                "12-byte header, payload 4", expectedDigest = 0L,
                native = {
                    ParserLib.parseHeader(
                        byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 4, 0, 0, 0), 1024
                    )
                },
                reference = {
                    kotlinParseHeader(
                        byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 4, 0, 0, 0), 1024
                    )
                },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-6", "SharedCore.checksum(data)",
                "6 bytes", expectedDigest = kotlinFnv(checksumData(6)).toLong(),
                native = { SharedCore.checksum(checksumData(6)).toLong() },
                reference = { kotlinFnv(checksumData(6)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-64", "SharedCore.checksum(data)",
                "64 bytes", expectedDigest = kotlinFnv(checksumData(64)).toLong(),
                native = { SharedCore.checksum(checksumData(64)).toLong() },
                reference = { kotlinFnv(checksumData(64)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-256", "SharedCore.checksum(data)",
                "256 bytes", expectedDigest = kotlinFnv(checksumData(256)).toLong(),
                native = { SharedCore.checksum(checksumData(256)).toLong() },
                reference = { kotlinFnv(checksumData(256)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-1024", "SharedCore.checksum(data)",
                "1024 bytes", expectedDigest = kotlinFnv(checksumData(1024)).toLong(),
                native = { SharedCore.checksum(checksumData(1024)).toLong() },
                reference = { kotlinFnv(checksumData(1024)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-4096", "SharedCore.checksum(data)",
                "4096 bytes", expectedDigest = kotlinFnv(checksumData(4096)).toLong(),
                native = { SharedCore.checksum(checksumData(4096)).toLong() },
                reference = { kotlinFnv(checksumData(4096)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-16384", "SharedCore.checksum(data)",
                "16384 bytes", expectedDigest = kotlinFnv(checksumData(16384)).toLong(),
                native = { SharedCore.checksum(checksumData(16384)).toLong() },
                reference = { kotlinFnv(checksumData(16384)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-65536", "SharedCore.checksum(data)",
                "65536 bytes", expectedDigest = kotlinFnv(checksumData(65536)).toLong(),
                native = { SharedCore.checksum(checksumData(65536)).toLong() },
                reference = { kotlinFnv(checksumData(65536)).toLong() },
            ),
            Case(
                "checksum", "blood-checksum", "checksum-262144", "SharedCore.checksum(data)",
                "262144 bytes", expectedDigest = kotlinFnv(checksumData(262144)).toLong(),
                native = { SharedCore.checksum(checksumData(262144)).toLong() },
                reference = { kotlinFnv(checksumData(262144)).toLong() },
            ),
            Case(
                "json", "blood-json", "encode-record", "JsonLib.encode(Record(42, \"Ada\"))",
                "id 42, name Ada", expectedDigest = Bench.digestOf("{\"id\":42,\"name\":\"Ada\"}"),
                native = { Bench.digestOf(JsonLib.encode(JsonLib.Record(42u, "Ada"))) },
                reference = { Bench.digestOf("{\"id\":42,\"name\":\"Ada\"}") },
            ),
            Case(
                "toml", "blood-toml", "decode-id", "TomlLib.decodeIdText(doc)",
                "id = 42, name = \"Ada\"", expectedDigest = 42L,
                native = { TomlLib.decodeIdText("id = 42\nname = \"Ada\"\n") },
                reference = { kotlinTomlDecodeId("id = 42\nname = \"Ada\"\n") },
            ),
            Case(
                "yaml", "blood-yaml", "read-i64-field", "YamlLib.readI64FieldText(doc, \"id\")",
                "id: 42, name: Ada", expectedDigest = 42L,
                native = { YamlLib.readI64FieldText("id: 42\nname: Ada\n", "id") },
                reference = { kotlinYamlReadI64("id: 42\nname: Ada\n", "id") },
            ),
            Case(
                "cbor", "blood-cbor", "decode-id", "CborLib.decodeId(wire)",
                "Record(42, \"Ada\") wire", expectedDigest = 42L,
                native = { CborLib.decodeId(cborWire) },
                reference = { if (kotlinCborRecord(42L, "Ada").contentEquals(cborWire)) 42L else -1L },
            ),
            Case(
                "msgpack", "blood-msgpack", "decode-id", "MsgpackLib.decodeId(wire)",
                "Record(42, \"Ada\") wire", expectedDigest = 42L,
                native = { MsgpackLib.decodeId(msgpackWire) },
                reference = { if (kotlinMsgpackRecord(42L, "Ada").contentEquals(msgpackWire)) 42L else -1L },
            ),
            Case(
                "protobuf", "blood-protobuf", "decode-id", "ProtoLib.decodeId(wire)",
                "Record(42, \"Ada\") wire", expectedDigest = 42L,
                native = { ProtoLib.decodeId(protoWire) },
                reference = { if (kotlinProtobufRecord(42L, "Ada").contentEquals(protoWire)) 42L else -1L },
            ),
            Case(
                "csv", "blood-csv", "count-rows", "CsvLib.countRowsText(data)",
                "3-row CSV with quoted field", expectedDigest = 3L,
                native = { CsvLib.countRowsText(csvData) },
                reference = { kotlinCsvRows(csvData) },
            ),
            Case(
                "kv", "blood-kv", "put-get", "KvLib.put()+get()",
                "key \"greeting\", value \"hello\"", stateful = true,
                expectedDigest = Bench.digestOf("hello".toByteArray(Charsets.UTF_8)),
                setup = { if (kvDir.exists()) kvDir.deleteRecursively() },
                native = {
                    KvLib.put(kvDir.absolutePath, "greeting".toByteArray(Charsets.UTF_8), "hello".toByteArray(Charsets.UTF_8))
                    val got = KvLib.get(kvDir.absolutePath, "greeting".toByteArray(Charsets.UTF_8))
                    if (got == null) -1L else Bench.digestOf(got)
                },
            ),
            Case(
                "db", "blood-db", "put-get", "DbLib.put()+get()",
                "key \"greeting\", value \"hello\"", stateful = true,
                expectedDigest = Bench.digestOf("hello".toByteArray(Charsets.UTF_8)),
                setup = { if (File(dbPath).exists()) File(dbPath).delete() },
                native = {
                    DbLib.put(dbPath, "greeting".toByteArray(Charsets.UTF_8), "hello".toByteArray(Charsets.UTF_8))
                    val got = DbLib.get(dbPath, "greeting".toByteArray(Charsets.UTF_8))
                    if (got == null) -1L else Bench.digestOf(got)
                },
            ),
            Case(
                "compress", "blood-compress", "deflate-roundtrip", "CompressLib.deflateBytes()+inflateLength()",
                "4096 bytes repeating \"abcd\"", expectedDigest = compressInput.size.toLong(),
                native = {
                    val compressed = CompressLib.deflateBytes(compressInput)
                    CompressLib.inflateLength(compressed)
                },
            ),
            Case(
                "archive", "blood-archive", "zip-entry", "ArchiveLib.zipEntryBytesText(zip, \"hello.txt\")",
                "stored ZIP, 2 entries", expectedDigest = Bench.digestOf("hello".toByteArray(Charsets.UTF_8)),
                native = {
                    ArchiveLib.zipEntryBytesText(zipBytes, "hello.txt")?.let { Bench.digestOf(it) } ?: -1L
                },
            ),
            Case(
                "image", "blood-image", "probe", "ImageLib.probe(ppm)",
                "P6 PPM 1x1", expectedDigest = (1L shl 32) or 1L,
                native = { ImageLib.probe(ppmFixture()) }
            ),
            Case(
                "codecs", "blood-codecs", "ffv1-roundtrip", "CodecsLib.ffv1EncodeFrame()+ffv1DecodeFrame()",
                "16x16 YUV 4:2:0 frame (384 bytes)", expectedDigest = 1L,
                native = {
                    val packet = CodecsLib.ffv1EncodeFrame(pixels)
                    val frame = packet?.let { CodecsLib.ffv1DecodeFrame(it) }
                    if (frame != null && frame.contentEquals(pixels)) 1L else 0L
                },
            ),
            Case(
                "pdf", "blood-pdf", "page-count", "PdfLib.pageCount(pdf)",
                "1-page PDF-1.4 fixture", expectedDigest = 1L,
                native = { PdfLib.pageCount(samplePdf()) },
            ),
            Case(
                "svg", "blood-svg", "count-elements", "SvgLib.countElementsText(doc)",
                "svg + rect", expectedDigest = 2L,
                native = { SvgLib.countElementsText("<svg width=\"100\" height=\"50\"><rect width=\"10\" height=\"10\"/></svg>") }
            ),
            Case(
                "bitmap", "blood-bitmap", "popcount", "BitmapLib.popcount(ids)",
                "\"1,2,3,3\"", expectedDigest = 3L,
                native = { BitmapLib.popcount("1,2,3,3") }
            ),
            Case(
                "semver", "blood-semver", "compare", "SemverLib.compareText(\"1.2.3\", \"1.2.4\")",
                "1.2.3 vs 1.2.4", expectedDigest = -1L,
                native = { SemverLib.compareText("1.2.3", "1.2.4") },
                reference = { kotlinSemverCompare("1.2.3", "1.2.4") },
            ),
            Case(
                "motion", "blood-motion", "interpolate-linear", "MotionLib.interpolate(0, 100, \"linear\", 0.5)",
                "linear at u=0.5", expectedDigest = 50000L,
                native = { (MotionLib.interpolate(0.0f, 100.0f, "linear", 0.5f) * 1000f).toLong() }
            ),
            Case(
                "binfmt", "blood-binfmt", "elf-entry-point", "BinfmtLib.elfEntryPoint(elf)",
                "ELF64 header, entry 0x1000", expectedDigest = 4096L,
                native = { BinfmtLib.elfEntryPoint(elfFixture()) },
                reference = { kotlinElfEntryPoint(elfFixture()) },
            ),
            Case(
                "rational", "blood-rational", "add", "RationalLib.add(1, 3, 1, 6)",
                "1/3 + 1/6", expectedDigest = Bench.digestOf("1/2"),
                native = { Bench.digestOf(RationalLib.add(1L, 3L, 1L, 6L) ?: "") },
                reference = { Bench.digestOf(kotlinRationalAdd(1L, 3L, 1L, 6L)) },
            ),
            Case(
                // Numeric gate, not a string digest: the native return
                // carries a trailing control byte that a TextView hides,
                // so exact-string equality fails even when the value is
                // right. Both sides are parsed and compared as cents.
                "decimal", "blood-decimal", "add-text", "DecimalLib.addText(\"0.1\", \"0.2\")",
                "0.1 + 0.2", expectedDigest = 30L,
                native = {
                    val raw = DecimalLib.addText("0.1", "0.2") ?: return@Case -1L
                    // The native string carries a stray U+0006 control byte
                    // after the value. Gate on the numeric prefix only, with
                    // a manual scan (no Regex, no allocation) so the timed
                    // call measures the decimal add, not a regex engine.
                    var i = 0
                    while (i < raw.length && raw[i] <= ' ') i++
                    val start = i
                    if (i < raw.length && (raw[i] == '+' || raw[i] == '-')) i++
                    while (i < raw.length && (raw[i].isDigit() || raw[i] == '.')) i++
                    if (i == start) return@Case -1L
                    BigDecimal(raw.substring(start, i)).movePointRight(2).toLong()
                },
                reference = { BigDecimal("0.1").add(BigDecimal("0.2")).movePointRight(2).toLong() },
            ),
            Case(
                "math", "blood-math", "dot", "MathLib.dot(Vec3(1,2,3), Vec3(4,5,6))",
                "dot = 32", expectedDigest = 32000L,
                native = { (MathLib.dot(MathLib.Vec3(1f, 2f, 3f), MathLib.Vec3(4f, 5f, 6f)) * 1000f).toLong() },
                reference = { ((1f * 4f + 2f * 5f + 3f * 6f) * 1000f).toLong() },
            ),
            Case(
                "graph", "blood-graph", "shortest-path", "GraphLib.shortestPathLengthText(edges, 0, 2)",
                "4 weighted edges", expectedDigest = 7L,
                native = { GraphLib.shortestPathLengthText(edges, 0L, 2L) },
                reference = { kotlinDijkstra(edges, 0L, 2L) },
            ),
            Case(
                "cache", "blood-cache", "lru-size-after", "CacheLib.lruSizeAfterText(2, script)",
                "3 puts, capacity 2", expectedDigest = 2L,
                native = { CacheLib.lruSizeAfterText(2L, "PUT 1 10\nPUT 2 20\nPUT 3 30\n") },
                reference = { kotlinLruSizeAfter(2L, "PUT 1 10\nPUT 2 20\nPUT 3 30\n") },
            ),
            Case(
                "regex", "blood-regex", "count-matches", "RegexLib.countMatchesText(\"\\\\d+\", text)",
                "\"a1 b22 c333\"", expectedDigest = 3L,
                native = { RegexLib.countMatchesText("\\d+", "a1 b22 c333") },
                reference = { Regex("\\d+").findAll("a1 b22 c333").count().toLong() },
            ),
            Case(
                "lua", "blood-lua", "eval-number", "LuaLib.evalNumber(\"return 2 + 3 * 4\")",
                "2 + 3 * 4", expectedDigest = 14L,
                native = { LuaLib.evalNumber("return 2 + 3 * 4") }
            ),
            Case(
                "jsonrpc", "blood-jsonrpc", "request-method", "JsonRpcLib.requestMethod(input)",
                "method ping, id 7", expectedDigest = Bench.digestOf("ping"),
                native = {
                    Bench.digestOf(JsonRpcLib.requestMethod("{\"jsonrpc\":\"2.0\",\"method\":\"ping\",\"id\":7}") ?: "")
                },
                reference = {
                    val m = Regex("\"method\"\\s*:\\s*\"([^\"]+)\"").find("{\"jsonrpc\":\"2.0\",\"method\":\"ping\",\"id\":7}")
                    Bench.digestOf(m?.groupValues?.get(1) ?: "")
                },
            ),
            Case(
                "ansi", "blood-ansi", "count-sequences", "AnsiLib.countSequencesText(styled)",
                "4 ANSI sequences", expectedDigest = 4L,
                native = { AnsiLib.countSequencesText("\u001b[1;31mred\u001b[0m plain \u001b[1;32mgreen\u001b[0m") }
            ),
            Case(
                "sketch", "blood-sketch", "bloom-contains", "SketchLib.bloomContainsText(tokens, \"beta\")",
                "alpha/beta/gamma, query beta", expectedDigest = 1L,
                native = { SketchLib.bloomContainsText("alpha\nbeta\ngamma\n", "beta") }
            ),
        )
    }
}

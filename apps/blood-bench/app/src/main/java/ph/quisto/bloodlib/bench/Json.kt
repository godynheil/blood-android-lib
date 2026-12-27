package ph.quisto.bloodlib.bench

/** Minimal JSON writer for the bench report. The report is data, not
 *  display text, so it is written as JSON and pulled with adb. */
object BenchJson {
    fun string(v: String): String = buildString {
        append('"')
        for (c in v) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    fun num(v: Double): String =
        if (v.isFinite() && v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

    fun caseResult(r: CaseResult): String = buildString {
        append("{")
        append("\"libId\":${string(r.libId)},")
        append("\"libTitle\":${string(r.libTitle)},")
        append("\"caseId\":${string(r.caseId)},")
        append("\"operation\":${string(r.operation)},")
        append("\"fixture\":${string(r.fixture)},")
        append("\"kind\":${string(r.kind)},")
        append("\"native\":{")
        append("\"minNs\":${num(r.nativeMinNs)},")
        append("\"medianNs\":${num(r.nativeMedianNs)},")
        append("\"minRangeNs\":${num(r.nativeMinRangeNs)},")
        append("\"maxRangeNs\":${num(r.nativeMaxRangeNs)}},")
        append("\"reference\":")
        if (r.referenceMedianNs == null) {
            append("null,")
        } else {
            append("{")
            append("\"minNs\":${num(r.referenceMinNs!!)},")
            append("\"medianNs\":${num(r.referenceMedianNs)},")
            append("\"minRangeNs\":${num(r.referenceMinRangeNs!!)},")
            append("\"maxRangeNs\":${num(r.referenceMaxRangeNs!!)}},")
        }
        append("\"ratio\":")
        append(if (r.ratio == null) "null" else num(r.ratio))
        append(",\"gate\":${string(r.gate)},")
        append("\"digest\":${r.digest},")
        append("\"blocks\":${r.blocks}")
        append("}")
    }

    fun report(
        runId: String,
        startedAt: String,
        device: Map<String, String>,
        bloodVersion: String,
        libVersion: String,
        results: List<CaseResult>,
        failures: List<Pair<String, String>>,
    ): String = buildString {
        append("{\n")
        append("  \"runId\": ${string(runId)},\n")
        append("  \"startedAt\": ${string(startedAt)},\n")
        append("  \"device\": {\n")
        append(device.entries.joinToString(",\n") { "    ${string(it.key)}: ${string(it.value)}" })
        append("\n  },\n")
        append("  \"bloodVersion\": ${string(bloodVersion)},\n")
        append("  \"libVersion\": ${string(libVersion)},\n")
        append("  \"warmupBlocks\": ${Bench.WARMUP_BLOCKS},\n")
        append("  \"measuredBlocks\": ${Bench.MEASURED_BLOCKS},\n")
        append("  \"blockMs\": ${Bench.BLOCK_MS},\n")
        append("  \"results\": [\n")
        append(results.joinToString(",\n") { "    " + caseResult(it) })
        append("\n  ],\n")
        append("  \"failures\": [\n")
        append(failures.joinToString(",\n") {
            "    {\"case\": ${string(it.first)}, \"error\": ${string(it.second)}}"
        })
        append("\n  ]\n")
        append("}\n")
    }
}

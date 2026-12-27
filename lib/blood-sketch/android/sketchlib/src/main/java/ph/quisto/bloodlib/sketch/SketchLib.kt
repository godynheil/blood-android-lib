package ph.quisto.bloodlib.sketch

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood sketch library (libsketch.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `sketch.blood` in this directory's parent, backed
 * by upstream `sketch` (HyperLogLog, Bloom, Count-Min) and `metrics`
 * (Prometheus text exposition). A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; results that are strings come back as `jstring` handles,
 * which the JVM converts to Kotlin `String` automatically.
 *
 * Every export is single-shot: it builds a sketch from the input,
 * answers one question, and drops the sketch. No sketch state survives
 * a call, so there is nothing to leak or to keep in sync on the Kotlin
 * side. Malformed input returns `-1` from the numeric methods and
 * `null` from the string method. It never traps.
 */
object SketchLib {

    init {
        BloodCore.loadNative("sketch")
    }

    /**
     * Estimates the number of distinct tokens (newline-separated) with
     * HyperLogLog at precision 12 (seed 42), via
     * `sketch.HyperLogLog.new` / `add_bytes` / `estimate`. Empty input
     * returns 0. Expect roughly 1-2% error at thousands of distinct
     * tokens; do not use it as an exact count.
     */
    // The export is Java_ph_quisto_bloodlib_sketch_SketchLib_estimateDistinct,
    // so the external method must carry that exact name.
    @JvmStatic
    external fun estimateDistinct(input: ByteArray): Long

    /** Convenience: estimate distinct tokens from a Kotlin string. */
    @JvmStatic
    fun estimateDistinctText(input: String): Long =
        estimateDistinct(input.toByteArray(Charsets.UTF_8))

    /**
     * Whether [query] may be in the Bloom filter built from the
     * newline-separated [tokens] (`sketch.Bloom.with_fpr(1024, 0.01, 42)`
     * / `insert_bytes` / `contains_bytes`). Returns 1 for
     * possibly-present, 0 for absent, -1 when the filter cannot be
     * built. Inserted tokens always return 1; absent tokens return 1
     * at roughly the 1% false-positive rate.
     */
    // The export is Java_ph_quisto_bloodlib_sketch_SketchLib_bloomContains.
    @JvmStatic
    external fun bloomContains(tokens: ByteArray, query: ByteArray): Long

    /** Convenience: Bloom membership from Kotlin strings. */
    @JvmStatic
    fun bloomContainsText(tokens: String, query: String): Long =
        bloomContains(tokens.toByteArray(Charsets.UTF_8), query.toByteArray(Charsets.UTF_8))

    /**
     * Count-Min estimate (width 256, depth 4, seed 42, via
     * `sketch.CountMin.with_dimensions` / `add_bytes` / `estimate_bytes`)
     * for [query] after adding every `key:count` line in [lines].
     * Estimates never underestimate the true count. Returns -1 on any
     * malformed line.
     */
    // The export is Java_ph_quisto_bloodlib_sketch_SketchLib_countMinEstimate.
    @JvmStatic
    external fun countMinEstimate(lines: ByteArray, query: ByteArray): Long

    /** Convenience: Count-Min estimate from Kotlin strings. */
    @JvmStatic
    fun countMinEstimateText(lines: String, query: String): Long =
        countMinEstimate(lines.toByteArray(Charsets.UTF_8), query.toByteArray(Charsets.UTF_8))

    /**
     * Renders `name,count` lines as Prometheus 0.0.4 text exposition
     * (one counter per line) via `metrics.Registry.counter` and
     * `Registry.export_prometheus`. Returns `null` on malformed,
     * invalid, or duplicate input. The caller owns the upload; this
     * module does no networking.
     */
    // The export is Java_ph_quisto_bloodlib_sketch_SketchLib_prometheusText.
    @JvmStatic
    external fun prometheusText(lines: ByteArray): String?

    /** Convenience: Prometheus text from a Kotlin string. */
    @JvmStatic
    fun prometheusTextText(lines: String): String? =
        prometheusText(lines.toByteArray(Charsets.UTF_8))
}

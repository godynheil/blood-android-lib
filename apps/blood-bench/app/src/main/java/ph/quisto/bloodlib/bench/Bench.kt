package ph.quisto.bloodlib.bench

import android.os.Build
import android.os.SystemClock
import kotlin.math.abs

/**
 * One measurement: a single native export (or a pure-Kotlin reference) run
 * on a fixed fixture. [native] returns a stable digest of the result so the
 * harness can prove the timed call did real work without allocating a
 * String per iteration. [reference] is optional: when present it is timed
 * the same way and the gate requires both digests to agree.
 *
 * Cases that touch the filesystem are marked [stateful]; their digest is
 * the final store state, and [setup] runs once per case, never per block.
 */
class Case(
    val libId: String,
    val libTitle: String,
    val caseId: String,
    val operation: String,
    val fixture: String,
    val stateful: Boolean = false,
    val setup: () -> Unit = {},
    /** Expected digest, asserted before timing and re-asserted by Bench.run. */
    val expectedDigest: Long,
    val native: () -> Long,
    val reference: (() -> Long)? = null,
)

data class CaseResult(
    val libId: String,
    val libTitle: String,
    val caseId: String,
    val operation: String,
    val fixture: String,
    val kind: String, // "native-only" or "paired"
    val nativeMinNs: Double,
    val nativeMedianNs: Double,
    val nativeMinRangeNs: Double,
    val nativeMaxRangeNs: Double,
    val referenceMinNs: Double?,
    val referenceMedianNs: Double?,
    val referenceMinRangeNs: Double?,
    val referenceMaxRangeNs: Double?,
    val ratio: Double?,
    val gate: String,
    val digest: Long,
    val blocks: Int,
)

/**
 * Timing: 2 warmup blocks, then 5 measured blocks. Each block runs the
 * call until at least 500 ms of wall time has passed, so a single call is
 * never timed on its own. A block reports the MINIMUM per-call time
 * observed in that block (total elapsed / iterations); the published
 * number is the median of the 5 block minima, and the range is the
 * min..max of the 5 block minima. Min, not mean: a background GC or
 * frequency dip inflates a mean but rarely touches the best block.
 * Native and reference are interleaved block by block so JIT warmup and
 * frequency drift hit both equally.
 */
object Bench {
    const val WARMUP_BLOCKS = 2
    const val MEASURED_BLOCKS = 5
    const val BLOCK_MS = 500L
    const val MIN_CALLS_PER_BLOCK = 20

    fun run(case: Case, expectedDigest: Long, onProgress: (String) -> Unit): CaseResult {
        case.setup()
        val nativeDigest = case.native()
        if (nativeDigest != expectedDigest) {
            throw GateFailure(case, "native digest $nativeDigest != expected $expectedDigest")
        }
        val refDigest = case.reference?.invoke()
        if (case.reference != null && refDigest != nativeDigest) {
            throw GateFailure(case, "reference digest $refDigest != native digest $nativeDigest")
        }
        onProgress("gate ok: ${case.libId}/${case.caseId} digest=$nativeDigest")

        val nativeBlockMins = DoubleArray(MEASURED_BLOCKS)
        val refBlockMins = DoubleArray(MEASURED_BLOCKS)
        for (block in 0 until WARMUP_BLOCKS + MEASURED_BLOCKS) {
            val nMin = blockMin(case.native)
            val rMin = if (case.reference != null) blockMin(case.reference) else Double.NaN
            if (block >= WARMUP_BLOCKS) {
                nativeBlockMins[block - WARMUP_BLOCKS] = nMin
                if (case.reference != null) refBlockMins[block - WARMUP_BLOCKS] = rMin
            }
        }
        val nativeMedian = median(nativeBlockMins)
        val nativeMin = nativeBlockMins.min()
        val nativeMax = nativeBlockMins.max()
        val refMedian = if (case.reference != null) median(refBlockMins) else null
        val refMin = if (case.reference != null) refBlockMins.min() else null
        val refMax = if (case.reference != null) refBlockMins.max() else null
        return CaseResult(
            libId = case.libId,
            libTitle = case.libTitle,
            caseId = case.caseId,
            operation = case.operation,
            fixture = case.fixture,
            kind = if (case.reference != null) "paired" else "native-only",
            nativeMinNs = nativeMin,
            nativeMedianNs = nativeMedian,
            nativeMinRangeNs = nativeMin,
            nativeMaxRangeNs = nativeMax,
            referenceMinNs = refMin,
            referenceMedianNs = refMedian,
            referenceMinRangeNs = refMin,
            referenceMaxRangeNs = refMax,
            ratio = if (refMedian != null && nativeMedian > 0.0) refMedian / nativeMedian else null,
            gate = "pass",
            digest = nativeDigest,
            blocks = MEASURED_BLOCKS,
        )
    }

    private fun blockMin(f: () -> Long): Double {
        // Short untimed call first so a first-call fault does not poison the block.
        f()
        var calls = 0L
        val start = SystemClock.elapsedRealtimeNanos()
        var acc = 0L
        do {
            acc += f()
            calls++
        } while (SystemClock.elapsedRealtimeNanos() - start < BLOCK_MS * 1_000_000L && calls < 10_000_000L)
        if (calls < MIN_CALLS_PER_BLOCK) {
            // Very slow case: extend the block rather than trust a handful of calls.
            val t0 = SystemClock.elapsedRealtimeNanos()
            do {
                acc += f()
                calls++
            } while (SystemClock.elapsedRealtimeNanos() - t0 < BLOCK_MS * 1_000_000L && calls < 10_000_000L)
        }
        val elapsedNs = (SystemClock.elapsedRealtimeNanos() - start).toDouble()
        if (acc == Long.MIN_VALUE) acc = 0L // keep the compiler honest; digest is checked by the gate, not here
        return elapsedNs / calls.toDouble()
    }

    fun median(values: DoubleArray): Double {
        val sorted = values.sorted()
        return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
        else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
    }

    fun deviceInfo(): Map<String, String> = mapOf(
        "model" to Build.MODEL,
        "manufacturer" to Build.MANUFACTURER,
        "board" to Build.BOARD,
        "abis" to Build.SUPPORTED_ABIS.joinToString(","),
        "sdk" to Build.VERSION.SDK_INT.toString(),
        "release" to Build.VERSION.RELEASE,
        "hardware" to Build.HARDWARE,
    )

    /** One-line digest for a String result: FNV-1a over its UTF-8 bytes. */
    fun digestOf(text: String): Long {
        var h = 0xCBF29CE484222325uL
        for (b in text.toByteArray(Charsets.UTF_8)) {
            h = (h xor b.toUByte().toULong()) * 0x100000001B3uL
        }
        return h.toLong()
    }

    /** One-line digest for a byte payload. */
    fun digestOf(bytes: ByteArray): Long {
        var h = 0xCBF29CE484222325uL
        for (b in bytes) {
            h = (h xor b.toUByte().toULong()) * 0x100000001B3uL
        }
        return h.toLong()
    }

    fun absDiff(a: Float, b: Float): Double = abs(a - b).toDouble()
}

class GateFailure(val case: Case, message: String) : RuntimeException(message)

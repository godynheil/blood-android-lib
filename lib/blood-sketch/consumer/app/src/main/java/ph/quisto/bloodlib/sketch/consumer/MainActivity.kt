package ph.quisto.bloodlib.sketch.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.sketch.SketchLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val tokens = buildString { for (i in 0 until 100) append("item-$i\n") }
        val distinct = SketchLib.estimateDistinctText(tokens)
        val bloomHit = SketchLib.bloomContainsText("alpha\nbeta\ngamma\n", "beta")
        val bloomMiss = SketchLib.bloomContainsText("alpha\nbeta\ngamma\n", "delta")
        val estimate = SketchLib.countMinEstimateText("apple:10\nbanana:20\n", "apple")
        val badEstimate = SketchLib.countMinEstimateText("apple\n", "apple")
        val prometheus = SketchLib.prometheusTextText("events_total:7\nclicks_total:3\n")
        val badPrometheus = SketchLib.prometheusTextText("events_total:seven\n")
        val result = """
            distinct estimate: $distinct
            bloom hit: $bloomHit
            bloom miss: $bloomMiss
            count-min apple: $estimate
            count-min bad: $badEstimate
            prometheus: $prometheus
            prometheus bad: $badPrometheus
        """.trimIndent()
        BloodTestLayout.show(this, "blood-sketch", result)
    }
}

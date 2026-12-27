package ph.quisto.bloodlib.bench

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bench harness. Runs every case in Cases.build(), one process launch at a
 * time, and writes the report as JSON to the app's external files dir
 * (see run-bench.ps1 for the adb pull).
 *
 * A case that fails its correctness gate stops the run with a failure entry
 * and no timing numbers. Timing is never recorded for a case that did not
 * produce the expected result.
 */
class MainActivity : Activity() {
    private var startedAt = ""
    private var runId = ""
    private val results = mutableListOf<CaseResult>()
    private val failures = mutableListOf<Pair<String, String>>()
    private var statusView: TextView? = null
    private var logView: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        runId = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        startedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        // Keep the status text out from under the status bar. The window
        // is not edge-to-edge (statusBarColor is set), but the root view
        // still draws into the system-bar area on devices that report
        // cutout/insets, so pad by the reported status-bar height instead
        // of guessing a fixed dp.
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            // API 30+: pad by the real system-bar insets. Below 30 the
            // framework has no typed insets, so fall back to the status-bar
            // resource height, which is what the window reserves anyway.
            setOnApplyWindowInsetsListener { view, insets ->
                val top = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    insets.getInsets(WindowInsets.Type.systemBars()).top
                } else {
                    val resId = resources.getIdentifier(
                        "status_bar_height", "dimen", "android"
                    )
                    if (resId > 0) resources.getDimensionPixelSize(resId) else 0
                }
                view.setPadding(0, top, 0, 0)
                insets
            }
            requestApplyInsets()
        }
        statusView = TextView(this).apply {
            text = "bench starting…"
            setPadding(0, dp(12), 0, dp(8))
        }
        logView = TextView(this).apply {
            text = ""
            textSize = 13f
        }
        root.addView(statusView)
        root.addView(ScrollView(this).apply { addView(logView) })
        setContentView(root)
        root.requestApplyInsets()

        val only = intent?.getStringExtra(EXTRA_ONLY)
        Thread {
            try {
                runBench(only)
            } catch (t: Throwable) {
                log("FATAL: ${t.javaClass.simpleName}: ${t.message}")
                finishRun()
            }
        }.start()
    }

    private fun runBench(only: String?) {
        val cases = Cases.build(this).let { all ->
            if (only.isNullOrBlank()) all else all.filter { it.libId == only || it.caseId == only }
        }
        log("bench run $runId: ${cases.size} case(s)${if (only.isNullOrBlank()) "" else " filtered by $only"}")
        for (case in cases) {
            try {
                log("running ${case.libId}/${case.caseId} …")
                val result = Bench.run(case, case.expectedDigest) { progress ->
                    log(progress)
                }
                results.add(result)
                log(
                    "  native min ${fmtNs(result.nativeMinNs)}  median ${fmtNs(result.nativeMedianNs)}" +
                        if (result.ratio != null) "  ratio ${"%.2f".format(result.ratio)}" else "  (native-only)"
                )
            } catch (e: GateFailure) {
                failures.add("${case.libId}/${case.caseId}" to e.message.orEmpty())
                log("  GATE FAILED: ${e.message}")
                break // no further timing: a broken lib makes later numbers meaningless
            } catch (t: Throwable) {
                failures.add("${case.libId}/${case.caseId}" to "${t.javaClass.simpleName}: ${t.message}")
                log("  ERROR: ${t.javaClass.simpleName}: ${t.message}")
            }
        }
        finishRun()
    }

    private fun finishRun() {
        val json = BenchJson.report(
            runId = runId,
            startedAt = startedAt,
            device = Bench.deviceInfo(),
            bloodVersion = "v0.0.25",
            libVersion = "0.1.0",
            results = results,
            failures = failures,
        )
        // Internal storage: external storage is denied on Android 17
        // (EACCES on getExternalFilesDir), and the host pulls the file
        // with `adb shell run-as` instead. See run-bench.ps1.
        val dir = File(filesDir, "bench")
        dir.mkdirs()
        val file = File(dir, "bench-$runId.json")
        file.writeText(json)
        log("wrote ${file.absolutePath} (${results.size} result(s), ${failures.size} failure(s))")
        statusView?.post {
            statusView?.text =
                "done: ${results.size} result(s), ${failures.size} failure(s)\n${file.absolutePath}"
        }
        // Tell the host script the run is over without needing a screenshot.
        sendBroadcast(Intent(ACTION_DONE).putExtra(EXTRA_RUN_ID, runId))
    }

    private fun log(line: String) {
        logView?.post { logView?.text = (logView?.text?.toString().orEmpty() + line + "\n") }
    }

    companion object {
        const val EXTRA_ONLY = "ph.quisto.bloodlib.bench.ONLY"
        const val EXTRA_RUN_ID = "ph.quisto.bloodlib.bench.RUN_ID"
        const val ACTION_DONE = "ph.quisto.bloodlib.bench.DONE"
    }

    private fun fmtNs(v: Double): String =
        if (v >= 1_000_000.0) "%.1f us".format(v / 1_000.0) else "%.1f ns".format(v)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}

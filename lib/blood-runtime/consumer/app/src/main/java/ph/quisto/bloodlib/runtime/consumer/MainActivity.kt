package ph.quisto.bloodlib.runtime.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.runtime.Runtime

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // Runtime loads libblood_runtime.so through BloodCore.loadNative.
        val before = Runtime.depth()
        Runtime.enter()
        val inside = Runtime.depth()
        val scoped = Runtime.scope { Runtime.depth() }
        Runtime.leave()
        val after = Runtime.depth()
        val result ="""
            depth before: $before
            depth inside: $inside
            depth in scope: $scoped
            depth after: $after
        """.trimIndent()
        BloodTestLayout.show(this, "blood-runtime", result)
    }
}

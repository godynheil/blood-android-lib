package ph.quisto.bloodlib.platform.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.platform.Platform

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        var thrown = ""
        try {
            Platform.requireSupported()
        } catch (e: Platform.UnsupportedDeviceException) {
            thrown = e.message ?: "unsupported"
        }
        val picked = Platform.fallback({ "native" }, { "kotlin" })
        val result ="""
            supported: ${Platform.isNativeSupported()}
            sdk: ${Platform.sdkInt()}
            model: ${Platform.model()}
            abis: ${Platform.abis().joinToString()}
            thrown: $thrown
            picked: $picked
        """.trimIndent()
        BloodTestLayout.show(this, "blood-platform", result)
    }
}

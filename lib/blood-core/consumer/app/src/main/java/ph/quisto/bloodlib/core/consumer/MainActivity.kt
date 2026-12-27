package ph.quisto.bloodlib.core.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.core.BloodCore

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        val first = BloodCore.initialize()
        val second = BloodCore.initialize()
        val caps = BloodCore.capabilities()
        val result ="""
            version: ${BloodCore.VERSION}
            firstInit: $first
            secondInit: $second
            nativeSupported: ${caps.nativeSupported}
            sdkInt: ${caps.sdkInt}
            abis: ${caps.abis.joinToString()}
        """.trimIndent()
        BloodTestLayout.show(this, "blood-core", result)
    }
}

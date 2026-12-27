package ph.quisto.bloodlib.memory.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.memory.NativeHandleRegistry

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val first = NativeHandleRegistry.register(1001L, "demo-first")
        val second = NativeHandleRegistry.register(1002L, "demo-second")
        val firstRelease = first.release()
        val doubleRelease = first.release()
        val stillLive = NativeHandleRegistry.isLive(second)
        val live = NativeHandleRegistry.liveCount()
        val created = NativeHandleRegistry.createdCount()
        val result ="""
            firstRelease: $firstRelease
            doubleRelease: $doubleRelease
            secondLive: $stillLive
            live: $live
            created: $created
        """.trimIndent()
        BloodTestLayout.show(this, "blood-memory", result)
    }
}

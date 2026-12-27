package ph.quisto.bloodlib.cache.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.cache.CacheLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val lru = CacheLib.runLruOpsText(2, "PUT 1 10\nPUT 2 20\nGET 1\nPUT 3 30\nGET 2\nGET 1\n")
        val ttl = CacheLib.runCacheOpsText(2, "PUT_TTL 1 10 100\nGET 1\nADVANCE 100\nGET 1\n")
        val tiny = CacheLib.runTinyLfuOpsText(4, "PUT 1 10\nGET 1\nGET 9\n")
        val size = CacheLib.lruSizeAfterText(2, "PUT 1 10\nPUT 2 20\nPUT 3 30\n")
        val bad = CacheLib.runLruOpsText(2, "PUT 1\n")
        val result = """
            lru: $lru
            ttl: $ttl
            tinylfu: $tiny
            size after 3 puts (cap 2): $size
            bad input: $bad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-cache", result)
    }
}

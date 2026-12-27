package ph.quisto.bloodlib.kv.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.kv.KvLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val dir = getFilesDir().absolutePath
        val put = KvLib.put(dir, "greeting".toByteArray(Charsets.UTF_8), "hello".toByteArray(Charsets.UTF_8))
        val got = KvLib.get(dir, "greeting".toByteArray(Charsets.UTF_8))
        val count = KvLib.count(dir)
        val deleted = KvLib.delete(dir, "greeting".toByteArray(Charsets.UTF_8))
        val after = KvLib.count(dir)
        val result = """
            put: $put
            get: ${got?.let { String(it, Charsets.UTF_8) }}
            count: $count
            deleted: $deleted
            count after delete: $after
        """.trimIndent()
        BloodTestLayout.show(this, "blood-kv", result)
    }
}

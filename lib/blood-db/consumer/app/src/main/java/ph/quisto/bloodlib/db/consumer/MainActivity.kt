package ph.quisto.bloodlib.db.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.db.DbLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val path = getFilesDir().absolutePath + "/app.db"
        val put = DbLib.put(path, "greeting".toByteArray(Charsets.UTF_8), "hello".toByteArray(Charsets.UTF_8))
        val got = DbLib.get(path, "greeting".toByteArray(Charsets.UTF_8))
        val count = DbLib.count(path)
        val deleted = DbLib.delete(path, "greeting".toByteArray(Charsets.UTF_8))
        val after = DbLib.count(path)
        val result = """
            put: $put
            get: ${got?.let { String(it, Charsets.UTF_8) }}
            count: $count
            deleted: $deleted
            count after delete: $after
        """.trimIndent()
        BloodTestLayout.show(this, "blood-db", result)
    }
}

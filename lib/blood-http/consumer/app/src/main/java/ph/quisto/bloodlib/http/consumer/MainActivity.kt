package ph.quisto.bloodlib.http.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.http.HttpLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val status = HttpLib.getStatus("https://example.com/")
        val body = HttpLib.getBody("https://example.com/")
        val dead = HttpLib.getStatus("http://127.0.0.1:9/")
        val result = """
            status: $status
            body bytes: ${body?.size ?: -1}
            dead port: $dead
        """.trimIndent()
        BloodTestLayout.show(this, "blood-http", result)
    }
}

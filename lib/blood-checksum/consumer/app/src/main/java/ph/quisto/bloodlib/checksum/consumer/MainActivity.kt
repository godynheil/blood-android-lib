package ph.quisto.bloodlib.checksum.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.checksum.SharedCore

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // SharedCore loads the library from the AAR it ships in.
        val result = "checksum(\"foobar\") = ${SharedCore.checksum("foobar".toByteArray())}"
        BloodTestLayout.show(this, "blood-checksum", result)
    }
}

package ph.quisto.bloodlib.hello.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.hello.BloodLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // BloodLib loads the library from the AAR it ships in.
        val sum = BloodLib.add(20L, 22L)
        val result = "bloodAdd(20, 22) = $sum"
        BloodTestLayout.show(this, "blood-hello", result)
    }
}

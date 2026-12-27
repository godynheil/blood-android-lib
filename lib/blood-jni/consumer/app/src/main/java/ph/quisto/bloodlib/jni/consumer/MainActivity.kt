package ph.quisto.bloodlib.jni.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.jni.JniTrap

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // JniTrap loads libblood_jni.so through BloodCore.loadNative.
        val code = JniTrap.trapCode()
        val result = "trapCode() = $code"
        BloodTestLayout.show(this, "blood-jni", result)
    }
}

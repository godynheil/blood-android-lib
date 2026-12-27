package ph.quisto.bloodlib.buffer.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.buffer.NativeBuffer

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val direct = NativeBuffer.toDirect("foobar".toByteArray())
        val roundTrip = NativeBuffer.read(direct, 0, 6)
        val allocated = NativeBuffer.allocate(8)
        val result ="""
            direct: ${direct.isDirect}
            roundTrip: ${String(roundTrip)}
            allocated direct: ${allocated.isDirect}
            allocated capacity: ${allocated.capacity()}
        """.trimIndent()
        BloodTestLayout.show(this, "blood-buffer", result)
    }
}

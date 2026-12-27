package ph.quisto.bloodlib.math.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.math.MathLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val dot = MathLib.dot(MathLib.Vec3(1f, 2f, 3f), MathLib.Vec3(4f, 5f, 6f))
        val len = MathLib.length(MathLib.Vec3(3f, 4f, 0f))
        val scaled = MathLib.mulDiagonal(MathLib.Vec3(2f, 3f, 4f), MathLib.Vec3(1f, 1f, 1f))
        val rotatedZ = MathLib.rotateZ(Math.PI.toFloat() / 2f, MathLib.Vec3(1f, 0f, 0f))
        val rotatedY = MathLib.rotateY(Math.PI.toFloat() / 2f, MathLib.Vec3(0f, 0f, 1f))
        val described = MathLib.describeRotateZ(Math.PI.toFloat() / 2f, MathLib.Vec3(1f, 0f, 0f))
        val result = """
            dot: $dot
            length: $len
            scaled: $scaled
            rotated Z: $rotatedZ
            rotated Y: $rotatedY
            described: $described
        """.trimIndent()
        BloodTestLayout.show(this, "blood-math", result)
    }
}

package ph.quisto.bloodlib.motion.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.motion.MotionLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val easeMid = MotionLib.easeAt("quintOut", 0.5f)
        val easeSnap = MotionLib.easeAt("snap", 0.5f)
        val easeBad = MotionLib.easeAt("nope", 0.5f)
        val springMid = MotionLib.springPosition(0.3f, 0.0f, 0.0f, 100.0f, 0.15f)
        val springEnd = MotionLib.springPosition(0.3f, 0.0f, 0.0f, 100.0f, 4.0f)
        val springVel = MotionLib.springVelocity(0.3f, 0.0f, 0.0f, 100.0f, 0.15f)
        val popEnd = MotionLib.springPosition(0.25f, 0.15f, 0.0f, 100.0f, 4.0f)
        val interp = MotionLib.interpolate(0.0f, 100.0f, "linear", 0.5f)
        val poseText = MotionLib.springPoseText(0.3f, 0.0f, 0.0f, 100.0f, 4.0f)
        val result ="""
            ease quintOut @0.5: $easeMid
            ease snap @0.5: $easeSnap
            ease unknown: $easeBad
            spring @0.15s: $springMid
            spring @4s: $springEnd
            spring vel @0.15s: $springVel
            POP spring @4s: $popEnd
            interpolate linear @0.5: $interp
            pose text @4s: $poseText
        """.trimIndent()
        BloodTestLayout.show(this, "blood-motion", result)
    }
}

package ph.quisto.bloodlib.image.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.image.ImageLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // Feed the exports a hand-built P6 PPM (1x1, maxval 255, one
        // red pixel). The native side decodes it through upstream
        // pkg/image and proves its own round trips before returning.
        val ppm = "P6\n1 1\n255\n".toByteArray(Charsets.US_ASCII) + byteArrayOf(255.toByte(), 0, 0)
        val packed = ImageLib.probe(ppm)
        val width = ImageLib.probeWidth(packed)
        val height = ImageLib.probeHeight(packed)
        val pngLength = ImageLib.pngRoundTripLength(ppm)
        val jpegLength = ImageLib.jpegRoundTripLength(ppm, 80)
        val resized = ImageLib.resizeExposurePngLength(ppm, 2, 2, 1)
        val bad = ImageLib.probe("not an image".toByteArray(Charsets.UTF_8))
        val result = """
            probe packed: $packed
            probe width: $width
            probe height: $height
            png round trip: $pngLength
            jpeg round trip: $jpegLength
            resize+exposure png: $resized
            bad input: $bad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-image", result)
    }
}

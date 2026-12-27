package ph.quisto.bloodlib.codecs.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.codecs.CodecsLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // 8 mono 16-bit PCM samples: 0, 1, -1, 100, -100, 32767, -32768, 1234.
        val pcm = byteArrayOf(
            0, 0, 1, 0, -1, 0, 100, 0, (-100).toByte(), 0, -1, 127, 0, (-128).toByte(), 210.toByte(), 4
        )
        val stream = CodecsLib.flacEncodePcm(pcm)
        val decoded = stream?.let { CodecsLib.flacDecodePcm(it) }
        val bad = CodecsLib.flacDecodePcm(byteArrayOf(1, 2, 3))
        // 16x16 YUV 4:2:0 frame: 256 Y + 64 Cb + 64 Cr = 384 bytes.
        val pixels = ByteArray(384) { (it * 37 + 11).toByte() }
        val packet = CodecsLib.ffv1EncodeFrame(pixels)
        val frame = packet?.let { CodecsLib.ffv1DecodeFrame(it) }
        val frameOk = frame != null && frame.contentEquals(pixels)
        val result = """
            flac stream bytes: ${stream?.size ?: -1}
            flac round trip: ${decoded?.contentEquals(pcm) ?: false}
            flac bad input: $bad
            ffv1 packet bytes: ${packet?.size ?: -1}
            ffv1 round trip: $frameOk
        """.trimIndent()
        BloodTestLayout.show(this, "blood-codecs", result)
    }
}

package ph.quisto.bloodlib.parser.sample

import android.app.Activity
import android.os.Bundle

class MainActivity : Activity() {
    // Implemented by the Blood cdylib (libparser_jni.so). The JVM calls the exported symbol
    // Java_ph_quisto_bloodlib_parser_sample_MainActivity_parseHeader as
    //   (JNIEnv* env, jobject thiz, jbyteArray packet, jint maxPayload) -> jlong
    // The export unmarshals at most 12 bytes of the array through a local JNI
    // vtable service; a `jbyteArray` is a handle, not a `(ptr, size_t)` slice.
    external fun parseHeader(packet: ByteArray, maxPayload: Int): Long

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        System.loadLibrary("parser_jni")
        val valid = byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 4, 0, 0, 0)
        val short = byteArrayOf(0xad.toByte(), 0xb1.toByte())
        val badMagic = byteArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0)
        val oversized = byteArrayOf(0xad.toByte(), 0xb1.toByte(), 0, 0, 1, 0, 0, 0, 8, 0, 0, 0)
        val result ="""
            valid: ${parseHeader(valid, 1024)}
            short: ${parseHeader(short, 1024)}
            badMagic: ${parseHeader(badMagic, 1024)}
            oversized: ${parseHeader(oversized, 4)}
        """.trimIndent()
        BloodTestLayout.show(this, "blood-parser", result)
    }
}

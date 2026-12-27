package ph.quisto.bloodlib.checksum.sample

import android.app.Activity
import android.os.Bundle

class MainActivity : Activity() {
    // Implemented by the Blood cdylib (libshared_core.so). The JVM calls the exported symbol
    // Java_ph_quisto_bloodlib_checksum_sample_MainActivity_checksumNative as
    //   (JNIEnv* env, jobject thiz, jbyteArray data) -> jlong
    // The export unmarshals the array through a local JNI vtable service; a
    // `jbyteArray` is a handle, not a `(ptr, size_t)` slice.
    external fun checksumNative(data: ByteArray): Long

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        System.loadLibrary("shared_core")
        val result = "checksum(\"foobar\") = ${checksumNative("foobar".toByteArray()).toULong()}"
        BloodTestLayout.show(this, "blood-checksum", result)
    }
}

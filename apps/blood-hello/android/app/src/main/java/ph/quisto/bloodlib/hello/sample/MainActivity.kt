package ph.quisto.bloodlib.hello.sample

import android.app.Activity
import android.os.Bundle

class MainActivity : Activity() {
    // Implemented by the Blood cdylib (libhello_jni.so). The JVM calls the exported symbol
    // Java_ph_quisto_bloodlib_hello_sample_MainActivity_bloodAdd as
    //   (JNIEnv* env, jobject thiz, jlong a, jlong b) -> jlong
    external fun bloodAdd(a: Long, b: Long): Long

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        System.loadLibrary("hello_jni")
        val sum = bloodAdd(20L, 22L)
        val result = "bloodAdd(20, 22) = $sum"
        BloodTestLayout.show(this, "blood-hello", result)
    }
}

package ph.quisto.bloodlib.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import ph.quisto.bloodlib.core.BloodCore
import ph.quisto.bloodlib.runtime.Runtime

/**
 * Lifecycle adapter for Blood native work.
 *
 * Native libraries are loaded once per process, but thread entry is
 * per thread. This adapter enters the runtime on `onCreate` and leaves
 * it on `onDestroy`, and initializes [BloodCore] once for the process.
 * Activities that do native work register with [attach]; activities
 * that do not should not.
 *
 * It is deliberately thin: no AndroidX Lifecycle dependency, no
 * WorkManager, no background execution. Those stay with the platform.
 */
object BloodLifecycle {

    private var attached: Boolean = false

    /** Registers this adapter once for the process. Safe to call repeatedly. */
    @JvmStatic
    fun attach(application: Application) {
        if (attached) return
        synchronized(this) {
            if (attached) return
            attached = true
        }
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                    BloodCore.initialize()
                    Runtime.enter()
                }

                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) {
                    Runtime.leave()
                }
            },
        )
    }

    /** True if [attach] has been called. */
    @JvmStatic
    fun isAttached(): Boolean = attached
}

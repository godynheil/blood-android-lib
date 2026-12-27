package ph.quisto.bloodlib.motion

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood motion library (libmotion.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `motion.blood` in this directory's parent, backed by
 * upstream `pkg/motion`: closed-form springs (`motion.sample`), analytic
 * easing (`motion.ease_at`), and the preset tokens. The C ABI has no
 * `f32`, so every number crosses as a milli-integer (x1000); the public
 * methods below take and return Float, and the native milli values are
 * divided by 1000f here. The ease name arrives as a `jbyteArray` handle,
 * so the exports unmarshal it through a local JNI vtable service.
 *
 * `-1` is the error sentinel: unknown ease name, `u` outside `[0, 1]`,
 * or a non-finite pose. It never traps. Results are pure functions of
 * their inputs, so the same arguments always give the same value.
 */
object MotionLib {

    init {
        BloodCore.loadNative("motion")
    }

    /** Eased value of curve [name] at normalized [u] in `[0, 1]`, or -1f on error. */
    @JvmStatic
    fun easeAt(name: String, u: Float): Float {
        val r = easeAt(name.toByteArray(Charsets.UTF_8), (u * 1000f).toLong())
        return if (r == -1L) -1f else r / 1000f
    }

    @JvmStatic
    external fun easeAt(name: ByteArray, uMilli: Long): Long

    /** Spring position `t` seconds into a spring of [duration]/[bounce] from [from] (at rest) toward [to]. */
    @JvmStatic
    fun springPosition(duration: Float, bounce: Float, from: Float, to: Float, t: Float): Float {
        val r = springPosition((duration * 1000f).toLong(), (bounce * 1000f).toLong(),
            (from * 1000f).toLong(), (to * 1000f).toLong(), (t * 1000f).toLong())
        return if (r == -1L) -1f else r / 1000f
    }

    @JvmStatic
    external fun springPosition(durationMilli: Long, bounceMilli: Long, fromMilli: Long, toMilli: Long, tMilli: Long): Long

    /** Spring velocity (units/second) at the same pose as [springPosition]. */
    @JvmStatic
    fun springVelocity(duration: Float, bounce: Float, from: Float, to: Float, t: Float): Float {
        val r = springVelocity((duration * 1000f).toLong(), (bounce * 1000f).toLong(),
            (from * 1000f).toLong(), (to * 1000f).toLong(), (t * 1000f).toLong())
        return if (r == -1L) -1f else r / 1000f
    }

    @JvmStatic
    external fun springVelocity(durationMilli: Long, bounceMilli: Long, fromMilli: Long, toMilli: Long, tMilli: Long): Long

    /** `from + (to - from) * ease(u)`, or -1f on error. */
    @JvmStatic
    fun interpolate(from: Float, to: Float, name: String, u: Float): Float {
        val r = interpolate((from * 1000f).toLong(), (to * 1000f).toLong(),
            name.toByteArray(Charsets.UTF_8), (u * 1000f).toLong())
        return if (r == -1L) -1f else r / 1000f
    }

    @JvmStatic
    external fun interpolate(fromMilli: Long, toMilli: Long, name: ByteArray, uMilli: Long): Long

    /** `"x_milli,v_milli"` for the spring pose, or null when the pose is non-finite. */
    @JvmStatic
    fun springPoseText(duration: Float, bounce: Float, from: Float, to: Float, t: Float): String? =
        springPoseText((duration * 1000f).toLong(), (bounce * 1000f).toLong(),
            (from * 1000f).toLong(), (to * 1000f).toLong(), (t * 1000f).toLong())

    @JvmStatic
    external fun springPoseText(durationMilli: Long, bounceMilli: Long, fromMilli: Long, toMilli: Long, tMilli: Long): String?
}

package ph.quisto.bloodlib.math

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood math library (libmath.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `math.blood` in this directory's parent, backed by
 * upstream `pkg/math` (Vec3/Mat3) and `pkg/blas` (`blas.Ref`, the
 * reference BLAS provider). Upstream `pkg/math` is `f32`-only, so every
 * number crosses JNI as an `i64` milli-integer (`x * 1000` on the wire);
 * the helpers below divide by 1000f. Vector results that do not fit one
 * `i64` come back packed: the high 32 bits hold x, the low 32 bits
 * hold y (both milli, sign-extended on unpack), and the z component is
 * a separate call. A result of exactly -1 milli (x = -0.001) is
 * indistinguishable from the native error sentinel; callers that need
 * that precision should not use the milli wire form.
 *
 * Errors return -1 from the numeric methods and null from
 * [describeRotateZ]. They never trap.
 */
object MathLib {

    init {
        BloodCore.loadNative("math")
    }

    /** A 3-component vector, in Kotlin units (not milli). */
    data class Vec3(val x: Float, val y: Float, val z: Float)

    // Milli-integer helpers: the wire form for every float.
    private fun milli(v: Float): Long = (v * 1000f).toLong()
    private fun fromMilli(v: Long): Float = v / 1000f

    /** `a . b` for 3-vectors, via `math.Vec3.dot`. -1 on a non-finite product. */
    @JvmStatic
    fun dot(a: Vec3, b: Vec3): Float {
        val r = dotVec3(milli(a.x), milli(a.y), milli(a.z), milli(b.x), milli(b.y), milli(b.z))
        return if (r == -1L) -1f else fromMilli(r)
    }

    // The export is Java_ph_quisto_bloodlib_math_MathLib_dotVec3.
    @JvmStatic
    external fun dotVec3(ax: Long, ay: Long, az: Long, bx: Long, by: Long, bz: Long): Long

    /** Euclidean length of [v], via `blas.Blas.snrm2` (`blas.Ref`). -1 on error. */
    @JvmStatic
    fun length(v: Vec3): Float {
        val r = lengthVec3(milli(v.x), milli(v.y), milli(v.z))
        return if (r == -1L) -1f else fromMilli(r)
    }

    @JvmStatic
    external fun lengthVec3(x: Long, y: Long, z: Long): Long

    /**
     * `diag(sx, sy, sz) * v`, via `math.Mat3.from_diagonal` +
     * `Mat3.mul_vec3`. Returns null on a non-finite component.
     */
    @JvmStatic
    fun mulDiagonal(scale: Vec3, v: Vec3): Vec3? {
        val packed = mulDiagonal(milli(scale.x), milli(scale.y), milli(scale.z), milli(v.x), milli(v.y), milli(v.z))
        if (packed == -1L) return null
        val z = mulDiagonalZ(milli(scale.x), milli(scale.y), milli(scale.z), milli(v.x), milli(v.y), milli(v.z))
        if (z == -1L) return null
        return Vec3(fromMilli(unpackHigh(packed)), fromMilli(unpackLow(packed)), fromMilli(z))
    }

    @JvmStatic
    external fun mulDiagonal(sx: Long, sy: Long, sz: Long, x: Long, y: Long, z: Long): Long

    @JvmStatic
    external fun mulDiagonalZ(sx: Long, sy: Long, sz: Long, x: Long, y: Long, z: Long): Long

    /**
     * [v] rotated by [angleRad] radians about +Z, via
     * `math.Mat3.from_rotation_z`. Returns null on a non-finite component.
     */
    @JvmStatic
    fun rotateZ(angleRad: Float, v: Vec3): Vec3? {
        val packed = rotateZ(milli(angleRad), milli(v.x), milli(v.y), milli(v.z))
        if (packed == -1L) return null
        val z = rotateZZ(milli(angleRad), milli(v.x), milli(v.y), milli(v.z))
        if (z == -1L) return null
        return Vec3(fromMilli(unpackHigh(packed)), fromMilli(unpackLow(packed)), fromMilli(z))
    }

    @JvmStatic
    external fun rotateZ(angle: Long, x: Long, y: Long, z: Long): Long

    @JvmStatic
    external fun rotateZZ(angle: Long, x: Long, y: Long, z: Long): Long

    /**
     * [v] rotated by [angleRad] radians about +Y, via
     * `math.Mat3.from_rotation_y`. Returns null on a non-finite component.
     */
    @JvmStatic
    fun rotateY(angleRad: Float, v: Vec3): Vec3? {
        val packed = rotateY(milli(angleRad), milli(v.x), milli(v.y), milli(v.z))
        if (packed == -1L) return null
        val z = rotateYZ(milli(angleRad), milli(v.x), milli(v.y), milli(v.z))
        if (z == -1L) return null
        return Vec3(fromMilli(unpackHigh(packed)), fromMilli(unpackLow(packed)), fromMilli(z))
    }

    @JvmStatic
    external fun rotateY(angle: Long, x: Long, y: Long, z: Long): Long

    @JvmStatic
    external fun rotateYZ(angle: Long, x: Long, y: Long, z: Long): Long

    /**
     * `"x_milli,y_milli,z_milli"` for [v] rotated by [angleRad] about +Z,
     * or null when any component is non-finite. For display/debugging;
     * numeric callers use [rotateZ].
     */
    @JvmStatic
    fun describeRotateZ(angleRad: Float, v: Vec3): String? =
        describeRotateZ(milli(angleRad), milli(v.x), milli(v.y), milli(v.z))

    @JvmStatic
    external fun describeRotateZ(angle: Long, x: Long, y: Long, z: Long): String?

    private fun unpackHigh(packed: Long): Long = packed shr 32

    private fun unpackLow(packed: Long): Long {
        val v = packed and 0xFFFF_FFFFL
        return if (v > 0x7FFF_FFFFL) v - 0x1_0000_0000L else v
    }
}

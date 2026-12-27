package ph.quisto.bloodlib.jni

/**
 * Documentation of the `jbyteArray` marshalling contract used by the
 * native modules in this family.
 *
 * A `ByteArray` parameter arrives in Blood as a `jbyteArray` handle, not
 * as a `(ptr, size_t)` slice. Modules that take bytes therefore declare
 * their export with a `u64` handle parameter and unmarshal the array
 * through a local `JniCall` vtable service (`GetArrayLength` slot 171,
 * `GetByteArrayRegion` slot 200). Upstream `pkg/jni` cannot be used:
 * `blood check` refuses the fetched package because its `from_raw`
 * helpers need `std.Unsafe`, which an external dependency may never
 * hold. The two calls are reimplemented inside each native package,
 * where `ffi` admits `std.Unsafe` and `@indirect`.
 *
 * This file exists to make the contract discoverable from the Kotlin
 * side. The implementation lives in Blood, next to each export.
 */
object JniBytes {
    /** Vtable slot for `GetArrayLength`. */
    const val SLOT_GET_ARRAY_LENGTH: Int = 171

    /** Vtable slot for `GetByteArrayRegion`. */
    const val SLOT_GET_BYTE_ARRAY_REGION: Int = 200

    /** Defensive cap for unmarshalled arrays, in bytes. */
    const val MAX_ARRAY_BYTES: Int = 1_048_576
}

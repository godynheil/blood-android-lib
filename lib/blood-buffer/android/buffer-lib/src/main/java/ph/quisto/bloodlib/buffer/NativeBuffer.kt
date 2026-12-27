package ph.quisto.bloodlib.buffer

import java.nio.ByteBuffer

/**
 * Direct buffers for Blood native calls.
 *
 * A `ByteArray` arrives in Blood as a `jbyteArray` handle, not a
 * `(ptr, size_t)` slice, so native modules unmarshal it through the JNI
 * vtable. When Kotlin already holds a direct buffer, it can be handed
 * over without a copy: the buffer's address is a real native address.
 *
 * This module is Kotlin only. It does not call into native code; it
 * prepares the buffers native modules expect.
 */
object NativeBuffer {

    /** Defensive cap for unmarshalled arrays, in bytes. */
    const val MAX_ARRAY_BYTES: Int = 1_048_576

    /**
     * Copies [bytes] into a direct buffer, flipped and ready to read.
     * The native side sees a real address, not a handle.
     */
    @JvmStatic
    fun toDirect(bytes: ByteArray): ByteBuffer {
        require(bytes.size <= MAX_ARRAY_BYTES) {
            "byte array of ${bytes.size} bytes exceeds the $MAX_ARRAY_BYTES cap"
        }
        val buffer = ByteBuffer.allocateDirect(bytes.size)
        buffer.put(bytes)
        buffer.flip()
        return buffer
    }

    /** Allocates a zero-filled direct buffer of [size] bytes. */
    @JvmStatic
    fun allocate(size: Int): ByteBuffer {
        require(size in 0..MAX_ARRAY_BYTES) {
            "size $size is outside 0..$MAX_ARRAY_BYTES"
        }
        return ByteBuffer.allocateDirect(size)
    }

    /** Reads [length] bytes from a direct buffer at [offset] into a new array. */
    @JvmStatic
    fun read(buffer: ByteBuffer, offset: Int, length: Int): ByteArray {
        require(buffer.isDirect) { "buffer must be direct" }
        require(offset >= 0 && length >= 0 && offset + length <= buffer.capacity()) {
            "offset $offset + length $length exceeds capacity ${buffer.capacity()}"
        }
        val out = ByteArray(length)
        val duplicate = buffer.duplicate()
        duplicate.position(offset)
        duplicate.get(out)
        return out
    }

    /** True if [buffer] is a direct buffer backed by native memory. */
    @JvmStatic
    fun isDirect(buffer: ByteBuffer): Boolean = buffer.isDirect
}

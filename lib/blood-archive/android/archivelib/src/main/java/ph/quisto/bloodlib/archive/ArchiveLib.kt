package ph.quisto.bloodlib.archive

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood archive library (libarchive.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `archive.blood`, backed by upstream `zip` and
 * `tar`. A `ByteArray` arrives as a `jbyteArray` handle, so the exports
 * unmarshal it through a local JNI vtable service; string results come
 * back as `jstring` handles and byte results as `jbyteArray` handles.
 *
 * Nothing here touches the filesystem: an archive is read from memory
 * and at most one entry's bytes are returned. Invalid input, a missing
 * entry, or an archive over the safety limits returns `null`; it never
 * traps.
 *
 * Limits (enforced natively): input at most 1 MiB, at most 1024
 * entries, one entry's uncompressed bytes at most 1 MiB, aggregate
 * declared ZIP sizes at most 4 MiB. TAR paths are validated with
 * `tar.Options.extract()` — absolute paths, `..` components, backslashes
 * and duplicate paths are refused, as are writes through symlink
 * ancestors. ZIP decodes verify size and CRC-32.
 */
object ArchiveLib {

    init {
        BloodCore.loadNative("archive")
    }

    /**
     * Lists a ZIP archive's entry paths, one per line, in
     * central-directory order, or `null` when the input is not a valid
     * archive or exceeds the safety limits.
     */
    @JvmStatic
    external fun zipList(data: ByteArray): String?

    /**
     * Reads one ZIP entry's bytes by exact path, or `null` when the
     * archive is invalid, the entry is missing, or it exceeds the
     * limits. Size and CRC-32 are verified before the bytes return.
     * The path arrives as a `ByteArray` for the same C-ABI reason as
     * the archive; use [zipEntryBytesText] for a Kotlin `String`.
     */
    @JvmStatic
    external fun zipEntryBytes(data: ByteArray, path: ByteArray): ByteArray?

    /** Convenience: read one ZIP entry by a Kotlin `String` path. */
    @JvmStatic
    fun zipEntryBytesText(data: ByteArray, path: String): ByteArray? =
        zipEntryBytes(data, path.toByteArray(Charsets.UTF_8))

    /**
     * Lists a TAR archive's entry paths, one per line, in archive
     * order, or `null` when the input is not a valid archive, contains
     * an unsafe path, or exceeds the limits.
     */
    @JvmStatic
    external fun tarList(data: ByteArray): String?

    /**
     * Reads one regular-file TAR entry's bytes by exact path, or `null`
     * when the archive is invalid, the entry is missing or not a
     * regular file, or it exceeds the limits. Every path in the archive
     * is validated before the named entry is returned. The path arrives
     * as a `ByteArray` for the same C-ABI reason; use
     * [tarEntryBytesText] for a Kotlin `String`.
     */
    @JvmStatic
    external fun tarEntryBytes(data: ByteArray, path: ByteArray): ByteArray?

    /** Convenience: read one TAR entry by a Kotlin `String` path. */
    @JvmStatic
    fun tarEntryBytesText(data: ByteArray, path: String): ByteArray? =
        tarEntryBytes(data, path.toByteArray(Charsets.UTF_8))
}

package ph.quisto.bloodlib.csv

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood CSV library (libcsv.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `csv.blood` in this directory's parent, backed by
 * upstream `pkg/csv`. A `ByteArray` arrives as a `jbyteArray` handle, so
 * the exports unmarshal it through a local JNI vtable service; results
 * that are strings come back as `jstring` handles, which the JVM converts
 * to Kotlin `String` automatically.
 *
 * Malformed input returns `-1` from the numeric methods and `null` from
 * the string ones. It never traps.
 */
object CsvLib {

    init {
        BloodCore.loadNative("csv")
    }

    /**
     * Counts records in CSV [input]. A quoted newline is not a record
     * break; empty input is `0`. Returns `-1` on malformed input.
     */
    // The export is Java_ph_quisto_bloodlib_csv_CsvLib_countRows, so the
    // external method must carry that exact name.
    @JvmStatic
    external fun countRows(input: ByteArray): Long

    /**
     * Counts the fields of the first record of CSV [input]. Returns `-1`
     * when there is no first record or the input is malformed.
     */
    @JvmStatic
    external fun firstRowFieldCount(input: ByteArray): Long

    /**
     * Reads cell `row`/`column` (both zero-based) as a decoded string,
     * collapsing `""` escapes. Returns `null` when the row or column is
     * out of range, the cell is not valid UTF-8, or the input is
     * malformed.
     */
    @JvmStatic
    external fun readCell(input: ByteArray, row: Long, column: Long): String?

    /**
     * Transcodes TSV (tab delimiter) [input] to RFC 4180 CSV. Returns
     * `null` on malformed input or when the result is not valid UTF-8.
     */
    @JvmStatic
    external fun tsvToCsv(input: ByteArray): String?

    /** Convenience: count rows of a Kotlin string. */
    @JvmStatic
    fun countRowsText(input: String): Long = countRows(input.toByteArray(Charsets.UTF_8))

    /** Convenience: first-row field count of a Kotlin string. */
    @JvmStatic
    fun firstRowFieldCountText(input: String): Long =
        firstRowFieldCount(input.toByteArray(Charsets.UTF_8))

    /** Convenience: read a cell from a Kotlin string. */
    @JvmStatic
    fun readCellText(input: String, row: Long, column: Long): String? =
        readCell(input.toByteArray(Charsets.UTF_8), row, column)

    /** Convenience: transcode TSV from a Kotlin string. */
    @JvmStatic
    fun tsvToCsvText(input: String): String? = tsvToCsv(input.toByteArray(Charsets.UTF_8))
}

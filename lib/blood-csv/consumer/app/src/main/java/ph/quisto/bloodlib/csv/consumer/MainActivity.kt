package ph.quisto.bloodlib.csv.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.csv.CsvLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val data = "id,name,note\n42,Ada,\"said \"\"hi\"\"\"\n7,Bob,plain\n"
        val rows = CsvLib.countRowsText(data)
        val width = CsvLib.firstRowFieldCountText(data)
        val name = CsvLib.readCellText(data, 1, 1)
        val bad = CsvLib.countRowsText("\"unclosed")
        val transcoded = CsvLib.tsvToCsvText("id\tname\n42\tAda\n7\tBob\n")
        val result = """
            rows: $rows
            first row fields: $width
            cell(1,1): $name
            bad input: $bad
            tsv to csv: $transcoded
        """.trimIndent()
        BloodTestLayout.show(this, "blood-csv", result)
    }
}

package ph.quisto.bloodlib.pdf.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.pdf.PdfLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // Small generated PDF with a classic xref table, one page, and
        // a "Hello / World" content stream, built the same way the
        // upstream pkg/pdf tests build their fixture.
        val pdf = buildSamplePdf()
        val count = PdfLib.pageCount(pdf)
        val text = PdfLib.extractText(pdf)
        val pageText = PdfLib.extractPageText(pdf, 1)
        val valid = PdfLib.validate(pdf)
        val bad = PdfLib.pageCount("not a pdf".toByteArray(Charsets.UTF_8))
        val badText = PdfLib.extractText("not a pdf".toByteArray(Charsets.UTF_8))
        val result = """
            pages: $count
            text: $text
            page 1: $pageText
            validate: $valid
            bad pages: $bad
            bad text: $badText
        """.trimIndent()
        BloodTestLayout.show(this, "blood-pdf", result)
    }

    private fun buildSamplePdf(): ByteArray {
        val out = StringBuilder()
        out.append("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        val objects = listOf(
            "<< /Type /Catalog /Pages 2 0 R >>",
            "<< /Type /Pages /Count 1 /MediaBox [0 0 612 792] /Kids [3 0 R] >>",
            "<< /Type /Page /Parent 2 0 R /Contents 4 0 R >>",
            "<< /Length 46 >>\nstream\nBT /F1 12 Tf (Hello) Tj 0 -14 Td (World) Tj ET\nendstream",
        )
        objects.forEachIndexed { i, body ->
            offsets.add(out.length)
            out.append(i + 1).append(" 0 obj\n").append(body).append("\nendobj\n")
        }
        val xrefOff = out.length
        val size = offsets.size
        out.append("xref\n0 $size\n0000000000 65535 f \n")
        for (i in 1 until size) {
            out.append(offsets[i].toString().padStart(10, '0'))
                .append(" 00000 n \n")
        }
        out.append("trailer\n<< /Size $size /Root 1 0 R >>\nstartxref\n$xrefOff\n%%EOF\n")
        return out.toString().toByteArray(Charsets.US_ASCII)
    }
}

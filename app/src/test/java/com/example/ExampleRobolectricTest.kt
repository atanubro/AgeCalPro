package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.CalculatorModuleType
import com.example.export.ExportManager
import com.example.export.PdfReportData
import com.example.export.ReportSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name resource matches AgeCalc Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AgeCalc Pro", context.getString(R.string.app_name))
        assertEquals("Calculate Age with Accuracy", context.getString(R.string.app_tagline))
    }

    @Test
    fun `pdf export generates valid PDF binary with header`() {
        val out = ByteArrayOutputStream()
        val report = PdfReportData(
            reportTitle = "Exact Age Calculation Report",
            subtitle = "Prepared for Test User",
            highlightHeadline = "48 Years, 3 Months, 25 Days",
            rows = listOf(
                ReportSection("Date of Birth", "15/08/1978 (Tuesday)"),
                ReportSection("Calculated Age At", "10/12/2026"),
                ReportSection("Total Elapsed Days", "17,649 days")
            )
        )
        ExportManager.writePdfReport(report, out)
        val bytes = out.toByteArray()
        assertTrue("PDF byte stream should be non-empty", bytes.size > 200)
        val header = String(bytes, 0, 5, Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }

    @Test
    fun `csv export includes UTF-8 BOM and properly escapes commas and quotes`() {
        val entries = listOf(
            CalculationHistoryEntity(
                id = 1L,
                moduleType = CalculatorModuleType.AGE.name,
                title = "आयु कैलकुलेटर, \"Test\"",
                summaryLine = "48 Years, 3 Months, 25 Days",
                detailReport = "Line 1\nLine 2",
                inputPayload = "dob=15/08/1978",
                createdAtMillis = 1_700_000_000_000L
            )
        )
        val csv = ExportManager.buildHistoryCsv(entries)
        assertTrue("CSV must start with UTF-8 BOM for multilingual Excel support", csv.startsWith("\uFEFF"))
        assertTrue("CSV must contain header row", csv.contains("ID,Timestamp,Module,Title,Summary,Details"))
        assertTrue("CSV must escape inner quotes", csv.contains("\"आयु कैलकुलेटर, \"\"Test\"\"\""))
    }
}

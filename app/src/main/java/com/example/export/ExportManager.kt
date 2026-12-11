package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.CalculationHistoryEntity
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReportSection(
    val label: String,
    val value: String
)

data class PdfReportData(
    val reportTitle: String,
    val subtitle: String,
    val highlightHeadline: String,
    val rows: List<ReportSection>,
    val footerNote: String = "AgeCalc Pro – Age & Date Calculator | Calculate Age with Accuracy | 100% Offline"
)

object ExportManager {

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points

    /**
     * Renders a branded PDF calculation report to the given [OutputStream].
     */
    fun writePdfReport(report: PdfReportData, outputStream: OutputStream) {
        val document = PdfDocument()
        val margin = 40f
        val contentWidth = PAGE_WIDTH - margin * 2

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(10, 42, 74) }
        val tealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 137, 138) }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(236, 247, 247) }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 228, 236)
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 232, 232)
            textSize = 11f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(10, 42, 74)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 105, 108)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(74, 92, 110)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 32, 49)
            textSize = 11.5f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 126, 142)
            textSize = 9.5f
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // Top Navy Header Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, navyPaint)
        canvas.drawRect(0f, 96f, PAGE_WIDTH.toFloat(), 102f, tealPaint)
        canvas.drawText("AgeCalc Pro – Age & Date Calculator", margin, 44f, titlePaint)
        val generatedOn = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
        canvas.drawText("Calculate Age with Accuracy  •  Generated: $generatedOn", margin, 68f, subtitlePaint)

        var y = 132f
        canvas.drawText(report.reportTitle, margin, y, sectionTitlePaint)
        y += 18f
        if (report.subtitle.isNotBlank()) {
            canvas.drawText(report.subtitle, margin, y, labelPaint)
            y += 18f
        }

        // Highlight summary card
        val cardRect = RectF(margin, y, PAGE_WIDTH - margin, y + 48f)
        canvas.drawRoundRect(cardRect, 10f, 10f, cardBgPaint)
        canvas.drawText(report.highlightHeadline, margin + 16f, y + 30f, headlinePaint)
        y += 72f

        for (row in report.rows) {
            val wrappedValue = wrapText(row.value, valuePaint, contentWidth - 190f)
            val rowHeight = maxOf(24f, wrappedValue.size * 15f + 10f)

            if (y + rowHeight > PAGE_HEIGHT - 60f) {
                canvas.drawText(report.footerNote, margin, PAGE_HEIGHT - 24f, footerPaint)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }

            canvas.drawText(row.label, margin, y + 14f, labelPaint)
            var lineY = y + 14f
            for (line in wrappedValue) {
                canvas.drawText(line, margin + 190f, lineY, valuePaint)
                lineY += 15f
            }
            y += rowHeight
            canvas.drawLine(margin, y, PAGE_WIDTH - margin, y, dividerPaint)
            y += 6f
        }

        canvas.drawText(report.footerNote, margin, PAGE_HEIGHT - 24f, footerPaint)
        document.finishPage(page)

        try {
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val result = mutableListOf<String>()
        for (paragraph in text.split('\n')) {
            if (paint.measureText(paragraph) <= maxWidth) {
                result.add(paragraph)
            } else {
                val words = paragraph.split(' ')
                var current = StringBuilder()
                for (word in words) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = StringBuilder(candidate)
                    } else {
                        if (current.isNotEmpty()) result.add(current.toString())
                        current = StringBuilder(word)
                    }
                }
                if (current.isNotEmpty()) result.add(current.toString())
            }
        }
        return result
    }

    /**
     * Generates a UTF-8 (with BOM for Excel compatibility) RFC-4180 CSV string for history records.
     */
    fun buildHistoryCsv(entries: List<CalculationHistoryEntity>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for multilingual scripts in Excel
        sb.appendLine("ID,Timestamp,Module,Title,Summary,Details")
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
        for (entry in entries) {
            val ts = dateFormat.format(Date(entry.createdAtMillis))
            sb.append(csvEscape(entry.id.toString())).append(',')
            sb.append(csvEscape(ts)).append(',')
            sb.append(csvEscape(entry.moduleType)).append(',')
            sb.append(csvEscape(entry.title)).append(',')
            sb.append(csvEscape(entry.summaryLine)).append(',')
            sb.append(csvEscape(entry.detailReport.replace('\n', ' '))).appendLine()
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun exportPdfToCacheAndShare(context: Context, report: PdfReportData, filePrefix: String): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safePrefix = filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        val file = File(exportDir, "${safePrefix}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            writePdfReport(report, out)
        }
        shareFile(context, file, "application/pdf", report.reportTitle)
        return file
    }

    fun exportCsvToCacheAndShare(context: Context, entries: List<CalculationHistoryEntity>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "AgeCalcPro_History_${System.currentTimeMillis()}.csv")
        val csvContent = buildHistoryCsv(entries)
        file.writeText(csvContent, Charsets.UTF_8)
        shareFile(context, file, "text/csv", "AgeCalc Pro Calculation History")
        return file
    }

    fun writePdfToUri(context: Context, uri: Uri, report: PdfReportData) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writePdfReport(report, out)
        }
    }

    fun writeCsvToUri(context: Context, uri: Uri, entries: List<CalculationHistoryEntity>) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(buildHistoryCsv(entries).toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun sharePlainText(context: Context, subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

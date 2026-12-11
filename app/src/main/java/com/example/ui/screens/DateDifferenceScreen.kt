package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.DateDifferenceResult
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.export.ExportManager
import com.example.export.PdfReportData
import com.example.export.ReportSection
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DateInputField
import com.example.ui.components.DetailMetricRow
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PrimaryCalcActionBar
import com.example.ui.components.ResultExportActionBar
import com.example.ui.components.SectionCard
import com.example.ui.components.StatHighlightTile
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatNumber

@Composable
fun DateDifferenceScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var startText by remember { mutableStateOf(prefillPayload["start"] ?: "") }
    var endText by remember {
        mutableStateOf(prefillPayload["end"] ?: GregorianDate.today().formatDdMmYyyy())
    }
    var includeEndDate by remember {
        mutableStateOf(prefillPayload["includeEnd"]?.toBooleanStrictOrNull() ?: false)
    }
    var startError by remember { mutableStateOf<String?>(null) }
    var endError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<DateDifferenceResult?>(null) }

    fun calculate(saveToHistory: Boolean) {
        startError = null
        endError = null
        val sParsed = GregorianDate.parseDdMmYyyy(startText)
        val eParsed = GregorianDate.parseDdMmYyyy(endText)

        if (sParsed is DateParseResult.Invalid) startError = strings.parseErrorText(sParsed.error)
        if (eParsed is DateParseResult.Invalid) endError = strings.parseErrorText(eParsed.error)
        if (sParsed !is DateParseResult.Valid || eParsed !is DateParseResult.Valid) {
            result = null
            return
        }

        val r = AgeCalculators.calculateDateDifference(sParsed.date, eParsed.date, includeEndDate)
        result = r
        if (saveToHistory) {
            val summary = "${r.years} ${strings.years}, ${r.months} ${strings.months}, ${r.weeksRemainder} ${strings.weeks}, ${r.daysRemainderAfterWeeks} ${strings.days}"
            val plain = buildDateDiffReport(r, strings)
            onSaveHistory(
                strings.modDateDifference,
                summary,
                plain,
                mapOf(
                    "start" to r.startDate.formatDdMmYyyy(),
                    "end" to r.endDate.formatDdMmYyyy(),
                    "includeEnd" to r.includeEndDate.toString()
                ),
                editHistoryId
            )
        }
    }

    LaunchedEffect(prefillPayload) {
        if (prefillPayload["start"]?.isNotBlank() == true) {
            calculate(saveToHistory = false)
        }
    }

    Scaffold(
        topBar = { ModuleTopBar(title = strings.modDateDifference, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionCard {
                    DateInputField(
                        label = strings.startDate,
                        value = startText,
                        onValueChange = { startText = it; startError = null },
                        errorText = startError,
                        showTodayShortcut = true,
                        testTag = "diff_start_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    DateInputField(
                        label = strings.endDate,
                        value = endText,
                        onValueChange = { endText = it; endError = null },
                        errorText = endError,
                        showTodayShortcut = true,
                        testTag = "diff_end_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (includeEndDate) strings.includeEndDate else strings.excludeEndDate,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Switch(
                            checked = includeEndDate,
                            onCheckedChange = {
                                includeEndDate = it
                                if (result != null) calculate(saveToHistory = false)
                            },
                            modifier = Modifier.testTag("diff_include_end_switch")
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { calculate(saveToHistory = true) },
                        onReset = {
                            startText = ""
                            endText = GregorianDate.today().formatDdMmYyyy()
                            includeEndDate = false
                            startError = null
                            endError = null
                            result = null
                        }
                    )
                }

                AnimatedVisibility(visible = result != null) {
                    result?.let { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionCard {
                                Text(strings.calendarDuration, style = MaterialTheme.typography.titleMedium)
                                if (r.isReversed) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = strings.reversedDatesNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatHighlightTile(r.years.toString(), strings.years, Modifier.weight(1f))
                                    StatHighlightTile(r.months.toString(), strings.months, Modifier.weight(1f))
                                    StatHighlightTile(r.weeksRemainder.toString(), strings.weeks, Modifier.weight(1f))
                                    StatHighlightTile(r.daysRemainderAfterWeeks.toString(), strings.days, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider()
                                DetailMetricRow(
                                    strings.calendarDuration,
                                    "${r.calendarPeriod.years} ${strings.years}, ${r.calendarPeriod.months} ${strings.months}, ${r.calendarPeriod.days} ${strings.days}"
                                )
                                DetailMetricRow(strings.totalCompletedMonths, formatNumber(r.totalMonths))
                                DetailMetricRow(
                                    strings.totalWeeksAndDays,
                                    "${formatNumber(r.totalWeeks)} ${strings.weeks}, ${r.remainingDaysAfterTotalWeeks} ${strings.days}"
                                )
                                DetailMetricRow(
                                    strings.totalDaysLabel,
                                    "${formatNumber(r.totalDays)} ${strings.days}",
                                    highlightValue = true
                                )
                            }

                            val plain = buildDateDiffReport(r, strings)
                            ResultExportActionBar(
                                onCopy = { copyToClipboard(context, strings.modDateDifference, plain, strings.copiedToClipboard) },
                                onShare = { ExportManager.sharePlainText(context, strings.modDateDifference, plain) },
                                onExportPdf = {
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        PdfReportData(
                                            reportTitle = "Date Difference Report",
                                            subtitle = "${r.startDate.formatDdMmYyyy()} to ${r.endDate.formatDdMmYyyy()}",
                                            highlightHeadline = "${r.years} Years, ${r.months} Months, ${r.weeksRemainder} Weeks, ${r.daysRemainderAfterWeeks} Days",
                                            rows = listOf(
                                                ReportSection("Start Date", r.startDate.formatDdMmYyyy()),
                                                ReportSection("End Date", r.endDate.formatDdMmYyyy()),
                                                ReportSection("End Date Mode", if (r.includeEndDate) "Inclusive (+1 day)" else "Exclusive (standard)"),
                                                ReportSection("Exact Calendar Period", "${r.calendarPeriod.years}y ${r.calendarPeriod.months}m ${r.calendarPeriod.days}d"),
                                                ReportSection("Total Completed Months", formatNumber(r.totalMonths)),
                                                ReportSection("Total Weeks & Days", "${formatNumber(r.totalWeeks)} weeks, ${r.remainingDaysAfterTotalWeeks} days"),
                                                ReportSection("Total Days", formatNumber(r.totalDays))
                                            )
                                        ),
                                        "DateDiff"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildDateDiffReport(r: DateDifferenceResult, s: AppStrings): String = buildString {
    appendLine(s.appFullTitle)
    appendLine("${s.modDateDifference}: ${r.startDate.formatDdMmYyyy()} -> ${r.endDate.formatDdMmYyyy()}")
    appendLine("${s.calendarDuration}: ${r.years} ${s.years}, ${r.months} ${s.months}, ${r.weeksRemainder} ${s.weeks}, ${r.daysRemainderAfterWeeks} ${s.days}")
    appendLine("(${r.calendarPeriod.years} ${s.years}, ${r.calendarPeriod.months} ${s.months}, ${r.calendarPeriod.days} ${s.days})")
    appendLine("${s.totalDaysLabel}: ${formatNumber(r.totalDays)} (${if (r.includeEndDate) s.includeEndDate else s.excludeEndDate})")
}

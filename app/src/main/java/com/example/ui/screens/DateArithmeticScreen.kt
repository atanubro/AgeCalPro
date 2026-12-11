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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.DateArithmeticOperation
import com.example.domain.calendar.DateArithmeticResult
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.export.ExportManager
import com.example.export.PdfReportData
import com.example.export.ReportSection
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DateInputField
import com.example.ui.components.DetailMetricRow
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.NumberInputChipField
import com.example.ui.components.PrimaryCalcActionBar
import com.example.ui.components.ResultExportActionBar
import com.example.ui.components.SectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatNumber
import com.example.ui.theme.TabularMonoFamily

@Composable
fun DateArithmeticScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var baseDateText by remember {
        mutableStateOf(prefillPayload["baseDate"] ?: GregorianDate.today().formatDdMmYyyy())
    }
    var operation by remember {
        mutableStateOf(
            if (prefillPayload["op"] == DateArithmeticOperation.SUBTRACT.name) {
                DateArithmeticOperation.SUBTRACT
            } else {
                DateArithmeticOperation.ADD
            }
        )
    }
    var yearsText by remember { mutableStateOf(prefillPayload["y"] ?: "0") }
    var monthsText by remember { mutableStateOf(prefillPayload["m"] ?: "0") }
    var weeksText by remember { mutableStateOf(prefillPayload["w"] ?: "0") }
    var daysText by remember { mutableStateOf(prefillPayload["d"] ?: "0") }

    var dateError by remember { mutableStateOf<String?>(null) }
    var calcError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<DateArithmeticResult?>(null) }

    fun calculate(saveToHistory: Boolean) {
        dateError = null
        calcError = null
        val parsed = GregorianDate.parseDdMmYyyy(baseDateText)
        if (parsed is DateParseResult.Invalid) {
            dateError = strings.parseErrorText(parsed.error)
            result = null
            return
        }
        val base = (parsed as DateParseResult.Valid).date
        val y = yearsText.toIntOrNull() ?: 0
        val m = monthsText.toIntOrNull() ?: 0
        val w = weeksText.toIntOrNull() ?: 0
        val d = daysText.toIntOrNull() ?: 0

        when (val outcome = AgeCalculators.calculateDateArithmetic(base, operation, y, m, w, d)) {
            is CalcOutcome.Failure -> {
                calcError = strings.calculationErrorText(outcome.error)
                result = null
            }
            is CalcOutcome.Success -> {
                val r = outcome.value
                result = r
                if (saveToHistory) {
                    val summary = "${r.resultDate.formatDdMmYyyy()} (${strings.weekdayName(r.resultWeekday)})"
                    onSaveHistory(
                        strings.modDateArithmetic,
                        summary,
                        buildDateArithReport(r, strings),
                        mapOf(
                            "baseDate" to r.baseDate.formatDdMmYyyy(),
                            "op" to r.operation.name,
                            "y" to r.years.toString(),
                            "m" to r.months.toString(),
                            "w" to r.weeks.toString(),
                            "d" to r.days.toString()
                        ),
                        editHistoryId
                    )
                }
            }
        }
    }

    LaunchedEffect(prefillPayload) {
        if (prefillPayload.containsKey("op")) {
            calculate(saveToHistory = false)
        }
    }

    Scaffold(
        topBar = { ModuleTopBar(title = strings.modDateArithmetic, onBack = onBack) }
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
                        label = strings.selectDate,
                        value = baseDateText,
                        onValueChange = { baseDateText = it; dateError = null },
                        errorText = dateError,
                        showTodayShortcut = true,
                        testTag = "arith_base_date"
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = operation == DateArithmeticOperation.ADD,
                            onClick = { operation = DateArithmeticOperation.ADD },
                            label = { Text(strings.add, style = MaterialTheme.typography.titleSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("arith_add_chip")
                        )
                        FilterChip(
                            selected = operation == DateArithmeticOperation.SUBTRACT,
                            onClick = { operation = DateArithmeticOperation.SUBTRACT },
                            label = { Text(strings.subtract, style = MaterialTheme.typography.titleSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("arith_sub_chip")
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputChipField(strings.years, yearsText, { yearsText = it }, Modifier.weight(1f), maxLength = 4, testTag = "arith_y")
                        NumberInputChipField(strings.months, monthsText, { monthsText = it }, Modifier.weight(1f), maxLength = 4, testTag = "arith_m")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputChipField(strings.weeks, weeksText, { weeksText = it }, Modifier.weight(1f), maxLength = 4, testTag = "arith_w")
                        NumberInputChipField(strings.days, daysText, { daysText = it }, Modifier.weight(1f), maxLength = 5, testTag = "arith_d")
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { calculate(saveToHistory = true) },
                        onReset = {
                            baseDateText = GregorianDate.today().formatDdMmYyyy()
                            operation = DateArithmeticOperation.ADD
                            yearsText = "0"; monthsText = "0"; weeksText = "0"; daysText = "0"
                            dateError = null; calcError = null; result = null
                        }
                    )
                }

                calcError?.let { ErrorBanner(it) }

                AnimatedVisibility(visible = result != null) {
                    result?.let { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionCard {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EventAvailable,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.resultDate,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = r.resultDate.formatDdMmYyyy(),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFamily = TabularMonoFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = strings.weekdayName(r.resultWeekday),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider()
                                DetailMetricRow(strings.selectDate, r.baseDate.formatDdMmYyyy())
                                DetailMetricRow(
                                    strings.weekdayLabel,
                                    strings.weekdayName(r.resultWeekday)
                                )
                                DetailMetricRow(
                                    strings.totalDaysShifted,
                                    "${formatNumber(r.totalDaysShifted)} ${strings.days}",
                                    highlightValue = true
                                )
                            }

                            val plain = buildDateArithReport(r, strings)
                            ResultExportActionBar(
                                onCopy = { copyToClipboard(context, strings.modDateArithmetic, plain, strings.copiedToClipboard) },
                                onShare = { ExportManager.sharePlainText(context, strings.modDateArithmetic, plain) },
                                onExportPdf = {
                                    val opLabel = if (r.operation == DateArithmeticOperation.ADD) "Add (+)" else "Subtract (-)"
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        PdfReportData(
                                            reportTitle = "Date Addition & Subtraction Report",
                                            subtitle = "$opLabel ${r.years}y ${r.months}m ${r.weeks}w ${r.days}d",
                                            highlightHeadline = "${r.resultDate.formatDdMmYyyy()} (${strings.weekdayName(r.resultWeekday)})",
                                            rows = listOf(
                                                ReportSection("Base Date", r.baseDate.formatDdMmYyyy()),
                                                ReportSection("Operation", opLabel),
                                                ReportSection("Offset", "${r.years} Years, ${r.months} Months, ${r.weeks} Weeks, ${r.days} Days"),
                                                ReportSection("Resulting Date", r.resultDate.formatDdMmYyyy()),
                                                ReportSection("Weekday", strings.weekdayName(r.resultWeekday)),
                                                ReportSection("Total Days Shifted", "${formatNumber(r.totalDaysShifted)} days")
                                            )
                                        ),
                                        "DateArithmetic"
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

private fun buildDateArithReport(r: DateArithmeticResult, s: AppStrings): String = buildString {
    val sign = if (r.operation == DateArithmeticOperation.ADD) "+" else "-"
    appendLine(s.appFullTitle)
    appendLine(s.modDateArithmetic)
    appendLine("${s.selectDate}: ${r.baseDate.formatDdMmYyyy()}")
    appendLine("$sign ${r.years} ${s.years}, ${r.months} ${s.months}, ${r.weeks} ${s.weeks}, ${r.days} ${s.days}")
    appendLine("${s.resultDate}: ${r.resultDate.formatDdMmYyyy()} (${s.weekdayName(r.resultWeekday)})")
    appendLine("${s.totalDaysShifted}: ${formatNumber(r.totalDaysShifted)} ${s.days}")
}

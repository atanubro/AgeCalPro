package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.CalculatorModuleType
import com.example.data.local.SavedProfileEntity
import com.example.domain.calendar.AgeCalculationResult
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.LeapDayConvention
import com.example.export.ExportManager
import com.example.export.PdfReportData
import com.example.export.ReportSection
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DateInputField
import com.example.ui.components.DetailMetricRow
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PrimaryCalcActionBar
import com.example.ui.components.ProfilePickerDialog
import com.example.ui.components.ResultExportActionBar
import com.example.ui.components.SectionCard
import com.example.ui.components.StatHighlightTile
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatNumber

@Composable
fun AgeCalculatorScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    leapDayConvention: LeapDayConvention,
    profiles: List<SavedProfileEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit,
    onSaveProfile: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var name by remember { mutableStateOf(prefillPayload["name"] ?: "") }
    var dobText by remember { mutableStateOf(prefillPayload["dob"] ?: "") }
    var targetText by remember {
        mutableStateOf(prefillPayload["target"] ?: GregorianDate.today().formatDdMmYyyy())
    }
    var dobError by remember { mutableStateOf<String?>(null) }
    var targetError by remember { mutableStateOf<String?>(null) }
    var calcError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<AgeCalculationResult?>(null) }
    var showProfilePicker by remember { mutableStateOf(false) }

    fun runCalculation(saveToHistory: Boolean) {
        dobError = null
        targetError = null
        calcError = null

        val dobParsed = GregorianDate.parseDdMmYyyy(dobText)
        val targetParsed = GregorianDate.parseDdMmYyyy(targetText)

        if (dobParsed is DateParseResult.Invalid) {
            dobError = strings.parseErrorText(dobParsed.error)
        }
        if (targetParsed is DateParseResult.Invalid) {
            targetError = strings.parseErrorText(targetParsed.error)
        }
        if (dobParsed !is DateParseResult.Valid || targetParsed !is DateParseResult.Valid) {
            result = null
            return
        }

        when (val outcome = AgeCalculators.calculateAge(
            name = name,
            dob = dobParsed.date,
            targetDate = targetParsed.date,
            leapDayConvention = leapDayConvention
        )) {
            is CalcOutcome.Failure -> {
                calcError = strings.calculationErrorText(outcome.error)
                result = null
            }
            is CalcOutcome.Success -> {
                val r = outcome.value
                result = r
                if (saveToHistory) {
                    val summary = "${r.exactAge.years} ${strings.years}, ${r.exactAge.months} ${strings.months}, ${r.exactAge.days} ${strings.days}"
                    val title = if (r.name.isNotBlank()) "${r.name} • ${strings.modAgeCalculator}" else strings.modAgeCalculator
                    val reportText = buildAgePlainTextReport(r, strings)
                    onSaveHistory(
                        title,
                        summary,
                        reportText,
                        mapOf(
                            "name" to r.name,
                            "dob" to r.dob.formatDdMmYyyy(),
                            "target" to r.targetDate.formatDdMmYyyy()
                        ),
                        editHistoryId
                    )
                }
            }
        }
    }

    LaunchedEffect(prefillPayload) {
        if (prefillPayload["dob"]?.isNotBlank() == true) {
            runCalculation(saveToHistory = false)
        }
    }

    Scaffold(
        topBar = {
            ModuleTopBar(
                title = strings.modAgeCalculator,
                onBack = onBack,
                actions = {
                    if (profiles.isNotEmpty()) {
                        IconButton(onClick = { showProfilePicker = true }) {
                            Icon(Icons.Filled.PersonSearch, contentDescription = strings.loadProfile)
                        }
                    }
                }
            )
        }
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
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.nameOptional) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("age_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    DateInputField(
                        label = strings.dateOfBirth,
                        value = dobText,
                        onValueChange = { dobText = it; dobError = null },
                        errorText = dobError,
                        testTag = "age_dob_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    DateInputField(
                        label = strings.calculateAgeAt,
                        value = targetText,
                        onValueChange = { targetText = it; targetError = null },
                        errorText = targetError,
                        showTodayShortcut = true,
                        testTag = "age_target_input"
                    )
                    Spacer(Modifier.height(16.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { runCalculation(saveToHistory = true) },
                        onReset = {
                            name = ""
                            dobText = ""
                            targetText = GregorianDate.today().formatDdMmYyyy()
                            dobError = null
                            targetError = null
                            calcError = null
                            result = null
                        }
                    )
                    if (dobText.isNotBlank() && name.isNotBlank()) {
                        val validDob = (GregorianDate.parseDdMmYyyy(dobText) as? DateParseResult.Valid)?.date
                        if (validDob != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    onSaveProfile(name, validDob.formatIso())
                                    Toast.makeText(context, strings.profileSaved, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.saveProfile)
                            }
                        }
                    }
                }

                calcError?.let { ErrorBanner(it) }

                AnimatedVisibility(
                    visible = result != null,
                    enter = fadeIn() + slideInVertically { it / 6 }
                ) {
                    result?.let { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionCard {
                                Text(
                                    text = if (r.name.isNotBlank()) "${r.name} • ${strings.yourExactAge}" else strings.yourExactAge,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatHighlightTile(
                                        value = r.exactAge.years.toString(),
                                        label = strings.years,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatHighlightTile(
                                        value = r.exactAge.months.toString(),
                                        label = strings.months,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatHighlightTile(
                                        value = r.exactAge.days.toString(),
                                        label = strings.days,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                if (r.isBirthdayOnTargetDate) {
                                    Spacer(Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = strings.happyBirthdayToday,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider()
                                DetailMetricRow(strings.totalCompletedYears, formatNumber(r.totalCompletedYears))
                                DetailMetricRow(strings.totalCompletedMonths, formatNumber(r.totalCompletedMonths))
                                DetailMetricRow(
                                    strings.totalWeeksAndDays,
                                    "${formatNumber(r.totalWeeks)} ${strings.weeks}, ${r.remainingDaysAfterWeeks} ${strings.days}"
                                )
                                DetailMetricRow(strings.totalElapsedDays, "${formatNumber(r.totalDays)} ${strings.days}", highlightValue = true)
                                DetailMetricRow(strings.dayOfBirth, strings.weekdayName(r.dayOfBirth))
                            }

                            // Next Birthday Card
                            SectionCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.nextBirthday, style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(Modifier.height(8.dp))
                                DetailMetricRow(
                                    strings.nextBirthday,
                                    "${r.nextBirthdayDate.formatDdMmYyyy()} (${strings.weekdayName(r.nextBirthdayWeekday)})",
                                    highlightValue = true
                                )
                                DetailMetricRow(
                                    strings.remainingUntilBirthday,
                                    "${r.remainingUntilNextBirthday.months} ${strings.months}, ${r.remainingUntilNextBirthday.days} ${strings.days} (${formatNumber(r.daysUntilNextBirthday)} ${strings.days})"
                                )
                                DetailMetricRow(
                                    strings.ageOnNextBirthday,
                                    "${r.ageOnNextBirthday} ${strings.years}"
                                )
                            }

                            // Date-Based Equivalent Hours, Minutes, Seconds Card
                            SectionCard {
                                Text(
                                    text = strings.dateBasedEquivalentsTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = strings.dateBasedEquivalentsNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                DetailMetricRow(strings.hours, formatNumber(r.equivalentHours))
                                DetailMetricRow(strings.minutes, formatNumber(r.equivalentMinutes))
                                DetailMetricRow(strings.seconds, formatNumber(r.equivalentSeconds))
                            }

                            val plainReport = buildAgePlainTextReport(r, strings)
                            ResultExportActionBar(
                                onCopy = {
                                    copyToClipboard(context, strings.modAgeCalculator, plainReport, strings.copiedToClipboard)
                                },
                                onShare = {
                                    ExportManager.sharePlainText(context, strings.modAgeCalculator, plainReport)
                                },
                                onExportPdf = {
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        buildAgePdfReport(r, strings),
                                        "AgeReport_${r.name.ifBlank { "AgeCalc" }}"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfilePicker) {
        ProfilePickerDialog(
            profiles = profiles,
            onSelect = { profile ->
                name = profile.name
                dobText = GregorianDate.parseIsoOrNull(profile.dobIso)?.formatDdMmYyyy() ?: ""
                showProfilePicker = false
                runCalculation(saveToHistory = false)
            },
            onDismiss = { showProfilePicker = false }
        )
    }
}

private fun buildAgePlainTextReport(r: AgeCalculationResult, s: AppStrings): String = buildString {
    appendLine(s.appFullTitle)
    appendLine("------------------------------")
    if (r.name.isNotBlank()) appendLine("${s.nameOptional}: ${r.name}")
    appendLine("${s.dateOfBirth}: ${r.dob.formatDdMmYyyy()} (${s.weekdayName(r.dayOfBirth)})")
    appendLine("${s.calculateAgeAt}: ${r.targetDate.formatDdMmYyyy()}")
    appendLine("${s.yourExactAge}: ${r.exactAge.years} ${s.years}, ${r.exactAge.months} ${s.months}, ${r.exactAge.days} ${s.days}")
    appendLine("${s.totalCompletedYears}: ${formatNumber(r.totalCompletedYears)}")
    appendLine("${s.totalCompletedMonths}: ${formatNumber(r.totalCompletedMonths)}")
    appendLine("${s.totalWeeksAndDays}: ${formatNumber(r.totalWeeks)} ${s.weeks}, ${r.remainingDaysAfterWeeks} ${s.days}")
    appendLine("${s.totalElapsedDays}: ${formatNumber(r.totalDays)}")
    appendLine("${s.dateBasedEquivalentsTitle}: ${formatNumber(r.equivalentHours)} ${s.hours} | ${formatNumber(r.equivalentMinutes)} ${s.minutes} | ${formatNumber(r.equivalentSeconds)} ${s.seconds}")
    appendLine("(${s.dateBasedEquivalentsNote})")
    appendLine("${s.nextBirthday}: ${r.nextBirthdayDate.formatDdMmYyyy()} (${s.weekdayName(r.nextBirthdayWeekday)})")
    appendLine("${s.remainingUntilBirthday}: ${r.remainingUntilNextBirthday.months} ${s.months}, ${r.remainingUntilNextBirthday.days} ${s.days}")
    appendLine("${s.ageOnNextBirthday}: ${r.ageOnNextBirthday} ${s.years}")
}

private fun buildAgePdfReport(r: AgeCalculationResult, s: AppStrings): PdfReportData {
    val rows = buildList {
        if (r.name.isNotBlank()) add(ReportSection("Name", r.name))
        add(ReportSection("Date of Birth", "${r.dob.formatDdMmYyyy()} (${s.weekdayName(r.dayOfBirth)})"))
        add(ReportSection("Calculated Age At", r.targetDate.formatDdMmYyyy()))
        add(ReportSection("Total Completed Years", formatNumber(r.totalCompletedYears)))
        add(ReportSection("Total Completed Months", formatNumber(r.totalCompletedMonths)))
        add(ReportSection("Total Weeks & Days", "${formatNumber(r.totalWeeks)} weeks, ${r.remainingDaysAfterWeeks} days"))
        add(ReportSection("Total Elapsed Days", "${formatNumber(r.totalDays)} days"))
        add(ReportSection("Date-Based Hours*", formatNumber(r.equivalentHours)))
        add(ReportSection("Date-Based Minutes*", formatNumber(r.equivalentMinutes)))
        add(ReportSection("Date-Based Seconds*", formatNumber(r.equivalentSeconds)))
        add(ReportSection("Next Birthday", "${r.nextBirthdayDate.formatDdMmYyyy()} (${s.weekdayName(r.nextBirthdayWeekday)})"))
        add(ReportSection("Time Until Birthday", "${r.remainingUntilNextBirthday.months} months, ${r.remainingUntilNextBirthday.days} days (${formatNumber(r.daysUntilNextBirthday)} days)"))
        add(ReportSection("Age on Next Birthday", "${r.ageOnNextBirthday} years"))
        add(ReportSection("*Note", "Hours, minutes and seconds are calendar date-based equivalents (birth time unavailable)."))
    }
    return PdfReportData(
        reportTitle = "Exact Age Calculation Report",
        subtitle = if (r.name.isNotBlank()) "Prepared for ${r.name}" else "Gregorian Calendar Calculation",
        highlightHeadline = "${r.exactAge.years} Years, ${r.exactAge.months} Months, ${r.exactAge.days} Days",
        rows = rows
    )
}

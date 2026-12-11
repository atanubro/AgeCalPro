package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedProfileEntity
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.CalendarPeriod
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.EligibilityResult
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.IneligibilityReason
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
import com.example.ui.components.ProfilePickerDialog
import com.example.ui.components.ResultExportActionBar
import com.example.ui.components.SectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.EligibleGreen
import com.example.ui.theme.EligibleGreenBgDark
import com.example.ui.theme.EligibleGreenBgLight
import com.example.ui.theme.IneligibleRed
import com.example.ui.theme.IneligibleRedBgDark
import com.example.ui.theme.IneligibleRedBgLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgeEligibilityScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    profiles: List<SavedProfileEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f

    var dobText by remember { mutableStateOf(prefillPayload["dob"] ?: "") }
    var cutOffText by remember {
        mutableStateOf(prefillPayload["cutoff"] ?: GregorianDate.today().formatDdMmYyyy())
    }
    var minYears by remember { mutableStateOf(prefillPayload["minY"] ?: "18") }
    var minMonths by remember { mutableStateOf(prefillPayload["minM"] ?: "0") }
    var minDays by remember { mutableStateOf(prefillPayload["minD"] ?: "0") }

    var maxYears by remember { mutableStateOf(prefillPayload["maxY"] ?: "40") }
    var maxMonths by remember { mutableStateOf(prefillPayload["maxM"] ?: "0") }
    var maxDays by remember { mutableStateOf(prefillPayload["maxD"] ?: "0") }

    var relaxYears by remember { mutableStateOf(prefillPayload["relY"] ?: "0") }
    var relaxMonths by remember { mutableStateOf(prefillPayload["relM"] ?: "0") }
    var relaxDays by remember { mutableStateOf(prefillPayload["relD"] ?: "0") }

    var dobError by remember { mutableStateOf<String?>(null) }
    var cutOffError by remember { mutableStateOf<String?>(null) }
    var calcError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<EligibilityResult?>(null) }
    var showProfilePicker by remember { mutableStateOf(false) }

    fun calculate(saveToHistory: Boolean) {
        dobError = null
        cutOffError = null
        calcError = null

        val dobParsed = GregorianDate.parseDdMmYyyy(dobText)
        val cutParsed = GregorianDate.parseDdMmYyyy(cutOffText)
        if (dobParsed is DateParseResult.Invalid) dobError = strings.parseErrorText(dobParsed.error)
        if (cutParsed is DateParseResult.Invalid) cutOffError = strings.parseErrorText(cutParsed.error)
        if (dobParsed !is DateParseResult.Valid || cutParsed !is DateParseResult.Valid) {
            result = null
            return
        }

        val minP = CalendarPeriod(
            minYears.toIntOrNull() ?: 0,
            minMonths.toIntOrNull() ?: 0,
            minDays.toIntOrNull() ?: 0
        )
        val maxP = CalendarPeriod(
            maxYears.toIntOrNull() ?: 0,
            maxMonths.toIntOrNull() ?: 0,
            maxDays.toIntOrNull() ?: 0
        )
        val relP = CalendarPeriod(
            relaxYears.toIntOrNull() ?: 0,
            relaxMonths.toIntOrNull() ?: 0,
            relaxDays.toIntOrNull() ?: 0
        )

        when (val outcome = AgeCalculators.calculateEligibility(
            dob = dobParsed.date,
            cutOffDate = cutParsed.date,
            minAge = minP,
            maxAge = maxP,
            relaxation = relP
        )) {
            is CalcOutcome.Failure -> {
                calcError = strings.calculationErrorText(outcome.error)
                result = null
            }
            is CalcOutcome.Success -> {
                val r = outcome.value
                result = r
                if (saveToHistory) {
                    val status = if (r.isEligible) strings.eligible else strings.notEligible
                    val summary = "$status • ${formatPeriod(r.actualAge, strings)}"
                    onSaveHistory(
                        strings.modAgeEligibility,
                        summary,
                        buildEligibilityPlainReport(r, strings),
                        mapOf(
                            "dob" to r.dob.formatDdMmYyyy(),
                            "cutoff" to r.cutOffDate.formatDdMmYyyy(),
                            "minY" to minP.years.toString(),
                            "minM" to minP.months.toString(),
                            "minD" to minP.days.toString(),
                            "maxY" to maxP.years.toString(),
                            "maxM" to maxP.months.toString(),
                            "maxD" to maxP.days.toString(),
                            "relY" to relP.years.toString(),
                            "relM" to relP.months.toString(),
                            "relD" to relP.days.toString()
                        ),
                        editHistoryId
                    )
                }
            }
        }
    }

    LaunchedEffect(prefillPayload) {
        if (prefillPayload["dob"]?.isNotBlank() == true) {
            calculate(saveToHistory = false)
        }
    }

    Scaffold(
        topBar = {
            ModuleTopBar(
                title = strings.modAgeEligibility,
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
                    DateInputField(
                        label = strings.dateOfBirth,
                        value = dobText,
                        onValueChange = { dobText = it; dobError = null },
                        errorText = dobError,
                        testTag = "elig_dob_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    DateInputField(
                        label = strings.cutOffDate,
                        value = cutOffText,
                        onValueChange = { cutOffText = it; cutOffError = null },
                        errorText = cutOffError,
                        showTodayShortcut = true,
                        testTag = "elig_cutoff_input"
                    )
                    Spacer(Modifier.height(14.dp))

                    // Min Age Limit (Y/M/D)
                    Text(strings.minimumAgeLimit, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputChipField(strings.years, minYears, { minYears = it }, Modifier.weight(1f), testTag = "elig_min_y")
                        NumberInputChipField(strings.months, minMonths, { minMonths = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_min_m")
                        NumberInputChipField(strings.days, minDays, { minDays = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_min_d")
                    }

                    Spacer(Modifier.height(12.dp))
                    // Max Age Limit (Y/M/D)
                    Text(strings.maximumAgeLimit, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputChipField(strings.years, maxYears, { maxYears = it }, Modifier.weight(1f), testTag = "elig_max_y")
                        NumberInputChipField(strings.months, maxMonths, { maxMonths = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_max_m")
                        NumberInputChipField(strings.days, maxDays, { maxDays = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_max_d")
                    }

                    Spacer(Modifier.height(12.dp))
                    // Age Relaxation (Y/M/D) + Quick Indian Govt Exam Presets
                    Text(strings.ageRelaxation, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val presets = listOf(
                            strings.presetGeneral to 0,
                            strings.presetObc to 3,
                            strings.presetScSt to 5,
                            strings.presetPwbd to 10
                        )
                        presets.forEach { (label, yrs) ->
                            FilterChip(
                                selected = relaxYears == yrs.toString() && (relaxMonths == "0" || relaxMonths.isEmpty()) && (relaxDays == "0" || relaxDays.isEmpty()),
                                onClick = {
                                    relaxYears = yrs.toString()
                                    relaxMonths = "0"
                                    relaxDays = "0"
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputChipField(strings.years, relaxYears, { relaxYears = it }, Modifier.weight(1f), testTag = "elig_rel_y")
                        NumberInputChipField(strings.months, relaxMonths, { relaxMonths = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_rel_m")
                        NumberInputChipField(strings.days, relaxDays, { relaxDays = it }, Modifier.weight(1f), maxLength = 2, testTag = "elig_rel_d")
                    }

                    Spacer(Modifier.height(16.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { calculate(saveToHistory = true) },
                        onReset = {
                            dobText = ""
                            cutOffText = GregorianDate.today().formatDdMmYyyy()
                            minYears = "18"; minMonths = "0"; minDays = "0"
                            maxYears = "40"; maxMonths = "0"; maxDays = "0"
                            relaxYears = "0"; relaxMonths = "0"; relaxDays = "0"
                            dobError = null; cutOffError = null; calcError = null; result = null
                        }
                    )
                }

                calcError?.let { ErrorBanner(it) }

                AnimatedVisibility(visible = result != null) {
                    result?.let { r ->
                        val bannerBg = when {
                            r.isEligible && isDark -> EligibleGreenBgDark
                            r.isEligible -> EligibleGreenBgLight
                            isDark -> IneligibleRedBgDark
                            else -> IneligibleRedBgLight
                        }
                        val bannerFg = if (r.isEligible) EligibleGreen else IneligibleRed

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionCard {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bannerBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("eligibility_status_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (r.isEligible) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                            contentDescription = null,
                                            tint = bannerFg,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = if (r.isEligible) strings.eligible else strings.notEligible,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = bannerFg
                                            )
                                            val reasonLine = when (r.ineligibilityReason) {
                                                IneligibilityReason.NONE -> strings.reasonEligible
                                                IneligibilityReason.UNDERAGE -> "${strings.reasonUnderage} ${formatPeriod(r.variancePeriod, strings)}"
                                                IneligibilityReason.OVERAGE -> "${strings.reasonOverage} ${formatPeriod(r.variancePeriod, strings)}"
                                            }
                                            Text(
                                                text = reasonLine,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider()
                                DetailMetricRow(strings.actualAgeOnCutoff, formatPeriod(r.actualAge, strings), highlightValue = true)
                                DetailMetricRow(strings.minimumAgeLimit, formatPeriod(r.minAge, strings))
                                DetailMetricRow(strings.applicableMaxAge, formatPeriod(r.applicableMaxAge, strings))
                                DetailMetricRow(
                                    strings.permissibleDobRange,
                                    "${r.permissibleDobFrom.formatDdMmYyyy()} – ${r.permissibleDobTo.formatDdMmYyyy()}"
                                )
                            }

                            val plain = buildEligibilityPlainReport(r, strings)
                            ResultExportActionBar(
                                onCopy = { copyToClipboard(context, strings.modAgeEligibility, plain, strings.copiedToClipboard) },
                                onShare = { ExportManager.sharePlainText(context, strings.modAgeEligibility, plain) },
                                onExportPdf = {
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        PdfReportData(
                                            reportTitle = "Age Eligibility Verification Report",
                                            subtitle = "Cut-off Date: ${r.cutOffDate.formatDdMmYyyy()}",
                                            highlightHeadline = if (r.isEligible) "ELIGIBLE" else "NOT ELIGIBLE",
                                            rows = listOf(
                                                ReportSection("Date of Birth", r.dob.formatDdMmYyyy()),
                                                ReportSection("Cut-off Date", r.cutOffDate.formatDdMmYyyy()),
                                                ReportSection("Actual Age on Cut-off", formatPeriod(r.actualAge, strings)),
                                                ReportSection("Minimum Age Limit", formatPeriod(r.minAge, strings)),
                                                ReportSection("Base Maximum Age", formatPeriod(r.maxAge, strings)),
                                                ReportSection("Age Relaxation", formatPeriod(r.relaxation, strings)),
                                                ReportSection("Applicable Maximum Age", formatPeriod(r.applicableMaxAge, strings)),
                                                ReportSection("Permissible DOB Range", "${r.permissibleDobFrom.formatDdMmYyyy()} to ${r.permissibleDobTo.formatDdMmYyyy()}"),
                                                ReportSection(
                                                    "Status Reason",
                                                    when (r.ineligibilityReason) {
                                                        IneligibilityReason.NONE -> strings.reasonEligible
                                                        IneligibilityReason.UNDERAGE -> "${strings.reasonUnderage} ${formatPeriod(r.variancePeriod, strings)}"
                                                        IneligibilityReason.OVERAGE -> "${strings.reasonOverage} ${formatPeriod(r.variancePeriod, strings)}"
                                                    }
                                                )
                                            )
                                        ),
                                        "AgeEligibility"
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
                dobText = GregorianDate.parseIsoOrNull(profile.dobIso)?.formatDdMmYyyy() ?: ""
                showProfilePicker = false
            },
            onDismiss = { showProfilePicker = false }
        )
    }
}

private fun formatPeriod(p: CalendarPeriod, s: AppStrings): String =
    "${p.years} ${s.years}, ${p.months} ${s.months}, ${p.days} ${s.days}"

private fun buildEligibilityPlainReport(r: EligibilityResult, s: AppStrings): String = buildString {
    appendLine(s.appFullTitle)
    appendLine(s.modAgeEligibility)
    appendLine("Status: ${if (r.isEligible) s.eligible else s.notEligible}")
    appendLine("${s.dateOfBirth}: ${r.dob.formatDdMmYyyy()}")
    appendLine("${s.cutOffDate}: ${r.cutOffDate.formatDdMmYyyy()}")
    appendLine("${s.actualAgeOnCutoff}: ${formatPeriod(r.actualAge, s)}")
    appendLine("${s.applicableMaxAge}: ${formatPeriod(r.applicableMaxAge, s)}")
    appendLine("${s.permissibleDobRange}: ${r.permissibleDobFrom.formatDdMmYyyy()} - ${r.permissibleDobTo.formatDdMmYyyy()}")
    if (!r.isEligible) {
        val reason = if (r.ineligibilityReason == IneligibilityReason.UNDERAGE) s.reasonUnderage else s.reasonOverage
        appendLine("$reason ${formatPeriod(r.variancePeriod, s)}")
    }
}

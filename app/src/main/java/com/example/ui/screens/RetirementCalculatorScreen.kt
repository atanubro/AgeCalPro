package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedProfileEntity
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.CalendarPeriod
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.LeapDayConvention
import com.example.domain.calendar.RetirementResult
import com.example.domain.calendar.RetirementRule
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
import com.example.ui.components.formatNumber
import com.example.ui.theme.TabularMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RetirementCalculatorScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    leapDayConvention: LeapDayConvention,
    profiles: List<SavedProfileEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var dobText by remember { mutableStateOf(prefillPayload["dob"] ?: "") }
    var retirementAgeText by remember { mutableStateOf(prefillPayload["retAge"] ?: "60") }
    var joiningText by remember { mutableStateOf(prefillPayload["joining"] ?: "") }
    var selectedRule by remember {
        mutableStateOf(
            prefillPayload["rule"]?.let { runCatching { RetirementRule.valueOf(it) }.getOrNull() }
                ?: RetirementRule.PREVIOUS_MONTH_LAST_DAY_IF_FIRST
        )
    }

    var dobError by remember { mutableStateOf<String?>(null) }
    var joiningError by remember { mutableStateOf<String?>(null) }
    var calcError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<RetirementResult?>(null) }
    var showProfilePicker by remember { mutableStateOf(false) }

    fun calculate(saveToHistory: Boolean) {
        dobError = null
        joiningError = null
        calcError = null

        val dobParsed = GregorianDate.parseDdMmYyyy(dobText)
        if (dobParsed is DateParseResult.Invalid) {
            dobError = strings.parseErrorText(dobParsed.error)
            result = null
            return
        }
        val dob = (dobParsed as DateParseResult.Valid).date

        var joiningDate: GregorianDate? = null
        if (joiningText.isNotBlank()) {
            when (val jParsed = GregorianDate.parseDdMmYyyy(joiningText)) {
                is DateParseResult.Invalid -> {
                    joiningError = strings.parseErrorText(jParsed.error)
                    result = null
                    return
                }
                is DateParseResult.Valid -> joiningDate = jParsed.date
            }
        }

        val retAge = retirementAgeText.toIntOrNull() ?: -1
        when (val outcome = AgeCalculators.calculateRetirement(
            dob = dob,
            retirementAgeYears = retAge,
            dateOfJoining = joiningDate,
            rule = selectedRule,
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
                    val summary = "${strings.retirementDate}: ${r.retirementDate.formatDdMmYyyy()}"
                    onSaveHistory(
                        strings.modRetirement,
                        summary,
                        buildRetirementReport(r, strings),
                        mapOf(
                            "dob" to r.dob.formatDdMmYyyy(),
                            "retAge" to r.retirementAgeYears.toString(),
                            "joining" to (r.dateOfJoining?.formatDdMmYyyy() ?: ""),
                            "rule" to r.rule.name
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
                title = strings.modRetirement,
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
                        testTag = "ret_dob_input"
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(strings.retirementAge, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NumberInputChipField(
                            label = strings.years,
                            value = retirementAgeText,
                            onValueChange = { retirementAgeText = it },
                            modifier = Modifier.width(104.dp),
                            testTag = "ret_age_input"
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(58, 60, 62, 65).forEach { preset ->
                                FilterChip(
                                    selected = retirementAgeText == preset.toString(),
                                    onClick = { retirementAgeText = preset.toString() },
                                    label = { Text("$preset") }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    DateInputField(
                        label = strings.dateOfJoiningOptional,
                        value = joiningText,
                        onValueChange = { joiningText = it; joiningError = null },
                        errorText = joiningError,
                        testTag = "ret_joining_input"
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(strings.retirementRuleLabel, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    val rules = listOf(
                        RetirementRule.PREVIOUS_MONTH_LAST_DAY_IF_FIRST to strings.rulePrevMonthIfFirst,
                        RetirementRule.LAST_DAY_OF_MONTH to strings.ruleLastDayOfMonth,
                        RetirementRule.ON_BIRTHDAY to strings.ruleOnBirthday,
                        RetirementRule.PREVIOUS_MONTH_LAST_DAY to strings.rulePrevMonthLastDay
                    )
                    rules.forEach { (rule, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedRule = rule }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedRule == rule,
                                onClick = { selectedRule = rule }
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { calculate(saveToHistory = true) },
                        onReset = {
                            dobText = ""
                            retirementAgeText = "60"
                            joiningText = ""
                            selectedRule = RetirementRule.PREVIOUS_MONTH_LAST_DAY_IF_FIRST
                            dobError = null; joiningError = null; calcError = null; result = null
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
                                            imageVector = Icons.Filled.WorkHistory,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = strings.retirementDate,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = r.retirementDate.formatDdMmYyyy(),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFamily = TabularMonoFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = strings.weekdayName(r.retirementWeekday),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                r.serviceProgressFraction?.let { progress ->
                                    val pct = (progress * 100).toInt()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(strings.completedServiceDuration, style = MaterialTheme.typography.labelMedium)
                                        Text("$pct%", style = MaterialTheme.typography.labelMedium, fontFamily = TabularMonoFamily)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.height(12.dp))
                                }

                                HorizontalDivider()
                                r.totalServiceDuration?.let {
                                    DetailMetricRow(strings.totalServiceDuration, fmtPeriod(it, strings))
                                }
                                r.completedServiceDuration?.let {
                                    DetailMetricRow(strings.completedServiceDuration, fmtPeriod(it, strings))
                                }
                                DetailMetricRow(
                                    strings.remainingServiceDuration,
                                    if (r.isAlreadyRetired) strings.alreadyRetired else fmtPeriod(r.remainingServiceDuration, strings),
                                    highlightValue = !r.isAlreadyRetired
                                )
                                DetailMetricRow(
                                    strings.retirementCountdown,
                                    if (r.isAlreadyRetired) strings.alreadyRetired else "${formatNumber(r.countdownDays)} ${strings.days}",
                                    highlightValue = true
                                )
                            }

                            val plain = buildRetirementReport(r, strings)
                            ResultExportActionBar(
                                onCopy = { copyToClipboard(context, strings.modRetirement, plain, strings.copiedToClipboard) },
                                onShare = { ExportManager.sharePlainText(context, strings.modRetirement, plain) },
                                onExportPdf = {
                                    val rows = buildList {
                                        add(ReportSection("Date of Birth", r.dob.formatDdMmYyyy()))
                                        add(ReportSection("Retirement Age", "${r.retirementAgeYears} Years"))
                                        r.dateOfJoining?.let { add(ReportSection("Date of Joining", it.formatDdMmYyyy())) }
                                        add(ReportSection("Retirement Date", "${r.retirementDate.formatDdMmYyyy()} (${strings.weekdayName(r.retirementWeekday)})"))
                                        r.totalServiceDuration?.let { add(ReportSection("Total Service Duration", fmtPeriod(it, strings))) }
                                        r.completedServiceDuration?.let { add(ReportSection("Completed Service", fmtPeriod(it, strings))) }
                                        add(
                                            ReportSection(
                                                "Remaining Service",
                                                if (r.isAlreadyRetired) strings.alreadyRetired else fmtPeriod(r.remainingServiceDuration, strings)
                                            )
                                        )
                                        add(
                                            ReportSection(
                                                "Retirement Countdown",
                                                if (r.isAlreadyRetired) strings.alreadyRetired else "${formatNumber(r.countdownDays)} days"
                                            )
                                        )
                                    }
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        PdfReportData(
                                            reportTitle = "Retirement & Service Duration Report",
                                            subtitle = "Retirement Age: ${r.retirementAgeYears} Years",
                                            highlightHeadline = "${r.retirementDate.formatDdMmYyyy()} (${strings.weekdayName(r.retirementWeekday)})",
                                            rows = rows
                                        ),
                                        "RetirementReport"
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
                profile.dateOfJoiningIso?.let { iso ->
                    joiningText = GregorianDate.parseIsoOrNull(iso)?.formatDdMmYyyy() ?: ""
                }
                showProfilePicker = false
            },
            onDismiss = { showProfilePicker = false }
        )
    }
}

private fun fmtPeriod(p: CalendarPeriod, s: AppStrings): String =
    "${p.years} ${s.years}, ${p.months} ${s.months}, ${p.days} ${s.days}"

private fun buildRetirementReport(r: RetirementResult, s: AppStrings): String = buildString {
    appendLine(s.appFullTitle)
    appendLine(s.modRetirement)
    appendLine("${s.dateOfBirth}: ${r.dob.formatDdMmYyyy()}")
    appendLine("${s.retirementAge}: ${r.retirementAgeYears} ${s.years}")
    r.dateOfJoining?.let { appendLine("${s.dateOfJoining}: ${it.formatDdMmYyyy()}") }
    appendLine("${s.retirementDate}: ${r.retirementDate.formatDdMmYyyy()} (${s.weekdayName(r.retirementWeekday)})")
    r.totalServiceDuration?.let { appendLine("${s.totalServiceDuration}: ${fmtPeriod(it, s)}") }
    r.completedServiceDuration?.let { appendLine("${s.completedServiceDuration}: ${fmtPeriod(it, s)}") }
    appendLine("${s.remainingServiceDuration}: ${if (r.isAlreadyRetired) s.alreadyRetired else fmtPeriod(r.remainingServiceDuration, s)}")
    appendLine("${s.retirementCountdown}: ${if (r.isAlreadyRetired) s.alreadyRetired else "${formatNumber(r.countdownDays)} ${s.days}"}")
}

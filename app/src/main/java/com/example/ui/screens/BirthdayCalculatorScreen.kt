package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.SavedBirthdayEntity
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.BirthdayCalculationResult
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
import com.example.ui.components.ResultExportActionBar
import com.example.ui.components.SectionCard
import com.example.ui.components.StatHighlightTile
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatNumber
import com.example.ui.theme.TabularMonoFamily

@Composable
fun BirthdayCalculatorScreen(
    prefillPayload: Map<String, String>,
    editHistoryId: Long?,
    leapDayConvention: LeapDayConvention,
    savedBirthdays: List<SavedBirthdayEntity>,
    onBack: () -> Unit,
    onSaveHistory: (String, String, String, Map<String, String>, Long?) -> Unit,
    onSaveBirthday: (SavedBirthdayEntity) -> Unit,
    onDeleteBirthday: (SavedBirthdayEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var dobText by remember { mutableStateOf(prefillPayload["dob"] ?: "") }
    var dobError by remember { mutableStateOf<String?>(null) }
    var calcError by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<BirthdayCalculationResult?>(null) }

    var editingBirthday by remember { mutableStateOf<SavedBirthdayEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun calculate(saveToHistory: Boolean) {
        dobError = null
        calcError = null
        val parsed = GregorianDate.parseDdMmYyyy(dobText)
        if (parsed is DateParseResult.Invalid) {
            dobError = strings.parseErrorText(parsed.error)
            result = null
            return
        }
        val dob = (parsed as DateParseResult.Valid).date
        when (val outcome = AgeCalculators.calculateBirthday(
            dob = dob,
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
                    val summary = "${r.nextBirthdayDate.formatDdMmYyyy()} (${formatNumber(r.daysUntilNextBirthday)} ${strings.days})"
                    onSaveHistory(
                        strings.modBirthday,
                        summary,
                        buildBirthdayReport(r, strings),
                        mapOf("dob" to r.dob.formatDdMmYyyy()),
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

    // Sort saved birthdays by nearest upcoming countdown
    val sortedBirthdays = remember(savedBirthdays, leapDayConvention) {
        val today = GregorianDate.today()
        savedBirthdays.mapNotNull { entity ->
            val d = GregorianDate.parseIsoOrNull(entity.dobIso) ?: return@mapNotNull null
            val calc = AgeCalculators.calculateBirthday(d, today, leapDayConvention)
            val bRes = (calc as? CalcOutcome.Success)?.value
            entity to bRes
        }.sortedBy { (_, bRes) -> bRes?.daysUntilNextBirthday ?: Long.MAX_VALUE }
    }

    Scaffold(
        topBar = { ModuleTopBar(title = strings.modBirthday, onBack = onBack) }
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
                        testTag = "bday_dob_input"
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryCalcActionBar(
                        onCalculate = { calculate(saveToHistory = true) },
                        onReset = {
                            dobText = ""
                            dobError = null
                            calcError = null
                            result = null
                        }
                    )
                }

                calcError?.let { ErrorBanner(it) }

                AnimatedVisibility(visible = result != null) {
                    result?.let { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionCard {
                                Text(strings.nextBirthdayCountdown, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatHighlightTile(r.countdownPeriod.months.toString(), strings.months, Modifier.weight(1f))
                                    StatHighlightTile(r.countdownPeriod.days.toString(), strings.days, Modifier.weight(1f))
                                    StatHighlightTile(formatNumber(r.daysUntilNextBirthday), strings.totalDaysLabel, Modifier.weight(1.2f))
                                }
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider()
                                DetailMetricRow(
                                    strings.nextBirthday,
                                    r.nextBirthdayDate.formatDdMmYyyy(),
                                    highlightValue = true
                                )
                                DetailMetricRow(
                                    strings.upcomingBirthdayWeekday,
                                    strings.weekdayName(r.nextBirthdayWeekday)
                                )
                                DetailMetricRow(
                                    strings.ageOnNextBirthday,
                                    "${r.ageAtNextBirthday} ${strings.years}"
                                )
                                DetailMetricRow(
                                    strings.previousBirthdayDate,
                                    "${r.previousBirthdayDate.formatDdMmYyyy()} (${strings.weekdayName(r.previousBirthdayWeekday)})"
                                )
                            }

                            SectionCard {
                                Text(strings.upcomingBirthdaysList, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                r.upcomingBirthdays.forEach { item ->
                                    DetailMetricRow(
                                        label = "${item.date.formatDdMmYyyy()} (${strings.weekdayName(item.weekday)})",
                                        value = "${item.turningAge} ${strings.years}"
                                    )
                                }
                            }

                            val plain = buildBirthdayReport(r, strings)
                            ResultExportActionBar(
                                onCopy = { copyToClipboard(context, strings.modBirthday, plain, strings.copiedToClipboard) },
                                onShare = { ExportManager.sharePlainText(context, strings.modBirthday, plain) },
                                onExportPdf = {
                                    ExportManager.exportPdfToCacheAndShare(
                                        context,
                                        PdfReportData(
                                            reportTitle = "Birthday Countdown Report",
                                            subtitle = "Date of Birth: ${r.dob.formatDdMmYyyy()}",
                                            highlightHeadline = "${r.nextBirthdayDate.formatDdMmYyyy()} (${formatNumber(r.daysUntilNextBirthday)} days left)",
                                            rows = listOf(
                                                ReportSection("Date of Birth", r.dob.formatDdMmYyyy()),
                                                ReportSection("Next Birthday", "${r.nextBirthdayDate.formatDdMmYyyy()} (${strings.weekdayName(r.nextBirthdayWeekday)})"),
                                                ReportSection("Countdown", "${r.countdownPeriod.months} months, ${r.countdownPeriod.days} days (${formatNumber(r.daysUntilNextBirthday)} days)"),
                                                ReportSection("Age at Next Birthday", "${r.ageAtNextBirthday} years"),
                                                ReportSection("Previous Birthday", "${r.previousBirthdayDate.formatDdMmYyyy()} (${strings.weekdayName(r.previousBirthdayWeekday)})")
                                            )
                                        ),
                                        "BirthdayReport"
                                    )
                                }
                            )
                        }
                    }
                }

                // Saved Family & Friends Birthdays Section
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.savedBirthdays, style = MaterialTheme.typography.titleMedium)
                        }
                        Button(
                            onClick = {
                                editingBirthday = null
                                showAddDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_birthday_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addBirthday)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (sortedBirthdays.isEmpty()) {
                        Text(
                            text = strings.noSavedBirthdays,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedBirthdays.forEach { (entity, bCalc) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            dobText = GregorianDate.parseIsoOrNull(entity.dobIso)?.formatDdMmYyyy() ?: ""
                                            calculate(saveToHistory = false)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = entity.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (entity.relationship.isNotBlank()) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "• ${entity.relationship}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            bCalc?.let { bc ->
                                                Text(
                                                    text = "${bc.nextBirthdayDate.formatDdMmYyyy()} (${strings.weekdayName(bc.nextBirthdayWeekday)}) • ${bc.ageAtNextBirthday} ${strings.years}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontFamily = TabularMonoFamily
                                                )
                                                Text(
                                                    text = if (bc.isBirthdayToday) strings.happyBirthdayToday else "${formatNumber(bc.daysUntilNextBirthday)} ${strings.days}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (entity.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                            contentDescription = strings.birthdayReminder,
                                            tint = if (entity.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        IconButton(onClick = {
                                            editingBirthday = entity
                                            showAddDialog = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = strings.edit)
                                        }
                                        IconButton(onClick = { onDeleteBirthday(entity) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditBirthdayDialog(
            initial = editingBirthday,
            onSave = { entity ->
                onSaveBirthday(entity)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun AddEditBirthdayDialog(
    initial: SavedBirthdayEntity?,
    onSave: (SavedBirthdayEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var personName by remember { mutableStateOf(initial?.name ?: "") }
    var relation by remember { mutableStateOf(initial?.relationship ?: "") }
    var dobText by remember {
        mutableStateOf(
            initial?.dobIso?.let { GregorianDate.parseIsoOrNull(it)?.formatDdMmYyyy() } ?: ""
        )
    }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }
    var reminderDaysBefore by remember { mutableIntStateOf(initial?.reminderDaysBefore ?: 0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addBirthday else strings.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text(strings.personName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text(strings.relationship) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DateInputField(
                    label = strings.dateOfBirth,
                    value = dobText,
                    onValueChange = { dobText = it; errorMsg = null },
                    errorText = errorMsg,
                    testTag = "dialog_bday_dob"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.birthdayReminder, style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    reminderEnabled = true
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                reminderEnabled = wantEnable
                            }
                        }
                    )
                }
                if (reminderEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            0 to strings.reminderOnDay,
                            1 to strings.reminder1DayBefore,
                            3 to strings.reminder3DaysBefore
                        ).forEach { (days, label) ->
                            FilterChip(
                                selected = reminderDaysBefore == days,
                                onClick = { reminderDaysBefore = days },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = GregorianDate.parseDdMmYyyy(dobText)
                    if (personName.isBlank()) {
                        errorMsg = strings.personName
                        return@Button
                    }
                    if (parsed is DateParseResult.Invalid) {
                        errorMsg = strings.parseErrorText(parsed.error)
                        return@Button
                    }
                    val validDate = (parsed as DateParseResult.Valid).date
                    onSave(
                        SavedBirthdayEntity(
                            id = initial?.id ?: 0L,
                            name = personName.trim(),
                            relationship = relation.trim(),
                            dobIso = validDate.formatIso(),
                            reminderEnabled = reminderEnabled,
                            reminderDaysBefore = reminderDaysBefore
                        )
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

private fun buildBirthdayReport(r: BirthdayCalculationResult, s: AppStrings): String = buildString {
    appendLine(s.appFullTitle)
    appendLine(s.modBirthday)
    appendLine("${s.dateOfBirth}: ${r.dob.formatDdMmYyyy()}")
    appendLine("${s.nextBirthday}: ${r.nextBirthdayDate.formatDdMmYyyy()} (${s.weekdayName(r.nextBirthdayWeekday)})")
    appendLine("${s.nextBirthdayCountdown}: ${r.countdownPeriod.months} ${s.months}, ${r.countdownPeriod.days} ${s.days} (${formatNumber(r.daysUntilNextBirthday)} ${s.days})")
    appendLine("${s.ageOnNextBirthday}: ${r.ageAtNextBirthday} ${s.years}")
    appendLine("${s.previousBirthdayDate}: ${r.previousBirthdayDate.formatDdMmYyyy()} (${s.weekdayName(r.previousBirthdayWeekday)})")
}

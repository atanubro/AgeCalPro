package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.CalculatorModuleType
import com.example.data.local.SavedProfileEntity
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.export.ExportManager
import com.example.export.PdfReportData
import com.example.export.ReportSection
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DateInputField
import com.example.ui.components.SectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.TabularMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryAndProfilesScreen(
    history: List<CalculationHistoryEntity>,
    profiles: List<SavedProfileEntity>,
    onRepeatHistory: (CalculationHistoryEntity) -> Unit,
    onEditHistory: (CalculationHistoryEntity) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onSaveProfile: (String, String, String?, String) -> Unit,
    onDeleteProfile: (SavedProfileEntity) -> Unit,
    onLaunchProfileInModule: (CalculatorModuleType, SavedProfileEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAddProfileDialog by remember { mutableStateOf(false) }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            ExportManager.writeCsvToUri(context, uri, history)
            Toast.makeText(context, strings.exportCsv, Toast.LENGTH_SHORT).show()
        }
    }

    val filteredHistory = remember(history, searchQuery) {
        if (searchQuery.isBlank()) {
            history
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            history.filter {
                it.title.lowercase(Locale.getDefault()).contains(q) ||
                    it.summaryLine.lowercase(Locale.getDefault()).contains(q) ||
                    it.detailReport.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            TabRow(selectedTabIndex = selectedSubTab) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = { Text("${strings.historyTitle} (${history.size})") },
                    modifier = Modifier.testTag("tab_history")
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = { Text("${strings.profilesTitle} (${profiles.size})") },
                    modifier = Modifier.testTag("tab_profiles")
                )
            }

            Spacer(Modifier.height(12.dp))

            if (selectedSubTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchHistoryHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = strings.search) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                if (history.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                ExportManager.exportCsvToCacheAndShare(context, history)
                            },
                            modifier = Modifier.testTag("export_csv_share_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.exportCsv)
                        }
                        OutlinedButton(
                            onClick = {
                                csvCreateLauncher.launch("AgeCalcPro_History.csv")
                            },
                            modifier = Modifier.testTag("export_csv_save_btn")
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.save} CSV")
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.testTag("clear_history_btn")
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.clearHistory, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (filteredHistory.isEmpty()) {
                    EmptyPlaceholderCard(
                        icon = Icons.Filled.History,
                        message = strings.noHistoryYet
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.US) }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredHistory, key = { it.id }) { entry ->
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = fmt.format(Date(entry.createdAtMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = TabularMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = entry.summaryLine,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AssistChip(
                                        onClick = { onRepeatHistory(entry) },
                                        label = { Text(strings.repeat) },
                                        leadingIcon = { Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = { onEditHistory(entry) },
                                        label = { Text(strings.edit) },
                                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = {
                                            copyToClipboard(context, entry.title, entry.detailReport, strings.copiedToClipboard)
                                        },
                                        label = { Text(strings.copy) },
                                        leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = { ExportManager.sharePlainText(context, entry.title, entry.detailReport) },
                                        label = { Text(strings.share) },
                                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    AssistChip(
                                        onClick = {
                                            val lines = entry.detailReport.lines().filter { it.isNotBlank() }
                                            val rows = lines.mapIndexed { idx, line ->
                                                val colon = line.indexOf(':')
                                                if (colon > 0) {
                                                    ReportSection(line.substring(0, colon).trim(), line.substring(colon + 1).trim())
                                                } else {
                                                    ReportSection("Detail ${idx + 1}", line)
                                                }
                                            }
                                            ExportManager.exportPdfToCacheAndShare(
                                                context,
                                                PdfReportData(
                                                    reportTitle = entry.title,
                                                    subtitle = fmt.format(Date(entry.createdAtMillis)),
                                                    highlightHeadline = entry.summaryLine,
                                                    rows = rows
                                                ),
                                                "AgeCalc_History_${entry.id}"
                                            )
                                        },
                                        label = { Text("PDF") },
                                        leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Saved Profiles Tab
                Button(
                    onClick = { showAddProfileDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_profile_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.saveProfile)
                }

                Spacer(Modifier.height(12.dp))

                if (profiles.isEmpty()) {
                    EmptyPlaceholderCard(
                        icon = Icons.Filled.Person,
                        message = strings.noProfilesYet
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(profiles, key = { it.id }) { profile ->
                            val dobDisplay = GregorianDate.parseIsoOrNull(profile.dobIso)?.formatDdMmYyyy() ?: profile.dobIso
                            val joinDisplay = profile.dateOfJoiningIso?.let {
                                GregorianDate.parseIsoOrNull(it)?.formatDdMmYyyy()
                            }
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("DOB: $dobDisplay", style = MaterialTheme.typography.bodySmall, fontFamily = TabularMonoFamily)
                                        joinDisplay?.let {
                                            Text("${strings.dateOfJoining}: $it", style = MaterialTheme.typography.bodySmall, fontFamily = TabularMonoFamily)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteProfile(profile) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(
                                        onClick = { onLaunchProfileInModule(CalculatorModuleType.AGE, profile) },
                                        label = { Text(strings.modAgeCalculator) }
                                    )
                                    AssistChip(
                                        onClick = { onLaunchProfileInModule(CalculatorModuleType.ELIGIBILITY, profile) },
                                        label = { Text(strings.modAgeEligibility) }
                                    )
                                    AssistChip(
                                        onClick = { onLaunchProfileInModule(CalculatorModuleType.RETIREMENT, profile) },
                                        label = { Text(strings.modRetirement) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(strings.clearHistory) },
            text = { Text(strings.clearHistoryConfirm) },
            confirmButton = {
                Button(onClick = {
                    onClearAllHistory()
                    showClearConfirm = false
                    Toast.makeText(context, strings.historyCleared, Toast.LENGTH_SHORT).show()
                }) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAddProfileDialog) {
        AddProfileDialog(
            onSave = { name, dobIso, joinIso, note ->
                onSaveProfile(name, dobIso, joinIso, note)
                showAddProfileDialog = false
                Toast.makeText(context, strings.profileSaved, Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showAddProfileDialog = false }
        )
    }
}

@Composable
private fun EmptyPlaceholderCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    SectionCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddProfileDialog(
    onSave: (String, String, String?, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var dobText by remember { mutableStateOf("") }
    var joiningText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.saveProfile) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.personName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DateInputField(
                    label = strings.dateOfBirth,
                    value = dobText,
                    onValueChange = { dobText = it; errorMsg = null },
                    errorText = errorMsg,
                    testTag = "profile_dob_input"
                )
                DateInputField(
                    label = strings.dateOfJoiningOptional,
                    value = joiningText,
                    onValueChange = { joiningText = it },
                    testTag = "profile_joining_input"
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isBlank()) {
                    errorMsg = strings.personName
                    return@Button
                }
                val dobParsed = GregorianDate.parseDdMmYyyy(dobText)
                if (dobParsed is DateParseResult.Invalid) {
                    errorMsg = strings.parseErrorText(dobParsed.error)
                    return@Button
                }
                var joiningIso: String? = null
                if (joiningText.isNotBlank()) {
                    val jParsed = GregorianDate.parseDdMmYyyy(joiningText)
                    if (jParsed is DateParseResult.Invalid) {
                        errorMsg = strings.parseErrorText(jParsed.error)
                        return@Button
                    }
                    joiningIso = (jParsed as DateParseResult.Valid).date.formatIso()
                }
                onSave(name.trim(), (dobParsed as DateParseResult.Valid).date.formatIso(), joiningIso, "")
            }) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

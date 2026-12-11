package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CalculatorModuleType
import com.example.data.local.SavedBirthdayEntity
import com.example.domain.calendar.AgeCalculationResult
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.CalcOutcome
import com.example.domain.calendar.DateParseResult
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.LeapDayConvention
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DateInputField
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.StatHighlightTile
import com.example.ui.components.formatNumber
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TealBright
import com.example.ui.theme.TealPrimary

data class ModuleTileSpec(
    val type: CalculatorModuleType,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun HomeDashboardScreen(
    leapDayConvention: LeapDayConvention,
    savedBirthdays: List<SavedBirthdayEntity>,
    onOpenModule: (CalculatorModuleType, Map<String, String>) -> Unit,
    onOpenSettings: () -> Unit,
    onSaveQuickAgeHistory: (String, String, String, Map<String, String>) -> Unit
) {
    val strings = LocalAppStrings.current

    var quickDob by remember { mutableStateOf("") }
    var quickTarget by remember { mutableStateOf(GregorianDate.today().formatDdMmYyyy()) }
    var quickError by remember { mutableStateOf<String?>(null) }
    var quickResult by remember { mutableStateOf<AgeCalculationResult?>(null) }

    val modules = listOf(
        ModuleTileSpec(CalculatorModuleType.AGE, strings.modAgeCalculator, strings.modAgeSubtitle, Icons.Filled.Calculate, "module_age"),
        ModuleTileSpec(CalculatorModuleType.DATE_DIFF, strings.modDateDifference, strings.modDateDiffSubtitle, Icons.Filled.CompareArrows, "module_date_diff"),
        ModuleTileSpec(CalculatorModuleType.ELIGIBILITY, strings.modAgeEligibility, strings.modEligibilitySubtitle, Icons.Filled.VerifiedUser, "module_eligibility"),
        ModuleTileSpec(CalculatorModuleType.RETIREMENT, strings.modRetirement, strings.modRetirementSubtitle, Icons.Filled.WorkHistory, "module_retirement"),
        ModuleTileSpec(CalculatorModuleType.DATE_ARITHMETIC, strings.modDateArithmetic, strings.modDateArithmeticSubtitle, Icons.Filled.DateRange, "module_date_arith"),
        ModuleTileSpec(CalculatorModuleType.BIRTHDAY, strings.modBirthday, strings.modBirthdaySubtitle, Icons.Filled.Cake, "module_birthday")
    )

    val nearestBirthday = remember(savedBirthdays, leapDayConvention) {
        val today = GregorianDate.today()
        savedBirthdays.mapNotNull { b ->
            val dob = GregorianDate.parseIsoOrNull(b.dobIso) ?: return@mapNotNull null
            val res = (AgeCalculators.calculateBirthday(dob, today, leapDayConvention) as? CalcOutcome.Success)?.value
                ?: return@mapNotNull null
            b to res
        }.minByOrNull { it.second.daysUntilNextBirthday }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 660.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 820.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // App Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.agecalc_pro_icon),
                            contentDescription = strings.appName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Navy-to-Teal Signature Brand Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NavyDeep, NavyPrimary, TealPrimary)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = strings.offlineBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBDF7F4),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = strings.appFullTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Inline Age Calculator (mirrors banner layout for instant 1-step calculation)
                SectionCard {
                    DateInputField(
                        label = strings.dateOfBirth,
                        value = quickDob,
                        onValueChange = { quickDob = it; quickError = null },
                        testTag = "home_quick_dob"
                    )
                    Spacer(Modifier.height(10.dp))
                    DateInputField(
                        label = strings.calculateAgeAt,
                        value = quickTarget,
                        onValueChange = { quickTarget = it; quickError = null },
                        showTodayShortcut = true,
                        testTag = "home_quick_target"
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            quickError = null
                            val dParsed = GregorianDate.parseDdMmYyyy(quickDob)
                            val tParsed = GregorianDate.parseDdMmYyyy(quickTarget)
                            if (dParsed is DateParseResult.Invalid) {
                                quickError = strings.parseErrorText(dParsed.error)
                                quickResult = null
                                return@Button
                            }
                            if (tParsed is DateParseResult.Invalid) {
                                quickError = strings.parseErrorText(tParsed.error)
                                quickResult = null
                                return@Button
                            }
                            when (val outcome = AgeCalculators.calculateAge(
                                name = "",
                                dob = (dParsed as DateParseResult.Valid).date,
                                targetDate = (tParsed as DateParseResult.Valid).date,
                                leapDayConvention = leapDayConvention
                            )) {
                                is CalcOutcome.Failure -> {
                                    quickError = strings.calculationErrorText(outcome.error)
                                    quickResult = null
                                }
                                is CalcOutcome.Success -> {
                                    val r = outcome.value
                                    quickResult = r
                                    val summary = "${r.exactAge.years} ${strings.years}, ${r.exactAge.months} ${strings.months}, ${r.exactAge.days} ${strings.days}"
                                    onSaveQuickAgeHistory(
                                        strings.modAgeCalculator,
                                        summary,
                                        "${strings.dateOfBirth}: ${r.dob.formatDdMmYyyy()}\n${strings.calculateAgeAt}: ${r.targetDate.formatDdMmYyyy()}\n${strings.yourExactAge}: $summary\n${strings.totalElapsedDays}: ${formatNumber(r.totalDays)}",
                                        mapOf(
                                            "dob" to r.dob.formatDdMmYyyy(),
                                            "target" to r.targetDate.formatDdMmYyyy()
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("home_quick_calculate_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealBright)
                    ) {
                        Text(
                            text = strings.calculate,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    quickError?.let {
                        Spacer(Modifier.height(10.dp))
                        ErrorBanner(it)
                    }

                    AnimatedVisibility(visible = quickResult != null) {
                        quickResult?.let { r ->
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.yourExactAge,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    TextButton(
                                        onClick = {
                                            onOpenModule(
                                                CalculatorModuleType.AGE,
                                                mapOf(
                                                    "dob" to r.dob.formatDdMmYyyy(),
                                                    "target" to r.targetDate.formatDdMmYyyy()
                                                )
                                            )
                                        }
                                    ) {
                                        Text(strings.modAgeCalculator)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatHighlightTile(r.exactAge.years.toString(), strings.years, Modifier.weight(1f))
                                    StatHighlightTile(r.exactAge.months.toString(), strings.months, Modifier.weight(1f))
                                    StatHighlightTile(r.exactAge.days.toString(), strings.days, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 6 Primary Calculator Modules Grid
                val columns = if (isWide) 3 else 2
                val rows = modules.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { spec ->
                                ModuleDashboardCard(
                                    spec = spec,
                                    onClick = { onOpenModule(spec.type, emptyMap()) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size < columns) {
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Nearest Saved Birthday Preview Card (if any saved)
                nearestBirthday?.let { (entity, bCalc) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onOpenModule(
                                    CalculatorModuleType.BIRTHDAY,
                                    mapOf("dob" to (GregorianDate.parseIsoOrNull(entity.dobIso)?.formatDdMmYyyy() ?: ""))
                                )
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cake,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.nextBirthday}: ${entity.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${bCalc.nextBirthdayDate.formatDdMmYyyy()} • ${formatNumber(bCalc.daysUntilNextBirthday)} ${strings.days} (${bCalc.ageAtNextBirthday} ${strings.years})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ModuleDashboardCard(
    spec: ModuleTileSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 126.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(spec.testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = spec.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

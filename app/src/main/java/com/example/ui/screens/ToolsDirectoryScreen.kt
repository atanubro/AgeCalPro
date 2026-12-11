package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CalculatorModuleType
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SectionCard

@Composable
fun ToolsDirectoryScreen(
    onOpenModule: (CalculatorModuleType) -> Unit,
    onOpenHowToUse: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val strings = LocalAppStrings.current
    val toolRows = listOf(
        Triple(CalculatorModuleType.AGE, strings.modAgeCalculator to strings.modAgeSubtitle, Icons.Filled.Calculate),
        Triple(CalculatorModuleType.DATE_DIFF, strings.modDateDifference to strings.modDateDiffSubtitle, Icons.Filled.CompareArrows),
        Triple(CalculatorModuleType.ELIGIBILITY, strings.modAgeEligibility to strings.modEligibilitySubtitle, Icons.Filled.VerifiedUser),
        Triple(CalculatorModuleType.RETIREMENT, strings.modRetirement to strings.modRetirementSubtitle, Icons.Filled.WorkHistory),
        Triple(CalculatorModuleType.DATE_ARITHMETIC, strings.modDateArithmetic to strings.modDateArithmeticSubtitle, Icons.Filled.DateRange),
        Triple(CalculatorModuleType.BIRTHDAY, strings.modBirthday to strings.modBirthdaySubtitle, Icons.Filled.Cake)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.navTools,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            toolRows.forEach { (type, textPair, icon) ->
                ToolListCard(
                    title = textPair.first,
                    subtitle = textPair.second,
                    icon = icon,
                    onClick = { onOpenModule(type) }
                )
            }

            Spacer(Modifier.height(4.dp))
            SectionCard {
                InfoLinkRow(
                    title = strings.howToUseTitle,
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    onClick = onOpenHowToUse
                )
                HorizontalDivider()
                InfoLinkRow(
                    title = strings.aboutTitle,
                    icon = Icons.Filled.Info,
                    onClick = onOpenAbout
                )
                HorizontalDivider()
                InfoLinkRow(
                    title = strings.privacyPolicyTitle,
                    icon = Icons.Filled.PrivacyTip,
                    onClick = onOpenPrivacyPolicy
                )
            }
        }
    }
}

@Composable
private fun ToolListCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InfoLinkRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

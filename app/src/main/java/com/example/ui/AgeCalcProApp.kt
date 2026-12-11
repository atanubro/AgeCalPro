package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CalculatorModuleType
import com.example.domain.calendar.GregorianDate
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalizationRegistry
import com.example.ui.screens.AgeCalculatorScreen
import com.example.ui.screens.AgeEligibilityScreen
import com.example.ui.screens.BirthdayCalculatorScreen
import com.example.ui.screens.DateArithmeticScreen
import com.example.ui.screens.DateDifferenceScreen
import com.example.ui.screens.HistoryAndProfilesScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InfoDocumentScreen
import com.example.ui.screens.RetirementCalculatorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsDirectoryScreen
import com.example.ui.theme.AgeCalcProTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.delay

@Composable
fun AgeCalcProApp(
    viewModel: AgeCalcViewModel,
    enableSplash: Boolean = true
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val birthdays by viewModel.birthdays.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()

    val language = AppLanguage.fromCode(settings.languageCode)
    val strings = remember(language) { LocalizationRegistry.forLanguage(language) }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var showSplash by remember { mutableStateOf(enableSplash) }
    LaunchedEffect(enableSplash) {
        if (enableSplash) {
            delay(650)
            showSplash = false
        }
    }

    // Proper Android back-button handling across all subscreens and non-Home tabs
    BackHandler(enabled = activeScreen != ActiveScreen.RootTabs || selectedTab != MainTab.HOME) {
        viewModel.navigateBack()
    }

    AgeCalcProTheme(
        themeMode = settings.themeMode,
        largeTextMode = settings.largeTextMode
    ) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDirection
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (val screen = activeScreen) {
                    is ActiveScreen.Calculator -> {
                        when (screen.module) {
                            CalculatorModuleType.AGE -> AgeCalculatorScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                leapDayConvention = settings.leapDayConvention,
                                profiles = profiles,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.AGE, t, s, d, p, editId)
                                },
                                onSaveProfile = { name, dobIso ->
                                    viewModel.saveProfile(name, dobIso)
                                }
                            )
                            CalculatorModuleType.DATE_DIFF -> DateDifferenceScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.DATE_DIFF, t, s, d, p, editId)
                                }
                            )
                            CalculatorModuleType.ELIGIBILITY -> AgeEligibilityScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                profiles = profiles,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.ELIGIBILITY, t, s, d, p, editId)
                                }
                            )
                            CalculatorModuleType.RETIREMENT -> RetirementCalculatorScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                leapDayConvention = settings.leapDayConvention,
                                profiles = profiles,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.RETIREMENT, t, s, d, p, editId)
                                }
                            )
                            CalculatorModuleType.DATE_ARITHMETIC -> DateArithmeticScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.DATE_ARITHMETIC, t, s, d, p, editId)
                                }
                            )
                            CalculatorModuleType.BIRTHDAY -> BirthdayCalculatorScreen(
                                prefillPayload = screen.prefillPayload,
                                editHistoryId = screen.editHistoryId,
                                leapDayConvention = settings.leapDayConvention,
                                savedBirthdays = birthdays,
                                onBack = { viewModel.navigateBack() },
                                onSaveHistory = { t, s, d, p, editId ->
                                    viewModel.recordCalculation(CalculatorModuleType.BIRTHDAY, t, s, d, p, editId)
                                },
                                onSaveBirthday = { viewModel.saveBirthday(it) },
                                onDeleteBirthday = { viewModel.deleteBirthday(it) }
                            )
                        }
                    }

                    ActiveScreen.HowToUse -> InfoDocumentScreen(
                        title = strings.howToUseTitle,
                        body = strings.howToUseBody,
                        onBack = { viewModel.navigateBack() }
                    )

                    ActiveScreen.About -> InfoDocumentScreen(
                        title = strings.aboutTitle,
                        body = strings.aboutBody,
                        showBrandingHeader = true,
                        onBack = { viewModel.navigateBack() }
                    )

                    ActiveScreen.PrivacyPolicy -> InfoDocumentScreen(
                        title = strings.privacyPolicyTitle,
                        body = strings.privacyPolicyBody,
                        onBack = { viewModel.navigateBack() }
                    )

                    ActiveScreen.RootTabs -> {
                        val navItems = listOf(
                            Triple(MainTab.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
                            Triple(MainTab.HISTORY, strings.navHistory, Icons.Filled.History to Icons.Outlined.History),
                            Triple(MainTab.TOOLS, strings.navTools, Icons.Filled.GridView to Icons.Outlined.GridView),
                            Triple(MainTab.SETTINGS, strings.navSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 720.dp

                            if (useRail) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    NavigationRail(
                                        modifier = Modifier.fillMaxHeight(),
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ) {
                                        Spacer(Modifier.height(16.dp))
                                        navItems.forEach { (tab, label, icons) ->
                                            val isSelected = selectedTab == tab
                                            NavigationRailItem(
                                                selected = isSelected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (isSelected) icons.first else icons.second,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                    Scaffold(
                                        contentWindowInsets = WindowInsets.safeDrawing
                                    ) { innerPadding ->
                                        Box(modifier = Modifier.padding(innerPadding)) {
                                            TabContentRouter(
                                                selectedTab = selectedTab,
                                                settings = settings,
                                                history = history,
                                                profiles = profiles,
                                                birthdays = birthdays,
                                                viewModel = viewModel
                                            )
                                        }
                                    }
                                }
                            } else {
                                Scaffold(
                                    contentWindowInsets = WindowInsets.safeDrawing,
                                    bottomBar = {
                                        NavigationBar(
                                            windowInsets = WindowInsets.navigationBars,
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ) {
                                            navItems.forEach { (tab, label, icons) ->
                                                val isSelected = selectedTab == tab
                                                NavigationBarItem(
                                                    selected = isSelected,
                                                    onClick = { viewModel.selectTab(tab) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (isSelected) icons.first else icons.second,
                                                            contentDescription = label
                                                        )
                                                    },
                                                    label = { Text(label, maxLines = 1) },
                                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                ) { innerPadding ->
                                    Box(modifier = Modifier.padding(innerPadding)) {
                                        TabContentRouter(
                                            selectedTab = selectedTab,
                                            settings = settings,
                                            history = history,
                                            profiles = profiles,
                                            birthdays = birthdays,
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Branded Splash Screen Overlay
                AnimatedVisibility(
                    visible = showSplash,
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(NavyDeep, NavyPrimary, TealPrimary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.agecalc_pro_icon),
                                contentDescription = strings.appName,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(28.dp))
                            )
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFBDF7F4)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContentRouter(
    selectedTab: MainTab,
    settings: com.example.data.prefs.UserSettings,
    history: List<com.example.data.local.CalculationHistoryEntity>,
    profiles: List<com.example.data.local.SavedProfileEntity>,
    birthdays: List<com.example.data.local.SavedBirthdayEntity>,
    viewModel: AgeCalcViewModel
) {
    when (selectedTab) {
        MainTab.HOME -> HomeDashboardScreen(
            leapDayConvention = settings.leapDayConvention,
            savedBirthdays = birthdays,
            onOpenModule = { module, prefill -> viewModel.openModule(module, prefill) },
            onOpenSettings = { viewModel.selectTab(MainTab.SETTINGS) },
            onSaveQuickAgeHistory = { title, summary, report, payload ->
                viewModel.recordCalculation(CalculatorModuleType.AGE, title, summary, report, payload)
            }
        )
        MainTab.HISTORY -> HistoryAndProfilesScreen(
            history = history,
            profiles = profiles,
            onRepeatHistory = { viewModel.repeatOrEditHistory(it, isEdit = false) },
            onEditHistory = { viewModel.repeatOrEditHistory(it, isEdit = true) },
            onDeleteHistory = { viewModel.deleteHistoryItem(it) },
            onClearAllHistory = { viewModel.clearAllHistory() },
            onSaveProfile = { n, dob, join, note -> viewModel.saveProfile(n, dob, join, note) },
            onDeleteProfile = { viewModel.deleteProfile(it) },
            onLaunchProfileInModule = { module, profile ->
                val dobStr = GregorianDate.parseIsoOrNull(profile.dobIso)?.formatDdMmYyyy() ?: ""
                val joinStr = profile.dateOfJoiningIso?.let {
                    GregorianDate.parseIsoOrNull(it)?.formatDdMmYyyy()
                } ?: ""
                val payload = buildMap {
                    put("name", profile.name)
                    put("dob", dobStr)
                    if (joinStr.isNotBlank()) put("joining", joinStr)
                }
                viewModel.openModule(module, payload)
            }
        )
        MainTab.TOOLS -> ToolsDirectoryScreen(
            onOpenModule = { viewModel.openModule(it) },
            onOpenHowToUse = { viewModel.openHowToUse() },
            onOpenAbout = { viewModel.openAbout() },
            onOpenPrivacyPolicy = { viewModel.openPrivacyPolicy() }
        )
        MainTab.SETTINGS -> SettingsScreen(
            settings = settings,
            onSelectLanguage = { viewModel.setLanguageCode(it) },
            onSelectTheme = { viewModel.setThemeMode(it) },
            onToggleSaveHistory = { viewModel.setSaveHistoryEnabled(it) },
            onSelectLeapDayConvention = { viewModel.setLeapDayConvention(it) },
            onToggleLargeText = { viewModel.setLargeTextMode(it) },
            onClearHistory = { viewModel.clearAllHistory() },
            onOpenHowToUse = { viewModel.openHowToUse() },
            onOpenAbout = { viewModel.openAbout() },
            onOpenPrivacyPolicy = { viewModel.openPrivacyPolicy() }
        )
    }
}

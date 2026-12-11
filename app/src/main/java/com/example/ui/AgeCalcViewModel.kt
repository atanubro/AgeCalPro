package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgeCalcDatabase
import com.example.data.local.AgeCalcRepository
import com.example.data.local.CalculationHistoryEntity
import com.example.data.local.CalculatorModuleType
import com.example.data.local.SavedBirthdayEntity
import com.example.data.local.SavedProfileEntity
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.SettingsRepository
import com.example.data.prefs.UserSettings
import com.example.domain.calendar.LeapDayConvention
import com.example.notifications.BirthdayReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab {
    HOME,
    HISTORY,
    TOOLS,
    SETTINGS
}

sealed class ActiveScreen {
    data object RootTabs : ActiveScreen()
    data class Calculator(
        val module: CalculatorModuleType,
        val prefillPayload: Map<String, String> = emptyMap(),
        val editHistoryId: Long? = null
    ) : ActiveScreen()
    data object HowToUse : ActiveScreen()
    data object About : ActiveScreen()
    data object PrivacyPolicy : ActiveScreen()
}

class AgeCalcViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AgeCalcDatabase.getInstance(application)
    private val repository = AgeCalcRepository(database.ageCalcDao())
    private val settingsRepository = SettingsRepository(application)

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val history: StateFlow<List<CalculationHistoryEntity>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profiles: StateFlow<List<SavedProfileEntity>> = repository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val birthdays: StateFlow<List<SavedBirthdayEntity>> = repository.birthdaysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _activeScreen = MutableStateFlow<ActiveScreen>(ActiveScreen.RootTabs)
    val activeScreen: StateFlow<ActiveScreen> = _activeScreen.asStateFlow()

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        _activeScreen.value = ActiveScreen.RootTabs
    }

    fun openModule(
        module: CalculatorModuleType,
        prefillPayload: Map<String, String> = emptyMap(),
        editHistoryId: Long? = null
    ) {
        _activeScreen.value = ActiveScreen.Calculator(module, prefillPayload, editHistoryId)
    }

    fun openHowToUse() {
        _activeScreen.value = ActiveScreen.HowToUse
    }

    fun openAbout() {
        _activeScreen.value = ActiveScreen.About
    }

    fun openPrivacyPolicy() {
        _activeScreen.value = ActiveScreen.PrivacyPolicy
    }

    fun navigateBack(): Boolean {
        return if (_activeScreen.value != ActiveScreen.RootTabs) {
            _activeScreen.value = ActiveScreen.RootTabs
            true
        } else if (_selectedTab.value != MainTab.HOME) {
            _selectedTab.value = MainTab.HOME
            true
        } else {
            false
        }
    }

    // --- Settings Actions ---
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { settingsRepository.setLanguageCode(code) }
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSaveHistoryEnabled(enabled) }
    }

    fun setLeapDayConvention(convention: LeapDayConvention) {
        viewModelScope.launch {
            settingsRepository.setLeapDayConvention(convention)
            // Reschedule active birthday reminders with updated leap-day rule
            val ctx = getApplication<Application>()
            repository.getEnabledReminderBirthdays().forEach { b ->
                BirthdayReminderScheduler.scheduleReminder(ctx, b, convention)
            }
        }
    }

    fun setLargeTextMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLargeTextMode(enabled) }
    }

    // --- History Actions ---
    fun recordCalculation(
        module: CalculatorModuleType,
        title: String,
        summaryLine: String,
        detailReport: String,
        payload: Map<String, String>,
        editHistoryId: Long? = null
    ) {
        if (!settings.value.saveHistoryEnabled && editHistoryId == null) return
        viewModelScope.launch {
            val encodedPayload = encodePayload(payload)
            if (editHistoryId != null) {
                repository.updateHistory(
                    CalculationHistoryEntity(
                        id = editHistoryId,
                        moduleType = module.name,
                        title = title,
                        summaryLine = summaryLine,
                        detailReport = detailReport,
                        inputPayload = encodedPayload,
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            } else {
                repository.saveHistory(
                    CalculationHistoryEntity(
                        moduleType = module.name,
                        title = title,
                        summaryLine = summaryLine,
                        detailReport = detailReport,
                        inputPayload = encodedPayload
                    )
                )
            }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { repository.clearAllHistory() }
    }

    fun repeatOrEditHistory(entry: CalculationHistoryEntity, isEdit: Boolean) {
        val module = runCatching { CalculatorModuleType.valueOf(entry.moduleType) }
            .getOrDefault(CalculatorModuleType.AGE)
        val payload = decodePayload(entry.inputPayload)
        openModule(
            module = module,
            prefillPayload = payload,
            editHistoryId = if (isEdit) entry.id else null
        )
    }

    // --- Saved Profile Actions ---
    fun saveProfile(name: String, dobIso: String, joiningIso: String? = null, note: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveProfile(
                SavedProfileEntity(
                    name = name.trim(),
                    dobIso = dobIso,
                    dateOfJoiningIso = joiningIso?.takeIf { it.isNotBlank() },
                    note = note.trim()
                )
            )
        }
    }

    fun deleteProfile(profile: SavedProfileEntity) {
        viewModelScope.launch { repository.deleteProfile(profile) }
    }

    // --- Saved Birthday Actions ---
    fun saveBirthday(birthday: SavedBirthdayEntity) {
        viewModelScope.launch {
            val id = if (birthday.id == 0L) {
                repository.saveBirthday(birthday)
            } else {
                repository.updateBirthday(birthday)
                birthday.id
            }
            val saved = birthday.copy(id = id)
            BirthdayReminderScheduler.scheduleReminder(
                getApplication(),
                saved,
                settings.value.leapDayConvention
            )
        }
    }

    fun deleteBirthday(birthday: SavedBirthdayEntity) {
        viewModelScope.launch {
            BirthdayReminderScheduler.cancelReminder(getApplication(), birthday.id)
            repository.deleteBirthday(birthday)
        }
    }

    companion object {
        fun encodePayload(map: Map<String, String>): String =
            map.entries.joinToString("\n") { (k, v) ->
                "${k.replace("\n", " ")}=${v.replace("\n", " ")}"
            }

        fun decodePayload(encoded: String): Map<String, String> {
            if (encoded.isBlank()) return emptyMap()
            return encoded.lines().mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx) to line.substring(idx + 1)
            }.toMap()
        }
    }
}

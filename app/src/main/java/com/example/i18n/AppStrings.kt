package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.calendar.CalculationError
import com.example.domain.calendar.DateParseError
import com.example.domain.calendar.Weekday

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "हिन्दी", "Hindi"),
    BENGALI("bn", "বাংলা", "Bengali"),
    ASSAMESE("as", "অসমীয়া", "Assamese"),
    ODIA("or", "ଓଡ଼ିଆ", "Odia"),
    MARATHI("mr", "मराठी", "Marathi"),
    GUJARATI("gu", "ગુજરાતી", "Gujarati"),
    TAMIL("ta", "தமிழ்", "Tamil"),
    TELUGU("te", "తెలుగు", "Telugu"),
    KANNADA("kn", "ಕನ್ನಡ", "Kannada"),
    MALAYALAM("ml", "മലയാളം", "Malayalam"),
    PUNJABI("pa", "ਪੰਜਾਬੀ", "Punjabi"),
    URDU("ur", "اردو", "Urdu", isRtl = true);

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class AppStrings(
    // Branding & Navigation
    val appName: String,
    val appFullTitle: String,
    val tagline: String,
    val offlineBadge: String,
    val navHome: String,
    val navHistory: String,
    val navTools: String,
    val navSettings: String,
    val back: String,
    val close: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val edit: String,
    val repeat: String,
    val search: String,
    val today: String,

    // 6 Primary Modules
    val modAgeCalculator: String,
    val modAgeSubtitle: String,
    val modDateDifference: String,
    val modDateDiffSubtitle: String,
    val modAgeEligibility: String,
    val modEligibilitySubtitle: String,
    val modRetirement: String,
    val modRetirementSubtitle: String,
    val modDateArithmetic: String,
    val modDateArithmeticSubtitle: String,
    val modBirthday: String,
    val modBirthdaySubtitle: String,

    // Common Fields & Actions
    val nameOptional: String,
    val dateOfBirth: String,
    val calculateAgeAt: String,
    val startDate: String,
    val endDate: String,
    val cutOffDate: String,
    val selectDate: String,
    val dateHintDdMmYyyy: String,
    val calculate: String,
    val reset: String,
    val copy: String,
    val share: String,
    val exportPdf: String,
    val exportCsv: String,
    val saveProfile: String,
    val loadProfile: String,
    val copiedToClipboard: String,
    val savedToHistory: String,
    val profileSaved: String,

    // Units & Calendar
    val years: String,
    val months: String,
    val weeks: String,
    val days: String,
    val hours: String,
    val minutes: String,
    val seconds: String,
    val monday: String,
    val tuesday: String,
    val wednesday: String,
    val thursday: String,
    val friday: String,
    val saturday: String,
    val sunday: String,

    // Age Calculator Results
    val yourExactAge: String,
    val totalCompletedYears: String,
    val totalCompletedMonths: String,
    val totalWeeksAndDays: String,
    val totalElapsedDays: String,
    val dateBasedEquivalentsTitle: String,
    val dateBasedEquivalentsNote: String,
    val dayOfBirth: String,
    val nextBirthday: String,
    val remainingUntilBirthday: String,
    val ageOnNextBirthday: String,
    val happyBirthdayToday: String,

    // Date Difference
    val includeEndDate: String,
    val excludeEndDate: String,
    val calendarDuration: String,
    val totalDaysLabel: String,
    val reversedDatesNote: String,

    // Age Eligibility
    val minimumAgeLimit: String,
    val maximumAgeLimit: String,
    val ageRelaxation: String,
    val actualAgeOnCutoff: String,
    val applicableMaxAge: String,
    val eligible: String,
    val notEligible: String,
    val permissibleDobRange: String,
    val reasonUnderage: String,
    val reasonOverage: String,
    val reasonEligible: String,
    val presetGeneral: String,
    val presetObc: String,
    val presetScSt: String,
    val presetPwbd: String,

    // Retirement Calculator
    val retirementAge: String,
    val dateOfJoining: String,
    val dateOfJoiningOptional: String,
    val retirementRuleLabel: String,
    val ruleOnBirthday: String,
    val ruleLastDayOfMonth: String,
    val rulePrevMonthIfFirst: String,
    val rulePrevMonthLastDay: String,
    val retirementDate: String,
    val totalServiceDuration: String,
    val completedServiceDuration: String,
    val remainingServiceDuration: String,
    val retirementCountdown: String,
    val alreadyRetired: String,

    // Date Add / Subtract
    val add: String,
    val subtract: String,
    val resultDate: String,
    val weekdayLabel: String,
    val totalDaysShifted: String,

    // Birthday Calculator
    val nextBirthdayCountdown: String,
    val upcomingBirthdayWeekday: String,
    val previousBirthdayDate: String,
    val upcomingBirthdaysList: String,
    val savedBirthdays: String,
    val addBirthday: String,
    val personName: String,
    val relationship: String,
    val birthdayReminder: String,
    val reminderOnDay: String,
    val reminder1DayBefore: String,
    val reminder3DaysBefore: String,
    val noSavedBirthdays: String,

    // History & Profiles
    val historyTitle: String,
    val profilesTitle: String,
    val searchHistoryHint: String,
    val noHistoryYet: String,
    val noProfilesYet: String,
    val clearHistory: String,
    val clearHistoryConfirm: String,
    val historyCleared: String,

    // Settings, How to Use, About, Privacy Policy
    val settingsTitle: String,
    val languageLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val saveHistoryToggle: String,
    val saveHistorySubtitle: String,
    val leapDayConventionLabel: String,
    val leapFeb28: String,
    val leapMar1: String,
    val leapOnly: String,
    val largeTextToggle: String,
    val largeTextSubtitle: String,
    val howToUseTitle: String,
    val howToUseBody: String,
    val aboutTitle: String,
    val aboutBody: String,
    val privacyPolicyTitle: String,
    val privacyPolicyBody: String,

    // Validation & Error Messages
    val errEmptyDate: String,
    val errInvalidFormat: String,
    val errInvalidCalendarDate: String,
    val errYearOutOfRange: String,
    val errDobAfterTarget: String,
    val errFutureDob: String,
    val errCutoffBeforeDob: String,
    val errMinExceedsMax: String,
    val errInvalidRetirementAge: String,
    val errJoiningBeforeDob: String,
    val errJoiningAfterRetirement: String,
    val errDateOutOfRange: String
) {
    fun weekdayName(weekday: Weekday): String = when (weekday) {
        Weekday.MONDAY -> monday
        Weekday.TUESDAY -> tuesday
        Weekday.WEDNESDAY -> wednesday
        Weekday.THURSDAY -> thursday
        Weekday.FRIDAY -> friday
        Weekday.SATURDAY -> saturday
        Weekday.SUNDAY -> sunday
    }

    fun parseErrorText(error: DateParseError): String = when (error) {
        DateParseError.EMPTY -> errEmptyDate
        DateParseError.INVALID_FORMAT -> errInvalidFormat
        DateParseError.INVALID_CALENDAR_DATE -> errInvalidCalendarDate
        DateParseError.YEAR_OUT_OF_RANGE -> errYearOutOfRange
    }

    fun calculationErrorText(error: CalculationError): String = when (error) {
        CalculationError.DOB_AFTER_TARGET_DATE -> errDobAfterTarget
        CalculationError.FUTURE_DOB -> errFutureDob
        CalculationError.CUTOFF_BEFORE_DOB -> errCutoffBeforeDob
        CalculationError.MIN_AGE_EXCEEDS_MAX_AGE -> errMinExceedsMax
        CalculationError.INVALID_RETIREMENT_AGE -> errInvalidRetirementAge
        CalculationError.JOINING_BEFORE_DOB -> errJoiningBeforeDob
        CalculationError.JOINING_AFTER_RETIREMENT -> errJoiningAfterRetirement
        CalculationError.DATE_OUT_OF_RANGE -> errDateOutOfRange
    }
}

object LocalizationRegistry {
    fun forLanguage(language: AppLanguage): AppStrings = when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.HINDI -> HindiStrings
        AppLanguage.BENGALI -> BengaliStrings
        AppLanguage.ASSAMESE -> AssameseStrings
        AppLanguage.ODIA -> OdiaStrings
        AppLanguage.MARATHI -> MarathiStrings
        AppLanguage.GUJARATI -> GujaratiStrings
        AppLanguage.TAMIL -> TamilStrings
        AppLanguage.TELUGU -> TeluguStrings
        AppLanguage.KANNADA -> KannadaStrings
        AppLanguage.MALAYALAM -> MalayalamStrings
        AppLanguage.PUNJABI -> PunjabiStrings
        AppLanguage.URDU -> UrduStrings
    }

    fun forCode(code: String): AppStrings = forLanguage(AppLanguage.fromCode(code))
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

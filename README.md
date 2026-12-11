# AgeCalc Pro – Age & Date Calculator

**Tagline:** Calculate Age with Accuracy

AgeCalc Pro is a 100% offline, privacy-first Android application built with Kotlin, Jetpack Compose, Material Design 3, and Room SQLite database. It uses true proleptic Gregorian calendar arithmetic (never dividing days by 365 or 365.25) to deliver exact calculations for age, government exam eligibility, retirement/superannuation, date differences, date arithmetic, and family birthday reminders.

## Features

1. **Age Calculator**: Exact years, months, days, total completed years/months, total weeks + remaining days, total elapsed days, clearly labeled date-based equivalent hours/minutes/seconds, day of birth, next birthday date & weekday, countdown, and age on next birthday.
2. **Date Difference Calculator**: Years, months, weeks, and days between any two dates with an Include/Exclude end date toggle.
3. **Age Eligibility Calculator**: Tailored for government jobs, competitive exams, school admissions, and recruitment — supports minimum/maximum age limits, Y/M/D age relaxation (with General/OBC/SC-ST/PwBD quick presets), eligibility status, exact underage/overage variance, and permissible DOB range.
4. **Retirement Calculator**: Configurable retirement age (58/60/62/65 or custom), optional date of joining, total/completed/remaining service durations, service progress bar, countdown in days, and 4 superannuation rules (on exact birthday, last day of birth month, previous month's last day if born on the 1st, and last day of previous month).
5. **Date Addition & Subtraction**: Add or subtract years, months, weeks, and days with exact calendar clamping and resulting weekday.
6. **Birthday Calculator**: Next birthday countdown, upcoming weekday, previous birthday, next 5 upcoming birthdays, saved family/friends birthdays, and optional offline local notification reminders.
7. **History, Profiles & Export**: Automatic local SQLite history, search, repeat, edit, delete, saved reusable profiles, Copy, Share, native PDF report export, and UTF-8 CSV history export.
8. **13 Indian Languages**: English, Hindi, Bengali, Assamese, Odia, Marathi, Gujarati, Tamil, Telugu, Kannada, Malayalam, Punjabi, and Urdu (with automatic RTL layout).
9. **Accessible Material 3 UI**: Navy blue, crisp white, and teal palette, Light/Dark/System themes, Large Accessible Text mode for elderly users, responsive phone & tablet layouts, and full Android back navigation.

## Build Instructions

```bash
# Run all unit and Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (requires signing keystore env vars or local upload keystore)
./gradlew :app:assembleRelease

# Build Google Play Android App Bundle (AAB)
./gradlew :app:bundleRelease
```

## Privacy & Permissions

- **Zero Internet Permission**: Works 100% offline.
- **Zero Storage Permissions**: PDF and CSV exports use Android `FileProvider` and Storage Access Framework (SAF).
- **Optional Notification Permission**: `POST_NOTIFICATIONS` is requested at runtime only when enabling a local birthday reminder on Android 13+.

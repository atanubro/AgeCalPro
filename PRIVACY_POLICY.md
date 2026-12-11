# Privacy Policy — AgeCalc Pro – Age & Date Calculator

**Effective Date:** December 10, 2026

AgeCalc Pro ("the App") is designed as a 100% offline utility that respects your privacy completely.

## 1. No Personal Data Collection
- We do **not** collect, store on external servers, analyze, sell, or share any personal information.
- Names, dates of birth, dates of joining, saved profiles, saved birthdays, and calculation history entered in the App never leave your device.

## 2. 100% Offline Operation
- The App does not require an internet connection, account registration, login, or third-party analytics SDKs.
- The App does not request the `INTERNET` permission.

## 3. Local Device Storage Only
- Calculation history, saved profiles, and saved birthdays are stored locally inside your Android device's private application sandbox using Room (SQLite) and Jetpack DataStore.
- You have complete control: you can disable automatic history saving or permanently clear all saved history at any time in **Settings**.

## 4. Minimal Permissions
- **Notifications (`POST_NOTIFICATIONS`, Android 13+):** Requested strictly at runtime and only if you opt in to local birthday reminders.
- **PDF & CSV Exports:** Handled securely via Android `FileProvider` and system file pickers without requiring broad storage permissions (`READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE`).

## 5. Contact
For questions regarding this Privacy Policy, please contact the app publisher via the Google Play Store listing support email.

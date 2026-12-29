# RupeeTrack

Indian bank SMS expense tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room + KSP**, and **DataStore Preferences**.

## Features
- **Home Screen**: Date-grouped transactions showing merchant name, bank/account badge (e.g., `HDFC ••4821` or `Cash`), time, and color-coded amounts (`-₹500` red / `+₹2,000` green).
- **SMS Auto-Parsing**: Reads and listens for HDFC, SBI, Kotak, ICICI, Axis, UPI, and credit card SMS alerts while rejecting OTPs, spam, promos, failed/declined alerts, and bill reminders.
- **Search & Filter**: Search by merchant, bank, note, category, or amount + filter chips (`All`, `Credit`, `Debit`, and category filters).
- **Analytics Screen**: Interactive Compose Donut Chart (tap slices or legend rows to inspect) + Monthly Budget Progress Bar (default ₹20,000 with amber warning at 80%+ and red alert at 100%+).
- **Transaction Detail Bottom Sheet**: Inspect original raw SMS text, edit category, add custom notes, toggle **Exclude from Spend**, or delete transactions.
- **Manual Cash Entry**: Floating Action Button (`+`) on Home to log cash debit/credit expenses.

## Tech Stack
- Gradle 8.8 / AGP `8.5.2`
- Kotlin `2.0.20` + Compose Compiler plugin
- KSP `2.0.20-1.0.25`
- Room `2.6.1` (with exported schema)
- Compose BOM `2024.09.02` (Material 3)
- DataStore Preferences `1.1.1`
- JUnit `4.13.2`

## Build & Test
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

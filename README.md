# Mera Karcha — Offline Personal Expense Tracker

> A private, 100% offline Android expense tracker built with Kotlin, Jetpack Compose, Room, and DataStore — featuring a District-inspired aesthetic (**System theme by default** with Dark & Light modes), Indian Rupee (`₹`) numbering (`1,23,456`), interactive custom Canvas charts, adaptive phone/foldable/tablet layouts, offline reminders, PIN recovery, and zero-crash local JSON/CSV backups.

---

## Screenshots

| Home Dashboard | Add Expense Keypad | Analytics & Charts | Settings, Lock & Backup |
| :---: | :---: | :---: | :---: |
| ![Home Dashboard](docs/images/home_dashboard.jpg) | ![Add Expense Keypad](docs/images/add_expense_sheet.jpg) | ![Analytics & Charts](docs/images/stats_analytics.jpg) | ![Settings Backup Security](docs/images/settings_backup_security.jpg) |

---

## Architecture Diagram

Mera Karcha follows **MVVM + Clean Architecture** with unidirectional reactive state (`StateFlow` / `Flow`) and **zero network dependencies**.

![Mera Karcha Architecture Diagram](docs/images/architecture_diagram.jpg)

```mermaid
flowchart TB
    subgraph UI["UI Layer — Jetpack Compose & Material 3"]
        MAIN["MainActivity (SplashScreen, Edge-to-Edge, SharedTransitionLayout)"]
        SCREENS["HomeScreen • StatsScreen • SearchScreen • SettingsScreen"]
        SHEETS["AddEditExpenseSheet • ExpenseDetailScreen • AppLockOverlay"]
        CHARTS["Custom Canvas Charts (Donut, Bar, Budget Ring)"]
        NAV["FloatingPillNavBar (Compact) / AdaptiveSideNavRail (Medium & Expanded)"]
    end

    subgraph STATE["State & Domain Layer"]
        VM["MainViewModel (StateFlow, UiNotice, Pagination = 20/page)"]
        UTILS["IndianCurrencyFormatter (1,23,456) • DateGroupingUtils"]
        MODELS["Domain Models (Expense, Category, AppSettings, ThemeMode.SYSTEM)"]
    end

    subgraph REPO["Repository Layer"]
        ER["ExpenseRepository (Single Source of Truth)"]
    end

    subgraph DATA["100% Offline Data & System Layer"]
        ROOM["Room SQLite (MeraKarchaDatabase, ExpenseDao, CategoryDao)"]
        DS["Jetpack DataStore (Theme, Budget, SHA-256 PIN & Recovery Hash)"]
        BKP["BackupManager + BackupCodec (Local Vault, MediaStore Downloads, SAF, FileProvider)"]
        NOTIF["NotificationHelper + ReminderScheduler (AlarmManager + BootCompletedReceiver)"]
        BIO["AndroidX BiometricPrompt"]
    end

    MAIN --> SCREENS & SHEETS & NAV
    SCREENS --> CHARTS
    SCREENS & SHEETS --> VM
    VM --> UTILS & MODELS
    VM --> ER
    ER --> ROOM & DS & BKP
    VM --> NOTIF
    SHEETS --> BIO
    NOTIF --> ROOM & DS
```

---

## Key Features

- **100% Offline & Zero Tracking**: No `INTERNET` permission, no network calls, no analytics, and no account login. Every rupee stays on your device.
- **System Theme by Default (+ Dark & Light)**: Automatically matches your Android system appearance (`ThemeMode.SYSTEM`) out of the box, with instant switching to **Dark** (`#0B0B0F` obsidian) or clean **Light** mode in Settings.
- **Clean Fresh Start**: Launches with `₹0` spent and 9 default categories (Food, Travel, Groceries, Bills, Shopping, Rent, Health, Entertainment, Other). Optional demo transactions can be loaded manually anytime in Settings.
- **Indian Currency Formatting**: Native lakh/crore grouping (`₹1,23,456` and `₹1,23,456.50`), compact KPI notation (`₹1.2L`, `₹18.5K`), and a live-formatted custom haptic numeric keypad.
- **Responsive Multi-Device Layouts**:
  - **Compact (`< 600dp`)**: Floating pill bottom navigation bar with a central morphing `+` orb and adaptive `FlowRow` headers.
  - **Medium (`600dp – 839dp`)**: Adaptive vertical **Side Navigation Rail** and constrained fluid columns.
  - **Expanded (`>= 840dp`)**: Two-pane canonical layouts on **Home**, **Stats**, and **Search**, plus side-by-side form and keypad in **Add/Edit Expense** (`>= 680dp`).
- **SQLite Pagination**: Incremental Room `LIMIT`-based pagination (`20` transactions per page) with automatic scroll loading and a **Load more** footer.
- **Custom Canvas Analytics**:
  - **Weekly / Monthly / Yearly** period toggle.
  - Interactive **Donut Chart** (tap slices to inspect spend & share).
  - Interactive **Bar Chart** (tap bars for daily/monthly totals + dashed average line).
- **Budget Progress Ring & Local Alerts**: Visual progress ring on Home with contextual warnings and local notifications at `>= 80%` and `>= 100%`.
- **Time-to-Time Offline Reminders**: Local `AlarmManager` notifications (**Every 6h**, **Twice daily**, or **Daily**) rescheduled automatically after reboot via `BootCompletedReceiver`.
- **Search & Multi-Filter**: Filter by keyword, category (multi-select), payment mode (`UPI`, `Card`, `Cash`), and date presets or custom date range.
- **Offline Backup & Restore (Vault + Downloads + SAF)**:
  - **Save Offline Backup Now**: 1-tap zero-crash export directly to `Downloads/MeraKarcha/` (Android 10+ MediaStore) and the app's local backup vault.
  - **Restore from Saved Backups / Browse Files**: Restore from saved `.json` or `.csv` files directly or via Android Storage Access Framework (`OpenDocument`), and share files locally via `FileProvider`.
- **Optional App Lock & Forgot PIN Recovery**: `BiometricPrompt` authentication with a SHA-256 hashed 4-digit PIN, optional recovery question/answer, Change/Reset PIN in Settings, and biometric/recovery unlock if forgotten.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 + Shared Element Transitions |
| **Typography** | Local bundled Google Fonts (`Outfit` + `Plus Jakarta Sans`) |
| **Persistence** | Room (SQLite + KSP) & Jetpack DataStore Preferences |
| **Concurrency** | Kotlin Coroutines & Reactive `StateFlow` / `Flow` |
| **Architecture** | Clean Architecture + MVVM (`ViewModel` + `Repository`) |
| **Security** | AndroidX `BiometricPrompt` + SHA-256 PIN & Recovery Hash |
| **Backup** | Local Vault (`filesDir/backups`), `MediaStore.Downloads`, SAF & `FileProvider` |
| **Notifications** | `NotificationCompat` + `AlarmManager` + `BootCompletedReceiver` |
| **Min / Target SDK** | `minSdk = 26` (Android 8.0) / `targetSdk = 36` |

### Project Structure

```text
├── docs/images/                                # README screenshots & architecture diagram
├── README.md                                   # Project overview, architecture & setup
├── USER_MANUAL.md                              # End-user guide
└── app/src/main/
    ├── AndroidManifest.xml                     # Zero network permissions; notifications & FileProvider
    ├── res/xml/file_paths.xml                  # FileProvider config for local backup sharing
    └── java/com/padmakar/merakarcha/
        ├── MainActivity.kt                     # SplashScreen API, adaptive nav, SharedTransitionLayout, lock gate
        ├── MeraKarchaApp.kt                    # Manual DI container (Database, DataStore, BackupManager, Repository)
        ├── data/
        │   ├── backup/BackupManager.kt         # Local vault, MediaStore Downloads, SAF & JSON/CSV BackupCodec
        │   ├── local/
        │   │   ├── Converters.kt               # Room TypeConverter for PaymentMode
        │   │   ├── DatabaseSeeder.kt           # 9 default categories + optional demo data helper
        │   │   ├── MeraKarchaDatabase.kt       # Room database singleton
        │   │   ├── dao/                        # CategoryDao & ExpenseDao (with paginated queries)
        │   │   └── entity/                     # CategoryEntity & ExpenseEntity
        │   ├── preferences/SettingsDataStore.kt# Budget, System-default theme, reminders, PIN & recovery hash
        │   └── repository/ExpenseRepository.kt # Unified repository over Room, DataStore & BackupManager
        ├── domain/
        │   ├── model/Models.kt                 # Domain models, enums, filters, settings
        │   └── util/
        │       ├── DateGroupingUtils.kt        # Day grouping, filter logic, stats aggregation
        │       └── IndianCurrencyFormatter.kt  # Lakh/crore formatting and keypad parsing
        ├── notifications/
        │   ├── NotificationHelper.kt           # Offline notification channels & budget/reminder alerts
        │   ├── ReminderScheduler.kt            # AlarmManager scheduling
        │   ├── ExpenseReminderReceiver.kt      # Periodic reminder trigger
        │   └── BootCompletedReceiver.kt        # Reschedules alarms after device reboot
        └── ui/
            ├── components/                     # CategoryVisuals, PremiumSurfaces, BudgetProgressRing, ExpenseListRow, Nav bars
            ├── screens/                        # Home, AddEditExpense, ExpenseDetail, Stats, Search, Settings, AppLock, Splash
            ├── theme/                          # Color, Type, Shape, MotionTokens, Theme (System default)
            └── viewmodel/MainViewModel.kt      # Reactive StateFlow, backup state & pagination state
```

---

## Build & Run

### Prerequisites
- **Android Studio** (Ladybug or newer) with JDK 11+
- Android SDK Platform 36 (`minSdk = 26`)

### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/<your-username>/mera-karcha.git
   cd mera-karcha
   ```
2. Build debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
3. Run JVM unit tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. Install and launch on a connected device or emulator directly from Android Studio (**Run `'app'`**).

---

## Documentation
- End-user guide: see [`USER_MANUAL.md`](USER_MANUAL.md)

---

## Privacy Guarantee
`AndroidManifest.xml` declares **zero network permissions**. All database queries, charts, reminders, backups, and biometric checks execute locally on-device.

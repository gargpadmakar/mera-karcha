# Mera Karcha — Offline Personal Expense Tracker

> A private, 100% offline Android expense tracker built with Kotlin, Jetpack Compose, Room, and DataStore — featuring a District-inspired dark-first aesthetic, Indian Rupee (`₹`) numbering (`1,23,456`), interactive custom Canvas charts, adaptive phone/foldable/tablet layouts, and paginated SQLite history.

---

## Key Features

- **100% Offline & Zero Tracking**: No `INTERNET` permission, no network calls, no analytics, and no account login. Every rupee stays on your device.
- **District-Inspired Dark-First UI**: Deep `#0B0B0F` canvas, elevated obsidian cards (`24dp` corners with subtle inner glow), vivid violet-to-magenta accent gradients, and an optional clean light theme.
- **Indian Currency Formatting**: Native lakh/crore grouping (`₹1,23,456` and `₹1,23,456.50`), compact KPI notation (`₹1.2L`, `₹18.5K`), and live formatted custom numeric keypad.
- **Responsive Multi-Device Layouts**:
  - **Compact (`< 600dp`)**: Floating pill bottom navigation bar with a central morphing `+` orb.
  - **Medium (`600dp – 839dp`)**: Adaptive vertical **Side Navigation Rail** and constrained fluid content columns.
  - **Expanded (`>= 840dp`)**: Two-pane canonical layouts on **Home**, **Stats**, and **Search**, plus side-by-side form and keypad in **Add/Edit Expense** (`>= 680dp`).
- **SQLite Pagination**: Incremental Room `LIMIT`-based pagination (`20` transactions per page) with automatic infinite scroll detection and a manual **Load more** footer.
- **Custom Canvas Analytics**:
  - **Weekly / Monthly / Yearly** period toggle.
  - Interactive **Donut Chart** (tap slices to inspect spend & share).
  - Interactive **Bar Chart** (tap bars for daily/monthly totals + dashed average line).
- **Budget Progress Ring & 80% Soft Alert**: Visual progress ring on Home with contextual warnings at `>= 80%` and `>= 100%`.
- **Search & Multi-Filter**: Filter by keyword, category (multi-select), payment mode (`UPI`, `Card`, `Cash`), and date presets or custom date range.
- **Offline Backup & Restore (SAF)**: Export and import full **JSON** backups (with categories and budget) or **CSV** spreadsheets using Android's Storage Access Framework.
- **Optional App Lock**: `BiometricPrompt` authentication with a local SHA-256 hashed 4-digit PIN fallback.

---

## Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI** | Jetpack Compose + Material 3 + Shared Element Transitions |
| **Typography** | Local bundled Google Fonts (`Outfit` + `Plus Jakarta Sans`) |
| **Persistence** | Room (SQLite + KSP) & Jetpack DataStore Preferences |
| **Concurrency** | Kotlin Coroutines & Reactive `StateFlow` / `Flow` |
| **Architecture** | Clean Architecture + MVVM (`ViewModel` + `Repository`) |
| **Security** | AndroidX `BiometricPrompt` + SHA-256 PIN |
| **Backup** | Android Storage Access Framework (`CreateDocument` / `OpenDocument`) |
| **Min / Target SDK** | `minSdk = 26` (Android 8.0) / `targetSdk = 36` |

### Project Structure

```text
app/src/main/java/com/padmakar/merakarcha/
├── MainActivity.kt                         # SplashScreen API, adaptive nav, SharedTransitionLayout, lock gate
├── MeraKarchaApp.kt                        # Manual DI container (Database, DataStore, BackupManager, Repository)
├── data/
│   ├── backup/BackupManager.kt             # Offline JSON & CSV export/import via SAF
│   ├── local/
│   │   ├── Converters.kt                   # Room TypeConverter for PaymentMode
│   │   ├── DatabaseSeeder.kt               # 9 default categories + realistic sample data
│   │   ├── MeraKarchaDatabase.kt           # Room database singleton
│   │   ├── dao/                            # CategoryDao & ExpenseDao (with paginated queries)
│   │   └── entity/                         # CategoryEntity & ExpenseEntity
│   ├── preferences/SettingsDataStore.kt    # Budget, theme, seed flag, and PIN hash
│   └── repository/ExpenseRepository.kt     # Unified repository over Room, DataStore & BackupManager
├── domain/
│   ├── model/Models.kt                     # Domain models, enums, filters, settings
│   └── util/
│       ├── DateGroupingUtils.kt            # Day grouping, filter logic, stats aggregation
│       └── IndianCurrencyFormatter.kt      # Lakh/crore formatting and keypad parsing
└── ui/
    ├── components/                         # CategoryVisuals, PremiumSurfaces, BudgetProgressRing, ExpenseListRow, Nav bars
    ├── screens/                            # Home, AddEditExpense, ExpenseDetail, Stats, Search, Settings, AppLock, Splash
    ├── theme/                              # Color, Type, Shape, MotionTokens, Theme
    └── viewmodel/MainViewModel.kt          # Reactive StateFlow + pagination state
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
`AndroidManifest.xml` declares **zero network permissions**. All database queries, charts, backups, and biometric checks execute locally on-device.

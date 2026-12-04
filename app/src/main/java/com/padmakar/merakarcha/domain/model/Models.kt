package com.padmakar.merakarcha.domain.model

enum class PaymentMode(val storageKey: String) {
    UPI("UPI"),
    CARD("CARD"),
    CASH("CASH");

    companion object {
        fun fromKey(key: String): PaymentMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: UPI
    }
}

data class Category(
    val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorStartHex: Long,
    val colorEndHex: Long,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

data class Expense(
    val id: Long = 0L,
    val amountPaise: Long,
    val categoryId: Long,
    val note: String,
    val timestampMillis: Long,
    val paymentMode: PaymentMode,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val amountRupees: Double
        get() = amountPaise / 100.0
}

data class ExpenseWithCategory(
    val expense: Expense,
    val category: Category
)

enum class StatsPeriod {
    WEEKLY,
    MONTHLY,
    YEARLY
}

enum class ThemeMode(val storageKey: String) {
    DARK("DARK"),
    LIGHT("LIGHT"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class ReminderFrequency(
    val storageKey: String,
    val label: String,
    val intervalMillis: Long
) {
    EVERY_6_HOURS("6H", "Every 6h", 6L * 60L * 60L * 1000L),
    TWICE_DAILY("12H", "Twice daily", 12L * 60L * 60L * 1000L),
    DAILY("24H", "Daily", 24L * 60L * 60L * 1000L);

    companion object {
        fun fromKey(key: String): ReminderFrequency =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: TWICE_DAILY
    }
}

data class AppSettings(
    val monthlyBudgetPaise: Long = 25_000_00L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLockEnabled: Boolean = false,
    val pinHash: String? = null,
    val pinRecoveryQuestion: String? = null,
    val pinRecoveryAnswerHash: String? = null,
    val notificationsEnabled: Boolean = false,
    val reminderFrequency: ReminderFrequency = ReminderFrequency.TWICE_DAILY,
    val budgetAlertsEnabled: Boolean = true,
    val lastAlertedBudgetMonth: String? = null,
    val lastAlertedBudgetThreshold: Int = 0,
    val hasSeededSampleData: Boolean = false
)

enum class DateRangePreset {
    ALL,
    THIS_WEEK,
    THIS_MONTH,
    LAST_30_DAYS,
    CUSTOM
}

data class ExpenseFilter(
    val query: String = "",
    val selectedCategoryIds: Set<Long> = emptySet(),
    val paymentMode: PaymentMode? = null,
    val dateRangePreset: DateRangePreset = DateRangePreset.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            selectedCategoryIds.isNotEmpty() ||
            paymentMode != null ||
            dateRangePreset != DateRangePreset.ALL
}

package com.padmakar.merakarcha.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.padmakar.merakarcha.domain.model.AppSettings
import com.padmakar.merakarcha.domain.model.ReminderFrequency
import com.padmakar.merakarcha.domain.model.ThemeMode
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mera_karcha_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val MONTHLY_BUDGET_PAISE = longPreferencesKey("monthly_budget_paise")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_RECOVERY_QUESTION = stringPreferencesKey("pin_recovery_question")
        val PIN_RECOVERY_ANSWER_HASH = stringPreferencesKey("pin_recovery_answer_hash")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_FREQUENCY = stringPreferencesKey("reminder_frequency")
        val BUDGET_ALERTS_ENABLED = booleanPreferencesKey("budget_alerts_enabled")
        val LAST_ALERTED_BUDGET_MONTH = stringPreferencesKey("last_alerted_budget_month")
        val LAST_ALERTED_BUDGET_THRESHOLD = intPreferencesKey("last_alerted_budget_threshold")
        val HAS_SEEDED_SAMPLE_DATA = booleanPreferencesKey("has_seeded_sample_data")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            monthlyBudgetPaise = prefs[Keys.MONTHLY_BUDGET_PAISE] ?: 25_000_00L,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.storageKey),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH],
            pinRecoveryQuestion = prefs[Keys.PIN_RECOVERY_QUESTION],
            pinRecoveryAnswerHash = prefs[Keys.PIN_RECOVERY_ANSWER_HASH],
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            reminderFrequency = ReminderFrequency.fromKey(
                prefs[Keys.REMINDER_FREQUENCY] ?: ReminderFrequency.TWICE_DAILY.storageKey
            ),
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS_ENABLED] ?: true,
            lastAlertedBudgetMonth = prefs[Keys.LAST_ALERTED_BUDGET_MONTH],
            lastAlertedBudgetThreshold = prefs[Keys.LAST_ALERTED_BUDGET_THRESHOLD] ?: 0,
            hasSeededSampleData = prefs[Keys.HAS_SEEDED_SAMPLE_DATA] ?: false
        )
    }

    suspend fun setMonthlyBudgetPaise(budgetPaise: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET_PAISE] = budgetPaise.coerceAtLeast(0L)
            // Reset alert watermark if budget is raised/changed so future threshold checks stay accurate
            prefs[Keys.LAST_ALERTED_BUDGET_THRESHOLD] = 0
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun enableAppLockWithPin(
        pin: String,
        recoveryQuestion: String? = null,
        recoveryAnswer: String? = null
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = sha256(pin)
            prefs[Keys.APP_LOCK_ENABLED] = true
            if (recoveryAnswer != null) {
                val normalizedAnswer = recoveryAnswer.trim().lowercase(Locale.ROOT)
                val cleanQuestion = recoveryQuestion?.trim().orEmpty()
                if (cleanQuestion.isNotEmpty() && normalizedAnswer.isNotEmpty()) {
                    prefs[Keys.PIN_RECOVERY_QUESTION] = cleanQuestion
                    prefs[Keys.PIN_RECOVERY_ANSWER_HASH] = sha256(normalizedAnswer)
                } else {
                    prefs.remove(Keys.PIN_RECOVERY_QUESTION)
                    prefs.remove(Keys.PIN_RECOVERY_ANSWER_HASH)
                }
            }
        }
    }

    suspend fun disableAppLock() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
        }
    }

    suspend fun resetForgotPinAndDisableLock() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_RECOVERY_QUESTION)
            prefs.remove(Keys.PIN_RECOVERY_ANSWER_HASH)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setReminderFrequency(frequency: ReminderFrequency) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.REMINDER_FREQUENCY] = frequency.storageKey
        }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BUDGET_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun recordBudgetAlert(monthKey: String, threshold: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_ALERTED_BUDGET_MONTH] = monthKey
            prefs[Keys.LAST_ALERTED_BUDGET_THRESHOLD] = threshold
        }
    }

    suspend fun markSeeded() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_SAMPLE_DATA] = true
        }
    }

    fun verifyPin(rawPin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        return sha256(rawPin) == storedHash
    }

    fun verifyRecoveryAnswer(rawAnswer: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        val normalized = rawAnswer.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return false
        return sha256(normalized) == storedHash
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

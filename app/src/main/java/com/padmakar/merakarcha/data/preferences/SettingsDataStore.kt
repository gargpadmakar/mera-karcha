package com.padmakar.merakarcha.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.padmakar.merakarcha.domain.model.AppSettings
import com.padmakar.merakarcha.domain.model.ThemeMode
import java.security.MessageDigest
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
        val HAS_SEEDED_SAMPLE_DATA = booleanPreferencesKey("has_seeded_sample_data")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            monthlyBudgetPaise = prefs[Keys.MONTHLY_BUDGET_PAISE] ?: 25_000_00L,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.storageKey),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH],
            hasSeededSampleData = prefs[Keys.HAS_SEEDED_SAMPLE_DATA] ?: false
        )
    }

    suspend fun setMonthlyBudgetPaise(budgetPaise: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET_PAISE] = budgetPaise.coerceAtLeast(0L)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun enableAppLockWithPin(pin: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = sha256(pin)
            prefs[Keys.APP_LOCK_ENABLED] = true
        }
    }

    suspend fun disableAppLock() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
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

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

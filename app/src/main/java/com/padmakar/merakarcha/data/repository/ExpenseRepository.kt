package com.padmakar.merakarcha.data.repository

import android.net.Uri
import com.padmakar.merakarcha.data.backup.BackupManager
import com.padmakar.merakarcha.data.backup.BackupPayload
import com.padmakar.merakarcha.data.backup.BackupResult
import com.padmakar.merakarcha.data.backup.ImportedExpenseRow
import com.padmakar.merakarcha.data.backup.LocalBackupFile
import com.padmakar.merakarcha.data.local.DatabaseSeeder
import com.padmakar.merakarcha.data.local.dao.CategoryDao
import com.padmakar.merakarcha.data.local.dao.ExpenseDao
import com.padmakar.merakarcha.data.local.entity.CategoryEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseWithCategoryTuple
import com.padmakar.merakarcha.data.preferences.SettingsDataStore
import com.padmakar.merakarcha.domain.model.AppSettings
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ExpenseRepository(
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao,
    private val settingsDataStore: SettingsDataStore,
    private val backupManager: BackupManager
) {

    val categories: Flow<List<Category>> = categoryDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val expensesWithCategory: Flow<List<ExpenseWithCategory>> =
        expenseDao.observeAllWithCategory().map { list ->
            list.map { it.toDomain() }
        }

    fun observeMonthPaged(
        startMillis: Long,
        endMillis: Long,
        limit: Int
    ): Flow<List<ExpenseWithCategory>> =
        expenseDao.observeMonthPagedWithCategory(startMillis, endMillis, limit).map { list ->
            list.map { it.toDomain() }
        }

    fun observeMonthCount(startMillis: Long, endMillis: Long): Flow<Int> =
        expenseDao.observeMonthCount(startMillis, endMillis)

    fun observeMonthTotalPaise(startMillis: Long, endMillis: Long): Flow<Long> =
        expenseDao.observeMonthTotalPaise(startMillis, endMillis)

    val settings: Flow<AppSettings> = settingsDataStore.settings

    suspend fun ensureInitialized() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DatabaseSeeder.defaultCategories())
        }
    }

    suspend fun seedSampleExpenses() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DatabaseSeeder.defaultCategories())
        }
        val categoryMap = categoryDao.getAllOnce().associate { it.name to it.id }
        expenseDao.insertAll(DatabaseSeeder.sampleExpenses(categoryMap))
    }

    suspend fun addExpense(expense: Expense): Long {
        return expenseDao.insert(expense.toEntity())
    }

    suspend fun updateExpense(expense: Expense) {
        expenseDao.update(expense.toEntity())
    }

    suspend fun deleteExpenseById(id: Long) {
        expenseDao.deleteById(id)
    }

    suspend fun restoreDeletedExpense(expense: Expense): Long {
        return expenseDao.insert(expense.toEntity())
    }

    suspend fun clearAllExpenses() {
        expenseDao.deleteAll()
    }

    suspend fun addCustomCategory(
        name: String,
        iconKey: String,
        colorStartHex: Long,
        colorEndHex: Long
    ): Long {
        val current = categoryDao.getAllOnce()
        val nextSort = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1
        return categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                iconKey = iconKey,
                colorStartHex = colorStartHex,
                colorEndHex = colorEndHex,
                isDefault = false,
                sortOrder = nextSort
            )
        )
    }

    suspend fun deleteCustomCategory(categoryId: Long) {
        val categories = categoryDao.getAllOnce()
        val target = categories.firstOrNull { it.id == categoryId } ?: return
        if (target.isDefault) return
        val fallback = categories.firstOrNull { it.name.equals("Other", ignoreCase = true) }
            ?: categories.firstOrNull { it.id != categoryId }
            ?: return
        expenseDao.reassignCategory(oldCategoryId = categoryId, newCategoryId = fallback.id)
        categoryDao.deleteById(categoryId)
    }

    suspend fun setMonthlyBudgetPaise(paise: Long) = settingsDataStore.setMonthlyBudgetPaise(paise)

    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)

    suspend fun enableAppLockWithPin(
        pin: String,
        recoveryQuestion: String? = null,
        recoveryAnswer: String? = null
    ) = settingsDataStore.enableAppLockWithPin(pin, recoveryQuestion, recoveryAnswer)

    suspend fun disableAppLock() = settingsDataStore.disableAppLock()

    suspend fun resetForgotPinAndDisableLock() = settingsDataStore.resetForgotPinAndDisableLock()

    fun verifyPin(rawPin: String, storedHash: String?): Boolean =
        settingsDataStore.verifyPin(rawPin, storedHash)

    fun verifyRecoveryAnswer(rawAnswer: String, storedHash: String?): Boolean =
        settingsDataStore.verifyRecoveryAnswer(rawAnswer, storedHash)

    suspend fun setNotificationsEnabled(enabled: Boolean) =
        settingsDataStore.setNotificationsEnabled(enabled)

    suspend fun setReminderFrequency(frequency: com.padmakar.merakarcha.domain.model.ReminderFrequency) =
        settingsDataStore.setReminderFrequency(frequency)

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) =
        settingsDataStore.setBudgetAlertsEnabled(enabled)

    suspend fun recordBudgetAlert(monthKey: String, threshold: Int) =
        settingsDataStore.recordBudgetAlert(monthKey, threshold)

    suspend fun getTotalPaiseBetween(startMillis: Long, endMillis: Long): Long =
        expenseDao.getTotalPaiseBetween(startMillis, endMillis)

    fun listLocalBackups(): List<LocalBackupFile> = backupManager.listLocalBackups()

    fun deleteLocalBackup(absolutePath: String): Boolean = backupManager.deleteLocalBackup(absolutePath)

    fun getBackupShareUri(absolutePath: String): Uri? = backupManager.getShareUri(absolutePath)

    suspend fun exportJson(uri: Uri): BackupResult {
        val cats = categoryDao.getAllOnce().map { it.toDomain() }
        val exps = expenseDao.getAllWithCategoryOnce().map { it.toDomain() }
        val budget = settingsDataStore.settings.first().monthlyBudgetPaise
        return backupManager.exportJson(uri, cats, exps, budget)
    }

    suspend fun exportJsonToDevice(): BackupResult {
        val cats = categoryDao.getAllOnce().map { it.toDomain() }
        val exps = expenseDao.getAllWithCategoryOnce().map { it.toDomain() }
        val budget = settingsDataStore.settings.first().monthlyBudgetPaise
        return backupManager.exportJsonToDevice(cats, exps, budget)
    }

    suspend fun exportCsv(uri: Uri): BackupResult {
        val exps = expenseDao.getAllWithCategoryOnce().map { it.toDomain() }
        return backupManager.exportCsv(uri, exps)
    }

    suspend fun exportCsvToDevice(): BackupResult {
        val exps = expenseDao.getAllWithCategoryOnce().map { it.toDomain() }
        return backupManager.exportCsvToDevice(exps)
    }

    suspend fun importJson(uri: Uri): BackupResult =
        applyJsonBackupResult(backupManager.importJson(uri))

    suspend fun importJsonFile(absolutePath: String): BackupResult =
        applyJsonBackupResult(backupManager.importJsonFile(absolutePath))

    private suspend fun applyJsonBackupResult(result: Result<BackupPayload>): BackupResult {
        return result.fold(
            onSuccess = { payload ->
                var addedCategories = 0
                payload.categories.forEach { cat ->
                    if (categoryDao.findByName(cat.name) == null) {
                        categoryDao.insert(cat.copy(id = 0L))
                        addedCategories++
                    }
                }
                val insertedCount = insertImportedRows(payload.expenses)
                payload.monthlyBudgetPaise?.let { settingsDataStore.setMonthlyBudgetPaise(it) }
                val message = when {
                    insertedCount > 0 -> "Restored $insertedCount expenses from JSON."
                    addedCategories > 0 || payload.monthlyBudgetPaise != null ->
                        "Restored budget & categories (0 expenses in backup)."
                    else -> "Backup file contained 0 expenses."
                }
                BackupResult(true, insertedCount, message)
            },
            onFailure = { err ->
                BackupResult(false, message = "JSON restore failed: ${err.localizedMessage ?: "Invalid format"}")
            }
        )
    }

    suspend fun importCsv(uri: Uri): BackupResult =
        applyCsvBackupResult(backupManager.importCsv(uri))

    suspend fun importCsvFile(absolutePath: String): BackupResult =
        applyCsvBackupResult(backupManager.importCsvFile(absolutePath))

    private suspend fun applyCsvBackupResult(result: Result<List<ImportedExpenseRow>>): BackupResult {
        return result.fold(
            onSuccess = { rows ->
                if (rows.isEmpty()) {
                    BackupResult(false, 0, "No valid expense rows found in CSV file.")
                } else {
                    val insertedCount = insertImportedRows(rows)
                    BackupResult(true, insertedCount, "Imported $insertedCount expenses from CSV.")
                }
            },
            onFailure = { err ->
                BackupResult(false, message = "CSV import failed: ${err.localizedMessage ?: "Invalid format"}")
            }
        )
    }

    private suspend fun insertImportedRows(rows: List<ImportedExpenseRow>): Int {
        if (rows.isEmpty()) return 0
        val existingByName = categoryDao.getAllOnce()
            .associateBy { it.name.lowercase() }
            .toMutableMap()

        val entities = rows.map { row ->
            val key = row.categoryName.lowercase()
            val cat = existingByName[key] ?: run {
                val created = CategoryEntity(
                    name = row.categoryName,
                    iconKey = "other",
                    colorStartHex = 0xFF8B5CF6,
                    colorEndHex = 0xFFEC4899,
                    isDefault = false,
                    sortOrder = existingByName.size
                )
                val newId = categoryDao.insert(created)
                val saved = created.copy(id = newId)
                existingByName[key] = saved
                saved
            }
            ExpenseEntity(
                amountPaise = row.amountPaise,
                categoryId = cat.id,
                note = row.note,
                timestampMillis = row.timestampMillis,
                paymentMode = row.paymentMode
            )
        }
        expenseDao.insertAll(entities)
        return entities.size
    }

    private fun CategoryEntity.toDomain() = Category(
        id = id,
        name = name,
        iconKey = iconKey,
        colorStartHex = colorStartHex,
        colorEndHex = colorEndHex,
        isDefault = isDefault,
        sortOrder = sortOrder
    )

    private fun Expense.toEntity() = ExpenseEntity(
        id = id,
        amountPaise = amountPaise,
        categoryId = categoryId,
        note = note,
        timestampMillis = timestampMillis,
        paymentMode = paymentMode,
        createdAtMillis = createdAtMillis
    )

    private fun ExpenseWithCategoryTuple.toDomain() = ExpenseWithCategory(
        expense = Expense(
            id = expense.id,
            amountPaise = expense.amountPaise,
            categoryId = expense.categoryId,
            note = expense.note,
            timestampMillis = expense.timestampMillis,
            paymentMode = expense.paymentMode,
            createdAtMillis = expense.createdAtMillis
        ),
        category = category.toDomain()
    )
}

package com.padmakar.merakarcha.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.padmakar.merakarcha.MeraKarchaApp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.data.repository.ExpenseRepository
import com.padmakar.merakarcha.domain.model.AppSettings
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.DateRangePreset
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.model.ExpenseFilter
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.PaymentMode
import com.padmakar.merakarcha.domain.model.ReminderFrequency
import com.padmakar.merakarcha.domain.model.StatsPeriod
import com.padmakar.merakarcha.domain.model.ThemeMode
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import com.padmakar.merakarcha.domain.util.DayGroup
import com.padmakar.merakarcha.domain.util.StatsSummary
import com.padmakar.merakarcha.notifications.NotificationHelper
import com.padmakar.merakarcha.notifications.ReminderScheduler
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    HOME,
    STATS,
    SEARCH,
    SETTINGS
}

sealed interface ExpenseSheetState {
    data object Hidden : ExpenseSheetState
    data object Add : ExpenseSheetState
    data class Edit(val expenseWithCategory: ExpenseWithCategory) : ExpenseSheetState
}

sealed interface UiNotice {
    data class Message(val text: String) : UiNotice
    data class UndoDelete(val deletedExpense: Expense) : UiNotice
}

data class BackupStatus(
    val isSuccess: Boolean,
    val message: String
)

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.HOME,
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val categories: List<Category> = emptyList(),
    val allExpenses: List<ExpenseWithCategory> = emptyList(),
    val monthlyExpenses: List<ExpenseWithCategory> = emptyList(),
    val totalMonthCount: Int = 0,
    val hasMoreHome: Boolean = false,
    val dayGroups: List<DayGroup> = emptyList(),
    val monthTotalPaise: Long = 0L,
    val todayTotalPaise: Long = 0L,
    val budgetProgress: Float = 0f,
    val isBudgetWarning80: Boolean = false,
    val isBudgetOver100: Boolean = false,
    val statsPeriod: StatsPeriod = StatsPeriod.MONTHLY,
    val statsSummary: StatsSummary = DateGroupingUtils.computeStats(emptyList(), StatsPeriod.MONTHLY, YearMonth.now()),
    val filter: ExpenseFilter = ExpenseFilter(),
    val filteredExpenses: List<ExpenseWithCategory> = emptyList(),
    val totalFilteredCount: Int = 0,
    val hasMoreSearch: Boolean = false,
    val filteredDayGroups: List<DayGroup> = emptyList(),
    val filteredTotalPaise: Long = 0L,
    val settings: AppSettings = AppSettings(),
    val isLocked: Boolean = false,
    val isBackupBusy: Boolean = false,
    val backupStatus: BackupStatus? = null,
    val lastSavedBackupPath: String? = null,
    val localBackups: List<com.padmakar.merakarcha.data.backup.LocalBackupFile> = emptyList(),
    val selectedDetailId: Long? = null,
    val sheetState: ExpenseSheetState = ExpenseSheetState.Hidden
) {
    val selectedDetailExpense: ExpenseWithCategory?
        get() = selectedDetailId?.let { id -> allExpenses.firstOrNull { it.expense.id == id } }
}

private data class NavInteractionState(
    val isReady: Boolean = false,
    val selectedTab: AppTab = AppTab.HOME,
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val homeLimit: Int = MainViewModel.PAGE_SIZE,
    val searchLimit: Int = MainViewModel.PAGE_SIZE,
    val statsPeriod: StatsPeriod = StatsPeriod.MONTHLY,
    val filter: ExpenseFilter = ExpenseFilter(),
    val isUnlockedSession: Boolean = false,
    val isBackupBusy: Boolean = false,
    val backupStatus: BackupStatus? = null,
    val lastSavedBackupPath: String? = null,
    val localBackups: List<com.padmakar.merakarcha.data.backup.LocalBackupFile> = emptyList(),
    val selectedDetailId: Long? = null,
    val sheetState: ExpenseSheetState = ExpenseSheetState.Hidden
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository =
        (application as MeraKarchaApp).repository

    private val navState = MutableStateFlow(NavInteractionState())
    private val _notices = MutableSharedFlow<UiNotice>(extraBufferCapacity = 4)
    val notices = _notices.asSharedFlow()

    private val todayLabel = application.getString(R.string.day_today)
    private val yesterdayLabel = application.getString(R.string.day_yesterday)

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val initialSettings = repository.settings.first()
            val app = getApplication<Application>()
            if (initialSettings.notificationsEnabled) {
                if (NotificationHelper.hasNotificationPermission(app)) {
                    ReminderScheduler.scheduleReminders(app, initialSettings.reminderFrequency)
                } else {
                    ReminderScheduler.cancelReminders(app)
                }
            }
            val existingBackups = repository.listLocalBackups()
            navState.update {
                it.copy(
                    isReady = true,
                    isUnlockedSession = !initialSettings.appLockEnabled,
                    localBackups = existingBackups
                )
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 20
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val monthPagedFlow = navState
        .map { it.selectedYearMonth to it.homeLimit }
        .distinctUntilChanged()
        .flatMapLatest { (ym, limit) ->
            val (start, end) = DateGroupingUtils.monthBounds(ym)
            combine(
                repository.observeMonthPaged(start, end, limit),
                repository.observeMonthCount(start, end),
                repository.observeMonthTotalPaise(start, end)
            ) { pagedList, totalCount, monthTotal ->
                Triple(pagedList, totalCount, monthTotal)
            }
        }

    val uiState: StateFlow<MainUiState> = combine(
        repository.categories,
        repository.expensesWithCategory,
        monthPagedFlow,
        repository.settings,
        navState
    ) { categories, allExpenses, monthPaged, settings, nav ->
        val (monthlyPagedExpenses, totalMonthCount, monthTotal) = monthPaged

        val (todayStart, todayEnd) = DateGroupingUtils.todayBounds()
        val todayTotal = allExpenses
            .filter { it.expense.timestampMillis in todayStart until todayEnd }
            .sumOf { it.expense.amountPaise }

        val budget = settings.monthlyBudgetPaise
        val progress = if (budget > 0L) {
            (monthTotal.toFloat() / budget.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }
        val isWarning80 = budget > 0L && progress >= 0.80f && progress < 1.0f
        val isOver100 = budget > 0L && progress >= 1.0f

        val dayGroups = DateGroupingUtils.groupByDay(monthlyPagedExpenses, todayLabel, yesterdayLabel)
        val statsSummary = DateGroupingUtils.computeStats(allExpenses, nav.statsPeriod, nav.selectedYearMonth)

        val allFiltered = DateGroupingUtils.applyFilter(allExpenses, nav.filter)
        val pagedFiltered = allFiltered.take(nav.searchLimit)
        val filteredGroups = DateGroupingUtils.groupByDay(pagedFiltered, todayLabel, yesterdayLabel)
        val filteredTotal = allFiltered.sumOf { it.expense.amountPaise }

        MainUiState(
            isLoading = !nav.isReady,
            selectedTab = nav.selectedTab,
            selectedYearMonth = nav.selectedYearMonth,
            categories = categories,
            allExpenses = allExpenses,
            monthlyExpenses = monthlyPagedExpenses,
            totalMonthCount = totalMonthCount,
            hasMoreHome = monthlyPagedExpenses.size < totalMonthCount,
            dayGroups = dayGroups,
            monthTotalPaise = monthTotal,
            todayTotalPaise = todayTotal,
            budgetProgress = progress,
            isBudgetWarning80 = isWarning80,
            isBudgetOver100 = isOver100,
            statsPeriod = nav.statsPeriod,
            statsSummary = statsSummary,
            filter = nav.filter,
            filteredExpenses = pagedFiltered,
            totalFilteredCount = allFiltered.size,
            hasMoreSearch = pagedFiltered.size < allFiltered.size,
            filteredDayGroups = filteredGroups,
            filteredTotalPaise = filteredTotal,
            settings = settings,
            isLocked = settings.appLockEnabled && !nav.isUnlockedSession,
            isBackupBusy = nav.isBackupBusy,
            backupStatus = nav.backupStatus,
            lastSavedBackupPath = nav.lastSavedBackupPath,
            localBackups = nav.localBackups,
            selectedDetailId = nav.selectedDetailId,
            sheetState = nav.sheetState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun loadMoreHomeExpenses() {
        navState.update { state ->
            state.copy(homeLimit = state.homeLimit + PAGE_SIZE)
        }
    }

    fun loadMoreSearchExpenses() {
        navState.update { state ->
            state.copy(searchLimit = state.searchLimit + PAGE_SIZE)
        }
    }

    fun selectTab(tab: AppTab) {
        navState.update { it.copy(selectedTab = tab, selectedDetailId = null) }
    }

    fun openExpenseDetail(expenseId: Long) {
        navState.update { it.copy(selectedDetailId = expenseId) }
    }

    fun closeExpenseDetail() {
        navState.update { it.copy(selectedDetailId = null) }
    }

    fun openAddSheet() {
        navState.update { it.copy(sheetState = ExpenseSheetState.Add) }
    }

    fun openEditSheet(item: ExpenseWithCategory) {
        navState.update { it.copy(sheetState = ExpenseSheetState.Edit(item)) }
    }

    fun closeSheet() {
        navState.update { it.copy(sheetState = ExpenseSheetState.Hidden) }
    }

    fun previousMonth() {
        navState.update {
            it.copy(
                selectedYearMonth = it.selectedYearMonth.minusMonths(1),
                homeLimit = PAGE_SIZE
            )
        }
    }

    fun nextMonth() {
        navState.update {
            it.copy(
                selectedYearMonth = it.selectedYearMonth.plusMonths(1),
                homeLimit = PAGE_SIZE
            )
        }
    }

    fun setStatsPeriod(period: StatsPeriod) {
        navState.update { it.copy(statsPeriod = period) }
    }

    fun updateSearchQuery(query: String) {
        navState.update {
            it.copy(
                filter = it.filter.copy(query = query),
                searchLimit = PAGE_SIZE
            )
        }
    }

    fun toggleFilterCategory(categoryId: Long) {
        navState.update { state ->
            val next = state.filter.selectedCategoryIds.toMutableSet()
            if (!next.add(categoryId)) next.remove(categoryId)
            state.copy(
                filter = state.filter.copy(selectedCategoryIds = next),
                searchLimit = PAGE_SIZE
            )
        }
    }

    fun setFilterPaymentMode(mode: PaymentMode?) {
        navState.update {
            it.copy(
                filter = it.filter.copy(paymentMode = mode),
                searchLimit = PAGE_SIZE
            )
        }
    }

    fun setFilterDatePreset(preset: DateRangePreset, startMillis: Long? = null, endMillis: Long? = null) {
        navState.update {
            it.copy(
                filter = it.filter.copy(
                    dateRangePreset = preset,
                    customStartMillis = startMillis,
                    customEndMillis = endMillis
                ),
                searchLimit = PAGE_SIZE
            )
        }
    }

    fun clearFilters() {
        navState.update { it.copy(filter = ExpenseFilter(), searchLimit = PAGE_SIZE) }
    }

    fun saveExpense(
        existingId: Long? = null,
        amountPaise: Long,
        categoryId: Long,
        note: String,
        timestampMillis: Long,
        paymentMode: PaymentMode
    ) {
        viewModelScope.launch {
            if (existingId != null && existingId > 0L) {
                repository.updateExpense(
                    Expense(
                        id = existingId,
                        amountPaise = amountPaise,
                        categoryId = categoryId,
                        note = note.trim(),
                        timestampMillis = timestampMillis,
                        paymentMode = paymentMode
                    )
                )
            } else {
                repository.addExpense(
                    Expense(
                        amountPaise = amountPaise,
                        categoryId = categoryId,
                        note = note.trim(),
                        timestampMillis = timestampMillis,
                        paymentMode = paymentMode
                    )
                )
            }
            navState.update { it.copy(sheetState = ExpenseSheetState.Hidden) }
            checkAndSendBudgetAlertIfNeeded()
        }
    }

    private suspend fun checkAndSendBudgetAlertIfNeeded() {
        val currentSettings = repository.settings.first()
        if (!currentSettings.notificationsEnabled || !currentSettings.budgetAlertsEnabled) return
        val budget = currentSettings.monthlyBudgetPaise
        if (budget <= 0L) return

        val app = getApplication<Application>()
        if (!NotificationHelper.hasNotificationPermission(app)) return

        val currentMonth = YearMonth.now()
        val (monthStart, monthEnd) = DateGroupingUtils.monthBounds(currentMonth)
        val monthTotal = repository.getTotalPaiseBetween(monthStart, monthEnd)
        val ratio = monthTotal.toDouble() / budget.toDouble()
        val threshold = when {
            ratio >= 1.0 -> 100
            ratio >= 0.80 -> 80
            else -> 0
        }
        val monthKey = currentMonth.toString()
        val alreadyAlerted = currentSettings.lastAlertedBudgetMonth == monthKey &&
            currentSettings.lastAlertedBudgetThreshold >= threshold
        if (threshold > 0 && !alreadyAlerted) {
            NotificationHelper.showBudgetAlert(
                context = app,
                percentUsed = (ratio * 100.0).roundToInt(),
                monthTotalPaise = monthTotal,
                budgetPaise = budget,
                isOver100 = threshold >= 100
            )
            repository.recordBudgetAlert(monthKey, threshold)
        }
    }

    fun deleteExpenseWithUndo(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpenseById(expense.id)
            if (navState.value.selectedDetailId == expense.id) {
                navState.update { it.copy(selectedDetailId = null) }
            }
            _notices.emit(UiNotice.UndoDelete(expense))
        }
    }

    fun undoDelete(expense: Expense) {
        viewModelScope.launch {
            repository.restoreDeletedExpense(expense)
        }
    }

    fun addCustomCategory(
        name: String,
        iconKey: String,
        colorStartHex: Long,
        colorEndHex: Long,
        onCreated: ((Long) -> Unit)? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.addCustomCategory(name, iconKey, colorStartHex, colorEndHex)
            onCreated?.invoke(newId)
        }
    }

    fun deleteCustomCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId)
        }
    }

    fun setMonthlyBudgetPaise(paise: Long) {
        viewModelScope.launch {
            repository.setMonthlyBudgetPaise(paise)
            _notices.emit(UiNotice.Message("Monthly budget updated"))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun enableAppLockWithPin(
        pin: String,
        recoveryQuestion: String? = null,
        recoveryAnswer: String? = null
    ) {
        viewModelScope.launch {
            val wasEnabled = uiState.value.settings.appLockEnabled
            repository.enableAppLockWithPin(pin, recoveryQuestion, recoveryAnswer)
            navState.update { it.copy(isUnlockedSession = true) }
            _notices.emit(
                UiNotice.Message(if (wasEnabled) "PIN updated" else "App Lock enabled")
            )
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            repository.disableAppLock()
            navState.update { it.copy(isUnlockedSession = true) }
            _notices.emit(UiNotice.Message("App Lock disabled"))
        }
    }

    fun resetForgotPinAndUnlock() {
        viewModelScope.launch {
            repository.resetForgotPinAndDisableLock()
            navState.update { it.copy(isUnlockedSession = true) }
            _notices.emit(UiNotice.Message("PIN reset — you can set a new PIN anytime in Settings"))
        }
    }

    fun resetPinAfterRecovery(
        newPin: String,
        recoveryQuestion: String? = null,
        recoveryAnswer: String? = null
    ) {
        viewModelScope.launch {
            repository.enableAppLockWithPin(newPin, recoveryQuestion, recoveryAnswer)
            navState.update { it.copy(isUnlockedSession = true) }
            _notices.emit(UiNotice.Message("New PIN saved & unlocked"))
        }
    }

    fun verifyRecoveryAnswer(answer: String): Boolean {
        return repository.verifyRecoveryAnswer(answer, uiState.value.settings.pinRecoveryAnswerHash)
    }

    fun unlockWithBiometric() {
        navState.update { it.copy(isUnlockedSession = true) }
    }

    fun verifyAndUnlockPin(pin: String): Boolean {
        val valid = repository.verifyPin(pin, uiState.value.settings.pinHash)
        if (valid) {
            navState.update { it.copy(isUnlockedSession = true) }
        }
        return valid
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (enabled) {
                if (!NotificationHelper.hasNotificationPermission(app)) {
                    repository.setNotificationsEnabled(false)
                    ReminderScheduler.cancelReminders(app)
                    _notices.emit(UiNotice.Message(app.getString(R.string.notif_permission_denied)))
                    return@launch
                }
                val freq = uiState.value.settings.reminderFrequency
                NotificationHelper.createChannels(app)
                val scheduled = ReminderScheduler.scheduleReminders(app, freq)
                repository.setNotificationsEnabled(scheduled)
                if (scheduled) {
                    _notices.emit(UiNotice.Message("Offline reminders enabled (${freq.label})"))
                } else {
                    _notices.emit(UiNotice.Message(app.getString(R.string.notif_permission_denied)))
                }
            } else {
                repository.setNotificationsEnabled(false)
                ReminderScheduler.cancelReminders(app)
                _notices.emit(UiNotice.Message("Reminders turned off"))
            }
        }
    }

    fun setReminderFrequency(frequency: ReminderFrequency) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            repository.setReminderFrequency(frequency)
            if (uiState.value.settings.notificationsEnabled && NotificationHelper.hasNotificationPermission(app)) {
                ReminderScheduler.scheduleReminders(app, frequency)
            }
            _notices.emit(UiNotice.Message("Reminder schedule: ${frequency.label}"))
        }
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBudgetAlertsEnabled(enabled)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (!NotificationHelper.hasNotificationPermission(app)) {
                _notices.emit(UiNotice.Message(app.getString(R.string.notif_permission_denied)))
                return@launch
            }
            val (todayStart, todayEnd) = DateGroupingUtils.todayBounds()
            val (monthStart, monthEnd) = DateGroupingUtils.monthBounds(YearMonth.now())
            val todayTotal = repository.getTotalPaiseBetween(todayStart, todayEnd)
            val monthTotal = repository.getTotalPaiseBetween(monthStart, monthEnd)
            val sent = NotificationHelper.showPeriodicReminder(
                context = app,
                todayTotalPaise = todayTotal,
                monthTotalPaise = monthTotal,
                budgetPaise = uiState.value.settings.monthlyBudgetPaise
            )
            _notices.emit(
                UiNotice.Message(
                    if (sent) "Test notification sent" else app.getString(R.string.notif_permission_denied)
                )
            )
        }
    }

    fun showNotice(message: String) {
        viewModelScope.launch {
            _notices.emit(UiNotice.Message(message))
        }
    }

    fun exportJson(uri: Uri) {
        runBackupOperation { repository.exportJson(uri) }
    }

    fun exportJsonToDevice() {
        runBackupOperation { repository.exportJsonToDevice() }
    }

    fun importJson(uri: Uri) {
        runBackupOperation { repository.importJson(uri) }
    }

    fun importJsonFile(absolutePath: String) {
        runBackupOperation { repository.importJsonFile(absolutePath) }
    }

    fun exportCsv(uri: Uri) {
        runBackupOperation { repository.exportCsv(uri) }
    }

    fun exportCsvToDevice() {
        runBackupOperation { repository.exportCsvToDevice() }
    }

    fun importCsv(uri: Uri) {
        runBackupOperation { repository.importCsv(uri) }
    }

    fun importCsvFile(absolutePath: String) {
        runBackupOperation { repository.importCsvFile(absolutePath) }
    }

    fun deleteLocalBackup(absolutePath: String) {
        viewModelScope.launch {
            repository.deleteLocalBackup(absolutePath)
            val updated = repository.listLocalBackups()
            navState.update { it.copy(localBackups = updated) }
            _notices.emit(UiNotice.Message("Backup file deleted"))
        }
    }

    fun getBackupShareUri(absolutePath: String): Uri? = repository.getBackupShareUri(absolutePath)

    private fun runBackupOperation(block: suspend () -> com.padmakar.merakarcha.data.backup.BackupResult) {
        if (navState.value.isBackupBusy) return
        viewModelScope.launch {
            navState.update { it.copy(isBackupBusy = true) }
            try {
                val res = block()
                val updatedBackups = repository.listLocalBackups()
                navState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupStatus = BackupStatus(res.success, res.message),
                        lastSavedBackupPath = res.savedFilePath ?: it.lastSavedBackupPath,
                        localBackups = updatedBackups
                    )
                }
                _notices.emit(UiNotice.Message(res.message))
            } catch (e: Exception) {
                val errMsg = e.localizedMessage ?: "Backup operation failed."
                navState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupStatus = BackupStatus(false, errMsg)
                    )
                }
                _notices.emit(UiNotice.Message(errMsg))
            }
        }
    }

    fun seedSampleData() {
        viewModelScope.launch {
            repository.seedSampleExpenses()
            _notices.emit(UiNotice.Message("Sample transactions added"))
        }
    }

    fun clearAllExpenses() {
        viewModelScope.launch {
            repository.clearAllExpenses()
            navState.update { it.copy(selectedDetailId = null) }
            _notices.emit(UiNotice.Message("All expenses cleared"))
        }
    }
}

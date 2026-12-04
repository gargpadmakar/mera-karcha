package com.padmakar.merakarcha.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.padmakar.merakarcha.data.local.MeraKarchaDatabase
import com.padmakar.merakarcha.data.preferences.SettingsDataStore
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ExpenseReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settingsDataStore = SettingsDataStore(appContext)
                val settings = settingsDataStore.settings.first()
                if (!settings.notificationsEnabled || !NotificationHelper.hasNotificationPermission(appContext)) {
                    return@launch
                }

                val expenseDao = MeraKarchaDatabase.getInstance(appContext).expenseDao()
                val (todayStart, todayEnd) = DateGroupingUtils.todayBounds()
                val currentMonth = YearMonth.now()
                val (monthStart, monthEnd) = DateGroupingUtils.monthBounds(currentMonth)

                val todayTotal = expenseDao.getTotalPaiseBetween(todayStart, todayEnd)
                val monthTotal = expenseDao.getTotalPaiseBetween(monthStart, monthEnd)

                NotificationHelper.showPeriodicReminder(
                    context = appContext,
                    todayTotalPaise = todayTotal,
                    monthTotalPaise = monthTotal,
                    budgetPaise = settings.monthlyBudgetPaise
                )

                if (settings.budgetAlertsEnabled && settings.monthlyBudgetPaise > 0L) {
                    val ratio = monthTotal.toDouble() / settings.monthlyBudgetPaise.toDouble()
                    val threshold = when {
                        ratio >= 1.0 -> 100
                        ratio >= 0.80 -> 80
                        else -> 0
                    }
                    val monthKey = currentMonth.toString()
                    val alreadyAlerted = settings.lastAlertedBudgetMonth == monthKey &&
                        settings.lastAlertedBudgetThreshold >= threshold
                    if (threshold > 0 && !alreadyAlerted) {
                        val sent = NotificationHelper.showBudgetAlert(
                            context = appContext,
                            percentUsed = (ratio * 100.0).roundToInt(),
                            monthTotalPaise = monthTotal,
                            budgetPaise = settings.monthlyBudgetPaise,
                            isOver100 = threshold >= 100
                        )
                        if (sent) {
                            settingsDataStore.recordBudgetAlert(monthKey, threshold)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Never crash a background BroadcastReceiver
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val ACTION_PERIODIC_REMINDER = "com.padmakar.merakarcha.ACTION_PERIODIC_REMINDER"
    }
}

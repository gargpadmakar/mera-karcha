package com.padmakar.merakarcha.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.padmakar.merakarcha.domain.model.ReminderFrequency

object ReminderScheduler {

    private const val REQUEST_CODE_REMINDER = 4401

    fun scheduleReminders(context: Context, frequency: ReminderFrequency): Boolean {
        if (!NotificationHelper.hasNotificationPermission(context)) {
            cancelReminders(context)
            return false
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching {
            val pendingIntent = buildReminderPendingIntent(context)
            alarmManager.cancel(pendingIntent)

            val intervalMillis = frequency.intervalMillis
            val firstTriggerMillis = System.currentTimeMillis() + intervalMillis

            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstTriggerMillis,
                intervalMillis,
                pendingIntent
            )
            true
        }.getOrDefault(false)
    }

    fun cancelReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            alarmManager.cancel(buildReminderPendingIntent(context))
        }
    }

    private fun buildReminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ExpenseReminderReceiver::class.java).apply {
            action = ExpenseReminderReceiver.ACTION_PERIODIC_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

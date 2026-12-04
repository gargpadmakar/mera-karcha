package com.padmakar.merakarcha.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.padmakar.merakarcha.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsDataStore(appContext).settings.first()
                if (settings.notificationsEnabled && NotificationHelper.hasNotificationPermission(appContext)) {
                    ReminderScheduler.scheduleReminders(appContext, settings.reminderFrequency)
                }
            } catch (_: Throwable) {
                // Prevent boot receiver crashes on OEM devices
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}

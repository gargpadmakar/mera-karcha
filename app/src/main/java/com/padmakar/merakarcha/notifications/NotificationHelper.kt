package com.padmakar.merakarcha.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.padmakar.merakarcha.MainActivity
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import kotlin.math.roundToInt

object NotificationHelper {

    const val CHANNEL_REMINDERS = "spending_reminders"
    const val CHANNEL_BUDGET_ALERTS = "budget_alerts"

    private const val NOTIFICATION_ID_REMINDER = 1001
    private const val NOTIFICATION_ID_BUDGET = 1002

    fun createChannels(context: Context) {
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notif_channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_reminders_desc)
            }

            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET_ALERTS,
                context.getString(R.string.notif_channel_budget),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_budget_desc)
            }

            manager.createNotificationChannels(listOf(reminderChannel, budgetChannel))
        }
    }

    fun hasRuntimeNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            true
        }
    }

    fun areNotificationsEnabledInSystem(context: Context): Boolean {
        return runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(false)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return hasRuntimeNotificationPermission(context) && areNotificationsEnabledInSystem(context)
    }

    fun openAppNotificationSettings(context: Context): Boolean {
        val packageName = context.packageName
        val candidates = listOf(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        )
        for (intent in candidates) {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val canResolve = runCatching {
                intent.resolveActivity(context.packageManager) != null
            }.getOrDefault(false)
            if (canResolve) {
                val started = runCatching { context.startActivity(intent) }.isSuccess
                if (started) return true
            }
        }
        return false
    }

    @SuppressLint("MissingPermission")
    fun showPeriodicReminder(
        context: Context,
        todayTotalPaise: Long,
        monthTotalPaise: Long,
        budgetPaise: Long
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannels(context)

        val todayStr = IndianCurrencyFormatter.formatPaise(todayTotalPaise)
        val monthStr = IndianCurrencyFormatter.formatPaise(monthTotalPaise)
        val title = if (todayTotalPaise > 0L) {
            "Today's spend: $todayStr"
        } else {
            "Log today's expenses"
        }
        val body = buildString {
            if (todayTotalPaise == 0L) {
                append("No expenses logged today yet. ")
            }
            append("This month: $monthStr")
            if (budgetPaise > 0L) {
                val pct = ((monthTotalPaise.toDouble() / budgetPaise.toDouble()) * 100.0).roundToInt()
                append(" ($pct% of ${IndianCurrencyFormatter.formatCompact(budgetPaise)} budget)")
            }
            append(". Tap to add or review spends offline.")
        }

        return runCatching {
            val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_notification_rupee)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(createLaunchPendingIntent(context))
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REMINDER, notification)
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun showBudgetAlert(
        context: Context,
        percentUsed: Int,
        monthTotalPaise: Long,
        budgetPaise: Long,
        isOver100: Boolean
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannels(context)

        val spentStr = IndianCurrencyFormatter.formatPaise(monthTotalPaise)
        val limitStr = IndianCurrencyFormatter.formatPaise(budgetPaise)
        val title = if (isOver100) {
            "Monthly budget exceeded ($percentUsed%)"
        } else {
            "Budget alert: $percentUsed% used"
        }
        val body = if (isOver100) {
            val overStr = IndianCurrencyFormatter.formatPaise((monthTotalPaise - budgetPaise).coerceAtLeast(0L))
            "You've spent $spentStr — $overStr over your $limitStr monthly budget."
        } else {
            val leftStr = IndianCurrencyFormatter.formatPaise((budgetPaise - monthTotalPaise).coerceAtLeast(0L))
            "You've spent $spentStr of $limitStr. Only $leftStr remaining this month."
        }

        return runCatching {
            val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET_ALERTS)
                .setSmallIcon(R.drawable.ic_notification_rupee)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(createLaunchPendingIntent(context))
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BUDGET, notification)
            true
        }.getOrDefault(false)
    }

    private fun createLaunchPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

package com.padmakar.merakarcha

import android.Manifest
import android.app.Application
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.padmakar.merakarcha.domain.model.ReminderFrequency
import com.padmakar.merakarcha.notifications.NotificationHelper
import com.padmakar.merakarcha.notifications.ReminderScheduler
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
class ReminderPermissionRobolectricTest {

    @Test
    fun `reminders and alerts do not schedule or crash when POST_NOTIFICATIONS is denied`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertFalse(NotificationHelper.hasRuntimeNotificationPermission(app))
        assertFalse(NotificationHelper.hasNotificationPermission(app))
        assertFalse(ReminderScheduler.scheduleReminders(app, ReminderFrequency.TWICE_DAILY))
        assertFalse(
            NotificationHelper.showPeriodicReminder(
                context = app,
                todayTotalPaise = 15_000L,
                monthTotalPaise = 120_000L,
                budgetPaise = 250_000L
            )
        )
        assertFalse(
            NotificationHelper.showBudgetAlert(
                context = app,
                percentUsed = 85,
                monthTotalPaise = 85_000L,
                budgetPaise = 100_000L,
                isOver100 = false
            )
        )
    }

    @Test
    fun `reminders schedule cleanly when POST_NOTIFICATIONS is granted`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertTrue(NotificationHelper.hasRuntimeNotificationPermission(app))
        assertTrue(NotificationHelper.hasNotificationPermission(app))
        assertTrue(ReminderScheduler.scheduleReminders(app, ReminderFrequency.DAILY))
        assertTrue(
            NotificationHelper.showPeriodicReminder(
                context = app,
                todayTotalPaise = 0L,
                monthTotalPaise = 50_000L,
                budgetPaise = 200_000L
            )
        )
    }
}

package com.padmakar.merakarcha

import com.padmakar.merakarcha.domain.model.ReminderFrequency
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderAndSecurityTest {

    @Test
    fun `reminder frequency parses storage keys accurately`() {
        assertEquals(ReminderFrequency.EVERY_6_HOURS, ReminderFrequency.fromKey("6H"))
        assertEquals(ReminderFrequency.TWICE_DAILY, ReminderFrequency.fromKey("12H"))
        assertEquals(ReminderFrequency.DAILY, ReminderFrequency.fromKey("24H"))
        assertEquals(ReminderFrequency.TWICE_DAILY, ReminderFrequency.fromKey("unknown"))
    }

    @Test
    fun `reminder intervals match expected durations`() {
        assertEquals(6L * 3_600_000L, ReminderFrequency.EVERY_6_HOURS.intervalMillis)
        assertEquals(12L * 3_600_000L, ReminderFrequency.TWICE_DAILY.intervalMillis)
        assertEquals(24L * 3_600_000L, ReminderFrequency.DAILY.intervalMillis)
    }
}

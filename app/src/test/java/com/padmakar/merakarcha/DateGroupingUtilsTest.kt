package com.padmakar.merakarcha

import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.DateRangePreset
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.model.ExpenseFilter
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.PaymentMode
import com.padmakar.merakarcha.domain.model.StatsPeriod
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class DateGroupingUtilsTest {

    private val foodCat = Category(
        id = 1L,
        name = "Food",
        iconKey = "food",
        colorStartHex = 0xFFF97316,
        colorEndHex = 0xFFEF4444,
        isDefault = true
    )

    private val travelCat = Category(
        id = 2L,
        name = "Travel",
        iconKey = "travel",
        colorStartHex = 0xFF06B6D4,
        colorEndHex = 0xFF3B82F6,
        isDefault = true
    )

    @Test
    fun `filters by query category and payment mode accurately`() {
        val now = System.currentTimeMillis()
        val items = listOf(
            ExpenseWithCategory(
                Expense(1L, 340_00L, 1L, "Blue Tokai Coffee", now, PaymentMode.UPI),
                foodCat
            ),
            ExpenseWithCategory(
                Expense(2L, 890_00L, 2L, "Airport Cab", now - 60_000L, PaymentMode.CARD),
                travelCat
            )
        )

        val byQuery = DateGroupingUtils.applyFilter(items, ExpenseFilter(query = "coffee"))
        assertEquals(1, byQuery.size)
        assertEquals(1L, byQuery.first().expense.id)

        val byMode = DateGroupingUtils.applyFilter(items, ExpenseFilter(paymentMode = PaymentMode.CARD))
        assertEquals(1, byMode.size)
        assertEquals(2L, byMode.first().expense.id)

        val byPreset = DateGroupingUtils.applyFilter(items, ExpenseFilter(dateRangePreset = DateRangePreset.THIS_MONTH))
        assertEquals(2, byPreset.size)
    }

    @Test
    fun `computes category slices sorted descending`() {
        val now = System.currentTimeMillis()
        val items = listOf(
            ExpenseWithCategory(
                Expense(1L, 200_00L, 1L, "Lunch", now, PaymentMode.UPI),
                foodCat
            ),
            ExpenseWithCategory(
                Expense(2L, 800_00L, 2L, "Flight", now, PaymentMode.CARD),
                travelCat
            )
        )

        val summary = DateGroupingUtils.computeStats(items, StatsPeriod.MONTHLY, YearMonth.now())
        assertEquals(1_000_00L, summary.totalPaise)
        assertEquals(2, summary.slices.size)
        assertEquals("Travel", summary.slices[0].category.name)
        assertEquals(0.8f, summary.slices[0].percentage, 0.001f)
    }
}

package com.padmakar.merakarcha

import com.padmakar.merakarcha.data.backup.BackupCodec
import com.padmakar.merakarcha.data.local.DatabaseSeeder
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.PaymentMode
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    private val testZone = ZoneId.of("Asia/Kolkata")

    private val foodCategory = Category(
        id = 1L,
        name = "Food",
        iconKey = "food",
        colorStartHex = 0xFFF97316,
        colorEndHex = 0xFFEF4444,
        isDefault = true,
        sortOrder = 0
    )

    private val fitnessCategory = Category(
        id = 10L,
        name = "Fitness, Gym",
        iconKey = "health",
        colorStartHex = 0xFF22C55E,
        colorEndHex = 0xFF059669,
        isDefault = false,
        sortOrder = 9
    )

    @Test
    fun `json export and import round-trip preserves categories budget and special characters`() {
        val ts1 = LocalDateTime.of(2026, 5, 14, 9, 30, 0)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
        val expenses = listOf(
            ExpenseWithCategory(
                expense = Expense(
                    id = 42L,
                    amountPaise = 123_456_50L,
                    categoryId = foodCategory.id,
                    note = "Dinner \"Special\" — ₹1,234.50\nWith friends",
                    timestampMillis = ts1,
                    paymentMode = PaymentMode.UPI
                ),
                category = foodCategory
            ),
            ExpenseWithCategory(
                expense = Expense(
                    id = 43L,
                    amountPaise = 2_500_00L,
                    categoryId = fitnessCategory.id,
                    note = "Monthly pass",
                    timestampMillis = ts1 + 3_600_000L,
                    paymentMode = PaymentMode.CARD
                ),
                category = fitnessCategory
            )
        )

        val json = BackupCodec.encodeJson(
            categories = listOf(foodCategory, fitnessCategory),
            expenses = expenses,
            monthlyBudgetPaise = 30_000_00L,
            exportedAtMillis = 1_770_000_000_000L
        )

        val decoded = BackupCodec.decodeJson("\uFEFF$json")
        assertEquals(30_000_00L, decoded.monthlyBudgetPaise)
        assertEquals(2, decoded.categories.size)
        assertEquals("Fitness, Gym", decoded.categories[1].name)
        assertEquals(false, decoded.categories[1].isDefault)
        assertEquals(2, decoded.expenses.size)
        assertEquals(123_456_50L, decoded.expenses[0].amountPaise)
        assertEquals("Dinner \"Special\" — ₹1,234.50\nWith friends", decoded.expenses[0].note)
        assertEquals(PaymentMode.UPI, decoded.expenses[0].paymentMode)
        assertEquals(PaymentMode.CARD, decoded.expenses[1].paymentMode)
    }

    @Test
    fun `json decode respects null budget without overwriting to zero`() {
        val raw = """
            {
              "app": "Mera Karcha",
              "version": 1,
              "monthlyBudgetPaise": null,
              "categories": [],
              "expenses": [
                {
                  "amountPaise": 55000,
                  "categoryName": "Travel",
                  "note": "Auto",
                  "timestampMillis": 1770000000000,
                  "paymentMode": "Cash"
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupCodec.decodeJson(raw)
        assertNull(decoded.monthlyBudgetPaise)
        assertEquals(1, decoded.expenses.size)
        assertEquals(PaymentMode.CASH, decoded.expenses[0].paymentMode)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `json decode rejects non-backup object`() {
        BackupCodec.decodeJson("""{"hello": "world"}""")
    }

    @Test
    fun `csv export and import round-trip handles commas quotes and newlines`() {
        val ts = LocalDateTime.of(2026, 6, 1, 18, 45, 0)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
        val expenses = listOf(
            ExpenseWithCategory(
                expense = Expense(
                    id = 7L,
                    amountPaise = 450_75L,
                    categoryId = fitnessCategory.id,
                    note = "Protein shake, \"chocolate\"\nGym bar",
                    timestampMillis = ts,
                    paymentMode = PaymentMode.CASH
                ),
                category = fitnessCategory
            )
        )

        val csv = BackupCodec.encodeCsv(expenses, testZone)
        val parsed = BackupCodec.decodeCsv(csv, testZone)

        assertEquals(1, parsed.size)
        assertEquals(450_75L, parsed[0].amountPaise)
        assertEquals("Fitness, Gym", parsed[0].categoryName)
        assertEquals(PaymentMode.CASH, parsed[0].paymentMode)
        assertEquals("Protein shake, \"chocolate\"\nGym bar", parsed[0].note)
        assertEquals(ts, parsed[0].timestampMillis)
    }

    @Test
    fun `csv decode supports BOM indian formatted amounts and spreadsheet date formats`() {
        val csv = "\uFEFF" + """
            id,date_time,amount_inr,category,payment_mode,note
            1,2026-06-15 14:20:00,"₹1,23,456.50",Bills,UPI,Annual rent
            2,16/06/2026,250,Food,Card,Coffee
        """.trimIndent()

        val parsed = BackupCodec.decodeCsv(csv, testZone)
        assertEquals(2, parsed.size)
        assertEquals(123_456_50L, parsed[0].amountPaise)
        assertEquals("Bills", parsed[0].categoryName)
        assertEquals(PaymentMode.UPI, parsed[0].paymentMode)
        assertEquals(250_00L, parsed[1].amountPaise)
        assertEquals(PaymentMode.CARD, parsed[1].paymentMode)
    }

    @Test
    fun `csv decode handles empty ledger export cleanly`() {
        val emptyCsv = BackupCodec.encodeCsv(emptyList(), testZone)
        assertTrue(emptyCsv.startsWith("id,date_time,amount_inr,category,payment_mode,note"))
        val parsed = BackupCodec.decodeCsv(emptyCsv, testZone)
        assertTrue(parsed.isEmpty())
    }

    @Test
    fun `default categories count is nine`() {
        assertEquals(9, DatabaseSeeder.defaultCategories().size)
    }
}

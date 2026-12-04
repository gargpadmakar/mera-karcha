package com.padmakar.merakarcha.data.local

import com.padmakar.merakarcha.data.local.entity.CategoryEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseEntity
import com.padmakar.merakarcha.domain.model.PaymentMode
import java.time.LocalDate
import java.time.ZoneId

object DatabaseSeeder {

    fun defaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity(
            name = "Food",
            iconKey = "food",
            colorStartHex = 0xFFF97316,
            colorEndHex = 0xFFEF4444,
            isDefault = true,
            sortOrder = 0
        ),
        CategoryEntity(
            name = "Travel",
            iconKey = "travel",
            colorStartHex = 0xFF06B6D4,
            colorEndHex = 0xFF3B82F6,
            isDefault = true,
            sortOrder = 1
        ),
        CategoryEntity(
            name = "Groceries",
            iconKey = "groceries",
            colorStartHex = 0xFF10B981,
            colorEndHex = 0xFF14B8A6,
            isDefault = true,
            sortOrder = 2
        ),
        CategoryEntity(
            name = "Bills",
            iconKey = "bills",
            colorStartHex = 0xFF6366F1,
            colorEndHex = 0xFF3B82F6,
            isDefault = true,
            sortOrder = 3
        ),
        CategoryEntity(
            name = "Shopping",
            iconKey = "shopping",
            colorStartHex = 0xFF8B5CF6,
            colorEndHex = 0xFFEC4899,
            isDefault = true,
            sortOrder = 4
        ),
        CategoryEntity(
            name = "Rent",
            iconKey = "rent",
            colorStartHex = 0xFFF43F5E,
            colorEndHex = 0xFFFB923C,
            isDefault = true,
            sortOrder = 5
        ),
        CategoryEntity(
            name = "Health",
            iconKey = "health",
            colorStartHex = 0xFF22C55E,
            colorEndHex = 0xFF059669,
            isDefault = true,
            sortOrder = 6
        ),
        CategoryEntity(
            name = "Entertainment",
            iconKey = "entertainment",
            colorStartHex = 0xFFD946EF,
            colorEndHex = 0xFF7C3AED,
            isDefault = true,
            sortOrder = 7
        ),
        CategoryEntity(
            name = "Other",
            iconKey = "other",
            colorStartHex = 0xFF64748B,
            colorEndHex = 0xFF475569,
            isDefault = true,
            sortOrder = 8
        )
    )

    fun sampleExpenses(categoryMap: Map<String, Long>): List<ExpenseEntity> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun ts(daysAgo: Long, hour: Int, minute: Int): Long {
            val targetDate = today.minusDays(daysAgo)
            val safeDate = if (targetDate.month != today.month && daysAgo > 2) {
                // Keep most sample items within the current month when on the 1st-3rd of a month
                today.withDayOfMonth(1)
            } else {
                targetDate
            }
            return safeDate.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        }

        fun catId(name: String): Long = categoryMap[name] ?: categoryMap.values.first()

        return listOf(
            ExpenseEntity(
                amountPaise = 340_00L,
                categoryId = catId("Food"),
                note = "Blue Tokai Iced Pour Over",
                timestampMillis = ts(0, 10, 15),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 180_00L,
                categoryId = catId("Travel"),
                note = "Metro & Auto to Indiranagar",
                timestampMillis = ts(0, 9, 10),
                paymentMode = PaymentMode.CASH
            ),
            ExpenseEntity(
                amountPaise = 1_420_00L,
                categoryId = catId("Groceries"),
                note = "Zepto Weekly Fresh Produce",
                timestampMillis = ts(1, 20, 40),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 685_00L,
                categoryId = catId("Food"),
                note = "Rameshwaram Cafe Dinner",
                timestampMillis = ts(1, 19, 15),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 980_00L,
                categoryId = catId("Entertainment"),
                note = "PVR IMAX Weekend Screening",
                timestampMillis = ts(2, 18, 30),
                paymentMode = PaymentMode.CARD
            ),
            ExpenseEntity(
                amountPaise = 2_180_00L,
                categoryId = catId("Bills"),
                note = "BESCOM Electricity & Fiber Wi-Fi",
                timestampMillis = ts(3, 11, 25),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 3_499_00L,
                categoryId = catId("Shopping"),
                note = "Uniqlo Linen Shirt",
                timestampMillis = ts(4, 16, 45),
                paymentMode = PaymentMode.CARD
            ),
            ExpenseEntity(
                amountPaise = 460_00L,
                categoryId = catId("Health"),
                note = "Apollo Pharmacy Supplements",
                timestampMillis = ts(5, 14, 10),
                paymentMode = PaymentMode.CASH
            ),
            ExpenseEntity(
                amountPaise = 9_500_00L,
                categoryId = catId("Rent"),
                note = "Flat Share & Maintenance",
                timestampMillis = ts(6, 10, 0),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 890_00L,
                categoryId = catId("Travel"),
                note = "Airport Cab Ride",
                timestampMillis = ts(7, 7, 20),
                paymentMode = PaymentMode.CARD
            ),
            ExpenseEntity(
                amountPaise = 520_00L,
                categoryId = catId("Food"),
                note = "Third Wave Coffee & Croissant",
                timestampMillis = ts(9, 17, 5),
                paymentMode = PaymentMode.UPI
            ),
            ExpenseEntity(
                amountPaise = 350_00L,
                categoryId = catId("Other"),
                note = "Dry Cleaning & Tailoring",
                timestampMillis = ts(11, 12, 30),
                paymentMode = PaymentMode.CASH
            )
        )
    }
}

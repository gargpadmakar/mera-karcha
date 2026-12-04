package com.padmakar.merakarcha

import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class IndianCurrencyFormatterTest {

    @Test
    fun `formats indian lakh and crore numbers accurately`() {
        assertEquals("₹0", IndianCurrencyFormatter.formatPaise(0L))
        assertEquals("₹850", IndianCurrencyFormatter.formatPaise(850_00L))
        assertEquals("₹12,345", IndianCurrencyFormatter.formatPaise(12_345_00L))
        assertEquals("₹1,23,456", IndianCurrencyFormatter.formatPaise(1_23_456_00L))
        assertEquals("₹1,23,456.50", IndianCurrencyFormatter.formatPaise(1_23_456_50L))
        assertEquals("₹12,34,567", IndianCurrencyFormatter.formatPaise(12_34_567_00L))
    }

    @Test
    fun `formats live keypad input with indian commas`() {
        assertEquals("0", IndianCurrencyFormatter.formatKeypadInput(""))
        assertEquals("1,23,456", IndianCurrencyFormatter.formatKeypadInput("123456"))
        assertEquals("1,23,456.75", IndianCurrencyFormatter.formatKeypadInput("123456.75"))
    }
}

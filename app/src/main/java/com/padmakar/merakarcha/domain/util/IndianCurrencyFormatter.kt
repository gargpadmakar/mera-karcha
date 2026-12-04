package com.padmakar.merakarcha.domain.util

import kotlin.math.abs
import kotlin.math.roundToLong

object IndianCurrencyFormatter {

    fun formatPaise(paise: Long, showSymbol: Boolean = true, forceDecimals: Boolean = false): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100L
        val remPaise = (absPaise % 100L).toInt()
        val intFormatted = formatIndianInteger(rupees)
        val decPart = if (forceDecimals || remPaise != 0) {
            ".%02d".format(remPaise)
        } else {
            ""
        }
        val prefix = buildString {
            if (negative) append("-")
            if (showSymbol) append("₹")
        }
        return "$prefix$intFormatted$decPart"
    }

    fun formatRupees(rupees: Double, showSymbol: Boolean = true): String {
        return formatPaise((rupees * 100.0).roundToLong(), showSymbol = showSymbol)
    }

    fun formatCompact(paise: Long): String {
        val rupees = abs(paise) / 100.0
        val sign = if (paise < 0) "-" else ""
        return when {
            rupees >= 10_000_000.0 -> "${sign}₹${trimZero(rupees / 10_000_000.0)}Cr"
            rupees >= 100_000.0 -> "${sign}₹${trimZero(rupees / 100_000.0)}L"
            rupees >= 1_000.0 -> "${sign}₹${trimZero(rupees / 1_000.0)}K"
            else -> "${sign}₹${rupees.roundToLong()}"
        }
    }

    private fun trimZero(value: Double): String {
        val formatted = String.format(java.util.Locale.US, "%.1f", value)
        return if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted
    }

    fun formatIndianInteger(number: Long): String {
        val digits = abs(number).toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    fun formatKeypadInput(rawInput: String): String {
        if (rawInput.isEmpty()) return "0"
        val parts = rawInput.split(".")
        val intPart = parts[0].toLongOrNull() ?: 0L
        val formattedInt = formatIndianInteger(intPart)
        return if (parts.size > 1) {
            "$formattedInt.${parts[1]}"
        } else if (rawInput.endsWith(".")) {
            "$formattedInt."
        } else {
            formattedInt
        }
    }

    fun parseInputToPaise(rawInput: String): Long {
        if (rawInput.isBlank()) return 0L
        val parsed = rawInput.toDoubleOrNull() ?: return 0L
        return (parsed * 100.0).roundToLong().coerceAtLeast(0L)
    }

    fun paiseToEditableInput(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100L
        val rem = (paise % 100L).toInt()
        return if (rem == 0) {
            rupees.toString()
        } else {
            val dec = "%02d".format(rem).trimEnd('0')
            "$rupees.$dec"
        }
    }
}

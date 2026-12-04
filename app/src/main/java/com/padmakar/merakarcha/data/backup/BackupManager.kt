package com.padmakar.merakarcha.data.backup

import android.content.Context
import android.net.Uri
import com.padmakar.merakarcha.data.local.entity.CategoryEntity
import com.padmakar.merakarcha.data.local.entity.ExpenseEntity
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.PaymentMode
import java.io.BufferedReader
import java.io.InputStreamReader
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val categories: List<CategoryEntity>,
    val expenses: List<ImportedExpenseRow>,
    val monthlyBudgetPaise: Long?
)

data class ImportedExpenseRow(
    val amountPaise: Long,
    val categoryName: String,
    val note: String,
    val timestampMillis: Long,
    val paymentMode: PaymentMode
)

data class BackupResult(
    val success: Boolean,
    val count: Int = 0,
    val message: String
)

class BackupManager(private val context: Context) {

    private val csvDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    suspend fun exportJson(
        uri: Uri,
        categories: List<Category>,
        expenses: List<ExpenseWithCategory>,
        monthlyBudgetPaise: Long
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("app", "Mera Karcha")
                put("version", 1)
                put("exportedAtMillis", System.currentTimeMillis())
                put("monthlyBudgetPaise", monthlyBudgetPaise)
                put("categories", JSONArray().apply {
                    categories.forEach { cat ->
                        put(JSONObject().apply {
                            put("name", cat.name)
                            put("iconKey", cat.iconKey)
                            put("colorStartHex", cat.colorStartHex)
                            put("colorEndHex", cat.colorEndHex)
                            put("isDefault", cat.isDefault)
                            put("sortOrder", cat.sortOrder)
                        })
                    }
                })
                put("expenses", JSONArray().apply {
                    expenses.forEach { item ->
                        put(JSONObject().apply {
                            put("amountPaise", item.expense.amountPaise)
                            put("categoryName", item.category.name)
                            put("note", item.expense.note)
                            put("timestampMillis", item.expense.timestampMillis)
                            put("paymentMode", item.expense.paymentMode.storageKey)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, message = "Unable to open destination file.")

            BackupResult(
                success = true,
                count = expenses.size,
                message = "Exported ${expenses.size} expenses to JSON."
            )
        } catch (e: Exception) {
            BackupResult(false, message = "JSON export failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun importJson(uri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read file."))

            val root = JSONObject(raw)
            val budget = if (root.has("monthlyBudgetPaise")) root.optLong("monthlyBudgetPaise") else null

            val categories = mutableListOf<CategoryEntity>()
            val catArray = root.optJSONArray("categories") ?: JSONArray()
            for (i in 0 until catArray.length()) {
                val obj = catArray.getJSONObject(i)
                val name = obj.optString("name").trim()
                if (name.isNotEmpty()) {
                    categories.add(
                        CategoryEntity(
                            name = name,
                            iconKey = obj.optString("iconKey", "other"),
                            colorStartHex = obj.optLong("colorStartHex", 0xFF8B5CF6),
                            colorEndHex = obj.optLong("colorEndHex", 0xFFEC4899),
                            isDefault = obj.optBoolean("isDefault", false),
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
            }

            val expenses = mutableListOf<ImportedExpenseRow>()
            val expArray = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until expArray.length()) {
                val obj = expArray.getJSONObject(i)
                val amountPaise = obj.optLong("amountPaise", 0L)
                if (amountPaise > 0L) {
                    expenses.add(
                        ImportedExpenseRow(
                            amountPaise = amountPaise,
                            categoryName = obj.optString("categoryName", "Other").ifBlank { "Other" },
                            note = obj.optString("note", ""),
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                            paymentMode = PaymentMode.fromKey(obj.optString("paymentMode", "UPI"))
                        )
                    )
                }
            }

            Result.success(BackupPayload(categories, expenses, budget))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportCsv(
        uri: Uri,
        expenses: List<ExpenseWithCategory>
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder()
            sb.appendLine("id,date_time,amount_inr,category,payment_mode,note")
            val zone = ZoneId.systemDefault()
            expenses.forEach { item ->
                val dt = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(item.expense.timestampMillis),
                    zone
                ).format(csvDateFormatter)
                val amountStr = String.format(java.util.Locale.US, "%.2f", item.expense.amountPaise / 100.0)
                val catEscaped = escapeCsv(item.category.name)
                val noteEscaped = escapeCsv(item.expense.note)
                sb.appendLine(
                    "${item.expense.id},$dt,$amountStr,$catEscaped,${item.expense.paymentMode.storageKey},$noteEscaped"
                )
            }

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult(false, message = "Unable to open destination file.")

            BackupResult(
                success = true,
                count = expenses.size,
                message = "Exported ${expenses.size} expenses to CSV."
            )
        } catch (e: Exception) {
            BackupResult(false, message = "CSV export failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun importCsv(uri: Uri): Result<List<ImportedExpenseRow>> = withContext(Dispatchers.IO) {
        try {
            val rows = mutableListOf<ImportedExpenseRow>()
            val zone = ZoneId.systemDefault()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                    lines.drop(1).forEach { line ->
                        if (line.isBlank()) return@forEach
                        val cols = parseCsvLine(line)
                        if (cols.size >= 5) {
                            val dateStr = cols[1].trim()
                            val amountDouble = cols[2].trim().toDoubleOrNull() ?: 0.0
                            val amountPaise = kotlin.math.round(amountDouble * 100.0).toLong()
                            if (amountPaise > 0L) {
                                val ts = runCatching {
                                    LocalDateTime.parse(dateStr, csvDateFormatter)
                                        .atZone(zone)
                                        .toInstant()
                                        .toEpochMilli()
                                }.getOrDefault(System.currentTimeMillis())
                                rows.add(
                                    ImportedExpenseRow(
                                        amountPaise = amountPaise,
                                        categoryName = cols[3].trim().ifBlank { "Other" },
                                        paymentMode = PaymentMode.fromKey(cols[4].trim()),
                                        note = cols.getOrNull(5)?.trim().orEmpty(),
                                        timestampMillis = ts
                                    )
                                )
                            }
                        }
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read CSV file."))

            Result.success(rows)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\n", " ").replace("\r", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}

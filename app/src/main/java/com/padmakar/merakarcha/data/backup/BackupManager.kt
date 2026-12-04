package com.padmakar.merakarcha.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.padmakar.merakarcha.data.local.entity.CategoryEntity
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.PaymentMode
import java.io.File
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

data class LocalBackupFile(
    val fileName: String,
    val absolutePath: String,
    val isJson: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

data class BackupResult(
    val success: Boolean,
    val count: Int = 0,
    val message: String,
    val savedFilePath: String? = null
)

class BackupManager(private val context: Context) {

    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }

    fun listLocalBackups(): List<LocalBackupFile> {
        val dir = backupsDir
        return (dir.listFiles() ?: emptyArray())
            .filter { it.isFile && (it.name.endsWith(".json", ignoreCase = true) || it.name.endsWith(".csv", ignoreCase = true)) }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                LocalBackupFile(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    isJson = file.name.endsWith(".json", ignoreCase = true),
                    sizeBytes = file.length(),
                    lastModifiedMillis = file.lastModified()
                )
            }
    }

    fun deleteLocalBackup(absolutePath: String): Boolean {
        return runCatching {
            val dirCanonical = backupsDir.canonicalPath
            val target = File(absolutePath)
            if (target.canonicalPath.startsWith(dirCanonical) && target.exists()) {
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun getShareUri(absolutePath: String): Uri? {
        return runCatching {
            val file = File(absolutePath)
            if (!file.exists()) return null
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    suspend fun exportJson(
        uri: Uri,
        categories: List<Category>,
        expenses: List<ExpenseWithCategory>,
        monthlyBudgetPaise: Long
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val content = BackupCodec.encodeJson(
                categories = categories,
                expenses = expenses,
                monthlyBudgetPaise = monthlyBudgetPaise
            )
            writeUtf8ToUri(uri, content)
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US))
            val vaultFile = File(backupsDir, "mera_karcha_backup_$stamp.json")
            runCatching { vaultFile.writeText(content, Charsets.UTF_8) }
            BackupResult(
                success = true,
                count = expenses.size,
                message = if (expenses.isEmpty()) {
                    "Full JSON backup saved (categories & budget, 0 expenses)."
                } else {
                    "Full JSON backup saved (${expenses.size} expenses)."
                },
                savedFilePath = vaultFile.takeIf { it.exists() }?.absolutePath
            )
        } catch (e: Exception) {
            BackupResult(
                success = false,
                message = "JSON export failed: ${e.localizedMessage ?: "Unable to write file"}"
            )
        }
    }

    suspend fun exportJsonToDevice(
        categories: List<Category>,
        expenses: List<ExpenseWithCategory>,
        monthlyBudgetPaise: Long
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val content = BackupCodec.encodeJson(
                categories = categories,
                expenses = expenses,
                monthlyBudgetPaise = monthlyBudgetPaise
            )
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US))
            val fileName = "mera_karcha_backup_$stamp.json"
            val vaultFile = File(backupsDir, fileName)
            vaultFile.writeText(content, Charsets.UTF_8)

            val savedDownloads = saveCopyToPublicDownloads(
                fileName = fileName,
                mimeType = "application/json",
                content = content
            )

            val locationMsg = if (savedDownloads) {
                "Saved to Downloads/MeraKarcha/$fileName"
            } else {
                "Saved offline backup: $fileName"
            }
            val countNote = if (expenses.isEmpty()) {
                "categories & budget (0 expenses)"
            } else {
                "${expenses.size} expenses"
            }

            BackupResult(
                success = true,
                count = expenses.size,
                message = "$locationMsg • $countNote",
                savedFilePath = vaultFile.absolutePath
            )
        } catch (e: Exception) {
            BackupResult(
                success = false,
                message = "Offline backup failed: ${e.localizedMessage ?: "Storage error"}"
            )
        }
    }

    suspend fun importJson(uri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val raw = readUtf8FromUri(uri)
            Result.success(BackupCodec.decodeJson(raw))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importJsonFile(absolutePath: String): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val raw = File(absolutePath).readText(Charsets.UTF_8)
            Result.success(BackupCodec.decodeJson(raw))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportCsv(
        uri: Uri,
        expenses: List<ExpenseWithCategory>
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val content = BackupCodec.encodeCsv(expenses)
            writeUtf8ToUri(uri, content)
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US))
            val vaultFile = File(backupsDir, "mera_karcha_expenses_$stamp.csv")
            runCatching { vaultFile.writeText(content, Charsets.UTF_8) }
            BackupResult(
                success = true,
                count = expenses.size,
                message = if (expenses.isEmpty()) {
                    "Exported empty CSV template (0 expenses)."
                } else {
                    "Exported ${expenses.size} expenses to CSV."
                },
                savedFilePath = vaultFile.takeIf { it.exists() }?.absolutePath
            )
        } catch (e: Exception) {
            BackupResult(
                success = false,
                message = "CSV export failed: ${e.localizedMessage ?: "Unable to write file"}"
            )
        }
    }

    suspend fun exportCsvToDevice(
        expenses: List<ExpenseWithCategory>
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val content = BackupCodec.encodeCsv(expenses)
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US))
            val fileName = "mera_karcha_expenses_$stamp.csv"
            val vaultFile = File(backupsDir, fileName)
            vaultFile.writeText(content, Charsets.UTF_8)

            val savedDownloads = saveCopyToPublicDownloads(
                fileName = fileName,
                mimeType = "text/csv",
                content = content
            )

            val locationMsg = if (savedDownloads) {
                "Saved to Downloads/MeraKarcha/$fileName"
            } else {
                "Saved offline CSV: $fileName"
            }
            BackupResult(
                success = true,
                count = expenses.size,
                message = "$locationMsg • ${expenses.size} rows",
                savedFilePath = vaultFile.absolutePath
            )
        } catch (e: Exception) {
            BackupResult(
                success = false,
                message = "CSV backup failed: ${e.localizedMessage ?: "Storage error"}"
            )
        }
    }

    suspend fun importCsv(uri: Uri): Result<List<ImportedExpenseRow>> = withContext(Dispatchers.IO) {
        try {
            val raw = readUtf8FromUri(uri)
            Result.success(BackupCodec.decodeCsv(raw))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importCsvFile(absolutePath: String): Result<List<ImportedExpenseRow>> = withContext(Dispatchers.IO) {
        try {
            val raw = File(absolutePath).readText(Charsets.UTF_8)
            Result.success(BackupCodec.decodeCsv(raw))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun saveCopyToPublicDownloads(
        fileName: String,
        mimeType: String,
        content: String
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MeraKarcha")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(itemUri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            } ?: return@runCatching false
            val complete = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(itemUri, complete, null, null)
            true
        }.getOrDefault(false)
    }

    private fun writeUtf8ToUri(uri: Uri, content: String) {
        val stream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Unable to open destination file.")

        stream.use { out ->
            OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                writer.write(content)
                writer.flush()
            }
        }
    }

    private fun readUtf8FromUri(uri: Uri): String {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open selected file.")
        return stream.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
    }
}

object BackupCodec {

    private val csvDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val localDateTimeFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", Locale.US)
    )
    private val localDateFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US),
        DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    )

    fun encodeJson(
        categories: List<Category>,
        expenses: List<ExpenseWithCategory>,
        monthlyBudgetPaise: Long,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"app\": \"Mera Karcha\",\n")
        sb.append("  \"version\": 1,\n")
        sb.append("  \"exportedAtMillis\": ").append(exportedAtMillis).append(",\n")
        sb.append("  \"monthlyBudgetPaise\": ").append(monthlyBudgetPaise).append(",\n")
        sb.append("  \"categories\": [")
        if (categories.isNotEmpty()) sb.append('\n')
        categories.forEachIndexed { idx, cat ->
            sb.append("    {\n")
            sb.append("      \"name\": ").append(jsonString(cat.name)).append(",\n")
            sb.append("      \"iconKey\": ").append(jsonString(cat.iconKey)).append(",\n")
            sb.append("      \"colorStartHex\": ").append(cat.colorStartHex).append(",\n")
            sb.append("      \"colorEndHex\": ").append(cat.colorEndHex).append(",\n")
            sb.append("      \"isDefault\": ").append(cat.isDefault).append(",\n")
            sb.append("      \"sortOrder\": ").append(cat.sortOrder).append('\n')
            sb.append("    }")
            if (idx < categories.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append(if (categories.isNotEmpty()) "  ],\n" else "],\n")

        sb.append("  \"expenses\": [")
        if (expenses.isNotEmpty()) sb.append('\n')
        expenses.forEachIndexed { idx, item ->
            sb.append("    {\n")
            sb.append("      \"amountPaise\": ").append(item.expense.amountPaise).append(",\n")
            sb.append("      \"categoryName\": ").append(jsonString(item.category.name)).append(",\n")
            sb.append("      \"note\": ").append(jsonString(item.expense.note)).append(",\n")
            sb.append("      \"timestampMillis\": ").append(item.expense.timestampMillis).append(",\n")
            sb.append("      \"paymentMode\": ").append(jsonString(item.expense.paymentMode.storageKey)).append('\n')
            sb.append("    }")
            if (idx < expenses.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append(if (expenses.isNotEmpty()) "  ]\n" else "]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun decodeJson(raw: String): BackupPayload {
        val cleaned = raw.trimStart('\uFEFF').trim()
        require(cleaned.isNotEmpty()) { "Selected JSON file is empty." }

        val parsed = MiniJsonParser(cleaned).parseValue()
        val root = parsed as? Map<*, *>
            ?: throw IllegalArgumentException("File does not contain a JSON backup object.")

        val hasKnownKeys = root.containsKey("expenses") ||
            root.containsKey("categories") ||
            root.containsKey("monthlyBudgetPaise")
        require(hasKnownKeys) { "File is not a valid Mera Karcha JSON backup." }

        val budget = (root["monthlyBudgetPaise"] as? Number)?.toLong()?.coerceAtLeast(0L)

        val categories = mutableListOf<CategoryEntity>()
        val rawCategories = root["categories"] as? List<*> ?: emptyList<Any?>()
        rawCategories.forEachIndexed { idx, entry ->
            val obj = entry as? Map<*, *> ?: return@forEachIndexed
            val name = (obj["name"] as? String)?.trim().orEmpty()
            if (name.isNotEmpty()) {
                categories.add(
                    CategoryEntity(
                        name = name,
                        iconKey = (obj["iconKey"] as? String)?.ifBlank { "other" } ?: "other",
                        colorStartHex = (obj["colorStartHex"] as? Number)?.toLong() ?: 0xFF8B5CF6,
                        colorEndHex = (obj["colorEndHex"] as? Number)?.toLong() ?: 0xFFEC4899,
                        isDefault = (obj["isDefault"] as? Boolean) ?: false,
                        sortOrder = (obj["sortOrder"] as? Number)?.toInt() ?: idx
                    )
                )
            }
        }

        val expenses = mutableListOf<ImportedExpenseRow>()
        val rawExpenses = root["expenses"] as? List<*> ?: emptyList<Any?>()
        val fallbackNow = System.currentTimeMillis()
        rawExpenses.forEach { entry ->
            val obj = entry as? Map<*, *> ?: return@forEach
            val amountPaise = (obj["amountPaise"] as? Number)?.toLong()
                ?: (obj["amountInr"] as? Number)?.toDouble()?.let { (it * 100.0).roundToLong() }
                ?: 0L
            if (amountPaise > 0L) {
                expenses.add(
                    ImportedExpenseRow(
                        amountPaise = amountPaise,
                        categoryName = (obj["categoryName"] as? String)?.trim()?.ifBlank { "Other" } ?: "Other",
                        note = (obj["note"] as? String).orEmpty(),
                        timestampMillis = (obj["timestampMillis"] as? Number)?.toLong() ?: fallbackNow,
                        paymentMode = PaymentMode.fromKey((obj["paymentMode"] as? String) ?: "UPI")
                    )
                )
            }
        }

        return BackupPayload(
            categories = categories,
            expenses = expenses,
            monthlyBudgetPaise = budget
        )
    }

    fun encodeCsv(
        expenses: List<ExpenseWithCategory>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("id,date_time,amount_inr,category,payment_mode,note")
        expenses.forEach { item ->
            val dt = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(item.expense.timestampMillis),
                zoneId
            ).format(csvDateFormatter)
            val amountStr = String.format(Locale.US, "%.2f", item.expense.amountPaise / 100.0)
            sb.append(item.expense.id).append(',')
            sb.append(escapeCsv(dt)).append(',')
            sb.append(amountStr).append(',')
            sb.append(escapeCsv(item.category.name)).append(',')
            sb.append(escapeCsv(item.expense.paymentMode.storageKey)).append(',')
            sb.appendLine(escapeCsv(item.expense.note))
        }
        return sb.toString()
    }

    fun decodeCsv(
        raw: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ImportedExpenseRow> {
        val cleaned = raw.trimStart('\uFEFF')
        require(cleaned.isNotBlank()) { "Selected CSV file is empty." }

        val records = parseCsvRecords(cleaned).filter { row -> row.any { it.isNotBlank() } }
        if (records.isEmpty()) return emptyList()

        val firstLower = records.first().map { it.trim().lowercase(Locale.US) }
        val hasHeader = firstLower.any {
            it in setOf("amount_inr", "amount", "amount_paise", "date_time", "payment_mode")
        }

        val dataRows = if (hasHeader) records.drop(1) else records
        if (dataRows.isEmpty()) return emptyList()

        val dateIdx: Int
        val amountIdx: Int
        val amountIsPaise: Boolean
        val categoryIdx: Int
        val modeIdx: Int
        val noteIdx: Int

        if (hasHeader) {
            dateIdx = firstLower.indexOfFirst { it in setOf("date_time", "date", "timestamp") }
                .takeIf { it >= 0 } ?: 1
            val paiseCol = firstLower.indexOf("amount_paise")
            val inrCol = firstLower.indexOfFirst { it in setOf("amount_inr", "amount", "inr") }
            amountIsPaise = paiseCol >= 0 && inrCol < 0
            amountIdx = when {
                inrCol >= 0 -> inrCol
                paiseCol >= 0 -> paiseCol
                else -> 2
            }
            categoryIdx = firstLower.indexOfFirst { it in setOf("category", "category_name") }
                .takeIf { it >= 0 } ?: 3
            modeIdx = firstLower.indexOfFirst { it in setOf("payment_mode", "mode", "payment") }
                .takeIf { it >= 0 } ?: 4
            noteIdx = firstLower.indexOfFirst { it in setOf("note", "notes", "description") }
                .takeIf { it >= 0 } ?: 5
        } else {
            val firstColLooksLikeDate = parseTimestampMillis(records.first().firstOrNull().orEmpty(), zoneId) != null
            if (firstColLooksLikeDate) {
                dateIdx = 0
                amountIdx = 1
                categoryIdx = 2
                modeIdx = 3
                noteIdx = 4
            } else {
                dateIdx = 1
                amountIdx = 2
                categoryIdx = 3
                modeIdx = 4
                noteIdx = 5
            }
            amountIsPaise = false
        }

        val rows = mutableListOf<ImportedExpenseRow>()
        val fallbackNow = System.currentTimeMillis()
        for (cols in dataRows) {
            val amountRaw = cols.getOrNull(amountIdx).orEmpty()
            val amountPaise = parseAmountPaise(amountRaw, isPaise = amountIsPaise)
            if (amountPaise <= 0L) continue

            val dateStr = cols.getOrNull(dateIdx).orEmpty()
            val timestampMillis = parseTimestampMillis(dateStr, zoneId) ?: fallbackNow
            val categoryName = cols.getOrNull(categoryIdx)?.trim()?.ifBlank { "Other" } ?: "Other"
            val paymentMode = PaymentMode.fromKey(cols.getOrNull(modeIdx)?.trim().orEmpty())
            val note = cols.getOrNull(noteIdx)?.trim().orEmpty()

            rows.add(
                ImportedExpenseRow(
                    amountPaise = amountPaise,
                    categoryName = categoryName,
                    note = note,
                    timestampMillis = timestampMillis,
                    paymentMode = paymentMode
                )
            )
        }
        return rows
    }

    private fun parseAmountPaise(raw: String, isPaise: Boolean): Long {
        val normalized = raw
            .replace("₹", "")
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        if (normalized.isEmpty()) return 0L
        return if (isPaise) {
            normalized.toLongOrNull() ?: 0L
        } else {
            val parsed = normalized.toDoubleOrNull() ?: return 0L
            (parsed * 100.0).roundToLong()
        }
    }

    private fun parseTimestampMillis(raw: String, zoneId: ZoneId): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        text.toLongOrNull()?.let { numeric ->
            return when {
                numeric >= 1_000_000_000_000L -> numeric
                numeric >= 1_000_000_000L -> numeric * 1000L
                else -> null
            }
        }

        runCatching { return Instant.parse(text).toEpochMilli() }
        runCatching { return OffsetDateTime.parse(text).toInstant().toEpochMilli() }

        for (fmt in localDateTimeFormatters) {
            runCatching {
                return LocalDateTime.parse(text, fmt).atZone(zoneId).toInstant().toEpochMilli()
            }
        }
        for (fmt in localDateFormatters) {
            runCatching {
                return LocalDate.parse(text, fmt).atTime(9, 0).atZone(zoneId).toInstant().toEpochMilli()
            }
        }
        return null
    }

    private fun escapeCsv(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvRecords(input: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < input.length && input[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                (ch == '\r' || ch == '\n') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') {
                        i++
                    }
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    records.add(currentRow)
                    currentRow = mutableListOf()
                }
                else -> currentField.append(ch)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            records.add(currentRow)
        }
        return records
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }
}

private class MiniJsonParser(private val input: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON.")
        return when (val ch = input[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected JSON character '$ch' at position $pos.")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // skip '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (pos < input.length) {
            skipWhitespace()
            if (pos >= input.length || input[pos] != '"') {
                throw IllegalArgumentException("Expected JSON string key at position $pos.")
            }
            val key = parseString()
            skipWhitespace()
            if (pos >= input.length || input[pos] != ':') {
                throw IllegalArgumentException("Expected ':' after key '$key' at position $pos.")
            }
            pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unterminated JSON object.")
            when (input[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at position $pos.")
            }
        }
        throw IllegalArgumentException("Unterminated JSON object.")
    }

    private fun parseArray(): List<Any?> {
        pos++ // skip '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (pos < input.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unterminated JSON array.")
            when (input[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at position $pos.")
            }
        }
        throw IllegalArgumentException("Unterminated JSON array.")
    }

    private fun parseString(): String {
        pos++ // skip opening '"'
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) throw IllegalArgumentException("Unterminated escape sequence.")
                    when (val esc = input[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > input.length) {
                                throw IllegalArgumentException("Incomplete unicode escape.")
                            }
                            val hex = input.substring(pos, pos + 4)
                            pos += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'.")
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string.")
    }

    private fun parseBoolean(): Boolean {
        return if (input.startsWith("true", pos)) {
            pos += 4
            true
        } else if (input.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            throw IllegalArgumentException("Invalid boolean literal at position $pos.")
        }
    }

    private fun parseNull(): Any? {
        if (input.startsWith("null", pos)) {
            pos += 4
            return null
        }
        throw IllegalArgumentException("Invalid null literal at position $pos.")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (input[pos] == '-') pos++
        while (pos < input.length && input[pos] in '0'..'9') pos++
        var isFloating = false
        if (pos < input.length && input[pos] == '.') {
            isFloating = true
            pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isFloating = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
        }
        val token = input.substring(start, pos)
        return if (isFloating) {
            token.toDouble()
        } else {
            token.toLongOrNull() ?: token.toDouble()
        }
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) {
            pos++
        }
    }
}

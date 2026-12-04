package com.padmakar.merakarcha.domain.util

import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.DateRangePreset
import com.padmakar.merakarcha.domain.model.ExpenseFilter
import com.padmakar.merakarcha.domain.model.ExpenseWithCategory
import com.padmakar.merakarcha.domain.model.StatsPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayGroup(
    val date: LocalDate,
    val label: String,
    val totalPaise: Long,
    val items: List<ExpenseWithCategory>
)

data class CategorySpendSlice(
    val category: Category,
    val totalPaise: Long,
    val percentage: Float,
    val transactionCount: Int
)

data class SpendingBarBucket(
    val label: String,
    val fullDateLabel: String,
    val totalPaise: Long,
    val isHighlighted: Boolean = false
)

data class StatsSummary(
    val period: StatsPeriod,
    val periodLabel: String,
    val totalPaise: Long,
    val averageDailyPaise: Long,
    val transactionCount: Int,
    val slices: List<CategorySpendSlice>,
    val bars: List<SpendingBarBucket>
)

object DateGroupingUtils {

    private val dayMonthFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val fullDayMonthYearFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy • h:mm a", Locale.ENGLISH)
    private val shortDayNumFormatter = DateTimeFormatter.ofPattern("d", Locale.ENGLISH)
    private val shortWeekdayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun formatTime(timestampMillis: Long): String {
        val zdt = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault())
        return zdt.format(timeFormatter)
    }

    fun formatFullDateTime(timestampMillis: Long): String {
        val zdt = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault())
        return zdt.format(fullDateTimeFormatter)
    }

    fun toLocalDate(timestampMillis: Long): LocalDate {
        return Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    fun monthBounds(yearMonth: YearMonth): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun todayBounds(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun groupByDay(
        items: List<ExpenseWithCategory>,
        todayText: String,
        yesterdayText: String
    ): List<DayGroup> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)

        return items
            .sortedByDescending { it.expense.timestampMillis }
            .groupBy { toLocalDate(it.expense.timestampMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, list) ->
                val label = when (date) {
                    today -> todayText
                    yesterday -> yesterdayText
                    else -> if (date.year == today.year) {
                        date.format(dayMonthFormatter)
                    } else {
                        date.format(fullDayMonthYearFormatter)
                    }
                }
                DayGroup(
                    date = date,
                    label = label,
                    totalPaise = list.sumOf { it.expense.amountPaise },
                    items = list
                )
            }
    }

    fun applyFilter(
        all: List<ExpenseWithCategory>,
        filter: ExpenseFilter
    ): List<ExpenseWithCategory> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val (rangeStart, rangeEnd) = when (filter.dateRangePreset) {
            DateRangePreset.ALL -> null to null
            DateRangePreset.THIS_WEEK -> {
                val start = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                start to end
            }
            DateRangePreset.THIS_MONTH -> monthBounds(YearMonth.from(today))
            DateRangePreset.LAST_30_DAYS -> {
                val start = today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                start to end
            }
            DateRangePreset.CUSTOM -> {
                val s = filter.customStartMillis
                val e = filter.customEndMillis?.let { endMillis ->
                    // Include full end day
                    toLocalDate(endMillis).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                }
                s to e
            }
        }

        val queryLower = filter.query.trim().lowercase(Locale.ENGLISH)

        return all.filter { item ->
            val exp = item.expense
            val matchesQuery = if (queryLower.isEmpty()) {
                true
            } else {
                exp.note.lowercase(Locale.ENGLISH).contains(queryLower) ||
                    item.category.name.lowercase(Locale.ENGLISH).contains(queryLower) ||
                    exp.paymentMode.storageKey.lowercase(Locale.ENGLISH).contains(queryLower) ||
                    (exp.amountPaise / 100L).toString().contains(queryLower)
            }
            val matchesCat = if (filter.selectedCategoryIds.isEmpty()) {
                true
            } else {
                exp.categoryId in filter.selectedCategoryIds
            }
            val matchesMode = filter.paymentMode == null || exp.paymentMode == filter.paymentMode
            val matchesStart = rangeStart == null || exp.timestampMillis >= rangeStart
            val matchesEnd = rangeEnd == null || exp.timestampMillis < rangeEnd

            matchesQuery && matchesCat && matchesMode && matchesStart && matchesEnd
        }
    }

    fun computeStats(
        allExpenses: List<ExpenseWithCategory>,
        period: StatsPeriod,
        referenceMonth: YearMonth
    ): StatsSummary {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        return when (period) {
            StatsPeriod.WEEKLY -> {
                val startDay = today.minusDays(6)
                val startMillis = startDay.atStartOfDay(zone).toInstant().toEpochMilli()
                val endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val items = allExpenses.filter {
                    it.expense.timestampMillis in startMillis until endMillis
                }
                val byDay = items.groupBy { toLocalDate(it.expense.timestampMillis) }
                val bars = (0..6).map { offset ->
                    val d = startDay.plusDays(offset.toLong())
                    val dayTotal = byDay[d]?.sumOf { it.expense.amountPaise } ?: 0L
                    SpendingBarBucket(
                        label = d.format(shortWeekdayFormatter),
                        fullDateLabel = d.format(dayMonthFormatter),
                        totalPaise = dayTotal,
                        isHighlighted = d == today
                    )
                }
                val total = items.sumOf { it.expense.amountPaise }
                StatsSummary(
                    period = period,
                    periodLabel = "Last 7 Days",
                    totalPaise = total,
                    averageDailyPaise = total / 7L,
                    transactionCount = items.size,
                    slices = computeSlices(items),
                    bars = bars
                )
            }

            StatsPeriod.MONTHLY -> {
                val (startMillis, endMillis) = monthBounds(referenceMonth)
                val items = allExpenses.filter {
                    it.expense.timestampMillis in startMillis until endMillis
                }
                val byDay = items.groupBy { toLocalDate(it.expense.timestampMillis) }
                val daysInMonth = referenceMonth.lengthOfMonth()
                val activeDays = if (referenceMonth == YearMonth.from(today)) {
                    today.dayOfMonth.coerceAtLeast(1)
                } else {
                    daysInMonth
                }
                val bars = (1..daysInMonth).map { day ->
                    val d = referenceMonth.atDay(day)
                    val dayTotal = byDay[d]?.sumOf { it.expense.amountPaise } ?: 0L
                    SpendingBarBucket(
                        label = if (day == 1 || day % 5 == 0 || day == daysInMonth) d.format(shortDayNumFormatter) else "",
                        fullDateLabel = d.format(dayMonthFormatter),
                        totalPaise = dayTotal,
                        isHighlighted = d == today
                    )
                }
                val total = items.sumOf { it.expense.amountPaise }
                StatsSummary(
                    period = period,
                    periodLabel = formatMonthYear(referenceMonth),
                    totalPaise = total,
                    averageDailyPaise = total / activeDays.toLong(),
                    transactionCount = items.size,
                    slices = computeSlices(items),
                    bars = bars
                )
            }

            StatsPeriod.YEARLY -> {
                val year = referenceMonth.year
                val startMillis = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                val endMillis = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
                val items = allExpenses.filter {
                    it.expense.timestampMillis in startMillis until endMillis
                }
                val byMonth = items.groupBy { YearMonth.from(toLocalDate(it.expense.timestampMillis)) }
                val currentYm = YearMonth.from(today)
                val bars = (1..12).map { m ->
                    val ym = YearMonth.of(year, m)
                    val monthTotal = byMonth[ym]?.sumOf { it.expense.amountPaise } ?: 0L
                    SpendingBarBucket(
                        label = ym.atDay(1).format(shortMonthFormatter).take(1),
                        fullDateLabel = formatMonthYear(ym),
                        totalPaise = monthTotal,
                        isHighlighted = ym == currentYm
                    )
                }
                val total = items.sumOf { it.expense.amountPaise }
                val monthsElapsed = if (year == today.year) today.monthValue.coerceAtLeast(1) else 12
                StatsSummary(
                    period = period,
                    periodLabel = year.toString(),
                    totalPaise = total,
                    averageDailyPaise = total / (monthsElapsed * 30L).coerceAtLeast(1L),
                    transactionCount = items.size,
                    slices = computeSlices(items),
                    bars = bars
                )
            }
        }
    }

    private fun computeSlices(items: List<ExpenseWithCategory>): List<CategorySpendSlice> {
        val total = items.sumOf { it.expense.amountPaise }
        if (total <= 0L) return emptyList()
        return items
            .groupBy { it.category.id }
            .values
            .map { group ->
                val cat = group.first().category
                val catTotal = group.sumOf { it.expense.amountPaise }
                CategorySpendSlice(
                    category = cat,
                    totalPaise = catTotal,
                    percentage = (catTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    transactionCount = group.size
                )
            }
            .sortedByDescending { it.totalPaise }
    }
}

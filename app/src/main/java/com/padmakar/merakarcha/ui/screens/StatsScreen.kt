@file:OptIn(ExperimentalLayoutApi::class)

package com.padmakar.merakarcha.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.StatsPeriod
import com.padmakar.merakarcha.domain.util.CategorySpendSlice
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.domain.util.SpendingBarBucket
import com.padmakar.merakarcha.ui.components.CategoryAvatar
import com.padmakar.merakarcha.ui.components.EmptyStateIllustration
import com.padmakar.merakarcha.ui.components.PremiumCard
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import com.padmakar.merakarcha.ui.viewmodel.MainUiState
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun StatsScreen(
    uiState: MainUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val summary = uiState.statsSummary

    val animatedTotal by animateFloatAsState(
        targetValue = summary.totalPaise.toFloat(),
        animationSpec = MotionTokens.CountUpSpec,
        label = "stats_total_anim"
    )
    val animatedAvg by animateFloatAsState(
        targetValue = summary.averageDailyPaise.toFloat(),
        animationSpec = MotionTokens.CountUpSpec,
        label = "stats_avg_anim"
    )

    var selectedSliceIndex by remember(summary.period, summary.slices.size) { mutableIntStateOf(-1) }
    var selectedBarIndex by remember(summary.period, summary.bars.size) { mutableIntStateOf(-1) }

    val chartSweep = remember { Animatable(0f) }
    LaunchedEffect(summary.period, summary.totalPaise, summary.slices.size) {
        chartSweep.snapTo(0f)
        chartSweep.animateTo(1f, MotionTokens.ChartSweepSpec)
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isExpanded = maxWidth >= 840.dp
        val hasNavRail = maxWidth >= 600.dp
        val isCompactWidth = maxWidth < 360.dp
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listBottomPadding = if (hasNavRail) 32.dp else navBottomInset + 108.dp

        if (isExpanded && summary.totalPaise > 0L) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.stats_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = summary.periodLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                    }

                    PeriodSegmentedControl(
                        selectedPeriod = uiState.statsPeriod,
                        onSelect = onSelectPeriod
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.stats_total_label).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(animatedTotal.roundToLong()),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${summary.transactionCount} spends",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        PremiumCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.stats_daily_avg).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(animatedAvg.roundToLong()),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "per day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    PremiumCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            val inspectedBar = summary.bars.getOrNull(selectedBarIndex)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.stats_spending_trend),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary
                                )
                                if (inspectedBar != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surfaceElevated)
                                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${inspectedBar.fullDateLabel} • ${IndianCurrencyFormatter.formatPaise(inspectedBar.totalPaise)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            CustomSpendingBarChart(
                                bars = summary.bars,
                                sweep = chartSweep.value,
                                selectedIndex = selectedBarIndex,
                                onSelectBar = { idx ->
                                    selectedBarIndex = if (selectedBarIndex == idx) -1 else idx
                                }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "stats_donut_chart") {
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.stats_category_split),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap slice to inspect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                                CustomCategoryDonutChart(
                                    slices = summary.slices,
                                    totalPaise = summary.totalPaise,
                                    sweep = chartSweep.value,
                                    selectedIndex = selectedSliceIndex,
                                    onSelectSlice = { idx ->
                                        selectedSliceIndex = if (selectedSliceIndex == idx) -1 else idx
                                    }
                                )
                            }
                        }
                    }

                    items(
                        items = summary.slices,
                        key = { it.category.id }
                    ) { slice ->
                        val idx = summary.slices.indexOf(slice)
                        CategoryBreakdownRow(
                            slice = slice,
                            isSelected = idx == selectedSliceIndex,
                            onClick = {
                                selectedSliceIndex = if (selectedSliceIndex == idx) -1 else idx
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = listBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "stats_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.stats_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = summary.periodLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }

                        PeriodSegmentedControl(
                            selectedPeriod = uiState.statsPeriod,
                            onSelect = onSelectPeriod
                        )
                    }
                }

                item(key = "stats_kpis") {
                    val totalFormatted = IndianCurrencyFormatter.formatPaise(animatedTotal.roundToLong())
                    val avgFormatted = IndianCurrencyFormatter.formatPaise(animatedAvg.roundToLong())
                    val kpiValueStyle = if (isCompactWidth || totalFormatted.length > 10 || avgFormatted.length > 10) {
                        MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.headlineLarge
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.stats_total_label).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = totalFormatted,
                                    style = kpiValueStyle.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${summary.transactionCount} spends",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }

                        PremiumCard(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.stats_daily_avg).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = avgFormatted,
                                    style = kpiValueStyle.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "per day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (summary.totalPaise <= 0L) {
                    item(key = "stats_empty") {
                        EmptyStateIllustration(
                            title = stringResource(R.string.stats_empty_title),
                            subtitle = stringResource(R.string.stats_empty_subtitle)
                        )
                    }
                } else {
                    item(key = "stats_bar_chart") {
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                val inspectedBar = summary.bars.getOrNull(selectedBarIndex)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.stats_spending_trend),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                    if (inspectedBar != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceElevated)
                                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${inspectedBar.fullDateLabel} • ${IndianCurrencyFormatter.formatPaise(inspectedBar.totalPaise)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                CustomSpendingBarChart(
                                    bars = summary.bars,
                                    sweep = chartSweep.value,
                                    selectedIndex = selectedBarIndex,
                                    onSelectBar = { idx ->
                                        selectedBarIndex = if (selectedBarIndex == idx) -1 else idx
                                    }
                                )
                            }
                        }
                    }

                    item(key = "stats_donut_chart") {
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.stats_category_split),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Tap slice to inspect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                CustomCategoryDonutChart(
                                    slices = summary.slices,
                                    totalPaise = summary.totalPaise,
                                    sweep = chartSweep.value,
                                    selectedIndex = selectedSliceIndex,
                                    onSelectSlice = { idx ->
                                        selectedSliceIndex = if (selectedSliceIndex == idx) -1 else idx
                                    }
                                )
                            }
                        }
                    }

                    items(
                        items = summary.slices,
                        key = { it.category.id }
                    ) { slice ->
                        val idx = summary.slices.indexOf(slice)
                        CategoryBreakdownRow(
                            slice = slice,
                            isSelected = idx == selectedSliceIndex,
                            onClick = {
                                selectedSliceIndex = if (selectedSliceIndex == idx) -1 else idx
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodSegmentedControl(
    selectedPeriod: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    val colors = MeraTheme.colors
    val items = listOf(
        StatsPeriod.WEEKLY to stringResource(R.string.period_weekly),
        StatsPeriod.MONTHLY to stringResource(R.string.period_monthly),
        StatsPeriod.YEARLY to stringResource(R.string.period_yearly)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (period, label) ->
            val selected = period == selectedPeriod
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) colors.accentGradient else Brush.linearGradient(
                            listOf(Color.Transparent, Color.Transparent)
                        )
                    )
                    .clickable { onSelect(period) }
                    .testTag("period_${period.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun CustomCategoryDonutChart(
    slices: List<CategorySpendSlice>,
    totalPaise: Long,
    sweep: Float,
    selectedIndex: Int,
    onSelectSlice: (Int) -> Unit
) {
    val colors = MeraTheme.colors
    val activeSlice = slices.getOrNull(selectedIndex)

    val sliceAngles = remember(slices) {
        var cursor = -90f
        slices.map { slice ->
            val span = (slice.percentage * 360f).coerceAtLeast(2f)
            val pair = cursor to span
            cursor += span
            pair
        }
    }

    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slices) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val outerR = size.width / 2f
                        val innerR = outerR * 0.45f
                        if (dist in innerR..outerR) {
                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (deg < -90f) deg += 360f
                            // Normalize relative to -90
                            val normalized = (deg + 90f + 360f) % 360f
                            var acc = 0f
                            slices.forEachIndexed { idx, slice ->
                                val span = (slice.percentage * 360f).coerceAtLeast(2f)
                                if (normalized in acc..(acc + span)) {
                                    onSelectSlice(idx)
                                    return@detectTapGestures
                                }
                                acc += span
                            }
                        }
                    }
                }
        ) {
            val baseStroke = 28.dp.toPx()
            val gapDeg = if (slices.size > 1) 2.5f else 0f

            drawCircle(
                color = colors.borderSubtle.copy(alpha = 0.45f),
                radius = (size.minDimension - baseStroke) / 2f,
                style = Stroke(width = baseStroke)
            )

            sliceAngles.forEachIndexed { idx, (start, rawSpan) ->
                val animatedSpan = (rawSpan * sweep - gapDeg).coerceAtLeast(1f)
                val isSelected = idx == selectedIndex
                val strokeW = if (isSelected) baseStroke * 1.18f else baseStroke
                val dimAlpha = if (selectedIndex != -1 && !isSelected) 0.35f else 1f
                val slice = slices[idx]
                val inset = baseStroke * 0.65f
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(slice.category.colorStartHex).copy(alpha = dimAlpha),
                            Color(slice.category.colorEndHex).copy(alpha = dimAlpha)
                        )
                    ),
                    startAngle = start,
                    sweepAngle = animatedSpan,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            if (activeSlice != null) {
                Text(
                    text = activeSlice.category.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = IndianCurrencyFormatter.formatCompact(activeSlice.totalPaise),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = "${(activeSlice.percentage * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentEnd
                )
            } else {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = IndianCurrencyFormatter.formatCompact(totalPaise),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun CustomSpendingBarChart(
    bars: List<SpendingBarBucket>,
    sweep: Float,
    selectedIndex: Int,
    onSelectBar: (Int) -> Unit
) {
    val colors = MeraTheme.colors
    val maxPaise = remember(bars) { bars.maxOfOrNull { it.totalPaise }?.coerceAtLeast(100L) ?: 100L }
    val avgPaise = remember(bars) {
        val nonZero = bars.filter { it.totalPaise > 0L }
        if (nonZero.isEmpty()) 0L else nonZero.sumOf { it.totalPaise } / nonZero.size
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(bars) {
                        detectTapGestures { offset ->
                            if (bars.isEmpty()) return@detectTapGestures
                            val slotWidth = size.width.toFloat() / bars.size
                            val idx = (offset.x / slotWidth).toInt().coerceIn(0, bars.lastIndex)
                            onSelectBar(idx)
                        }
                    }
            ) {
                val count = bars.size.coerceAtLeast(1)
                val chartHeight = size.height - 12.dp.toPx()
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceIn(4.dp.toPx(), 24.dp.toPx())

                // Dashed average line
                if (avgPaise > 0L) {
                    val avgY = chartHeight * (1f - (avgPaise.toFloat() / maxPaise.toFloat()))
                    drawLine(
                        color = colors.textMuted.copy(alpha = 0.45f),
                        start = Offset(0f, avgY),
                        end = Offset(size.width, avgY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    )
                }

                bars.forEachIndexed { idx, bucket ->
                    val ratio = (bucket.totalPaise.toFloat() / maxPaise.toFloat()).coerceIn(0f, 1f)
                    val barHeight = (chartHeight * ratio * sweep).coerceAtLeast(
                        if (bucket.totalPaise > 0L) 4.dp.toPx() else 2.dp.toPx()
                    )
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val top = chartHeight - barHeight

                    val isSelected = idx == selectedIndex
                    val alpha = when {
                        selectedIndex != -1 && !isSelected -> 0.32f
                        bucket.totalPaise == 0L -> 0.25f
                        else -> 1f
                    }

                    val barBrush = if (bucket.totalPaise == 0L) {
                        Brush.verticalGradient(listOf(colors.borderSubtle, colors.borderSubtle))
                    } else if (bucket.isHighlighted || isSelected) {
                        Brush.verticalGradient(
                            listOf(
                                colors.accentEnd.copy(alpha = alpha),
                                colors.accentStart.copy(alpha = alpha)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                colors.accentStart.copy(alpha = alpha * 0.9f),
                                colors.accentEnd.copy(alpha = alpha * 0.55f)
                            )
                        )
                    }

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            Text(
                text = IndianCurrencyFormatter.formatCompact(maxPaise),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEach { bucket ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (bucket.label.isNotEmpty()) {
                        Text(
                            text = bucket.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bucket.isHighlighted) colors.accentEnd else colors.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    slice: CategorySpendSlice,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MeraTheme.colors
    PremiumCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.5.dp,
                        brush = colors.accentGradient,
                        shape = RoundedCornerShape(24.dp)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryAvatar(category = slice.category, size = 40.dp, iconSize = 18.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${slice.transactionCount} transactions • ${(slice.percentage * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = IndianCurrencyFormatter.formatPaise(slice.totalPaise),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(slice.percentage.coerceIn(0.03f, 1f))
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(slice.category.colorStartHex),
                                    Color(slice.category.colorEndHex)
                                )
                            )
                        )
                )
            }
        }
    }
}

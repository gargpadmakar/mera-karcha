@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)

package com.padmakar.merakarcha.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.ui.components.BudgetProgressRing
import com.padmakar.merakarcha.ui.components.EmptyStateIllustration
import com.padmakar.merakarcha.ui.components.ExpenseListRow
import com.padmakar.merakarcha.ui.components.PremiumCard
import com.padmakar.merakarcha.ui.components.SkeletonShimmerList
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import com.padmakar.merakarcha.ui.viewmodel.MainUiState
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun HomeScreen(
    uiState: MainUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val listState = rememberLazyListState()

    // Trigger automatic pagination when nearing bottom of list
    val shouldLoadMore by remember(uiState.hasMoreHome, uiState.isLoading) {
        derivedStateOf {
            if (!uiState.hasMoreHome || uiState.isLoading) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                layoutInfo.totalItemsCount > 0 && lastVisible >= layoutInfo.totalItemsCount - 3
            }
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.monthlyExpenses.size) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    val collapseProgress by remember {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / 340f).coerceIn(0f, 1f)
            }
        }
    }

    val animatedMonthTotal by animateFloatAsState(
        targetValue = uiState.monthTotalPaise.toFloat(),
        animationSpec = MotionTokens.CountUpSpec,
        label = "month_total_count_up"
    )
    val animatedTodayTotal by animateFloatAsState(
        targetValue = uiState.todayTotalPaise.toFloat(),
        animationSpec = MotionTokens.CountUpSpec,
        label = "today_total_count_up"
    )

    val monthLabel = remember(uiState.selectedYearMonth) {
        DateGroupingUtils.formatMonthYear(uiState.selectedYearMonth)
    }
    val isCurrentMonth = uiState.selectedYearMonth == YearMonth.now()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isExpanded = maxWidth >= 840.dp
        val hasNavRail = maxWidth >= 600.dp
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listBottomPadding = if (hasNavRail) 32.dp else navBottomInset + 108.dp

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accentStart.copy(alpha = if (colors.isDark) 0.16f else 0.08f),
                        colors.accentEnd.copy(alpha = if (colors.isDark) 0.08f else 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.18f),
                    radius = size.width * 0.68f
                )
            )
        }

        if (isExpanded) {
            // Canonical Two-Pane Layout for Tablets / Unfolded Foldables
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PinnedCompactTopBar(
                        monthLabel = monthLabel,
                        monthTotalPaise = animatedMonthTotal.roundToLong(),
                        collapseProgress = 0f,
                        budgetProgress = uiState.budgetProgress,
                        hasBudget = uiState.settings.monthlyBudgetPaise > 0L
                    )
                    HeroSpendCard(
                        monthLabel = monthLabel,
                        isCurrentMonth = isCurrentMonth,
                        monthTotalPaise = animatedMonthTotal.roundToLong(),
                        todayTotalPaise = animatedTodayTotal.roundToLong(),
                        budgetPaise = uiState.settings.monthlyBudgetPaise,
                        budgetProgress = uiState.budgetProgress,
                        isWarning80 = uiState.isBudgetWarning80,
                        isOver100 = uiState.isBudgetOver100,
                        collapseProgress = 0f,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth
                    )
                    if (uiState.isBudgetWarning80 || uiState.isBudgetOver100) {
                        BudgetWarningBanner(
                            monthTotalPaise = uiState.monthTotalPaise,
                            budgetPaise = uiState.settings.monthlyBudgetPaise,
                            progress = uiState.budgetProgress,
                            isOver100 = uiState.isBudgetOver100
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    homeActivityListContent(
                        uiState = uiState,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onExpenseClick = onExpenseClick,
                        onDeleteExpense = onDeleteExpense,
                        onLoadMore = onLoadMore
                    )
                }
            }
        } else {
            // Compact & Medium Single-Column Layout
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                PinnedCompactTopBar(
                    monthLabel = monthLabel,
                    monthTotalPaise = animatedMonthTotal.roundToLong(),
                    collapseProgress = collapseProgress,
                    budgetProgress = uiState.budgetProgress,
                    hasBudget = uiState.settings.monthlyBudgetPaise > 0L
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = listBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "hero_card") {
                        HeroSpendCard(
                            monthLabel = monthLabel,
                            isCurrentMonth = isCurrentMonth,
                            monthTotalPaise = animatedMonthTotal.roundToLong(),
                            todayTotalPaise = animatedTodayTotal.roundToLong(),
                            budgetPaise = uiState.settings.monthlyBudgetPaise,
                            budgetProgress = uiState.budgetProgress,
                            isWarning80 = uiState.isBudgetWarning80,
                            isOver100 = uiState.isBudgetOver100,
                            collapseProgress = collapseProgress,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth
                        )
                    }

                    if (uiState.isBudgetWarning80 || uiState.isBudgetOver100) {
                        item(key = "budget_warning_banner") {
                            BudgetWarningBanner(
                                monthTotalPaise = uiState.monthTotalPaise,
                                budgetPaise = uiState.settings.monthlyBudgetPaise,
                                progress = uiState.budgetProgress,
                                isOver100 = uiState.isBudgetOver100
                            )
                        }
                    }

                    homeActivityListContent(
                        uiState = uiState,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onExpenseClick = onExpenseClick,
                        onDeleteExpense = onDeleteExpense,
                        onLoadMore = onLoadMore
                    )
                }
            }
        }
    }
}

private fun LazyListScope.homeActivityListContent(
    uiState: MainUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onExpenseClick: (Long) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onLoadMore: () -> Unit
) {
    item(key = "activity_header") {
        val colors = MeraTheme.colors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.transactions_header),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!uiState.isLoading && uiState.totalMonthCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.pagination_showing,
                        uiState.monthlyExpenses.size,
                        uiState.totalMonthCount
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    if (uiState.isLoading) {
        item(key = "skeleton_shimmer") {
            SkeletonShimmerList()
        }
    } else if (uiState.dayGroups.isEmpty()) {
        item(key = "empty_home") {
            EmptyStateIllustration(
                title = stringResource(R.string.empty_month_title),
                subtitle = stringResource(R.string.empty_month_subtitle)
            )
        }
    } else {
        var runningIndex = 0
        uiState.dayGroups.forEach { group ->
            item(key = "day_header_${group.date}") {
                val colors = MeraTheme.colors
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(group.totalPaise),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            itemsIndexed(
                items = group.items,
                key = { _, item -> item.expense.id }
            ) { localIdx, item ->
                val staggerIdx = runningIndex + localIdx
                ExpenseListRow(
                    item = item,
                    indexInList = staggerIdx,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    onClick = { onExpenseClick(item.expense.id) },
                    onDelete = { onDeleteExpense(item.expense) },
                    sharedKeyPrefix = "home"
                )
            }
            runningIndex += group.items.size
        }

        item(key = "home_pagination_footer") {
            PaginationFooter(
                loadedCount = uiState.monthlyExpenses.size,
                totalCount = uiState.totalMonthCount,
                hasMore = uiState.hasMoreHome,
                onLoadMore = onLoadMore
            )
        }
    }
}

@Composable
fun PaginationFooter(
    loadedCount: Int,
    totalCount: Int,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasMore) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                    .clickable(onClick = onLoadMore)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("btn_load_more")
            ) {
                Text(
                    text = "${stringResource(R.string.pagination_load_more)} ($loadedCount/$totalCount)",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.accentEnd,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else if (totalCount > 0) {
            Text(
                text = stringResource(R.string.pagination_all_loaded, totalCount),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun PinnedCompactTopBar(
    monthLabel: String,
    monthTotalPaise: Long,
    collapseProgress: Float,
    budgetProgress: Float,
    hasBudget: Boolean
) {
    val colors = MeraTheme.colors
    val isCollapsed = collapseProgress > 0.45f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = isCollapsed,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = monthLabel.substringBefore(" "),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(monthTotalPaise),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (isCollapsed && hasBudget) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.borderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(budgetProgress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.accentGradient)
                )
            }
        }
    }
}

@Composable
private fun HeroSpendCard(
    monthLabel: String,
    isCurrentMonth: Boolean,
    monthTotalPaise: Long,
    todayTotalPaise: Long,
    budgetPaise: Long,
    budgetProgress: Float,
    isWarning80: Boolean,
    isOver100: Boolean,
    collapseProgress: Float,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val colors = MeraTheme.colors
    val hasBudget = budgetPaise > 0L

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactWidth = maxWidth < 360.dp
        val cardPadding = if (isCompactWidth) 16.dp else 20.dp
        val ringSize = if (isCompactWidth) 74.dp else 86.dp
        val monthFormatted = IndianCurrencyFormatter.formatPaise(monthTotalPaise)
        val totalTextStyle = when {
            isCompactWidth && monthFormatted.length > 9 -> MaterialTheme.typography.headlineLarge
            monthFormatted.length > 11 -> MaterialTheme.typography.headlineLarge
            monthFormatted.length > 8 -> MaterialTheme.typography.displayMedium
            else -> MaterialTheme.typography.displayLarge
        }

        PremiumCard(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = 1f - (collapseProgress * 0.35f)
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    val s = 1f - (collapseProgress * 0.03f)
                    scaleX = s
                    scaleY = s
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(cardPadding)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onPreviousMonth,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = stringResource(R.string.cd_previous_month),
                                tint = colors.textPrimary
                            )
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.cd_next_month),
                                tint = colors.textPrimary
                            )
                        }
                    }

                    if (isCurrentMonth) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("home_today_badge")
                        ) {
                            Text(
                                text = "${stringResource(R.string.today_spend_label)} ",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(todayTotalPaise),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.this_month_spend).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = monthFormatted,
                            style = totalTextStyle.copy(
                                fontFeatureSettings = "tnum",
                                lineHeight = (totalTextStyle.fontSize.value + 4f).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_month_total")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val budgetSubtitle = when {
                            !hasBudget -> stringResource(R.string.budget_not_set)
                            monthTotalPaise > budgetPaise -> stringResource(
                                R.string.budget_exceeded,
                                IndianCurrencyFormatter.formatPaise(monthTotalPaise - budgetPaise)
                            )
                            else -> stringResource(
                                R.string.budget_remaining,
                                IndianCurrencyFormatter.formatPaise(budgetPaise - monthTotalPaise)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = budgetSubtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = when {
                                    isOver100 -> colors.danger
                                    isWarning80 -> colors.warning
                                    else -> colors.textSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasBudget) {
                                Text(
                                    text = "• of ${IndianCurrencyFormatter.formatCompact(budgetPaise)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    BudgetProgressRing(
                        progress = budgetProgress,
                        hasBudget = hasBudget,
                        isWarning80 = isWarning80,
                        isOver100 = isOver100,
                        size = ringSize,
                        strokeWidth = if (isCompactWidth) 7.dp else 8.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetWarningBanner(
    monthTotalPaise: Long,
    budgetPaise: Long,
    progress: Float,
    isOver100: Boolean
) {
    val colors = MeraTheme.colors
    val tint = if (isOver100) colors.danger else colors.warning
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isOver100) {
                    stringResource(R.string.budget_over_title)
                } else {
                    stringResource(R.string.budget_warning_title)
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            val bodyText = if (isOver100) {
                stringResource(
                    R.string.budget_over_body,
                    IndianCurrencyFormatter.formatPaise(monthTotalPaise - budgetPaise),
                    IndianCurrencyFormatter.formatPaise(budgetPaise)
                )
            } else {
                stringResource(
                    R.string.budget_warning_body,
                    (progress * 100f).roundToInt(),
                    IndianCurrencyFormatter.formatPaise(budgetPaise),
                    IndianCurrencyFormatter.formatPaise((budgetPaise - monthTotalPaise).coerceAtLeast(0L))
                )
            }
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

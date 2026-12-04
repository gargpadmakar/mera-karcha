@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)

package com.padmakar.merakarcha.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.DateRangePreset
import com.padmakar.merakarcha.domain.model.Expense
import com.padmakar.merakarcha.domain.model.PaymentMode
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.ui.components.CategoryAvatar
import com.padmakar.merakarcha.ui.components.CategoryVisuals
import com.padmakar.merakarcha.ui.components.EmptyStateIllustration
import com.padmakar.merakarcha.ui.components.ExpenseListRow
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: MainUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onQueryChange: (String) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onSelectPaymentMode: (PaymentMode?) -> Unit,
    onSelectDatePreset: (DateRangePreset, Long?, Long?) -> Unit,
    onClearFilters: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    var showDateRangeDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val shouldLoadMore by remember(uiState.hasMoreSearch, uiState.isLoading) {
        derivedStateOf {
            if (!uiState.hasMoreSearch || uiState.isLoading) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                layoutInfo.totalItemsCount > 0 && lastVisible >= layoutInfo.totalItemsCount - 3
            }
        }
    }

    LaunchedEffect(shouldLoadMore, uiState.filteredExpenses.size) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isExpanded = maxWidth >= 840.dp
        val hasNavRail = maxWidth >= 600.dp
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listBottomPadding = if (hasNavRail) 32.dp else navBottomInset + 108.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    SearchControlsPanel(
                        uiState = uiState,
                        onQueryChange = onQueryChange,
                        onToggleCategory = onToggleCategory,
                        onSelectPaymentMode = onSelectPaymentMode,
                        onSelectDatePreset = onSelectDatePreset,
                        onShowCustomRange = { showDateRangeDialog = true },
                        onClearFilters = onClearFilters
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    searchResultsListContent(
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
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = listBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "search_header") {
                    SearchControlsPanel(
                        uiState = uiState,
                        onQueryChange = onQueryChange,
                        onToggleCategory = onToggleCategory,
                        onSelectPaymentMode = onSelectPaymentMode,
                        onSelectDatePreset = onSelectDatePreset,
                        onShowCustomRange = { showDateRangeDialog = true },
                        onClearFilters = onClearFilters
                    )
                }

                searchResultsListContent(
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

    if (showDateRangeDialog) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null) {
                            onSelectDatePreset(DateRangePreset.CUSTOM, s, e)
                        }
                        showDateRangeDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                modifier = Modifier.height(420.dp)
            )
        }
    }
}

@Composable
private fun SearchControlsPanel(
    uiState: MainUiState,
    onQueryChange: (String) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onSelectPaymentMode: (PaymentMode?) -> Unit,
    onSelectDatePreset: (DateRangePreset, Long?, Long?) -> Unit,
    onShowCustomRange: () -> Unit,
    onClearFilters: () -> Unit
) {
    val colors = MeraTheme.colors
    val filter = uiState.filter

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.search_title),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.textPrimary
            )
            if (filter.hasActiveFilters) {
                Text(
                    text = stringResource(R.string.filter_clear),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentEnd,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClearFilters)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        OutlinedTextField(
            value = filter.query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textSecondary
                )
            },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.filter_clear),
                            tint = colors.textSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceCard,
                unfocusedContainerColor = colors.surfaceCard,
                focusedBorderColor = colors.accentStart,
                unfocusedBorderColor = colors.borderSubtle,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accentEnd
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "mode_all") {
                FilterPill(
                    label = stringResource(R.string.mode_all),
                    selected = filter.paymentMode == null,
                    onClick = { onSelectPaymentMode(null) }
                )
            }
            items(PaymentMode.entries, key = { it.name }) { mode ->
                FilterPill(
                    label = mode.storageKey,
                    selected = filter.paymentMode == mode,
                    onClick = {
                        onSelectPaymentMode(
                            if (filter.paymentMode == mode) null else mode
                        )
                    }
                )
            }
        }

        val datePresets = listOf(
            DateRangePreset.ALL to stringResource(R.string.range_all),
            DateRangePreset.THIS_WEEK to stringResource(R.string.range_week),
            DateRangePreset.THIS_MONTH to stringResource(R.string.range_month),
            DateRangePreset.LAST_30_DAYS to stringResource(R.string.range_30_days),
            DateRangePreset.CUSTOM to stringResource(R.string.range_custom)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(datePresets, key = { it.first.name }) { (preset, label) ->
                FilterPill(
                    label = label,
                    selected = filter.dateRangePreset == preset,
                    onClick = {
                        if (preset == DateRangePreset.CUSTOM) {
                            onShowCustomRange()
                        } else {
                            onSelectDatePreset(preset, null, null)
                        }
                    }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.categories, key = { it.id }) { cat ->
                val selected = cat.id in filter.selectedCategoryIds
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) colors.surfaceElevated else colors.surfaceCard)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            brush = if (selected) {
                                CategoryVisuals.gradientBrush(cat)
                            } else {
                                androidx.compose.ui.graphics.SolidColor(colors.borderSubtle)
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onToggleCategory(cat.id) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    CategoryAvatar(category = cat, size = 22.dp, iconSize = 12.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.textPrimary else colors.textSecondary
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surfaceElevated.copy(alpha = 0.7f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.search_results_summary,
                    uiState.totalFilteredCount,
                    IndianCurrencyFormatter.formatPaise(uiState.filteredTotalPaise)
                ),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            if (uiState.totalFilteredCount > 0) {
                Text(
                    text = stringResource(
                        R.string.pagination_showing,
                        uiState.filteredExpenses.size,
                        uiState.totalFilteredCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun LazyListScope.searchResultsListContent(
    uiState: MainUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onExpenseClick: (Long) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onLoadMore: () -> Unit
) {
    if (uiState.filteredDayGroups.isEmpty()) {
        item(key = "search_empty") {
            EmptyStateIllustration(
                title = stringResource(R.string.search_empty_title),
                subtitle = stringResource(R.string.search_empty_subtitle)
            )
        }
    } else {
        var runningIndex = 0
        uiState.filteredDayGroups.forEach { group ->
            item(key = "search_day_${group.date}") {
                val colors = MeraTheme.colors
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(group.totalPaise),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            itemsIndexed(
                items = group.items,
                key = { _, item -> "search_${item.expense.id}" }
            ) { idx, item ->
                ExpenseListRow(
                    item = item,
                    indexInList = runningIndex + idx,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    onClick = { onExpenseClick(item.expense.id) },
                    onDelete = { onDeleteExpense(item.expense) },
                    sharedKeyPrefix = "search"
                )
            }
            runningIndex += group.items.size
        }

        item(key = "search_pagination_footer") {
            PaginationFooter(
                loadedCount = uiState.filteredExpenses.size,
                totalCount = uiState.totalFilteredCount,
                hasMore = uiState.hasMoreSearch,
                onLoadMore = onLoadMore
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MeraTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) {
                    colors.accentGradient
                } else {
                    Brush.linearGradient(listOf(colors.surfaceCard, colors.surfaceCard))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else colors.borderSubtle,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else colors.textSecondary
        )
    }
}

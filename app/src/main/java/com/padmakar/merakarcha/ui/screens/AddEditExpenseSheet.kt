@file:OptIn(ExperimentalLayoutApi::class)

package com.padmakar.merakarcha.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.PaymentMode
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.ui.components.CategoryAvatar
import com.padmakar.merakarcha.ui.components.CategoryVisuals
import com.padmakar.merakarcha.ui.components.GradientPrimaryButton
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import com.padmakar.merakarcha.ui.viewmodel.ExpenseSheetState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseSheet(
    sheetState: ExpenseSheetState,
    categories: List<Category>,
    onClose: () -> Unit,
    onSave: (
        existingId: Long?,
        amountPaise: Long,
        categoryId: Long,
        note: String,
        timestampMillis: Long,
        paymentMode: PaymentMode
    ) -> Unit,
    onCreateCategory: (
        name: String,
        iconKey: String,
        startHex: Long,
        endHex: Long,
        onCreated: (Long) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val editingItem = (sheetState as? ExpenseSheetState.Edit)?.expenseWithCategory
    var rawAmount by remember(sheetState) {
        mutableStateOf(
            if (editingItem != null) {
                IndianCurrencyFormatter.paiseToEditableInput(editingItem.expense.amountPaise)
            } else {
                ""
            }
        )
    }
    var selectedCategoryId by remember(sheetState, categories) {
        mutableLongStateOf(
            editingItem?.expense?.categoryId ?: categories.firstOrNull()?.id ?: 1L
        )
    }
    var paymentMode by remember(sheetState) {
        mutableStateOf(editingItem?.expense?.paymentMode ?: PaymentMode.UPI)
    }
    var timestampMillis by remember(sheetState) {
        mutableLongStateOf(editingItem?.expense?.timestampMillis ?: System.currentTimeMillis())
    }
    var note by remember(sheetState) {
        mutableStateOf(editingItem?.expense?.note ?: "")
    }

    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingPickedDate by remember { mutableStateOf(LocalDate.now()) }
    var isSavedCheckmark by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }

    val amountShake = remember { Animatable(0f) }

    BackHandler {
        if (!isSavedCheckmark) onClose()
    }

    fun appendDigit(token: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        showAmountError = false
        if (token == ".") {
            if (!rawAmount.contains(".")) {
                rawAmount = if (rawAmount.isEmpty()) "0." else "$rawAmount."
            }
            return
        }
        val parts = rawAmount.split(".")
        if (parts.size > 1 && parts[1].length >= 2) return
        if (parts[0].length >= 8 && !rawAmount.contains(".")) return
        rawAmount = if (rawAmount == "0") token else "$rawAmount$token"
    }

    fun backspace() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (rawAmount.isNotEmpty()) {
            rawAmount = rawAmount.dropLast(1)
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideSheet = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .widthIn(max = if (isWideSheet) 980.dp else 620.dp)
                .fillMaxSize()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingItem != null) {
                        stringResource(R.string.edit_expense_title)
                    } else {
                        stringResource(R.string.add_expense_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .testTag("btn_close_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = colors.textPrimary
                    )
                }
            }

            if (isWideSheet) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpenseFormFields(
                            rawAmount = rawAmount,
                            showAmountError = showAmountError,
                            amountShakeOffset = amountShake.value,
                            categories = categories,
                            selectedCategoryId = selectedCategoryId,
                            paymentMode = paymentMode,
                            timestampMillis = timestampMillis,
                            note = note,
                            onSelectCategory = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategoryId = it
                            },
                            onOpenCustomCategory = { showCustomCategoryDialog = true },
                            onSelectPaymentMode = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                paymentMode = it
                            },
                            onSetTimestamp = { timestampMillis = it },
                            onOpenDatePicker = { showDatePicker = true },
                            onNoteChange = { note = it }
                        )
                    }

                    ExpenseKeypadPanel(
                        editingMode = editingItem != null,
                        isSavedCheckmark = isSavedCheckmark,
                        onDigit = ::appendDigit,
                        onBackspace = ::backspace,
                        onSaveClick = {
                            val paise = IndianCurrencyFormatter.parseInputToPaise(rawAmount)
                            if (paise <= 0L) {
                                showAmountError = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    listOf(-18f, 18f, -12f, 12f, 0f).forEach { offset ->
                                        amountShake.animateTo(offset, MotionTokens.SnappySpring)
                                    }
                                }
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                isSavedCheckmark = true
                                scope.launch {
                                    delay(340)
                                    onSave(
                                        editingItem?.expense?.id,
                                        paise,
                                        selectedCategoryId,
                                        note,
                                        timestampMillis,
                                        paymentMode
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .clip(RoundedCornerShape(28.dp))
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ExpenseFormFields(
                        rawAmount = rawAmount,
                        showAmountError = showAmountError,
                        amountShakeOffset = amountShake.value,
                        categories = categories,
                        selectedCategoryId = selectedCategoryId,
                        paymentMode = paymentMode,
                        timestampMillis = timestampMillis,
                        note = note,
                        onSelectCategory = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedCategoryId = it
                        },
                        onOpenCustomCategory = { showCustomCategoryDialog = true },
                        onSelectPaymentMode = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            paymentMode = it
                        },
                        onSetTimestamp = { timestampMillis = it },
                        onOpenDatePicker = { showDatePicker = true },
                        onNoteChange = { note = it }
                    )
                }

                ExpenseKeypadPanel(
                    editingMode = editingItem != null,
                    isSavedCheckmark = isSavedCheckmark,
                    onDigit = ::appendDigit,
                    onBackspace = ::backspace,
                    onSaveClick = {
                        val paise = IndianCurrencyFormatter.parseInputToPaise(rawAmount)
                        if (paise <= 0L) {
                            showAmountError = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                listOf(-18f, 18f, -12f, 12f, 0f).forEach { offset ->
                                    amountShake.animateTo(offset, MotionTokens.SnappySpring)
                                }
                            }
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            isSavedCheckmark = true
                            scope.launch {
                                delay(340)
                                onSave(
                                    editingItem?.expense?.id,
                                    paise,
                                    selectedCategoryId,
                                    note,
                                    timestampMillis,
                                    paymentMode
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showCustomCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showCustomCategoryDialog = false },
            onCreate = { name, iconKey, startHex, endHex ->
                showCustomCategoryDialog = false
                onCreateCategory(name, iconKey, startHex, endHex) { newId ->
                    selectedCategoryId = newId
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestampMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            pendingPickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentDt = Instant.ofEpochMilli(timestampMillis).atZone(ZoneId.systemDefault())
        val timeState = rememberTimePickerState(
            initialHour = currentDt.hour,
            initialMinute = currentDt.minute
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = timeState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showTimePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            val combined = LocalDateTime.of(
                                pendingPickedDate,
                                LocalTime.of(timeState.hour, timeState.minute)
                            )
                            timestampMillis = combined.atZone(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli()
                            showTimePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseFormFields(
    rawAmount: String,
    showAmountError: Boolean,
    amountShakeOffset: Float,
    categories: List<Category>,
    selectedCategoryId: Long,
    paymentMode: PaymentMode,
    timestampMillis: Long,
    note: String,
    onSelectCategory: (Long) -> Unit,
    onOpenCustomCategory: () -> Unit,
    onSelectPaymentMode: (PaymentMode) -> Unit,
    onSetTimestamp: (Long) -> Unit,
    onOpenDatePicker: () -> Unit,
    onNoteChange: (String) -> Unit
) {
    val colors = MeraTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = amountShakeOffset }
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceCard)
            .border(
                width = 1.dp,
                color = if (showAmountError) colors.danger else colors.borderSubtle,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(vertical = 18.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val formattedInput = IndianCurrencyFormatter.formatKeypadInput(rawAmount)
        val amountDisplayStyle = when {
            formattedInput.length > 10 -> MaterialTheme.typography.headlineLarge
            formattedInput.length > 7 -> MaterialTheme.typography.displayMedium
            else -> MaterialTheme.typography.displayLarge
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "₹",
                style = MaterialTheme.typography.displayMedium,
                color = colors.accentEnd
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formattedInput,
                style = amountDisplayStyle,
                color = if (rawAmount.isEmpty()) colors.textMuted else colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("sheet_amount_display")
            )
        }
        if (showAmountError) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.error_invalid_amount),
                style = MaterialTheme.typography.labelMedium,
                color = colors.danger
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.label_category),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(categories, key = { it.id }) { cat ->
                val selected = cat.id == selectedCategoryId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) colors.surfaceElevated else colors.surfaceCard)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            brush = if (selected) {
                                CategoryVisuals.gradientBrush(cat)
                            } else {
                                androidx.compose.ui.graphics.SolidColor(colors.borderSubtle)
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onSelectCategory(cat.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("cat_pill_${cat.name}")
                ) {
                    CategoryAvatar(category = cat, size = 28.dp, iconSize = 15.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.textPrimary else colors.textSecondary
                    )
                }
            }

            item(key = "add_custom_cat") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenCustomCategory)
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                        .testTag("btn_custom_category")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_add_custom_category),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PaymentMode.entries.forEach { mode ->
            val selected = mode == paymentMode
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) colors.surfaceElevated else colors.surfaceCard)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        brush = if (selected) {
                            colors.accentGradient
                        } else {
                            androidx.compose.ui.graphics.SolidColor(colors.borderSubtle)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectPaymentMode(mode) }
                    .testTag("mode_${mode.storageKey}"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CategoryVisuals.iconForPaymentMode(mode),
                    contentDescription = null,
                    tint = if (selected) colors.accentEnd else colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = mode.storageKey,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.textPrimary else colors.textSecondary
                )
            }
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DateQuickChip(
            label = stringResource(R.string.chip_now),
            onClick = { onSetTimestamp(System.currentTimeMillis()) }
        )
        DateQuickChip(
            label = stringResource(R.string.chip_yesterday),
            onClick = {
                val yesterday = LocalDate.now().minusDays(1)
                onSetTimestamp(
                    yesterday.atTime(LocalTime.now())
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                )
            }
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenDatePicker)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = colors.accentStart,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = DateGroupingUtils.formatFullDateTime(timestampMillis),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 120) onNoteChange(it) },
        placeholder = {
            Text(
                text = stringResource(R.string.hint_note),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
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
            .testTag("input_note")
    )
}

@Composable
private fun ExpenseKeypadPanel(
    editingMode: Boolean,
    isSavedCheckmark: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    Column(
        modifier = modifier
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(".", "0", "DEL")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { key ->
                    KeypadButton(
                        token = key,
                        onClick = { if (key == "DEL") onBackspace() else onDigit(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        AnimatedContent(
            targetState = isSavedCheckmark,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith fadeOut()
            },
            label = "save_checkmark_anim"
        ) { saved ->
            if (saved) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.success),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.saved_confirmation),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            } else {
                GradientPrimaryButton(
                    text = if (editingMode) {
                        stringResource(R.string.btn_update_expense)
                    } else {
                        stringResource(R.string.btn_save_expense)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_save_expense"),
                    onClick = onSaveClick
                )
            }
        }
    }
}

@Composable
private fun DateQuickChip(
    label: String,
    onClick: () -> Unit
) {
    val colors = MeraTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun KeypadButton(
    token: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.KEYPAD_PRESS_SCALE else 1f,
        animationSpec = MotionTokens.SnappySpring,
        label = "keypad_scale"
    )

    Box(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) colors.surfaceElevated else colors.background.copy(alpha = 0.65f))
            .border(1.dp, colors.borderSubtle.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("keypad_$token"),
        contentAlignment = Alignment.Center
    ) {
        if (token == "DEL") {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.cd_backspace),
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = token,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
        }
    }
}

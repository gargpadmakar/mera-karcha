package com.padmakar.merakarcha.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.ThemeMode
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.ui.components.CategoryAvatar
import com.padmakar.merakarcha.ui.components.GradientPrimaryButton
import com.padmakar.merakarcha.ui.components.PremiumCard
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.viewmodel.MainUiState
import java.time.LocalDate

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSetBudgetPaise: (Long) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onEnableAppLock: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onAddCustomCategory: (String, String, Long, Long) -> Unit,
    onDeleteCustomCategory: (Long) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onImportCsv: (Uri) -> Unit,
    onSeedSampleData: () -> Unit,
    onClearAllExpenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportJson) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportJson) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExportCsv) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportCsv) }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val hasNavRail = maxWidth >= 600.dp
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = if (hasNavRail) 32.dp else 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
            }

            // Budget & Categories
            item(key = "section_budget") {
                SectionLabel(stringResource(R.string.section_budget))
                Spacer(modifier = Modifier.height(8.dp))
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = stringResource(R.string.setting_monthly_budget),
                            subtitle = if (uiState.settings.monthlyBudgetPaise > 0L) {
                                "${IndianCurrencyFormatter.formatPaise(uiState.settings.monthlyBudgetPaise)} • Soft alert at 80%"
                            } else {
                                stringResource(R.string.budget_not_set)
                            },
                            onClick = { showBudgetDialog = true },
                            testTag = "setting_budget"
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Category,
                            title = stringResource(R.string.setting_manage_categories),
                            subtitle = stringResource(
                                R.string.setting_categories_subtitle,
                                uiState.categories.size
                            ),
                            onClick = { showCategoriesDialog = true },
                            testTag = "setting_categories"
                        )
                    }
                }
            }

            // Appearance & App Lock
            item(key = "section_appearance") {
                SectionLabel(stringResource(R.string.section_appearance))
                Spacer(modifier = Modifier.height(8.dp))
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.accentEnd,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.setting_theme),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ThemeMode.DARK to stringResource(R.string.theme_dark),
                                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                                ThemeMode.SYSTEM to stringResource(R.string.theme_system)
                            ).forEach { (mode, label) ->
                                val selected = uiState.settings.themeMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) colors.accentGradient else Brush.linearGradient(
                                                listOf(colors.surfaceElevated, colors.surfaceElevated)
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) Color.Transparent else colors.borderSubtle,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSetThemeMode(mode) }
                                        .testTag("theme_${mode.name.lowercase()}"),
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

                        Spacer(modifier = Modifier.height(16.dp))
                        HairlineDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.setting_app_lock),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (uiState.settings.appLockEnabled) {
                                            stringResource(R.string.setting_app_lock_on)
                                        } else {
                                            stringResource(R.string.setting_app_lock_off)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Switch(
                                checked = uiState.settings.appLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) showPinSetupDialog = true else onDisableAppLock()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentStart
                                ),
                                modifier = Modifier.testTag("switch_app_lock")
                            )
                        }
                    }
                }
            }

            // Backup & Restore (SAF Offline)
            item(key = "section_backup") {
                SectionLabel(stringResource(R.string.section_backup))
                Spacer(modifier = Modifier.height(8.dp))
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        val dateTag = LocalDate.now().toString()
                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.setting_export_json),
                            subtitle = stringResource(R.string.setting_export_json_sub),
                            onClick = { exportJsonLauncher.launch("mera_karcha_backup_$dateTag.json") }
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = stringResource(R.string.setting_import_json),
                            subtitle = stringResource(R.string.setting_import_json_sub),
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.TableChart,
                            title = stringResource(R.string.setting_export_csv),
                            subtitle = stringResource(R.string.setting_export_csv_sub),
                            onClick = { exportCsvLauncher.launch("mera_karcha_expenses_$dateTag.csv") }
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = stringResource(R.string.setting_import_csv),
                            subtitle = stringResource(R.string.setting_import_csv_sub),
                            onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) }
                        )
                    }
                }
            }

            // Ledger Data
            item(key = "section_data") {
                SectionLabel(stringResource(R.string.section_data))
                Spacer(modifier = Modifier.height(8.dp))
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            title = stringResource(R.string.setting_load_sample),
                            subtitle = stringResource(R.string.setting_load_sample_sub),
                            onClick = onSeedSampleData
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = stringResource(R.string.setting_clear_all),
                            subtitle = stringResource(R.string.setting_clear_all_sub),
                            tint = colors.danger,
                            onClick = { showClearConfirmDialog = true }
                        )
                    }
                }
            }

            item(key = "offline_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.offline_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                }
            }
        }
    }

    if (showBudgetDialog) {
        BudgetEditDialog(
            currentPaise = uiState.settings.monthlyBudgetPaise,
            onDismiss = { showBudgetDialog = false },
            onSave = { newPaise ->
                showBudgetDialog = false
                onSetBudgetPaise(newPaise)
            }
        )
    }

    if (showCategoriesDialog) {
        ManageCategoriesDialog(
            categories = uiState.categories,
            onDismiss = { showCategoriesDialog = false },
            onAddClick = { showAddCategoryDialog = true },
            onDeleteCategory = onDeleteCustomCategory
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onCreate = { name, iconKey, startHex, endHex ->
                showAddCategoryDialog = false
                onAddCustomCategory(name, iconKey, startHex, endHex)
            }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = { showPinSetupDialog = false },
            onConfirmPin = { pin ->
                showPinSetupDialog = false
                onEnableAppLock(pin)
            }
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text(stringResource(R.string.dialog_clear_title), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.dialog_clear_body), color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAllExpenses()
                    }
                ) {
                    Text(stringResource(R.string.action_clear_everything), color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MeraTheme.colors.textMuted,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun HairlineDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(MeraTheme.colors.borderSubtle.copy(alpha = 0.6f))
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color? = null,
    testTag: String? = null
) {
    val colors = MeraTheme.colors
    val iconColor = tint ?: colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tint ?: colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}

@Composable
private fun BudgetEditDialog(
    currentPaise: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = MeraTheme.colors
    var text by remember {
        mutableStateOf(
            if (currentPaise > 0L) (currentPaise / 100L).toString() else ""
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.dialog_budget_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    text = input.filter { it.isDigit() }.take(8)
                },
                placeholder = {
                    Text(stringResource(R.string.dialog_budget_hint), color = colors.textMuted)
                },
                prefix = { Text("₹ ", color = colors.accentEnd) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15_000L, 25_000L, 40_000L, 60_000L).forEach { preset ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                            .clickable { text = preset.toString() }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "₹${preset / 1000}K",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        val rupees = text.toLongOrNull() ?: 0L
                        onSave(rupees * 100L)
                    }
                )
            }
        }
    }
}

@Composable
private fun ManageCategoriesDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onDeleteCategory: (Long) -> Unit
) {
    val colors = MeraTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.setting_manage_categories),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                IconButton(onClick = onAddClick) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.dialog_new_category),
                        tint = colors.accentEnd
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories.size, key = { categories[it].id }) { idx ->
                    val cat = categories[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryAvatar(category = cat, size = 34.dp, iconSize = 16.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (cat.isDefault) "Default" else "Custom",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        if (!cat.isDefault) {
                            IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.btn_delete),
                                    tint = colors.danger
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cd_close_sheet), color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    val colors = MeraTheme.colors
    var pin by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Text(
                text = stringResource(R.string.lock_setup_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lock_setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { input -> pin = input.filter { it.isDigit() }.take(4) },
                placeholder = { Text("4 digits", color = colors.textMuted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = pin.length == 4,
                    onClick = { onConfirmPin(pin) }
                )
            }
        }
    }
}

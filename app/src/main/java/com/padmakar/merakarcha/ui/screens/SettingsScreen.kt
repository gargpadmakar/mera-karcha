package com.padmakar.merakarcha.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.padmakar.merakarcha.R
import com.padmakar.merakarcha.domain.model.Category
import com.padmakar.merakarcha.domain.model.ReminderFrequency
import com.padmakar.merakarcha.domain.model.ThemeMode
import com.padmakar.merakarcha.domain.util.IndianCurrencyFormatter
import com.padmakar.merakarcha.notifications.NotificationHelper
import com.padmakar.merakarcha.ui.components.CategoryAvatar
import com.padmakar.merakarcha.ui.components.GradientPrimaryButton
import com.padmakar.merakarcha.ui.components.PremiumCard
import com.padmakar.merakarcha.ui.theme.MeraTheme
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.ui.text.style.TextOverflow
import com.padmakar.merakarcha.data.backup.LocalBackupFile
import com.padmakar.merakarcha.domain.util.DateGroupingUtils
import com.padmakar.merakarcha.ui.viewmodel.MainUiState
import java.time.LocalDate

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onSetBudgetPaise: (Long) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onEnableAppLock: (pin: String, recoveryQuestion: String?, recoveryAnswer: String?) -> Unit,
    onDisableAppLock: () -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetReminderFrequency: (ReminderFrequency) -> Unit,
    onSetBudgetAlertsEnabled: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddCustomCategory: (String, String, Long, Long) -> Unit,
    onDeleteCustomCategory: (Long) -> Unit,
    onExportJson: (Uri) -> Unit,
    onExportJsonToDevice: () -> Unit,
    onImportJson: (Uri) -> Unit,
    onImportJsonFile: (String) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportCsvToDevice: () -> Unit,
    onImportCsv: (Uri) -> Unit,
    onImportCsvFile: (String) -> Unit,
    onDeleteLocalBackup: (String) -> Unit,
    onGetBackupShareUri: (String) -> Uri?,
    onSeedSampleData: () -> Unit,
    onClearAllExpenses: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MeraTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showNotifSettingsDialog by remember { mutableStateOf(false) }
    var activeBackupExportMode by remember { mutableStateOf<String?>(null) } // "json" or "csv"
    var activeBackupRestoreMode by remember { mutableStateOf<String?>(null) } // "json" or "csv"

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var askedNotifPermissionOnce by rememberSaveable { mutableStateOf(false) }
    var pendingNotifAction by remember { mutableStateOf<String?>(null) } // "enable" or "test"

    val deniedNotificationMsg = stringResource(R.string.notif_permission_denied)
    val notifSettingsUnavailableMsg = stringResource(R.string.notif_permission_settings_unavailable)
    val pickerUnavailableMsg = stringResource(R.string.backup_picker_unavailable)

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = NotificationHelper.hasNotificationPermission(context)
                hasNotifPermission = grantedNow
                if (grantedNow && pendingNotifAction != null) {
                    val action = pendingNotifAction
                    pendingNotifAction = null
                    showNotifSettingsDialog = false
                    when (action) {
                        "enable" -> onSetNotificationsEnabled(true)
                        "test" -> {
                            onSetNotificationsEnabled(true)
                            onSendTestNotification()
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotifAction
        pendingNotifAction = null
        val fullyGranted = granted && NotificationHelper.hasNotificationPermission(context)
        hasNotifPermission = fullyGranted
        if (fullyGranted) {
            when (action) {
                "test" -> {
                    onSetNotificationsEnabled(true)
                    onSendTestNotification()
                }
                else -> onSetNotificationsEnabled(true)
            }
        } else if (granted) {
            // Runtime granted on Android 13+, but master notifications toggle is off in OS settings
            pendingNotifAction = action ?: "enable"
            onSetNotificationsEnabled(false)
            showNotifSettingsDialog = true
        } else {
            onSetNotificationsEnabled(false)
            val canAskAgain = activity != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (!canAskAgain) {
                pendingNotifAction = action ?: "enable"
                showNotifSettingsDialog = true
            } else {
                onShowNotice(deniedNotificationMsg)
            }
        }
    }

    fun requestOrRunNotificationAction(action: String) {
        val currentlyGranted = NotificationHelper.hasNotificationPermission(context)
        hasNotifPermission = currentlyGranted
        if (currentlyGranted) {
            when (action) {
                "enable" -> onSetNotificationsEnabled(true)
                "test" -> onSendTestNotification()
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasRuntimeNotificationPermission(context)
        ) {
            val shouldShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (askedNotifPermissionOnce && !shouldShowRationale) {
                pendingNotifAction = action
                showNotifSettingsDialog = true
            } else {
                askedNotifPermissionOnce = true
                pendingNotifAction = action
                val launched = runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.isSuccess
                if (!launched) {
                    showNotifSettingsDialog = true
                }
            }
        } else {
            pendingNotifAction = action
            showNotifSettingsDialog = true
        }
    }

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

    fun launchCreateDocumentSafely(mimeType: String, block: () -> Unit) {
        val probe = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
        }
        val canResolve = runCatching {
            probe.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
        if (!canResolve) {
            onShowNotice(pickerUnavailableMsg)
            return
        }
        runCatching(block).onFailure {
            onShowNotice(pickerUnavailableMsg)
        }
    }

    fun launchOpenDocumentSafely(block: () -> Unit) {
        val probe = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        val canResolve = runCatching {
            probe.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
        if (!canResolve) {
            onShowNotice(pickerUnavailableMsg)
            return
        }
        runCatching(block).onFailure {
            onShowNotice(pickerUnavailableMsg)
        }
    }

    fun shareBackupFile(path: String, isJson: Boolean) {
        val uri = onGetBackupShareUri(path)
        if (uri == null) {
            onShowNotice("Unable to prepare backup file for sharing.")
            return
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (isJson) "application/json" else "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share Mera Karcha Backup"))
        }.onFailure {
            onShowNotice("No share app available on this device.")
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val hasNavRail = maxWidth >= 600.dp
        val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listBottomPadding = if (hasNavRail) 32.dp else navBottomInset + 108.dp
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = listBottomPadding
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
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

                                Spacer(modifier = Modifier.width(8.dp))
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

                        if (uiState.settings.appLockEnabled) {
                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.LockReset,
                                title = stringResource(R.string.setting_change_pin),
                                subtitle = stringResource(R.string.setting_change_pin_sub),
                                onClick = { showPinSetupDialog = true },
                                testTag = "setting_change_pin"
                            )
                        }
                    }
                }
            }

            // Time-to-Time Notifications & Alerts
            item(key = "section_notifications") {
                SectionLabel(stringResource(R.string.section_notifications))
                Spacer(modifier = Modifier.height(8.dp))
                PremiumCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentEnd.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = colors.accentEnd,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.setting_notifications),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (uiState.settings.notificationsEnabled && hasNotifPermission) {
                                            stringResource(R.string.setting_notifications_on)
                                        } else {
                                            stringResource(R.string.setting_notifications_off)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = uiState.settings.notificationsEnabled && hasNotifPermission,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        requestOrRunNotificationAction("enable")
                                    } else {
                                        pendingNotifAction = null
                                        onSetNotificationsEnabled(false)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accentStart
                                ),
                                modifier = Modifier.testTag("switch_notifications")
                            )
                        }

                        if (!hasNotifPermission) {
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.warning.copy(alpha = 0.12f))
                                    .border(
                                        1.dp,
                                        colors.warning.copy(alpha = 0.35f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("notif_permission_banner"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.notif_permission_banner_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.notif_permission_banner_body),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentGradient)
                                        .clickable { requestOrRunNotificationAction("enable") }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("btn_allow_notification_permission"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.notif_permission_allow_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        if (uiState.settings.notificationsEnabled && hasNotifPermission) {
                            HairlineDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text(
                                    text = stringResource(R.string.setting_reminder_frequency),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReminderFrequency.entries.forEach { freq ->
                                        val selected = uiState.settings.reminderFrequency == freq
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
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
                                                .clickable { onSetReminderFrequency(freq) }
                                                .testTag("freq_${freq.storageKey.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = freq.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) Color.White else colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(colors.warning.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = colors.warning,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.setting_budget_alerts),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.setting_budget_alerts_sub),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Switch(
                                    checked = uiState.settings.budgetAlertsEnabled,
                                    onCheckedChange = onSetBudgetAlertsEnabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accentStart
                                    ),
                                    modifier = Modifier.testTag("switch_budget_alerts")
                                )
                            }

                            HairlineDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = stringResource(R.string.setting_test_notification),
                                subtitle = stringResource(R.string.setting_test_notification_sub),
                                onClick = { requestOrRunNotificationAction("test") },
                                testTag = "btn_test_notification"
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
                        if (uiState.isBackupBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accentEnd,
                                trackColor = colors.surfaceElevated
                            )
                        }
                        uiState.backupStatus?.let { status ->
                            val statusColor = if (status.isSuccess) colors.success else colors.danger
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(statusColor.copy(alpha = 0.12f))
                                    .border(
                                        1.dp,
                                        statusColor.copy(alpha = 0.35f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("backup_status_banner"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (status.isSuccess) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.ErrorOutline
                                    },
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                            HairlineDivider()
                        }

                        SettingsActionRow(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.setting_export_json),
                            subtitle = stringResource(R.string.setting_export_json_sub),
                            enabled = !uiState.isBackupBusy,
                            onClick = { activeBackupExportMode = "json" },
                            testTag = "setting_export_json"
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = stringResource(R.string.setting_import_json),
                            subtitle = stringResource(R.string.setting_import_json_sub),
                            enabled = !uiState.isBackupBusy,
                            onClick = { activeBackupRestoreMode = "json" },
                            testTag = "setting_import_json"
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.TableChart,
                            title = stringResource(R.string.setting_export_csv),
                            subtitle = stringResource(R.string.setting_export_csv_sub),
                            enabled = !uiState.isBackupBusy,
                            onClick = { activeBackupExportMode = "csv" },
                            testTag = "setting_export_csv"
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.Upload,
                            title = stringResource(R.string.setting_import_csv),
                            subtitle = stringResource(R.string.setting_import_csv_sub),
                            enabled = !uiState.isBackupBusy,
                            onClick = { activeBackupRestoreMode = "csv" },
                            testTag = "setting_import_csv"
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
                            onClick = onSeedSampleData,
                            testTag = "setting_load_sample"
                        )
                        HairlineDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = stringResource(R.string.setting_clear_all),
                            subtitle = stringResource(R.string.setting_clear_all_sub),
                            tint = colors.danger,
                            onClick = { showClearConfirmDialog = true },
                            testTag = "setting_clear_all"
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
            isUpdating = uiState.settings.appLockEnabled,
            onDismiss = { showPinSetupDialog = false },
            onConfirmPin = { pin, question, answer ->
                showPinSetupDialog = false
                onEnableAppLock(pin, question, answer)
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

    if (showNotifSettingsDialog) {
        NotificationPermissionSettingsDialog(
            onDismiss = {
                showNotifSettingsDialog = false
                pendingNotifAction = null
            },
            onOpenSettings = {
                showNotifSettingsDialog = false
                val opened = NotificationHelper.openAppNotificationSettings(context)
                if (!opened) {
                    pendingNotifAction = null
                    onShowNotice(notifSettingsUnavailableMsg)
                }
            }
        )
    }

    activeBackupExportMode?.let { mode ->
        val isJson = mode == "json"
        val dateTag = LocalDate.now().toString()
        BackupExportDialog(
            isJson = isJson,
            onDismiss = { activeBackupExportMode = null },
            onSaveOfflineNow = {
                activeBackupExportMode = null
                if (isJson) onExportJsonToDevice() else onExportCsvToDevice()
            },
            onChooseFolderSaf = {
                activeBackupExportMode = null
                if (isJson) {
                    launchCreateDocumentSafely("application/json") {
                        exportJsonLauncher.launch("mera_karcha_backup_$dateTag.json")
                    }
                } else {
                    launchCreateDocumentSafely("text/csv") {
                        exportCsvLauncher.launch("mera_karcha_expenses_$dateTag.csv")
                    }
                }
            }
        )
    }

    activeBackupRestoreMode?.let { mode ->
        val isJson = mode == "json"
        val matchingFiles = remember(uiState.localBackups, isJson) {
            uiState.localBackups.filter { it.isJson == isJson }
        }
        BackupRestoreDialog(
            isJson = isJson,
            savedFiles = matchingFiles,
            onDismiss = { activeBackupRestoreMode = null },
            onRestoreLocalFile = { file ->
                activeBackupRestoreMode = null
                if (isJson) onImportJsonFile(file.absolutePath) else onImportCsvFile(file.absolutePath)
            },
            onShareLocalFile = { file ->
                shareBackupFile(file.absolutePath, isJson)
            },
            onDeleteLocalFile = { file ->
                onDeleteLocalBackup(file.absolutePath)
            },
            onBrowseDeviceFiles = {
                activeBackupRestoreMode = null
                launchOpenDocumentSafely {
                    if (isJson) {
                        importJsonLauncher.launch(arrayOf("*/*"))
                    } else {
                        importCsvLauncher.launch(arrayOf("*/*"))
                    }
                }
            }
        )
    }
}

@Composable
private fun BackupExportDialog(
    isJson: Boolean,
    onDismiss: () -> Unit,
    onSaveOfflineNow: () -> Unit,
    onChooseFolderSaf: () -> Unit
) {
    val colors = MeraTheme.colors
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
                text = if (isJson) {
                    stringResource(R.string.backup_export_json_title)
                } else {
                    stringResource(R.string.backup_export_csv_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.backup_export_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))

            GradientPrimaryButton(
                text = stringResource(R.string.backup_save_device_now),
                onClick = onSaveOfflineNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_save_offline_backup_now"),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.backup_save_device_sub),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                    .clickable(onClick = onChooseFolderSaf)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("btn_choose_saf_folder")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = colors.accentEnd,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.backup_save_custom_folder),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.backup_save_custom_sub),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun BackupRestoreDialog(
    isJson: Boolean,
    savedFiles: List<LocalBackupFile>,
    onDismiss: () -> Unit,
    onRestoreLocalFile: (LocalBackupFile) -> Unit,
    onShareLocalFile: (LocalBackupFile) -> Unit,
    onDeleteLocalFile: (LocalBackupFile) -> Unit,
    onBrowseDeviceFiles: () -> Unit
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
            Text(
                text = if (isJson) {
                    stringResource(R.string.backup_restore_json_title)
                } else {
                    stringResource(R.string.backup_restore_csv_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.backup_saved_list_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (savedFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.backup_no_saved_files),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedFiles.size, key = { savedFiles[it].absolutePath }) { idx ->
                        val file = savedFiles[idx]
                        val kb = ((file.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .clickable { onRestoreLocalFile(file) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.fileName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DateGroupingUtils.formatFullDateTime(file.lastModifiedMillis)} • ${kb} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onShareLocalFile(file) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.backup_share_file),
                                    tint = colors.accentEnd,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteLocalFile(file) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.btn_delete),
                                    tint = colors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                GradientPrimaryButton(
                    text = stringResource(R.string.backup_browse_files),
                    onClick = onBrowseDeviceFiles,
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }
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
    enabled: Boolean = true,
    testTag: String? = null
) {
    val colors = MeraTheme.colors
    val iconColor = tint ?: colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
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
    isUpdating: Boolean,
    onDismiss: () -> Unit,
    onConfirmPin: (pin: String, recoveryQuestion: String?, recoveryAnswer: String?) -> Unit
) {
    val colors = MeraTheme.colors
    val questions = remember {
        listOf(
            "What is your pet's name?",
            "In which city were you born?",
            "What is your favorite food?"
        )
    }
    var pin by remember { mutableStateOf("") }
    var selectedQuestionIdx by remember { mutableIntStateOf(0) }
    var recoveryAnswer by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .imePadding()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
        ) {
            Text(
                text = if (isUpdating) {
                    stringResource(R.string.lock_change_title)
                } else {
                    stringResource(R.string.lock_setup_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lock_setup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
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
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.lock_recovery_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Pet", "Birth city", "Food").forEachIndexed { idx, shortLabel ->
                    val selected = idx == selectedQuestionIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) colors.accentGradient else Brush.linearGradient(
                                    listOf(colors.surfaceElevated, colors.surfaceElevated)
                                )
                            )
                            .border(
                                1.dp,
                                if (selected) Color.Transparent else colors.borderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedQuestionIdx = idx }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) Color.White else colors.textSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = recoveryAnswer,
                onValueChange = { if (it.length <= 40) recoveryAnswer = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.lock_recovery_answer_hint),
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.action_save),
                    enabled = pin.length == 4,
                    onClick = {
                        val question = if (recoveryAnswer.isNotBlank()) questions[selectedQuestionIdx] else null
                        onConfirmPin(pin, question, recoveryAnswer.takeIf { it.isNotBlank() })
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionSettingsDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MeraTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceCard)
                .border(1.dp, colors.cardBorderBrush, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.accentEnd.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.notif_permission_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.notif_permission_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = stringResource(R.string.notif_permission_open_settings),
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("btn_open_notification_settings")
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

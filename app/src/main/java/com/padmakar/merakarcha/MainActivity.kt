@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.padmakar.merakarcha

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.padmakar.merakarcha.ui.components.AdaptiveSideNavRail
import com.padmakar.merakarcha.ui.components.FloatingPillNavBar
import com.padmakar.merakarcha.ui.screens.AddEditExpenseSheet
import com.padmakar.merakarcha.ui.screens.AppLockOverlay
import com.padmakar.merakarcha.ui.screens.ExpenseDetailScreen
import com.padmakar.merakarcha.ui.screens.HomeScreen
import com.padmakar.merakarcha.ui.screens.MeraKarchaSplashOverlay
import com.padmakar.merakarcha.ui.screens.SearchScreen
import com.padmakar.merakarcha.ui.screens.SettingsScreen
import com.padmakar.merakarcha.ui.screens.StatsScreen
import com.padmakar.merakarcha.ui.theme.MeraKarchaTheme
import com.padmakar.merakarcha.ui.theme.MeraTheme
import com.padmakar.merakarcha.ui.theme.MotionTokens
import com.padmakar.merakarcha.ui.viewmodel.AppTab
import com.padmakar.merakarcha.ui.viewmodel.ExpenseSheetState
import com.padmakar.merakarcha.ui.viewmodel.MainUiState
import com.padmakar.merakarcha.ui.viewmodel.MainViewModel
import com.padmakar.merakarcha.ui.viewmodel.UiNotice

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value.isLoading
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MeraKarchaTheme(themeMode = uiState.settings.themeMode) {
                MeraKarchaRoot(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

private sealed interface RootRoute {
    data class Tab(val tab: AppTab) : RootRoute
    data class Detail(val expenseId: Long, val keyPrefix: String) : RootRoute
}

@Composable
private fun MeraKarchaRoot(
    uiState: MainUiState,
    viewModel: MainViewModel
) {
    val colors = MeraTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var showBrandSplash by remember { mutableStateOf(true) }

    val deletedLabel = androidx.compose.ui.res.stringResource(R.string.expense_deleted)
    val undoLabel = androidx.compose.ui.res.stringResource(R.string.action_undo)

    LaunchedEffect(Unit) {
        viewModel.notices.collect { notice ->
            when (notice) {
                is UiNotice.Message -> {
                    snackbarHostState.showSnackbar(
                        message = notice.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiNotice.UndoDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = deletedLabel,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(notice.deletedExpense)
                    }
                }
            }
        }
    }

    val currentDetail = uiState.selectedDetailExpense
    val route: RootRoute = if (currentDetail != null) {
        val prefix = if (uiState.selectedTab == AppTab.SEARCH) "search" else "home"
        RootRoute.Detail(currentDetail.expense.id, prefix)
    } else {
        RootRoute.Tab(uiState.selectedTab)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 88.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(18.dp),
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        actionColor = colors.accentEnd
                    )
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val useSideRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useSideRail && route is RootRoute.Tab && uiState.sheetState is ExpenseSheetState.Hidden && !uiState.isLocked) {
                        AdaptiveSideNavRail(
                            selectedTab = uiState.selectedTab,
                            isAddSheetOpen = uiState.sheetState !is ExpenseSheetState.Hidden,
                            onSelectTab = viewModel::selectTab,
                            onAddClick = viewModel::openAddSheet,
                            modifier = Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .fillMaxHeight()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        SharedTransitionLayout {
                            AnimatedContent(
                                targetState = route,
                                transitionSpec = {
                                    (fadeIn(MotionTokens.PageFadeThroughSpec) + scaleIn(
                                        initialScale = 0.98f,
                                        animationSpec = MotionTokens.PageFadeThroughSpec
                                    )) togetherWith (fadeOut(MotionTokens.PageFadeThroughSpec) + scaleOut(
                                        targetScale = 0.98f,
                                        animationSpec = MotionTokens.PageFadeThroughSpec
                                    ))
                                },
                                label = "root_navigation"
                            ) { targetRoute ->
                                when (targetRoute) {
                                    is RootRoute.Detail -> {
                                        val item = uiState.allExpenses.firstOrNull {
                                            it.expense.id == targetRoute.expenseId
                                        }
                                        if (item != null) {
                                            ExpenseDetailScreen(
                                                item = item,
                                                sharedKeyPrefix = targetRoute.keyPrefix,
                                                sharedTransitionScope = this@SharedTransitionLayout,
                                                animatedVisibilityScope = this@AnimatedContent,
                                                onBack = viewModel::closeExpenseDetail,
                                                onEdit = { viewModel.openEditSheet(item) },
                                                onDelete = { viewModel.deleteExpenseWithUndo(item.expense) }
                                            )
                                        }
                                    }
                                    is RootRoute.Tab -> {
                                        when (targetRoute.tab) {
                                            AppTab.HOME -> HomeScreen(
                                                uiState = uiState,
                                                sharedTransitionScope = this@SharedTransitionLayout,
                                                animatedVisibilityScope = this@AnimatedContent,
                                                onPreviousMonth = viewModel::previousMonth,
                                                onNextMonth = viewModel::nextMonth,
                                                onExpenseClick = viewModel::openExpenseDetail,
                                                onDeleteExpense = viewModel::deleteExpenseWithUndo,
                                                onLoadMore = viewModel::loadMoreHomeExpenses
                                            )
                                            AppTab.STATS -> StatsScreen(
                                                uiState = uiState,
                                                onSelectPeriod = viewModel::setStatsPeriod
                                            )
                                            AppTab.SEARCH -> SearchScreen(
                                                uiState = uiState,
                                                sharedTransitionScope = this@SharedTransitionLayout,
                                                animatedVisibilityScope = this@AnimatedContent,
                                                onQueryChange = viewModel::updateSearchQuery,
                                                onToggleCategory = viewModel::toggleFilterCategory,
                                                onSelectPaymentMode = viewModel::setFilterPaymentMode,
                                                onSelectDatePreset = viewModel::setFilterDatePreset,
                                                onClearFilters = viewModel::clearFilters,
                                                onExpenseClick = viewModel::openExpenseDetail,
                                                onDeleteExpense = viewModel::deleteExpenseWithUndo,
                                                onLoadMore = viewModel::loadMoreSearchExpenses
                                            )
                                            AppTab.SETTINGS -> SettingsScreen(
                                                uiState = uiState,
                                                onSetBudgetPaise = viewModel::setMonthlyBudgetPaise,
                                                onSetThemeMode = viewModel::setThemeMode,
                                                onEnableAppLock = { pin, question, answer ->
                                                    viewModel.enableAppLockWithPin(pin, question, answer)
                                                },
                                                onDisableAppLock = viewModel::disableAppLock,
                                                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                                                onSetReminderFrequency = viewModel::setReminderFrequency,
                                                onSetBudgetAlertsEnabled = viewModel::setBudgetAlertsEnabled,
                                                onSendTestNotification = viewModel::sendTestNotification,
                                                onAddCustomCategory = { n, i, s, e ->
                                                    viewModel.addCustomCategory(n, i, s, e)
                                                },
                                                onDeleteCustomCategory = viewModel::deleteCustomCategory,
                                                onExportJson = viewModel::exportJson,
                                                onExportJsonToDevice = viewModel::exportJsonToDevice,
                                                onImportJson = viewModel::importJson,
                                                onImportJsonFile = viewModel::importJsonFile,
                                                onExportCsv = viewModel::exportCsv,
                                                onExportCsvToDevice = viewModel::exportCsvToDevice,
                                                onImportCsv = viewModel::importCsv,
                                                onImportCsvFile = viewModel::importCsvFile,
                                                onDeleteLocalBackup = viewModel::deleteLocalBackup,
                                                onGetBackupShareUri = viewModel::getBackupShareUri,
                                                onSeedSampleData = viewModel::seedSampleData,
                                                onClearAllExpenses = viewModel::clearAllExpenses,
                                                onShowNotice = viewModel::showNotice
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact bottom Floating Pill Navigation
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !useSideRail && route is RootRoute.Tab && uiState.sheetState is ExpenseSheetState.Hidden && !uiState.isLocked,
                            enter = fadeIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + slideOutVertically { it / 2 },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            FloatingPillNavBar(
                                selectedTab = uiState.selectedTab,
                                isAddSheetOpen = uiState.sheetState !is ExpenseSheetState.Hidden,
                                onSelectTab = viewModel::selectTab,
                                onAddClick = viewModel::openAddSheet
                            )
                        }
                    }
                }
            }
        }

        // Spring-animated Add / Edit Expense Sheet
        AnimatedVisibility(
            visible = uiState.sheetState !is ExpenseSheetState.Hidden,
            enter = slideInVertically(animationSpec = MotionTokens.SheetSpring) { it } +
                scaleIn(initialScale = 0.92f) + fadeIn(),
            exit = slideOutVertically(animationSpec = MotionTokens.SheetSpring) { it } +
                fadeOut()
        ) {
            AddEditExpenseSheet(
                sheetState = uiState.sheetState,
                categories = uiState.categories,
                onClose = viewModel::closeSheet,
                onSave = viewModel::saveExpense,
                onCreateCategory = { name, iconKey, s, e, onCreated ->
                    viewModel.addCustomCategory(name, iconKey, s, e, onCreated)
                }
            )
        }

        // Optional App Lock Gate
        AnimatedVisibility(
            visible = uiState.isLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            AppLockOverlay(
                recoveryQuestion = uiState.settings.pinRecoveryQuestion,
                onVerifyPin = viewModel::verifyAndUnlockPin,
                onVerifyRecoveryAnswer = viewModel::verifyRecoveryAnswer,
                onBiometricSuccess = viewModel::unlockWithBiometric,
                onResetPinWithNewPin = { newPin ->
                    viewModel.resetPinAfterRecovery(
                        newPin = newPin,
                        recoveryQuestion = uiState.settings.pinRecoveryQuestion,
                        recoveryAnswer = null
                    )
                },
                onResetForgotPinAndUnlock = viewModel::resetForgotPinAndUnlock
            )
        }

        // Branded Splash Bloom Transition
        MeraKarchaSplashOverlay(
            visible = showBrandSplash,
            onFinished = { showBrandSplash = false }
        )
    }
}

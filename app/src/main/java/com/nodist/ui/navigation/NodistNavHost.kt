package com.nodist.ui.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nodist.di.AppContainer
import com.nodist.ui.apps.AppSelectionScreen
import com.nodist.ui.apps.AppSelectionViewModel
import com.nodist.ui.dashboard.DashboardScreen
import com.nodist.ui.dashboard.DashboardViewModel
import com.nodist.ui.onboarding.OnboardingScreen
import com.nodist.ui.onboarding.OnboardingViewModel
import com.nodist.ui.rules.AppRulesScreen
import com.nodist.ui.rules.AppRulesViewModel

@Composable
fun NodistNavHost(
    container: AppContainer
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val startDestination = remember {
        if (container.permissionChecker.getCurrentStatus().allGranted) {
            NodistRoutes.DASHBOARD
        } else {
            NodistRoutes.ONBOARDING
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NodistRoutes.ONBOARDING) {
            val viewModel: OnboardingViewModel = viewModel(
                factory = OnboardingViewModel.factory(container.permissionChecker)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            OnboardingScreen(
                uiState = uiState,
                onRefreshPermissions = viewModel::onRefreshPermissions,
                onRequestAccessibility = {
                    viewModel.onAccessibilitySettingsOpened()
                    context.launchSettingsSafely(
                        container.permissionChecker.createAccessibilitySettingsIntent()
                    )
                },
                onRequestUsageAccess = {
                    context.launchSettingsSafely(
                        container.permissionChecker.createUsageAccessSettingsIntent()
                    )
                },
                onRequestOverlay = {
                    context.launchSettingsSafely(
                        container.permissionChecker.createOverlaySettingsIntent()
                    )
                },
                onContinueToDashboard = {
                    navController.navigate(NodistRoutes.DASHBOARD) {
                        popUpTo(NodistRoutes.ONBOARDING) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(NodistRoutes.DASHBOARD) {
            val viewModel: DashboardViewModel = viewModel(
                factory = DashboardViewModel.factory(
                    permissionChecker = container.permissionChecker,
                    monitoredAppRepository = container.monitoredAppRepository,
                    usageHistoryRepository = container.usageHistoryRepository,
                    usageStatsProvider = container.usageStatsProvider,
                    installedAppsProvider = container.installedAppsProvider,
                    ruleEvaluator = container.ruleEvaluator
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DashboardScreen(
                uiState = uiState,
                onResumeRefresh = viewModel::onResumeRefresh,
                onOpenPermissionFix = {
                    navController.navigate(NodistRoutes.ONBOARDING) {
                        launchSingleTop = true
                    }
                },
                onOpenAppSelection = {
                    navController.navigate(NodistRoutes.APPS)
                },
                onAppClick = { packageName ->
                    navController.navigate(NodistRoutes.rules(packageName))
                },
                onDeactivateApp = viewModel::onDeactivateApp,
                onRemoveApp = viewModel::onRemoveApp
            )
        }

        composable(NodistRoutes.APPS) {
            val viewModel: AppSelectionViewModel = viewModel(
                factory = AppSelectionViewModel.factory(
                    installedAppsProvider = container.installedAppsProvider,
                    monitoredAppRepository = container.monitoredAppRepository
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AppSelectionScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onToggleAppMonitoring = viewModel::onToggleAppMonitoring,
                onMonitoredAppClick = { packageName ->
                    navController.navigate(NodistRoutes.rules(packageName))
                }
            )
        }

        composable(
            route = NodistRoutes.RULES_PATTERN,
            arguments = listOf(
                navArgument(NodistRoutes.ARG_PACKAGE_NAME) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val encodedPkg = backStackEntry.arguments
                ?.getString(NodistRoutes.ARG_PACKAGE_NAME)
                .orEmpty()
            val packageName = Uri.decode(encodedPkg)
            val viewModel: AppRulesViewModel = viewModel(
                factory = AppRulesViewModel.factory(
                    packageName = packageName,
                    monitoredAppRepository = container.monitoredAppRepository,
                    usageStatsProvider = container.usageStatsProvider,
                    installedAppsProvider = container.installedAppsProvider
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AppRulesScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onLimitToggleChanged = viewModel::onLimitToggleChanged,
                onDraftDailyLimitChanged = viewModel::onDraftDailyLimitChanged,
                onSaveDailyLimit = viewModel::onSaveDailyLimit,
                onDiscardLimitChanges = viewModel::onDiscardLimitChanges,
                onOpenNewSchedule = viewModel::onOpenNewSchedule,
                onOpenEditSchedule = viewModel::onOpenEditSchedule,
                onDismissScheduleEditor = viewModel::onDismissScheduleEditor,
                onEditorStartMinuteChanged = viewModel::onEditorStartMinuteChanged,
                onEditorEndMinuteChanged = viewModel::onEditorEndMinuteChanged,
                onEditorToggleDayBit = viewModel::onEditorToggleDayBit,
                onEditorSelectDaysPreset = viewModel::onEditorSetDaysMask,
                onSaveSchedule = viewModel::onSaveSchedule,
                onToggleSchedule = viewModel::onToggleSchedule,
                onDeleteSchedule = viewModel::onDeleteSchedule,
                onDeactivateMonitoring = {
                    viewModel.onDeactivateMonitoring {
                        navController.popBackStack(NodistRoutes.DASHBOARD, inclusive = false)
                    }
                },
                onDeleteAppAndHistory = {
                    viewModel.onDeleteAppAndHistory {
                        navController.popBackStack(NodistRoutes.DASHBOARD, inclusive = false)
                    }
                },
                onConsumeUserMessage = viewModel::onConsumeUserMessage
            )
        }
    }
}

private fun Context.launchSettingsSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

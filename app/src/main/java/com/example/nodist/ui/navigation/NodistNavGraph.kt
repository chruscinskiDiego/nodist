package com.example.nodist.ui.navigation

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
import com.example.nodist.AppContainer
import com.example.nodist.ui.appselection.AppSelectionScreen
import com.example.nodist.ui.appselection.AppSelectionViewModel
import com.example.nodist.ui.dashboard.DashboardScreen
import com.example.nodist.ui.dashboard.DashboardViewModel
import com.example.nodist.ui.onboarding.OnboardingScreen
import com.example.nodist.ui.onboarding.OnboardingViewModel
import com.example.nodist.ui.rules.AppRuleConfigScreen
import com.example.nodist.ui.rules.AppRuleConfigViewModel

object NodistRoutes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val APP_SELECTION = "app_selection"
    const val APP_RULES_PATTERN = "app_rules/{packageName}"

    fun appRules(packageName: String): String = "app_rules/${Uri.encode(packageName)}"
}

@Composable
fun NodistNavGraph(
    container: AppContainer
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val startDestination = remember {
        if (container.permissionMonitor.getCurrentStatus().allGranted) {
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
                factory = OnboardingViewModel.factory(container.permissionMonitor)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            OnboardingScreen(
                uiState = uiState,
                onRefreshPermissions = viewModel::onRefreshPermissions,
                onRequestAccessibility = {
                    context.launchSettingsSafely(container.permissionMonitor.createAccessibilitySettingsIntent())
                },
                onRequestUsageAccess = {
                    context.launchSettingsSafely(container.permissionMonitor.createUsageAccessSettingsIntent())
                },
                onRequestOverlay = {
                    context.launchSettingsSafely(container.permissionMonitor.createOverlaySettingsIntent())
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
                    permissionMonitor = container.permissionMonitor,
                    monitoredAppRepository = container.monitoredAppRepository,
                    usageHistoryRepository = container.usageHistoryRepository,
                    usageStatsReader = container.usageStatsReader,
                    installedAppsProvider = container.installedAppsProvider,
                    ruleEvaluator = container.ruleEvaluator
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DashboardScreen(
                uiState = uiState,
                onResumeRefresh = viewModel::onResumeRefresh,
                onOpenPermissionFix = {
                    navController.navigate(NodistRoutes.ONBOARDING)
                },
                onOpenAppSelection = {
                    navController.navigate(NodistRoutes.APP_SELECTION)
                },
                onAppClick = { pkg ->
                    navController.navigate(NodistRoutes.appRules(pkg))
                }
            )
        }

        composable(NodistRoutes.APP_SELECTION) {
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
                onToggleAppMonitoring = viewModel::onToggleAppMonitoring
            )
        }

        composable(
            route = NodistRoutes.APP_RULES_PATTERN,
            arguments = listOf(navArgument("packageName") { type = NavType.StringType })
        ) { backStackEntry ->
            val encodedPkg = backStackEntry.arguments?.getString("packageName").orEmpty()
            val packageName = Uri.decode(encodedPkg)
            val viewModel: AppRuleConfigViewModel = viewModel(
                factory = AppRuleConfigViewModel.factory(
                    packageName = packageName,
                    monitoredAppRepository = container.monitoredAppRepository
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AppRuleConfigScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onSetDailyLimit = viewModel::onSetDailyLimit,
                onAddSchedule = viewModel::onAddSchedule,
                onUpdateSchedule = viewModel::onUpdateSchedule,
                onToggleSchedule = viewModel::onToggleSchedule,
                onDeleteSchedule = viewModel::onDeleteSchedule,
                onClearValidationError = viewModel::clearValidationError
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

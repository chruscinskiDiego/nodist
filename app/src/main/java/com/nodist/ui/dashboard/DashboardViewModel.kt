package com.nodist.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.repository.UsageHistoryRepository
import com.nodist.data.system.InstalledAppsProvider
import com.nodist.data.system.PermissionChecker
import com.nodist.data.system.UsageStatsProvider
import com.nodist.domain.evaluator.RuleEvaluator
import com.nodist.domain.model.BlockDecision
import com.nodist.domain.model.BlockReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val permissionChecker: PermissionChecker,
    private val monitoredAppRepository: MonitoredAppRepository,
    private val usageHistoryRepository: UsageHistoryRepository,
    private val usageStatsProvider: UsageStatsProvider,
    private val installedAppsProvider: InstalledAppsProvider,
    private val ruleEvaluator: RuleEvaluator
) : ViewModel() {

    private val currentDate = MutableStateFlow(LocalDate.now())
    private val allPermissionsGranted = MutableStateFlow(
        permissionChecker.getCurrentStatus().allGranted
    )
    private val usageMinutesByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val totalBlockedAttemptsFlow = currentDate.flatMapLatest { date ->
        usageHistoryRepository.observeAvoidedAttemptsForDate(date)
    }

    private val groupedBlockedAttemptsFlow = currentDate.flatMapLatest { date ->
        usageHistoryRepository.observeAvoidedAttemptsGroupedForDate(date)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        allPermissionsGranted,
        totalBlockedAttemptsFlow,
        groupedBlockedAttemptsFlow,
        monitoredAppRepository.observeEnabledApps(),
        usageMinutesByPackage
    ) { permissionsGranted, totalBlocked, blockedByPackage, enabledApps, usageMap ->
        val now = ZonedDateTime.now()
        val currentMinuteOfDay = now.hour * 60 + now.minute

        val items = enabledApps.map { app ->
            val isInstalled = installedAppsProvider.isAppInstalled(app.packageName)
            val blockedToday = blockedByPackage[app.packageName] ?: 0
            if (!isInstalled) {
                DashboardAppItem(
                    packageName = app.packageName,
                    appName = app.appName,
                    usedMinutesToday = 0,
                    dailyLimitMinutes = app.dailyLimitMinutes,
                    blockedAttemptsToday = blockedToday,
                    status = DashboardAppStatus.UNINSTALLED
                )
            } else {
                val usedToday = usageMap[app.packageName] ?: 0
                val decision = ruleEvaluator.evaluate(
                    app = app,
                    usedMinutesToday = usedToday,
                    dayOfWeek = now.dayOfWeek,
                    currentMinuteOfDay = currentMinuteOfDay
                )
                val (status, unblockMinute) = when (decision) {
                    is BlockDecision.Allowed -> DashboardAppStatus.ALLOWED to null
                    is BlockDecision.Blocked -> when (decision.reason) {
                        BlockReason.DAILY_LIMIT -> DashboardAppStatus.BLOCKED_DAILY_LIMIT to null
                        BlockReason.SCHEDULE -> {
                            DashboardAppStatus.BLOCKED_SCHEDULE to decision.unblockMinuteOfDay
                        }
                    }
                }
                DashboardAppItem(
                    packageName = app.packageName,
                    appName = app.appName,
                    usedMinutesToday = usedToday,
                    dailyLimitMinutes = app.dailyLimitMinutes,
                    blockedAttemptsToday = blockedToday,
                    status = status,
                    unblockMinuteOfDay = unblockMinute
                )
            }
        }

        val totalUsage = items
            .filter { it.status != DashboardAppStatus.UNINSTALLED }
            .sumOf { it.usedMinutesToday }

        DashboardUiState(
            isLoading = false,
            allPermissionsGranted = permissionsGranted,
            totalBlockedAttemptsToday = totalBlocked,
            totalUsageMinutesToday = totalUsage,
            monitoredApps = items
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            isLoading = true,
            allPermissionsGranted = permissionChecker.getCurrentStatus().allGranted
        )
    )

    init {
        onResumeRefresh()
    }

    fun onResumeRefresh() {
        currentDate.value = LocalDate.now()
        allPermissionsGranted.value = permissionChecker.getCurrentStatus().allGranted
        viewModelScope.launch {
            val packages = monitoredAppRepository.getEnabledPackageNames().toSet()
            usageMinutesByPackage.value = usageStatsProvider.getTodayUsageMinutesBatch(packages)
        }
    }

    fun onDeactivateApp(packageName: String) {
        viewModelScope.launch {
            monitoredAppRepository.setMonitoringEnabled(
                packageName = packageName,
                appName = "",
                enabled = false
            )
        }
    }

    fun onRemoveApp(packageName: String) {
        viewModelScope.launch {
            monitoredAppRepository.deleteManagedApp(packageName)
        }
    }

    companion object {
        fun factory(
            permissionChecker: PermissionChecker,
            monitoredAppRepository: MonitoredAppRepository,
            usageHistoryRepository: UsageHistoryRepository,
            usageStatsProvider: UsageStatsProvider,
            installedAppsProvider: InstalledAppsProvider,
            ruleEvaluator: RuleEvaluator
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    permissionChecker = permissionChecker,
                    monitoredAppRepository = monitoredAppRepository,
                    usageHistoryRepository = usageHistoryRepository,
                    usageStatsProvider = usageStatsProvider,
                    installedAppsProvider = installedAppsProvider,
                    ruleEvaluator = ruleEvaluator
                )
            }
        }
    }
}

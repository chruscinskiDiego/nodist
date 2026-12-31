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
import com.nodist.domain.model.PermissionStatus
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

data class DashboardAppItem(
    val packageName: String,
    val appName: String,
    val usageMinutesToday: Int,
    val dailyLimitMinutes: Int?,
    val activeBlockReason: BlockReason?,
    val blockedUntilMinuteOfDay: Int?
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val avoidedAttemptsToday: Int = 0,
    val totalUsageMinutesToday: Int = 0,
    val monitoredApps: List<DashboardAppItem> = emptyList()
) {
    val isProtectionFullyActive: Boolean
        get() = permissionStatus.allGranted

    val isEmpty: Boolean
        get() = !isLoading && monitoredApps.isEmpty()
}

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
    private val permissionStatus = MutableStateFlow(permissionChecker.getCurrentStatus())
    private val usageMinutesByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val avoidedAttemptsTodayFlow = currentDate.flatMapLatest { date ->
        usageHistoryRepository.observeAvoidedAttemptsForDate(date)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        permissionStatus,
        avoidedAttemptsTodayFlow,
        monitoredAppRepository.observeEnabledApps(),
        usageMinutesByPackage
    ) { permissions, avoidedAttempts, enabledApps, usageMap ->
        val now = ZonedDateTime.now()
        val currentMinuteOfDay = now.hour * 60 + now.minute

        val items = enabledApps
            .filter { app -> installedAppsProvider.isAppInstalled(app.packageName) }
            .map { app ->
                val usedToday = usageMap[app.packageName] ?: 0
                val decision = ruleEvaluator.evaluate(
                    app = app,
                    usedMinutesToday = usedToday,
                    dayOfWeek = now.dayOfWeek,
                    currentMinuteOfDay = currentMinuteOfDay
                )
                val blocked = decision as? BlockDecision.Blocked
                DashboardAppItem(
                    packageName = app.packageName,
                    appName = app.appName,
                    usageMinutesToday = usedToday,
                    dailyLimitMinutes = app.dailyLimitMinutes,
                    activeBlockReason = blocked?.reason,
                    blockedUntilMinuteOfDay = blocked?.unblockMinuteOfDay
                )
            }

        DashboardUiState(
            isLoading = false,
            permissionStatus = permissions,
            avoidedAttemptsToday = avoidedAttempts,
            totalUsageMinutesToday = items.sumOf { it.usageMinutesToday },
            monitoredApps = items
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            isLoading = true,
            permissionStatus = permissionChecker.getCurrentStatus()
        )
    )

    init {
        onResumeRefresh()
    }

    fun onResumeRefresh() {
        currentDate.value = LocalDate.now()
        permissionStatus.value = permissionChecker.getCurrentStatus()
        viewModelScope.launch {
            val packages = monitoredAppRepository.getEnabledPackageNames().toSet()
            usageMinutesByPackage.value = usageStatsProvider.getTodayUsageMinutesBatch(packages)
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

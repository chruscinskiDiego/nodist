package com.example.nodist.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.nodist.data.repository.MonitoredAppRepository
import com.example.nodist.data.repository.UsageHistoryRepository
import com.example.nodist.data.system.InstalledAppsProvider
import com.example.nodist.data.system.PermissionMonitor
import com.example.nodist.data.system.UsageStatsReader
import com.example.nodist.domain.RuleEvaluator
import com.example.nodist.domain.model.BlockReason
import com.example.nodist.domain.model.EvaluationResult
import com.example.nodist.domain.model.PermissionStatus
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
    private val permissionMonitor: PermissionMonitor,
    private val monitoredAppRepository: MonitoredAppRepository,
    private val usageHistoryRepository: UsageHistoryRepository,
    private val usageStatsReader: UsageStatsReader,
    private val installedAppsProvider: InstalledAppsProvider,
    private val ruleEvaluator: RuleEvaluator
) : ViewModel() {

    private val currentDate = MutableStateFlow(LocalDate.now())
    private val permissionStatus = MutableStateFlow(permissionMonitor.getCurrentStatus())
    private val usageMinutesByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())

    private val avoidedAttemptsTodayFlow = currentDate.flatMapLatest { date ->
        usageHistoryRepository.observeAvoidedAttemptsForDate(date)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        permissionStatus,
        avoidedAttemptsTodayFlow,
        monitoredAppRepository.observeEnabledAppsWithRules(),
        usageMinutesByPackage
    ) { permissions, avoidedAttempts, enabledApps, usageMap ->
        val now = ZonedDateTime.now()
        val currentMinuteOfDay = now.hour * 60 + now.minute

        val items = enabledApps
            .filter { rules -> installedAppsProvider.isAppInstalled(rules.packageName) }
            .map { rules ->
                val usedToday = usageMap[rules.packageName] ?: 0
                val evaluation = ruleEvaluator.evaluate(
                    rules = rules,
                    usageMinutesToday = usedToday,
                    dayOfWeek = now.dayOfWeek,
                    currentMinuteOfDay = currentMinuteOfDay
                )
                val blocked = evaluation as? EvaluationResult.Blocked
                DashboardAppItem(
                    packageName = rules.packageName,
                    appName = rules.appName,
                    usageMinutesToday = usedToday,
                    dailyLimitMinutes = rules.dailyLimitMinutes,
                    activeBlockReason = blocked?.reason,
                    blockedUntilMinuteOfDay = blocked?.blockedUntilMinuteOfDay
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
            permissionStatus = permissionMonitor.getCurrentStatus()
        )
    )

    init {
        onResumeRefresh()
    }

    fun onResumeRefresh() {
        currentDate.value = LocalDate.now()
        permissionStatus.value = permissionMonitor.getCurrentStatus()
        viewModelScope.launch {
            val packages = monitoredAppRepository.getEnabledPackageNames().toSet()
            usageMinutesByPackage.value = usageStatsReader.getTodayUsageMinutesBatch(packages)
        }
    }

    companion object {
        fun factory(
            permissionMonitor: PermissionMonitor,
            monitoredAppRepository: MonitoredAppRepository,
            usageHistoryRepository: UsageHistoryRepository,
            usageStatsReader: UsageStatsReader,
            installedAppsProvider: InstalledAppsProvider,
            ruleEvaluator: RuleEvaluator
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    permissionMonitor = permissionMonitor,
                    monitoredAppRepository = monitoredAppRepository,
                    usageHistoryRepository = usageHistoryRepository,
                    usageStatsReader = usageStatsReader,
                    installedAppsProvider = installedAppsProvider,
                    ruleEvaluator = ruleEvaluator
                )
            }
        }
    }
}

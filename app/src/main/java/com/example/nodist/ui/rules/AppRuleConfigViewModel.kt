package com.example.nodist.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.nodist.data.repository.MonitoredAppRepository
import com.example.nodist.domain.ValidationResult
import com.example.nodist.domain.model.ScheduleRule
import com.example.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppRuleConfigUiState(
    val packageName: String = "",
    val appName: String = "",
    val isMonitoringEnabled: Boolean = true,
    val dailyLimitMinutes: Int? = null,
    val schedules: List<ScheduleRule> = emptyList(),
    val validationError: String? = null
)

class AppRuleConfigViewModel(
    private val packageName: String,
    private val monitoredAppRepository: MonitoredAppRepository
) : ViewModel() {

    private val validationError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AppRuleConfigUiState> = combine(
        monitoredAppRepository.observeAppRules(packageName),
        validationError
    ) { rules, error ->
        if (rules == null) {
            AppRuleConfigUiState(packageName = packageName, validationError = error)
        } else {
            AppRuleConfigUiState(
                packageName = rules.packageName,
                appName = rules.appName,
                isMonitoringEnabled = rules.isMonitoringEnabled,
                dailyLimitMinutes = rules.dailyLimitMinutes,
                schedules = rules.schedules,
                validationError = error
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppRuleConfigUiState(packageName = packageName)
    )

    fun onToggleMonitoring(enabled: Boolean) {
        viewModelScope.launch {
            monitoredAppRepository.setMonitoringEnabled(
                packageName = packageName,
                appName = uiState.value.appName,
                enabled = enabled
            )
        }
    }

    fun onSetDailyLimit(minutes: Int?) {
        viewModelScope.launch {
            val result = monitoredAppRepository.setDailyLimit(packageName, minutes)
            validationError.value = (result as? ValidationResult.Invalid)?.message
        }
    }

    fun onAddSchedule(
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        daysOfWeek: WeekdayMask
    ) {
        viewModelScope.launch {
            val result = monitoredAppRepository.addSchedule(
                packageName = packageName,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                daysOfWeek = daysOfWeek
            )
            validationError.value = (result as? ValidationResult.Invalid)?.message
        }
    }

    fun onUpdateSchedule(rule: ScheduleRule) {
        viewModelScope.launch {
            val result = monitoredAppRepository.updateSchedule(packageName, rule)
            validationError.value = (result as? ValidationResult.Invalid)?.message
        }
    }

    fun onToggleSchedule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            monitoredAppRepository.setScheduleEnabled(ruleId, enabled)
        }
    }

    fun onDeleteSchedule(ruleId: Long) {
        viewModelScope.launch {
            monitoredAppRepository.deleteSchedule(ruleId)
        }
    }

    fun clearValidationError() {
        validationError.value = null
    }

    companion object {
        val DAILY_LIMIT_PRESETS = listOf(15, 30, 45, 60)

        fun factory(
            packageName: String,
            monitoredAppRepository: MonitoredAppRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppRuleConfigViewModel(packageName, monitoredAppRepository)
            }
        }
    }
}

package com.nodist.ui.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.system.InstalledAppsProvider
import com.nodist.data.system.UsageStatsProvider
import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.evaluator.ValidationResult
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppRulesViewModel(
    private val packageName: String,
    private val monitoredAppRepository: MonitoredAppRepository,
    private val usageStatsProvider: UsageStatsProvider,
    private val installedAppsProvider: InstalledAppsProvider
) : ViewModel() {

    private var hasInitializedDraft = false

    private val _uiState = MutableStateFlow(
        AppRulesUiState(
            isLoading = true,
            packageName = packageName,
            isAppInstalled = installedAppsProvider.isAppInstalled(packageName)
        )
    )
    val uiState: StateFlow<AppRulesUiState> = _uiState.asStateFlow()

    init {
        refreshUsageToday()
        viewModelScope.launch {
            monitoredAppRepository.observeApp(packageName).collect { managedApp ->
                _uiState.update { current ->
                    if (managedApp == null) {
                        current.copy(isLoading = false)
                    } else if (!hasInitializedDraft) {
                        hasInitializedDraft = true
                        current.copy(
                            isLoading = false,
                            packageName = managedApp.packageName,
                            appName = managedApp.appName,
                            isLimitEnabled = managedApp.dailyLimitMinutes != null,
                            draftDailyLimitMinutes = managedApp.dailyLimitMinutes ?: DEFAULT_DRAFT_LIMIT_MINUTES,
                            persistedDailyLimitMinutes = managedApp.dailyLimitMinutes,
                            schedules = managedApp.schedules
                        )
                    } else {
                        current.copy(
                            isLoading = false,
                            appName = managedApp.appName,
                            persistedDailyLimitMinutes = managedApp.dailyLimitMinutes,
                            schedules = managedApp.schedules
                        )
                    }
                }
            }
        }
    }

    fun refreshUsageToday() {
        viewModelScope.launch {
            val installed = installedAppsProvider.isAppInstalled(packageName)
            val usedToday = if (installed) {
                usageStatsProvider.getTodayUsageMinutes(packageName)
            } else {
                0
            }
            _uiState.update { current ->
                current.copy(
                    isAppInstalled = installed,
                    usedMinutesToday = usedToday
                )
            }
        }
    }

    fun onLimitToggleChanged(enabled: Boolean) {
        _uiState.update { current ->
            current.copy(isLimitEnabled = enabled)
        }
    }

    fun onDraftDailyLimitChanged(minutes: Int) {
        if (minutes !in RuleValidator.MIN_DAILY_LIMIT_MINUTES..RuleValidator.MAX_DAILY_LIMIT_MINUTES) {
            return
        }
        _uiState.update { current ->
            current.copy(
                isLimitEnabled = true,
                draftDailyLimitMinutes = minutes
            )
        }
    }

    fun onSaveDailyLimit() {
        val targetLimit = _uiState.value.effectiveDraftLimit
        if (RuleValidator.validateDailyLimit(targetLimit) is ValidationResult.Invalid) {
            _uiState.update { it.copy(userMessage = AppRulesMessage.INVALID_DAILY_LIMIT) }
            return
        }
        viewModelScope.launch {
            val result = monitoredAppRepository.setDailyLimit(packageName, targetLimit)
            if (result is ValidationResult.Valid) {
                _uiState.update { current ->
                    current.copy(
                        persistedDailyLimitMinutes = targetLimit,
                        userMessage = AppRulesMessage.LIMIT_SAVED
                    )
                }
            } else {
                _uiState.update { it.copy(userMessage = AppRulesMessage.INVALID_DAILY_LIMIT) }
            }
        }
    }

    fun onDiscardLimitChanges() {
        _uiState.update { current ->
            current.copy(
                isLimitEnabled = current.persistedDailyLimitMinutes != null,
                draftDailyLimitMinutes = current.persistedDailyLimitMinutes ?: DEFAULT_DRAFT_LIMIT_MINUTES
            )
        }
    }

    fun onOpenNewSchedule() {
        _uiState.update { current ->
            current.copy(
                editorState = ScheduleEditorState(
                    isOpen = true,
                    editingScheduleId = null,
                    startMinuteOfDay = 480,
                    endMinuteOfDay = 1080,
                    daysOfWeekMask = WeekdayMask.WEEKDAYS,
                    validationError = null
                )
            )
        }
    }

    fun onOpenEditSchedule(schedule: BlockSchedule) {
        _uiState.update { current ->
            current.copy(
                editorState = ScheduleEditorState(
                    isOpen = true,
                    editingScheduleId = schedule.id,
                    startMinuteOfDay = schedule.startMinuteOfDay,
                    endMinuteOfDay = schedule.endMinuteOfDay,
                    daysOfWeekMask = schedule.daysOfWeek.bits,
                    validationError = null
                )
            )
        }
    }

    fun onDismissScheduleEditor() {
        _uiState.update { current ->
            current.copy(editorState = current.editorState.copy(isOpen = false))
        }
    }

    fun onEditorStartMinuteChanged(minuteOfDay: Int) {
        val safe = minuteOfDay.coerceIn(RuleValidator.MIN_MINUTE_OF_DAY, RuleValidator.MAX_MINUTE_OF_DAY)
        _uiState.update { current ->
            current.copy(
                editorState = current.editorState.copy(
                    startMinuteOfDay = safe,
                    validationError = null
                )
            )
        }
    }

    fun onEditorEndMinuteChanged(minuteOfDay: Int) {
        val safe = minuteOfDay.coerceIn(RuleValidator.MIN_MINUTE_OF_DAY, RuleValidator.MAX_MINUTE_OF_DAY)
        _uiState.update { current ->
            current.copy(
                editorState = current.editorState.copy(
                    endMinuteOfDay = safe,
                    validationError = null
                )
            )
        }
    }

    fun onEditorToggleDayBit(bit: Int) {
        _uiState.update { current ->
            val toggled = current.editorState.daysOfWeekMask xor bit
            current.copy(
                editorState = current.editorState.copy(
                    daysOfWeekMask = toggled,
                    validationError = null
                )
            )
        }
    }

    fun onEditorSetDaysMask(mask: Int) {
        _uiState.update { current ->
            current.copy(
                editorState = current.editorState.copy(
                    daysOfWeekMask = mask,
                    validationError = null
                )
            )
        }
    }

    fun onSaveSchedule() {
        val editor = _uiState.value.editorState
        val error = when {
            editor.startMinuteOfDay == editor.endMinuteOfDay -> {
                ScheduleValidationError.SAME_START_AND_END
            }

            editor.daysOfWeekMask !in WeekdayMask.MIN_VALID_MASK..WeekdayMask.MAX_VALID_MASK -> {
                ScheduleValidationError.NO_DAYS_SELECTED
            }

            else -> null
        }

        if (error != null) {
            _uiState.update { current ->
                current.copy(editorState = current.editorState.copy(validationError = error))
            }
            return
        }

        val mask = WeekdayMask(editor.daysOfWeekMask)
        val editingId = editor.editingScheduleId
        val existingSchedule = editingId?.let { id ->
            _uiState.value.schedules.firstOrNull { it.id == id }
        }

        viewModelScope.launch {
            val result = if (existingSchedule == null) {
                monitoredAppRepository.addSchedule(
                    packageName = packageName,
                    startMinuteOfDay = editor.startMinuteOfDay,
                    endMinuteOfDay = editor.endMinuteOfDay,
                    daysOfWeek = mask
                )
            } else {
                monitoredAppRepository.updateSchedule(
                    packageName = packageName,
                    schedule = existingSchedule.copy(
                        startMinuteOfDay = editor.startMinuteOfDay,
                        endMinuteOfDay = editor.endMinuteOfDay,
                        daysOfWeek = mask
                    )
                )
            }

            if (result is ValidationResult.Valid) {
                _uiState.update { current ->
                    current.copy(
                        editorState = current.editorState.copy(
                            isOpen = false,
                            validationError = null
                        ),
                        userMessage = AppRulesMessage.SCHEDULE_SAVED
                    )
                }
            }
        }
    }

    fun onToggleSchedule(scheduleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            monitoredAppRepository.setScheduleEnabled(scheduleId, enabled)
        }
    }

    fun onDeleteSchedule(scheduleId: Long) {
        viewModelScope.launch {
            monitoredAppRepository.deleteSchedule(scheduleId)
            _uiState.update { it.copy(userMessage = AppRulesMessage.SCHEDULE_DELETED) }
        }
    }

    fun onDeactivateMonitoring(onDone: () -> Unit) {
        viewModelScope.launch {
            monitoredAppRepository.setMonitoringEnabled(
                packageName = packageName,
                appName = _uiState.value.appName,
                enabled = false
            )
            onDone()
        }
    }

    fun onDeleteAppAndHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            monitoredAppRepository.deleteManagedApp(packageName)
            onDone()
        }
    }

    fun onConsumeUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    companion object {
        const val DEFAULT_DRAFT_LIMIT_MINUTES = 30
        val DAILY_LIMIT_PRESETS = listOf(15, 30, 45, 60)

        fun factory(
            packageName: String,
            monitoredAppRepository: MonitoredAppRepository,
            usageStatsProvider: UsageStatsProvider,
            installedAppsProvider: InstalledAppsProvider
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppRulesViewModel(
                    packageName = packageName,
                    monitoredAppRepository = monitoredAppRepository,
                    usageStatsProvider = usageStatsProvider,
                    installedAppsProvider = installedAppsProvider
                )
            }
        }
    }
}

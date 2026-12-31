package com.nodist.ui.rules

import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.WeekdayMask

enum class ScheduleValidationError {
    SAME_START_AND_END,
    NO_DAYS_SELECTED
}

enum class AppRulesMessage {
    LIMIT_SAVED,
    INVALID_DAILY_LIMIT,
    SCHEDULE_SAVED,
    SCHEDULE_DELETED
}

data class ScheduleEditorState(
    val isOpen: Boolean = false,
    val editingScheduleId: Long? = null,
    val startMinuteOfDay: Int = 480, // 08:00
    val endMinuteOfDay: Int = 1080, // 18:00
    val daysOfWeekMask: Int = WeekdayMask.WEEKDAYS, // 62 (Seg–Sex)
    val validationError: ScheduleValidationError? = null
) {
    val isEditing: Boolean
        get() = editingScheduleId != null

    val crossesMidnight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay

    val inlineError: ScheduleValidationError?
        get() = when {
            startMinuteOfDay == endMinuteOfDay -> ScheduleValidationError.SAME_START_AND_END
            daysOfWeekMask !in WeekdayMask.MIN_VALID_MASK..WeekdayMask.MAX_VALID_MASK -> {
                ScheduleValidationError.NO_DAYS_SELECTED
            }

            else -> validationError
        }

    val canSave: Boolean
        get() = startMinuteOfDay != endMinuteOfDay &&
            daysOfWeekMask in WeekdayMask.MIN_VALID_MASK..WeekdayMask.MAX_VALID_MASK
}

data class AppRulesUiState(
    val isLoading: Boolean = true,
    val packageName: String = "",
    val appName: String = "",
    val isAppInstalled: Boolean = true,
    val usedMinutesToday: Int = 0,
    val isLimitEnabled: Boolean = false,
    val draftDailyLimitMinutes: Int = 30,
    val persistedDailyLimitMinutes: Int? = null,
    val schedules: List<BlockSchedule> = emptyList(),
    val editorState: ScheduleEditorState = ScheduleEditorState(),
    val userMessage: AppRulesMessage? = null
) {
    val effectiveDraftLimit: Int?
        get() = if (isLimitEnabled) draftDailyLimitMinutes else null

    val hasUnsavedLimitChanges: Boolean
        get() = !isLoading && effectiveDraftLimit != persistedDailyLimitMinutes

    val willBlockImmediatelyOnSave: Boolean
        get() = isLimitEnabled && usedMinutesToday >= draftDailyLimitMinutes
}

package com.example.nodist.domain.model

data class ScheduleRule(
    val id: Long = 0L,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: WeekdayMask,
    val isEnabled: Boolean = true
)

data class MonitoredAppRules(
    val packageName: String,
    val appName: String,
    val isMonitoringEnabled: Boolean,
    val dailyLimitMinutes: Int?,
    val schedules: List<ScheduleRule>
)

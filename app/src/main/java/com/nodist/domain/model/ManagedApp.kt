package com.nodist.domain.model

data class ManagedApp(
    val packageName: String,
    val appName: String,
    val isMonitoringEnabled: Boolean,
    val dailyLimitMinutes: Int?,
    val schedules: List<BlockSchedule>
)

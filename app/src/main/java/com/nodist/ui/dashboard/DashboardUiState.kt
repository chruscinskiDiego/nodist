package com.nodist.ui.dashboard

enum class DashboardAppStatus {
    ALLOWED,
    BLOCKED_DAILY_LIMIT,
    BLOCKED_SCHEDULE,
    UNINSTALLED
}

data class DashboardAppItem(
    val packageName: String,
    val appName: String,
    val usedMinutesToday: Int,
    val dailyLimitMinutes: Int?,
    val blockedAttemptsToday: Int,
    val status: DashboardAppStatus,
    val unblockMinuteOfDay: Int? = null
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val allPermissionsGranted: Boolean = true,
    val totalBlockedAttemptsToday: Int = 0,
    val totalUsageMinutesToday: Int = 0,
    val monitoredApps: List<DashboardAppItem> = emptyList()
) {
    val isEmpty: Boolean
        get() = !isLoading && monitoredApps.isEmpty()

    val activeAppsCount: Int
        get() = monitoredApps.size
}

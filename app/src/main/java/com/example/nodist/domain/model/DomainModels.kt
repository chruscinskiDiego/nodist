package com.example.nodist.domain.model

enum class BlockReason {
    DAILY_LIMIT,
    SCHEDULE
}

sealed interface EvaluationResult {
    data object Allowed : EvaluationResult

    data class Blocked(
        val reason: BlockReason,
        val dailyLimitMinutes: Int? = null,
        val blockedUntilMinuteOfDay: Int? = null
    ) : EvaluationResult
}

data class PermissionStatus(
    val accessibilityEnabled: Boolean = false,
    val usageStatsEnabled: Boolean = false,
    val overlayEnabled: Boolean = false
) {
    val allGranted: Boolean
        get() = accessibilityEnabled && usageStatsEnabled && overlayEnabled
}

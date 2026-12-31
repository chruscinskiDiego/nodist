package com.nodist.domain.model

enum class BlockReason {
    DAILY_LIMIT,
    SCHEDULE
}

sealed interface BlockDecision {
    data object Allowed : BlockDecision

    data class Blocked(
        val reason: BlockReason,
        val limitMinutes: Int? = null,
        val unblockMinuteOfDay: Int? = null
    ) : BlockDecision
}

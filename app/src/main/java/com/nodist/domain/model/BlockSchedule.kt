package com.nodist.domain.model

data class BlockSchedule(
    val id: Long = 0L,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: WeekdayMask,
    val isEnabled: Boolean = true
)

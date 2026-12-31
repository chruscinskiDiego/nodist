package com.nodist.ui.util

import com.nodist.domain.model.WeekdayMask

object TimeFormatters {

    private val orderedDayLabels = listOf(
        WeekdayMask.SUNDAY to "Dom",
        WeekdayMask.MONDAY to "Seg",
        WeekdayMask.TUESDAY to "Ter",
        WeekdayMask.WEDNESDAY to "Qua",
        WeekdayMask.THURSDAY to "Qui",
        WeekdayMask.FRIDAY to "Sex",
        WeekdayMask.SATURDAY to "Sáb"
    )

    fun formatMinutesDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        if (safe < 60) return "$safe min"
        val hours = safe / 60
        val remainingMinutes = safe % 60
        return if (remainingMinutes == 0) {
            "${hours}h"
        } else {
            "${hours}h ${remainingMinutes}m"
        }
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 1439)
        val hours = (safe / 60).toString().padStart(2, '0')
        val minutes = (safe % 60).toString().padStart(2, '0')
        return "$hours:$minutes"
    }

    fun formatDaysMask(mask: Int): String {
        return when (mask) {
            WeekdayMask.ALL_DAYS -> "Todos os dias"
            WeekdayMask.WEEKDAYS -> "Seg a Sex"
            WeekdayMask.WEEKEND -> "Fim de semana"
            else -> orderedDayLabels
                .filter { (bit, _) -> (mask and bit) != 0 }
                .joinToString(separator = ", ") { (_, label) -> label }
        }
    }

    fun formatShortUsageRatio(usedMinutes: Int, limitMinutes: Int): String {
        return "${formatCompactPart(usedMinutes)} / ${formatCompactPart(limitMinutes)}"
    }

    private fun formatCompactPart(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        if (safe < 60) return "${safe}m"
        val hours = safe / 60
        val remainingMinutes = safe % 60
        return if (remainingMinutes == 0) {
            "${hours}h"
        } else {
            "${hours}h ${remainingMinutes}m"
        }
    }
}

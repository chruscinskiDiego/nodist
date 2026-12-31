package com.nodist.domain.model

import java.time.DayOfWeek

data class WeekdayMask(val bits: Int) {

    fun contains(day: DayOfWeek): Boolean = (bits and bitFor(day)) != 0

    fun containsBit(dayBit: Int): Boolean = (bits and dayBit) != 0

    fun withDay(day: DayOfWeek, selected: Boolean): WeekdayMask {
        val flag = bitFor(day)
        val updated = if (selected) bits or flag else bits and flag.inv()
        return WeekdayMask(updated)
    }

    fun isValid(): Boolean = bits in MIN_VALID_MASK..MAX_VALID_MASK

    companion object {
        const val SUNDAY = 1 shl 0
        const val MONDAY = 1 shl 1
        const val TUESDAY = 1 shl 2
        const val WEDNESDAY = 1 shl 3
        const val THURSDAY = 1 shl 4
        const val FRIDAY = 1 shl 5
        const val SATURDAY = 1 shl 6

        const val MIN_VALID_MASK = 1
        const val MAX_VALID_MASK = 127
        const val ALL_DAYS = MAX_VALID_MASK
        const val WEEKDAYS = MONDAY or TUESDAY or WEDNESDAY or THURSDAY or FRIDAY
        const val WEEKEND = SUNDAY or SATURDAY

        fun bitFor(day: DayOfWeek): Int = when (day) {
            DayOfWeek.SUNDAY -> SUNDAY
            DayOfWeek.MONDAY -> MONDAY
            DayOfWeek.TUESDAY -> TUESDAY
            DayOfWeek.WEDNESDAY -> WEDNESDAY
            DayOfWeek.THURSDAY -> THURSDAY
            DayOfWeek.FRIDAY -> FRIDAY
            DayOfWeek.SATURDAY -> SATURDAY
        }

        fun previousDayBit(day: DayOfWeek): Int = bitFor(day.minus(1))

        fun of(vararg days: DayOfWeek): WeekdayMask {
            val mask = days.fold(0) { acc, day -> acc or bitFor(day) }
            return WeekdayMask(mask)
        }
    }
}

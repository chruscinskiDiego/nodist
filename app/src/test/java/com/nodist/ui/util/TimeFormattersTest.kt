package com.nodist.ui.util

import com.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormattersTest {

    @Test
    fun formatMinutesDuration_handlesZeroMinutesHoursAndMixed() {
        assertEquals("0 min", TimeFormatters.formatMinutesDuration(0))
        assertEquals("0 min", TimeFormatters.formatMinutesDuration(-5))
        assertEquals("42 min", TimeFormatters.formatMinutesDuration(42))
        assertEquals("1h", TimeFormatters.formatMinutesDuration(60))
        assertEquals("1h 15m", TimeFormatters.formatMinutesDuration(75))
        assertEquals("2h", TimeFormatters.formatMinutesDuration(120))
    }

    @Test
    fun formatMinuteOfDay_formats24HourBoundaries() {
        assertEquals("00:00", TimeFormatters.formatMinuteOfDay(0))
        assertEquals("08:00", TimeFormatters.formatMinuteOfDay(480))
        assertEquals("18:00", TimeFormatters.formatMinuteOfDay(1080))
        assertEquals("22:00", TimeFormatters.formatMinuteOfDay(1320))
        assertEquals("23:59", TimeFormatters.formatMinuteOfDay(1439))
        assertEquals("00:00", TimeFormatters.formatMinuteOfDay(-10))
        assertEquals("23:59", TimeFormatters.formatMinuteOfDay(2000))
    }

    @Test
    fun formatDaysMask_handlesPresetsAndCustomCombinations() {
        assertEquals("Seg a Sex", TimeFormatters.formatDaysMask(62))
        assertEquals("Fim de semana", TimeFormatters.formatDaysMask(65))
        assertEquals("Todos os dias", TimeFormatters.formatDaysMask(127))

        val monWedFri = WeekdayMask.MONDAY or WeekdayMask.WEDNESDAY or WeekdayMask.FRIDAY
        assertEquals("Seg, Qua, Sex", TimeFormatters.formatDaysMask(monWedFri))

        val sunAndSatOnly = WeekdayMask.SUNDAY or WeekdayMask.TUESDAY or WeekdayMask.SATURDAY
        assertEquals("Dom, Ter, Sáb", TimeFormatters.formatDaysMask(sunAndSatOnly))

        assertEquals("Dom", TimeFormatters.formatDaysMask(WeekdayMask.SUNDAY))
        assertEquals("", TimeFormatters.formatDaysMask(0))
    }

    @Test
    fun formatShortUsageRatio_formatsMinutesAndHoursCompactly() {
        assertEquals("12m / 45m", TimeFormatters.formatShortUsageRatio(12, 45))
        assertEquals("30m / 30m", TimeFormatters.formatShortUsageRatio(30, 30))
        assertEquals("1h 5m / 1h 30m", TimeFormatters.formatShortUsageRatio(65, 90))
        assertEquals("1h / 2h", TimeFormatters.formatShortUsageRatio(60, 120))
    }
}
